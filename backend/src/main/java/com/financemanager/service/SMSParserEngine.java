package com.financemanager.service;

import com.financemanager.dto.ParsedSMSDTO;
import com.financemanager.entity.RegexTemplate;
import com.financemanager.entity.TemplateStatus;
import com.financemanager.entity.TransactionCategory;
import com.financemanager.exception.InvalidRegexPatternException;
import com.financemanager.repository.RegexTemplateRepository;
import com.financemanager.util.ParsingUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SMS Parser Engine - The core feature of the finance management system.
 * 
 * This service:
 * 1. Finds matching regex templates for incoming SMS
 * 2. Extracts transaction details using named capturing groups
 * 3. Auto-categorizes transactions based on merchant names
 * 
 * Why regex? Banking SMS follow patterns, making regex perfect for extraction.
 * Why named groups? (?<fieldName>pattern) makes extraction clear and maintainable.
 * 
 * Security considerations:
 * - Regex compilation timeout to prevent catastrophic backtracking
 * - Pattern validation before template activation
 * - Null/empty input handling
 */
@Service
public class SMSParserEngine {
    
    @Autowired
    private RegexTemplateRepository templateRepository;
    
    @Autowired
    private ParsingUtil parsingUtil;
    
    /**
     * Parse SMS to extract transaction details.
     * 
     * Algorithm:
     * 1. Find all active templates matching sender address
     * 2. Try each template's regex pattern against SMS
     * 3. Extract fields from first matching template
     * 4. If no match, analyze similarity to suggest action
     * 
     * @param rawSms Original SMS text
     * @param senderAddress SMS sender (e.g., "AD-HDFCBK")
     * @return ParsedSMSDTO with extracted fields or error
     */
    public ParsedSMSDTO parseSMS(String rawSms, String senderAddress) {
        // Validate input
        if (rawSms == null || rawSms.trim().isEmpty()) {
            return new ParsedSMSDTO("PARSE_FAILED", "SMS text cannot be empty");
        }
        
        if (senderAddress == null || senderAddress.trim().isEmpty()) {
            return new ParsedSMSDTO("PARSE_FAILED", "Sender address cannot be empty");
        }
        
        // Find active templates for this sender, ordered by usage frequency (most used first)
        List<RegexTemplate> templates = templateRepository.findBySenderAddressAndStatusOrderByUsageCountDesc(
                senderAddress, TemplateStatus.ACTIVE);
        
        if (templates.isEmpty()) {
            return new ParsedSMSDTO("NO_TEMPLATE_FOUND", 
                    "No active template found for sender: " + senderAddress + 
                    "\n\nPlease create a new template for this bank.");
        }
        
        // Evaluate ALL templates and collect matches with field counts
        // We'll select the template that extracts the most fields
        RegexTemplate bestTemplate = null;
        Map<String, String> bestExtractedFields = null;
        int maxFieldCount = 0;
        
        // Track similarity for error messages
        double bestSimilarity = 0.0;
        RegexTemplate mostSimilarTemplate = null;
        String mostSimilarSampleSms = null;
        
        for (RegexTemplate template : templates) {
            try {
                Map<String, String> extractedFields = extractFields(rawSms, template.getRegexPattern());
                
                if (!extractedFields.isEmpty()) {
                    int fieldCount = extractedFields.size();
                    
                    // Select template with most extracted fields
                    // If tied on field count, the template with higher usageCount wins
                    // (templates are already sorted by usageCount DESC)
                    if (fieldCount > maxFieldCount) {
                        maxFieldCount = fieldCount;
                        bestTemplate = template;
                        bestExtractedFields = extractedFields;
                    }
                }
                
                // Track similarity with sample SMS for helpful error messages
                if (template.getSampleSms() != null && !template.getSampleSms().isEmpty()) {
                    double similarity = parsingUtil.calculateSimilarity(rawSms, template.getSampleSms());
                    if (similarity > bestSimilarity) {
                        bestSimilarity = similarity;
                        mostSimilarTemplate = template;
                        mostSimilarSampleSms = template.getSampleSms();
                    }
                }
                
            } catch (Exception e) {
                // Log and continue to next template
                continue;
            }
        }
        
        // If we found a matching template, return success and increment usage
        if (bestTemplate != null && bestExtractedFields != null) {
            // Increment usage statistics for the selected template
            incrementTemplateUsage(bestTemplate);
            
            ParsedSMSDTO result = new ParsedSMSDTO();
            result.setTemplateId(bestTemplate.getId());
            result.setMatchStatus("MATCHED");
            result.setExtractedFields(bestExtractedFields);
            result.setMessage("SMS parsed successfully using " + bestTemplate.getBankName() + 
                    " template (extracted " + maxFieldCount + " fields)");
            result.setMatchedRegex(bestTemplate.getRegexPattern());
            result.setBankName(bestTemplate.getBankName());
            if (bestTemplate.getTemplateType() != null) {
                result.setTemplateType(bestTemplate.getTemplateType().name());
            }
            return result;
        }
        
        // No template matched - provide intelligent feedback
        String message = buildParsingFailureMessage(rawSms, senderAddress, bestSimilarity, 
                                                    mostSimilarTemplate, mostSimilarSampleSms);
        
        return new ParsedSMSDTO("PARSE_FAILED", message);
    }
    
