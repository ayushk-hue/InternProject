package com.financemanager.controller;

import com.financemanager.dto.*;
import com.financemanager.entity.*;
import com.financemanager.repository.RegexRequestRepository;
import com.financemanager.repository.TransactionRepository;
import com.financemanager.repository.UserRepository;
import com.financemanager.service.SMSParserEngine;
import com.financemanager.service.TransactionService;
import com.financemanager.util.ParsingUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Controller for USER role operations.
 * Users can:
 * - Parse SMS (single or bulk)
 * - Request new regex templates
 * - View their own transactions
 * - Get financial summaries
 */
@RestController
@RequestMapping("/user")
@Tag(name = "User", description = "User operations for SMS parsing and transaction management")
@Slf4j
@PreAuthorize("hasRole('USER')")
public class UserController {
    
    @Autowired
    private SMSParserEngine smsParserEngine;
    
    @Autowired
    private TransactionService transactionService;
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private RegexRequestRepository regexRequestRepository;

    @Autowired
    private ParsingUtil parsingUtil;
    
    /**
     * Parse a single SMS message and automatically create transaction if successful.
     * 
     * WHY: Users need a simple way to parse SMS and create transactions automatically.
     * Unlike makers (who need checker approval), users get instant transaction creation
     * for better user experience in personal finance management.
     * 
     * Flow:
     * 1. Parse SMS using active templates
     * 2. If matched → Create transaction immediately
     * 3. If not matched → Return error suggesting template request
     */
    @PostMapping("/parse")
    @Transactional
    @Operation(summary = "Parse single SMS", description = "Parse a single SMS message and extract transaction details")
    public ResponseEntity<ParsedSMSDTO> parseSMS(
            @Valid @RequestBody ParseSMSRequest request,
            Authentication authentication) {
        
        log.info("USER {} parsing SMS from sender: {}", authentication.getName(), request.getSenderAddress());
        
        ParsedSMSDTO result = smsParserEngine.parseSMS(request.getRawSms(), request.getSenderAddress());
        
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        // WHY: Auto-create transaction for successful parses to streamline user workflow
        // This is different from maker workflow where checker approval is required
        if ("MATCHED".equals(result.getMatchStatus())) {
            createTransactionFromParsedSMS(user, result, request.getRawSms());
            result.setMessage(result.getMessage() + "\n✓ Transaction created successfully!");
        } 
        // WHY: Auto-create template request when no template found
        // This automatically notifies makers without requiring user to manually request
        else if ("NO_TEMPLATE_FOUND".equals(result.getMatchStatus())) {
            // Check if request already exists for this sender to avoid duplicates
            List<RegexRequest> existingRequests = regexRequestRepository
                    .findBySenderAddressAndStatus(request.getSenderAddress(), RegexRequestStatus.PENDING);
            
            if (existingRequests.isEmpty()) {
                // Auto-create regex request for makers
                RegexRequest regexRequest = new RegexRequest();
                regexRequest.setSenderAddress(request.getSenderAddress());
                regexRequest.setSampleSms(request.getRawSms());
                regexRequest.setRequestedBy(user);
                regexRequest.setStatus(RegexRequestStatus.PENDING);
                regexRequest.setNotes("Auto-requested: No template found for this sender");
                
                regexRequestRepository.save(regexRequest);
                
                log.info("Auto-created regex template request for sender: {} by user: {}", 
                        request.getSenderAddress(), authentication.getName());
                
                result.setMessage(result.getMessage() + 
                        "\n\n✓ Template request automatically submitted to makers. " +
                        "You'll be notified once the template is created and approved.");
            } else {
                result.setMessage(result.getMessage() + 
                        "\n\nℹ️ A template request for this sender is already pending with makers.");
            }
        }
        
        return ResponseEntity.ok(result);
    }
    
