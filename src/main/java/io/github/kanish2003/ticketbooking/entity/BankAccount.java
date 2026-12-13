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
        name = "bank_account",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_bank_account_number_ifsc",
                columnNames = {"account_number", "ifsc_code"}
        )
)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BankAccount {

    /** Unique identifier for this bank account (UUID). */
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    /** Legal name of the account holder / organizer receiving settlement payouts. */
    @Column(name = "account_holder_name", nullable = false, length = 150)
    private String accountHolderName;

    /** Bank account number (or IBAN, up to 34 characters). */
    @Column(name = "account_number", nullable = false, length = 34)
    private String accountNumber;

    /** 11-character Indian Financial System Code (e.g., "HDFC0001234"). */
    @Column(name = "ifsc_code", nullable = false, length = 11)
    private String ifscCode;

    /** Name of the bank (e.g., "HDFC Bank", "State Bank of India"). */
    @Column(name = "bank_name", nullable = false, length = 100)
    private String bankName;

    /** Optional branch name of the bank. */
    @Column(name = "branch_name", length = 100)
    private String branchName;

    /** Optional UPI Virtual Payment Address (VPA) for UPI payouts (e.g., "organizer@hdfcbank"). */
    @Column(name = "upi_id", length = 100)
    private String upiId;

    /** UTC timestamp when this bank account record was created. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
