package com.railway.util;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class DBInitializer {
    private static final String URL_NO_DB = "jdbc:mysql://localhost:3306/";
    private static final String USER = "root";
    private static final String PASSWORD = "Sidd@2005";

    public static void main(String[] args) {
        System.out.println("Starting Database Initialization...");

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

            // 1. Create Database if not exists
            try (Connection conn = DriverManager.getConnection(URL_NO_DB, USER, PASSWORD);
                    Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS railway_db");
                System.out.println("Database 'railway_db' checked/created.");
            }

            // Drop tables to valid schema update (Development only)
            try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/railway_db", USER,
                    PASSWORD);
                    Statement stmt = conn.createStatement()) {
                stmt.execute("SET FOREIGN_KEY_CHECKS = 0");
                stmt.execute("DROP TABLE IF EXISTS passengers");
                stmt.execute("DROP TABLE IF EXISTS bookings");
                stmt.execute("DROP TABLE IF EXISTS train_availability");
                stmt.execute("DROP TABLE IF EXISTS trains");
                stmt.execute("DROP TABLE IF EXISTS users");
                stmt.execute("SET FOREIGN_KEY_CHECKS = 1");
                System.out.println("Dropped existing tables for schema update.");
            }

            // 2. Execute SQL Script
            File scriptFile = new File("src/com/railway/db/database.sql");
            if (!scriptFile.exists()) {
                System.err.println("Error: database.sql not found at " + scriptFile.getAbsolutePath());
                return;
            }

            try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/railway_db", USER,
                    PASSWORD);
                    Statement stmt = conn.createStatement();
                    BufferedReader br = new BufferedReader(new FileReader(scriptFile))) {

                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    // Remove comments
                    if (line.trim().startsWith("--"))
                        continue;

                    sb.append(line).append("\n");

                    if (line.trim().endsWith(";")) {
                        String sql = sb.toString().replace(";", "").trim();
                        if (!sql.isEmpty()) {
                            stmt.execute(sql);
                            System.out.println("Executed: " + (sql.length() > 50 ? sql.substring(0, 50) + "..." : sql));
                        }
                        sb = new StringBuilder();
                    }
                }
                System.out.println("Database initialization complete!");
            }

        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Initialization Failed: " + e.getMessage());
        }
    }
}
