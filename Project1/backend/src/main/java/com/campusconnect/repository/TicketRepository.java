package com.campusconnect.repository;

import com.campusconnect.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {
    Optional<Ticket> findByTicketUid(String ticketUid);

    List<Ticket> findByUser_Id(Long userId);

    List<Ticket> findByEvent_Id(Long eventId);

    long countByEvent_Id(Long eventId);

    long countByEvent_Club_Id(Long clubId);
}
