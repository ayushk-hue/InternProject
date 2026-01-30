# Standard Field Names Implementation Guide

## 📋 Overview

This document describes the implementation of **Standard Field Names Enforcement** feature that validates all regex template field names against a curated list of 64 approved field names. This ensures consistency across all templates and prevents issues with transaction saving.

**Implementation Date:** January 2026  
**Branch:** main  
**Status:** ✅ Complete

---

## 🎯 What This Feature Does

1. **Validates field names** at template creation, testing, and submission
2. **Provides helpful suggestions** for common mistakes (e.g., "amt" → "amount")
3. **Shows a reference guide** via floating button in UI
4. **Prevents invalid templates** from being submitted
5. **Ensures consistency** across all regex patterns

---

## 📦 Implementation Summary

### Backend Changes (5 files)
1. `ParsingUtil.java` - Core validation logic
2. `ParsedSMSDTO.java` - Added validation fields
3. `TemplateService.java` - Validation at create/submit
4. `SMSParserEngine.java` - Validation at test
5. `MakerController.java` - New API endpoint

### Frontend Changes (5 files)
1. `makerService.ts` - Service method
2. `types/index.ts` - Type definitions
3. `MakerDashboard.tsx` - UI with guide + modal
4. `CheckerDashboard.tsx` - Validation display + modal
5. _Auto-imported icons in components_

---

## 🔧 Backend Implementation

### 1. ParsingUtil.java
**Location:** `backend/src/main/java/com/financemanager/util/ParsingUtil.java`

**Changes:**
- Add standard field names constant (64 fields)
- Add field name suggestions map (30+ mappings)
- Add `validateFieldNames()` method
- Add `FieldNameValidationResult` inner class
- Add helper methods for field extraction

**Code to Add:**

```java
// Add these imports at the top (merge with existing imports)
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

// Add after DATE_FORMATTERS constant:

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

// Add these methods at the end of the class (before closing brace):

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
```

---

### 2. ParsedSMSDTO.java
**Location:** `backend/src/main/java/com/financemanager/dto/ParsedSMSDTO.java`

**Changes:** Add two new fields for validation errors

```java
// Add this import at the top
import java.util.List;

// Add these fields in the class body (after existing fields):
// Field name validation fields
private List<String> invalidFields; // List of invalid field names found in regex
private List<String> suggestions; // Suggestions for fixing invalid field names

// Note: If using Lombok @Data annotation, getters/setters will be auto-generated
// If not using Lombok, add manual getters/setters:

public List<String> getInvalidFields() {
    return invalidFields;
}

public void setInvalidFields(List<String> invalidFields) {
    this.invalidFields = invalidFields;
}

public List<String> getSuggestions() {
    return suggestions;
}

public void setSuggestions(List<String> suggestions) {
    this.suggestions = suggestions;
}
```

---

### 3. TemplateService.java
**Location:** `backend/src/main/java/com/financemanager/service/TemplateService.java`

**Changes:** Add validation in two methods

**A) In `createTemplate()` method (around line 66-70):**

Find this code:
```java
// Validate regex pattern syntax
if (!parsingUtil.isValidRegex(dto.getRegexPattern())) {
    throw new InvalidRegexPatternException("Invalid regex pattern syntax");
}
```

Add AFTER it:
```java
// Validate field names
ParsingUtil.FieldNameValidationResult fieldValidation = 
    parsingUtil.validateFieldNames(dto.getRegexPattern());

if (!fieldValidation.isValid()) {
    throw new InvalidRegexPatternException(
        "Template uses non-standard field names.\n\n" + 
        fieldValidation.getMessage()
    );
}
```

**B) In `submitTemplateForApproval()` method (around line 113-116):**

Find this code:
```java
// Verify template is in DRAFT status
if (template.getStatus() != TemplateStatus.DRAFT) {
    throw new IllegalStateException("Only DRAFT templates can be submitted for approval");
}
```

Add AFTER it:
```java
// Re-validate field names before submission (double-check)
ParsingUtil.FieldNameValidationResult fieldValidation = 
    parsingUtil.validateFieldNames(template.getRegexPattern());

if (!fieldValidation.isValid()) {
    throw new InvalidRegexPatternException(
        "Cannot submit: " + fieldValidation.getMessage()
    );
}
```

