package com.campusconnect.service;

import com.campusconnect.config.CampusConnectProperties;
import com.campusconnect.dto.ForgotPasswordResponse;
import com.campusconnect.entity.PasswordResetToken;
import com.campusconnect.entity.User;
import com.campusconnect.repository.PasswordResetTokenRepository;
import com.campusconnect.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class PasswordResetService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final CampusConnectProperties campusConnectProperties;

    public PasswordResetService(UserRepository userRepository,
                                 PasswordResetTokenRepository tokenRepository,
                                 PasswordEncoder passwordEncoder,
                                 CampusConnectProperties campusConnectProperties) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.campusConnectProperties = campusConnectProperties;
    }

    @Transactional
    public ForgotPasswordResponse startReset(String email) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            return new ForgotPasswordResponse(
                    "If an account exists for that email, password reset instructions have been recorded.",
                    null);
        }
        User user = userOpt.get();
        String rawToken = randomToken();
        String hash = sha256Hex(rawToken);

        PasswordResetToken row = new PasswordResetToken();
        row.setUser(user);
        row.setTokenHash(hash);
        row.setExpiresAt(LocalDateTime.now().plusHours(2));
        row.setUsed(false);
        tokenRepository.save(row);

        String devToken = campusConnectProperties.isExposeResetTokenForDev() ? rawToken : null;
        return new ForgotPasswordResponse(
                "If an account exists for that email, a reset token was generated. Use the reset page within 2 hours.",
                devToken);
    }

    @Transactional
    public void completeReset(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("Token is required");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }
        String hash = sha256Hex(rawToken.trim());
        PasswordResetToken row = tokenRepository
                .findByTokenHashAndUsedFalseAndExpiresAtAfter(hash, LocalDateTime.now())
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired token"));

        User user = row.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        row.setUsed(true);
        tokenRepository.save(row);
    }

    private static String randomToken() {
        byte[] buf = new byte[32];
        RANDOM.nextBytes(buf);
        return HexFormat.of().formatHex(buf);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
