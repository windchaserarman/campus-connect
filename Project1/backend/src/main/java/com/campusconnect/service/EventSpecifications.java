package com.campusconnect.service;

import com.campusconnect.entity.Event;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class EventSpecifications {

    private EventSpecifications() {
    }

    public static Specification<Event> publicDiscovery(
            String category,
            Long clubId,
            LocalDate from,
            LocalDate to,
            Boolean freeOnly,
            String eventStatus,
            String search) {
        return (root, query, cb) -> {
            var p = cb.conjunction();
            var clubJoin = root.join("club", JoinType.INNER);
            p = cb.and(p, cb.equal(clubJoin.get("approvalStatus"), "APPROVED"));
            p = cb.and(p, cb.notEqual(root.get("eventStatus"), "CANCELLED"));

            if (category != null && !category.isBlank()) {
                p = cb.and(p, cb.like(cb.lower(root.get("category")), "%" + category.trim().toLowerCase() + "%"));
            }
            if (clubId != null) {
                p = cb.and(p, cb.equal(clubJoin.get("id"), clubId));
            }
            if (from != null) {
                p = cb.and(p, cb.greaterThanOrEqualTo(root.get("eventDate"), from));
            }
            if (to != null) {
                p = cb.and(p, cb.lessThanOrEqualTo(root.get("eventDate"), to));
            }
            if (Boolean.TRUE.equals(freeOnly)) {
                p = cb.and(p, cb.equal(root.get("ticketPrice"), BigDecimal.ZERO));
            }
            if (eventStatus != null && !eventStatus.isBlank()) {
                p = cb.and(p, cb.equal(root.get("eventStatus"), eventStatus));
            }
            if (search != null && !search.isBlank()) {
                String s = "%" + search.trim().toLowerCase() + "%";
                p = cb.and(p, cb.or(
                        cb.like(cb.lower(root.get("title")), s),
                        cb.like(cb.lower(root.get("description")), s)
                ));
            }
            return p;
        };
    }
}
