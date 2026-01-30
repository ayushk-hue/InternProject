package com.financemanager.service;

import com.financemanager.dto.ReviewSubmissionRequest;
import com.financemanager.dto.SubmissionDTO;
import com.financemanager.dto.SubmitParsedSMSRequest;
import com.financemanager.entity.*;
import com.financemanager.exception.DuplicateTemplateException;
import com.financemanager.exception.ResourceNotFoundException;
import com.financemanager.exception.UnauthorizedActionException;
import com.financemanager.repository.RegexRequestRepository;
import com.financemanager.repository.RegexTemplateRepository;
import com.financemanager.repository.SubmissionRepository;
import com.financemanager.repository.TransactionRepository;
import com.financemanager.repository.UserRepository;
import com.financemanager.util.ParsingUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service for managing maker-checker workflow.
 * 
 * Workflow states:
 * - PENDING: Awaiting checker review
 * - APPROVED: Checker approved (action taken)
 * - REJECTED: Checker rejected with reason
 * 
 * Submission types:
 * - NEW_TEMPLATE: Maker created new regex template → Checker activates it
 * - PARSED_SMS: Maker parsed SMS → Checker creates transaction record
 */
@Service
public class WorkflowService {
    
    @Autowired
    private SubmissionRepository submissionRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private RegexTemplateRepository templateRepository;

    @Autowired
    private RegexRequestRepository regexRequestRepository;
    
    @Autowired
    private TransactionRepository transactionRepository;
    
    @Autowired
    private SMSParserEngine parserEngine;
    
    @Autowired
    private ParsingUtil parsingUtil;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    /**
     * Submit parsed SMS for checker approval.
     * 
     * WHY: Makers need to submit parsed SMS for validation before creating transactions.
     * This ensures data quality and prevents incorrect transactions from being recorded.
     * 
     * Auto-approval logic: If regex matched perfectly (MATCHED status), we skip checker
     * approval to speed up the workflow. This is safe because perfect regex matches are
     * reliable and don't need manual verification.
     * 
     * @param request Submission request containing parsed SMS data
     * @param username Maker's username (from JWT token)
     * @return Submission ID for tracking
     */
    @Transactional
    public Long submitParsedSMS(SubmitParsedSMSRequest request, String username) {
        User maker = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        
        RegexTemplate template = templateRepository.findById(request.getTemplateId())
                .orElseThrow(() -> new ResourceNotFoundException("Template not found: " + request.getTemplateId()));
        
        // WHY: Only ACTIVE templates can be used to ensure we're using approved, tested patterns
        if (template.getStatus() != TemplateStatus.ACTIVE) {
            throw new IllegalStateException("Can only use ACTIVE templates for parsing");
        }
        
        Submission submission = new Submission();
        submission.setSubmissionType(SubmissionType.PARSED_SMS);
        submission.setTemplate(template);
        submission.setRawSms(request.getRawSms());
        submission.setSenderAddress(request.getSenderAddress());
        
        // WHY: Store regex pattern so checker can see exactly what pattern matched
        // This helps checker understand the extraction logic and verify correctness
        submission.setMatchedRegex(request.getMatchedRegex() != null 
                ? request.getMatchedRegex() 
                : template.getRegexPattern());
        
        // WHY: Bank name improves UI display and helps checker identify the source quickly
        submission.setBankName(request.getBankName() != null 
                ? request.getBankName() 
                : template.getBankName());
        
        // WHY: Store parsed data as JSON string because Submission entity uses String field
        // This allows flexible storage of extracted fields without changing schema
        try {
            String parsedDataJson = objectMapper.writeValueAsString(request.getParsedData());
            submission.setParsedData(parsedDataJson);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize parsed data", e);
        }
        
        submission.setSubmittedBy(maker);
        
        // WHY: Auto-approve perfect matches to reduce checker workload and speed up workflow
        // Perfect regex matches are reliable, so manual review isn't necessary
        boolean autoApprove = request.getMatchStatus() != null && 
                             request.getMatchStatus().equals("MATCHED");
        
        if (autoApprove) {
            submission.setStatus(SubmissionStatus.APPROVED);
            submission.setReviewedBy(maker); // System auto-approval
            submission.setReviewedAt(LocalDateTime.now());
            submission = submissionRepository.save(submission);
            
            // WHY: Create transaction immediately since approval is automatic
            createTransactionFromSubmission(submission);
            
            return submission.getId();
        } else {
            // WHY: Manual review required for partial matches or edge cases
            submission.setStatus(SubmissionStatus.PENDING);
            submission = submissionRepository.save(submission);
            return submission.getId();
        }
    }
    
