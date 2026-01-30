package com.financemanager.dto;

import java.time.LocalDateTime;

/**
 * DTO for regex template creation requests from users.
 * When a user encounters an SMS with no matching template,
 * they can request makers to create a new template.
 */
public class RegexRequestNotificationDTO {
    
    private Long id;
    private String senderAddress;
    private String sampleSms;
    private String bankName;
    private String requestedBy;
    private LocalDateTime requestedAt;
    private String status; // PENDING, FULFILLED, REJECTED
    private String notes;
    
    // Constructors
    public RegexRequestNotificationDTO() {}
    
    public RegexRequestNotificationDTO(Long id, String senderAddress, String sampleSms, 
                                      String bankName, String requestedBy, LocalDateTime requestedAt, 
                                      String status, String notes) {
        this.id = id;
        this.senderAddress = senderAddress;
        this.sampleSms = sampleSms;
        this.bankName = bankName;
        this.requestedBy = requestedBy;
        this.requestedAt = requestedAt;
        this.status = status;
        this.notes = notes;
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getSenderAddress() { return senderAddress; }
    public void setSenderAddress(String senderAddress) { this.senderAddress = senderAddress; }
    
    public String getSampleSms() { return sampleSms; }
    public void setSampleSms(String sampleSms) { this.sampleSms = sampleSms; }
    
    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }
    
    public String getRequestedBy() { return requestedBy; }
    public void setRequestedBy(String requestedBy) { this.requestedBy = requestedBy; }
    
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public void setRequestedAt(LocalDateTime requestedAt) { this.requestedAt = requestedAt; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
