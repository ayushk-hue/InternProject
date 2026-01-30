package com.financemanager.entity;

/**
 * Template status enum representing the lifecycle of a regex template.
 * - DRAFT: Template created but not yet submitted for approval
 * - PENDING_APPROVAL: Template submitted by maker, waiting for checker review
 * - ACTIVE: Template approved and can be used for parsing SMS
 * - DEPRECATED: Template no longer in use (kept for historical records)
 */
public enum TemplateStatus {
    DRAFT,
    PENDING_APPROVAL,
    ACTIVE,
    DEPRECATED
}
