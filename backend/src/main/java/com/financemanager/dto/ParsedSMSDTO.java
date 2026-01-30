package com.financemanager.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * DTO for parsed SMS response.
 * Contains the results of SMS parsing with extracted fields.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParsedSMSDTO {
    
    private Long templateId;
    private String matchStatus; // MATCHED, NO_TEMPLATE_FOUND, PARSE_FAILED
    private Map<String, String> extractedFields;
    private String message;
    private Boolean suggestTemplateCreation; // Suggests to create a new template
    private String matchedRegex; // The regex pattern that successfully matched
    private String bankName; // Bank name from the matched template
    private String templateType; // e.g. DEBIT, CREDIT, BILL, CREDIT_CARD_SPEND - for transaction type
    
    // Field name validation fields
    private List<String> invalidFields; // List of invalid field names found in regex
    private List<String> suggestions; // Suggestions for fixing invalid field names
    
    public ParsedSMSDTO(String matchStatus, String message) {
        this.matchStatus = matchStatus;
        this.message = message;
        this.suggestTemplateCreation = false;
    }
}
