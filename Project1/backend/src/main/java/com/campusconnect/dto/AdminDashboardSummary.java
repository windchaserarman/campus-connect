package com.campusconnect.dto;

import java.math.BigDecimal;

public record AdminDashboardSummary(
        long userCount,
        long clubCount,
        long eventCount,
        long ticketCount,
        BigDecimal totalPaidRevenueInr,
        long scanSuccessCount
) {
}
