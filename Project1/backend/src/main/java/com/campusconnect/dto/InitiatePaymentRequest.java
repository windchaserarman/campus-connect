package com.campusconnect.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;

/**
 * Starts a Razorpay Order for a paid event.
 * <p>
 * {@code amount} must be the ticket price in <strong>paise</strong> (INR × 100) and must match the
 * server-side {@link com.campusconnect.entity.Event#getTicketPrice()} so the client cannot underpay.
 */
public class InitiatePaymentRequest {

    @NotNull(message = "Event ID is required")
    private Long eventId;

    @NotNull(message = "Amount is required")
    @Min(value = 1, message = "Amount must be greater than 0")
    private Long amount; // Amount in smallest currency unit (paise for INR, so multiply by 100)

    public InitiatePaymentRequest() {
    }

    public InitiatePaymentRequest(Long eventId, Long amount) {
        this.eventId = eventId;
        this.amount = amount;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }
}
