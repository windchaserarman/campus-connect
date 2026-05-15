package com.campusconnect.repository;

import com.campusconnect.entity.EventImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventImageRepository extends JpaRepository<EventImage, Long> {
    List<EventImage> findByEvent_IdOrderBySortOrderAsc(Long eventId);

    void deleteByEvent_Id(Long eventId);
}