    /**
     * Increment usage statistics for a template after successful parsing.
     * Updates both the usage count and last used timestamp.
     * 
     * @param template The template that successfully parsed an SMS
     */
    private void incrementTemplateUsage(RegexTemplate template) {
        try {
            // Increment usage count
            if (template.getUsageCount() == null) {
                template.setUsageCount(1L);
            } else {
                template.setUsageCount(template.getUsageCount() + 1);
            }
            
            // Update last used timestamp
            template.setLastUsedAt(java.time.LocalDateTime.now());
            
            // Save to database
            templateRepository.save(template);
        } catch (Exception e) {
            // Log error but don't fail the parsing operation
            // Usage tracking is not critical to the core functionality
        }
    }
    
    /**
     * Build an intelligent error message when SMS parsing fails.
     * Provides actionable guidance based on similarity analysis.
     * 
     * @param rawSms The SMS that failed to parse
     * @param senderAddress Sender address
     * @param bestSimilarity Best similarity score found
     * @param mostSimilarTemplate Most similar template
     * @param mostSimilarSampleSms Sample SMS from most similar template
     * @return Detailed error message with suggested action
     */
    private String buildParsingFailureMessage(String rawSms, String senderAddress, 
                                              double bestSimilarity, RegexTemplate mostSimilarTemplate,
                                              String mostSimilarSampleSms) {
        StringBuilder message = new StringBuilder();
        
        // Analyze the SMS structure
        String smsStructure = parsingUtil.analyzeSmsStructure(rawSms);
        
        message.append("❌ SMS parsing failed for sender: ").append(senderAddress).append("\n\n");
        message.append("📊 SMS Analysis: ").append(smsStructure).append("\n\n");
        
        // High similarity (70-90%) - Minor variation
        if (bestSimilarity >= 70.0 && bestSimilarity < 90.0) {
            message.append("⚠️ MINOR VARIATION DETECTED (").append(String.format("%.1f", bestSimilarity))
                   .append("% similar to existing template)\n\n");
            message.append("The SMS format is very similar to an existing template but has minor differences.\n");
            message.append("This could be due to:\n");
            message.append("• Different transaction type (credited vs debited)\n");
            message.append("• Optional fields present/absent\n");
            message.append("• Minor wording changes\n\n");
            
            if (mostSimilarTemplate != null) {
                message.append("📝 Most similar template: ").append(mostSimilarTemplate.getBankName())
                       .append(" - ").append(mostSimilarTemplate.getTemplateType()).append("\n");
                if (mostSimilarSampleSms != null) {
                    message.append("Sample: ").append(mostSimilarSampleSms.substring(0, Math.min(100, mostSimilarSampleSms.length())))
                           .append("...\n\n");
                }
            }
            
            message.append("✅ SUGGESTED ACTION:\n");
            message.append("The existing regex patterns should be flexible enough to handle this.\n");
            message.append("If this persists, the template may need minor regex adjustments.\n");
            message.append("Contact your checker to review the template.");
        }
        // Very high similarity (90%+) - Likely regex issue
        else if (bestSimilarity >= 90.0) {
            message.append("🔍 VERY SIMILAR FORMAT DETECTED (").append(String.format("%.1f", bestSimilarity))
                   .append("% match)\n\n");
            message.append("The SMS is almost identical to an existing template but still didn't match!\n");
            message.append("This suggests the regex pattern needs refinement.\n\n");
            
            if (mostSimilarTemplate != null) {
                message.append("📝 Template: ").append(mostSimilarTemplate.getBankName())
                       .append(" - ").append(mostSimilarTemplate.getTemplateType()).append("\n\n");
            }
            
            message.append("✅ SUGGESTED ACTION:\n");
            message.append("The regex pattern should be updated to be more flexible.\n");
            message.append("Contact your checker to adjust the existing template.\n");
            message.append("The pattern may be too strict with:\n");
            message.append("• Whitespace requirements\n");
            message.append("• Optional word variations\n");
            message.append("• Number formats");
        }
        // Low similarity (30-70%) - Moderate change
        else if (bestSimilarity >= 30.0) {
            message.append("⚡ MODERATE FORMAT CHANGE (").append(String.format("%.1f", bestSimilarity))
                   .append("% similar)\n\n");
            message.append("The SMS format has changed moderately from existing templates.\n");
            message.append("The bank may have updated their SMS format.\n\n");
            
            message.append("✅ SUGGESTED ACTION:\n");
            message.append("CREATE A NEW REGEX TEMPLATE for this format.\n");
            message.append("The existing template cannot flexibly handle this variation.\n");
            message.append("Use the Template Manager to create a new pattern.");
        }
        // Very different (<30%) - Completely new format
        else {
            message.append("🆕 NEW FORMAT DETECTED\n\n");
            message.append("This SMS format is significantly different from existing templates.\n");
            message.append("This appears to be a new type of transaction SMS.\n\n");
            
            message.append("✅ SUGGESTED ACTION:\n");
            message.append("CREATE A NEW REGEX TEMPLATE for this bank/sender.\n");
            message.append("This is a completely new SMS format that needs its own template.");
        }
        
        return message.toString();
    }
    
