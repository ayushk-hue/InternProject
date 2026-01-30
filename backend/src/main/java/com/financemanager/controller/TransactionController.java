package com.financemanager.controller;

import com.financemanager.dto.FinancialSummaryDTO;
import com.financemanager.dto.TransactionDTO;
import com.financemanager.service.TransactionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

/**
 * REST controller for transaction and financial analytics operations.
 * 
 * Features:
 * - List transactions with filters and pagination
 * - Financial summary (income, expenses, balance)
 * - Category-wise breakdown
 * - Monthly trends
 * 
 * Both MAKER and CHECKER roles can access these endpoints.
 */
@RestController
@RequestMapping("/transactions")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class TransactionController {
    
    @Autowired
    private TransactionService transactionService;
    
    /**
     * Get user's transactions with optional filters.
     * 
     * Endpoint: GET /api/transactions/my-transactions
     * Query parameters:
     * - dateFrom: Start date (yyyy-MM-dd)
     * - dateTo: End date (yyyy-MM-dd)
     * - category: Transaction category
     * - transactionType: DEBIT, CREDIT, or BILL
     * - page: Page number (default 0)
     * - size: Page size (default 20)
     * 
     * Response: Paginated list of transactions
     */
    @GetMapping("/my-transactions")
    public ResponseEntity<Page<TransactionDTO>> getMyTransactions(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String transactionType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {
        
        String username = authentication.getName();
        Page<TransactionDTO> transactions = transactionService.getTransactions(
                username, dateFrom, dateTo, category, transactionType, page, size);
        
        return ResponseEntity.ok(transactions);
    }
    
    /**
     * Get financial summary for current month.
     * 
     * Endpoint: GET /api/transactions/summary
     * Response: {
     *   "totalCredits": 50000.00,
     *   "totalDebits": 30000.00,
     *   "currentBalance": 45000.00,
     *   "transactionCount": 125,
     *   "categoryBreakdown": {
     *     "SHOPPING": 5000.00,
     *     "FOOD_DELIVERY": 2000.00,
     *     ...
     *   }
     * }
     */
    @GetMapping("/summary")
    public ResponseEntity<FinancialSummaryDTO> getFinancialSummary(Authentication authentication) {
        String username = authentication.getName();
        FinancialSummaryDTO summary = transactionService.getFinancialSummary(username);
        return ResponseEntity.ok(summary);
    }
    
    /**
     * Get all categories with transaction counts.
     * 
     * Endpoint: GET /api/transactions/categories
     * Response: {
     *   "SHOPPING": 45,
     *   "FOOD_DELIVERY": 32,
     *   "TRANSPORT": 28,
     *   ...
     * }
     */
    @GetMapping("/categories")
    public ResponseEntity<Map<String, Long>> getCategories(Authentication authentication) {
        String username = authentication.getName();
        Map<String, Long> categories = transactionService.getCategorySummary(username);
        return ResponseEntity.ok(categories);
    }
}
