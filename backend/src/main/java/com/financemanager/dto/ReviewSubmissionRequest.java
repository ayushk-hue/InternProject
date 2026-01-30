package com.financemanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for reviewing submissions (approve/reject).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReviewSubmissionRequest {
    
    @NotBlank(message = "Action is required")
    private String action; // APPROVE or REJECT
    
    private String rejectionReason; // Required if action is REJECT
}
