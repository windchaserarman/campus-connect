package com.campusconnect.dto;

import java.math.BigDecimal;

public record ClubDashboardSummary(
        int eventCount,
        long ticketSold,
        BigDecimal revenueInr,
        int upcomingEvents
) {
}
