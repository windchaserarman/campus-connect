package com.campusconnect.service;

import com.campusconnect.dto.ETicketResponse;
import com.campusconnect.entity.Ticket;
import com.campusconnect.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;

/**
 * ETicketService - Responsible for generating downloadable e-tickets
 * 
 * Main responsibilities:
 * 1. Generate HTML representation of tickets
 * 2. Format ticket information for display/printing
 * 3. Prepare tickets for download as PDF or image
 * 4. Generate QR code display in ticket format
 */
@Service
public class ETicketService {

    private final TicketRepository ticketRepository;
    private static final DateTimeFormatter DATE_FORMATTER = 
        DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    public ETicketService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    /**
     * Generate a downloadable e-ticket
     * 
     * Creates a comprehensive ticket response including:
     * - User and event information
     * - QR code image (Base64 encoded)
     * - HTML representation for display/printing
     * - Ticket status and metadata
     * 
     * @param ticketId ID of the ticket to generate e-ticket for
     * @return ETicketResponse with all ticket information
     * @throws IllegalArgumentException if ticket not found
     */
    @Transactional(readOnly = true)
    public ETicketResponse generateETicket(Long ticketId) {
        // Fetch ticket with all relationships (user, event)
        Ticket ticket = ticketRepository.findById(ticketId)
            .orElseThrow(() -> new IllegalArgumentException("Ticket not found"));

        // Extract ticket data
        String ticketUid = ticket.getTicketUid();
        String eventName = ticket.getEvent().getTitle();
        String eventDate = ticket.getEvent().getEventDate() != null ?
            ticket.getEvent().getEventDate().format(DATE_FORMATTER) : "TBD";
        String eventVenue = ticket.getEvent().getVenue();
        String userName = ticket.getUser().getName();
        String userEmail = ticket.getUser().getEmail();
        String ticketStatus = ticket.getTicketStatus();
        String qrCode = ticket.getQrCode();

        // Generate HTML representation of the ticket
        // This HTML can be used to display the ticket in browser or convert to PDF
        String ticketHTML = generateTicketHTML(
            ticketUid, eventName, eventDate, eventVenue, 
            userName, userEmail, ticketStatus, qrCode
        );

        return new ETicketResponse(
            ticket.getId(),
            ticketUid,
            eventName,
            eventDate,
            eventVenue,
            userName,
            userEmail,
            userEmail, // Using email as phone placeholder
            ticketStatus,
            qrCode,
            ticketHTML,
            System.currentTimeMillis()
        );
    }

