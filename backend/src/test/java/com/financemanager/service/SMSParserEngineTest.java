package com.financemanager.service;

import com.financemanager.dto.ParsedSMSDTO;
import com.financemanager.entity.RegexTemplate;
import com.financemanager.entity.TemplateStatus;
import com.financemanager.entity.TemplateType;
import com.financemanager.entity.TransactionCategory;
import com.financemanager.exception.InvalidRegexPatternException;
import com.financemanager.repository.RegexTemplateRepository;
import com.financemanager.util.ParsingUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Comprehensive unit tests for SMSParserEngine.
 * 
 * Coverage:
 * - SMS parsing (successful match, no template, parse failed)
 * - Regex pattern testing
 * - Transaction category identification
 */
@ExtendWith(MockitoExtension.class)
class SMSParserEngineTest {
    
    @Mock
    private RegexTemplateRepository templateRepository;
    
    @Mock
    private ParsingUtil parsingUtil;
    
    @InjectMocks
    private SMSParserEngine smsParserEngine;
    
    private RegexTemplate template;
    private String validSMS;
    private String senderAddress;
    
    @BeforeEach
    void setUp() {
        senderAddress = "AD-HDFCBK";
        validSMS = "A/c XX1234 debited for INR 1500.00 on 15-Jan-26. Avl Bal: INR 10000.00";
        
        template = new RegexTemplate();
        template.setId(1L);
        template.setBankName("HDFC Bank");
        template.setSenderAddress(senderAddress);
        template.setTemplateType(TemplateType.DEBIT);
        template.setRegexPattern("(?i)A/c\\s+(?<accountId>[X\\d]+)\\s+debited\\s+for\\s+(?<currency>[A-Z]{3})\\s+(?<amount>[\\d,.]+).*Avl Bal:\\s+(?<currency2>[A-Z]{3})?\\s*(?<balance>[\\d,.]+)");
        template.setSampleSms(validSMS);
        template.setStatus(TemplateStatus.ACTIVE);
    }
    
    @Test
    void testParseSMS_SuccessfulMatch() {
        // Given
        when(templateRepository.findBySenderAddressAndStatus(anyString(), eq(TemplateStatus.ACTIVE)))
                .thenReturn(Collections.singletonList(template));
        
        // When
        ParsedSMSDTO result = smsParserEngine.parseSMS(validSMS, senderAddress);
        
        // Then
        assertNotNull(result);
        assertEquals("MATCHED", result.getMatchStatus());
        assertNotNull(result.getExtractedFields());
        assertTrue(result.getExtractedFields().containsKey("accountId"));
        assertTrue(result.getExtractedFields().containsKey("amount"));
        assertEquals("HDFC Bank", result.getBankName());
        
        verify(templateRepository).findBySenderAddressAndStatus(senderAddress, TemplateStatus.ACTIVE);
    }
    
    @Test
    void testParseSMS_EmptySMS() {
        // When
        ParsedSMSDTO result = smsParserEngine.parseSMS("", senderAddress);
        
        // Then
        assertEquals("PARSE_FAILED", result.getMatchStatus());
        assertEquals("SMS text cannot be empty", result.getMessage());
        verify(templateRepository, never()).findBySenderAddressAndStatus(anyString(), any());
    }
    
    @Test
    void testParseSMS_NullSMS() {
        // When
        ParsedSMSDTO result = smsParserEngine.parseSMS(null, senderAddress);
        
        // Then
        assertEquals("PARSE_FAILED", result.getMatchStatus());
        assertEquals("SMS text cannot be empty", result.getMessage());
    }
    
    @Test
    void testParseSMS_EmptySender() {
        // When
        ParsedSMSDTO result = smsParserEngine.parseSMS(validSMS, "");
        
        // Then
        assertEquals("PARSE_FAILED", result.getMatchStatus());
        assertEquals("Sender address cannot be empty", result.getMessage());
    }
    
    @Test
    void testParseSMS_NullSender() {
        // When
        ParsedSMSDTO result = smsParserEngine.parseSMS(validSMS, null);
        
        // Then
        assertEquals("PARSE_FAILED", result.getMatchStatus());
        assertEquals("Sender address cannot be empty", result.getMessage());
    }
    