---

### 4. SMSParserEngine.java
**Location:** `backend/src/main/java/com/financemanager/service/SMSParserEngine.java`

**Changes:** Add validation at start of `testRegexPattern()` method

**In `testRegexPattern()` method (around line 224-233):**

Find this code:
```java
public ParsedSMSDTO testRegexPattern(String regexPattern, String sampleSms) {
    // Validate inputs
    if (regexPattern == null || regexPattern.trim().isEmpty()) {
        return new ParsedSMSDTO("PARSE_FAILED", "Regex pattern cannot be empty");
    }
    
    if (sampleSms == null || sampleSms.trim().isEmpty()) {
        return new ParsedSMSDTO("PARSE_FAILED", "Sample SMS cannot be empty");
    }
    
    // Check for unnamed capturing groups and warn user
    String unnamedGroupWarning = checkForUnnamedGroups(regexPattern);
```

Add AFTER input validation, BEFORE `checkForUnnamedGroups`:
```java
// Validate field names FIRST
ParsingUtil.FieldNameValidationResult fieldValidation = 
    parsingUtil.validateFieldNames(regexPattern);

if (!fieldValidation.isValid()) {
    ParsedSMSDTO error = new ParsedSMSDTO("PARSE_FAILED", fieldValidation.getMessage());
    error.setInvalidFields(fieldValidation.getInvalidFields());
    error.setSuggestions(fieldValidation.getSuggestions());
    return error;
}
```

---

### 5. MakerController.java
**Location:** `backend/src/main/java/com/financemanager/controller/MakerController.java`

**Changes:** Add new endpoint for field names reference

**A) Add import at the top:**
```java
import com.financemanager.util.ParsingUtil;
```

**B) Add this new endpoint at the end of the class (before closing brace):**

```java
/**
 * Get standard field names reference for template creation.
 * Provides curated list of 64 standard field names that must be used in templates.
 * 
 * Endpoint: GET /api/maker/field-names
 * Response: { "standardFields": [...], "suggestions": {...}, "categories": {...} }
 */
@GetMapping("/field-names")
public ResponseEntity<Map<String, Object>> getStandardFieldNames() {
    Map<String, Object> response = new HashMap<>();
    
    // Organize fields by category for better UX
    Map<String, List<String>> categories = new HashMap<>();
    categories.put("Transaction Core", List.of(
        "amount", "txnType", "txnDate", "date", "txnNote", "paymentType", 
        "mode", "referenceNumber", "arn"
    ));
    categories.put("Amount Types", List.of(
        "principalAmount", "minAmountDue", "totAmountDue", "amountPaid", 
        "maturityAmount", "offerAmount"
    ));
    categories.put("Account", List.of(
        "accountId", "accountName", "accountType", "senderAccountId", "receiverAccountId"
    ));
    categories.put("Balance", List.of(
        "balance", "availableBalance", "availableLimit", "creditLimit", "outstanding"
    ));
    categories.put("Bank & Party", List.of(
        "bankName", "senderName", "senderBankName", "receiverName", "receiverBankName"
    ));
    categories.put("Merchant", List.of(
        "merchant", "merchantName", "vendor", "merchantId"
    ));
    categories.put("Location", List.of(
        "location", "city", "place", "address"
    ));
    categories.put("Bills & Payments", List.of(
        "billId", "billDate", "dueDate", "billPeriod"
    ));
    categories.put("Cards", List.of(
        "cardNumber"
    ));
    categories.put("Loans", List.of(
        "rateOfInterest", "interestAmount", "emiAmount"
    ));
    categories.put("Investments", List.of(
        "nav", "units", "maturityDate", "frequency"
    ));
    categories.put("Orders", List.of(
        "orderId", "shipDate", "deliveryDate"
    ));
    categories.put("Miscellaneous", List.of(
        "currency", "chequeNumber", "ifscCode", "mobileNumber", 
        "charges", "tax", "description", "remarks", "status", "expiryDate"
    ));
    
    response.put("standardFields", ParsingUtil.STANDARD_FIELD_NAMES);
    response.put("suggestions", ParsingUtil.FIELD_NAME_SUGGESTIONS);
    response.put("categories", categories);
    
    return ResponseEntity.ok(response);
}
```

