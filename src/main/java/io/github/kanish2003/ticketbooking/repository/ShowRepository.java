package io.github.kanish2003.ticketbooking.repository;

import io.github.kanish2003.ticketbooking.entity.Show;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShowRepository extends JpaRepository<Show, UUID> {

    @Query("""
            SELECT s FROM Show s
            WHERE s.eventId = :eventId
              AND (CAST(:cityPattern AS string) IS NULL OR EXISTS (
                  SELECT 1 FROM Venue v, City c
                  WHERE v.id = s.venueId
                    AND c.id = v.cityId
                    AND LOWER(c.name) LIKE :cityPattern
              ))
              AND (CAST(:fromInstant AS timestamp) IS NULL OR s.startsAt >= :fromInstant)
              AND (CAST(:toInstant AS timestamp) IS NULL OR s.startsAt < :toInstant)
            """)
    Page<Show> findByEventIdWithFilters(
            @Param("eventId") UUID eventId,
            @Param("cityPattern") String cityPattern,
            @Param("fromInstant") Instant fromInstant,
            @Param("toInstant") Instant toInstant,
            Pageable pageable
    );
}
