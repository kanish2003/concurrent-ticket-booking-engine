package io.github.kanish2003.ticketbooking.repository;

import io.github.kanish2003.ticketbooking.entity.Seat;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatRepository extends JpaRepository<Seat, UUID> {

    List<Seat> findByShowIdOrderBySectionAscExternalIdAsc(UUID showId);
}