    @Test
    void testParseSMS_NoTemplateFound() {
        // Given
        when(templateRepository.findBySenderAddressAndStatus(anyString(), eq(TemplateStatus.ACTIVE)))
                .thenReturn(Collections.emptyList());
        
        // When
        ParsedSMSDTO result = smsParserEngine.parseSMS(validSMS, senderAddress);
        
        // Then
        assertEquals("NO_TEMPLATE_FOUND", result.getMatchStatus());
        assertTrue(result.getMessage().contains("No active template found"));
        verify(templateRepository).findBySenderAddressAndStatus(senderAddress, TemplateStatus.ACTIVE);
    }
    
    @Test
    void testParseSMS_NoMatch_WithSimilarity() {
        // Given
        String nonMatchingSMS = "Some completely different SMS text";
        template.setRegexPattern("(?<amount>\\d+)");
        
        when(templateRepository.findBySenderAddressAndStatus(anyString(), eq(TemplateStatus.ACTIVE)))
                .thenReturn(Collections.singletonList(template));
        when(parsingUtil.calculateSimilarity(anyString(), anyString())).thenReturn(75.0);
        when(parsingUtil.analyzeSmsStructure(anyString())).thenReturn("Contains text only");
        
        // When
        ParsedSMSDTO result = smsParserEngine.parseSMS(nonMatchingSMS, senderAddress);
        
        // Then
        assertEquals("PARSE_FAILED", result.getMatchStatus());
        assertNotNull(result.getMessage());
        verify(parsingUtil).calculateSimilarity(anyString(), anyString());
        verify(parsingUtil).analyzeSmsStructure(nonMatchingSMS);
    }
    
    @Test
    void testTestRegexPattern_Success() {
        // Given
        String pattern = "(?i)(?<amount>\\d+)";
        String sampleSms = "Amount is 1500";
        
        ParsingUtil.FieldNameValidationResult validationResult = 
            new ParsingUtil.FieldNameValidationResult(true, "Valid", Collections.emptyList(), Collections.emptyList());
        
        when(parsingUtil.validateFieldNames(anyString())).thenReturn(validationResult);
        
        // When
        ParsedSMSDTO result = smsParserEngine.testRegexPattern(pattern, sampleSms);
        
        // Then
        assertEquals("MATCHED", result.getMatchStatus());
        assertNotNull(result.getExtractedFields());
        assertTrue(result.getExtractedFields().containsKey("amount"));
        verify(parsingUtil).validateFieldNames(pattern);
    }
    
    @Test
    void testTestRegexPattern_EmptyPattern() {
        // When
        ParsedSMSDTO result = smsParserEngine.testRegexPattern("", "sample sms");
        
        // Then
        assertEquals("PARSE_FAILED", result.getMatchStatus());
        assertEquals("Regex pattern cannot be empty", result.getMessage());
    }
    
    @Test
    void testTestRegexPattern_NullPattern() {
        // When
        ParsedSMSDTO result = smsParserEngine.testRegexPattern(null, "sample sms");
        
        // Then
        assertEquals("PARSE_FAILED", result.getMatchStatus());
        assertEquals("Regex pattern cannot be empty", result.getMessage());
    }
    
    @Test
    void testTestRegexPattern_EmptySMS() {
        // When
        ParsedSMSDTO result = smsParserEngine.testRegexPattern("(?<amount>\\d+)", "");
        
        // Then
        assertEquals("PARSE_FAILED", result.getMatchStatus());
        assertEquals("Sample SMS cannot be empty", result.getMessage());
    }
    
