package io.github.kanish2003.ticketbooking.entity;

import io.github.kanish2003.ticketbooking.enums.TicketStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "ticket")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Ticket {

    /** Unique identifier for this ticket (UUID). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** ID of the Booking this ticket belongs to (UUID). */
    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;

    /** ID of the Event for this ticket (UUID). */
    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    /** ID of the Show for this ticket (UUID). */
    @Column(name = "show_id", nullable = false)
    private UUID showId;

    /** ID of the Seat assigned to this ticket (UUID). */
    @Column(name = "seat_id", nullable = false)
    private UUID seatId;

    /** Price paid for this seat (non-negative). */
    @Column(name = "price_paid", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePaid;

    /** Lifecycle state: ACTIVE or CANCELLED. Only one ACTIVE ticket is allowed per seat per show. */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TicketStatus status;

    /** UTC timestamp when this ticket was created. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
