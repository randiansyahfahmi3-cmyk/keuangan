package com.keuangan.app.repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:keuangan.db";

    public DatabaseManager() {
        initDatabase();
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    private void initDatabase() {
        String sql = """
                CREATE TABLE IF NOT EXISTS transactions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    trx_date TEXT NOT NULL,
                    trx_type TEXT NOT NULL,
                    category TEXT NOT NULL,
                    amount TEXT NOT NULL,
                    note TEXT
                );
                """;
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            migrateTransactionsTable(conn);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menginisialisasi database SQLite: " + e.getMessage(), e);
        }
    }

    private void migrateTransactionsTable(Connection conn) throws SQLException {
        Set<String> columns = new HashSet<>();
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(transactions)")) {
            while (rs.next()) {
                columns.add(rs.getString("name").toLowerCase());
            }
        }

        if (!columns.contains("wallet")) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE transactions ADD COLUMN wallet TEXT NOT NULL DEFAULT 'Utama'");
            }
        }

        if (!columns.contains("receipt_path")) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE transactions ADD COLUMN receipt_path TEXT");
            }
        }
    }
}