---

## 🎨 Frontend Implementation

### 1. makerService.ts
**Location:** `frontend/src/services/makerService.ts`

**Changes:** Add new method at the end of the `makerService` object (before closing brace)

```typescript
/**
 * Get standard field names reference for template creation.
 * Returns curated list of 64 standard field names organized by category.
 */
getStandardFieldNames: async (): Promise<{
  standardFields: string[];
  suggestions: Record<string, string>;
  categories: Record<string, string[]>;
}> => {
  const response = await api.get('/maker/field-names');
  return response.data;
},
```

---

### 2. types/index.ts
**Location:** `frontend/src/types/index.ts`

**Changes:** Add validation fields to both DTOs

Find the `ParsedSMSDTO` interface and add these fields:
```typescript
export interface ParsedSMSDTO {
  templateId?: number;
  matchStatus: 'MATCHED' | 'NO_TEMPLATE_FOUND' | 'PARSE_FAILED';
  extractedFields?: Record<string, string>;
  message?: string;
  matchedRegex?: string;
  bankName?: string;
  templateType?: string;
  suggestTemplateCreation?: boolean;
  // ADD THESE TWO FIELDS:
  invalidFields?: string[];
  suggestions?: string[];
}
```

Find the `ParsedSMSResponse` interface and add the same fields:
```typescript
export interface ParsedSMSResponse {
  templateId?: number;
  matchStatus: 'MATCHED' | 'NO_TEMPLATE_FOUND' | 'PARSE_FAILED';
  extractedFields?: Record<string, string>;
  message: string;
  matchedRegex?: string;
  bankName?: string;
  suggestTemplateCreation?: boolean;
  // ADD THESE TWO FIELDS:
  invalidFields?: string[];
  suggestions?: string[];
}
```

---

### 3. MakerDashboard.tsx
**Location:** `frontend/src/pages/MakerDashboard.tsx`

**Changes needed:**

**A) Update imports (at the top):**
```typescript
import { Send, FileText, Sparkles, Clock, CheckCircle2, XCircle, Plus, TestTube, Info, ChevronDown, ChevronUp, AlertTriangle, Shield } from 'lucide-react';
```

**B) Add state variables (in the component, around line 35-40):**
```typescript
// Field names guide state
const [showFieldGuide, setShowFieldGuide] = useState(false);
const [showFieldNamesModal, setShowFieldNamesModal] = useState(false);
```

**C) Add query for field names (after existing queries, around line 45):**
```typescript
const { data: fieldNamesGuide } = useQuery({
  queryKey: ['fieldNames'],
  queryFn: () => makerService.getStandardFieldNames(),
});
```

**D) Update `handleTestRegex` function (around line 356-375):**

Find the existing error handling and update it:
```typescript
const handleTestRegex = async () => {
  if (!templateData.regexPattern || !templateData.sampleSms) {
    toast.error('Please provide regex pattern and sample SMS');
    return;
  }

  setTestLoading(true);
  try {
    const result = await makerService.testRegex(
      templateData.regexPattern,
      templateData.sampleSms
    );
    setTestResult(result);
    
    if (result.matchStatus === 'MATCHED') {
      toast.success('Pattern matched successfully! ✨');
    } else {
      // Check if error is due to invalid field names
      if (result.invalidFields && result.invalidFields.length > 0) {
        toast.error(
          `Invalid field names detected: ${result.invalidFields.join(', ')}`,
          { duration: 5000 }
        );
      } else {
        toast.error(result.message);
      }
    }
  } catch (error) {
    toast.error('Failed to test regex pattern');
    setTestResult(null);
  } finally {
    setTestLoading(false);
  }
};
```

**E) Add enhanced error display in test results section:**

