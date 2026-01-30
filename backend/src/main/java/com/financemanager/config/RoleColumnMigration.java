package com.financemanager.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Ensures the users.role column accepts USER, MAKER, and CHECKER.
 * Fixes "Data truncated for column 'role'" when the column was created as
 * MySQL ENUM('MAKER','CHECKER') before USER was added.
 */
@Component
@Order(0)
public class RoleColumnMigration implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    public RoleColumnMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        try {
            jdbcTemplate.execute("ALTER TABLE users MODIFY COLUMN role VARCHAR(20) NOT NULL");
            // Only log if we actually changed something; MySQL doesn't tell us
        } catch (Exception e) {
            // Column may already be VARCHAR(20) or table might not exist yet
            // Ignore - Hibernate ddl-auto will create/update schema as needed
        }
    }
}
