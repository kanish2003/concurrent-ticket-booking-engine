package io.github.kanish2003.ticketbooking.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "seat_arrangement")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SeatArrangement {

    /** Unique identifier for this seat arrangement (UUID). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** ID of the Venue that owns this layout (UUID). */
    @Column(name = "venue_id", nullable = false)
    private UUID venueId;

    /** Normalized geometry JSON (v1) describing canvas, landmarks, and clickable seat coordinates. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "blueprint", nullable = false, columnDefinition = "jsonb")
    private JsonNode blueprint;

    /** UTC timestamp when this seat arrangement was created. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