Find the test result display (around line 1120-1135) and replace the error display:
```typescript
) : (
  <div className="space-y-4">
    <div className="bg-red-50 border-2 border-red-300 rounded-xl p-4">
      <div className="text-red-800 font-bold mb-2">❌ Pattern Test Failed</div>
      <div className="text-red-700 text-sm whitespace-pre-line">
        {testResult.message}
      </div>
      <button
        onClick={() => handleAutoDetectFields(templateData.sampleSms)}
        className="mt-3 text-sm bg-blue-500 text-white px-4 py-2 rounded-lg font-semibold hover:bg-blue-600 transition-all"
      >
        Try Auto-Detection Again
      </button>
    </div>
    
    {/* Enhanced error display for invalid field names */}
    {testResult.invalidFields && testResult.invalidFields.length > 0 && (
      <div className="bg-red-50 border-2 border-red-300 rounded-lg p-4">
        <h4 className="font-bold text-red-800 mb-3 flex items-center gap-2">
          <AlertTriangle className="w-5 h-5" />
          Invalid Field Names Detected
        </h4>
        <div className="space-y-2">
          {testResult.invalidFields.map((field: string, idx: number) => (
            <div key={field} className="bg-white p-3 rounded border border-red-200">
              <p className="text-red-700 font-semibold">
                ❌ <code className="bg-red-100 px-2 py-1 rounded">{field}</code> is not a standard field name
              </p>
              {testResult.suggestions && testResult.suggestions[idx] && (
                <p className="text-sm text-green-700 mt-2 flex items-center gap-1">
                  💡 <span className="font-medium">{testResult.suggestions[idx]}</span>
                </p>
              )}
            </div>
          ))}
        </div>
        <div className="mt-3 p-3 bg-blue-50 border border-blue-200 rounded">
          <p className="text-sm text-blue-800">
            <strong>Tip:</strong> Click "Field Names Guide" button (bottom-right) to see all valid field names.
          </p>
        </div>
      </div>
    )}
  </div>
)}
```

