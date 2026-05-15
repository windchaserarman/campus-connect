package com.campusconnect.service;

import com.campusconnect.config.RazorpayProperties;
import com.campusconnect.dto.InitiatePaymentRequest;
import com.campusconnect.dto.PaymentOrderResponse;
import com.campusconnect.dto.PaymentTransactionResponse;
import com.campusconnect.dto.PaymentVerifyResponse;
import com.campusconnect.dto.VerifyPaymentRequest;
import com.campusconnect.entity.Event;
import com.campusconnect.entity.Payment;
import com.campusconnect.entity.User;
import com.campusconnect.repository.EventRepository;
import com.campusconnect.repository.PaymentRepository;
import com.campusconnect.repository.UserRepository;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.json.JSONObject;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Razorpay TEST / LIVE integration for CampusConnect.
 * <p>
 * Flow (paid events):
 * <ol>
 *   <li>{@link #createOrder} — server creates a Razorpay Order and a local {@link Payment} row in {@code PENDING}.</li>
 *   <li>Browser opens Razorpay Checkout (test keys use test cards / UPI from Razorpay docs).</li>
 *   <li>{@link #verify} — server recomputes HMAC-SHA256(orderId + "|" + paymentId) and compares to {@code razorpay_signature}.</li>
 *   <li>On success the payment row is updated to {@code PAID} and stores Razorpay payment id as {@code transactionId}.</li>
 *   <li>{@link com.campusconnect.service.TicketService#confirmPaidBookingAfterCheckout} then issues the ticket and marks the payment {@code consumed}.</li>
 * </ol>
 * Never trust the browser for amount or currency: {@link #createOrder} recomputes paise from the {@link Event} ticket price.
 */
@Service
public class PaymentService {

    /** Order created; user has not completed checkout or signature not verified yet. */
    private static final String STATUS_PENDING = "PENDING";
    /** Signature verified; ticket may now be issued exactly once. */
    private static final String STATUS_PAID = "PAID";
    /** Verification failed (e.g. bad signature) — row kept for audit. */
    private static final String STATUS_FAILED = "FAILED";

    private final RazorpayClient razorpayClient;
    private final RazorpayProperties razorpayProperties;
    private final PaymentRepository paymentRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    public PaymentService(RazorpayClient razorpayClient,
                          RazorpayProperties razorpayProperties,
                          PaymentRepository paymentRepository,
                          EventRepository eventRepository,
                          UserRepository userRepository) {
        this.razorpayClient = razorpayClient;
        this.razorpayProperties = razorpayProperties;
        this.paymentRepository = paymentRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
    }

    /**
     * Creates a Razorpay order and a matching {@link Payment} entity.
     * Razorpay amounts are always in the smallest currency unit (paise for INR).
     */
    @Transactional
    public PaymentOrderResponse createOrder(InitiatePaymentRequest request, UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        Event event = eventRepository.findById(request.getEventId())
                .orElseThrow(() -> new IllegalArgumentException("Event not found"));

        BigDecimal price = event.getTicketPrice() != null ? event.getTicketPrice() : BigDecimal.ZERO;
        if (price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("This event does not require payment");
        }

        long expectedPaise = toPaise(price);
        if (!request.getAmount().equals(expectedPaise)) {
            throw new IllegalArgumentException("Amount does not match event price");
        }

        // Razorpay Orders API: https://razorpay.com/docs/api/orders
        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", expectedPaise);
        orderRequest.put("currency", "INR");
        String receipt = ("cc_" + user.getId() + "_" + event.getId()).replaceAll("[^a-zA-Z0-9_]", "_");
        if (receipt.length() > 40) {
            receipt = receipt.substring(0, 40);
        }
        orderRequest.put("receipt", receipt);
        // Auto-capture is typical for standard checkout in test mode
        orderRequest.put("payment_capture", 1);

        Order order;
        try {
            order = razorpayClient.orders.create(orderRequest);
        } catch (RazorpayException e) {
            throw new IllegalStateException("Unable to create Razorpay order: " + e.getMessage(), e);
        }
        String razorpayOrderId = order.get("id");

        Payment payment = new Payment();
        payment.setUser(user);
        payment.setEvent(event);
        payment.setAmount(price);
        payment.setPaymentStatus(STATUS_PENDING);
        payment.setRazorpayOrderId(razorpayOrderId);
        payment.setConsumed(false);
        paymentRepository.save(payment);

        String description = "Ticket: " + event.getTitle();
        return new PaymentOrderResponse(
                razorpayOrderId,
                razorpayProperties.getKey(),
                expectedPaise,
                "INR",
                user.getEmail(),
                "",
                event.getTitle(),
                description
        );
    }

    /**
     * Server-side verification step required by Razorpay: the checkout popup returns a signature that must be
     * validated using your API secret. Only after this succeeds should a ticket be generated.
     */
    @Transactional
    public PaymentVerifyResponse verify(VerifyPaymentRequest request, UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        Payment payment = paymentRepository.findByRazorpayOrderId(request.getRazorpayOrderId())
                .orElseThrow(() -> new IllegalArgumentException("Payment order not found"));

        if (!payment.getUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("Payment does not belong to the current user");
        }
        if (!STATUS_PENDING.equals(payment.getPaymentStatus())) {
            throw new IllegalArgumentException("Payment is not pending verification");
        }

        String secret = razorpayProperties.getSecret();
        if (secret == null || secret.isBlank() || "YOUR_RAZORPAY_SECRET".equals(secret)) {
            throw new IllegalArgumentException("Razorpay is not configured with valid API credentials");
        }

        if (!verifySignature(request.getRazorpayOrderId(), request.getRazorpayPaymentId(),
                request.getRazorpaySignature(), secret)) {
            // Persist failure so support can reconcile attempted fraud vs misconfiguration
            payment.setPaymentStatus(STATUS_FAILED);
            payment.setFailureReason("HMAC signature verification failed");
            paymentRepository.save(payment);
            return new PaymentVerifyResponse(false, "Invalid payment signature", null, null, null, null);
        }

        payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
        payment.setRazorpaySignature(request.getRazorpaySignature());
        payment.setPaymentStatus(STATUS_PAID);
        payment.setTransactionId(request.getRazorpayPaymentId());
        paymentRepository.save(payment);

        PaymentVerifyResponse ok = new PaymentVerifyResponse(true, "Payment verified", payment.getId(),
                payment.getEvent().getId(), request.getRazorpayOrderId(), request.getRazorpayPaymentId());
        return ok;
    }

    /**
     * Converts stored ticket price (rupees, 2 decimal places) to integer paise for Razorpay.
     */
    private static long toPaise(BigDecimal rupees) {
        return rupees.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).longValue();
    }

    /**
     * Razorpay signing string is {@code order_id + "|" + razorpay_payment_id}, hashed with HMAC-SHA256 using the key secret.
     */
    private static boolean verifySignature(String orderId, String paymentId, String signature, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            byte[] digest = mac.doFinal((orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8));
            String expected = HexFormat.of().formatHex(digest);
            String provided = signature != null ? signature.trim().toLowerCase() : "";
            return expected.equalsIgnoreCase(provided);
        } catch (Exception e) {
            return false;
        }
    }

    @Transactional(readOnly = true)
    public Optional<Payment> findPaidUnconsumedForUserAndEvent(Long paymentId, Long userId, Long eventId) {
        return paymentRepository.findById(paymentId)
                .filter(p -> p.getUser().getId().equals(userId))
                .filter(p -> p.getEvent().getId().equals(eventId))
                .filter(p -> STATUS_PAID.equals(p.getPaymentStatus()))
                .filter(p -> !p.isConsumed());
    }

    @Transactional
    public void markConsumed(Payment payment) {
        payment.setConsumed(true);
        paymentRepository.save(payment);
    }

    @Transactional(readOnly = true)
    public PaymentTransactionResponse invoiceForUser(Long paymentId, UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        if (!payment.getUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("Payment does not belong to the current user");
        }
        return toTransactionResponse(payment);
    }

    /**
     * Lists stored payment rows for the current user (all statuses: pending, paid, failed).
     */
    @Transactional(readOnly = true)
    public List<PaymentTransactionResponse> listMyTransactions(UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return paymentRepository.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream()
                .map(this::toTransactionResponse)
                .collect(Collectors.toList());
    }

    public PaymentTransactionResponse toTransactionResponse(Payment p) {
        PaymentTransactionResponse dto = new PaymentTransactionResponse();
        dto.setId(p.getId());
        dto.setEventId(p.getEvent().getId());
        dto.setEventTitle(p.getEvent().getTitle());
        dto.setAmount(p.getAmount());
        dto.setPaymentStatus(p.getPaymentStatus());
        dto.setTransactionId(p.getTransactionId());
        dto.setRazorpayOrderId(p.getRazorpayOrderId());
        dto.setRazorpayPaymentId(p.getRazorpayPaymentId());
        dto.setFailureReason(p.getFailureReason());
        dto.setConsumed(p.isConsumed());
        dto.setCreatedAt(p.getCreatedAt());
        return dto;
    }
}
