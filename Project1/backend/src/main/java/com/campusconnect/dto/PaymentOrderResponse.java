package com.campusconnect.dto;

/**
 * PaymentOrderResponse - DTO returned after Razorpay order is created
 * 
 * Contains:
 * - Order ID from Razorpay (orderId)
 * - API Key for frontend to show in checkout popup
 * - Amount to be paid
 * - User email and contact
 * - Razorpay Key ID for checkout popup
 */
public class PaymentOrderResponse {

    private String orderId; // Razorpay order ID
    private String razorpayKeyId; // API Key for checkout popup
    private Long amount; // Amount in paise
    private String currency; // Always "INR" for India
    private String userEmail;
    private String userPhone;
    private String eventName;
    private String description;

    public PaymentOrderResponse() {
    }

    public PaymentOrderResponse(String orderId, String razorpayKeyId, Long amount, 
                               String currency, String userEmail, String userPhone,
                               String eventName, String description) {
        this.orderId = orderId;
        this.razorpayKeyId = razorpayKeyId;
        this.amount = amount;
        this.currency = currency;
        this.userEmail = userEmail;
        this.userPhone = userPhone;
        this.eventName = eventName;
        this.description = description;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getRazorpayKeyId() {
        return razorpayKeyId;
    }

    public void setRazorpayKeyId(String razorpayKeyId) {
        this.razorpayKeyId = razorpayKeyId;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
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

    public String getEventName() {
        return eventName;
    }

    public void setEventName(String eventName) {
        this.eventName = eventName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