    /**
     * Get pending submissions for checker review.
     * 
     * WHY: Checkers need a queue of submissions waiting for approval.
     * Ordered by submission time (FIFO) to ensure fair processing.
     * 
     * @return List of pending submissions sorted by submission time (oldest first)
     */
    @Transactional(readOnly = true)
    public List<SubmissionDTO> getPendingSubmissions() {
        List<Submission> submissions = submissionRepository.findByStatusOrderBySubmittedAtAsc(
                SubmissionStatus.PENDING);
        return submissions.stream().map(this::convertToDTO).collect(Collectors.toList());
    }
    
    /**
     * Get submissions by maker.
     * @param username Maker's username
     * @return List of submissions
     */
    @Transactional(readOnly = true)
    public List<SubmissionDTO> getSubmissionsByMaker(String username) {
        User maker = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        
        List<Submission> submissions = submissionRepository.findBySubmittedBy(maker);
        return submissions.stream().map(this::convertToDTO).collect(Collectors.toList());
    }
    
    /**
     * Get review history for checker.
     * @param username Checker's username
     * @return List of reviewed submissions
     */
    @Transactional(readOnly = true)
    public List<SubmissionDTO> getReviewHistory(String username) {
        User checker = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        
        List<Submission> submissions = submissionRepository.findByReviewedBy(checker);
        return submissions.stream().map(this::convertToDTO).collect(Collectors.toList());
    }
    
    /**
     * Review submission (approve or reject).
     * 
     * WHY: This is the core checker workflow - validating maker submissions.
     * Separation of duties: Checkers cannot review their own submissions to prevent fraud.
     * 
     * @param submissionId Submission ID to review
     * @param request Review request with action (APPROVE/REJECT) and optional reason
     * @param username Checker's username (from JWT token)
     * @return Updated submission DTO
     */
    @Transactional
    public SubmissionDTO reviewSubmission(Long submissionId, ReviewSubmissionRequest request, String username) {
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Submission not found: " + submissionId));
        
        User checker = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        
        // WHY: Only pending submissions can be reviewed to prevent duplicate reviews
        if (submission.getStatus() != SubmissionStatus.PENDING) {
            throw new IllegalStateException("Can only review PENDING submissions");
        }
        
        // WHY: Separation of duties - prevents makers from approving their own work
        // This is a critical security control in maker-checker workflows
        if (submission.getSubmittedBy().getId().equals(checker.getId())) {
            throw new UnauthorizedActionException("You cannot review your own submissions");
        }
        
        if ("APPROVE".equalsIgnoreCase(request.getAction())) {
            approveSubmission(submission, checker);
        } else if ("REJECT".equalsIgnoreCase(request.getAction())) {
            rejectSubmission(submission, checker, request.getRejectionReason());
        } else {
            throw new IllegalArgumentException("Invalid action. Must be APPROVE or REJECT");
        }
        
        return convertToDTO(submission);
    }
    
