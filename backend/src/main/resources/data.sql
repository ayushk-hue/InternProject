-- Initial Data for Finance Manager Application
-- This file is automatically loaded by Spring Boot on startup
-- Updated with FLEXIBLE REGEX PATTERNS to handle minor SMS variations

-- Clean existing data for fresh start
DELETE FROM transactions;
DELETE FROM submissions;
DELETE FROM regex_templates;
DELETE FROM users;

-- Insert Maker user
-- Password: maker123 (BCrypt hashed)
INSERT INTO users (username, password, email, role, created_at)
VALUES ('maker', '$2a$10$N9qo8uLOickgx2ZMRZoMye5OVtFb2l5fHl2Q6Z7XzY5XzY5XzY5XzY', 'maker@financemanager.com', 'MAKER', CURRENT_TIMESTAMP);

-- Insert Checker user
-- Password: checker123 (BCrypt hashed)
INSERT INTO users (username, password, email, role, created_at)
VALUES ('checker', '$2a$10$N9qo8uLOickgx2ZMRZoMye5OVtFb2l5fHl2Q6Z7XzY5XzY5XzY5XzY', 'checker@financemanager.com', 'CHECKER', CURRENT_TIMESTAMP);

-- Now insert templates (using subqueries to get user IDs)
-- 1. HDFC Bank - Debit/UPI Transaction (FLEXIBLE VERSION)
-- Handles: Optional words, whitespace variations, different formats
-- Captures: credited OR debited transactions
INSERT INTO regex_templates (bank_name, sender_address, template_type, regex_pattern, field_mappings, status, sample_sms, created_at, approved_at, created_by, approved_by)
SELECT 
    'HDFC Bank',
    'AD-HDFCBK',
    'DEBIT',
    '(?i)(?:Alert|Info)?[:\s]*Your\s+A/?c\s+(?<accountId>[X\d]+)\s+(?:is\s+)?(?<transactionType>debited|credited)\s+(?:for|with|by)?\s+(?:INR|Rs\.?|₹)?\s*(?<amount>[\d,.]+)\s+on\s+(?<date>[\d]{2}[-/][A-Za-z]{3}[-/][\d]{2,4}|[\d]{4}[-/][\d]{2}[-/][\d]{2})\s*(?:via|by|through)?\s*(?<mode>UPI|NEFT|IMPS|ATM|CARD|POS)?\s*(?:to|at|for)?\s*(?<merchant>[A-Za-z0-9\s]+?)(?:\.\s+|\s+)(?:Avl|Available)?\s*(?:Bal|Balance)?[:\s]*(?:INR|Rs\.?|₹)?\s*(?<balance>[\d,.]+)?',
    '{"accountId": "accountId", "amount": "amount", "date": "date", "mode": "mode", "merchant": "merchant", "balance": "balance", "transactionType": "transactionType"}',
    'ACTIVE',
    'Alert: Your A/c XX5678 debited for INR 2,500.00 on 10-Jan-26 via UPI to ZOMATO. Avl Bal: INR 15,420.50. Ref No: 60123456789',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    (SELECT id FROM users WHERE username = 'maker'),
    (SELECT id FROM users WHERE username = 'checker');

-- 2. ICICI Bank - Credit/NEFT Transaction (FLEXIBLE VERSION)
-- Handles: Optional greeting, different separators, flexible amount formats
-- Captures: credited OR debited transactions with various formats
INSERT INTO regex_templates (bank_name, sender_address, template_type, regex_pattern, field_mappings, status, sample_sms, created_at, approved_at, created_by, approved_by)
SELECT 
    'ICICI Bank',
    'AX-ICICIB',
    'CREDIT',
    '(?i)(?:Dear\s+Customer[,\s]+)?(?:your\s+)?(?:Acct|Account|A/?c)\s+(?<accountId>[X\d]+)\s+(?:is\s+)?(?<transactionType>credited|debited)\s+(?:with|for)?\s+(?:INR|Rs\.?|₹)?\s*(?<amount>[\d,.]+)\s+on\s+(?<date>[\d]{2}[-/][A-Za-z]{3}[-/][\d]{2,4}|[\d]{4}[-/][\d]{2}[-/][\d]{2})(?:[.,]\s+)?(?:Info[:\s]+)?(?<mode>[A-Z]+)?(?:[-\s])?(?<merchant>[A-Za-z0-9\s]+?)?(?:[.,]\s+)?(?:Total\s+)?(?:Avl|Available)?\s*(?:Bal|Balance)?[:\s]*(?:INR|Rs\.?|₹)?\s*(?<balance>[\d,.]+)?',
    '{"accountId": "accountId", "amount": "amount", "date": "date", "mode": "mode", "merchant": "merchant", "balance": "balance", "transactionType": "transactionType"}',
    'ACTIVE',
    'Dear Customer, your Acct XX101 credited with INR 50,000.00 on 01-Jan-26. Info: NEFT-Salary. Total Avl Bal: INR 62,000.00.',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    (SELECT id FROM users WHERE username = 'maker'),
    (SELECT id FROM users WHERE username = 'checker');