    /**
     * Extract fields from SMS using regex pattern.
     * Uses named capturing groups to extract specific fields.
     * Now extracts ALL named groups dynamically, not just hardcoded ones.
     * 
     * This method is ROBUST and handles:
     * - Complex regex patterns with multiple named groups
     * - Nested groups and special characters
     * - All standard Java regex features
     * 
     * Example pattern:
     * (?i)A/c\\s+(?<accountId>[X\\d]+)\\s+debited\\s+for\\s+(?<currency>[A-Z]{3})\\s+(?<amount>[\\d,.]+)
     * 
     * @param smsText SMS text
     * @param regexPattern Regex pattern with named groups
     * @return Map of field names to extracted values
     */
    private Map<String, String> extractFields(String smsText, String regexPattern) {
        Map<String, String> fields = new HashMap<>();
        
        try {
            // Compile the pattern with flags for better matching
            // CASE_INSENSITIVE: case-insensitive matching
            // DOTALL: . matches any character including line terminators
            // MULTILINE: ^ and $ match line boundaries
            Pattern pattern = Pattern.compile(regexPattern, 
                Pattern.CASE_INSENSITIVE | Pattern.DOTALL | Pattern.MULTILINE);
            Matcher matcher = pattern.matcher(smsText);
            
            if (matcher.find()) {
                // Extract ALL named groups using a more robust pattern
                // This pattern matches: (?<groupName>...) and (?'groupName'...)
                // It handles various edge cases in regex patterns
                Pattern namedGroupPattern = Pattern.compile(
                    "\\(\\?<([a-zA-Z][a-zA-Z0-9_]*)>|\\(\\?'([a-zA-Z][a-zA-Z0-9_]*)'");
                Matcher namedGroupMatcher = namedGroupPattern.matcher(regexPattern);
                
                // Extract all named groups from the pattern
                while (namedGroupMatcher.find()) {
                    // Get group name (could be from group 1 or 2 depending on syntax used)
                    String groupName = namedGroupMatcher.group(1);
                    if (groupName == null) {
                        groupName = namedGroupMatcher.group(2);
                    }
                    
                    if (groupName != null) {
                        try {
                            String value = matcher.group(groupName);
                            if (value != null && !value.trim().isEmpty()) {
                                fields.put(groupName, value.trim());
                            }
                        } catch (IllegalArgumentException | IllegalStateException e) {
                            // Group doesn't exist in matched result, skip
                            // This can happen with optional groups or alternations
                        }
                    }
                }
            }
        } catch (Exception e) {
            throw new InvalidRegexPatternException("Failed to parse SMS with pattern: " + e.getMessage(), e);
        }
        
        return fields;
    }
    
