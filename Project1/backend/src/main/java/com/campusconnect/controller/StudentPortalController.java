package com.campusconnect.controller;

import com.campusconnect.dto.StudentDashboardSummary;
import com.campusconnect.dto.TicketResponse;
import com.campusconnect.service.StudentPortalService;
import com.campusconnect.service.TicketService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/student")
@org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('STUDENT','ADMIN')")
public class StudentPortalController {

    private final StudentPortalService studentPortalService;
    private final TicketService ticketService;

    public StudentPortalController(StudentPortalService studentPortalService, TicketService ticketService) {
        this.studentPortalService = studentPortalService;
        this.ticketService = ticketService;
    }

    @GetMapping("/dashboard/summary")
    public ResponseEntity<StudentDashboardSummary> dashboard(@AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(studentPortalService.dashboard(user));
    }

    @PutMapping("/tickets/{id}/cancel")
    public ResponseEntity<TicketResponse> cancel(@AuthenticationPrincipal UserDetails user, @PathVariable Long id) {
        return ResponseEntity.ok(ticketService.cancelTicket(id, user));
    }
}
