package com.financemanager.entity;

/**
 * Status for regex template creation requests.
 */
public enum RegexRequestStatus {
    PENDING,      // Request is pending, waiting for maker to create template
    FULFILLED,    // Template has been created for this request
    REJECTED      // Request was rejected or invalid
}
