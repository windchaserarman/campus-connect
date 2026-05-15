package com.campusconnect.dto;

public record ClubMeResponse(
        Long clubId,
        String clubName,
        String description,
        String approvalStatus,
        String logoUrl,
        Long organizerId
) {
}
