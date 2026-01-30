package com.financemanager.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * Entity representing regex template creation requests from users.
 * When users encounter SMS with no matching template, they can notify makers.
 */
@Entity
@Table(name = "regex_requests")
@EntityListeners(AuditingEntityListener.class)
public class RegexRequest {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank(message = "Sender address is required")
    @Column(name = "sender_address", nullable = false, length = 50)
    private String senderAddress;
    
    @Lob
    @Column(name = "sample_sms", columnDefinition = "TEXT", nullable = false)
    private String sampleSms;
    
    @Column(name = "bank_name", length = 100)
    private String bankName;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by", referencedColumnName = "id", nullable = false)
    private User requestedBy;
    
    @CreatedDate
    @Column(name = "requested_at", nullable = false, updatable = false)
    private LocalDateTime requestedAt;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RegexRequestStatus status = RegexRequestStatus.PENDING;
    
    @Lob
    @Column(columnDefinition = "TEXT")
    private String notes;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fulfilled_by", referencedColumnName = "id")
    private User fulfilledBy;
    
    @Column(name = "fulfilled_at")
    private LocalDateTime fulfilledAt;
    
    // Constructors
    public RegexRequest() {}
    
    public RegexRequest(Long id, String senderAddress, String sampleSms, String bankName, 
                       User requestedBy, LocalDateTime requestedAt, RegexRequestStatus status, 
                       String notes, User fulfilledBy, LocalDateTime fulfilledAt) {
        this.id = id;
        this.senderAddress = senderAddress;
        this.sampleSms = sampleSms;
        this.bankName = bankName;
        this.requestedBy = requestedBy;
        this.requestedAt = requestedAt;
        this.status = status;
        this.notes = notes;
        this.fulfilledBy = fulfilledBy;
        this.fulfilledAt = fulfilledAt;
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
    
    public User getRequestedBy() { return requestedBy; }
    public void setRequestedBy(User requestedBy) { this.requestedBy = requestedBy; }
    
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public void setRequestedAt(LocalDateTime requestedAt) { this.requestedAt = requestedAt; }
    
    public RegexRequestStatus getStatus() { return status; }
    public void setStatus(RegexRequestStatus status) { this.status = status; }
    
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    
    public User getFulfilledBy() { return fulfilledBy; }
    public void setFulfilledBy(User fulfilledBy) { this.fulfilledBy = fulfilledBy; }
    
    public LocalDateTime getFulfilledAt() { return fulfilledAt; }
    public void setFulfilledAt(LocalDateTime fulfilledAt) { this.fulfilledAt = fulfilledAt; }
}