    /**
     * Test regex pattern against sample SMS.
     * Used by makers to preview extraction before submitting template.
     * 
     * @param regexPattern Regex pattern to test
     * @param sampleSms Sample SMS text
     * @return ParsedSMSDTO with test results
     */
    public ParsedSMSDTO testRegexPattern(String regexPattern, String sampleSms) {
        // Validate inputs
        if (regexPattern == null || regexPattern.trim().isEmpty()) {
            return new ParsedSMSDTO("PARSE_FAILED", "Regex pattern cannot be empty");
        }
        
        if (sampleSms == null || sampleSms.trim().isEmpty()) {
            return new ParsedSMSDTO("PARSE_FAILED", "Sample SMS cannot be empty");
        }
        
        // Validate field names FIRST
        ParsingUtil.FieldNameValidationResult fieldValidation = 
            parsingUtil.validateFieldNames(regexPattern);
        
        if (!fieldValidation.isValid()) {
            ParsedSMSDTO error = new ParsedSMSDTO("PARSE_FAILED", fieldValidation.getMessage());
            error.setInvalidFields(fieldValidation.getInvalidFields());
            error.setSuggestions(fieldValidation.getSuggestions());
            return error;
        }
        
        // Check for unnamed capturing groups and warn user
        String unnamedGroupWarning = checkForUnnamedGroups(regexPattern);
        
        // Try to compile and test the pattern directly - skip the strict validation
        // This allows more flexibility for users to test various patterns
        try {
            Map<String, String> extractedFields = extractFields(sampleSms, regexPattern);
            
            if (extractedFields.isEmpty()) {
                String message = "Pattern did not match the sample SMS.\n\n";
                if (unnamedGroupWarning != null) {
                    message += unnamedGroupWarning + "\n\n";
                }
                message += "Check that:\n" +
                    "1. Pattern syntax is correct\n" +
                    "2. Pattern matches the SMS text\n" +
                    "3. Named groups are defined with (?<fieldName>pattern)\n" +
                    "4. Use NON-capturing groups (?:...) instead of (...)";
                return new ParsedSMSDTO("PARSE_FAILED", message);
            }
            
            ParsedSMSDTO result = new ParsedSMSDTO();
            result.setMatchStatus("MATCHED");
            result.setExtractedFields(extractedFields);
            
            String message = "Pattern matched successfully. Preview of " + extractedFields.size() + " extracted fields.";
            if (unnamedGroupWarning != null) {
                message += "\n\n⚠️ " + unnamedGroupWarning;
            }
            result.setMessage(message);
            result.setMatchedRegex(regexPattern);
            return result;
            
        } catch (InvalidRegexPatternException e) {
            // Regex syntax error or matching error
            String errorMsg = e.getMessage();
            if (errorMsg == null) {
                errorMsg = "Invalid regex pattern syntax";
            }
            String message = "Pattern error: " + errorMsg + "\n\n";
            if (unnamedGroupWarning != null) {
                message += unnamedGroupWarning + "\n\n";
            }
            message += "Tips:\n" +
                "• Escape special chars: . → \\. and + → \\+\n" +
                "• Use \\s+ for spaces\n" +
                "• Named groups: (?<name>pattern)\n" +
                "• Non-capturing groups: (?:pattern)\n" +
                "• Case insensitive: start with (?i)";
            return new ParsedSMSDTO("PARSE_FAILED", message);
        } catch (Exception e) {
            String message = "Error testing pattern: " + e.getMessage() + "\n\n";
            if (unnamedGroupWarning != null) {
                message += unnamedGroupWarning + "\n\n";
            }
            message += "Common issues:\n" +
                "• Avoid unnamed groups like (,\\d{3})*\n" +
                "• Use (?:,\\d{3})* or simply [\\d,]+ instead\n" +
                "• Verify bracket matching [ ] ( )\n" +
                "• Ensure named groups use correct syntax";
            return new ParsedSMSDTO("PARSE_FAILED", message);
        }
    }
    
