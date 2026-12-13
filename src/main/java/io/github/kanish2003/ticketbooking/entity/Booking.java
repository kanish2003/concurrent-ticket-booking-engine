package io.github.kanish2003.ticketbooking.entity;

import io.github.kanish2003.ticketbooking.enums.BookingStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Entity
@Table(name = "booking")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Booking {

    /** Unique identifier for this booking (UUID). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** Short human-readable booking reference (e.g., 8 alphanumeric characters). Unique. */
    @Column(name = "reference", nullable = false, unique = true, length = 16)
    private String reference;

    /** ID of the User who owns this booking (UUID). */
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    /** ID of the Hold this booking was created from (UUID). One booking per hold. */
    @Column(name = "hold_id", nullable = false, unique = true)
    private UUID holdId;

    /** ID of the Show being attended (UUID). */
    @Column(name = "show_id", nullable = false)
    private UUID showId;

    /** ID of the succeeded Payment that paid for this booking (UUID). One booking per payment. */
    @Column(name = "payment_id", nullable = false, unique = true)
    private UUID paymentId;

    /** Total amount paid (non-negative). */
    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    /** Lifecycle state: CONFIRMED or CANCELLED. */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BookingStatus status;

    /** Optimistic locking version (managed by JPA) to protect concurrent state transitions. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    /** UTC timestamp when this booking was created. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Tickets belonging to this booking (1 to 6), loaded via ticket.booking_id.
     * Read-only: tickets are linked to a booking by setting Ticket.bookingId.
     */
    @OneToMany(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", insertable = false, updatable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Ticket> tickets = new ArrayList<>();
}
