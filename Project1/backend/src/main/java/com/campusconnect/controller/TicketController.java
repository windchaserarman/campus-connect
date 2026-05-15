package com.campusconnect.controller;

import com.campusconnect.dto.BookTicketRequest;
import com.campusconnect.dto.ETicketResponse;
import com.campusconnect.dto.ScanVerificationRequest;
import com.campusconnect.dto.ScanResponse;
import com.campusconnect.dto.TicketResponse;
import com.campusconnect.entity.Scan;
import com.campusconnect.service.ETicketService;
import com.campusconnect.service.ScanVerificationService;
import com.campusconnect.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * TicketController - REST API endpoints for ticket management
 * 
 * Endpoints:
 * - POST /api/tickets/book - Book a new ticket for an event
 * - GET /api/tickets/my-tickets - Get all tickets for current user
 * - GET /api/tickets/{id} - Get specific ticket details
 * - POST /api/tickets/verify-scan - Verify scanned QR code
 * - GET /api/tickets/{id}/scans - Get scan history for a ticket
 * - GET /api/tickets/{id}/download - Download e-ticket as HTML/PDF
 * 
 * Security:
 * - Book ticket: STUDENT and CLUB roles
 * - Verify scan: CLUB and ADMIN roles (event staff)
 * - View own tickets: Any authenticated user
 * - View scan history: CLUB and ADMIN roles
 */
@RestController
@RequestMapping("/api/tickets")
@CrossOrigin(origins = "*", maxAge = 3600)
public class TicketController {

    private final TicketService ticketService;
    private final ScanVerificationService scanVerificationService;
    private final ETicketService eTicketService;

    public TicketController(TicketService ticketService,
                            ScanVerificationService scanVerificationService,
                            ETicketService eTicketService) {
        this.ticketService = ticketService;
        this.scanVerificationService = scanVerificationService;
        this.eTicketService = eTicketService;
    }

