package com.campusconnect.dto;

public record AttendeeRow(
        Long ticketId,
        String ticketUid,
        String attendeeName,
        String attendeeEmail,
        String ticketStatus
) {
}
