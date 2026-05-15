package com.campusconnect.controller;

import com.campusconnect.dto.ChangePasswordRequest;
import com.campusconnect.dto.ProfileResponse;
import com.campusconnect.dto.ProfileUpdateRequest;
import com.campusconnect.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final UserProfileService userProfileService;

    public ProfileController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @GetMapping
    public ResponseEntity<ProfileResponse> get(@AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(userProfileService.getProfile(user));
    }

    @PutMapping
    public ResponseEntity<ProfileResponse> update(@AuthenticationPrincipal UserDetails user,
                                                  @Valid @RequestBody ProfileUpdateRequest body) {
        return ResponseEntity.ok(userProfileService.updateProfile(user, body));
    }

    @PutMapping("/password")
    public ResponseEntity<Void> password(@AuthenticationPrincipal UserDetails user,
                                         @Valid @RequestBody ChangePasswordRequest body) {
        userProfileService.changePassword(user, body);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/avatar")
    public ResponseEntity<Void> avatar(@AuthenticationPrincipal UserDetails user,
                                       @RequestBody Map<String, String> body) {
        String b64 = body.get("avatarBase64");
        if (b64 == null || b64.isBlank()) {
            throw new IllegalArgumentException("avatarBase64 is required");
        }
        userProfileService.updateAvatar(user, b64);
        return ResponseEntity.noContent().build();
    }
}
