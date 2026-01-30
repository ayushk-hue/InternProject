package com.financemanager.entity;

/**
 * Transaction type enum categorizing financial transactions.
 * - DEBIT: Money going out of the account
 * - CREDIT: Money coming into the account
 * - BILL: Bill payment or due date notification
 */
public enum TransactionType {
    DEBIT,
    CREDIT,
    BILL
}
