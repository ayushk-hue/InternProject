package com.financemanager.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for regex pattern testing.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TestRegexRequest {
    
    @NotBlank(message = "Regex pattern is required")
    private String regexPattern;
    
    @NotBlank(message = "Sample SMS is required")
    private String sampleSms;
}
