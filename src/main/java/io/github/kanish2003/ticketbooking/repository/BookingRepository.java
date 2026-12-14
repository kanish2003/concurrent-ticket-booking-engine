package io.github.kanish2003.ticketbooking.repository;

import io.github.kanish2003.ticketbooking.entity.Booking;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

    Page<Booking> findByUserId(UUID userId, Pageable pageable);

    Optional<Booking> findByPaymentId(UUID paymentId);
}