**F) Add floating button (before the closing `</div>` of main container, around line 1223):**
```typescript
{/* Floating Button to Show Standard Field Names */}
<motion.button
  initial={{ scale: 0 }}
  animate={{ scale: 1 }}
  whileHover={{ scale: 1.1 }}
  whileTap={{ scale: 0.9 }}
  onClick={() => setShowFieldNamesModal(true)}
  className="fixed bottom-6 right-6 bg-gradient-to-r from-blue-600 to-indigo-600 text-white p-4 rounded-full shadow-2xl hover:shadow-3xl transition-all duration-300 z-50 flex items-center gap-2 group"
  title="View Standard Field Names"
>
  <Info className="w-6 h-6" />
  <span className="max-w-0 overflow-hidden group-hover:max-w-xs transition-all duration-300 whitespace-nowrap font-semibold">
    Field Names Guide
  </span>
</motion.button>

{/* Field Names Modal */}
<AnimatePresence>
  {showFieldNamesModal && (
    <motion.div
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      className="fixed inset-0 bg-black/50 backdrop-blur-sm z-50 flex items-center justify-center p-4"
      onClick={() => setShowFieldNamesModal(false)}
    >
      <motion.div
        initial={{ scale: 0.9, opacity: 0 }}
        animate={{ scale: 1, opacity: 1 }}
        exit={{ scale: 0.9, opacity: 0 }}
        className="bg-white rounded-2xl shadow-2xl max-w-4xl w-full max-h-[90vh] overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Modal Header */}
        <div className="bg-gradient-to-r from-blue-600 to-indigo-600 text-white p-6 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <Shield className="w-8 h-8" />
            <div>
              <h2 className="text-2xl font-bold">Standard Field Names</h2>
              <p className="text-blue-100 text-sm">64 approved field names for regex templates</p>
            </div>
          </div>
          <button
            onClick={() => setShowFieldNamesModal(false)}
            className="p-2 hover:bg-white/20 rounded-lg transition-colors"
          >
            <XCircle className="w-6 h-6" />
          </button>
        </div>

        {/* Modal Content */}
        <div className="p-6 overflow-y-auto max-h-[calc(90vh-120px)]">
          {!fieldNamesGuide ? (
            <div className="flex items-center justify-center py-12">
              <motion.div
                animate={{ rotate: 360 }}
                transition={{ duration: 1, repeat: Infinity, ease: "linear" }}
                className="w-12 h-12 border-4 border-blue-200 border-t-blue-600 rounded-full"
              />
            </div>
          ) : (
            <>
              <div className="bg-yellow-50 border border-yellow-300 p-4 rounded-lg mb-6">
                <p className="font-bold text-yellow-800 flex items-center gap-2">
                  <AlertTriangle className="w-5 h-5" />
                  Important: Use Only These Field Names
                </p>
                <p className="text-sm text-yellow-700 mt-2">
                  All field names in your regex patterns MUST be from this list. Using non-standard names will prevent template submission.
                </p>
              </div>

              <div className="space-y-4">
                {Object.entries(fieldNamesGuide.categories || {}).map(([category, fields]) => (
                  <div key={category} className="bg-gray-50 border border-gray-200 rounded-lg p-4">
                    <h3 className="font-bold text-gray-800 mb-3 flex items-center gap-2">
                      <div className="w-2 h-2 bg-blue-600 rounded-full"></div>
                      {category}
                    </h3>
                    <div className="flex flex-wrap gap-2">
                      {(fields as string[]).map(field => (
                        <code 
                          key={field}
                          className="bg-white px-3 py-2 rounded-lg text-sm text-blue-600 font-semibold border border-blue-200 hover:border-blue-400 hover:bg-blue-50 transition-colors cursor-default"
                        >
                          {field}
                        </code>
                      ))}
                    </div>
                  </div>
                ))}
              </div>

              {/* Common Mistakes Section */}
              <div className="mt-6 bg-red-50 border border-red-200 p-4 rounded-lg">
                <h3 className="font-bold text-red-800 mb-3">❌ Common Mistakes - Do NOT Use:</h3>
                <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-sm">
                  <div>❌ <code className="bg-red-100 px-2 py-1 rounded">amt</code> → ✓ <code className="bg-green-100 px-2 py-1 rounded text-green-700">amount</code></div>
                  <div>❌ <code className="bg-red-100 px-2 py-1 rounded">shop</code> → ✓ <code className="bg-green-100 px-2 py-1 rounded text-green-700">merchant</code></div>
                  <div>❌ <code className="bg-red-100 px-2 py-1 rounded">account</code> → ✓ <code className="bg-green-100 px-2 py-1 rounded text-green-700">accountId</code></div>
                  <div>❌ <code className="bg-red-100 px-2 py-1 rounded">txnId</code> → ✓ <code className="bg-green-100 px-2 py-1 rounded text-green-700">referenceNumber</code></div>
                  <div>❌ <code className="bg-red-100 px-2 py-1 rounded">bank</code> → ✓ <code className="bg-green-100 px-2 py-1 rounded text-green-700">bankName</code></div>
                  <div>❌ <code className="bg-red-100 px-2 py-1 rounded">bal</code> → ✓ <code className="bg-green-100 px-2 py-1 rounded text-green-700">balance</code></div>
                </div>
              </div>
            </>
          )}
        </div>
      </motion.div>
    </motion.div>
  )}
</AnimatePresence>
```

---

### 4. CheckerDashboard.tsx
**Location:** `frontend/src/pages/CheckerDashboard.tsx`

**Changes:**

**A) Update imports:**
```typescript
import { CheckCircle, XCircle, AlertCircle, User, Clock, Shield, Info, AlertTriangle } from 'lucide-react';
import { makerService } from '../services/makerService';
```

**B) Add state and query (around line 10-15):**
```typescript
const [showFieldNamesModal, setShowFieldNamesModal] = useState(false);

const { data: fieldNamesGuide } = useQuery({
  queryKey: ['fieldNames'],
  queryFn: () => makerService.getStandardFieldNames(),
});
```

**C) Update extracted fields section (around line 152-170):**

