package com.campusconnect.dto;

/**
 * ScanResponse - DTO for returning QR code scan verification results
 * Contains the verification status and ticket information
 */
public class ScanResponse {

    private boolean verified; // true if scan was successful
    private String message; // Verification status message
    private Long ticketId;
    private String ticketUid;
    private String eventName;
    private String userName;
    private String userEmail;
    private String previousScanTime; // If ticket was already scanned
    private long timestamp;

    public ScanResponse() {
    }

    public ScanResponse(boolean verified, String message, Long ticketId, String ticketUid, 
                       String eventName, String userName, String userEmail, 
                       String previousScanTime, long timestamp) {
        this.verified = verified;
        this.message = message;
        this.ticketId = ticketId;
        this.ticketUid = ticketUid;
        this.eventName = eventName;
        this.userName = userName;
        this.userEmail = userEmail;
        this.previousScanTime = previousScanTime;
        this.timestamp = timestamp;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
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

    public String getPreviousScanTime() {
        return previousScanTime;
    }

    public void setPreviousScanTime(String previousScanTime) {
        this.previousScanTime = previousScanTime;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
