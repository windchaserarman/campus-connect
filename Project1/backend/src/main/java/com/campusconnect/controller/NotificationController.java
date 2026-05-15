package com.campusconnect.controller;

import com.campusconnect.dto.NotificationDto;
import com.campusconnect.entity.User;
import com.campusconnect.repository.UserRepository;
import com.campusconnect.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final UserRepository userRepository;

    public NotificationController(NotificationService notificationService, UserRepository userRepository) {
        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<List<NotificationDto>> list(@AuthenticationPrincipal UserDetails user) {
        User u = userRepository.findByEmail(user.getUsername()).orElseThrow();
        return ResponseEntity.ok(notificationService.listForUser(u.getId()));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<Void> read(@AuthenticationPrincipal UserDetails user, @PathVariable Long id) {
        User u = userRepository.findByEmail(user.getUsername()).orElseThrow();
        notificationService.markRead(id, u.getId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/read-all")
    public ResponseEntity<Void> readAll(@AuthenticationPrincipal UserDetails user) {
        User u = userRepository.findByEmail(user.getUsername()).orElseThrow();
        notificationService.markAllRead(u.getId());
        return ResponseEntity.noContent().build();
    }
}
