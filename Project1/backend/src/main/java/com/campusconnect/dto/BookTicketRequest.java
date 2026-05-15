package com.campusconnect.dto;

import jakarta.validation.constraints.NotNull;

/**
 * BookTicketRequest - DTO for booking/purchasing a ticket for an event
 */
public class BookTicketRequest {

    @NotNull(message = "Event ID is required")
    private Long eventId;

    // Optional: Payment ID reference if payment is already processed
    private Long paymentId;

    public BookTicketRequest() {
    }

    public BookTicketRequest(Long eventId, Long paymentId) {
        this.eventId = eventId;
        this.paymentId = paymentId;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(Long paymentId) {
        this.paymentId = paymentId;
    }
}