    /**
     * Approve submission and take appropriate action.
     * 
     * WHY: Different submission types require different actions:
     * - NEW_TEMPLATE: Activate template so it can be used for parsing
     * - PARSED_SMS: Create transaction record from parsed data
     * 
     * Also updates user regex requests to FULFILLED status so users know their
     * template requests have been fulfilled.
     */
    private void approveSubmission(Submission submission, User checker) {
        submission.setStatus(SubmissionStatus.APPROVED);
        submission.setReviewedBy(checker);
        submission.setReviewedAt(LocalDateTime.now());
        
        if (submission.getSubmissionType() == SubmissionType.NEW_TEMPLATE) {
            // WHY: Activate template so it becomes available for SMS parsing
            RegexTemplate template = submission.getTemplate();
            
            // CHECK FOR DUPLICATES: Prevent exact same template from being activated
            List<RegexTemplate> duplicates = templateRepository
                .findBySenderAddressAndRegexPatternAndStatus(
                    template.getSenderAddress(),
                    template.getRegexPattern(),
                    TemplateStatus.ACTIVE
                );
            
            if (!duplicates.isEmpty()) {
                RegexTemplate existingTemplate = duplicates.get(0);
                
                // Auto-reject with detailed message
                submission.setStatus(SubmissionStatus.REJECTED);
                submission.setReviewedBy(checker);
                submission.setReviewedAt(LocalDateTime.now());
                submission.setRejectionReason(
                    "DUPLICATE TEMPLATE: An identical template (ID: " + existingTemplate.getId() + 
                    ") already exists for sender '" + template.getSenderAddress() + 
                    "' with the same regex pattern. Created by: " + 
                    existingTemplate.getCreatedBy().getUsername() + 
                    ". Please review the existing template or modify your pattern."
                );
                submissionRepository.save(submission);
                
                throw new DuplicateTemplateException(
                    "Duplicate template found. Template ID " + existingTemplate.getId() + 
                    " already has the same sender and regex pattern.",
                    existingTemplate.getId()
                );
            }
            
            // No duplicates - proceed with activation
            template.setStatus(TemplateStatus.ACTIVE);
            template.setApprovedBy(checker);
            template.setApprovedAt(LocalDateTime.now());
            templateRepository.save(template);

            // WHY: Update user regex requests to FULFILLED so users see their requests were completed
            // This provides feedback loop: user requests template → maker creates → checker approves → user sees fulfilled
            String senderAddress = template.getSenderAddress();
            if (senderAddress != null && !senderAddress.isBlank()) {
                List<RegexRequest> pendingRequests = regexRequestRepository.findBySenderAddressAndStatus(
                        senderAddress, RegexRequestStatus.PENDING);
                LocalDateTime now = LocalDateTime.now();
                for (RegexRequest req : pendingRequests) {
                    req.setStatus(RegexRequestStatus.FULFILLED);
                    req.setFulfilledBy(checker);
                    req.setFulfilledAt(now);
                    regexRequestRepository.save(req);
                }
            }
            
        } else if (submission.getSubmissionType() == SubmissionType.PARSED_SMS) {
            // WHY: Create transaction record since checker approved the parsed data
            createTransactionFromSubmission(submission);
        }
        
        submissionRepository.save(submission);
    }
    
    /**
     * Reject submission with reason.
     * 
     * WHY: Rejection reason is required so makers understand what went wrong
     * and can fix their submissions. Template submissions are reverted to DRAFT
     * so makers can edit and resubmit.
     */
    private void rejectSubmission(Submission submission, User checker, String reason) {
        // WHY: Rejection reason is mandatory for transparency and learning
        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("Rejection reason is required");
        }
        
        submission.setStatus(SubmissionStatus.REJECTED);
        submission.setReviewedBy(checker);
        submission.setReviewedAt(LocalDateTime.now());
        submission.setRejectionReason(reason);
        
        // WHY: Revert template to DRAFT so maker can fix issues and resubmit
        if (submission.getSubmissionType() == SubmissionType.NEW_TEMPLATE) {
            RegexTemplate template = submission.getTemplate();
            template.setStatus(TemplateStatus.DRAFT);
            templateRepository.save(template);
        }
        
