package com.campusconnect.controller;

import com.campusconnect.dto.EventPublicDto;
import com.campusconnect.service.EventService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/public/events")
public class PublicEventController {

    private final EventService eventService;

    public PublicEventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public ResponseEntity<List<EventPublicDto>> search(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Long clubId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Boolean freeOnly,
            @RequestParam(required = false) String eventStatus,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(eventService.searchPublic(category, clubId, from, to, freeOnly, eventStatus, search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventPublicDto> get(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.fetchPublicById(id));
    }
}
