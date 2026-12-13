package io.github.kanish2003.ticketbooking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "show")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Show {

    /** Unique identifier for this scheduled show (UUID). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** ID of the Event being performed (UUID). */
    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    /** ID of the Venue hosting this show (UUID). */
    @Column(name = "venue_id", nullable = false)
    private UUID venueId;

    /** ID of the SeatArrangement used for this show; must belong to venueId. */
    @Column(name = "seat_arrangement_id", nullable = false)
    private UUID seatArrangementId;

    /** UTC start date and time of the show. */
    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    /** UTC timestamp when this show was created. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
