package com.campusconnect.dto;

/**
 * Result of {@code POST /api/payments/verify} or the verify step inside {@code complete-booking}.
 * <p>
 * On success, {@link #eventId} is included so the client (or server orchestration) can call
 * {@code POST /api/tickets/book} with {@code paymentId} without an extra round trip.
 */
public class PaymentVerifyResponse {

    private boolean verified;
    private String message;
    private Long paymentId;
    /** Populated on success; used to build {@link BookTicketRequest}. */
    private Long eventId;
    private String razorpayOrderId;
    private String razorpayPaymentId;

    public PaymentVerifyResponse() {
    }

    public PaymentVerifyResponse(boolean verified, String message, Long paymentId,
                                 Long eventId, String razorpayOrderId, String razorpayPaymentId) {
        this.verified = verified;
        this.message = message;
        this.paymentId = paymentId;
        this.eventId = eventId;
        this.razorpayOrderId = razorpayOrderId;
        this.razorpayPaymentId = razorpayPaymentId;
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

    public Long getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Long paymentId) {
        this.paymentId = paymentId;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public String getRazorpayOrderId() {
        return razorpayOrderId;
    }

    public void setRazorpayOrderId(String razorpayOrderId) {
        this.razorpayOrderId = razorpayOrderId;
    }

    public String getRazorpayPaymentId() {
        return razorpayPaymentId;
    }

    public void setRazorpayPaymentId(String razorpayPaymentId) {
        this.razorpayPaymentId = razorpayPaymentId;
    }
}