    @Test
    void testTestRegexPattern_InvalidFieldNames() {
        // Given
        String pattern = "(?<invalidField>\\d+)";
        String sampleSms = "Amount is 1500";
        
        ParsingUtil.FieldNameValidationResult validationResult = 
            new ParsingUtil.FieldNameValidationResult(
                false, 
                "Invalid field names", 
                Arrays.asList("invalidField"), 
                Arrays.asList("Use 'amount' instead")
            );
        
        when(parsingUtil.validateFieldNames(anyString())).thenReturn(validationResult);
        
        // When
        ParsedSMSDTO result = smsParserEngine.testRegexPattern(pattern, sampleSms);
        
        // Then
        assertEquals("PARSE_FAILED", result.getMatchStatus());
        assertNotNull(result.getInvalidFields());
        assertFalse(result.getInvalidFields().isEmpty());
        verify(parsingUtil).validateFieldNames(pattern);
    }
    
    @Test
    void testTestRegexPattern_NoMatch() {
        // Given
        String pattern = "(?i)(?<amount>\\d+)";
        String sampleSms = "No numbers here";
        
        ParsingUtil.FieldNameValidationResult validationResult = 
            new ParsingUtil.FieldNameValidationResult(true, "Valid", Collections.emptyList(), Collections.emptyList());
        
        when(parsingUtil.validateFieldNames(anyString())).thenReturn(validationResult);
        
        // When
        ParsedSMSDTO result = smsParserEngine.testRegexPattern(pattern, sampleSms);
        
        // Then
        assertEquals("PARSE_FAILED", result.getMatchStatus());
        assertTrue(result.getMessage().contains("Pattern did not match"));
    }
    
    @Test
    void testTestRegexPattern_InvalidSyntax() {
        // Given
        String pattern = "(?<amount>[\\d+"; // Unclosed bracket
        String sampleSms = "Amount is 1500";
        
        ParsingUtil.FieldNameValidationResult validationResult = 
            new ParsingUtil.FieldNameValidationResult(true, "Valid", Collections.emptyList(), Collections.emptyList());
        
        when(parsingUtil.validateFieldNames(anyString())).thenReturn(validationResult);
        
        // When
        ParsedSMSDTO result = smsParserEngine.testRegexPattern(pattern, sampleSms);
        
        // Then
        assertEquals("PARSE_FAILED", result.getMatchStatus());
        assertNotNull(result.getMessage());
    }
    
    // Transaction Category Tests
    
    @Test
    void testIdentifyTransactionCategory_FoodDelivery() {
        assertEquals(TransactionCategory.FOOD_DELIVERY, 
            smsParserEngine.identifyTransactionCategory("ZOMATO"));
        assertEquals(TransactionCategory.FOOD_DELIVERY, 
            smsParserEngine.identifyTransactionCategory("Swiggy"));
        assertEquals(TransactionCategory.FOOD_DELIVERY, 
            smsParserEngine.identifyTransactionCategory("Dominos Pizza"));
    }
    
    @Test
    void testIdentifyTransactionCategory_Entertainment() {
        assertEquals(TransactionCategory.ENTERTAINMENT, 
            smsParserEngine.identifyTransactionCategory("NETFLIX"));
        assertEquals(TransactionCategory.ENTERTAINMENT, 
            smsParserEngine.identifyTransactionCategory("Amazon Prime"));
        assertEquals(TransactionCategory.ENTERTAINMENT, 
            smsParserEngine.identifyTransactionCategory("PVR Cinemas"));
    }
    
    @Test
    void testIdentifyTransactionCategory_Shopping() {
        assertEquals(TransactionCategory.SHOPPING, 
            smsParserEngine.identifyTransactionCategory("AMAZON"));
        assertEquals(TransactionCategory.SHOPPING, 
            smsParserEngine.identifyTransactionCategory("Flipkart"));
        assertEquals(TransactionCategory.SHOPPING, 
            smsParserEngine.identifyTransactionCategory("Myntra"));
    }
    
    @Test
    void testIdentifyTransactionCategory_Transport() {
        assertEquals(TransactionCategory.TRANSPORT, 
            smsParserEngine.identifyTransactionCategory("UBER"));
        assertEquals(TransactionCategory.TRANSPORT, 
            smsParserEngine.identifyTransactionCategory("Ola Cabs"));
        assertEquals(TransactionCategory.TRANSPORT, 
            smsParserEngine.identifyTransactionCategory("IRCTC"));
    }
    
