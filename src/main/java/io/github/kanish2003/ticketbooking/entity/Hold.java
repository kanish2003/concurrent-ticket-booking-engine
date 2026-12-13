package io.github.kanish2003.ticketbooking.entity;

import io.github.kanish2003.ticketbooking.enums.HoldStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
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
@Table(name = "hold")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Hold {

    /** Unique identifier for this hold (UUID). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** ID of the User who holds the seats (UUID). */
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    /** ID of the Show the seats are held for (UUID). */
    @Column(name = "show_id", nullable = false)
    private UUID showId;

    /** Lifecycle state of the hold: ACTIVE, PAYMENT_IN_PROGRESS, EXPIRED, or CONFIRMED. */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private HoldStatus status;

    /** Sum of the seat prices at hold creation (non-negative). */
    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    /** UTC instant when the hold expires (creation time plus 5 minutes). */
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    /** UTC timestamp when this hold was created. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Seats currently linked to this hold (1 to 6), loaded via seat.hold_id.
     * Read-only: seats are linked to a hold by setting Seat.holdId, not through this list.
     */
    @OneToMany(fetch = FetchType.LAZY)
    @JoinColumn(name = "hold_id", insertable = false, updatable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Seat> seats = new ArrayList<>();
}
