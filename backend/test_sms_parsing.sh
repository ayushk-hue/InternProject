#!/bin/bash

# Test Script for SMS Parsing with 10 Sample SMS Messages
# This script tests all the regex templates we've added to the database

BASE_URL="http://localhost:8080/api"
TOKEN=""

echo "======================================"
echo "SMS Parser Testing Script"
echo "======================================"
echo ""

# Step 1: Register and Login
echo "Step 1: Registering and logging in as Maker..."
LOGIN_RESPONSE=$(curl -s -X POST "$BASE_URL/auth/login" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "maker",
    "password": "maker123"
  }')

TOKEN=$(echo $LOGIN_RESPONSE | grep -o '"token":"[^"]*' | sed 's/"token":"//')

if [ -z "$TOKEN" ]; then
    echo "❌ Login failed. Please check if backend is running and credentials are correct."
    exit 1
fi

echo "✅ Login successful!"
echo ""

# Test SMS messages array
declare -a SMS_TESTS=(
    # Format: "SENDER|SMS_TEXT"
    "AD-HDFCBK|Alert: Your A/c XX5678 debited for INR 2,500.00 on 10-Jan-26 via UPI to ZOMATO. Avl Bal: INR 15,420.50. Ref No: 60123456789"
    "AX-ICICIB|Dear Customer, your Acct XX101 credited with INR 50,000.00 on 01-Jan-26. Info: NEFT-Salary. Total Avl Bal: INR 62,000.00."
    "AD-HDFCBK|Your HDFC Bank Credit Card XX4401 has been spent for INR 1,200.00 at AMAZON on 12-Jan-26. Curr O/S: INR 5,400.00."
    "BZ-SBIINB|Your A/c X9901 is debited for Rs 500.00 on 2026-01-05 by ATM. Available Bal: Rs 2,300.00."
    "AD-AMEXIN|Statement for Card ending 1002. Total Amt Due: INR 12,450.00. Due Date: 25-Jan-2026."
    "AD-HDFCBK|Your A/c XX5678 has a Low Balance of INR 450.00. Please top up to avoid charges."
    "VK-KOTAKB|Transaction of Rs. 299.00 on Kotak Bank Debit Card XX9123 at NETFLIX on 11-Jan-26."
    "AX-ICICIB|Bill Payment of INR 1,540.00 successful for Electricity Bill via Acct XX101. Ref: 992211."
    "BZ-SBIINB|Dear Customer, your A/c X1234 is credited with INR 500.50 on 09/01/26. UPI Ref 667788."
    "AD-HDFCBK|Your A/c XX5678 debited for INR 10,000.00 on 08-Jan-26. Info: CASH WDL."
)

counter=1
success_count=0
failed_count=0

echo "======================================"
echo "Testing SMS Parsing"
echo "======================================"
echo ""

for sms_data in "${SMS_TESTS[@]}"; do
    IFS='|' read -r sender sms_text <<< "$sms_data"
    
    echo "Test $counter: Parsing SMS from $sender"
    echo "SMS: ${sms_text:0:60}..."
    
    PARSE_RESPONSE=$(curl -s -X POST "$BASE_URL/maker/parse-sms" \
      -H "Content-Type: application/json" \
      -H "Authorization: Bearer $TOKEN" \
      -d "{
        \"rawSms\": \"$sms_text\",
        \"senderAddress\": \"$sender\"
      }")
    
    MATCH_STATUS=$(echo $PARSE_RESPONSE | grep -o '"matchStatus":"[^"]*' | sed 's/"matchStatus":"//')
    
    if [ "$MATCH_STATUS" == "MATCHED" ]; then
        echo "✅ Successfully parsed!"
        
        # Extract and display fields
        echo "   Extracted Fields:"
        echo "$PARSE_RESPONSE" | grep -o '"extractedFields":{[^}]*}' | sed 's/"extractedFields"://;s/[{}"]//g' | tr ',' '\n' | sed 's/^/      /'
        success_count=$((success_count + 1))
    else
        echo "❌ Parsing failed: $MATCH_STATUS"
        failed_count=$((failed_count + 1))
    fi
    
    echo ""
    counter=$((counter + 1))
    sleep 0.5  # Small delay to avoid overwhelming the server
done

echo "======================================"
echo "Test Results Summary"
echo "======================================"
echo "Total Tests: $((counter - 1))"
echo "✅ Successful: $success_count"
echo "❌ Failed: $failed_count"
echo ""

if [ $failed_count -eq 0 ]; then
    echo "🎉 All tests passed! SMS parsing is working perfectly!"
else
    echo "⚠️  Some tests failed. Please check the regex templates in the database."
fi
