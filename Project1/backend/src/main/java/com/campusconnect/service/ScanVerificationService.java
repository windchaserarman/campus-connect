package com.campusconnect.service;

import com.campusconnect.dto.ScanResponse;
import com.campusconnect.entity.Scan;
import com.campusconnect.entity.Ticket;
import com.campusconnect.entity.User;
import com.campusconnect.repository.ScanRepository;
import com.campusconnect.repository.TicketRepository;
import com.campusconnect.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * ScanVerificationService - Responsible for verifying QR code scans
 * 
 * Main responsibilities:
 * 1. Parse QR code data from scanned tickets
 * 2. Verify ticket validity
 * 3. Ensure QR code is only scanned ONCE (one-time use)
 * 4. Record scan history for audit trail
 * 5. Return appropriate response (SUCCESS or ALREADY_USED)
 * 
 * Key Feature: Tickets can ONLY be verified once. After first scan, status changes to USED
 * and all subsequent scans return "Ticket already used" error.
 */
@Service
public class ScanVerificationService {

    private final TicketRepository ticketRepository;
    private final ScanRepository scanRepository;
    private final UserRepository userRepository;
    private final TicketService ticketService;

    public ScanVerificationService(TicketRepository ticketRepository,
                                   ScanRepository scanRepository,
                                   UserRepository userRepository,
                                   TicketService ticketService) {
        this.ticketRepository = ticketRepository;
        this.scanRepository = scanRepository;
        this.userRepository = userRepository;
        this.ticketService = ticketService;
    }

    /**
     * Verify a scanned QR code ticket
     * 
     * This is the main verification endpoint. It:
     * 1. Parses the QR data to extract ticket information
     * 2. Looks up the ticket in the database
     * 3. Checks if ticket has already been scanned (USED status)
     * 4. If first scan: Records scan history and marks ticket as USED
     * 5. If re-scan: Returns error message "Ticket already used"
     * 
     * QR Data Format: TICKET:id|USER:userId|EVENT:eventId|TOKEN:token|TIMESTAMP:time
     * 
     * @param qrData decoded QR code data string
     * @param scannerDetails the user (staff/organizer) scanning the ticket
     * @return ScanResponse with verification result
     * @throws IllegalArgumentException if QR data is invalid or ticket not found
     */
    @Transactional
    public ScanResponse verifyScan(String qrData, UserDetails scannerDetails) {
        // Parse QR code data to extract ticket information
        ParsedQRData parsedData = parseQRData(qrData);

        // Find the ticket by UID
        // Note: We use ticketUid instead of ID from QR for security
        Ticket ticket = ticketRepository.findByTicketUid(parsedData.ticketUid)
            .orElseThrow(() -> new IllegalArgumentException("Invalid QR code: Ticket not found"));

        // Get the scanner (staff member/organizer performing the scan)
        User scanner = userRepository.findByEmail(scannerDetails.getUsername())
            .orElseThrow(() -> new IllegalArgumentException("Scanner user not found"));

        // CRITICAL: Check if ticket has already been scanned (one-time use enforcement)
        if (ticketService.isTicketUsed(ticket)) {
            // Ticket has already been used - return error response
            // This prevents the same ticket from being used multiple times
            
            // Find the first scan to report when it was previously scanned
            List<Scan> previousScans = scanRepository.findByTicketIdAndVerificationStatus(
                ticket.getId(), "SUCCESS"
            );
            
            String previousScanTime = null;
            if (!previousScans.isEmpty()) {
                previousScanTime = previousScans.get(0).getScanTime()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            }

            return new ScanResponse(
                false, // NOT verified
                "Ticket already used", // Error message
                ticket.getId(),
                ticket.getTicketUid(),
                ticket.getEvent().getTitle(),
                ticket.getUser().getName(),
                ticket.getUser().getEmail(),
                previousScanTime,
                System.currentTimeMillis()
            );
        }

        // FIRST SCAN: Ticket is valid and hasn't been scanned yet
        // Create and save scan record
        Scan scan = new Scan();
        scan.setTicket(ticket);
        scan.setScanner(scanner);
        scan.setScanTime(LocalDateTime.now());
        scan.setVerificationStatus("SUCCESS");
        
        scanRepository.save(scan);

        // Mark ticket as USED so it cannot be scanned again
        ticketService.markTicketAsUsed(ticket);

        // Return success response
        return new ScanResponse(
            true, // Successfully verified
            "Ticket verified successfully", // Success message
            ticket.getId(),
            ticket.getTicketUid(),
            ticket.getEvent().getTitle(),
            ticket.getUser().getName(),
            ticket.getUser().getEmail(),
            null, // No previous scan time (this is first scan)
            System.currentTimeMillis()
        );
    }

    /**
     * Get scan history for a specific ticket
     * Used for audit trail and debugging
     * 
     * @param ticketId ID of the ticket
     * @return list of all scans for this ticket
     */
    public List<Scan> getTicketScanHistory(Long ticketId) {
        return scanRepository.findByTicketIdOrderByScanTimeDesc(ticketId);
    }

    /**
     * Get scan history for a specific scanner
     * Used to track which staff member performed scans
     * 
     * @param scannerId ID of the staff member
     * @return list of all scans performed by this staff
     */
    public List<Scan> getScannerHistory(Long scannerId) {
        return scanRepository.findByScanner_Id(scannerId);
    }

    /**
     * Parse QR code data string to extract ticket information
     * 
     * Expected format: TICKET:id|USER:userId|EVENT:eventId|TOKEN:token|TIMESTAMP:time
     * 
     * @param qrData the encoded QR data string
     * @return ParsedQRData object with extracted values
     * @throws IllegalArgumentException if data format is invalid
     */
    private ParsedQRData parseQRData(String qrData) {
        try {
            ParsedQRData data = new ParsedQRData();
            
            // Split by pipe delimiter to get key-value pairs
            String[] parts = qrData.split("\\|");
            
            for (String part : parts) {
                String[] keyValue = part.split(":");
                if (keyValue.length == 2) {
                    String key = keyValue[0].trim();
                    String value = keyValue[1].trim();
                    
                    switch (key) {
                        case "TICKET":
                            // TICKET field contains the unique ticket ID
                            data.ticketId = Long.parseLong(value);
                            break;
                        case "TOKEN":
                            // TOKEN field contains the ticketUid for verification
                            data.ticketUid = value;
                            break;
                        case "USER":
                            data.userId = Long.parseLong(value);
                            break;
                        case "EVENT":
                            data.eventId = Long.parseLong(value);
                            break;
                        case "TIMESTAMP":
                            data.timestamp = Long.parseLong(value);
                            break;
                    }
                }
            }
            
            // Validate required fields
            if (data.ticketUid == null) {
                throw new IllegalArgumentException("Invalid QR code format: Missing TOKEN field");
            }
            
            return data;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid QR code format: " + e.getMessage());
        }
    }

    /**
     * Inner class to hold parsed QR data
     * Makes it easy to pass multiple values from parsing method
     */
    private static class ParsedQRData {
        Long ticketId;
        String ticketUid;
        Long userId;
        Long eventId;
        Long timestamp;
    }
}
