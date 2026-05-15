package com.campusconnect.service;

import com.campusconnect.dto.AttendeeRow;
import com.campusconnect.dto.ClubDashboardSummary;
import com.campusconnect.dto.ClubMeResponse;
import com.campusconnect.dto.EventPublicDto;
import com.campusconnect.dto.EventUpsertRequest;
import com.campusconnect.entity.Club;
import com.campusconnect.entity.Event;
import com.campusconnect.entity.EventImage;
import com.campusconnect.entity.User;
import com.campusconnect.repository.ClubRepository;
import com.campusconnect.repository.EventImageRepository;
import com.campusconnect.repository.EventRepository;
import com.campusconnect.repository.PaymentRepository;
import com.campusconnect.repository.TicketRepository;
import com.campusconnect.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.StringWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ClubOrganizerService {

    private final UserRepository userRepository;
    private final ClubRepository clubRepository;
    private final EventRepository eventRepository;
    private final TicketRepository ticketRepository;
    private final EventImageRepository eventImageRepository;
    private final PaymentRepository paymentRepository;
    private final EventService eventService;
    private final AuditLogService auditLogService;

    public ClubOrganizerService(UserRepository userRepository,
                                ClubRepository clubRepository,
                                EventRepository eventRepository,
                                TicketRepository ticketRepository,
                                EventImageRepository eventImageRepository,
                                PaymentRepository paymentRepository,
                                EventService eventService,
                                AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.clubRepository = clubRepository;
        this.eventRepository = eventRepository;
        this.ticketRepository = ticketRepository;
        this.eventImageRepository = eventImageRepository;
        this.paymentRepository = paymentRepository;
        this.eventService = eventService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public Optional<ClubMeResponse> clubMe(UserDetails userDetails) {
        User u = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        if (!"CLUB".equals(u.getRole())) {
            return Optional.empty();
        }
        return clubRepository.findFirstByOrganizer_Id(u.getId())
                .map(c -> new ClubMeResponse(
                        c.getId(),
                        c.getClubName(),
                        c.getDescription(),
                        c.getApprovalStatus(),
                        c.getLogoUrl(),
                        c.getOrganizer().getId()));
    }

    @Transactional(readOnly = true)
    public ClubDashboardSummary dashboard(UserDetails userDetails) {
        Club club = resolveClub(userDetails);
        int events = eventRepository.findByClubId(club.getId()).size();
        long sold = ticketRepository.countByEvent_Club_Id(club.getId());
        BigDecimal revenue = paymentRepository.sumPaidForClubEvents(club.getId());
        if (revenue == null) {
            revenue = BigDecimal.ZERO;
        }
        int upcoming = (int) eventRepository.findByClubId(club.getId()).stream()
                .filter(e -> e.getEventDate() != null && !e.getEventDate().isBefore(LocalDate.now()))
                .filter(e -> !"CANCELLED".equals(e.getEventStatus()))
                .count();
        return new ClubDashboardSummary(events, sold, revenue, upcoming);
    }

    @Transactional(readOnly = true)
    public List<EventPublicDto> myEvents(UserDetails userDetails) {
        Club club = resolveClub(userDetails);
        return eventRepository.findByClubId(club.getId()).stream()
                .map(eventService::toDto)
                .toList();
    }

    @Transactional
    public EventPublicDto createEvent(UserDetails userDetails, EventUpsertRequest req) {
        Club club = resolveApprovedClub(userDetails);
        Event e = new Event();
        e.setClub(club);
        applyUpsert(e, req);
        if (e.getEventStatus() == null || e.getEventStatus().isBlank()) {
            e.setEventStatus("UPCOMING");
        }
        e.setUpdatedAt(LocalDateTime.now());
        Event saved = eventRepository.save(e);
        User actor = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        auditLogService.record(actor, "EVENT_CREATE", "EVENT", saved.getId(), saved.getTitle());
        return eventService.toDto(saved);
    }

    @Transactional
    public EventPublicDto updateEvent(UserDetails userDetails, Long eventId, EventUpsertRequest req) {
        Club club = resolveApprovedClub(userDetails);
        Event e = eventService.fetchEntityByIdForClub(eventId, club.getId());
        applyUpsert(e, req);
        if (req.getEventStatus() != null && !req.getEventStatus().isBlank()) {
            e.setEventStatus(req.getEventStatus().trim().toUpperCase());
        }
        e.setUpdatedAt(LocalDateTime.now());
        Event saved = eventRepository.save(e);
        User actor = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        auditLogService.record(actor, "EVENT_UPDATE", "EVENT", saved.getId(), saved.getTitle());
        return eventService.toDto(saved);
    }

    @Transactional
    public void deleteEvent(UserDetails userDetails, Long eventId) {
        Club club = resolveClub(userDetails);
        Event e = eventService.fetchEntityByIdForClub(eventId, club.getId());
        e.setEventStatus("CANCELLED");
        e.setUpdatedAt(LocalDateTime.now());
        eventRepository.save(e);
        User actor = userRepository.findByEmail(userDetails.getUsername()).orElseThrow();
        auditLogService.record(actor, "EVENT_CANCEL", "EVENT", e.getId(), e.getTitle());
    }

    @Transactional(readOnly = true)
    public List<AttendeeRow> attendees(UserDetails userDetails, Long eventId) {
        Club club = resolveClub(userDetails);
        eventService.fetchEntityByIdForClub(eventId, club.getId());
        return ticketRepository.findByEvent_Id(eventId).stream()
                .map(t -> new AttendeeRow(
                        t.getId(),
                        t.getTicketUid(),
                        t.getUser().getName(),
                        t.getUser().getEmail(),
                        t.getTicketStatus()))
                .toList();
    }

    @Transactional(readOnly = true)
    public byte[] exportAttendeesCsv(UserDetails userDetails, Long eventId) {
        List<AttendeeRow> rows = attendees(userDetails, eventId);
        StringWriter sw = new StringWriter();
        sw.write("ticketId,ticketUid,attendeeName,attendeeEmail,status\n");
        for (AttendeeRow r : rows) {
            sw.write(String.join(",",
                    String.valueOf(r.ticketId()),
                    csvEscape(r.ticketUid()),
                    csvEscape(r.attendeeName()),
                    csvEscape(r.attendeeEmail()),
                    csvEscape(r.ticketStatus())));
            sw.write("\n");
        }
        return sw.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Transactional
    public void updateLogo(UserDetails userDetails, String logoDataUrl) {
        Club club = resolveClub(userDetails);
        club.setLogoUrl(logoDataUrl);
        clubRepository.save(club);
    }

    @Transactional
    public void addEventImage(UserDetails userDetails, Long eventId, String imageDataUrl, int sortOrder) {
        Club club = resolveClub(userDetails);
        Event e = eventService.fetchEntityByIdForClub(eventId, club.getId());
        EventImage img = new EventImage();
        img.setEvent(e);
        img.setImageDataUrl(imageDataUrl);
        img.setSortOrder(sortOrder);
        eventImageRepository.save(img);
    }

    private static String csvEscape(String s) {
        if (s == null) {
            return "";
        }
        String t = s.replace("\"", "\"\"");
        if (t.contains(",") || t.contains("\"") || t.contains("\n")) {
            return "\"" + t + "\"";
        }
        return t;
    }

    private void applyUpsert(Event e, EventUpsertRequest req) {
        e.setTitle(req.getTitle().trim());
        e.setDescription(req.getDescription());
        e.setCategory(req.getCategory());
        e.setVenue(req.getVenue());
        e.setEventDate(req.getEventDate());
        e.setEventTime(req.getEventTime());
        e.setTicketPrice(req.getTicketPrice() != null ? req.getTicketPrice() : BigDecimal.ZERO);
        e.setMaxSeats(req.getMaxSeats() != null ? req.getMaxSeats() : 0);
        e.setPoster(req.getPoster());
    }

    private User requireUser(UserDetails ud) {
        return userRepository.findByEmail(ud.getUsername()).orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    private Club resolveClub(UserDetails ud) {
        User u = requireUser(ud);
        if (!"CLUB".equals(u.getRole())) {
            throw new IllegalArgumentException("Club organizer role required");
        }
        return clubRepository.findFirstByOrganizer_Id(u.getId())
                .orElseThrow(() -> new IllegalStateException("No club profile found for this account"));
    }

    private Club resolveApprovedClub(UserDetails ud) {
        Club c = resolveClub(ud);
        if (!"APPROVED".equals(c.getApprovalStatus())) {
            throw new IllegalStateException("Your club must be approved by an administrator before managing events.");
        }
        return c;
    }
}
