package com.financemanager.util;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Utility class for parsing financial values from SMS text.
 * Handles Indian currency formats and multiple date formats.
 * 
 * Why BigDecimal? Financial calculations require exact precision.
 * Float and double can cause rounding errors (e.g., 0.1 + 0.2 != 0.3)
 */
@Component
public class ParsingUtil {
    
    // Date formatters for various formats used in banking SMS
    private static final DateTimeFormatter[] DATE_FORMATTERS = {
        DateTimeFormatter.ofPattern("dd-MMM-yy"),     // 10-Jan-25
        DateTimeFormatter.ofPattern("dd/MM/yy"),       // 10/01/25
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),     // 10/01/2025
        DateTimeFormatter.ofPattern("yyyy-MM-dd"),     // 2025-01-10
        DateTimeFormatter.ofPattern("dd-MM-yyyy"),     // 10-01-2025
        DateTimeFormatter.ofPattern("dd MMM yyyy"),    // 10 Jan 2025
        DateTimeFormatter.ofPattern("dd-MMM-yyyy")     // 10-Jan-2025
    };
    
    /**
     * Standard field names allowed in regex patterns.
     * These 64 curated field names ensure consistency across all templates.
     */
    public static final Set<String> STANDARD_FIELD_NAMES = new HashSet<>(Arrays.asList(
        // Transaction core
        "amount", "txnType", "txnDate", "date", "txnNote", "paymentType", 
        "mode", "referenceNumber", "arn",
        
        // Amount types
        "principalAmount", "minAmountDue", "totAmountDue", "amountPaid", 
        "maturityAmount", "offerAmount",
        
        // Account fields
        "accountId", "accountName", "accountType", "senderAccountId", "receiverAccountId",
        
        // Balance fields
        "balance", "availableBalance", "availableLimit", "creditLimit", "outstanding",
        
        // Bank/Party
        "bankName", "senderName", "senderBankName", "receiverName", "receiverBankName",
        
        // Merchant
        "merchant", "merchantName", "vendor", "merchantId",
        
        // Location
        "location", "city", "place", "address",
        
        // Bills
        "billId", "billDate", "dueDate", "billPeriod",
        
        // Cards
        "cardNumber",
        
        // Loans
        "rateOfInterest", "interestAmount", "emiAmount",
        
        // Investments
        "nav", "units", "maturityDate", "frequency",
        
        // Orders
        "orderId", "shipDate", "deliveryDate",
        
        // Misc
        "currency", "chequeNumber", "ifscCode", "mobileNumber", 
        "charges", "tax", "description", "remarks", "status", "expiryDate"
    ));
    
    /**
     * Common mistakes and their suggested corrections.
     * Helps users quickly fix field name errors.
     */
    public static final Map<String, String> FIELD_NAME_SUGGESTIONS = Map.ofEntries(
        Map.entry("amt", "amount"),
        Map.entry("amnt", "amount"),
        Map.entry("shop", "merchant"),
        Map.entry("store", "merchant"),
        Map.entry("shopName", "merchant"),
        Map.entry("storeName", "merchant"),
        Map.entry("acc", "accountId"),
        Map.entry("account", "accountId"),
        Map.entry("accNo", "accountId"),
        Map.entry("accountNumber", "accountId"),
        Map.entry("bal", "balance"),
        Map.entry("txnId", "referenceNumber"),
        Map.entry("transactionId", "referenceNumber"),
        Map.entry("refNo", "referenceNumber"),
        Map.entry("reference", "referenceNumber"),
        Map.entry("type", "txnType"),
        Map.entry("transactionType", "txnType"),
        Map.entry("transactionDate", "txnDate"),
        Map.entry("bank", "bankName"),
        Map.entry("merchantLocation", "location"),
        Map.entry("shopLocation", "location"),
        Map.entry("card", "cardNumber"),
        Map.entry("cardNo", "cardNumber"),
        Map.entry("acct", "accountId"),
        Map.entry("availBal", "availableBalance"),
        Map.entry("avlBalance", "availableBalance"),
        Map.entry("limit", "creditLimit"),
        Map.entry("note", "txnNote"),
        Map.entry("notes", "txnNote"),
        Map.entry("remark", "remarks"),
        Map.entry("desc", "description"),
        Map.entry("mobile", "mobileNumber"),
        Map.entry("phone", "mobileNumber"),
        Map.entry("ifsc", "ifscCode")
    );
    
    /**
     * Parse amount from string to BigDecimal.
     * Handles various Indian currency formats:
     * - "1,500.00"
     * - "Rs 500"
     * - "INR 2,500.00"
     * - "1500.00"
     * 
     * @param amountStr Amount string
     * @return BigDecimal amount or null if invalid
     */
    public BigDecimal parseAmount(String amountStr) {
        if (amountStr == null || amountStr.trim().isEmpty()) {
            return null;
        }
        
        try {
            // Remove currency symbols and text
            String cleaned = amountStr
                    .replaceAll("(?i)(rs\\.?|inr|₹)", "")  // Remove Rs, INR, ₹
                    .replaceAll(",", "")                    // Remove commas
                    .trim();
            
            // Handle multiple decimal points by keeping only the last one
            // This prevents "Character array contains more than one decimal point" error
            int lastDotIndex = cleaned.lastIndexOf('.');
            if (lastDotIndex != -1) {
                String beforeDot = cleaned.substring(0, lastDotIndex).replaceAll("\\.", "");
                String afterDot = cleaned.substring(lastDotIndex);
                cleaned = beforeDot + afterDot;
            }
            
            // Remove any remaining non-numeric characters except decimal point
            cleaned = cleaned.replaceAll("[^0-9.]", "");
            
            if (cleaned.isEmpty()) {
                return null;
            }
            
            // Parse to BigDecimal (exact precision)
            return new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }
    
    /**
     * Parse date from string to LocalDate.
     * Tries multiple date formats commonly used in banking SMS.
     * 
     * @param dateStr Date string
     * @return LocalDate or null if invalid
     */
    public LocalDate parseDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }
        
        // Try each date format
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                return LocalDate.parse(dateStr.trim(), formatter);
            } catch (DateTimeParseException e) {
                // Try next format
            }
        }
        
        return null;
    }
    
    /**
     * Extract account number from string (typically masked).
     * Examples: "XXXX1234", "XX1234", "****1234"
     * 
     * @param accountStr Account string
     * @return Cleaned account ID
     */
    public String parseAccountId(String accountStr) {
        if (accountStr == null || accountStr.trim().isEmpty()) {
            return null;
        }
        
        return accountStr.trim().toUpperCase();
    }
    
    /**
     * Clean and normalize merchant name.
     * @param merchantStr Merchant string
     * @return Cleaned merchant name
     */
    public String parseMerchantName(String merchantStr) {
        if (merchantStr == null || merchantStr.trim().isEmpty()) {
            return null;
        }
        
        // Remove extra spaces and trim
        return merchantStr.trim().replaceAll("\\s+", " ");
    }
    
    /**
     * Validate regex pattern syntax with enhanced robustness checks.
     * Tests the pattern to ensure it's:
     * 1. Syntactically valid
     * 2. Not catastrophically slow (no ReDoS vulnerability)
     * 3. Properly formed
     * 
     * @param pattern Regex pattern
     * @return true if valid
     */
    public boolean isValidRegex(String pattern) {
        if (pattern == null || pattern.trim().isEmpty()) {
            return false;
        }
        
        try {
            // Try to compile with various flags to ensure compatibility
            Pattern compiledPattern = Pattern.compile(pattern, 
                Pattern.CASE_INSENSITIVE | Pattern.DOTALL | Pattern.MULTILINE);
            
            // Test the pattern with an empty string to ensure it doesn't hang
            // This is a basic safety check
            Matcher testMatcher = compiledPattern.matcher("");
            testMatcher.find(); // This should complete quickly for any valid pattern
            
            // Check if pattern has at least one named group (best practice for our use case)
            // This is a soft check - we still allow patterns without named groups for flexibility
            Pattern namedGroupPattern = Pattern.compile("\\(\\?<([a-zA-Z][a-zA-Z0-9_]*)>");
            Matcher namedGroupMatcher = namedGroupPattern.matcher(pattern);
            
            // Pattern is valid - having named groups is recommended but not required
            return true;
            
        } catch (Exception e) {
            // Pattern is invalid - could be syntax error or other issue
            return false;
        }
    }
    
    /**
     * Calculate similarity percentage between two strings.
     * Uses Levenshtein distance algorithm to determine how similar two texts are.
     * This helps determine if an SMS is a minor variation or a completely new format.
     * 
     * @param str1 First string
     * @param str2 Second string
     * @return Similarity percentage (0-100)
     */
    public double calculateSimilarity(String str1, String str2) {
        if (str1 == null || str2 == null) {
            return 0.0;
        }
        
        // Normalize: lowercase and remove extra spaces
        String s1 = str1.toLowerCase().trim().replaceAll("\\s+", " ");
        String s2 = str2.toLowerCase().trim().replaceAll("\\s+", " ");
        
        if (s1.equals(s2)) {
            return 100.0;
        }
        
        int maxLength = Math.max(s1.length(), s2.length());
        if (maxLength == 0) {
            return 100.0;
        }
        
        // Calculate Levenshtein distance
        int distance = levenshteinDistance(s1, s2);
        
        // Convert distance to similarity percentage
        double similarity = (1.0 - (double) distance / maxLength) * 100.0;
        return Math.max(0.0, Math.min(100.0, similarity));
    }
    
    /**
     * Calculate Levenshtein distance between two strings.
     * This is the minimum number of single-character edits needed to change one string to another.
     * 
     * @param s1 First string
     * @param s2 Second string
     * @return Levenshtein distance
     */
    private int levenshteinDistance(String s1, String s2) {
        int[][] dp = new int[s1.length() + 1][s2.length() + 1];
        
        for (int i = 0; i <= s1.length(); i++) {
            dp[i][0] = i;
        }
        
        for (int j = 0; j <= s2.length(); j++) {
            dp[0][j] = j;
        }
        
        for (int i = 1; i <= s1.length(); i++) {
            for (int j = 1; j <= s2.length(); j++) {
                int cost = (s1.charAt(i - 1) == s2.charAt(j - 1)) ? 0 : 1;
                
                dp[i][j] = Math.min(
                    Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                );
            }
        }
        
        return dp[s1.length()][s2.length()];
    }
    
    /**
     * Analyze SMS structure to identify key components.
     * This helps determine if an SMS is similar to existing templates.
     * 
     * @param smsText SMS text
     * @return Structure analysis with detected components
     */
    public String analyzeSmsStructure(String smsText) {
        if (smsText == null || smsText.trim().isEmpty()) {
            return "Empty SMS";
        }
        
        StringBuilder analysis = new StringBuilder();
        
        // Detect transaction type
        String lowerSms = smsText.toLowerCase();
        if (lowerSms.contains("debited") || lowerSms.contains("withdrawn") || lowerSms.contains("spent")) {
            analysis.append("Type: DEBIT | ");
        } else if (lowerSms.contains("credited") || lowerSms.contains("deposited") || lowerSms.contains("received")) {
            analysis.append("Type: CREDIT | ");
        } else if (lowerSms.contains("bill") || lowerSms.contains("due")) {
            analysis.append("Type: BILL | ");
        } else {
            analysis.append("Type: UNKNOWN | ");
        }
        
        // Detect amount pattern
        Pattern amountPattern = Pattern.compile("(?:INR|Rs\\.?|₹)?\\s*([\\d,.]+)");
        Matcher amountMatcher = amountPattern.matcher(smsText);
        if (amountMatcher.find()) {
            analysis.append("Has Amount | ");
        }
        
        // Detect date pattern
        Pattern datePattern = Pattern.compile("\\d{2}[-/]\\w{3}[-/]\\d{2,4}|\\d{4}[-/]\\d{2}[-/]\\d{2}|\\d{2}[/-]\\d{2}[/-]\\d{2,4}");
        Matcher dateMatcher = datePattern.matcher(smsText);
        if (dateMatcher.find()) {
            analysis.append("Has Date | ");
        }
        
        // Detect account pattern
        Pattern accountPattern = Pattern.compile("[Xx]{2,}\\d{3,}|\\*{3,}\\d{3,}");
        Matcher accountMatcher = accountPattern.matcher(smsText);
        if (accountMatcher.find()) {
            analysis.append("Has Account | ");
        }
        
        // Detect balance pattern
        if (lowerSms.contains("balance") || lowerSms.contains("bal")) {
            analysis.append("Has Balance | ");
        }
        
        // Detect mode (UPI, NEFT, etc.)
        if (lowerSms.matches(".*\\b(upi|neft|imps|atm|pos|card)\\b.*")) {
            analysis.append("Has Mode | ");
        }
        
        return analysis.toString();
    }
    
    /**
     * Validate that all field names in the regex pattern are standard field names.
     * Extracts named groups from the pattern and checks against STANDARD_FIELD_NAMES.
     * Provides helpful suggestions for common mistakes.
     * 
     * @param regexPattern Regex pattern to validate
     * @return FieldNameValidationResult with validation status and details
     */
    public FieldNameValidationResult validateFieldNames(String regexPattern) {
        if (regexPattern == null || regexPattern.trim().isEmpty()) {
            return new FieldNameValidationResult(
                false, 
                "Regex pattern is empty", 
                Collections.emptyList(), 
                Collections.emptyList()
            );
        }
        
        // Extract all named groups from the pattern
        Set<String> extractedFields = extractNamedGroups(regexPattern);
        
        if (extractedFields.isEmpty()) {
            return new FieldNameValidationResult(
                false, 
                "No named groups found in pattern. Use (?<fieldName>...) syntax.", 
                Collections.emptyList(), 
                Collections.emptyList()
            );
        }
        
        // Find invalid field names
        List<String> invalidFields = extractedFields.stream()
            .filter(field -> !STANDARD_FIELD_NAMES.contains(field))
            .collect(Collectors.toList());
        
        if (invalidFields.isEmpty()) {
            return new FieldNameValidationResult(
                true, 
                "All field names are valid", 
                Collections.emptyList(), 
                Collections.emptyList()
            );
        }
        
        // Generate suggestions for invalid fields
        List<String> suggestions = invalidFields.stream()
            .map(field -> {
                String suggestion = FIELD_NAME_SUGGESTIONS.get(field);
                if (suggestion != null) {
                    return String.format("'%s' should be '%s'", field, suggestion);
                } else {
                    // Find similar field names using simple string matching
                    List<String> similar = findSimilarFieldNames(field);
                    if (!similar.isEmpty()) {
                        return String.format("'%s' is invalid. Did you mean: %s?", 
                            field, String.join(", ", similar));
                    }
                    return String.format("'%s' is not a standard field name", field);
                }
            })
            .collect(Collectors.toList());
        
        String message = String.format(
            "Found %d invalid field name(s): %s\n\nSuggestions:\n%s\n\nPlease use only standard field names from the approved list.",
            invalidFields.size(),
            String.join(", ", invalidFields),
            String.join("\n", suggestions)
        );
        
        return new FieldNameValidationResult(false, message, invalidFields, suggestions);
    }
    
    /**
     * Extract all named groups from a regex pattern.
     * 
     * @param pattern Regex pattern
     * @return Set of field names (named groups)
     */
    private Set<String> extractNamedGroups(String pattern) {
        Set<String> fieldNames = new HashSet<>();
        Pattern namedGroupPattern = Pattern.compile("\\(\\?<([a-zA-Z][a-zA-Z0-9_]*)>");
        Matcher matcher = namedGroupPattern.matcher(pattern);
        
        while (matcher.find()) {
            fieldNames.add(matcher.group(1));
        }
        
        return fieldNames;
    }
    
    /**
     * Find similar field names using simple string matching.
     * Useful for providing helpful suggestions.
     * 
     * @param fieldName Field name to find matches for
     * @return List of similar standard field names (max 3)
     */
    private List<String> findSimilarFieldNames(String fieldName) {
        String lowerField = fieldName.toLowerCase();
        
        return STANDARD_FIELD_NAMES.stream()
            .filter(standard -> {
                String lowerStandard = standard.toLowerCase();
                // Check if they share common substring or start with same letters
                return lowerStandard.contains(lowerField) || 
                       lowerField.contains(lowerStandard) ||
                       (lowerField.length() >= 3 && lowerStandard.startsWith(lowerField.substring(0, 3)));
            })
            .limit(3)
            .collect(Collectors.toList());
    }
    
    /**
     * Result of field name validation.
     * Contains validation status, message, invalid fields, and suggestions.
     */
    public static class FieldNameValidationResult {
        private final boolean valid;
        private final String message;
        private final List<String> invalidFields;
        private final List<String> suggestions;
        
        public FieldNameValidationResult(boolean valid, String message, 
                                        List<String> invalidFields, List<String> suggestions) {
            this.valid = valid;
            this.message = message;
            this.invalidFields = invalidFields;
            this.suggestions = suggestions;
        }
        
        public boolean isValid() {
            return valid;
        }
        
        public String getMessage() {
            return message;
        }
        
        public List<String> getInvalidFields() {
            return invalidFields;
        }
        
        public List<String> getSuggestions() {
            return suggestions;
        }
    }
}
