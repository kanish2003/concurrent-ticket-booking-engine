package io.github.kanish2003.ticketbooking.repository;

import io.github.kanish2003.ticketbooking.entity.Event;
import io.github.kanish2003.ticketbooking.enums.EventStatus;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, UUID> {

    @Query("""
            SELECT e FROM Event e
            WHERE (CAST(:queryPattern AS string) IS NULL OR LOWER(e.name) LIKE :queryPattern)
              AND (:status IS NULL OR e.status = :status)
              AND (CAST(:locationPattern AS string) IS NULL OR EXISTS (
                  SELECT 1 FROM Show s, Venue v, City c, Country co
                  WHERE s.eventId = e.id
                    AND v.id = s.venueId
                    AND c.id = v.cityId
                    AND co.id = c.countryId
                    AND (
                        LOWER(c.name) LIKE :locationPattern
                        OR LOWER(COALESCE(c.state, '')) LIKE :locationPattern
                        OR LOWER(co.name) LIKE :locationPattern
                    )
              ))
            """)
    Page<Event> searchEvents(
            @Param("queryPattern") String queryPattern,
            @Param("status") EventStatus status,
            @Param("locationPattern") String locationPattern,
            Pageable pageable
    );
}
