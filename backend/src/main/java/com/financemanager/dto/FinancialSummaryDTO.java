package com.financemanager.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

/**
 * DTO for financial summary.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FinancialSummaryDTO {
    
    private BigDecimal totalCredits;
    private BigDecimal totalDebits;
    private BigDecimal currentBalance;
    private Long transactionCount;
    private Map<String, BigDecimal> categoryBreakdown;
}
