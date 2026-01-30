package com.financemanager.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Transaction entity representing approved financial transactions.
 * These records are created only after a checker approves a parsed SMS submission.
 * Uses BigDecimal for all monetary values to ensure precision in financial calculations.
 */
@Entity
@Table(name = "transactions", indexes = {
    @Index(name = "idx_user_id", columnList = "user_id"),
    @Index(name = "idx_transaction_date", columnList = "transaction_date"),
    @Index(name = "idx_category", columnList = "category"),
    @Index(name = "idx_transaction_type", columnList = "transaction_type"),
    @Index(name = "idx_user_date", columnList = "user_id, transaction_date")
})
@EntityListeners(AuditingEntityListener.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Transaction {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    // User who owns this transaction
    @NotNull(message = "User is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false)
    private User user;
    
    // Reference to the submission that created this transaction
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id", referencedColumnName = "id")
    private Submission submission;
    
    // Template used to parse the SMS
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id", referencedColumnName = "id")
    private RegexTemplate template;
    
    // Transaction type: DEBIT, CREDIT, or BILL
    @NotNull(message = "Transaction type is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 20)
    private TransactionType transactionType;
    
    // Category for expense tracking and analytics
    @Enumerated(EnumType.STRING)
    @Column(length = 50)
    private TransactionCategory category;
    
    // Transaction amount - CRITICAL: Using BigDecimal for financial precision
    // Never use float or double for currency to avoid rounding errors
    @NotNull(message = "Amount is required")
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;
    
    // Currency code (ISO 4217 - e.g., "INR", "USD")
    @Size(max = 3, message = "Currency code must be 3 characters")
    @Column(length = 3)
    private String currency = "INR";
    
    // Masked account number (e.g., "XXXX1234")
    @Size(max = 50, message = "Account ID must not exceed 50 characters")
    @Column(name = "account_id", length = 50)
    private String accountId;
    
    // Account balance after transaction (if provided in SMS)
    @Column(precision = 19, scale = 2)
    private BigDecimal balance;
    
    // Date when transaction occurred
    @Column(name = "transaction_date")
    private LocalDate transactionDate;
    
    // Merchant or recipient name
    @Size(max = 100, message = "Merchant name must not exceed 100 characters")
    @Column(name = "merchant_name", length = 100)
    private String merchantName;
    
    // Transaction reference number from bank
    @Size(max = 50, message = "Reference number must not exceed 50 characters")
    @Column(name = "reference_number", length = 50)
    private String referenceNumber;
    
    // Payment mode (e.g., "UPI", "ATM", "NEFT", "POS")
    @Size(max = 20, message = "Payment mode must not exceed 20 characters")
    @Column(name = "payment_mode", length = 20)
    private String paymentMode;
    
    // Bank name for multi-bank tracking
    @Size(max = 50, message = "Bank name must not exceed 50 characters")
    @Column(name = "bank_name", length = 50)
    private String bankName;
    
    // Original SMS text for reference and audit trail
    @Lob
    @Column(name = "raw_sms", columnDefinition = "TEXT")
    private String rawSms;
    
    // Timestamp when transaction record was created in system
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
