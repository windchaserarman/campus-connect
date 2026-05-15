package com.campusconnect.controller;

import com.campusconnect.entity.EventCategory;
import com.campusconnect.repository.EventCategoryRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/public/event-categories")
public class PublicEventCategoryController {

    private final EventCategoryRepository eventCategoryRepository;

    public PublicEventCategoryController(EventCategoryRepository eventCategoryRepository) {
        this.eventCategoryRepository = eventCategoryRepository;
    }

    @GetMapping
    public ResponseEntity<List<EventCategory>> list() {
        return ResponseEntity.ok(eventCategoryRepository.findAllByOrderByNameAsc());
    }
}
