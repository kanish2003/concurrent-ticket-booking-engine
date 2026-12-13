package io.github.kanish2003.ticketbooking.entity;

import io.github.kanish2003.ticketbooking.enums.SeatStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "seat",
        uniqueConstraints = @UniqueConstraint(name = "uk_seat_show_external", columnNames = {"show_id", "external_id"})
)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Seat {

    /** Unique identifier for this show-specific seat row (UUID). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** ID of the Show this seat belongs to (UUID). */
    @Column(name = "show_id", nullable = false)
    private UUID showId;

    /** Unique seat number/code within the venue/show, matching blueprint.seats[].externalId (e.g., "AA-1", "N-1", "BOX-5"). */
    @Column(name = "external_id", nullable = false, length = 64)
    private String externalId;

    /** Free-text section/stand name using the venue's own convention (e.g., "FRONT STALLS", "BLOCK N"). */
    @Column(name = "section", nullable = false, length = 64)
    private String section;

    /** Non-negative ticket price for this seat (e.g., 1499.00). */
    @Column(name = "price", nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    /** Live availability state: AVAILABLE, HELD, or BOOKED. */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SeatStatus status;

    /** ID of the Hold currently holding/booking this seat, or null when AVAILABLE. */
    @Column(name = "hold_id")
    private UUID holdId;
}
