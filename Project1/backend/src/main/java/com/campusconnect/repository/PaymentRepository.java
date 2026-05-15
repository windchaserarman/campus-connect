package com.campusconnect.repository;

import com.campusconnect.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByUser_Id(Long userId);

    List<Payment> findByEvent_Id(Long eventId);

    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

    /**
     * Latest-first list for the signed-in user's payment history screen.
     */
    List<Payment> findByUser_IdOrderByCreatedAtDesc(Long userId);

    Page<Payment> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("select coalesce(sum(p.amount),0) from Payment p where p.paymentStatus = :st")
    BigDecimal sumAmountByPaymentStatus(@Param("st") String st);

    @Query("select coalesce(sum(p.amount),0) from Payment p join p.event e where p.paymentStatus = 'PAID' and e.club.id = :clubId")
    BigDecimal sumPaidForClubEvents(@Param("clubId") Long clubId);
}
