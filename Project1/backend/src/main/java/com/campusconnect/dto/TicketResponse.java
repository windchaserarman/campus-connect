package com.campusconnect.dto;

/**
 * TicketResponse - DTO for returning ticket information to the client
 * Includes QR code (base64 encoded) and ticket details
 */
public class TicketResponse {

    private Long ticketId;
    private String ticketUid;
    private Long eventId;
    private String eventName;
    private String qrCode; // Base64 encoded QR code image
    private String ticketStatus;
    private String downloadLink;
    private long createdAt;

    public TicketResponse() {
    }

    public TicketResponse(Long ticketId, String ticketUid, Long eventId, String eventName, 
                         String qrCode, String ticketStatus, String downloadLink, long createdAt) {
        this.ticketId = ticketId;
        this.ticketUid = ticketUid;
        this.eventId = eventId;
        this.eventName = eventName;
        this.qrCode = qrCode;
        this.ticketStatus = ticketStatus;
        this.downloadLink = downloadLink;
        this.createdAt = createdAt;
    }

    public Long getTicketId() {
        return ticketId;
    }

    public void setTicketId(Long ticketId) {
        this.ticketId = ticketId;
    }

    public String getTicketUid() {
        return ticketUid;
    }

    public void setTicketUid(String ticketUid) {
        this.ticketUid = ticketUid;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public String getEventName() {
        return eventName;
    }

    public void setEventName(String eventName) {
        this.eventName = eventName;
    }

    public String getQrCode() {
        return qrCode;
    }

    public void setQrCode(String qrCode) {
        this.qrCode = qrCode;
    }

    public String getTicketStatus() {
        return ticketStatus;
    }

    public void setTicketStatus(String ticketStatus) {
        this.ticketStatus = ticketStatus;
    }

    public String getDownloadLink() {
        return downloadLink;
    }

    public void setDownloadLink(String downloadLink) {
        this.downloadLink = downloadLink;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
