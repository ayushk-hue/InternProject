package com.financemanager.service;

import com.financemanager.dto.RegexTemplateDTO;
import com.financemanager.entity.*;
import com.financemanager.exception.DuplicateTemplateException;
import com.financemanager.exception.InvalidRegexPatternException;
import com.financemanager.exception.ResourceNotFoundException;
import com.financemanager.exception.UnauthorizedActionException;
import com.financemanager.repository.RegexTemplateRepository;
import com.financemanager.repository.SubmissionRepository;
import com.financemanager.repository.UserRepository;
import com.financemanager.util.ParsingUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for managing regex templates with maker-checker workflow.
 * 
 * Template lifecycle:
 * 1. DRAFT: Maker creates template
 * 2. PENDING_APPROVAL: Maker submits for approval (creates submission record)
 * 3. ACTIVE: Checker approves template (can be used for parsing)
 * 4. DEPRECATED: Template no longer in use (kept for audit trail)
 * 
 * Why maker-checker? Separation of duties ensures:
 * - No single person can create and activate a template (prevents errors/fraud)
 * - All templates are reviewed before going live (quality control)
 * - Audit trail of who created and who approved (accountability)
 */
@Service
public class TemplateService {
    
    @Autowired
    private RegexTemplateRepository templateRepository;
    
    @Autowired
    private SubmissionRepository submissionRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private ParsingUtil parsingUtil;
    
    @Autowired
    private SMSParserEngine parserEngine;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    /**
     * Create a new template (saved as DRAFT).
     * @param dto Template details
     * @param username Maker's username
     * @return Created template
     */
    @Transactional
    public RegexTemplate createTemplate(RegexTemplateDTO dto, String username) {
        // Validate regex pattern syntax
        if (!parsingUtil.isValidRegex(dto.getRegexPattern())) {
            throw new InvalidRegexPatternException("Invalid regex pattern syntax");
        }
        
        // Validate field names
        ParsingUtil.FieldNameValidationResult fieldValidation = 
            parsingUtil.validateFieldNames(dto.getRegexPattern());
        
        if (!fieldValidation.isValid()) {
            throw new InvalidRegexPatternException(
                "Template uses non-standard field names.\n\n" + 
                fieldValidation.getMessage()
            );
        }
        
        // Get maker user
        User maker = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        
        // Create template entity
        RegexTemplate template = new RegexTemplate();
        template.setBankName(dto.getBankName());
        template.setSenderAddress(dto.getSenderAddress());
        template.setTemplateType(TemplateType.valueOf(dto.getTemplateType()));
        template.setRegexPattern(dto.getRegexPattern());
        template.setFieldMappings(dto.getFieldMappings());
        template.setSampleSms(dto.getSampleSms());
        template.setStatus(TemplateStatus.DRAFT);
        template.setCreatedBy(maker);
        
        return templateRepository.save(template);
    }
    
    /**
     * Submit template for approval.
     * Creates a submission record for checker review.
     * @param templateId Template ID
     * @param username Maker's username
     * @return Submission ID
     */
    @Transactional
    public Long submitTemplateForApproval(Long templateId, String username) {
        // Get template
        RegexTemplate template = templateRepository.findById(templateId)
                .orElseThrow(() -> new ResourceNotFoundException("Template not found: " + templateId));
        
        // Get maker
        User maker = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        
        // Verify maker owns this template
        if (!template.getCreatedBy().getId().equals(maker.getId())) {
            throw new UnauthorizedActionException("You can only submit your own templates");
        }
        
        // Verify template is in DRAFT status
        if (template.getStatus() != TemplateStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT templates can be submitted for approval");
        }
        
        // Re-validate field names before submission (double-check)
        ParsingUtil.FieldNameValidationResult fieldValidation = 
            parsingUtil.validateFieldNames(template.getRegexPattern());
        
        if (!fieldValidation.isValid()) {
            throw new InvalidRegexPatternException(
                "Cannot submit: " + fieldValidation.getMessage()
            );
        }
        
        // Check for duplicates early to provide immediate feedback
        List<RegexTemplate> existingTemplates = templateRepository
            .findBySenderAddressAndRegexPatternAndStatus(
                template.getSenderAddress(),
                template.getRegexPattern(),
                TemplateStatus.ACTIVE
            );
        
        if (!existingTemplates.isEmpty()) {
            RegexTemplate existing = existingTemplates.get(0);
            throw new DuplicateTemplateException(
                "A template with identical sender and regex pattern already exists (ID: " + 
                existing.getId() + ", created by: " + existing.getCreatedBy().getUsername() + 
                "). Please review that template or modify your pattern.",
                existing.getId()
            );
        }
        
        // Test regex against sample SMS and get extracted fields
        String parsedDataJson = null;
        if (template.getSampleSms() != null && !template.getSampleSms().isEmpty()) {
            var testResult = parserEngine.testRegexPattern(
                    template.getRegexPattern(), 
                    template.getSampleSms()
            );
            
            if (!"MATCHED".equals(testResult.getMatchStatus())) {
                throw new InvalidRegexPatternException(
                        "Regex pattern does not match sample SMS: " + testResult.getMessage());
            }
            
            // Convert extracted fields to JSON for storage
            if (testResult.getExtractedFields() != null && !testResult.getExtractedFields().isEmpty()) {
                try {
                    parsedDataJson = objectMapper.writeValueAsString(testResult.getExtractedFields());
                } catch (JsonProcessingException e) {
                    // If JSON conversion fails, continue without parsed data
                    // Log the error but don't fail the submission
                }
            }
        }
        
        // Create submission record
        Submission submission = new Submission();
        submission.setSubmissionType(SubmissionType.NEW_TEMPLATE);
        submission.setTemplate(template);
        submission.setRawSms(template.getSampleSms());
        submission.setSenderAddress(template.getSenderAddress());
        submission.setParsedData(parsedDataJson); // Include extracted fields
        submission.setStatus(SubmissionStatus.PENDING);
        submission.setSubmittedBy(maker);
        
        submission = submissionRepository.save(submission);
        
        // Update template status
        template.setStatus(TemplateStatus.PENDING_APPROVAL);
        templateRepository.save(template);
        
        return submission.getId();
    }
    
