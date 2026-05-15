package com.campusconnect.controller;

import com.campusconnect.dto.*;
import com.campusconnect.service.ClubOrganizerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/club")
@org.springframework.security.access.prepost.PreAuthorize("hasRole('CLUB')")
public class ClubOrganizerController {

    private final ClubOrganizerService clubOrganizerService;

    public ClubOrganizerController(ClubOrganizerService clubOrganizerService) {
        this.clubOrganizerService = clubOrganizerService;
    }

    @GetMapping("/me")
    public ResponseEntity<ClubMeResponse> me(@AuthenticationPrincipal UserDetails user) {
        return clubOrganizerService.clubMe(user)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/dashboard/summary")
    public ResponseEntity<ClubDashboardSummary> dashboard(@AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(clubOrganizerService.dashboard(user));
    }

    @GetMapping("/events")
    public ResponseEntity<List<EventPublicDto>> myEvents(@AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(clubOrganizerService.myEvents(user));
    }

    @PostMapping("/events")
    public ResponseEntity<EventPublicDto> create(@AuthenticationPrincipal UserDetails user,
                                                 @Valid @RequestBody EventUpsertRequest body) {
        return ResponseEntity.ok(clubOrganizerService.createEvent(user, body));
    }

    @PutMapping("/events/{id}")
    public ResponseEntity<EventPublicDto> update(@AuthenticationPrincipal UserDetails user,
                                                 @PathVariable Long id,
                                                 @Valid @RequestBody EventUpsertRequest body) {
        return ResponseEntity.ok(clubOrganizerService.updateEvent(user, id, body));
    }

    @DeleteMapping("/events/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserDetails user, @PathVariable Long id) {
        clubOrganizerService.deleteEvent(user, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/events/{id}/attendees")
    public ResponseEntity<List<AttendeeRow>> attendees(@AuthenticationPrincipal UserDetails user,
                                                        @PathVariable Long id) {
        return ResponseEntity.ok(clubOrganizerService.attendees(user, id));
    }

    @GetMapping("/events/{id}/attendees/export")
    public ResponseEntity<byte[]> export(@AuthenticationPrincipal UserDetails user, @PathVariable Long id) {
        byte[] csv = clubOrganizerService.exportAttendeesCsv(user, id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"attendees-" + id + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @PatchMapping("/logo")
    public ResponseEntity<Void> logo(@AuthenticationPrincipal UserDetails user,
                                     @RequestBody Map<String, String> body) {
        String data = body.get("logoDataUrl");
        if (data == null || data.isBlank()) {
            throw new IllegalArgumentException("logoDataUrl is required");
        }
        clubOrganizerService.updateLogo(user, data);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/events/{id}/images")
    public ResponseEntity<Void> addImage(@AuthenticationPrincipal UserDetails user,
                                         @PathVariable Long id,
                                         @RequestBody Map<String, Object> body) {
        String dataUrl = (String) body.get("imageDataUrl");
        if (dataUrl == null || dataUrl.isBlank()) {
            throw new IllegalArgumentException("imageDataUrl is required");
        }
        int sort = body.get("sortOrder") instanceof Number n ? n.intValue() : 0;
        clubOrganizerService.addEventImage(user, id, dataUrl, sort);
        return ResponseEntity.noContent().build();
    }
}
