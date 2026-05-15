package com.campusconnect.service;

import com.campusconnect.dto.BookTicketRequest;
import com.campusconnect.dto.PaymentVerifyResponse;
import com.campusconnect.dto.TicketResponse;
import com.campusconnect.dto.VerifyPaymentRequest;
import com.campusconnect.entity.Event;
import com.campusconnect.entity.Payment;
import com.campusconnect.entity.Ticket;
import com.campusconnect.entity.User;
import com.campusconnect.repository.EventRepository;
import com.campusconnect.repository.TicketRepository;
import com.campusconnect.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * TicketService - Responsible for managing ticket booking and lifecycle
 * 
 * Main responsibilities:
 * 1. Create tickets when users book an event
 * 2. Generate QR codes for each ticket
 * 3. Manage ticket status (VALID, USED, CANCELLED)
 * 4. Retrieve user's tickets
 */
@Service
public class TicketService {

    private final TicketRepository ticketRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final QRCodeService qrCodeService;
    private final PaymentService paymentService;
    private final NotificationService notificationService;

    public TicketService(TicketRepository ticketRepository,
                         EventRepository eventRepository,
                         UserRepository userRepository,
                         QRCodeService qrCodeService,
                         PaymentService paymentService,
                         NotificationService notificationService) {
        this.ticketRepository = ticketRepository;
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.qrCodeService = qrCodeService;
        this.paymentService = paymentService;
        this.notificationService = notificationService;
    }

    /**
     * Paid-event happy path after Razorpay Checkout returns {@code razorpay_payment_id} and {@code razorpay_signature}:
     * verifies the payment on the server (HMAC), then issues the ticket in the same database transaction.
     * <p>
     * This keeps "money taken" and "ticket issued" adjacent so a verified payment is always followed by a ticket
     * (or a clear error if the event sold out later — extend here if you add inventory checks).
     */
    @Transactional
    public TicketResponse confirmPaidBookingAfterCheckout(VerifyPaymentRequest verify,
                                                          UserDetails userDetails) {
        PaymentVerifyResponse result = paymentService.verify(verify, userDetails);
        if (!result.isVerified()) {
            throw new IllegalArgumentException(
                    result.getMessage() != null ? result.getMessage() : "Payment verification failed");
        }
        return bookTicket(new BookTicketRequest(result.getEventId(), result.getPaymentId()), userDetails);
    }

    /**
     * Book a ticket for an event.
     * <p>
     * For paid events ({@code ticketPrice &gt; 0}), a {@link BookTicketRequest#getPaymentId()} must reference a
     * {@link com.campusconnect.entity.Payment} row that is {@code PAID}, not yet {@code consumed}, and matches
     * the same user and event. For free events, {@code paymentId} must be absent.
     */
    @Transactional
    public TicketResponse bookTicket(BookTicketRequest request, UserDetails userDetails) {
        // Get authenticated user
        User user = userRepository.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Get event
        Event event = eventRepository.findById(request.getEventId())
            .orElseThrow(() -> new IllegalArgumentException("Event not found"));

        if ("CANCELLED".equals(event.getEventStatus())) {
            throw new IllegalArgumentException("This event is no longer available");
        }
        if (!"APPROVED".equals(event.getClub().getApprovalStatus())) {
            throw new IllegalArgumentException("This event is not open for booking yet");
        }
        long sold = ticketRepository.countByEvent_Id(event.getId());
        if (event.getMaxSeats() != null && event.getMaxSeats() > 0 && sold >= event.getMaxSeats()) {
            throw new IllegalArgumentException("This event is sold out");
        }

        BigDecimal ticketPrice = event.getTicketPrice() != null ? event.getTicketPrice() : BigDecimal.ZERO;
        boolean requiresPayment = ticketPrice.compareTo(BigDecimal.ZERO) > 0;
        Payment paymentToConsume = null;
        if (requiresPayment) {
            if (request.getPaymentId() == null) {
                throw new IllegalArgumentException("Payment is required for paid events");
            }
            paymentToConsume = paymentService
                    .findPaidUnconsumedForUserAndEvent(request.getPaymentId(), user.getId(), event.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Valid paid payment not found for this event"));
        } else if (request.getPaymentId() != null) {
            throw new IllegalArgumentException("Payment must not be sent for free events");
        }

        // Generate unique ticket identifier (UUID format for maximum uniqueness)
        // This UID is used to identify the ticket and encode in QR code
        String ticketUid = generateUniqueTicketUid();

        // Create QR code data string containing ticket information
        // Format: TICKET:id|USER:userId|EVENT:eventId|TOKEN:token|TIMESTAMP:time
        String qrData = qrCodeService.generateQRData(
            null, // ticketId will be null initially, we'll update after saving
            user.getId(),
            event.getId(),
            ticketUid // Use ticketUid as verification token
        );

        // Generate QR code image (Base64 encoded PNG)
        String qrCodeImage = qrCodeService.generateQRCode(qrData);

        // Create and save ticket entity
        Ticket ticket = new Ticket();
        ticket.setUser(user);
        ticket.setEvent(event);
        ticket.setTicketUid(ticketUid);
        ticket.setQrCode(qrCodeImage);
        ticket.setTicketStatus("VALID"); // New tickets are VALID until scanned

        Ticket savedTicket = ticketRepository.save(ticket);

        // Regenerate QR code with actual ticket ID for better tracking
        String finalQrData = qrCodeService.generateQRData(
            savedTicket.getId(),
            user.getId(),
            event.getId(),
            ticketUid
        );
        String finalQrCode = qrCodeService.generateQRCode(finalQrData);
        savedTicket.setQrCode(finalQrCode);
        ticketRepository.save(savedTicket);

        if (paymentToConsume != null) {
            paymentService.markConsumed(paymentToConsume);
        }

        notificationService.notifyUser(
                user.getId(),
                "Ticket confirmed",
                "Your ticket for \"" + event.getTitle() + "\" is ready. You can download your e-ticket from My Bookings.",
                "TICKET",
                "/pages/student/ticket.html?id=" + savedTicket.getId());

        // Build response
        return new TicketResponse(
            savedTicket.getId(),
            savedTicket.getTicketUid(),
            event.getId(),
            event.getTitle(),
            finalQrCode,
            savedTicket.getTicketStatus(),
            "/api/tickets/" + savedTicket.getId() + "/download", // Download endpoint
            savedTicket.getCreatedAt().toEpochSecond(java.time.ZoneOffset.UTC) * 1000
        );
    }

    /**
     * Get all tickets for a specific user
     * 
     * @param userDetails authenticated user
     * @return list of user's tickets with QR codes
     */
    @Transactional(readOnly = true)
    public List<TicketResponse> getUserTickets(UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new IllegalArgumentException("User not found"));

        List<Ticket> tickets = ticketRepository.findByUser_Id(user.getId());

        return tickets.stream()
            .map(ticket -> new TicketResponse(
                ticket.getId(),
                ticket.getTicketUid(),
                ticket.getEvent().getId(),
                ticket.getEvent().getTitle(),
                ticket.getQrCode(),
                ticket.getTicketStatus(),
                "/api/tickets/" + ticket.getId() + "/download",
                ticket.getCreatedAt().toEpochSecond(java.time.ZoneOffset.UTC) * 1000
            ))
            .collect(Collectors.toList());
    }

