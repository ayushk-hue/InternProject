package com.financemanager.entity;

/**
 * Template type enum defining different categories of SMS messages.
 * Each type represents a specific banking transaction or notification scenario.
 * Examples:
 * - DEBIT_UPI: Money sent via UPI (e.g., Google Pay, PhonePe)
 * - CREDIT_NEFT: Money received via NEFT transfer
 * - CREDIT_CARD_SPEND: Credit card purchase transaction
 * - DEBIT_ATM: Cash withdrawal from ATM
 * - BILL_DUE: Bill payment reminder
 * - LOW_BALANCE: Low balance alert
 */
public enum TemplateType {
    DEBIT_UPI,
    DEBIT_NEFT,
    DEBIT_ATM,
    DEBIT_POS,
    DEBIT_CARD,
    CREDIT_UPI,
    CREDIT_NEFT,
    CREDIT_RTGS,
    CREDIT_CARD_SPEND,
    CREDIT_CARD_PAYMENT,
    BILL_DUE,
    BILL_PAYMENT,
    LOW_BALANCE,
    ACCOUNT_CREDIT,
    ACCOUNT_DEBIT,
    ATM_WITHDRAWAL,
    CASH_WITHDRAWAL,
    DEBIT,    // Generic debit
    CREDIT,   // Generic credit
    BILL,     // Generic bill
    OTHER
}
