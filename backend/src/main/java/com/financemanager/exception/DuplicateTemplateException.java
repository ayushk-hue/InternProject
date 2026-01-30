package com.financemanager.exception;

/**
 * Exception thrown when attempting to activate a duplicate template.
 */
public class DuplicateTemplateException extends RuntimeException {
    
    private final Long existingTemplateId;
    
    public DuplicateTemplateException(String message, Long existingTemplateId) {
        super(message);
        this.existingTemplateId = existingTemplateId;
    }
    
    public Long getExistingTemplateId() {
        return existingTemplateId;
    }
}
