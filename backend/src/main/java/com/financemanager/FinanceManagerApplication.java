package com.financemanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Main application class for the Finance Manager System.
 * This system provides SMS-based personal finance management with:
 * - Regex-based SMS parsing for extracting transaction details
 * - Maker-checker workflow for approval processes
 * - Transaction categorization and financial analytics
 * - Role-based access control (MAKER and CHECKER roles)
 */
@SpringBootApplication
@EnableJpaAuditing
public class FinanceManagerApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(FinanceManagerApplication.class, args);
    }
}
