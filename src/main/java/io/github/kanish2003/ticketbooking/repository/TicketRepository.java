package io.github.kanish2003.ticketbooking.repository;

import io.github.kanish2003.ticketbooking.entity.Ticket;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {

    List<Ticket> findByBookingIdOrderByCreatedAtAsc(UUID bookingId);
}