    @Test
    void testIdentifyTransactionCategory_Utilities() {
        assertEquals(TransactionCategory.UTILITIES, 
            smsParserEngine.identifyTransactionCategory("ELECTRIC BILL"));
        assertEquals(TransactionCategory.UTILITIES, 
            smsParserEngine.identifyTransactionCategory("Airtel"));
        assertEquals(TransactionCategory.UTILITIES, 
            smsParserEngine.identifyTransactionCategory("JIO"));
    }
    
    @Test
    void testIdentifyTransactionCategory_Healthcare() {
        assertEquals(TransactionCategory.HEALTHCARE, 
            smsParserEngine.identifyTransactionCategory("APOLLO HOSPITAL"));
        assertEquals(TransactionCategory.HEALTHCARE, 
            smsParserEngine.identifyTransactionCategory("Medical Store"));
    }
    
    @Test
    void testIdentifyTransactionCategory_Education() {
        assertEquals(TransactionCategory.EDUCATION, 
            smsParserEngine.identifyTransactionCategory("SCHOOL FEE"));
        assertEquals(TransactionCategory.EDUCATION, 
            smsParserEngine.identifyTransactionCategory("Udemy Course"));
    }
    
    @Test
    void testIdentifyTransactionCategory_Fuel() {
        assertEquals(TransactionCategory.FUEL, 
            smsParserEngine.identifyTransactionCategory("INDIAN OIL"));
        assertEquals(TransactionCategory.FUEL, 
            smsParserEngine.identifyTransactionCategory("Petrol Pump"));
    }
    
    @Test
    void testIdentifyTransactionCategory_Groceries() {
        assertEquals(TransactionCategory.GROCERIES, 
            smsParserEngine.identifyTransactionCategory("BIGBASKET"));
        assertEquals(TransactionCategory.GROCERIES, 
            smsParserEngine.identifyTransactionCategory("DMart"));
    }
    
    @Test
    void testIdentifyTransactionCategory_Salon() {
        assertEquals(TransactionCategory.SALON, 
            smsParserEngine.identifyTransactionCategory("SALON"));
        assertEquals(TransactionCategory.SALON, 
            smsParserEngine.identifyTransactionCategory("Spa"));
    }
    
    @Test
    void testIdentifyTransactionCategory_Null() {
        assertEquals(TransactionCategory.OTHER, 
            smsParserEngine.identifyTransactionCategory(null));
    }
    
    @Test
    void testIdentifyTransactionCategory_Empty() {
        assertEquals(TransactionCategory.OTHER, 
            smsParserEngine.identifyTransactionCategory(""));
    }
    
    @Test
    void testIdentifyTransactionCategory_Unknown() {
        assertEquals(TransactionCategory.OTHER, 
            smsParserEngine.identifyTransactionCategory("UNKNOWN MERCHANT"));
    }
    
    @Test
    void testIdentifyTransactionCategory_CaseInsensitive() {
        assertEquals(TransactionCategory.FOOD_DELIVERY, 
            smsParserEngine.identifyTransactionCategory("zomato"));
        assertEquals(TransactionCategory.ENTERTAINMENT, 
            smsParserEngine.identifyTransactionCategory("netflix"));
    }
    
    @Test
    void testParseSMS_MultipleTemplates_FirstMatches() {
        // Given
        RegexTemplate template2 = new RegexTemplate();
        template2.setId(2L);
        template2.setBankName("HDFC Bank");
        template2.setSenderAddress(senderAddress);
        template2.setTemplateType(TemplateType.CREDIT);
        template2.setRegexPattern("(?<amount>\\d+)");
        template2.setStatus(TemplateStatus.ACTIVE);
        
        List<RegexTemplate> templates = Arrays.asList(template, template2);
        
        when(templateRepository.findBySenderAddressAndStatus(anyString(), eq(TemplateStatus.ACTIVE)))
                .thenReturn(templates);
        
        // When
        ParsedSMSDTO result = smsParserEngine.parseSMS(validSMS, senderAddress);
        
        // Then
        assertEquals("MATCHED", result.getMatchStatus());
        assertEquals(template.getId(), result.getTemplateId());
    }
}
