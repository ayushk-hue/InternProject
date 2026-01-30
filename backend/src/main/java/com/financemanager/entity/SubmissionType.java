package com.financemanager.entity;

/**
 * Submission type enum indicating what kind of item is being submitted for approval.
 * - NEW_TEMPLATE: A new regex template created by maker needs checker approval
 * - PARSED_SMS: An SMS parsed by maker needs checker verification before creating transaction
 */
public enum SubmissionType {
    NEW_TEMPLATE,
    PARSED_SMS
}
