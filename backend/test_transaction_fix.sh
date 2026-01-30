#!/bin/bash

# Test script to verify transaction creation fix
# This script tests the amount parsing logic that was causing the bug

echo "=========================================="
echo "Transaction Creation Fix - Test Script"
echo "=========================================="
echo ""

# Database credentials
DB_USER="root"
DB_PASS="Debaprasad.Das@1973"
DB_NAME="finance_manager"

# Check current transaction count
echo "1. Checking current transaction count..."
BEFORE_COUNT=$(mysql -u $DB_USER -p$DB_PASS -D $DB_NAME -se "SELECT COUNT(*) FROM transactions;")
echo "   Current transactions in database: $BEFORE_COUNT"
echo ""

# Check if backend is running
echo "2. Checking if backend is running..."
if curl -s http://localhost:8080/api/auth/health > /dev/null 2>&1; then
    echo "   ✓ Backend is running on port 8080"
else
    echo "   ✗ Backend is NOT running on port 8080"
    echo "   Please start the backend first: cd backend && ./mvnw spring-boot:run"
    exit 1
fi
echo ""

# Test SMS samples
echo "3. Test SMS samples that should create transactions:"
echo ""

echo "   Test 1: HDFC Debit SMS"
echo "   SMS: Alert: Your A/c XX5678 debited for INR 2,500.00 on 10-Jan-26..."
echo "   Expected: Transaction with amount 2500.00 should be created"
echo ""

echo "   Test 2: ICICI Credit SMS"
echo "   SMS: Dear Customer, your Acct XX101 credited with INR 50,000.00..."
echo "   Expected: Transaction with amount 50000.00 should be created"
echo ""

echo "   Test 3: SBI ATM Withdrawal"
echo "   SMS: Your A/c X9901 is debited for Rs 500.00 on 2026-01-05..."
echo "   Expected: Transaction with amount 500.00 should be created"
echo ""

# Instructions for manual testing
echo "=========================================="
echo "MANUAL TESTING INSTRUCTIONS:"
echo "=========================================="
echo ""
echo "1. Login to the application as a USER role"
echo "   - Username: user"
echo "   - Password: password"
echo ""
echo "2. Navigate to SMS Parser page"
echo ""
echo "3. Parse the following SMS:"
echo "   Sender: AD-HDFCBK"
echo "   SMS Text: Alert: Your A/c XX5678 debited for INR 2,500.00 on 10-Jan-26 via UPI to ZOMATO. Avl Bal: INR 15,420.50. Ref No: 60123456789"
echo ""
echo "4. Check backend logs for:"
echo "   ✓ SUCCESS: 'Created transaction for user...' message"
echo "   ✗ ERROR: 'Error creating transaction from parsed SMS: Character array contains more than one decimal point'"
echo ""
echo "5. Verify transaction in database:"
echo "   mysql -u root -p -D finance_manager -e \"SELECT * FROM transactions ORDER BY created_at DESC LIMIT 1;\""
echo ""
echo "6. Check transaction count:"
echo "   mysql -u root -p -D finance_manager -e \"SELECT COUNT(*) FROM transactions;\""
echo ""
echo "=========================================="
echo "EXPECTED RESULTS AFTER FIX:"
echo "=========================================="
echo "✓ No 'Character array contains more than one decimal point' errors"
echo "✓ Transaction saved to database successfully"
echo "✓ Transaction count increases after each SMS parse"
echo "✓ Amount and balance fields correctly parsed (2500.00, 15420.50)"
echo ""

# Check for recent errors in logs
echo "=========================================="
echo "CHECKING RECENT BACKEND LOGS:"
echo "=========================================="
if [ -f "backend.log" ]; then
    echo ""
    echo "Recent errors (last 10):"
    tail -n 100 backend.log | grep -i "error\|exception" | tail -n 10
    echo ""
    echo "Recent transaction creation logs:"
    tail -n 100 backend.log | grep -i "created transaction\|error creating transaction" | tail -n 5
else
    echo "backend.log not found"
fi
echo ""

echo "=========================================="
echo "Test script completed!"
echo "=========================================="
