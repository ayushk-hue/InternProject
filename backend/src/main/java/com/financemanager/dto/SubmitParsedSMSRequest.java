package com.financemanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * DTO for submitting parsed SMS for approval.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubmitParsedSMSRequest {
    
    @NotBlank(message = "Raw SMS is required")
    private String rawSms;
    
    @NotBlank(message = "Sender address is required")
    private String senderAddress;
    
    @NotNull(message = "Template ID is required")
    private Long templateId;
    
    @NotNull(message = "Parsed data is required")
    private Map<String, String> parsedData;
    
    // The regex pattern that was matched (optional, for checker visibility)
    private String matchedRegex;
    
    // Bank name from the template (optional, for better display)
    private String bankName;
    
    // Match status: MATCHED, NO_TEMPLATE_FOUND, or PARSE_FAILED
    // If MATCHED, the submission will be auto-approved without checker review
    private String matchStatus;
}
