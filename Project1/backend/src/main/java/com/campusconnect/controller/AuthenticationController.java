package com.campusconnect.controller;



import com.campusconnect.dto.*;

import com.campusconnect.service.AuthenticationService;

import com.campusconnect.service.PasswordResetService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.security.core.userdetails.UserDetails;

import org.springframework.web.bind.annotation.*;



@RestController

@RequestMapping("/api/auth")

public class AuthenticationController {



    private final AuthenticationService authenticationService;

    private final PasswordResetService passwordResetService;



    public AuthenticationController(AuthenticationService authenticationService,

                                      PasswordResetService passwordResetService) {

        this.authenticationService = authenticationService;

        this.passwordResetService = passwordResetService;

    }



    @PostMapping("/register")

    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {

        return ResponseEntity.ok(authenticationService.register(request));

    }



    @PostMapping("/login")

    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest request) {

        return ResponseEntity.ok(authenticationService.login(request));

    }



    @GetMapping("/me")

    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal UserDetails userDetails) {

        return ResponseEntity.ok(authenticationService.me(userDetails));

    }



    @PostMapping("/forgot-password")

    public ResponseEntity<ForgotPasswordResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {

        return ResponseEntity.ok(passwordResetService.startReset(request.getEmail()));

    }



    @PostMapping("/reset-password")

    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {

        passwordResetService.completeReset(request.getToken(), request.getNewPassword());

        return ResponseEntity.noContent().build();

    }

}