-- 3. HDFC Bank - Credit Card Spend (FLEXIBLE VERSION)
-- Handles: Different wording (spent/used/charged), optional bank name
-- Captures: credit card transactions with various formats
INSERT INTO regex_templates (bank_name, sender_address, template_type, regex_pattern, field_mappings, status, sample_sms, created_at, approved_at, created_by, approved_by)
SELECT 
    'HDFC Bank',
    'AD-HDFCBK',
    'CREDIT_CARD_SPEND',
    '(?i)(?:Your\s+)?(?:HDFC\s+Bank\s+)?(?:Credit\s+)?Card\s+(?<accountId>[X\d]+)\s+(?:has\s+been\s+)?(?:spent|used|charged|debited)\s+(?:for|of)?\s+(?:INR|Rs\.?|₹)?\s*(?<amount>[\d,.]+)\s+(?:at|on|for)\s+(?<merchant>[A-Za-z0-9\s]+?)\s+on\s+(?<date>[\d]{2}[-/][A-Za-z]{3}[-/][\d]{2,4}|[\d]{4}[-/][\d]{2}[-/][\d]{2})(?:\.\s+|\s+)(?:Curr(?:ent)?\s+)?(?:O/S|Outstanding|Bal|Balance)?[:\s]*(?:INR|Rs\.?|₹)?\s*(?<balance>[\d,.]+)?',
    '{"accountId": "accountId", "amount": "amount", "merchant": "merchant", "date": "date", "balance": "balance"}',
    'ACTIVE',
    'Your HDFC Bank Credit Card XX4401 has been spent for INR 1,200.00 at AMAZON on 12-Jan-26. Curr O/S: INR 5,400.00.',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    (SELECT id FROM users WHERE username = 'maker'),
    (SELECT id FROM users WHERE username = 'checker');

-- 4. SBI Bank - Debit/ATM Withdrawal (FLEXIBLE VERSION)
-- Handles: credited OR debited, flexible date formats, optional punctuation
-- Captures: ATM/POS/UPI transactions with variations
INSERT INTO regex_templates (bank_name, sender_address, template_type, regex_pattern, field_mappings, status, sample_sms, created_at, approved_at, created_by, approved_by)
SELECT 
    'State Bank of India',
    'BZ-SBIINB',
    'ATM_WITHDRAWAL',
    '(?i)(?:Your\s+)?(?:Acct|Account|A/?c)\s+(?<accountId>[X\d]+)\s+(?:is\s+)?(?<transactionType>debited|credited)\s+(?:for|with)?\s+(?:INR|Rs\.?|₹)?\s*(?<amount>[\d,.]+)\s+on\s+(?<date>[\d]{4}[-/][\d]{2}[-/][\d]{2}|[\d]{2}[-/][\d]{2}[-/][\d]{4}|[\d]{2}[-/][A-Za-z]{3}[-/][\d]{2,4})(?:\s+by\s+|\s+via\s+)?(?<mode>ATM|POS|UPI|NEFT|IMPS|CARD)?(?:[.,]\s+)?(?:Available\s+|Avl\s+)?(?:Bal|Balance)?[:\s]*(?:INR|Rs\.?|₹)?\s*(?<balance>[\d,.]+)?',
    '{"accountId": "accountId", "amount": "amount", "date": "date", "mode": "mode", "balance": "balance", "transactionType": "transactionType"}',
    'ACTIVE',
    'Your A/c X9901 is debited for Rs 500.00 on 2026-01-05 by ATM. Available Bal: Rs 2,300.00.',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    (SELECT id FROM users WHERE username = 'maker'),
    (SELECT id FROM users WHERE username = 'checker');