    /**
     * ENDPOINT: Book a new ticket for an event
     * 
     * Process:
     * 1. User provides eventId in request body
     * 2. System generates unique ticket UID
     * 3. QR code is generated with ticket data
     * 4. Ticket is saved to database
     * 5. Response includes QR code (Base64 PNG image)
     * 
     * HTTP: POST /api/tickets/book
     * 
     * @param request BookTicketRequest with eventId
     * @param authentication authenticated user details
     * @return TicketResponse containing ticket info and QR code
     * 
     * Example Request:
     * {
     *   "eventId": 1
     * }
     * 
     * Example Response:
     * {
     *   "ticketId": 100,
     *   "ticketUid": "TICKET-abc123def456",
     *   "eventId": 1,
     *   "eventName": "Tech Fest 2024",
     *   "qrCode": "iVBORw0KGgoAAAANSUhEUgAAASwAAASwCAIAAAB8...",
     *   "ticketStatus": "VALID",
     *   "downloadLink": "/api/tickets/100/download"
     * }
     */
    @PostMapping("/book")
    @PreAuthorize("hasAnyRole('STUDENT', 'CLUB', 'ADMIN')")
    public ResponseEntity<TicketResponse> bookTicket(
            @Valid @RequestBody BookTicketRequest request,
            Authentication authentication) {
        try {
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            TicketResponse response = ticketService.bookTicket(request, userDetails);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * ENDPOINT: Get all tickets for the current authenticated user
     * 
     * Returns all tickets booked by the user, including QR codes
     * 
     * HTTP: GET /api/tickets/my-tickets
     * 
     * @param authentication authenticated user details
     * @return List of TicketResponse objects for user's tickets
     * 
     * Example Response:
     * [
     *   {
     *     "ticketId": 100,
     *     "ticketUid": "TICKET-abc123",
     *     "eventName": "Tech Fest",
     *     "ticketStatus": "VALID",
     *     "qrCode": "iVBORw0KGgoAAAANSUhEUg..."
     *   },
     *   ...
     * ]
     */
    @GetMapping("/my-tickets")
    @PreAuthorize("hasAnyRole('STUDENT', 'CLUB', 'ADMIN')")
    public ResponseEntity<List<TicketResponse>> getMyTickets(Authentication authentication) {
        try {
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            List<TicketResponse> tickets = ticketService.getUserTickets(userDetails);
            return ResponseEntity.ok(tickets);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * ENDPOINT: Get details of a specific ticket by ID
     * 
     * HTTP: GET /api/tickets/{id}
     * 
     * @param id ticket ID
     * @return TicketResponse with ticket details
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'CLUB', 'ADMIN')")
    public ResponseEntity<TicketResponse> getTicket(@PathVariable Long id) {
        try {
            TicketResponse ticket = ticketService.getTicket(id);
            return ResponseEntity.ok(ticket);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * ENDPOINT: Verify a scanned QR code ticket
     * 
     * CRITICAL FEATURE: One-time use enforcement
     * 
     * Process:
     * 1. Staff member scans QR code and gets QR data
     * 2. QR data is sent to this endpoint
     * 3. System verifies if ticket is valid
     * 4. If FIRST SCAN:
     *    - Records scan in database
     *    - Marks ticket as USED
     *    - Returns success response
     * 5. If RE-SCAN (ticket already USED):
     *    - Returns error: "Ticket already used"
     *    - Logs attempt for security
     * 
     * HTTP: POST /api/tickets/verify-scan
     * 
     * Request Body:
     * {
     *   "qrData": "TICKET:100|USER:5|EVENT:1|TOKEN:TICKET-abc123|TIMESTAMP:1234567890"
     * }
     * 
     * Success Response (First Scan):
     * {
     *   "verified": true,
     *   "message": "Ticket verified successfully",
     *   "ticketId": 100,
     *   "ticketUid": "TICKET-abc123",
     *   "eventName": "Tech Fest",
     *   "userName": "John Doe",
     *   "userEmail": "john@example.com"
     * }
     * 
     * Error Response (Already Scanned):
     * {
     *   "verified": false,
     *   "message": "Ticket already used",
     *   "ticketId": 100,
     *   "ticketUid": "TICKET-abc123",
     *   "eventName": "Tech Fest",
     *   "previousScanTime": "2024-05-15 14:30:00",
     *   "userName": "John Doe"
     * }
     * 
     * @param request ScanVerificationRequest with qrData
     * @param authentication staff member performing the scan
     * @return ScanResponse with verification result
     */
    @PostMapping("/verify-scan")
    @PreAuthorize("hasAnyRole('CLUB', 'ADMIN')")
    public ResponseEntity<ScanResponse> verifyScan(
            @Valid @RequestBody ScanVerificationRequest request,
            Authentication authentication) {
        try {
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            ScanResponse response = scanVerificationService.verifyScan(request.getQrData(), userDetails);
            
            // Return appropriate status code based on verification result
            if (response.isVerified()) {
                return ResponseEntity.ok(response);
            } else {
                // Return 400 Bad Request for already-used tickets
                return ResponseEntity.badRequest().body(response);
            }
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                    .body(new ScanResponse(false, e.getMessage(), null, null, null, null, null, null, System.currentTimeMillis()));
        }
    }

    /**
     * ENDPOINT: Get scan history for a specific ticket
     * 
     * Returns all scan records for audit trail
     * Useful for investigating suspicious activity or re-scans
     * 
     * HTTP: GET /api/tickets/{id}/scans
     * 
     * @param ticketId ID of the ticket
     * @return List of scan records with timestamps
     */
    @GetMapping("/{id}/scans")
    @PreAuthorize("hasAnyRole('CLUB', 'ADMIN')")
    public ResponseEntity<?> getTicketScanHistory(@PathVariable("id") Long ticketId) {
        try {
            List<Scan> scans = scanVerificationService.getTicketScanHistory(ticketId);
            
            // Convert to simpler format for API response
            List<Object> scanHistory = scans.stream()
                    .map(scan -> new Object() {
                        public final Long scanId = scan.getId();
                        public final Long scannerId = scan.getScanner().getId();
                        public final String scannerName = scan.getScanner().getName();
                        public final String scanTime = scan.getScanTime().toString();
                        public final String status = scan.getVerificationStatus();
                    })
                    .collect(Collectors.toList());
            
            return ResponseEntity.ok(scanHistory);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * ENDPOINT: Download e-ticket as HTML
     * 
     * Generates a professional-looking ticket that can be:
     * - Displayed in browser
     * - Printed directly
     * - Converted to PDF using browser's print functionality
     * 
     * HTTP: GET /api/tickets/{id}/download
     * 
     * Returns: HTML document with embedded QR code image
     * 
     * @param ticketId ID of the ticket to download
     * @return ResponseEntity with HTML content
     */
    @GetMapping("/{id}/download")
    @PreAuthorize("hasAnyRole('STUDENT', 'CLUB', 'ADMIN')")
    public ResponseEntity<String> downloadETicket(@PathVariable("id") Long ticketId) {
        try {
            ETicketResponse eTicket = eTicketService.generateETicket(ticketId);
            
            // Set headers for file download
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.TEXT_HTML);
            headers.setContentDispositionFormData(
                    "attachment",
                    "ticket-" + eTicket.getTicketUid() + ".html"
            );
            
            return new ResponseEntity<>(eTicket.getTicketHTML(), headers, HttpStatus.OK);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * ENDPOINT: Get e-ticket data as JSON
     * 
     * Returns ticket information in JSON format instead of HTML
     * Useful for mobile apps or custom rendering
     * 
     * HTTP: GET /api/tickets/{id}/eticket
     * 
     * @param ticketId ID of the ticket
     * @return ETicketResponse with ticket data
     */
    @GetMapping("/{id}/eticket")
    @PreAuthorize("hasAnyRole('STUDENT', 'CLUB', 'ADMIN')")
    public ResponseEntity<ETicketResponse> getETicketData(@PathVariable("id") Long ticketId) {
        try {
            ETicketResponse eTicket = eTicketService.generateETicket(ticketId);
            return ResponseEntity.ok(eTicket);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
