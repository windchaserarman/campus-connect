package com.campusconnect.dto;

public record StudentDashboardSummary(
        long activeTickets,
        long upcomingBookings,
        long unreadNotifications
) {
}