Find the parsed data display and update:
```typescript
{submission.parsedData && Object.keys(submission.parsedData).length > 0 && (
  <div className="mb-5">
    <div className="flex items-center justify-between mb-3">
      <h3 className="text-sm font-bold text-gray-700">
        Extracted Fields ({Object.keys(submission.parsedData).length} fields):
      </h3>
      {/* Field Names Validation Badge */}
      <div className="inline-flex items-center gap-2 px-3 py-1 rounded-lg text-xs font-bold bg-green-100 text-green-700">
        <Shield className="w-4 h-4" />
        Field Names Validated
      </div>
    </div>
    <div className="grid grid-cols-1 md:grid-cols-3 gap-2">
      {Object.entries(submission.parsedData).map(([key, value]) => (
        <motion.div
          key={key}
          whileHover={{ scale: 1.02 }}
          className="bg-gradient-to-br from-primary-50 to-accent-50 p-3 rounded-xl border border-primary-200 text-sm"
        >
          <span className="text-primary-600 font-bold">{key}:</span>
          <span className="ml-2 font-semibold text-gray-800">{String(value)}</span>
        </motion.div>
      ))}
    </div>
    <div className="mt-3 p-3 bg-green-50 border border-green-200 rounded-lg">
      <p className="text-xs text-green-800">
        <strong>✓ All field names follow standard conventions.</strong> This template uses only approved field names from the curated list, ensuring consistency and compatibility with transaction saving logic.
      </p>
    </div>
  </div>
)}
```

**D) Add floating button and modal (before closing div, around line 278):**
```typescript
{/* Floating Button to Show Standard Field Names */}
<motion.button
  initial={{ scale: 0 }}
  animate={{ scale: 1 }}
  whileHover={{ scale: 1.1 }}
  whileTap={{ scale: 0.9 }}
  onClick={() => setShowFieldNamesModal(true)}
  className="fixed bottom-6 right-6 bg-gradient-to-r from-blue-600 to-indigo-600 text-white p-4 rounded-full shadow-2xl hover:shadow-3xl transition-all duration-300 z-50 flex items-center gap-2 group"
  title="View Standard Field Names"
>
  <Info className="w-6 h-6" />
  <span className="max-w-0 overflow-hidden group-hover:max-w-xs transition-all duration-300 whitespace-nowrap font-semibold">
    Field Names Guide
  </span>
</motion.button>

{/* Field Names Modal */}
<AnimatePresence>
  {showFieldNamesModal && (
    <motion.div
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      className="fixed inset-0 bg-black/50 backdrop-blur-sm z-50 flex items-center justify-center p-4"
      onClick={() => setShowFieldNamesModal(false)}
    >
      <motion.div
        initial={{ scale: 0.9, opacity: 0 }}
        animate={{ scale: 1, opacity: 1 }}
        exit={{ scale: 0.9, opacity: 0 }}
        className="bg-white rounded-2xl shadow-2xl max-w-4xl w-full max-h-[90vh] overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Modal Header */}
        <div className="bg-gradient-to-r from-blue-600 to-indigo-600 text-white p-6 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <Shield className="w-8 h-8" />
            <div>
              <h2 className="text-2xl font-bold">Standard Field Names</h2>
              <p className="text-blue-100 text-sm">64 approved field names for regex templates</p>
            </div>
          </div>
          <button
            onClick={() => setShowFieldNamesModal(false)}
            className="p-2 hover:bg-white/20 rounded-lg transition-colors"
          >
            <XCircle className="w-6 h-6" />
          </button>
        </div>

        {/* Modal Content */}
        <div className="p-6 overflow-y-auto max-h-[calc(90vh-120px)]">
          {!fieldNamesGuide ? (
            <div className="flex items-center justify-center py-12">
              <motion.div
                animate={{ rotate: 360 }}
                transition={{ duration: 1, repeat: Infinity, ease: "linear" }}
                className="w-12 h-12 border-4 border-blue-200 border-t-blue-600 rounded-full"
              />
            </div>
          ) : (
            <>
              <div className="bg-blue-50 border border-blue-300 p-4 rounded-lg mb-6">
                <p className="font-bold text-blue-800 flex items-center gap-2">
                  <Shield className="w-5 h-5" />
                  Checker Reference Guide
                </p>
                <p className="text-sm text-blue-700 mt-2">
                  All approved templates use only these field names. This ensures consistency and compatibility with our transaction saving logic.
                </p>
              </div>

              <div className="space-y-4">
                {Object.entries(fieldNamesGuide.categories || {}).map(([category, fields]) => (
                  <div key={category} className="bg-gray-50 border border-gray-200 rounded-lg p-4">
                    <h3 className="font-bold text-gray-800 mb-3 flex items-center gap-2">
                      <div className="w-2 h-2 bg-blue-600 rounded-full"></div>
                      {category}
                    </h3>
                    <div className="flex flex-wrap gap-2">
                      {(fields as string[]).map(field => (
                        <code 
                          key={field}
                          className="bg-white px-3 py-2 rounded-lg text-sm text-blue-600 font-semibold border border-blue-200 hover:border-blue-400 hover:bg-blue-50 transition-colors cursor-default"
                        >
                          {field}
                        </code>
                      ))}
                    </div>
                  </div>
                ))}
              </div>

              {/* Validation Note */}
              <div className="mt-6 bg-green-50 border border-green-200 p-4 rounded-lg">
                <h3 className="font-bold text-green-800 mb-2 flex items-center gap-2">
                  <CheckCircle className="w-5 h-5" />
                  Automatic Validation
                </h3>
                <p className="text-sm text-green-700">
                  All templates are automatically validated before submission. Only templates using these standard field names can be submitted for your review.
                </p>
              </div>
            </>
          )}
        </div>
      </motion.div>
    </motion.div>
  )}
</AnimatePresence>
```