    /**
     * Parse multiple SMS messages in bulk.
     * 
     * WHY: Users often have multiple SMS messages to process (e.g., monthly statements).
     * Bulk parsing saves time by processing all messages in one request.
     * 
     * Format: Each message should be "SMS_TEXT | SENDER_ADDRESS" on separate lines.
     * Creates transactions automatically for successfully parsed messages.
     */
    @PostMapping("/parse/bulk")
    @Transactional
    @Operation(summary = "Parse bulk SMS", description = "Parse multiple SMS messages at once")
    public ResponseEntity<BulkParseSMSResponse> parseBulkSMS(
            @Valid @RequestBody BulkParseSMSRequest request,
            Authentication authentication) {
        
        log.info("USER {} parsing {} SMS messages in bulk", authentication.getName(), request.getMessages().size());
        
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        List<BulkParseSMSResponse.ParseResult> results = new ArrayList<>();
        int successCount = 0;
        int failedCount = 0;
        
        // Track unique senders for auto-request creation
        Map<String, String> noTemplateRequests = new HashMap<>();
        
        for (int i = 0; i < request.getMessages().size(); i++) {
            BulkParseSMSRequest.SMSMessage smsMessage = request.getMessages().get(i);
            BulkParseSMSResponse.ParseResult parseResult = new BulkParseSMSResponse.ParseResult();
            parseResult.setIndex(i + 1);
            
            try {
                ParsedSMSDTO parsedData = smsParserEngine.parseSMS(
                        smsMessage.getRawSms(), 
                        smsMessage.getSenderAddress()
                );
                
                parseResult.setParsedData(parsedData);
                
                if ("MATCHED".equals(parsedData.getMatchStatus())) {
                    // Create transaction
                    createTransactionFromParsedSMS(user, parsedData, smsMessage.getRawSms());
                    parseResult.setSuccess(true);
                    successCount++;
                } else if ("NO_TEMPLATE_FOUND".equals(parsedData.getMatchStatus())) {
                    // Track for auto-request (avoid duplicate requests for same sender)
                    if (!noTemplateRequests.containsKey(smsMessage.getSenderAddress())) {
                        noTemplateRequests.put(smsMessage.getSenderAddress(), smsMessage.getRawSms());
                    }
                    parseResult.setSuccess(false);
                    parseResult.setErrorMessage(parsedData.getMessage());
                    failedCount++;
                } else {
                    parseResult.setSuccess(false);
                    parseResult.setErrorMessage(parsedData.getMessage());
                    failedCount++;
                }
            } catch (Exception e) {
                parseResult.setSuccess(false);
                parseResult.setErrorMessage("Error: " + e.getMessage());
                failedCount++;
            }
            
            results.add(parseResult);
        }
        
        // Auto-create template requests for unique senders with no templates
        for (Map.Entry<String, String> entry : noTemplateRequests.entrySet()) {
            String senderAddress = entry.getKey();
            String sampleSms = entry.getValue();
            
            // Check if request already exists
            List<RegexRequest> existingRequests = regexRequestRepository
                    .findBySenderAddressAndStatus(senderAddress, RegexRequestStatus.PENDING);
            
            if (existingRequests.isEmpty()) {
                RegexRequest regexRequest = new RegexRequest();
                regexRequest.setSenderAddress(senderAddress);
                regexRequest.setSampleSms(sampleSms);
                regexRequest.setRequestedBy(user);
                regexRequest.setStatus(RegexRequestStatus.PENDING);
                regexRequest.setNotes("Auto-requested from bulk parse: No template found");
                
                regexRequestRepository.save(regexRequest);
                
                log.info("Auto-created regex template request for sender: {} from bulk parse by user: {}", 
                        senderAddress, authentication.getName());
            }
        }
        
        BulkParseSMSResponse response = new BulkParseSMSResponse();
        response.setTotalProcessed(request.getMessages().size());
        response.setSuccessCount(successCount);
        response.setFailedCount(failedCount);
        response.setResults(results);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Request creation of a new regex template.
     * 
     * WHY: When users encounter SMS from a new bank/sender without a template,
     * they can request makers to create one. This creates a feedback loop:
     * User requests → Maker creates template → Checker approves → User can parse SMS.
     * 
     * The request appears in Maker Dashboard so makers know which templates are needed.
     */
    @PostMapping("/request-regex")
    @Operation(summary = "Request regex template", description = "Request makers to create a new regex template")
    public ResponseEntity<MessageResponse> requestRegexTemplate(
            @RequestBody RegexRequestNotificationDTO request,
            Authentication authentication) {
        
        log.info("USER {} requesting regex template for sender: {}", authentication.getName(), request.getSenderAddress());
        
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        // WHY: Create regex request record so makers can see it in their dashboard
        RegexRequest regexRequest = new RegexRequest();
        regexRequest.setSenderAddress(request.getSenderAddress());
        regexRequest.setSampleSms(request.getSampleSms());
        regexRequest.setBankName(request.getBankName());
        regexRequest.setRequestedBy(user);
        regexRequest.setNotes(request.getNotes());
        regexRequest.setStatus(RegexRequestStatus.PENDING);
        
        regexRequestRepository.save(regexRequest);
        
        return ResponseEntity.ok(new MessageResponse(
                "Regex template request submitted successfully! " +
                "Makers will be notified to create a template for this sender."
        ));
    }
    
    /**
     * Get user's own regex template requests.
     */
    @GetMapping("/my-regex-requests")
    @Operation(summary = "Get my regex requests", description = "Get all regex template requests made by current user")
    public ResponseEntity<List<RegexRequestNotificationDTO>> getMyRegexRequests(Authentication authentication) {
        
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        List<RegexRequest> requests = regexRequestRepository.findByRequestedByOrderByRequestedAtDesc(user);
        
        List<RegexRequestNotificationDTO> dtos = requests.stream().map(req -> {
            RegexRequestNotificationDTO dto = new RegexRequestNotificationDTO();
            dto.setId(req.getId());
            dto.setSenderAddress(req.getSenderAddress());
            dto.setSampleSms(req.getSampleSms());
            dto.setBankName(req.getBankName());
            dto.setRequestedBy(req.getRequestedBy().getUsername());
            dto.setRequestedAt(req.getRequestedAt());
            dto.setStatus(req.getStatus().name());
            dto.setNotes(req.getNotes());
            return dto;
        }).toList();
        
        return ResponseEntity.ok(dtos);
    }
    
    /**
     * Get user's own transactions with pagination.
     */
    @GetMapping("/transactions")
    @Operation(summary = "Get user transactions", description = "Get current user's transactions with pagination and filtering")
    public ResponseEntity<Page<TransactionDTO>> getUserTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String category,
            Authentication authentication) {
        
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("transactionDate").descending());
        
