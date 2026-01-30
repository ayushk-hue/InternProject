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
 * Submission entity representing items in the maker-checker approval queue.
 * Submissions can be either new templates or parsed SMS messages that require
 * checker verification before being activated or converted to transactions.
 */
@Entity
@Table(name = "submissions", indexes = {
    @Index(name = "idx_status", columnList = "status"),
    @Index(name = "idx_submitted_by", columnList = "submitted_by"),
    @Index(name = "idx_submission_type", columnList = "submission_type"),
    @Index(name = "idx_submitted_at", columnList = "submitted_at")
})
@EntityListeners(AuditingEntityListener.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Submission {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    // Type of submission: NEW_TEMPLATE or PARSED_SMS
    @NotNull(message = "Submission type is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "submission_type", nullable = false, length = 20)
    private SubmissionType submissionType;
    
    // Reference to the template used for parsing (null for NEW_TEMPLATE submissions)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id", referencedColumnName = "id")
    private RegexTemplate template;
    
    // Original SMS text submitted by maker
    @NotBlank(message = "Raw SMS is required")
    @Lob
    @Column(name = "raw_sms", nullable = false, columnDefinition = "TEXT")
    private String rawSms;
    
    // Sender address extracted from SMS
    @Size(max = 20, message = "Sender address must not exceed 20 characters")
    @Column(name = "sender_address", length = 20)
    private String senderAddress;
    
    // JSON object containing parsed fields extracted by regex
    // Example: {"amount": "1500.00", "merchant": "AMAZON", "date": "10-Jan-25"}
    @Lob
    @Column(name = "parsed_data", columnDefinition = "TEXT")
    private String parsedData;
    
    // The actual regex pattern that was used for parsing (for PARSED_SMS submissions)
    // This helps the checker understand how the data was extracted
    @Lob
    @Column(name = "matched_regex", columnDefinition = "TEXT")
    private String matchedRegex;
    
    // Bank name from the template used for parsing
    @Size(max = 50, message = "Bank name must not exceed 50 characters")
    @Column(name = "bank_name", length = 50)
    private String bankName;
    
    // Maker who submitted this item
    @NotNull(message = "Submitter is required")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submitted_by", referencedColumnName = "id", nullable = false)
    private User submittedBy;
    
    // Checker who reviewed this submission (null if pending)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by", referencedColumnName = "id")
    private User reviewedBy;
    
    // Current status of submission in workflow
    @NotNull(message = "Status is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SubmissionStatus status = SubmissionStatus.PENDING;
    
    // Reason provided by checker if submission is rejected
    @Lob
    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;
    
    // Timestamp when maker submitted the item
    @CreatedDate
    @Column(name = "submitted_at", nullable = false, updatable = false)
    private LocalDateTime submittedAt;
    
    // Timestamp when checker reviewed the submission (null if pending)
    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;
}
