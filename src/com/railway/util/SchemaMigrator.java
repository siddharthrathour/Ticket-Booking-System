package com.railway.util;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class SchemaMigrator {
    public static void main(String[] args) {
        // Attempt to add columns. Ignore if they exist.
        try (Connection conn = DBConnection.getConnection();
                Statement stmt = conn.createStatement()) {

            System.out.println("Migrating Schema...");

            try {
                stmt.execute("ALTER TABLE trains ADD COLUMN departure_time VARCHAR(20) DEFAULT 'N/A'");
                System.out.println("Added departure_time column.");
            } catch (SQLException e) {
                System.out.println("departure_time column might already exist: " + e.getMessage());
            }

            try {
                stmt.execute("ALTER TABLE trains ADD COLUMN arrival_time VARCHAR(20) DEFAULT 'N/A'");
                System.out.println("Added arrival_time column.");
            } catch (SQLException e) {
                System.out.println("arrival_time column might already exist: " + e.getMessage());
            }

            System.out.println("Migration complete.");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