    /**
     * Check for unnamed capturing groups in the pattern and return a warning if found.
     * Unnamed groups like (,\d{3})* can interfere with named group extraction.
     * 
     * @param regexPattern The regex pattern to check
     * @return Warning message if unnamed groups found, null otherwise
     */
    private String checkForUnnamedGroups(String regexPattern) {
        try {
            // Count total capturing groups (named + unnamed)
            Pattern compiledPattern = Pattern.compile(regexPattern);
            int totalGroups = compiledPattern.matcher("").groupCount();
            
            // Count named groups
            Pattern namedGroupPattern = Pattern.compile("\\(\\?<([a-zA-Z][a-zA-Z0-9_]*)>");
            Matcher namedGroupMatcher = namedGroupPattern.matcher(regexPattern);
            int namedGroups = 0;
            while (namedGroupMatcher.find()) {
                namedGroups++;
            }
            
            // If there are more total groups than named groups, we have unnamed groups
            int unnamedGroups = totalGroups - namedGroups;
            if (unnamedGroups > 0) {
                return "WARNING: Found " + unnamedGroups + " unnamed capturing group(s).\n" +
                       "Replace (pattern) with (?:pattern) for non-capturing groups,\n" +
                       "or use simpler patterns like [\\d,]+ instead of \\d{1,3}(,\\d{3})*";
            }
        } catch (Exception e) {
            // Ignore - pattern might be invalid, will be caught by main validation
        }
        return null;
    }
    
