package com.financemanager.controller;

import com.financemanager.dto.MessageResponse;
import com.financemanager.dto.ReviewSubmissionRequest;
import com.financemanager.dto.SubmissionDTO;
import com.financemanager.service.WorkflowService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for Checker operations.
 * 
 * Checkers can:
 * 1. View pending approval queue
 * 2. Approve or reject submissions
 * 3. View their review history
 * 
 * All endpoints require CHECKER role.
 * 
 * Key principle: Checkers cannot review their own submissions (separation of duties).
 */
@RestController
@RequestMapping("/checker")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class CheckerController {
    
    @Autowired
    private WorkflowService workflowService;
    
    /**
     * Get pending approval queue.
     * Returns all submissions waiting for checker review, sorted by submission time (FIFO).
     * 
     * Endpoint: GET /api/checker/pending-queue
     * Response: List of pending submissions with maker details
     */
    @GetMapping("/pending-queue")
    public ResponseEntity<List<SubmissionDTO>> getPendingQueue() {
        List<SubmissionDTO> submissions = workflowService.getPendingSubmissions();
        return ResponseEntity.ok(submissions);
    }
    
    /**
     * Review submission (approve or reject).
     * 
     * Endpoint: POST /api/checker/review-submission/{id}
     * Request: { "action": "APPROVE" or "REJECT", "rejectionReason": "..." }
     * 
     * If APPROVE:
     * - NEW_TEMPLATE → Template status changed to ACTIVE
     * - PARSED_SMS → Transaction record created
     * 
     * If REJECT:
     * - NEW_TEMPLATE → Template reverted to DRAFT
     * - PARSED_SMS → Rejection reason stored
     * 
     * Response: Updated submission details
     */
    @PostMapping("/review-submission/{id}")
    public ResponseEntity<SubmissionDTO> reviewSubmission(
            @PathVariable Long id,
            @Valid @RequestBody ReviewSubmissionRequest request,
            Authentication authentication) {
        
        String username = authentication.getName();
        SubmissionDTO submission = workflowService.reviewSubmission(id, request, username);
        
        return ResponseEntity.ok(submission);
    }
    
    /**
     * Get checker's review history.
     * Shows all submissions reviewed by this checker.
     * 
     * Endpoint: GET /api/checker/review-history
     * Response: List of reviewed submissions
     */
    @GetMapping("/review-history")
    public ResponseEntity<List<SubmissionDTO>> getReviewHistory(Authentication authentication) {
        String username = authentication.getName();
        List<SubmissionDTO> submissions = workflowService.getReviewHistory(username);
        return ResponseEntity.ok(submissions);
    }
    
    /**
     * Get submission details by ID.
     * 
     * Endpoint: GET /api/checker/submission/{id}
     * Response: Submission details
     */
    @GetMapping("/submission/{id}")
    public ResponseEntity<SubmissionDTO> getSubmissionDetails(@PathVariable Long id) {
        List<SubmissionDTO> allSubmissions = workflowService.getPendingSubmissions();
        SubmissionDTO submission = allSubmissions.stream()
                .filter(s -> s.getId().equals(id))
                .findFirst()
                .orElse(null);
        
        if (submission == null) {
            return ResponseEntity.notFound().build();
        }
        
        return ResponseEntity.ok(submission);
    }
}