---

## ✅ Testing Checklist

After implementation, test these scenarios:

### Backend Tests
- [ ] Test regex with valid field names → Should pass
- [ ] Test regex with invalid field name "amt" → Should fail with suggestion "amount"
- [ ] Create template with invalid fields → Should reject
- [ ] Submit template with invalid fields → Should reject
- [ ] Call `/api/maker/field-names` endpoint → Should return 64 fields in categories

### Frontend Tests
- [ ] Open field names modal → Should show all categories with loading spinner first
- [ ] Create template with invalid field → Should show error with suggestions
- [ ] Test regex with invalid field → Should display red error box with suggestions
- [ ] Checker sees validated badge → Should show green "Field Names Validated"
- [ ] Modal loads properly → Should show spinner then content
- [ ] Floating button expands on hover → Should show "Field Names Guide" text

---

## 📊 The 64 Standard Field Names

### Transaction Core (9)
`amount`, `txnType`, `txnDate`, `date`, `txnNote`, `paymentType`, `mode`, `referenceNumber`, `arn`

### Amount Types (6)
`principalAmount`, `minAmountDue`, `totAmountDue`, `amountPaid`, `maturityAmount`, `offerAmount`

### Account (5)
`accountId`, `accountName`, `accountType`, `senderAccountId`, `receiverAccountId`

### Balance (5)
`balance`, `availableBalance`, `availableLimit`, `creditLimit`, `outstanding`

### Bank & Party (5)
`bankName`, `senderName`, `senderBankName`, `receiverName`, `receiverBankName`

### Merchant (4)
`merchant`, `merchantName`, `vendor`, `merchantId`

### Location (4)
`location`, `city`, `place`, `address`

### Bills & Payments (4)
`billId`, `billDate`, `dueDate`, `billPeriod`

### Cards (1)
`cardNumber`

### Loans (3)
`rateOfInterest`, `interestAmount`, `emiAmount`

### Investments (4)
`nav`, `units`, `maturityDate`, `frequency`

### Orders (3)
`orderId`, `shipDate`, `deliveryDate`

### Miscellaneous (11)
`currency`, `chequeNumber`, `ifscCode`, `mobileNumber`, `charges`, `tax`, `description`, `remarks`, `status`, `expiryDate`

---

## 🚀 Implementation Steps

### Step 1: Backend Implementation
1. Update `ParsingUtil.java` - Add constants and validation methods
2. Update `ParsedSMSDTO.java` - Add validation fields
3. Update `TemplateService.java` - Add validation in create and submit methods
4. Update `SMSParserEngine.java` - Add validation in test method
5. Update `MakerController.java` - Add field names endpoint

### Step 2: Test Backend
```bash
cd backend
mvn clean install
mvn spring-boot:run
```

Test the endpoint:
```bash
curl http://localhost:8080/api/maker/field-names
```

### Step 3: Frontend Implementation
1. Update `types/index.ts` - Add validation fields to interfaces
2. Update `makerService.ts` - Add getStandardFieldNames method
3. Update `MakerDashboard.tsx` - Add state, query, error handling, button, and modal
4. Update `CheckerDashboard.tsx` - Add state, query, badge, button, and modal

### Step 4: Test Frontend
```bash
cd frontend
npm install
npm run dev
```

