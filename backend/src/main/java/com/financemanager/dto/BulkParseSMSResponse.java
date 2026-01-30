package com.financemanager.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response DTO for bulk SMS parsing.
 * Contains results for each SMS and overall statistics.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BulkParseSMSResponse {
    
    private int totalProcessed;
    private int successCount;
    private int failedCount;
    private List<ParseResult> results;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ParseResult {
        private int index;
        private boolean success;
        private ParsedSMSDTO parsedData;
        private String errorMessage;
    }
}
