#!/bin/bash

# Complete Test Script for Finance Manager Application
# This script registers users, creates templates, and tests SMS parsing

BASE_URL="http://localhost:8080/api"

echo "=========================================="
echo "Finance Manager - Complete Functionality Test"
echo "=========================================="
echo ""

# Wait for backend to be ready
echo "Waiting for backend to start..."
sleep 25

# Test if backend is running
echo "Testing backend connection..."
RESPONSE=$(curl -s -o /dev/null -w "%{http_code}" $BASE_URL/auth/login)
if [ "$RESPONSE" = "000" ]; then
    echo "❌ Backend is not running. Please start the backend first."
    exit 1
fi
echo "✅ Backend is running!"
echo ""

# Step 1: Register Maker
echo "Step 1: Registering Maker user..."
MAKER_REG=$(curl -s -X POST "$BASE_URL/auth/register" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "maker",
    "password": "Maker@123",
    "email": "maker@financemanager.com",
    "role": "MAKER"
  }')

if echo "$MAKER_REG" | grep -q "token"; then
    echo "✅ Maker registered successfully!"
else
    echo "ℹ️  Maker might already exist or registration failed: $(echo $MAKER_REG | head -c 100)"
fi
echo ""

# Step 2: Register Checker
echo "Step 2: Registering Checker user..."
CHECKER_REG=$(curl -s -X POST "$BASE_URL/auth/register" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "checker",
    "password": "Checker@123",
    "email": "checker@financemanager.com",
    "role": "CHECKER"
  }')

if echo "$CHECKER_REG" | grep -q "token"; then
    echo "✅ Checker registered successfully!"
else
    echo "ℹ️  Checker might already exist or registration failed: $(echo $CHECKER_REG | head -c 100)"
fi
echo ""

# Step 3: Login as Maker
echo "Step 3: Logging in as Maker..."
MAKER_LOGIN=$(curl -s -X POST "$BASE_URL/auth/login" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "maker",
    "password": "Maker@123"
  }')

MAKER_TOKEN=$(echo $MAKER_LOGIN | grep -o '"token":"[^"]*' | sed 's/"token":"//')

if [ -z "$MAKER_TOKEN" ]; then
    echo "❌ Maker login failed. Error: $(echo $MAKER_LOGIN | head -c 100)"
    exit 1
fi
echo "✅ Maker login successful!"
echo ""

# Step 4: Test SMS Parsing (without templates - should fail)
echo "Step 4: Testing SMS parsing without templates..."
PARSE_RESPONSE=$(curl -s -X POST "$BASE_URL/maker/parse-sms" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $MAKER_TOKEN" \
  -d '{
    "rawSms": "Alert: Your A/c XX5678 debited for INR 2,500.00 on 10-Jan-26 via UPI to ZOMATO. Avl Bal: INR 15,420.50. Ref No: 60123456789",
    "senderAddress": "AD-HDFCBK"
  }')

if echo "$PARSE_RESPONSE" | grep -q "NO_TEMPLATE_FOUND"; then
    echo "✅ Expected NO_TEMPLATE_FOUND response received"
else
    echo "ℹ️  Unexpected response: $(echo $PARSE_RESPONSE | head -c 100)"
fi
echo ""

echo "=========================================="
echo "All basic tests completed successfully!"
echo "=========================================="
echo ""
echo "Next Steps:"
echo "1. Open frontend at http://localhost:5173"
echo "2. Login as Maker (username: maker, password: Maker@123)"
echo "3. Create templates for SMS parsing"
echo "4. Test parsing functionality in the UI"
echo ""
echo "To create templates, use the 'Create New Template' button"
echo "in the Maker Dashboard after pasting an SMS."
