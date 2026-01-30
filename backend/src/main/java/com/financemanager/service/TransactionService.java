package com.financemanager.service;

import com.financemanager.dto.FinancialSummaryDTO;
import com.financemanager.dto.TransactionDTO;
import com.financemanager.entity.Transaction;
import com.financemanager.entity.TransactionCategory;
import com.financemanager.entity.TransactionType;
import com.financemanager.entity.User;
import com.financemanager.exception.ResourceNotFoundException;
import com.financemanager.repository.TransactionRepository;
import com.financemanager.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service for managing transactions and financial analytics.
 * 
 * Key features:
 * - List transactions with filters and pagination
 * - Generate financial summaries (income, expenses, balance)
 * - Category-wise spending breakdown
 * - Monthly spending trends
 * 
 * CRITICAL: All amount calculations use BigDecimal for precision.
 * Never use float or double for currency (causes rounding errors).
 */
@Service
public class TransactionService {
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    /**
     * Get user's transactions with filters and pagination.
     * @param username User's username
     * @param dateFrom Start date filter
     * @param dateTo End date filter
     * @param category Category filter
     * @param transactionType Type filter
     * @param page Page number
     * @param size Page size
     * @return Page of transactions
     */
    @Transactional(readOnly = true)
    public Page<TransactionDTO> getTransactions(String username, 
                                                 LocalDate dateFrom,
                                                 LocalDate dateTo,
                                                 String category,
                                                 String transactionType,
                                                 int page,
                                                 int size) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        
        // Create pageable with sort by date descending
        Pageable pageable = PageRequest.of(page, size, Sort.by("transactionDate").descending());
        
        // If filters provided, use filtered query
        if (dateFrom != null || dateTo != null) {
            LocalDate start = dateFrom != null ? dateFrom : LocalDate.of(1900, 1, 1);
            LocalDate end = dateTo != null ? dateTo : LocalDate.now().plusYears(1);
            
            List<Transaction> transactions = transactionRepository.findByUserAndDateRange(user, start, end);
            
            // Apply additional filters
            if (category != null) {
                transactions = transactions.stream()
                        .filter(t -> t.getCategory() != null && 
                                    t.getCategory().name().equals(category))
                        .collect(Collectors.toList());
            }
            
            if (transactionType != null) {
                transactions = transactions.stream()
                        .filter(t -> t.getTransactionType().name().equals(transactionType))
                        .collect(Collectors.toList());
            }
            
            // Manual pagination
            int start2 = Math.min(page * size, transactions.size());
            int end2 = Math.min((page + 1) * size, transactions.size());
            List<TransactionDTO> dtos = transactions.subList(start2, end2).stream()
                    .map(this::convertToDTO)
                    .collect(Collectors.toList());
            
            return new org.springframework.data.domain.PageImpl<>(dtos, pageable, transactions.size());
        }
        
        // No filters, use pagination directly
        Page<Transaction> transactionPage;
        
        if (category != null && transactionType != null) {
            transactionPage = transactionRepository.findByUserAndCategory(
                    user, TransactionCategory.valueOf(category), pageable);
        } else if (category != null) {
            transactionPage = transactionRepository.findByUserAndCategory(
                    user, TransactionCategory.valueOf(category), pageable);
        } else if (transactionType != null) {
            transactionPage = transactionRepository.findByUserAndTransactionType(
                    user, TransactionType.valueOf(transactionType), pageable);
        } else {
            transactionPage = transactionRepository.findByUser(user, pageable);
        }
        
        return transactionPage.map(this::convertToDTO);
    }
    
    /**
     * Get financial summary (all-time so credits and debits from all transactions show).
     * @param username User's username
     * @return Financial summary
     */
    @Transactional(readOnly = true)
    public FinancialSummaryDTO getFinancialSummary(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        
        // Use all-time date range so credit and debit transactions from all time show in finance manager
        LocalDate startDate = LocalDate.of(1900, 1, 1);
        LocalDate endDate = LocalDate.now().plusYears(1);
        
        // Calculate totals using BigDecimal (precise for currency)
        BigDecimal totalCredits = transactionRepository.sumAmountByUserAndTypeAndDateRange(
                user, TransactionType.CREDIT, startDate, endDate);
        if (totalCredits == null) {
            totalCredits = BigDecimal.ZERO;
        }
        
        BigDecimal totalDebits = transactionRepository.sumAmountByUserAndTypeAndDateRange(
                user, TransactionType.DEBIT, startDate, endDate);
        if (totalDebits == null) {
            totalDebits = BigDecimal.ZERO;
        }
        
        // Get current balance from latest transaction
        BigDecimal currentBalance = BigDecimal.ZERO;
        List<Transaction> latestTxns = transactionRepository.findLatestTransactionWithBalance(
                user, PageRequest.of(0, 1));
        if (!latestTxns.isEmpty() && latestTxns.get(0).getBalance() != null) {
            currentBalance = latestTxns.get(0).getBalance();
        }
        
        // Get transaction count
        Long transactionCount = transactionRepository.countByUser(user);
        if (transactionCount == null) {
            transactionCount = 0L;
        }
        
        // Get category breakdown (all-time)
        List<Object[]> categoryData = transactionRepository.getCategoryWiseSpending(
                user, startDate, endDate);
        
        Map<String, BigDecimal> categoryBreakdown = new HashMap<>();
        if (categoryData != null) {
            for (Object[] row : categoryData) {
                TransactionCategory cat = (TransactionCategory) row[0];
                BigDecimal amount = (BigDecimal) row[1];
                if (cat != null && amount != null) {
                    categoryBreakdown.put(cat.name(), amount);
                }
            }
        }
        
        FinancialSummaryDTO summary = new FinancialSummaryDTO();
        summary.setTotalCredits(totalCredits);
        summary.setTotalDebits(totalDebits);
        summary.setCurrentBalance(currentBalance);
        summary.setTransactionCount(transactionCount);
        summary.setCategoryBreakdown(categoryBreakdown);
        
        return summary;
    }
    
    /**
     * Get all categories with transaction counts.
     * @param username User's username
     * @return Map of category to count
     */
    @Transactional(readOnly = true)
    public Map<String, Long> getCategorySummary(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        
        // Get all user transactions
        List<Transaction> transactions = transactionRepository.findByUserAndDateRange(
                user, LocalDate.of(1900, 1, 1), LocalDate.now().plusYears(1));
        
        // Group by category
        return transactions.stream()
                .filter(t -> t.getCategory() != null)
                .collect(Collectors.groupingBy(
                        t -> t.getCategory().name(),
                        Collectors.counting()
                ));
    }
    
    /**
     * Convert transaction entity to DTO.
     */
    private TransactionDTO convertToDTO(Transaction transaction) {
        TransactionDTO dto = new TransactionDTO();
        dto.setId(transaction.getId());
        dto.setTransactionType(transaction.getTransactionType().name());
        dto.setCategory(transaction.getCategory() != null ? transaction.getCategory().name() : null);
        dto.setAmount(transaction.getAmount());
        dto.setCurrency(transaction.getCurrency());
        dto.setAccountId(transaction.getAccountId());
        dto.setBalance(transaction.getBalance());
        dto.setTransactionDate(transaction.getTransactionDate() != null ? transaction.getTransactionDate().toString() : null);
        dto.setMerchantName(transaction.getMerchantName());
        dto.setReferenceNumber(transaction.getReferenceNumber());
        dto.setPaymentMode(transaction.getPaymentMode());
        dto.setBankName(transaction.getBankName());
        dto.setRawSms(transaction.getRawSms());
        return dto;
    }
}
