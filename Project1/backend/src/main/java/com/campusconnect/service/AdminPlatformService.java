package com.campusconnect.service;

import com.campusconnect.dto.AdminDashboardSummary;
import com.campusconnect.dto.UserResponse;
import com.campusconnect.entity.Club;
import com.campusconnect.entity.Event;
import com.campusconnect.entity.Payment;
import com.campusconnect.entity.Scan;
import com.campusconnect.entity.User;
import com.campusconnect.repository.ClubRepository;
import com.campusconnect.repository.EventRepository;
import com.campusconnect.repository.PaymentRepository;
import com.campusconnect.repository.ScanRepository;
import com.campusconnect.repository.TicketRepository;
import com.campusconnect.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AdminPlatformService {

    private final UserRepository userRepository;
    private final ClubRepository clubRepository;
    private final EventRepository eventRepository;
    private final TicketRepository ticketRepository;
    private final PaymentRepository paymentRepository;
    private final ScanRepository scanRepository;
    private final AuditLogService auditLogService;

    public AdminPlatformService(UserRepository userRepository,
                                ClubRepository clubRepository,
                                EventRepository eventRepository,
                                TicketRepository ticketRepository,
                                PaymentRepository paymentRepository,
                                ScanRepository scanRepository,
                                AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.clubRepository = clubRepository;
        this.eventRepository = eventRepository;
        this.ticketRepository = ticketRepository;
        this.paymentRepository = paymentRepository;
        this.scanRepository = scanRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public AdminDashboardSummary dashboard() {
        BigDecimal revenue = paymentRepository.sumAmountByPaymentStatus("PAID");
        if (revenue == null) {
            revenue = BigDecimal.ZERO;
        }
        return new AdminDashboardSummary(
                userRepository.count(),
                clubRepository.count(),
                eventRepository.count(),
                ticketRepository.count(),
                revenue,
                scanRepository.countByVerificationStatus("SUCCESS"));
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> listUsers(Pageable pageable) {
        return userRepository.findAllByOrderByIdAsc(pageable)
                .map(u -> new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole()));
    }

    @Transactional
    public void updateUserRole(Long userId, String role, UserDetails admin) {
        User u = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
        if ("ADMIN".equalsIgnoreCase(role)) {
            throw new IllegalArgumentException("Cannot assign ADMIN through this endpoint");
        }
        u.setRole(role.trim().toUpperCase());
        userRepository.save(u);
        User actor = userRepository.findByEmail(admin.getUsername()).orElseThrow();
        auditLogService.record(actor, "USER_ROLE_UPDATE", "USER", u.getId(), role);
    }

    @Transactional
    public void deleteUser(Long userId, UserDetails admin) {
        User u = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("User not found"));
        if ("ADMIN".equals(u.getRole())) {
            throw new IllegalArgumentException("Cannot delete an administrator");
        }
        User actor = userRepository.findByEmail(admin.getUsername()).orElseThrow();
        auditLogService.record(actor, "USER_DELETE", "USER", u.getId(), u.getEmail());
        userRepository.delete(u);
    }

    @Transactional(readOnly = true)
    public List<Club> pendingClubs() {
        return clubRepository.findByApprovalStatusOrderByCreatedAtAsc("PENDING");
    }

    @Transactional(readOnly = true)
    public List<Club> allClubs() {
        return clubRepository.findAll();
    }

    @Transactional
    public void approveClub(Long clubId, UserDetails admin) {
        Club c = clubRepository.findById(clubId).orElseThrow(() -> new IllegalArgumentException("Club not found"));
        c.setApprovalStatus("APPROVED");
        clubRepository.save(c);
        User actor = userRepository.findByEmail(admin.getUsername()).orElseThrow();
        auditLogService.record(actor, "CLUB_APPROVE", "CLUB", c.getId(), c.getClubName());
    }

    @Transactional
    public void rejectClub(Long clubId, UserDetails admin) {
        Club c = clubRepository.findById(clubId).orElseThrow(() -> new IllegalArgumentException("Club not found"));
        c.setApprovalStatus("REJECTED");
        clubRepository.save(c);
        User actor = userRepository.findByEmail(admin.getUsername()).orElseThrow();
        auditLogService.record(actor, "CLUB_REJECT", "CLUB", c.getId(), c.getClubName());
    }

    @Transactional(readOnly = true)
    public List<Event> allEvents() {
        return eventRepository.findAll();
    }

    @Transactional
    public void deleteEvent(Long eventId, UserDetails admin) {
        Event e = eventRepository.findById(eventId).orElseThrow(() -> new IllegalArgumentException("Event not found"));
        User actor = userRepository.findByEmail(admin.getUsername()).orElseThrow();
        auditLogService.record(actor, "ADMIN_EVENT_CANCEL", "EVENT", e.getId(), e.getTitle());
        e.setEventStatus("CANCELLED");
        e.setUpdatedAt(java.time.LocalDateTime.now());
        eventRepository.save(e);
    }

    @Transactional
    public void moderateEventDescription(Long eventId, String replacement, UserDetails admin) {
        Event e = eventRepository.findById(eventId).orElseThrow(() -> new IllegalArgumentException("Event not found"));
        String text = replacement != null && !replacement.isBlank()
                ? replacement
                : "[This content was removed by a moderator.]";
        e.setDescription(text);
        e.setUpdatedAt(java.time.LocalDateTime.now());
        eventRepository.save(e);
        User actor = userRepository.findByEmail(admin.getUsername()).orElseThrow();
        auditLogService.record(actor, "EVENT_MODERATE", "EVENT", e.getId(), text);
    }

    @Transactional(readOnly = true)
    public Page<Scan> pageScans(Pageable pageable) {
        return scanRepository.findAllByOrderByScanTimeDesc(pageable);
    }

    @Transactional(readOnly = true)
    public Page<Payment> pagePayments(Pageable pageable) {
        return paymentRepository.findAllByOrderByCreatedAtDesc(pageable);
    }
}
