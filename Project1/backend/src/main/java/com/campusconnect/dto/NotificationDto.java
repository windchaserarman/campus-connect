package com.campusconnect.dto;

import java.time.LocalDateTime;

public record NotificationDto(
        Long id,
        String title,
        String message,
        String type,
        String linkUrl,
        boolean read,
        LocalDateTime createdAt
) {
}