    /**
     * Get templates by status.
     * @param status Template status
     * @return List of templates
     */
    @Transactional(readOnly = true)
    public List<RegexTemplateDTO> getTemplatesByStatus(String status) {
        TemplateStatus templateStatus = TemplateStatus.valueOf(status);
        List<RegexTemplate> templates = templateRepository.findByStatus(templateStatus);
        return templates.stream().map(this::convertToDTO).collect(Collectors.toList());
    }
    
    /**
     * Get templates created by a specific maker.
     * @param username Maker's username
     * @return List of templates
     */
    @Transactional(readOnly = true)
    public List<RegexTemplateDTO> getTemplatesByMaker(String username) {
        User maker = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        
        List<RegexTemplate> templates = templateRepository.findByCreatedBy(maker);
        return templates.stream().map(this::convertToDTO).collect(Collectors.toList());
    }
    
    /**
     * Get all active templates.
     * @return List of active templates
     */
    @Transactional(readOnly = true)
    public List<RegexTemplateDTO> getActiveTemplates() {
        List<RegexTemplate> templates = templateRepository.findAllActiveTemplates();
        return templates.stream().map(this::convertToDTO).collect(Collectors.toList());
    }
    
    /**
     * Check if template exists for given sender address.
     * @param senderAddress Sender address to check
     * @return true if at least one active template exists
     */
    @Transactional(readOnly = true)
    public boolean templateExistsForSender(String senderAddress) {
        List<RegexTemplate> templates = templateRepository.findBySenderAddressAndStatus(
                senderAddress, TemplateStatus.ACTIVE);
        return !templates.isEmpty();
    }
    
    /**
     * Get templates by sender address (any status).
     * @param senderAddress Sender address
     * @return List of templates
     */
    @Transactional(readOnly = true)
    public List<RegexTemplateDTO> getTemplatesBySender(String senderAddress) {
        List<RegexTemplate> templates = templateRepository.findBySenderAddressAndStatus(
                senderAddress, TemplateStatus.ACTIVE);
        return templates.stream().map(this::convertToDTO).collect(Collectors.toList());
    }
    
    /**
     * Deprecate a template (checker action).
     * @param templateId Template ID
     * @param username Checker's username
     */
    @Transactional
    public void deprecateTemplate(Long templateId, String username) {
        RegexTemplate template = templateRepository.findById(templateId)
                .orElseThrow(() -> new ResourceNotFoundException("Template not found: " + templateId));
        
        template.setStatus(TemplateStatus.DEPRECATED);
        templateRepository.save(template);
    }
    
    /**
     * Convert template entity to DTO.
     */
    private RegexTemplateDTO convertToDTO(RegexTemplate template) {
        RegexTemplateDTO dto = new RegexTemplateDTO();
        dto.setId(template.getId());
        dto.setBankName(template.getBankName());
        dto.setSenderAddress(template.getSenderAddress());
        dto.setTemplateType(template.getTemplateType().name());
        dto.setRegexPattern(template.getRegexPattern());
        dto.setFieldMappings(template.getFieldMappings());
        dto.setSampleSms(template.getSampleSms());
        dto.setStatus(template.getStatus().name());
        
        if (template.getCreatedBy() != null) {
            Long createdById = template.getCreatedBy().getId();
            if (createdById != null) {
                dto.setCreatedBy(createdById);
            }
            dto.setCreatedByUsername(template.getCreatedBy().getUsername());
        }
        
        if (template.getApprovedBy() != null) {
            Long approvedById = template.getApprovedBy().getId();
            if (approvedById != null) {
                dto.setApprovedBy(approvedById);
            }
            dto.setApprovedByUsername(template.getApprovedBy().getUsername());
        }
        
        return dto;
    }
}
