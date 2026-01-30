package com.financemanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for creating/updating regex templates.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegexTemplateDTO {
    
    private Long id;
    
    @NotBlank(message = "Bank name is required")
    @Size(max = 50, message = "Bank name must not exceed 50 characters")
    private String bankName;
    
    @NotBlank(message = "Sender address is required")
    @Size(max = 20, message = "Sender address must not exceed 20 characters")
    private String senderAddress;
    
    @NotBlank(message = "Template type is required")
    private String templateType;
    
    @NotBlank(message = "Regex pattern is required")
    private String regexPattern;
    
    private String fieldMappings;
    
    @NotBlank(message = "Sample SMS is required")
    private String sampleSms;
    
    private String status;
    private Long createdBy;
    private String createdByUsername;
    private Long approvedBy;
    private String approvedByUsername;
}