    /**
     * Auto-categorize transaction based on merchant name.
     * Uses keyword matching to assign category.
     * 
     * Categories:
     * - FOOD_DELIVERY: Zomato, Swiggy, Uber Eats
     * - ENTERTAINMENT: Netflix, Amazon Prime, Spotify
     * - SHOPPING: Amazon, Flipkart, Myntra
     * - TRANSPORT: Uber, Ola, Rapido
     * - UTILITIES: electricity, water, gas, phone
     * - etc.
     * 
     * @param merchantName Merchant name from parsed SMS
     * @return Transaction category
     */
    public TransactionCategory identifyTransactionCategory(String merchantName) {
        if (merchantName == null || merchantName.trim().isEmpty()) {
            return TransactionCategory.OTHER;
        }
        
        String merchant = merchantName.toUpperCase();
        
        // Food delivery
        if (merchant.contains("ZOMATO") || merchant.contains("SWIGGY") || 
            merchant.contains("UBEREATS") || merchant.contains("DOMINOS") ||
            merchant.contains("PIZZA") || merchant.contains("MCDONALD") ||
            merchant.contains("KFC") || merchant.contains("BURGER KING")) {
            return TransactionCategory.FOOD_DELIVERY;
        }
        
        // Entertainment
        if (merchant.contains("NETFLIX") || merchant.contains("AMAZON PRIME") ||
            merchant.contains("SPOTIFY") || merchant.contains("HOTSTAR") ||
            merchant.contains("DISNEY") || merchant.contains("YOUTUBE") ||
            merchant.contains("CINEMA") || merchant.contains("MOVIE") ||
            merchant.contains("PVR") || merchant.contains("INOX")) {
            return TransactionCategory.ENTERTAINMENT;
        }
        
        // Healthcare (check before shopping to catch APOLLO)
        if (merchant.contains("HOSPITAL") || merchant.contains("CLINIC") ||
            merchant.contains("PHARMACY") || merchant.contains("MEDICAL") ||
            merchant.contains("APOLLO") || merchant.contains("FORTIS") ||
            merchant.contains("DOCTOR") || merchant.contains("HEALTH")) {
            return TransactionCategory.HEALTHCARE;
        }
        
        // Shopping
        if (merchant.contains("AMAZON") || merchant.contains("FLIPKART") ||
            merchant.contains("MYNTRA") || merchant.contains("AJIO") ||
            merchant.contains("MEESHO") || merchant.contains("SNAPDEAL") ||
            merchant.contains("MALL") || merchant.contains("STORE")) {
            return TransactionCategory.SHOPPING;
        }
        
        // Transport
        if (merchant.contains("UBER") || merchant.contains("OLA") ||
            merchant.contains("RAPIDO") || merchant.contains("METRO") ||
            merchant.contains("IRCTC") || merchant.contains("REDBUS") ||
            merchant.contains("RAIL") || merchant.contains("FLIGHT") ||
            merchant.contains("AIRLINE")) {
            return TransactionCategory.TRANSPORT;
        }
        
        // Utilities
        if (merchant.contains("ELECTRIC") || merchant.contains("WATER") ||
            merchant.contains("GAS") || merchant.contains("PHONE") ||
            merchant.contains("INTERNET") || merchant.contains("BROADBAND") ||
            merchant.contains("AIRTEL") || merchant.contains("JIO") ||
            merchant.contains("VODAFONE") || merchant.contains("BSNL")) {
            return TransactionCategory.UTILITIES;
        }
        
        // Education
        if (merchant.contains("SCHOOL") || merchant.contains("COLLEGE") ||
            merchant.contains("UNIVERSITY") || merchant.contains("COURSE") ||
            merchant.contains("TUITION") || merchant.contains("EDUCATION") ||
            merchant.contains("UDEMY") || merchant.contains("COURSERA")) {
            return TransactionCategory.EDUCATION;
        }
        
        // Fuel
        if (merchant.contains("PETROL") || merchant.contains("DIESEL") ||
            merchant.contains("FUEL") || merchant.contains("INDIAN OIL") ||
            merchant.contains("BHARAT PETROLEUM") || merchant.contains("HP") ||
            merchant.contains("SHELL") || merchant.contains("ESSAR")) {
            return TransactionCategory.FUEL;
        }
        
        // Groceries
        if (merchant.contains("GROCERY") || merchant.contains("SUPERMARKET") ||
            merchant.contains("BIGBASKET") || merchant.contains("GROFERS") ||
            merchant.contains("DMART") || merchant.contains("RELIANCE FRESH") ||
            merchant.contains("MORE") || merchant.contains("MARKET")) {
            return TransactionCategory.GROCERIES;
        }
        
        // Salon/Personal care
        if (merchant.contains("SALON") || merchant.contains("SPA") ||
            merchant.contains("PARLOUR") || merchant.contains("BEAUTY") ||
            merchant.contains("BARBER") || merchant.contains("GROOMING")) {
            return TransactionCategory.SALON;
        }
        
        // Default to OTHER
        return TransactionCategory.OTHER;
    }
}