        Page<Transaction> transactions;
        
        if (type != null && !type.isEmpty()) {
            TransactionType transactionType = TransactionType.valueOf(type.toUpperCase());
            transactions = transactionRepository.findByUserAndTransactionType(user, transactionType, pageable);
        } else if (category != null && !category.isEmpty()) {
            TransactionCategory transactionCategory = TransactionCategory.valueOf(category.toUpperCase());
            transactions = transactionRepository.findByUserAndCategory(user, transactionCategory, pageable);
        } else {
            transactions = transactionRepository.findByUser(user, pageable);
        }
        
        return ResponseEntity.ok(transactions.map(this::convertToDTO));
    }
    
    /**
     * Get financial summary for the user.
     */
    @GetMapping("/summary")
    @Operation(summary = "Get financial summary", description = "Get user's financial summary including credits, debits, and category breakdown")
    public ResponseEntity<FinancialSummaryDTO> getUserSummary(Authentication authentication) {
        
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        return ResponseEntity.ok(transactionService.getFinancialSummary(user.getUsername()));
    }
    
    /**
     * Get transaction statistics.
     */
    @GetMapping("/stats")
    @Operation(summary = "Get transaction stats", description = "Get detailed transaction statistics")
    public ResponseEntity<Map<String, Object>> getUserStats(Authentication authentication) {
        
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        List<Transaction> allTransactions = transactionRepository.findByUserOrderByTransactionDateDesc(user);
        
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalTransactions", allTransactions.size());
        
        // Count by type
        Map<String, Long> typeBreakdown = new HashMap<>();
        for (Transaction t : allTransactions) {
            String type = t.getTransactionType().name();
            typeBreakdown.put(type, typeBreakdown.getOrDefault(type, 0L) + 1);
        }
        stats.put("typeBreakdown", typeBreakdown);
        
        // Count by category
        Map<String, Long> categoryBreakdown = new HashMap<>();
        for (Transaction t : allTransactions) {
            if (t.getCategory() != null) {
                String category = t.getCategory().name();
                categoryBreakdown.put(category, categoryBreakdown.getOrDefault(category, 0L) + 1);
            }
        }
        stats.put("categoryBreakdown", categoryBreakdown);
        
        // Recent transactions count (last 7 days)
        long recentCount = allTransactions.stream()
                .filter(t -> t.getCreatedAt().isAfter(LocalDateTime.now().minusDays(7)))
                .count();
        stats.put("recentTransactions", recentCount);
        
        return ResponseEntity.ok(stats);
    }
    
    /**
     * Create transaction record from parsed SMS data.
     * 
     * WHY: This method handles the complex logic of extracting transaction details
     * from parsed SMS fields and determining transaction type. It prioritizes:
     * 1. Template type (most reliable)
     * 2. SMS keywords (fallback for edge cases)
     * 
     * Merchant name extraction: Prefers raw SMS extraction over regex capture
     * because raw SMS often contains full merchant names, while regex might capture
     * partial names due to pattern limitations.
     */
    private void createTransactionFromParsedSMS(User user, ParsedSMSDTO parsedData, String rawSms) {
        try {
            Map<String, String> fields = parsedData.getExtractedFields();
            if (fields == null || fields.isEmpty()) {
                return;
            }
            
            Transaction transaction = new Transaction();
            transaction.setUser(user);
            transaction.setRawSms(rawSms);
            
            // WHY: Extract amount and clean it (remove currency symbols, commas)
            String amountStr = fields.getOrDefault("amount", fields.get("amt"));
            if (amountStr != null) {
                // Remove all non-numeric characters except the last decimal point
                // This handles cases like "2,500.00" or "Rs. 2,500.00"
                amountStr = amountStr.replaceAll("[^0-9.]", ""); // Remove currency symbols, commas
                // Handle multiple decimal points by keeping only the last one
                int lastDotIndex = amountStr.lastIndexOf('.');
                if (lastDotIndex != -1) {
                    String beforeDot = amountStr.substring(0, lastDotIndex).replaceAll("\\.", "");
                    String afterDot = amountStr.substring(lastDotIndex);
                    amountStr = beforeDot + afterDot;
                }
                if (!amountStr.isEmpty()) {
                    transaction.setAmount(new BigDecimal(amountStr));
                }
            }
            
            transaction.setCurrency(fields.getOrDefault("currency", "INR"));
            
            // WHY: Determine transaction type with fallback logic:
            // 1. Template type is most reliable (e.g., CREDIT_UPI → CREDIT)
            // 2. SMS keywords as fallback (e.g., "credited" → CREDIT)
            // This ensures correct classification even if template type is missing
            String templateTypeStr = parsedData.getTemplateType();
            if (templateTypeStr != null && !templateTypeStr.isBlank()) {
                String tt = templateTypeStr.toUpperCase();
                if (tt.startsWith("CREDIT") && !tt.contains("CARD_SPEND") && !tt.contains("CARD_PAYMENT")) {
                    transaction.setTransactionType(TransactionType.CREDIT);
                } else if (tt.startsWith("DEBIT") || tt.contains("CARD_SPEND") || tt.contains("WITHDRAWAL") || "ATM_WITHDRAWAL".equals(tt) || "CASH_WITHDRAWAL".equals(tt) || "DEBIT_CARD".equals(tt)) {
                    transaction.setTransactionType(TransactionType.DEBIT);
                } else if (tt.startsWith("BILL") || "BILL_PAYMENT".equals(tt) || "BILL_DUE".equals(tt)) {
                    transaction.setTransactionType(TransactionType.BILL);
                } else {
                    transaction.setTransactionType(TransactionType.DEBIT);
                }
            } else {
                // WHY: Fallback to keyword matching if template type unavailable
                String rawLower = rawSms.toLowerCase();
                if (rawLower.contains("credited") || rawLower.contains("credited with") || rawLower.contains("credit ") || rawLower.contains("received") || rawLower.contains("deposit") || rawLower.contains("refund")) {
                    transaction.setTransactionType(TransactionType.CREDIT);
                } else if (rawLower.contains("bill") || rawLower.contains("due date") || rawLower.contains("payment due")) {
                    transaction.setTransactionType(TransactionType.BILL);
                } else if (rawLower.contains("debited") || rawLower.contains("spent") || rawLower.contains("withdrawn") || rawLower.contains("paid") || rawLower.contains("purchase")) {
                    transaction.setTransactionType(TransactionType.DEBIT);
                } else {
                    transaction.setTransactionType(TransactionType.DEBIT);
                }
            }
            
            // Extract other fields
            transaction.setAccountId(fields.getOrDefault("accountId", fields.getOrDefault("account", null)));
            
            String balanceStr = fields.get("balance");
            if (balanceStr != null) {
                // Remove all non-numeric characters except the last decimal point
                balanceStr = balanceStr.replaceAll("[^0-9.]", "");
                // Handle multiple decimal points by keeping only the last one
                int lastDotIndex = balanceStr.lastIndexOf('.');
                if (lastDotIndex != -1) {
                    String beforeDot = balanceStr.substring(0, lastDotIndex).replaceAll("\\.", "");
                    String afterDot = balanceStr.substring(lastDotIndex);
                    balanceStr = beforeDot + afterDot;
                }
                if (!balanceStr.isEmpty()) {
                    transaction.setBalance(new BigDecimal(balanceStr));
                }
            }
            
            // WHY: Merchant name extraction prioritizes raw SMS over regex capture
            // Raw SMS often contains full merchant names (e.g., "ZOMATO"), while regex
            // might capture partial names due to pattern limitations. We prefer longer
            // names as they're more complete and useful for categorization.
            String merchantFromFields = fields.getOrDefault("merchant", fields.getOrDefault("merchantName", fields.get("vendor")));
            if (merchantFromFields != null && !merchantFromFields.isBlank()) {
                merchantFromFields = parsingUtil.parseMerchantName(merchantFromFields);
            }
            String fromRawSms = extractMerchantFromRawSms(rawSms);
            if (fromRawSms != null && !fromRawSms.isBlank()) {
                fromRawSms = parsingUtil.parseMerchantName(fromRawSms);
            }
            // WHY: Prefer longer merchant name (usually more complete)
            if (fromRawSms != null && fromRawSms.length() > 1
                    && (merchantFromFields == null || merchantFromFields.length() < 2 || fromRawSms.length() >= merchantFromFields.length())) {
                transaction.setMerchantName(fromRawSms);
            } else if (merchantFromFields != null && merchantFromFields.length() > 1) {
                transaction.setMerchantName(merchantFromFields);
            }
            transaction.setReferenceNumber(fields.getOrDefault("referenceNumber", fields.getOrDefault("reference", null)));
            transaction.setPaymentMode(fields.getOrDefault("paymentMode", fields.getOrDefault("mode", null)));
            transaction.setBankName(parsedData.getBankName());
            
            // Parse transaction date from extracted date field
            String dateStr = fields.getOrDefault("date", fields.get("transactionDate"));
            if (dateStr != null && !dateStr.isBlank()) {
                LocalDate txDate = parseTransactionDate(dateStr.trim());
                if (txDate != null) {
                    transaction.setTransactionDate(txDate);
                }
            }
            if (transaction.getTransactionDate() == null) {
                transaction.setTransactionDate(LocalDate.now());
            }
            
            // Auto-categorize based on merchant
            if (transaction.getMerchantName() != null) {
                transaction.setCategory(smsParserEngine.identifyTransactionCategory(transaction.getMerchantName()));
            }
            
            transactionRepository.save(transaction);
            log.info("Created transaction for user {}: {} {}", user.getUsername(), 
                    transaction.getAmount(), transaction.getCurrency());
            
        } catch (Exception e) {
            log.error("Error creating transaction from parsed SMS: {}", e.getMessage());
        }
    }
    
    /**
     * Extract full merchant/vendor name from raw SMS using pattern matching.
     * 
     * WHY: Regex templates might not capture full merchant names due to pattern limitations.
     * This method uses multiple patterns to extract merchant names from common SMS formats:
     * - "to ZOMATO.Avl" → extracts "ZOMATO"
     * - "at AMAZON on" → extracts "AMAZON"
     * - "for Electricity Bill via" → extracts "Electricity Bill"
     * 
     * Uses greedy capture and flexible delimiters to capture complete names.
     */
    private String extractMerchantFromRawSms(String rawSms) {
        if (rawSms == null || rawSms.length() < 5) return null;
        String best = null;
        // " to ZOMATO." or " to ZOMATO. Avl" or " to ZOMATO.Avl" or " via UPI to ZOMATO. Ref"
        Pattern toPattern = Pattern.compile("\\s+to\\s+([A-Za-z0-9][A-Za-z0-9\\s.&'-]+?)(?:\\.\\s*Avl|\\.\\s*Ref|\\.\\s*Bal|\\.\\s*Curr|\\.\\s*Total|\\.\\s*Ref|\\s+Avl|\\s+Ref|\\s+Bal|\\s+Curr|\\s+Total|\\.\\s*$|\\.\\s|\\s*$)", Pattern.CASE_INSENSITIVE);
        Matcher toMatcher = toPattern.matcher(rawSms);
        if (toMatcher.find()) {
            String m = toMatcher.group(1).trim();
            if (m.length() > 1 && !m.matches("(?i)INR|Rs|USD|NEFT|UPI|IMPS|ATM|CARD")) best = longer(best, m);
        }
        // " at AMAZON on " or " at NETFLIX on " or " at AMAZON."
        Pattern atPattern = Pattern.compile("\\s+at\\s+([A-Za-z0-9][A-Za-z0-9\\s.&'-]+?)(?:\\.\\s*on|\\.\\s*dated|\\.\\s*$|\\s+on\\s|\\s+dated|\\s*$)", Pattern.CASE_INSENSITIVE);
        Matcher atMatcher = atPattern.matcher(rawSms);
        if (atMatcher.find()) {
            String m = atMatcher.group(1).trim();
            if (m.length() > 1) best = longer(best, m);
        }
        // " for Electricity Bill via " or " successful for X via "
        Pattern forPattern = Pattern.compile("(?:successful\\s+)?for\\s+([A-Za-z0-9][A-Za-z0-9\\s.&'-]+?)(?:\\.|\\s+via|\\s+Ref|\\s*$)", Pattern.CASE_INSENSITIVE);
        Matcher forMatcher = forPattern.matcher(rawSms);
        if (forMatcher.find()) {
            String m = forMatcher.group(1).trim();
            if (m.length() > 1 && !m.equalsIgnoreCase("Acct")) best = longer(best, m);
        }
        // " Info: NEFT-Salary." or " Info: UPI-MerchantName. Total"
        Pattern infoPattern = Pattern.compile("Info:\\s*[A-Z]+-([A-Za-z0-9][A-Za-z0-9\\s.&'-]+?)(?:\\.|\\s+Total|\\s*$)", Pattern.CASE_INSENSITIVE);
        Matcher infoMatcher = infoPattern.matcher(rawSms);
        if (infoMatcher.find()) {
            String m = infoMatcher.group(1).trim();
            if (m.length() > 1) best = longer(best, m);
        }
        return best;
    }
    
    private static String longer(String a, String b) {
        if (a == null || a.isEmpty()) return b;
        if (b == null || b.isEmpty()) return a;
        return a.length() >= b.length() ? a : b;
    }
    
    /**
     * Parse transaction date from various formats found in SMS messages.
     * 
     * WHY: Banks use different date formats in SMS (e.g., "10-Jan-26", "2026-01-10", "10/01/2026").
     * This method tries multiple formatters to handle all common formats, defaulting to today
     * if parsing fails (better to have a transaction with today's date than no transaction).
     */
    private LocalDate parseTransactionDate(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) return null;
        DateTimeFormatter[] formatters = {
            DateTimeFormatter.ofPattern("d-MMM-yy"),
            DateTimeFormatter.ofPattern("d-MMM-yyyy"),
            DateTimeFormatter.ofPattern("dd-MMM-yy"),
            DateTimeFormatter.ofPattern("dd-MMM-yyyy"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("d/M/yy"),
            DateTimeFormatter.ofPattern("dd/MM/yy"),
            DateTimeFormatter.ISO_LOCAL_DATE
        };
        for (DateTimeFormatter f : formatters) {
            try {
                return LocalDate.parse(dateStr, f);
            } catch (DateTimeParseException ignored) {}
        }
        return null;
    }
    
    /**
     * Convert Transaction entity to DTO.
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
        dto.setTransactionDate(transaction.getTransactionDate() != null ? 
                transaction.getTransactionDate().toString() : null);
        dto.setMerchantName(transaction.getMerchantName());
        dto.setReferenceNumber(transaction.getReferenceNumber());
        dto.setPaymentMode(transaction.getPaymentMode());
        dto.setBankName(transaction.getBankName());
        dto.setRawSms(transaction.getRawSms());
        return dto;
    }
}
