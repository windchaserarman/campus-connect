package com.campusconnect.dto;

/**
 * ETicketResponse - DTO for e-ticket download/generation
 * Contains all information needed to display or print a ticket
 */
public class ETicketResponse {

    private Long ticketId;
    private String ticketUid;
    private String eventName;
    private String eventDate;
    private String eventVenue;
    private String userName;
    private String userEmail;
    private String userPhone;
    private String ticketStatus;
    private String qrCodeImage; // Base64 encoded QR code image
    private String ticketHTML; // HTML representation of the ticket
    private long generatedAt;

    public ETicketResponse() {
    }

    public ETicketResponse(Long ticketId, String ticketUid, String eventName, String eventDate,
                          String eventVenue, String userName, String userEmail, String userPhone,
                          String ticketStatus, String qrCodeImage, String ticketHTML, long generatedAt) {
        this.ticketId = ticketId;
        this.ticketUid = ticketUid;
        this.eventName = eventName;
        this.eventDate = eventDate;
        this.eventVenue = eventVenue;
        this.userName = userName;
        this.userEmail = userEmail;
        this.userPhone = userPhone;
        this.ticketStatus = ticketStatus;
        this.qrCodeImage = qrCodeImage;
        this.ticketHTML = ticketHTML;
        this.generatedAt = generatedAt;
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

    public String getEventName() {
        return eventName;
    }

    public void setEventName(String eventName) {
        this.eventName = eventName;
    }

    public String getEventDate() {
        return eventDate;
    }

    public void setEventDate(String eventDate) {
        this.eventDate = eventDate;
    }

    public String getEventVenue() {
        return eventVenue;
    }

    public void setEventVenue(String eventVenue) {
        this.eventVenue = eventVenue;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public void setUserEmail(String userEmail) {
        this.userEmail = userEmail;
    }

    public String getUserPhone() {
        return userPhone;
    }

    public void setUserPhone(String userPhone) {
        this.userPhone = userPhone;
    }

    public String getTicketStatus() {
        return ticketStatus;
    }

    public void setTicketStatus(String ticketStatus) {
        this.ticketStatus = ticketStatus;
    }

    public String getQrCodeImage() {
        return qrCodeImage;
    }

    public void setQrCodeImage(String qrCodeImage) {
        this.qrCodeImage = qrCodeImage;
    }

    public String getTicketHTML() {
        return ticketHTML;
    }

    public void setTicketHTML(String ticketHTML) {
        this.ticketHTML = ticketHTML;
    }

    public long getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(long generatedAt) {
        this.generatedAt = generatedAt;
    }
}
