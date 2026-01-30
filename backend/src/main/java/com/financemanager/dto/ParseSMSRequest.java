package com.financemanager.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for SMS parse request.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParseSMSRequest {
    
    @NotBlank(message = "SMS text is required")
    private String rawSms;
    
    @NotBlank(message = "Sender address is required")
    private String senderAddress;
}
