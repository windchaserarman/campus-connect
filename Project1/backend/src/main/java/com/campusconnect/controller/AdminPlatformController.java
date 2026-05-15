package com.campusconnect.controller;

import com.campusconnect.dto.*;
import com.campusconnect.entity.Club;
import com.campusconnect.entity.Event;
import com.campusconnect.entity.Scan;
import com.campusconnect.service.AdminPlatformService;
import com.campusconnect.service.AuditLogService;
import com.campusconnect.service.PaymentService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
public class AdminPlatformController {

    private final AdminPlatformService adminPlatformService;
    private final PaymentService paymentService;
    private final AuditLogService auditLogService;

    public AdminPlatformController(AdminPlatformService adminPlatformService,
                                   PaymentService paymentService,
                                   AuditLogService auditLogService) {
        this.adminPlatformService = adminPlatformService;
        this.paymentService = paymentService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/dashboard/summary")
    public ResponseEntity<AdminDashboardSummary> dashboard() {
        return ResponseEntity.ok(adminPlatformService.dashboard());
    }

    @GetMapping("/users")
    public ResponseEntity<Page<UserResponse>> users(Pageable pageable) {
        return ResponseEntity.ok(adminPlatformService.listUsers(pageable));
    }

    @PatchMapping("/users/{id}/role")
    public ResponseEntity<Void> role(@PathVariable Long id,
                                     @RequestBody Map<String, String> body,
                                     @AuthenticationPrincipal UserDetails admin) {
        String role = body.get("role");
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("role is required");
        }
        adminPlatformService.updateUserRole(id, role, admin);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id, @AuthenticationPrincipal UserDetails admin) {
        adminPlatformService.deleteUser(id, admin);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/clubs/pending")
    public ResponseEntity<List<Club>> pendingClubs() {
        return ResponseEntity.ok(adminPlatformService.pendingClubs());
    }

    @GetMapping("/clubs")
    public ResponseEntity<List<Club>> allClubs() {
        return ResponseEntity.ok(adminPlatformService.allClubs());
    }

    @PostMapping("/clubs/{id}/approve")
    public ResponseEntity<Void> approveClub(@PathVariable Long id, @AuthenticationPrincipal UserDetails admin) {
        adminPlatformService.approveClub(id, admin);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/clubs/{id}/reject")
    public ResponseEntity<Void> rejectClub(@PathVariable Long id, @AuthenticationPrincipal UserDetails admin) {
        adminPlatformService.rejectClub(id, admin);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/events")
    public ResponseEntity<List<Event>> events() {
        return ResponseEntity.ok(adminPlatformService.allEvents());
    }

    @DeleteMapping("/events/{id}")
    public ResponseEntity<Void> cancelEvent(@PathVariable Long id, @AuthenticationPrincipal UserDetails admin) {
        adminPlatformService.deleteEvent(id, admin);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/events/{id}/moderate")
    public ResponseEntity<Void> moderate(@PathVariable Long id,
                                         @RequestBody(required = false) Map<String, String> body,
                                         @AuthenticationPrincipal UserDetails admin) {
        String replacement = body != null ? body.get("replacement") : null;
        adminPlatformService.moderateEventDescription(id, replacement, admin);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/scans")
    public ResponseEntity<Page<ScanLogDto>> scans(Pageable pageable) {
        Page<Scan> page = adminPlatformService.pageScans(pageable);
        return ResponseEntity.ok(page.map(s -> new ScanLogDto(
                s.getId(),
                s.getTicket().getId(),
                s.getTicket().getEvent().getTitle(),
                s.getScanner().getName(),
                s.getScanner().getEmail(),
                s.getVerificationStatus(),
                s.getScanTime())));
    }

    @GetMapping("/payments")
    public ResponseEntity<Page<PaymentTransactionResponse>> payments(Pageable pageable) {
        return ResponseEntity.ok(adminPlatformService.pagePayments(pageable)
                .map(paymentService::toTransactionResponse));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<?> auditLogs(Pageable pageable) {
        return ResponseEntity.ok(auditLogService.page(pageable));
    }
}
