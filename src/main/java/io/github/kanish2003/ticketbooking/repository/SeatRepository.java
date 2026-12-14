package io.github.kanish2003.ticketbooking.repository;

import io.github.kanish2003.ticketbooking.entity.Seat;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SeatRepository extends JpaRepository<Seat, UUID> {

    List<Seat> findByShowIdOrderBySectionAscExternalIdAsc(UUID showId);

    List<Seat> findByHoldIdOrderBySectionAscExternalIdAsc(UUID holdId);

    /**
     * Acquires row-level FOR UPDATE locks on the requested seats in deterministic ID order
     * to prevent deadlocks when concurrent holds overlap on a subset of seats.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Seat s WHERE s.showId = :showId AND s.id IN :seatIds ORDER BY s.id ASC")
    List<Seat> findAllForUpdateByShowIdAndIdIn(
            @Param("showId") UUID showId,
            @Param("seatIds") Collection<UUID> seatIds
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Seat s WHERE s.holdId = :holdId ORDER BY s.id ASC")
    List<Seat> findAllForUpdateByHoldId(@Param("holdId") UUID holdId);
}
