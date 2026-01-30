package com.financemanager.entity;

/**
 * User role enum defining the three main roles in the finance management system.
 * - MAKER: Users who can parse SMS, create templates, and submit for approval
 * - CHECKER: Users who can review and approve/reject submissions from makers
 * - USER: End users who can parse their own SMS and manage their personal transactions
 * This separation ensures proper segregation of duties in financial operations.
 */
public enum UserRole {
    MAKER,
    CHECKER,
    USER
}
