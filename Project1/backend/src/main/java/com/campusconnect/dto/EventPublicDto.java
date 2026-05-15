package com.campusconnect.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Stable JSON shape for public event discovery (avoids lazy-loading issues on nested {@code Club}).
 */
public record EventPublicDto(
        Long id,
        String title,
        String description,
        String category,
        String venue,
        LocalDate eventDate,
        LocalTime eventTime,
        BigDecimal ticketPrice,
        Integer maxSeats,
        String poster,
        Long clubId,
        String clubName,
        String eventStatus,
        boolean free
) {
}
