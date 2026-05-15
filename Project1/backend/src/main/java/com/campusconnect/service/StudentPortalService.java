package com.campusconnect.service;

import com.campusconnect.dto.StudentDashboardSummary;
import com.campusconnect.entity.User;
import com.campusconnect.repository.TicketRepository;
import com.campusconnect.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class StudentPortalService {

    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final NotificationService notificationService;

    public StudentPortalService(UserRepository userRepository,
                                TicketRepository ticketRepository,
                                NotificationService notificationService) {
        this.userRepository = userRepository;
        this.ticketRepository = ticketRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public StudentDashboardSummary dashboard(UserDetails userDetails) {
        User u = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        long active = ticketRepository.findByUser_Id(u.getId()).stream()
                .filter(t -> "VALID".equals(t.getTicketStatus()))
                .count();
        long upcoming = ticketRepository.findByUser_Id(u.getId()).stream()
                .filter(t -> "VALID".equals(t.getTicketStatus()) || "USED".equals(t.getTicketStatus()))
                .filter(t -> t.getEvent().getEventDate() != null && !t.getEvent().getEventDate().isBefore(LocalDate.now()))
                .count();
        long unread = notificationService.unreadCount(u.getId());
        return new StudentDashboardSummary(active, upcoming, unread);
    }
}
