package io.github.kanish2003.ticketbooking.repository;

import io.github.kanish2003.ticketbooking.entity.SeatArrangement;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatArrangementRepository extends JpaRepository<SeatArrangement, UUID> {
}
