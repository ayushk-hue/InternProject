package com.financemanager.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * RegexTemplate entity representing SMS parsing templates.
 * Each template contains a regex pattern with named capturing groups to extract
 * transaction details from bank SMS messages. Templates go through a maker-checker
 * approval workflow before becoming active.
 */
@Entity
@Table(name = "regex_templates", indexes = {
    @Index(name = "idx_status", columnList = "status"),
    @Index(name = "idx_sender_address", columnList = "sender_address"),
    @Index(name = "idx_bank_template_type", columnList = "bank_name, template_type"),
    @Index(name = "idx_usage_count", columnList = "usage_count")
})
@EntityListeners(AuditingEntityListener.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegexTemplate {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    // Bank name (e.g., "HDFC", "ICICI", "SBI", "Kotak", "AMEX")
    @NotBlank(message = "Bank name is required")
    @Size(max = 50, message = "Bank name must not exceed 50 characters")
    @Column(name = "bank_name", nullable = false, length = 50)
    private String bankName;
    
    // Sender address from SMS (e.g., "AD-HDFCBK", "VM-ICICIB")
    @NotBlank(message = "Sender address is required")
    @Size(max = 20, message = "Sender address must not exceed 20 characters")
    @Column(name = "sender_address", nullable = false, length = 20)
    private String senderAddress;
    
    // Type of transaction this template matches
    @NotNull(message = "Template type is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "template_type", nullable = false, length = 30)
    private TemplateType templateType;
    
    // Regex pattern with named capturing groups (e.g., (?<amount>[\d,.]+))
    // This is the core of the parsing engine - extracts structured data from SMS text
    @NotBlank(message = "Regex pattern is required")
    @Lob
    @Column(name = "regex_pattern", nullable = false, columnDefinition = "TEXT")
    private String regexPattern;
    
    // JSON mapping of regex groups to field names
    // Example: {"amount": "amount", "date": "transactionDate", "merchant": "merchantName"}
    @Lob
    @Column(name = "field_mappings", columnDefinition = "TEXT")
    private String fieldMappings;
    
    // Template lifecycle status
    @NotNull(message = "Status is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TemplateStatus status = TemplateStatus.DRAFT;
    
    // Maker who created this template
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", referencedColumnName = "id")
    private User createdBy;
    
    // Checker who approved this template (null if not yet approved)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by", referencedColumnName = "id")
    private User approvedBy;
    
    // Sample SMS for testing the regex pattern during template creation
    @Lob
    @Column(name = "sample_sms", columnDefinition = "TEXT")
    private String sampleSms;
    
    // Timestamp when template was created
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    // Timestamp when template was approved (null if not approved)
    @Column(name = "approved_at")
    private LocalDateTime approvedAt;
    
    // Usage statistics for prioritization
    // Tracks how many times this template has successfully parsed an SMS
    @Column(name = "usage_count", nullable = false)
    private Long usageCount = 0L;
    
    // Timestamp when template was last used for successful parsing
    @Column(name = "last_used_at")
    private LocalDateTime lastUsedAt;
}
