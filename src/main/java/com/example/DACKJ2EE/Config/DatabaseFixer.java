package com.example.DACKJ2EE.Config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

@Component
public class DatabaseFixer {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void fixOrderStatusColumn() {
        try {
            // Attempt to alter the column to VARCHAR(50) to support new enum values
            // This handles the case where it might be defined as an ENUM in MySQL
            jdbcTemplate.execute("ALTER TABLE orders MODIFY COLUMN status VARCHAR(50)");
            System.out.println("Successfully altered orders.status column to VARCHAR(50)");
        } catch (Exception e) {
            System.err.println("Failed to alter orders.status column: " + e.getMessage());
            // Ignore if it fails, maybe table doesn't exist yet or other issue
        }
    }
}

