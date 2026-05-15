package com.campusconnect.service;

import com.campusconnect.dto.ChangePasswordRequest;
import com.campusconnect.dto.ProfileResponse;
import com.campusconnect.dto.ProfileUpdateRequest;
import com.campusconnect.entity.User;
import com.campusconnect.entity.UserProfile;
import com.campusconnect.repository.UserProfileRepository;
import com.campusconnect.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class UserProfileService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;

    public UserProfileService(UserRepository userRepository,
                              UserProfileRepository userProfileRepository,
                              PasswordEncoder passwordEncoder,
                              AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        UserProfile p = userProfileRepository.findByUser_Id(user.getId()).orElse(null);
        return new ProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                p != null ? p.getPhone() : null,
                p != null ? p.getBio() : null,
                p != null ? p.getAvatarBase64() : null,
                p != null ? p.getThemePreference() : "DARK"
        );
    }

    @Transactional
    public ProfileResponse updateProfile(UserDetails userDetails, ProfileUpdateRequest req) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        if (req.getName() != null && !req.getName().isBlank()) {
            user.setName(req.getName().trim());
            userRepository.save(user);
        }
        UserProfile p = userProfileRepository.findByUser_Id(user.getId()).orElseGet(() -> {
            UserProfile np = new UserProfile();
            np.setUser(user);
            return np;
        });
        if (req.getPhone() != null) {
            p.setPhone(req.getPhone().isBlank() ? null : req.getPhone().trim());
        }
        if (req.getBio() != null) {
            p.setBio(req.getBio().isBlank() ? null : req.getBio());
        }
        if (req.getThemePreference() != null && !req.getThemePreference().isBlank()) {
            p.setThemePreference(req.getThemePreference().trim().toUpperCase());
        }
        p.setUpdatedAt(LocalDateTime.now());
        userProfileRepository.save(p);
        return getProfile(userDetails);
    }

    @Transactional
    public void updateAvatar(UserDetails userDetails, String avatarBase64) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        UserProfile p = userProfileRepository.findByUser_Id(user.getId()).orElseGet(() -> {
            UserProfile np = new UserProfile();
            np.setUser(user);
            return np;
        });
        p.setAvatarBase64(avatarBase64);
        p.setUpdatedAt(LocalDateTime.now());
        userProfileRepository.save(p);
    }

    @Transactional
    public void changePassword(UserDetails userDetails, ChangePasswordRequest req) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(user.getEmail(), req.getCurrentPassword()));
        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);
    }
}