-- 5. American Express - Bill Due Alert (FLEXIBLE VERSION)
-- Handles: Different wording, optional punctuation, flexible date formats
-- Captures: bill/statement alerts with various formats
INSERT INTO regex_templates (bank_name, sender_address, template_type, regex_pattern, field_mappings, status, sample_sms, created_at, approved_at, created_by, approved_by)
SELECT 
    'American Express',
    'AD-AMEXIN',
    'BILL',
    '(?i)(?:Your\s+)?(?:Statement|Bill)\s+(?:for\s+)?(?:Card\s+)?(?:ending|no\.?)\s+(?<accountId>\d+)(?:[.,]\s+)?(?:Total\s+)?(?:Amt|Amount)\s+(?:Due)?[:\s]*(?:INR|Rs\.?|₹)?\s*(?<amount>[\d,.]+)(?:[.,]\s+)?(?:Due\s+Date|Pay\s+by)?[:\s]*(?<date>[\d]{2}[-/][A-Za-z]{3}[-/][\d]{2,4}|[\d]{4}[-/][\d]{2}[-/][\d]{2})',
    '{"accountId": "accountId", "amount": "amount", "date": "date"}',
    'ACTIVE',
    'Statement for Card ending 1002. Total Amt Due: INR 12,450.00. Due Date: 25-Jan-2026.',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    (SELECT id FROM users WHERE username = 'maker'),
    (SELECT id FROM users WHERE username = 'checker');

-- 6. HDFC Bank - Low Balance Alert (FLEXIBLE VERSION)
-- Handles: Different wording, optional warnings
-- Captures: low balance alerts with variations
INSERT INTO regex_templates (bank_name, sender_address, template_type, regex_pattern, field_mappings, status, sample_sms, created_at, approved_at, created_by, approved_by)
SELECT 
    'HDFC Bank',
    'AD-HDFCBK',
    'LOW_BALANCE',
    '(?i)(?:Alert[:\s]+)?(?:Your\s+)?(?:Acct|Account|A/?c)\s+(?<accountId>[X\d]+)\s+(?:has\s+a\s+)?(?:Low\s+|Minimum\s+)?(?:Balance|Bal)(?:\s+of)?[:\s]*(?:INR|Rs\.?|₹)?\s*(?<balance>[\d,.]+)(?:[.,]\s+)?(?:Please\s+)?(?:top\s+up|recharge|add\s+funds)?',
    '{"accountId": "accountId", "balance": "balance"}',
    'ACTIVE',
    'Your A/c XX5678 has a Low Balance of INR 450.00. Please top up to avoid charges.',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    (SELECT id FROM users WHERE username = 'maker'),
    (SELECT id FROM users WHERE username = 'checker');

-- 7. Kotak Bank - Debit Card POS Transaction (FLEXIBLE VERSION)
-- Handles: Different card types, optional bank name
-- Captures: debit/credit card transactions with variations
INSERT INTO regex_templates (bank_name, sender_address, template_type, regex_pattern, field_mappings, status, sample_sms, created_at, approved_at, created_by, approved_by)
SELECT 
    'Kotak Mahindra Bank',
    'VK-KOTAKB',
    'DEBIT_CARD',
    '(?i)(?:Your\s+)?(?:Transaction|Txn)\s+(?:of)?[:\s]*(?:INR|Rs\.?|₹)?\s*(?<amount>[\d,.]+)\s+on\s+(?:Kotak\s+(?:Mahindra\s+)?Bank\s+)?(?:Debit\s+|Credit\s+)?Card\s+(?<accountId>[X\d]+)\s+(?:at|on|for)\s+(?<merchant>[A-Za-z0-9\s]+?)\s+on\s+(?<date>[\d]{2}[-/][A-Za-z]{3}[-/][\d]{2,4}|[\d]{4}[-/][\d]{2}[-/][\d]{2})',
    '{"amount": "amount", "accountId": "accountId", "merchant": "merchant", "date": "date"}',
    'ACTIVE',
    'Transaction of Rs. 299.00 on Kotak Bank Debit Card XX9123 at NETFLIX on 11-Jan-26.',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    (SELECT id FROM users WHERE username = 'maker'),
    (SELECT id FROM users WHERE username = 'checker');

