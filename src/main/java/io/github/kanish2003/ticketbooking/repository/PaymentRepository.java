package io.github.kanish2003.ticketbooking.repository;

import io.github.kanish2003.ticketbooking.entity.Payment;
import io.github.kanish2003.ticketbooking.enums.PaymentStatus;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    boolean existsByHoldIdAndStatusIn(UUID holdId, Collection<PaymentStatus> statuses);
}
