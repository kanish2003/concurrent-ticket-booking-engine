package io.github.kanish2003.ticketbooking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "city",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_city_country_state_name",
                columnNames = {"country_id", "state", "name"}
        )
)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class City {

    /** Unique identifier for this city (UUID). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** ID of the Country this city belongs to (UUID). */
    @Column(name = "country_id", nullable = false)
    private UUID countryId;

    /** City name (e.g., "Bengaluru", "Jaipur", "Hong Kong"). */
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    /** Optional state/province/region name (e.g., "Karnataka", "Rajasthan"; null for city-states like Hong Kong). */
    @Column(name = "state", length = 100)
    private String state;

    /** UTC timestamp when this city was added. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