    /**
     * Generate HTML representation of an e-ticket
     * 
     * Creates a professional-looking ticket HTML that can be:
     * - Displayed in a browser
     * - Converted to PDF using a tool like iText or wkhtmltopdf
     * - Printed directly
     * 
     * The ticket includes:
     * - Event details (name, date, venue)
     * - Attendee information
     * - QR code image
     * - Ticket status
     * - Professional styling
     * 
     * @param ticketUid unique ticket identifier
     * @param eventName name of the event
     * @param eventDate event date and time
     * @param eventVenue event location
     * @param userName attendee name
     * @param userEmail attendee email
     * @param ticketStatus current status (VALID/USED)
     * @param qrCode Base64 encoded QR code image
     * @return HTML string representing the ticket
     */
    private String generateTicketHTML(String ticketUid, String eventName, String eventDate,
                                     String eventVenue, String userName, String userEmail,
                                     String ticketStatus, String qrCode) {
        // CSS inline styles for ticket appearance
        return "<!DOCTYPE html>\n" +
            "<html>\n" +
            "<head>\n" +
            "    <style>\n" +
            "        body { font-family: Arial, sans-serif; background-color: #f5f5f5; margin: 0; padding: 20px; }\n" +
            "        .ticket-container { max-width: 600px; margin: 0 auto; background: white; border-radius: 10px; box-shadow: 0 0 20px rgba(0,0,0,0.1); overflow: hidden; }\n" +
            "        .ticket-header { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: white; padding: 30px; text-align: center; }\n" +
            "        .ticket-header h1 { margin: 0; font-size: 28px; }\n" +
            "        .ticket-header p { margin: 5px 0 0 0; font-size: 14px; opacity: 0.9; }\n" +
            "        .ticket-body { padding: 30px; }\n" +
            "        .event-section { margin-bottom: 25px; border-bottom: 1px solid #eee; padding-bottom: 15px; }\n" +
            "        .event-section:last-child { border-bottom: none; }\n" +
            "        .section-title { font-size: 12px; color: #999; text-transform: uppercase; margin-bottom: 8px; font-weight: bold; }\n" +
            "        .section-content { font-size: 16px; color: #333; margin-bottom: 8px; }\n" +
            "        .attendee-info { background-color: #f9f9f9; padding: 15px; border-radius: 5px; margin-top: 10px; }\n" +
            "        .qr-code-section { text-align: center; margin: 30px 0; }\n" +
            "        .qr-code-section img { max-width: 200px; height: auto; }\n" +
            "        .ticket-uid { background-color: #f0f0f0; padding: 10px; border-radius: 5px; font-family: monospace; font-size: 14px; word-break: break-all; }\n" +
            "        .status { display: inline-block; padding: 5px 15px; border-radius: 20px; font-size: 12px; font-weight: bold; margin-top: 10px; }\n" +
            "        .status.valid { background-color: #d4edda; color: #155724; }\n" +
            "        .status.used { background-color: #f8d7da; color: #721c24; }\n" +
            "        .ticket-footer { background-color: #f9f9f9; padding: 20px 30px; text-align: center; font-size: 12px; color: #666; }\n" +
            "    </style>\n" +
            "</head>\n" +
            "<body>\n" +
            "    <div class=\"ticket-container\">\n" +
            "        <!-- TICKET HEADER -->\n" +
            "        <div class=\"ticket-header\">\n" +
            "            <h1>EVENT TICKET</h1>\n" +
            "            <p>Your pass to an amazing experience</p>\n" +
            "        </div>\n" +
            "\n" +
            "        <!-- TICKET BODY -->\n" +
            "        <div class=\"ticket-body\">\n" +
            "            <!-- EVENT INFORMATION SECTION -->\n" +
            "            <div class=\"event-section\">\n" +
            "                <div class=\"section-title\">EVENT</div>\n" +
            "                <div class=\"section-content\" style=\"font-size: 20px; font-weight: bold;\">" + 
            eventName + "</div>\n" +
            "                <div class=\"section-title\" style=\"margin-top: 15px;\">DATE & TIME</div>\n" +
            "                <div class=\"section-content\">" + eventDate + "</div>\n" +
            "                <div class=\"section-title\" style=\"margin-top: 15px;\">VENUE</div>\n" +
            "                <div class=\"section-content\">" + eventVenue + "</div>\n" +
            "            </div>\n" +
            "\n" +
            "            <!-- ATTENDEE INFORMATION SECTION -->\n" +
            "            <div class=\"event-section\">\n" +
            "                <div class=\"section-title\">ATTENDEE</div>\n" +
            "                <div class=\"attendee-info\">\n" +
            "                    <div><strong>Name:</strong> " + userName + "</div>\n" +
            "                    <div><strong>Email:</strong> " + userEmail + "</div>\n" +
            "                </div>\n" +
            "            </div>\n" +
            "\n" +
            "            <!-- QR CODE SECTION -->\n" +
            "            <div class=\"qr-code-section\">\n" +
            "                <div class=\"section-title\">SCAN AT ENTRANCE</div>\n" +
            "                <img src=\"data:image/png;base64," + qrCode + "\" alt=\"Ticket QR Code\" />\n" +
            "            </div>\n" +
            "\n" +
            "            <!-- TICKET UID SECTION -->\n" +
            "            <div class=\"event-section\">\n" +
            "                <div class=\"section-title\">TICKET NUMBER</div>\n" +
            "                <div class=\"ticket-uid\">" + ticketUid + "</div>\n" +
            "            </div>\n" +
            "\n" +
            "            <!-- TICKET STATUS -->\n" +
            "            <div style=\"text-align: center;\">\n" +
            "                <span class=\"status " + 
            ("USED".equals(ticketStatus) ? "used" : "valid") + "\">" + 
            ticketStatus + "</span>\n" +
            "            </div>\n" +
            "        </div>\n" +
            "\n" +
            "        <!-- TICKET FOOTER -->\n" +
            "        <div class=\"ticket-footer\">\n" +
            "            <p>This is your official entry pass. Please keep it safe and present it at the venue entrance.</p>\n" +
            "            <p style=\"margin-top: 10px; font-size: 10px;\">Generated on: " + 
            java.time.LocalDateTime.now().format(DATE_FORMATTER) + "</p>\n" +
            "        </div>\n" +
            "    </div>\n" +
            "</body>\n" +
            "</html>";
    }
}
