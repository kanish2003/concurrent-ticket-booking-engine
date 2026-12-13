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
@Table(name = "venue")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Venue {

    /** Unique identifier for this venue (UUID). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** Display name of the venue (e.g., "DY Patil Stadium", "Wankhede Stadium"). */
    @Column(name = "name", nullable = false, length = 200)
    private String name;

    /** Primary street address line. */
    @Column(name = "address_line1", nullable = false, length = 200)
    private String addressLine1;

    /** Optional secondary address line (e.g., area, landmark). */
    @Column(name = "address_line2", length = 200)
    private String addressLine2;

    /** Optional third address line. */
    @Column(name = "address_line3", length = 200)
    private String addressLine3;

    /** ID of the City where the venue is located (UUID); state and Country are reached through City. */
    @Column(name = "city_id", nullable = false)
    private UUID cityId;

    /** Postal / PIN code of the venue. */
    @Column(name = "postal_code", nullable = false, length = 10)
    private String postalCode;

    /** UTC timestamp when this venue was created. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
