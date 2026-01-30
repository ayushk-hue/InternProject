package com.financemanager.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Request DTO for bulk SMS parsing by users.
 * Allows users to parse multiple SMS messages at once.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BulkParseSMSRequest {
    
    @NotEmpty(message = "SMS messages list cannot be empty")
    private List<SMSMessage> messages;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SMSMessage {
        private String rawSms;
        private String senderAddress;
    }
}
