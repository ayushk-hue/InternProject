package com.financemanager.config;

import com.financemanager.entity.*;
import com.financemanager.repository.RegexTemplateRepository;
import com.financemanager.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

/**
 * Database initializer that loads sample data on startup.
 * Creates default users and 10 SMS parsing templates.
 */
@Configuration
public class DatabaseInitializer {
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private RegexTemplateRepository templateRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @Bean
    public CommandLineRunner initDatabase() {
        return args -> {
            // Check if users already exist
            if (userRepository.count() == 0) {
                System.out.println("Initializing database with default users and templates...");
                
                // Create Maker user
                User maker = new User();
                maker.setUsername("maker");
                maker.setPassword(passwordEncoder.encode("password"));
                maker.setEmail("maker@financemanager.com");
                maker.setRole(UserRole.MAKER);
                maker.setCreatedAt(LocalDateTime.now());
                maker = userRepository.save(maker);
                
                // Create Checker user
                User checker = new User();
                checker.setUsername("checker");
                checker.setPassword(passwordEncoder.encode("password"));
                checker.setEmail("checker@financemanager.com");
                checker.setRole(UserRole.CHECKER);
                checker.setCreatedAt(LocalDateTime.now());
                checker = userRepository.save(checker);
                
                // Create User
                User user = new User();
                user.setUsername("user");
                user.setPassword(passwordEncoder.encode("password"));
                user.setEmail("user@financemanager.com");
                user.setRole(UserRole.USER);
                user.setCreatedAt(LocalDateTime.now());
                user = userRepository.save(user);
                
                System.out.println("✅ Created users: maker, checker, user");
                
                // Create 10 templates
                createTemplate(maker, checker, "HDFC Bank", "AD-HDFCBK", TemplateType.DEBIT,
                    "(?i)Alert:\\s*Your\\s+A/c\\s+(?<accountId>[X\\d]+)\\s+debited\\s+for\\s+INR\\s+(?<amount>[\\d,.]+)\\s+on\\s+(?<date>[\\d]{2}-[A-Za-z]{3}-[\\d]{2})\\s+via\\s+(?<mode>UPI|NEFT|IMPS|ATM|CARD)\\s+to\\s+(?<merchant>[A-Za-z0-9\\s]+)\\.\\s+Avl\\s+Bal:\\s+INR\\s+(?<balance>[\\d,.]+)",
                    "Alert: Your A/c XX5678 debited for INR 2,500.00 on 10-Jan-26 via UPI to ZOMATO. Avl Bal: INR 15,420.50. Ref No: 60123456789");
                
                createTemplate(maker, checker, "ICICI Bank", "AX-ICICIB", TemplateType.CREDIT,
                    "(?i)Dear\\s+Customer,\\s+your\\s+Acct\\s+(?<accountId>[X\\d]+)\\s+credited\\s+with\\s+INR\\s+(?<amount>[\\d,.]+)\\s+on\\s+(?<date>[\\d]{2}-[A-Za-z]{3}-[\\d]{2})\\.\\s+Info:\\s+(?<mode>[A-Z]+)-(?<merchant>[A-Za-z0-9\\s]+)\\.\\s+Total\\s+Avl\\s+Bal:\\s+INR\\s+(?<balance>[\\d,.]+)",
                    "Dear Customer, your Acct XX101 credited with INR 50,000.00 on 01-Jan-26. Info: NEFT-Salary. Total Avl Bal: INR 62,000.00.");
                
                createTemplate(maker, checker, "HDFC Bank", "AD-HDFCBK", TemplateType.CREDIT_CARD_SPEND,
                    "(?i)Your\\s+HDFC\\s+Bank\\s+Credit\\s+Card\\s+(?<accountId>[X\\d]+)\\s+has\\s+been\\s+spent\\s+for\\s+INR\\s+(?<amount>[\\d,.]+)\\s+at\\s+(?<merchant>[A-Za-z0-9\\s]+)\\s+on\\s+(?<date>[\\d]{2}-[A-Za-z]{3}-[\\d]{2})\\.\\s+Curr\\s+O/S:\\s+INR\\s+(?<balance>[\\d,.]+)",
                    "Your HDFC Bank Credit Card XX4401 has been spent for INR 1,200.00 at AMAZON on 12-Jan-26. Curr O/S: INR 5,400.00.");
                
                createTemplate(maker, checker, "State Bank of India", "BZ-SBIINB", TemplateType.ATM_WITHDRAWAL,
                    "(?i)Your\\s+A/c\\s+(?<accountId>[X\\d]+)\\s+is\\s+debited\\s+for\\s+Rs\\s+(?<amount>[\\d,.]+)\\s+on\\s+(?<date>[\\d]{4}-[\\d]{2}-[\\d]{2})\\s+by\\s+(?<mode>ATM|POS|UPI)\\.\\s+Available\\s+Bal:\\s+Rs\\s+(?<balance>[\\d,.]+)",
                    "Your A/c X9901 is debited for Rs 500.00 on 2026-01-05 by ATM. Available Bal: Rs 2,300.00.");
                
                createTemplate(maker, checker, "American Express", "AD-AMEXIN", TemplateType.BILL,
                    "(?i)Statement\\s+for\\s+Card\\s+ending\\s+(?<accountId>\\d+)\\.\\s+Total\\s+Amt\\s+Due:\\s+INR\\s+(?<amount>[\\d,.]+)\\.\\s+Due\\s+Date:\\s+(?<date>[\\d]{2}-[A-Za-z]{3}-[\\d]{4})",
                    "Statement for Card ending 1002. Total Amt Due: INR 12,450.00. Due Date: 25-Jan-2026.");
                
                createTemplate(maker, checker, "HDFC Bank", "AD-HDFCBK", TemplateType.LOW_BALANCE,
                    "(?i)Your\\s+A/c\\s+(?<accountId>[X\\d]+)\\s+has\\s+a\\s+Low\\s+Balance\\s+of\\s+INR\\s+(?<balance>[\\d,.]+)\\.\\s+Please\\s+top\\s+up",
                    "Your A/c XX5678 has a Low Balance of INR 450.00. Please top up to avoid charges.");
                
                createTemplate(maker, checker, "Kotak Mahindra Bank", "VK-KOTAKB", TemplateType.DEBIT_CARD,
                    "(?i)Transaction\\s+of\\s+Rs\\.\\s+(?<amount>[\\d,.]+)\\s+on\\s+Kotak\\s+Bank\\s+Debit\\s+Card\\s+(?<accountId>[X\\d]+)\\s+at\\s+(?<merchant>[A-Za-z0-9\\s]+)\\s+on\\s+(?<date>[\\d]{2}-[A-Za-z]{3}-[\\d]{2})",
                    "Transaction of Rs. 299.00 on Kotak Bank Debit Card XX9123 at NETFLIX on 11-Jan-26.");
                
                createTemplate(maker, checker, "ICICI Bank", "AX-ICICIB", TemplateType.BILL_PAYMENT,
                    "(?i)Bill\\s+Payment\\s+of\\s+INR\\s+(?<amount>[\\d,.]+)\\s+successful\\s+for\\s+(?<merchant>[A-Za-z0-9\\s]+)\\s+via\\s+Acct\\s+(?<accountId>[X\\d]+)\\.\\s+Ref:\\s+(?<referenceNumber>\\d+)",
                    "Bill Payment of INR 1,540.00 successful for Electricity Bill via Acct XX101. Ref: 992211.");
                
                createTemplate(maker, checker, "State Bank of India", "BZ-SBIINB", TemplateType.CREDIT,
                    "(?i)Dear\\s+Customer,\\s+your\\s+A/c\\s+(?<accountId>[X\\d]+)\\s+is\\s+credited\\s+with\\s+INR\\s+(?<amount>[\\d,.]+)\\s+on\\s+(?<date>[\\d]{2}/[\\d]{2}/[\\d]{2})\\.\\s+UPI\\s+Ref\\s+(?<referenceNumber>\\d+)",
                    "Dear Customer, your A/c X1234 is credited with INR 500.50 on 09/01/26. UPI Ref 667788.");
                
                createTemplate(maker, checker, "HDFC Bank", "AD-HDFCBK", TemplateType.CASH_WITHDRAWAL,
                    "(?i)Your\\s+A/c\\s+(?<accountId>[X\\d]+)\\s+debited\\s+for\\s+INR\\s+(?<amount>[\\d,.]+)\\s+on\\s+(?<date>[\\d]{2}-[A-Za-z]{3}-[\\d]{2})\\.\\s+Info:\\s+CASH\\s+WDL",
                    "Your A/c XX5678 debited for INR 10,000.00 on 08-Jan-26. Info: CASH WDL.");

                createTemplate(maker, checker, "HDFC Bank", "AD-HDFCBK", TemplateType.DEBIT,
                    "(?i)(?:Alert:)?\\s*Your\\s+A/c\\s+(?<accountId>X+\\d+)\\s+(?:is\\s+)?debited\\s+for\\s+(?<currency>INR|Rs\\.)\\s*(?<amount>[\\d,.]+)\\s+on\\s+(?<date>[\\d]{2}-[A-Za-z]{3}-[\\d]{2,4}).*?(?:via|by)\\s+(?<mode>UPI|NEFT|IMPS|ATM|CARD|RTGS).*?(?:to\\s+(?<merchant>[A-Za-z0-9 .&_-]+))?.*?(?:Avl\\s+Bal|Bal).*?(?<balance>[\\d,.]+)?",
                    "Alert: Your A/c XX5678 debited for INR 2,500.00 on 10-Jan-26 via UPI to ZOMATO. Avl Bal: INR 15,420.50.");
                
                createTemplate(maker, checker, "HDFC Bank", "AD-HDFCBK", TemplateType.CREDIT,
                    "(?i)(?<currency>INR|Rs\\.)\\s*(?<amount>[\\d,.]+)\\s+(?:has\\s+been\\s+)?credited\\s+to\\s+(?:your\\s+)?A/c\\s+(?<accountId>X+\\d+).*?(?:on\\s+(?<date>[\\d]{2}-[A-Za-z]{3}-[\\d]{2,4}))?.*?(?:Avl\\s+bal|Bal).*?(?<balance>[\\d,.]+)?",
                    "INR 3,00,000.00 deposited in HDFC Bank A/c XX4643 on 15-OCT-25. Avl bal INR 3,11,511.77.");
                
                createTemplate(maker, checker, "HDFC Bank", "AD-HDFCBK", TemplateType.CREDIT_CARD_SPEND,
                    "(?i)Credit\\s+Card\\s+(?<accountId>X+\\d+).*?(?:spent|transaction).*?(?<currency>INR|Rs\\.)\\s*(?<amount>[\\d,.]+).*?at\\s+(?<merchant>[A-Za-z0-9 .&_-]+).*?on\\s+(?<date>[\\d]{2}-[A-Za-z]{3}-[\\d]{2,4})",
                    "Your HDFC Bank Credit Card XX4401 has been spent for INR 1,200.00 at AMAZON on 12-Jan-26.");
                
                createTemplate(maker, checker, "HDFC Bank", "AD-HDFCBK", TemplateType.BILL_DUE,
                    "(?i)(?<currency>INR|Rs\\.)\\s*(?<amount>[\\d,.]+)\\s+overdue.*?(?:A/c|account|Product)\\s+(?<accountId>X+\\d+)",
                    "Rs.3648 overdue on HDFC Bank Product XX9839.");
                
                createTemplate(maker, checker, "ICICI Bank", "AX-ICICIB", TemplateType.CREDIT,
                    "(?i)(?<currency>INR|Rs\\.)\\s*(?<amount>[\\d,.]+).*?credited.*?(?:A/c|Acct)\\s+(?<accountId>X+\\d+).*?(?:on\\s+(?<date>[\\d]{2}-[A-Za-z]{3}-[\\d]{2,4}|\\d{2}/\\d{2}/\\d{2}))?.*?(?:Ref|UTR)\\s*(?<referenceNumber>\\d+)?",
                    "Dear Customer, your A/c X1234 is credited with INR 500.50 on 09/01/26. UPI Ref 667788.");
                
                createTemplate(maker, checker, "ICICI Bank", "AX-ICICIB", TemplateType.BILL_DUE,
                    "(?i)(?<amount>[\\d,.]+).*?(overdue).*?(Loan|PL).*?(?<accountId>X+\\d+)",
                    "Rs 3570 in ICICI Bank Two Wheeler Loan Acc XX3898 is overdue.");

                createTemplate(maker, checker, "Axis Bank", "AXISBK", TemplateType.BILL_DUE,
                    "(?i)SIP\\s+of\\s+(?<currency>INR|Rs\\.)\\s*(?<amount>[\\d,.]+).*?due\\s+on\\s+(?<date>\\d{2}-\\d{2}-\\d{2,4}).*?(?<merchant>AXIS[ A-Za-z]+)",
                    "Your SIP of INR 500 in AXIS INDIA MANUFACTURING FUND is due on 01-02-26.");

                createTemplate(maker, checker, "Axis Bank", "AXISBK", TemplateType.CREDIT,
                    "(?i)Credit\\s+Card.*?(?<currency>INR|Rs\\.)\\s*(?<amount>[\\d,.]+)",
                    "Your Axis Bank Credit Card no. XX7361 has a credit balance of INR 1020.71.");

                createTemplate(maker, checker, "State Bank of India", "SBIBNK", TemplateType.DEBIT,
                    "(?i)(?<txnType>debited|credited).*?(?<currency>INR|Rs\\.)\\s*(?<amount>[\\d,.]+).*?(?:A/c)\\s+(?<accountId>X+\\d+).*?(?:on\\s+(?<date>[\\d/\\-]+))?.*?(?:Avl\\s+Bal|Bal).*?(?<balance>[\\d,.]+)?",
                    "Your A/c XXXXX728249 Debited INR 1,122.00 on 26/12/25. Avl Balance INR 876.32.");

                createTemplate(maker, checker, "State Bank of India", "SBICRD", TemplateType.CREDIT_CARD_SPEND,
                    "(?i)Credit\\s+Card\\s+(?<accountId>X+\\d+).*?(?<currency>INR|Rs\\.)\\s*(?<amount>[\\d,.]+).*?at\\s+(?<merchant>[A-Za-z0-9 .&_-]+).*?(?<date>[\\d]{2}\\s*[A-Za-z]{3}\\s*\\d{2})",
                    "Rs.5,005.00 done on your SBI Credit Card XX8786 on 04 Dec 25 at PAYU UTILITIES PG.");

                createTemplate(maker, checker, "Federal Bank", "FEDBNK", TemplateType.DEBIT,
                    "(?i)(?<currency>Rs\\.)\\s*(?<amount>[\\d,.]+)\\s+(?<txnType>debited|credited).*?A/c\\s+(?<accountId>X+\\d+).*?(?<date>\\d{2}[A-Z]{3}\\d{4}).*?(?:Bal).*?(?<balance>[\\d,.]+)",
                    "Rs.609.19 debited by ECOM Txn using your card XX5370 at AJMAL AND SONS on 26DEC2025. BAL-Rs.69.59.");

                
                System.out.println("✅ Created 10 SMS templates (all ACTIVE)");
                System.out.println("============================================");
                System.out.println("Database initialization complete!");
                System.out.println("Login credentials:");
                System.out.println("  Maker:   maker / password");
                System.out.println("  Checker: checker / password");
                System.out.println("  User:    user / password");
                System.out.println("============================================");
            } else {
                // Backfill "user" account if it was missing (e.g. role column didn't accept USER before migration)
                userRepository.findByUsername("user").ifPresentOrElse(
                    u -> System.out.println("Database already initialized. Skipping..."),
                    () -> {
                        System.out.println("Creating missing default user (user)...");
                        User user = new User();
                        user.setUsername("user");
                        user.setPassword(passwordEncoder.encode("password"));
                        user.setEmail("user@financemanager.com");
                        user.setRole(UserRole.USER);
                        user.setCreatedAt(LocalDateTime.now());
                        userRepository.save(user);
                        System.out.println("✅ Created user: user / password");
                    }
                );
            }
        };
    }
    
    private void createTemplate(User maker, User checker, String bankName, String senderAddress,
                                TemplateType templateType, String regexPattern, String sampleSms) {
        RegexTemplate template = new RegexTemplate();
        template.setBankName(bankName);
        template.setSenderAddress(senderAddress);
        template.setTemplateType(templateType);
        template.setRegexPattern(regexPattern);
        template.setFieldMappings("{}");
        template.setStatus(TemplateStatus.ACTIVE);  // Set to ACTIVE directly for testing
        template.setCreatedBy(maker);
        template.setApprovedBy(checker);
        template.setSampleSms(sampleSms);
        template.setCreatedAt(LocalDateTime.now());
        template.setApprovedAt(LocalDateTime.now());
        
        templateRepository.save(template);
    }
}
