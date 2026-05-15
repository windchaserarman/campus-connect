package com.campusconnect.repository;

import com.campusconnect.entity.Scan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Repository
public interface ScanRepository extends JpaRepository<Scan, Long> {
    List<Scan> findByScanner_Id(Long scannerId);
    List<Scan> findByTicketIdAndVerificationStatus(Long ticketId, String verificationStatus);
    List<Scan> findByTicketIdOrderByScanTimeDesc(Long ticketId);

    Page<Scan> findAllByOrderByScanTimeDesc(Pageable pageable);

    long countByVerificationStatus(String verificationStatus);
}
