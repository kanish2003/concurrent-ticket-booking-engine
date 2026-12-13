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
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    /** Unique identifier for the user (UUID). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** Unique display/login handle (e.g., "kanish2003"). */
    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    /** Unique email address (e.g., "kanish@example.com"). */
    @Column(name = "email", nullable = false, unique = true, length = 254)
    private String email;

    /** Unique mobile number in E.164 format (e.g., "+919876543210"). */
    @Column(name = "mobile", nullable = false, unique = true, length = 15)
    private String mobile;

    /** One-way password hash (e.g., BCrypt hash); never stores plain text. */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    /** UTC timestamp when the user account was created. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
