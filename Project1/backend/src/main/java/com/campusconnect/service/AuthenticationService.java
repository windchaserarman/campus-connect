package com.campusconnect.service;

import com.campusconnect.dto.AuthRequest;
import com.campusconnect.dto.AuthResponse;
import com.campusconnect.dto.RegisterRequest;
import com.campusconnect.dto.UserResponse;
import com.campusconnect.entity.Club;
import com.campusconnect.entity.User;
import com.campusconnect.repository.ClubRepository;
import com.campusconnect.repository.UserRepository;
import com.campusconnect.security.CampusUserDetails;
import com.campusconnect.security.JwtTokenProvider;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService {

    private final UserRepository userRepository;
    private final ClubRepository clubRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final NotificationService notificationService;

    public AuthenticationService(UserRepository userRepository,
                                 ClubRepository clubRepository,
                                 PasswordEncoder passwordEncoder,
                                 AuthenticationManager authenticationManager,
                                 JwtTokenProvider jwtTokenProvider,
                                 NotificationService notificationService) {
        this.userRepository = userRepository;
        this.clubRepository = clubRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.notificationService = notificationService;
    }

    @Transactional
    public AuthResponse register(@Valid RegisterRequest request) {
        validateRegisterRequest(request);

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already registered");
        }

        String role = resolveUserRole(request.getRole());
        if ("CLUB".equals(role) && (request.getClubName() == null || request.getClubName().isBlank())) {
            throw new IllegalArgumentException("Club name is required for club organizers");
        }

        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        userRepository.save(user);

        if ("CLUB".equals(role)) {
            Club club = new Club();
            club.setOrganizer(user);
            club.setClubName(request.getClubName().trim());
            club.setDescription(request.getClubDescription());
            club.setApprovalStatus("PENDING");
            clubRepository.save(club);
            notificationService.notifyUser(
                    user.getId(),
                    "Club registration received",
                    "Your club \"" + club.getClubName() + "\" is pending admin approval. You will be able to publish events once approved.",
                    "CLUB",
                    "/pages/club/profile.html");
        } else {
            notificationService.notifyUser(
                    user.getId(),
                    "Welcome to CampusConnect",
                    "Discover campus events, book tickets, and manage your QR e-tickets from your student dashboard.",
                    "SYSTEM",
                    "/pages/student/dashboard.html");
        }

        UserDetails userDetails = new CampusUserDetails(user);
        String token = jwtTokenProvider.generateToken(userDetails);
        return new AuthResponse(token, user.getRole());
    }

    public AuthResponse login(@Valid AuthRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );
        } catch (BadCredentialsException ex) {
            throw new BadCredentialsException("Invalid email or password");
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        UserDetails userDetails = new CampusUserDetails(user);
        String token = jwtTokenProvider.generateToken(userDetails);
        return new AuthResponse(token, user.getRole());
    }

    public UserResponse me(UserDetails userDetails) {
        if (userDetails == null) {
            throw new IllegalArgumentException("Authentication required");
        }

        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found"));

        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole()
        );
    }

    private void validateRegisterRequest(RegisterRequest request) {
        if (request.getName() == null || request.getName().isBlank()) {
            throw new IllegalArgumentException("Name is required");
        }
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }
        if (request.getPassword() == null || request.getPassword().length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }
    }

    private String resolveUserRole(String role) {
        if (role == null || role.isBlank()) {
            return "STUDENT";
        }
        switch (role.trim().toUpperCase()) {
            case "ADMIN":
                return "ADMIN";
            case "CLUB":
            case "ORGANIZER":
                return "CLUB";
            default:
                return "STUDENT";
        }
    }
}
