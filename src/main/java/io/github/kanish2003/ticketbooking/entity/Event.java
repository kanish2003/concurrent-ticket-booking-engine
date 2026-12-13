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
@Table(name = "event")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Event {

    /** Unique identifier for the event (UUID). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** Display name of the event (e.g., "Coldplay World Tour", "IPL Final 2026"). */
    @Column(name = "name", nullable = false, length = 200)
    private String name;

    /** Optional detailed description of the event. */
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    /** ID of the organizer's BankAccount receiving payouts; copied to Payment.receiver_bank_account_id when seats are booked. */
    @Column(name = "receiver_bank_account_id", nullable = false)
    private UUID receiverBankAccountId;

    /** UTC timestamp when the event was created. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
