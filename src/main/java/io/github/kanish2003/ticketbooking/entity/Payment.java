package io.github.kanish2003.ticketbooking.entity;

import io.github.kanish2003.ticketbooking.enums.PaymentMethod;
import io.github.kanish2003.ticketbooking.enums.PaymentStatus;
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
@Table(name = "payment")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    /** Unique identifier for this payment attempt (UUID). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** ID of the Hold being paid for (UUID). */
    @Column(name = "hold_id", nullable = false)
    private UUID holdId;

    /** Amount to charge, copied from Hold.totalAmount (non-negative). */
    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    /** How the payer paid: UPI, NET_BANKING, CREDIT_CARD, DEBIT_CARD, or WALLET. */
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    /** Current state: IN_PROGRESS, SUCCEEDED, FAILED, or REFUNDED. */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PaymentStatus status;

    /** External gateway transaction ID; unique when present. Used for timeout reconciliation and refunds. */
    @Column(name = "gateway_reference", unique = true, length = 100)
    private String gatewayReference;

    /** UTC timestamp when this payment attempt was created (before the gateway call). */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** UTC timestamp of the last status change. */
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
