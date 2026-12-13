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
@Table(name = "country")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Country {

    /** Unique identifier for this country (UUID). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** Unique country name (e.g., "India", "Hong Kong", "United Kingdom"). */
    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    /** ISO 3166-1 alpha-2 country code (e.g., "IN", "HK", "GB", "US"). */
    @Column(name = "iso_code", nullable = false, unique = true, length = 2)
    private String isoCode;

    /** UTC timestamp when this country was added. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
