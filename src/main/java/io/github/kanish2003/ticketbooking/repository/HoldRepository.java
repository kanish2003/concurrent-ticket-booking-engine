package io.github.kanish2003.ticketbooking.repository;

import io.github.kanish2003.ticketbooking.entity.Hold;
import io.github.kanish2003.ticketbooking.enums.HoldStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HoldRepository extends JpaRepository<Hold, UUID> {

    boolean existsByUserIdAndShowIdAndStatusIn(UUID userId, UUID showId, Collection<HoldStatus> statuses);

    List<Hold> findByStatusAndExpiresAtBefore(HoldStatus status, Instant cutoff);
}
