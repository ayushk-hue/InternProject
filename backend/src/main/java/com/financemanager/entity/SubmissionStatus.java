package com.financemanager.entity;

/**
 * Submission status enum tracking the approval workflow state.
 * - PENDING: Awaiting checker review
 * - APPROVED: Approved by checker (template activated or transaction created)
 * - REJECTED: Rejected by checker with reason
 */
public enum SubmissionStatus {
    PENDING,
    APPROVED,
    REJECTED
}
