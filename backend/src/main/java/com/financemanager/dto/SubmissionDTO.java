package com.financemanager.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * DTO for submission details (used in approval queue).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubmissionDTO {
    
    private Long id;
    private String submissionType;
    private Long templateId;
    private String rawSms;
    private String senderAddress;
    private Map<String, String> parsedData;
    private String status;
    private String rejectionReason;
    
    // For PARSED_SMS: the regex pattern that was used for extraction
    private String matchedRegex;
    
    // For PARSED_SMS: bank name for better display
    private String bankName;
    
    // Submission details
    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    
    // User details
    private Long submittedBy;
    private String submittedByUsername;
    private Long reviewedBy;
    private String reviewedByUsername;
    
    // Template details (for NEW_TEMPLATE submissions)
    private RegexTemplateDTO templateDetails;
}