        submissionRepository.save(submission);
    }
    
    /**
     * Create transaction record from approved submission.
     * 
     * WHY: When checker approves a parsed SMS submission, we create a transaction
     * record so it appears in the maker's transaction history.
     * 
     * IMPORTANT: Transaction belongs to the MAKER (submittedBy), not the CHECKER.
     * This ensures transaction ownership is correct - makers see their own transactions.
     */
    private void createTransactionFromSubmission(Submission submission) {
        try {
            // WHY: Parse stored JSON back to Map for field extraction
            @SuppressWarnings("unchecked")
            Map<String, String> parsedData = objectMapper.readValue(
                    submission.getParsedData(), HashMap.class);
            
            Transaction transaction = new Transaction();
            
            // WHY: Transaction ownership belongs to maker, not checker
            // This ensures correct data isolation - each user sees only their transactions
            transaction.setUser(submission.getSubmittedBy());
            
            transaction.setSubmission(submission);
            transaction.setTemplate(submission.getTemplate());
            transaction.setRawSms(submission.getRawSms());
            
            // Extract and set transaction fields
            String amount = parsedData.get("amount");
            if (amount != null) {
                BigDecimal parsedAmount = parsingUtil.parseAmount(amount);
                if (parsedAmount != null) {
                    transaction.setAmount(parsedAmount);
                }
            }
            
            String balance = parsedData.get("balance");
            if (balance != null) {
                BigDecimal parsedBalance = parsingUtil.parseAmount(balance);
                if (parsedBalance != null) {
                    transaction.setBalance(parsedBalance);
                }
            }
            
            String date = parsedData.get("date");
            if (date != null) {
                transaction.setTransactionDate(parsingUtil.parseDate(date));
            }
            
            String merchant = parsedData.getOrDefault("merchant", parsedData.get("merchantName"));
            if (merchant != null) {
                transaction.setMerchantName(parsingUtil.parseMerchantName(merchant));
                // Auto-categorize
                transaction.setCategory(parserEngine.identifyTransactionCategory(merchant));
            }
            
            transaction.setAccountId(parsedData.get("accountId"));
            transaction.setReferenceNumber(parsedData.getOrDefault("referenceNumber", parsedData.get("reference")));
            transaction.setPaymentMode(parsedData.getOrDefault("paymentMode", parsedData.get("mode")));
            transaction.setCurrency(parsedData.getOrDefault("currency", "INR"));
            transaction.setBankName(submission.getTemplate().getBankName());
            
            // Determine transaction type based on template type
            TemplateType templateType = submission.getTemplate().getTemplateType();
            if (templateType.name().startsWith("DEBIT")) {
                transaction.setTransactionType(TransactionType.DEBIT);
            } else if (templateType.name().startsWith("CREDIT")) {
                transaction.setTransactionType(TransactionType.CREDIT);
            } else if (templateType == TemplateType.BILL_DUE) {
                transaction.setTransactionType(TransactionType.BILL);
            } else {
                transaction.setTransactionType(TransactionType.DEBIT); // Default
            }
            
            transactionRepository.save(transaction);
            
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to parse submission data", e);
        }
    }
    
    /**
     * Convert submission entity to DTO.
     */
    private SubmissionDTO convertToDTO(Submission submission) {
        SubmissionDTO dto = new SubmissionDTO();
        dto.setId(submission.getId());
        dto.setSubmissionType(submission.getSubmissionType().name());
        dto.setRawSms(submission.getRawSms());
        dto.setSenderAddress(submission.getSenderAddress());
        dto.setStatus(submission.getStatus().name());
        dto.setRejectionReason(submission.getRejectionReason());
        dto.setSubmittedAt(submission.getSubmittedAt());
        dto.setReviewedAt(submission.getReviewedAt());
        
        // Set matched regex and bank name for PARSED_SMS submissions
        if (submission.getMatchedRegex() != null) {
            dto.setMatchedRegex(submission.getMatchedRegex());
        }
        if (submission.getBankName() != null) {
            dto.setBankName(submission.getBankName());
        }
        
        if (submission.getTemplate() != null) {
            dto.setTemplateId(submission.getTemplate().getId());
            
            // Include full template details for NEW_TEMPLATE submissions
            if (submission.getSubmissionType() == SubmissionType.NEW_TEMPLATE) {
                RegexTemplate template = submission.getTemplate();
                com.financemanager.dto.RegexTemplateDTO templateDTO = new com.financemanager.dto.RegexTemplateDTO();
                templateDTO.setId(template.getId());
                templateDTO.setBankName(template.getBankName());
                templateDTO.setSenderAddress(template.getSenderAddress());
                templateDTO.setTemplateType(template.getTemplateType().name());
                templateDTO.setRegexPattern(template.getRegexPattern());
                templateDTO.setFieldMappings(template.getFieldMappings());
                templateDTO.setSampleSms(template.getSampleSms());
                templateDTO.setStatus(template.getStatus().name());
                
                if (template.getCreatedBy() != null) {
                    templateDTO.setCreatedBy(template.getCreatedBy().getId());
                    templateDTO.setCreatedByUsername(template.getCreatedBy().getUsername());
                }
                
                dto.setTemplateDetails(templateDTO);
            }
        }
        
        if (submission.getSubmittedBy() != null) {
            dto.setSubmittedBy(submission.getSubmittedBy().getId());
            dto.setSubmittedByUsername(submission.getSubmittedBy().getUsername());
        }
        
        if (submission.getReviewedBy() != null) {
            dto.setReviewedBy(submission.getReviewedBy().getId());
            dto.setReviewedByUsername(submission.getReviewedBy().getUsername());
        }
        
        // Parse JSON data
        if (submission.getParsedData() != null) {
            try {
                @SuppressWarnings("unchecked")
                Map<String, String> parsedData = objectMapper.readValue(
                        submission.getParsedData(), HashMap.class);
                dto.setParsedData(parsedData);
            } catch (JsonProcessingException e) {
                // Ignore
            }
        }
        
        return dto;
    }
}
