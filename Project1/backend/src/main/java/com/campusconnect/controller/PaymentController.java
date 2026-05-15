package com.campusconnect.controller;

import com.campusconnect.dto.InitiatePaymentRequest;
import com.campusconnect.dto.PaymentOrderResponse;
import com.campusconnect.dto.PaymentTransactionResponse;
import com.campusconnect.dto.PaymentVerifyResponse;
import com.campusconnect.dto.TicketResponse;
import com.campusconnect.dto.VerifyPaymentRequest;
import com.campusconnect.service.PaymentService;
import com.campusconnect.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Payment REST API backed by Razorpay Orders + Checkout (test or live keys from {@code application.yml}).
 * <p>
 * Typical paid booking sequence from the browser:
 * <ol>
 *   <li>{@code POST /api/payments/create-order} — obtain {@code orderId} + {@code razorpayKeyId} + amount in paise.</li>
 *   <li>Open Razorpay Checkout with that order id; on success the handler receives payment id + signature.</li>
 *   <li>{@code POST /api/payments/complete-booking} — verify HMAC on the server and create the ticket (recommended).</li>
 *   <li>Alternatively call {@code /verify} then {@code /api/tickets/book} yourself if you split the flow.</li>
 * </ol>
 */
@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = "*", maxAge = 3600)
public class PaymentController {

    private final PaymentService paymentService;
    private final TicketService ticketService;

    public PaymentController(PaymentService paymentService, TicketService ticketService) {
        this.paymentService = paymentService;
        this.ticketService = ticketService;
    }

    /**
     * Creates a Razorpay order and persists a {@code PENDING} payment row linked to the user and event.
     * The client must pass amount in paise equal to the server-side event price so amounts cannot be tampered with.
     */
    @PostMapping("/create-order")
    @PreAuthorize("hasAnyRole('STUDENT', 'CLUB', 'ADMIN')")
    public ResponseEntity<PaymentOrderResponse> createOrder(
            @Valid @RequestBody InitiatePaymentRequest request,
            Authentication authentication) {
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        PaymentOrderResponse body = paymentService.createOrder(request, userDetails);
        return ResponseEntity.ok(body);
    }

    /**
     * Verifies {@code razorpay_order_id}, {@code razorpay_payment_id}, and {@code razorpay_signature} using the API secret.
     * On success updates the payment to {@code PAID} and stores Razorpay ids as transaction details.
     * On signature failure updates the row to {@code FAILED} with a reason (audit / support).
     */
    @PostMapping("/verify")
    @PreAuthorize("hasAnyRole('STUDENT', 'CLUB', 'ADMIN')")
    public ResponseEntity<PaymentVerifyResponse> verify(
            @Valid @RequestBody VerifyPaymentRequest request,
            Authentication authentication) {
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        PaymentVerifyResponse body = paymentService.verify(request, userDetails);
        if (!body.isVerified()) {
            return ResponseEntity.badRequest().body(body);
        }
        return ResponseEntity.ok(body);
    }

    /**
     * Single call used by the payment page: verify payment server-side, then issue the ticket only if verification succeeds.
     * Ensures tickets are never generated for failed or forged client callbacks.
     */
    @PostMapping("/complete-booking")
    @PreAuthorize("hasAnyRole('STUDENT', 'CLUB', 'ADMIN')")
    public ResponseEntity<TicketResponse> completeBooking(
            @Valid @RequestBody VerifyPaymentRequest request,
            Authentication authentication) {
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        TicketResponse ticket = ticketService.confirmPaidBookingAfterCheckout(request, userDetails);
        return ResponseEntity.ok(ticket);
    }

    @GetMapping("/invoice/{paymentId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'CLUB', 'ADMIN')")
    public ResponseEntity<PaymentTransactionResponse> invoice(
            @PathVariable Long paymentId,
            Authentication authentication) {
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(paymentService.invoiceForUser(paymentId, userDetails));
    }

    /**
     * Returns the signed-in user's payment history (pending, paid, failed) including stored Razorpay identifiers.
     */
    @GetMapping("/my-transactions")
    @PreAuthorize("hasAnyRole('STUDENT', 'CLUB', 'ADMIN')")
    public ResponseEntity<List<PaymentTransactionResponse>> myTransactions(Authentication authentication) {
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(paymentService.listMyTransactions(userDetails));
    }
}