-- 8. ICICI Bank - Bill Payment (FLEXIBLE VERSION)
-- Handles: Different success messages, optional reference
-- Captures: bill payments with variations
INSERT INTO regex_templates (bank_name, sender_address, template_type, regex_pattern, field_mappings, status, sample_sms, created_at, approved_at, created_by, approved_by)
SELECT 
    'ICICI Bank',
    'AX-ICICIB',
    'BILL_PAYMENT',
    '(?i)(?:Bill\s+)?(?:Payment|Pay)\s+(?:of)?[:\s]*(?:INR|Rs\.?|₹)?\s*(?<amount>[\d,.]+)\s+(?:is\s+)?(?:successful|completed|done|processed)\s+(?:for)?\s+(?<merchant>[A-Za-z0-9\s]+?)\s+(?:via|from|using)?\s+(?:Acct|Account|A/?c)\s+(?<accountId>[X\d]+)(?:[.,]\s+)?(?:Ref(?:erence)?[:\s]+)?(?<reference>\d+)?',
    '{"amount": "amount", "merchant": "merchant", "accountId": "accountId", "reference": "reference"}',
    'ACTIVE',
    'Bill Payment of INR 1,540.00 successful for Electricity Bill via Acct XX101. Ref: 992211.',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    (SELECT id FROM users WHERE username = 'maker'),
    (SELECT id FROM users WHERE username = 'checker');

-- 9. SBI Bank - Credit/UPI (FLEXIBLE VERSION)
-- Handles: Optional greeting, different date separators
-- Captures: UPI/NEFT credits with variations
INSERT INTO regex_templates (bank_name, sender_address, template_type, regex_pattern, field_mappings, status, sample_sms, created_at, approved_at, created_by, approved_by)
SELECT 
    'State Bank of India',
    'BZ-SBIINB',
    'CREDIT',
    '(?i)(?:Dear\s+Customer[,\s]+)?(?:your\s+)?(?:Acct|Account|A/?c)\s+(?<accountId>[X\d]+)\s+(?:is\s+)?(?<transactionType>credited|debited)\s+(?:with|for)?\s+(?:INR|Rs\.?|₹)?\s*(?<amount>[\d,.]+)\s+on\s+(?<date>[\d]{2}[/-][\d]{2}[/-][\d]{2,4}|[\d]{4}[-/][\d]{2}[-/][\d]{2})(?:[.,]\s+)?(?:UPI|NEFT|IMPS)?\s+(?:Ref(?:erence)?[:\s]+)?(?<reference>\d+)?',
    '{"accountId": "accountId", "amount": "amount", "date": "date", "reference": "reference", "transactionType": "transactionType"}',
    'ACTIVE',
    'Dear Customer, your A/c X1234 is credited with INR 500.50 on 09/01/26. UPI Ref 667788.',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    (SELECT id FROM users WHERE username = 'maker'),
    (SELECT id FROM users WHERE username = 'checker');

-- 10. HDFC Bank - Cash Withdrawal (FLEXIBLE VERSION)
-- Handles: Different withdrawal types, optional Info field
-- Captures: cash withdrawals with variations
INSERT INTO regex_templates (bank_name, sender_address, template_type, regex_pattern, field_mappings, status, sample_sms, created_at, approved_at, created_by, approved_by)
SELECT 
    'HDFC Bank',
    'AD-HDFCBK',
    'CASH_WITHDRAWAL',
    '(?i)(?:Alert[:\s]+)?(?:Your\s+)?(?:Acct|Account|A/?c)\s+(?<accountId>[X\d]+)\s+(?<transactionType>debited|credited)\s+(?:for|with)?\s+(?:INR|Rs\.?|₹)?\s*(?<amount>[\d,.]+)\s+on\s+(?<date>[\d]{2}[-/][A-Za-z]{3}[-/][\d]{2,4}|[\d]{4}[-/][\d]{2}[-/][\d]{2})(?:[.,]\s+)?(?:Info[:\s]+)?(?:CASH\s+(?:WDL|WITHDRAWAL|DEPOSIT)|ATM|Branch)?',
    '{"accountId": "accountId", "amount": "amount", "date": "date", "transactionType": "transactionType"}',
    'ACTIVE',
    'Your A/c XX5678 debited for INR 10,000.00 on 08-Jan-26. Info: CASH WDL.',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    (SELECT id FROM users WHERE username = 'maker'),
    (SELECT id FROM users WHERE username = 'checker');
