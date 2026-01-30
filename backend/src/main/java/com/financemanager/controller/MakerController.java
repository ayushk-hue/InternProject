package com.financemanager.controller;

import com.financemanager.dto.*;
import com.financemanager.entity.RegexRequest;
import com.financemanager.entity.RegexRequestStatus;
import com.financemanager.entity.RegexTemplate;
import com.financemanager.repository.RegexRequestRepository;
import com.financemanager.service.SMSParserEngine;
import com.financemanager.service.TemplateService;
import com.financemanager.service.WorkflowService;
import com.financemanager.util.ParsingUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller for Maker operations.
 * 
 * Makers can:
 * 1. Parse SMS using active templates
 * 2. Submit parsed SMS for checker approval
 * 3. Create new regex templates
 * 4. Submit templates for approval
 * 5. View their own submissions
 * 
 * All endpoints require MAKER role.
 */
@RestController
@RequestMapping("/maker")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class MakerController {
    
    @Autowired
    private SMSParserEngine parserEngine;
    
    @Autowired
    private TemplateService templateService;
    
    @Autowired
    private WorkflowService workflowService;

    @Autowired
    private RegexRequestRepository regexRequestRepository;
    
    /**
     * Parse SMS using active templates with auto-suggestion for template creation.
     * 
     * Endpoint: POST /api/maker/parse-sms
     * Request: { "rawSms": "...", "senderAddress": "AD-HDFCBK" }
     * Response: { "templateId": 1, "matchStatus": "MATCHED", "extractedFields": {...} }
     * 
     * Enhanced to suggest template creation if no template exists for the sender.
     */
    @PostMapping("/parse-sms")
    public ResponseEntity<ParsedSMSDTO> parseSMS(@Valid @RequestBody ParseSMSRequest request) {
        ParsedSMSDTO result = parserEngine.parseSMS(request.getRawSms(), request.getSenderAddress());
        
        // If no template found, check if we can suggest creating one
        if ("NO_TEMPLATE_FOUND".equals(result.getMatchStatus())) {
            result.setSuggestTemplateCreation(true);
            result.setMessage("No template found for sender: " + request.getSenderAddress() + 
                            ". Would you like to create one?");
        }
        
        return ResponseEntity.ok(result);
    }
    
    /**
     * Check if template exists for given sender address.
     * 
     * Endpoint: GET /api/maker/check-template?senderAddress=AD-HDFCBK
     * Response: { "exists": true/false, "templates": [...] }
     */
    @GetMapping("/check-template")
    public ResponseEntity<Map<String, Object>> checkTemplateExists(
            @RequestParam String senderAddress) {
        
        boolean exists = templateService.templateExistsForSender(senderAddress);
        List<RegexTemplateDTO> templates = templateService.getTemplatesBySender(senderAddress);
        
        Map<String, Object> response = new HashMap<>();
        response.put("exists", exists);
        response.put("senderAddress", senderAddress);
        response.put("templates", templates);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Submit parsed SMS for checker approval.
     * 
     * Endpoint: POST /api/maker/submit-parsed-sms
     * Request: { "rawSms": "...", "senderAddress": "...", "templateId": 1, "parsedData": {...} }
     * Response: { "message": "Submission created with ID: 123" }
     */
    @PostMapping("/submit-parsed-sms")
    public ResponseEntity<MessageResponse> submitParsedSMS(
            @Valid @RequestBody SubmitParsedSMSRequest request,
            Authentication authentication) {
        
        String username = authentication.getName();
        Long submissionId = workflowService.submitParsedSMS(request, username);
        
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponse("Submission created with ID: " + submissionId));
    }
    
    /**
     * Create new regex template (saved as DRAFT).
     * 
     * Endpoint: POST /api/maker/create-template
     * Request: { "bankName": "HDFC", "senderAddress": "AD-HDFCBK", ... }
     * Response: Template details with ID
     */
    @PostMapping("/create-template")
    public ResponseEntity<RegexTemplateDTO> createTemplate(
            @Valid @RequestBody RegexTemplateDTO dto,
            Authentication authentication) {
        
        String username = authentication.getName();
        RegexTemplate template = templateService.createTemplate(dto, username);
        
        RegexTemplateDTO responseDto = new RegexTemplateDTO();
        responseDto.setId(template.getId());
        responseDto.setBankName(template.getBankName());
        responseDto.setSenderAddress(template.getSenderAddress());
        responseDto.setTemplateType(template.getTemplateType().name());
        responseDto.setRegexPattern(template.getRegexPattern());
        responseDto.setFieldMappings(template.getFieldMappings());
        responseDto.setSampleSms(template.getSampleSms());
        responseDto.setStatus(template.getStatus().name());
        
        return ResponseEntity.status(HttpStatus.CREATED).body(responseDto);
    }
    
    /**
     * Test regex pattern against sample SMS (preview).
     * 
     * Endpoint: POST /api/maker/test-regex
     * Request: { "regexPattern": "...", "sampleSms": "..." }
     * Response: Extracted fields or error
     */
    @PostMapping("/test-regex")
    public ResponseEntity<ParsedSMSDTO> testRegex(@Valid @RequestBody TestRegexRequest request) {
        ParsedSMSDTO result = parserEngine.testRegexPattern(request.getRegexPattern(), request.getSampleSms());
        return ResponseEntity.ok(result);
    }
    
    /**
     * Submit template for checker approval.
     * 
     * Endpoint: POST /api/maker/submit-template/{templateId}
     * Response: { "message": "Template submitted for approval. Submission ID: 123" }
     */
    @PostMapping("/submit-template/{templateId}")
    public ResponseEntity<MessageResponse> submitTemplate(
            @PathVariable Long templateId,
            Authentication authentication) {
        
        String username = authentication.getName();
        Long submissionId = templateService.submitTemplateForApproval(templateId, username);
        
        return ResponseEntity.ok(new MessageResponse(
                "Template submitted for approval. Submission ID: " + submissionId));
    }
    
    /**
     * Get maker's own submissions.
     * 
     * Endpoint: GET /api/maker/my-submissions
     * Response: List of submissions
     */
    @GetMapping("/my-submissions")
    public ResponseEntity<List<SubmissionDTO>> getMySubmissions(Authentication authentication) {
        String username = authentication.getName();
        List<SubmissionDTO> submissions = workflowService.getSubmissionsByMaker(username);
        return ResponseEntity.ok(submissions);
    }
    
    /**
     * Get maker's own templates.
     * 
     * Endpoint: GET /api/maker/my-templates
     * Response: List of templates
     */
    @GetMapping("/my-templates")
    public ResponseEntity<List<RegexTemplateDTO>> getMyTemplates(Authentication authentication) {
        String username = authentication.getName();
        List<RegexTemplateDTO> templates = templateService.getTemplatesByMaker(username);
        return ResponseEntity.ok(templates);
    }
    
    /**
     * Get all active templates (for reference).
     * 
     * Endpoint: GET /api/maker/active-templates
     * Response: List of active templates
     */
    @GetMapping("/active-templates")
    public ResponseEntity<List<RegexTemplateDTO>> getActiveTemplates() {
        List<RegexTemplateDTO> templates = templateService.getActiveTemplates();
        return ResponseEntity.ok(templates);
    }

    /**
     * Get template requests from users (notifications for makers).
     * When users request a new template, makers see them here.
     * 
     * Endpoint: GET /api/maker/regex-requests
     * Response: List of regex request notifications (sender, sample SMS, requested by, etc.)
     */
    @GetMapping("/regex-requests")
    public ResponseEntity<List<RegexRequestNotificationDTO>> getRegexRequests() {
        List<RegexRequest> requests = regexRequestRepository.findAllByOrderByRequestedAtDesc();
        List<RegexRequestNotificationDTO> dtos = requests.stream().map(req -> {
            RegexRequestNotificationDTO dto = new RegexRequestNotificationDTO();
            dto.setId(req.getId());
            dto.setSenderAddress(req.getSenderAddress());
            dto.setSampleSms(req.getSampleSms());
            dto.setBankName(req.getBankName());
            dto.setRequestedBy(req.getRequestedBy() != null ? req.getRequestedBy().getUsername() : null);
            dto.setRequestedAt(req.getRequestedAt());
            dto.setStatus(req.getStatus().name());
            dto.setNotes(req.getNotes());
            return dto;
        }).toList();
        return ResponseEntity.ok(dtos);
    }
    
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
}
