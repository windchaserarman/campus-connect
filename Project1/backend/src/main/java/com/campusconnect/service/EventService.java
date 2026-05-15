package com.campusconnect.service;

import com.campusconnect.dto.EventPublicDto;
import com.campusconnect.entity.Event;
import com.campusconnect.repository.EventRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class EventService {

    private final EventRepository eventRepository;

    public EventService(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Transactional(readOnly = true)
    public List<EventPublicDto> searchPublic(
            String category,
            Long clubId,
            LocalDate from,
            LocalDate to,
            Boolean freeOnly,
            String eventStatus,
            String search) {
        return eventRepository.findAll(
                        EventSpecifications.publicDiscovery(category, clubId, from, to, freeOnly, eventStatus, search),
                        Sort.by(Sort.Direction.ASC, "eventDate").and(Sort.by("eventTime"))
                ).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public EventPublicDto fetchPublicById(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Event not found"));
        if (!"APPROVED".equals(event.getClub().getApprovalStatus())) {
            throw new IllegalArgumentException("Event not available");
        }
        if ("CANCELLED".equals(event.getEventStatus())) {
            throw new IllegalArgumentException("Event was cancelled");
        }
        return toDto(event);
    }

    @Transactional(readOnly = true)
    public Event fetchEntityById(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Event not found"));
    }

    @Transactional(readOnly = true)
    public Event fetchEntityByIdForClub(Long id, Long clubId) {
        Event event = fetchEntityById(id);
        if (!event.getClub().getId().equals(clubId)) {
            throw new IllegalArgumentException("Event does not belong to your club");
        }
        return event;
    }

    public EventPublicDto toDto(Event e) {
        BigDecimal price = e.getTicketPrice() != null ? e.getTicketPrice() : BigDecimal.ZERO;
        return new EventPublicDto(
                e.getId(),
                e.getTitle(),
                e.getDescription(),
                e.getCategory(),
                e.getVenue(),
                e.getEventDate(),
                e.getEventTime(),
                price,
                e.getMaxSeats(),
                e.getPoster(),
                e.getClub().getId(),
                e.getClub().getClubName(),
                e.getEventStatus(),
                price.compareTo(BigDecimal.ZERO) <= 0
        );
    }
}
