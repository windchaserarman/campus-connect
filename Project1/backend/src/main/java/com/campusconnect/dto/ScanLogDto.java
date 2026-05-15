package com.campusconnect.dto;

import java.time.LocalDateTime;

public record ScanLogDto(
        Long id,
        Long ticketId,
        String eventTitle,
        String scannerName,
        String scannerEmail,
        String status,
        LocalDateTime scanTime
) {
}
