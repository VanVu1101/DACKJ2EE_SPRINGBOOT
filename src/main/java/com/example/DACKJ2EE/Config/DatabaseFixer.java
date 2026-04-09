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
            // Giu cot status linh hoat de tranh loi khi enum thay doi.
            jdbcTemplate.execute("ALTER TABLE orders MODIFY COLUMN status VARCHAR(50)");
            System.out.println("Successfully altered orders.status column to VARCHAR(50)");
        } catch (Exception e) {
            System.err.println("Failed to alter orders.status column: " + e.getMessage());
        }

        try {
            // Them cac cot loyalty neu DB cu chua co.
            jdbcTemplate.execute("ALTER TABLE users ADD COLUMN loyalty_points INT NOT NULL DEFAULT 0");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE users ADD COLUMN loyalty_lifetime_points INT NOT NULL DEFAULT 0");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE users ADD COLUMN member_tier VARCHAR(20) NOT NULL DEFAULT 'BRONZE'");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE orders ADD COLUMN loyalty_points_used INT NOT NULL DEFAULT 0");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE orders ADD COLUMN loyalty_discount_amount DOUBLE NOT NULL DEFAULT 0");
        } catch (Exception ignored) {
        }

        try {
            // Don DB cu co the dang nullable, can backfill du lieu truoc khi ep NOT NULL.
            jdbcTemplate.execute("UPDATE orders SET loyalty_discount_amount = 0 WHERE loyalty_discount_amount IS NULL");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE orders MODIFY COLUMN loyalty_discount_amount DOUBLE NOT NULL DEFAULT 0");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("UPDATE orders SET loyalty_points_used = 0 WHERE loyalty_points_used IS NULL");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE orders MODIFY COLUMN loyalty_points_used INT NOT NULL DEFAULT 0");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("UPDATE orders SET loyalty_points_earned = 0 WHERE loyalty_points_earned IS NULL");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE orders MODIFY COLUMN loyalty_points_earned INT NOT NULL DEFAULT 0");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("UPDATE orders SET loyalty_refunded = 0 WHERE loyalty_refunded IS NULL");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE orders MODIFY COLUMN loyalty_refunded BIT NOT NULL DEFAULT 0");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE voucher ADD COLUMN loyalty_voucher BIT NOT NULL DEFAULT 0");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE voucher ADD COLUMN owner_username VARCHAR(255)");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("ALTER TABLE voucher ADD COLUMN loyalty_points_cost INT NOT NULL DEFAULT 0");
        } catch (Exception ignored) {
        }

        try {
            jdbcTemplate.execute("""
                    CREATE TABLE loyalty_transactions (
                        id BIGINT NOT NULL AUTO_INCREMENT,
                        user_id BIGINT NOT NULL,
                        order_id BIGINT NULL,
                        type VARCHAR(30) NOT NULL,
                        points_delta INT NOT NULL,
                        balance_after INT NOT NULL,
                        amount DOUBLE NOT NULL,
                        description VARCHAR(255),
                        created_at DATETIME NOT NULL,
                        PRIMARY KEY (id)
                    )
                    """);
        } catch (Exception ignored) {
        }
    }
}
