-- Sample Transaction Data for Testing
-- This script inserts sample transactions for the maker user
-- Run this manually if you need test data for the transactions page

-- Get the maker user ID
SET @maker_id = (SELECT id FROM users WHERE username = 'maker' LIMIT 1);

-- Insert sample transactions for the current month
-- These transactions will show up in the financial summary

-- Credit transactions (Income)
INSERT INTO transactions (user_id, transaction_type, category, amount, currency, account_id, balance, transaction_date, merchant_name, reference_number, payment_mode, bank_name, raw_sms, created_at)
VALUES 
(@maker_id, 'CREDIT', 'BANKING', 50000.00, 'INR', 'XX1234', 75000.00, CURDATE(), 'Company Salary', 'SAL2026001', 'NEFT', 'HDFC Bank', 'Dear Customer, your Acct XX1234 credited with INR 50,000.00. Info: NEFT-Salary.', CURRENT_TIMESTAMP),
(@maker_id, 'CREDIT', 'SHOPPING', 2500.00, 'INR', 'XX1234', 77500.00, DATE_SUB(CURDATE(), INTERVAL 2 DAY), 'Amazon Refund', 'REF2026001', 'UPI', 'HDFC Bank', 'Your account has been credited with INR 2,500.00 from Amazon.', CURRENT_TIMESTAMP),
(@maker_id, 'CREDIT', 'OTHER', 1000.00, 'INR', 'XX1234', 78500.00, DATE_SUB(CURDATE(), INTERVAL 5 DAY), 'Friend Transfer', 'UPI2026001', 'UPI', 'HDFC Bank', 'You received INR 1,000.00 from friend.', CURRENT_TIMESTAMP);

-- Debit transactions (Expenses)
INSERT INTO transactions (user_id, transaction_type, category, amount, currency, account_id, balance, transaction_date, merchant_name, reference_number, payment_mode, bank_name, raw_sms, created_at)
VALUES 
(@maker_id, 'DEBIT', 'FOOD_DELIVERY', 450.00, 'INR', 'XX1234', 78050.00, CURDATE(), 'ZOMATO', 'TXN2026001', 'UPI', 'HDFC Bank', 'Alert: Your A/c XX1234 debited for INR 450.00 via UPI to ZOMATO.', CURRENT_TIMESTAMP),
(@maker_id, 'DEBIT', 'SHOPPING', 2350.00, 'INR', 'XX1234', 75700.00, DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'AMAZON', 'TXN2026002', 'CARD', 'HDFC Bank', 'Your HDFC Card debited for INR 2,350.00 at AMAZON.', CURRENT_TIMESTAMP),
(@maker_id, 'DEBIT', 'ENTERTAINMENT', 199.00, 'INR', 'XX1234', 75501.00, DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'NETFLIX', 'TXN2026003', 'CARD', 'HDFC Bank', 'Your card debited for INR 199.00 at NETFLIX.', CURRENT_TIMESTAMP),
(@maker_id, 'DEBIT', 'TRANSPORT', 250.00, 'INR', 'XX1234', 75251.00, DATE_SUB(CURDATE(), INTERVAL 2 DAY), 'UBER', 'TXN2026004', 'UPI', 'HDFC Bank', 'UPI payment of INR 250.00 to UBER.', CURRENT_TIMESTAMP),
(@maker_id, 'DEBIT', 'GROCERIES', 1250.00, 'INR', 'XX1234', 74001.00, DATE_SUB(CURDATE(), INTERVAL 3 DAY), 'BIG BAZAAR', 'TXN2026005', 'CARD', 'HDFC Bank', 'Card payment of INR 1,250.00 at BIG BAZAAR.', CURRENT_TIMESTAMP),
(@maker_id, 'DEBIT', 'UTILITIES', 1540.00, 'INR', 'XX1234', 72461.00, DATE_SUB(CURDATE(), INTERVAL 4 DAY), 'Electricity Bill', 'BILL2026001', 'UPI', 'HDFC Bank', 'Bill Payment of INR 1,540.00 successful for Electricity Bill.', CURRENT_TIMESTAMP),
(@maker_id, 'DEBIT', 'FUEL', 3000.00, 'INR', 'XX1234', 69461.00, DATE_SUB(CURDATE(), INTERVAL 5 DAY), 'INDIAN OIL', 'TXN2026006', 'CARD', 'HDFC Bank', 'Card payment of INR 3,000.00 at petrol pump.', CURRENT_TIMESTAMP),
(@maker_id, 'DEBIT', 'SHOPPING', 850.00, 'INR', 'XX1234', 68611.00, DATE_SUB(CURDATE(), INTERVAL 6 DAY), 'FLIPKART', 'TXN2026007', 'UPI', 'HDFC Bank', 'UPI payment of INR 850.00 to FLIPKART.', CURRENT_TIMESTAMP),
(@maker_id, 'DEBIT', 'FOOD_DELIVERY', 380.00, 'INR', 'XX1234', 68231.00, DATE_SUB(CURDATE(), INTERVAL 7 DAY), 'SWIGGY', 'TXN2026008', 'UPI', 'HDFC Bank', 'UPI payment of INR 380.00 to SWIGGY.', CURRENT_TIMESTAMP);

-- Bill transactions
INSERT INTO transactions (user_id, transaction_type, category, amount, currency, account_id, transaction_date, merchant_name, reference_number, bank_name, raw_sms, created_at)
VALUES 
(@maker_id, 'BILL', 'BANKING', 12450.00, 'INR', '1002', DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'AMEX Card', 'BILL2026002', 'American Express', 'Statement for Card ending 1002. Total Amt Due: INR 12,450.00.', CURRENT_TIMESTAMP);

-- Display confirmation
SELECT 'Sample transactions inserted successfully!' AS message;
SELECT COUNT(*) AS total_transactions FROM transactions WHERE user_id = @maker_id;