    /**
     * Get a specific ticket by ID
     * 
     * @param ticketId ID of the ticket
     * @return ticket details with QR code
     * @throws IllegalArgumentException if ticket not found
     */
    @Transactional(readOnly = true)
    public TicketResponse getTicket(Long ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
            .orElseThrow(() -> new IllegalArgumentException("Ticket not found"));

        return new TicketResponse(
            ticket.getId(),
            ticket.getTicketUid(),
            ticket.getEvent().getId(),
            ticket.getEvent().getTitle(),
            ticket.getQrCode(),
            ticket.getTicketStatus(),
            "/api/tickets/" + ticket.getId() + "/download",
            ticket.getCreatedAt().toEpochSecond(java.time.ZoneOffset.UTC) * 1000
        );
    }

    /**
     * Mark a ticket as USED after successful scanning
     * Called by the scan verification service
     * 
     * @param ticket the ticket to mark as used
     */
    @Transactional
    public void markTicketAsUsed(Ticket ticket) {
        ticket.setTicketStatus("USED");
        ticketRepository.save(ticket);
    }

    /**
     * Check if a ticket has already been used (scanned)
     * 
     * @param ticket the ticket to check
     * @return true if ticket status is USED
     */
    public boolean isTicketUsed(Ticket ticket) {
        return "USED".equals(ticket.getTicketStatus());
    }

    @Transactional
    public TicketResponse cancelTicket(Long ticketId, UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Ticket not found"));
        if (!ticket.getUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("You can only cancel your own tickets");
        }
        if (!"VALID".equals(ticket.getTicketStatus())) {
            throw new IllegalArgumentException("Only active tickets can be cancelled");
        }
        Event event = ticket.getEvent();
        if (event.getEventDate() != null && event.getEventDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Cannot cancel tickets for past events");
        }
        ticket.setTicketStatus("CANCELLED");
        ticketRepository.save(ticket);
        notificationService.notifyUser(
                user.getId(),
                "Booking cancelled",
                "Your booking for \"" + event.getTitle() + "\" was cancelled.",
                "BOOKING",
                null);
        return getTicket(ticketId);
    }

    /**
     * Generate a unique ticket UID using UUID
     * This ensures no two tickets have the same identifier
     * Format: TICKET-{UUID}
     * 
     * @return unique ticket identifier
     */
    private String generateUniqueTicketUid() {
        return "TICKET-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