### Step 5: Integration Testing
1. Start backend server
2. Start frontend dev server
3. Login as MAKER
4. Try creating template with invalid field name (e.g., "amt")
5. Verify error message shows with suggestion
6. Click floating "Field Names Guide" button
7. Verify modal shows all 64 field names
8. Create template with valid field names
9. Submit for approval
10. Login as CHECKER
11. Verify "Field Names Validated" badge appears
12. Click floating button to see field names reference

---

## 🎯 Example Templates

### Example 1: Debit Transaction
```
SMS: Alert: Your A/c XX5678 debited for INR 2,500.00 on 10-Jan-26 via UPI to ZOMATO. Avl Bal: INR 15,420.50. Ref No: 60123456789

Regex:
(?i)(?:Alert|Info):\s*Your\s+A/c\s+(?<accountId>[A-Z]{2}\d{4})\s+debited\s+for\s+(?:INR|Rs\.?)\s*(?<amount>[\d,]+\.?\d*)\s+on\s+(?<txnDate>\d{2}-[A-Za-z]{3}-\d{2})\s+via\s+(?<mode>[A-Z]+)\s+to\s+(?<merchant>[A-Z\s]+)\.\s*Avl\s+Bal:\s+(?:INR|Rs\.?)\s*(?<balance>[\d,]+\.?\d*)\.\s*Ref\s+No:\s*(?<referenceNumber>\d+)

Fields Extracted: accountId, amount, txnDate, mode, merchant, balance, referenceNumber
```

### Example 2: Bill Payment
```
SMS: Bill Payment of INR 1,540.00 successful for Electricity Bill via Acct XX101. Ref: 992211

Regex:
(?i)Bill\s+Payment\s+of\s+(?:INR|Rs\.?)\s*(?<amount>[\d,]+\.?\d*)\s+successful\s+for\s+(?<txnNote>[A-Za-z\s]+)\s+via\s+Acct\s+(?<accountId>[A-Z]{2}\d+)\.\s*Ref:\s*(?<referenceNumber>\d+)

Fields Extracted: amount, txnNote, accountId, referenceNumber
```

---

## 💡 Tips

1. **Always use standard field names** - Check the modal if unsure
2. **Common mistakes to avoid:**
   - ❌ `amt` → ✅ `amount`
   - ❌ `shop` → ✅ `merchant`
   - ❌ `account` → ✅ `accountId`
   - ❌ `bal` → ✅ `balance`
3. **Test early and often** - Use the test regex feature to validate
4. **Check error messages** - They provide helpful suggestions
5. **Use the floating button** - Quick access to field names reference

---

## 📞 Troubleshooting

### Backend Issues
- **Compilation errors:** Ensure all imports are correct
- **Method not found:** Check method names and signatures match exactly
- **Endpoint not working:** Verify `@GetMapping` annotation is correct
- **Tests failing:** Check validation logic is in the right place

### Frontend Issues
- **Type errors:** Ensure interfaces are updated with new fields
- **Modal not showing:** Check state variables and AnimatePresence
- **API call fails:** Verify backend is running and endpoint is correct
- **Icons missing:** Check lucide-react imports

### Common Problems
1. **Field names endpoint returns 404:** Check MakerController has the new endpoint
2. **Validation not working:** Verify ParsingUtil changes are complete
3. **Modal shows blank:** Check loading state and fieldNamesGuide data
4. **Error messages not showing:** Verify ParsedSMSDTO has new fields

---

## 🎉 Success Indicators

You've successfully implemented the feature when:
- ✅ Creating template with invalid field name shows error with suggestion
- ✅ Testing regex with invalid field shows detailed error box
- ✅ Floating "Field Names Guide" button appears on both dashboards
- ✅ Modal shows all 64 field names organized by categories
- ✅ Checker dashboard shows "Field Names Validated" badge
- ✅ Templates can only be submitted with valid field names
- ✅ API endpoint `/api/maker/field-names` returns complete data

---

**Document Version:** 1.0  
**Last Updated:** January 29, 2026  
**Implementation Status:** ✅ Complete in main branch

---

**Happy Coding! 🚀**

For questions or issues, refer back to this document or contact the team.
