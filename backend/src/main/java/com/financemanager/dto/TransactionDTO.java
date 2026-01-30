package com.financemanager.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO for transaction details.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransactionDTO {
    
    private Long id;
    private String transactionType;
    private String category;
    private BigDecimal amount;
    private String currency;
    private String accountId;
    private BigDecimal balance;
    private String transactionDate;
    private String merchantName;
    private String referenceNumber;
    private String paymentMode;
    private String bankName;
    private String rawSms;
}
