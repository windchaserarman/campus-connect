package com.campusconnect.dto;

public record ProfileResponse(
        Long userId,
        String name,
        String email,
        String role,
        String phone,
        String bio,
        String avatarBase64,
        String themePreference
) {
}
