package com.keuangan.app.repository;

import com.keuangan.app.model.Transaction;
import com.keuangan.app.model.TransactionType;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class TransactionRepository {
    private final DatabaseManager dbManager;

    public TransactionRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public void save(Transaction trx) {
        String sql = "INSERT INTO transactions (trx_date, trx_type, category, amount, note) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, trx.getDate().toString());
            pstmt.setString(2, trx.getType().name());
            pstmt.setString(3, trx.getCategory());
            pstmt.setString(4, trx.getAmount().toPlainString());
            pstmt.setString(5, trx.getNote() == null ? "" : trx.getNote());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan transaksi: " + e.getMessage(), e);
        }
    }

    public void update(Transaction trx) {
        String sql = "UPDATE transactions SET trx_date = ?, trx_type = ?, category = ?, amount = ?, note = ? WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, trx.getDate().toString());
            pstmt.setString(2, trx.getType().name());
            pstmt.setString(3, trx.getCategory());
            pstmt.setString(4, trx.getAmount().toPlainString());
            pstmt.setString(5, trx.getNote() == null ? "" : trx.getNote());
            pstmt.setInt(6, trx.getId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memperbarui transaksi: " + e.getMessage(), e);
        }
    }

    public List<Transaction> findAll() {
        String sql = "SELECT id, trx_date, trx_type, category, amount, note FROM transactions ORDER BY trx_date DESC, id DESC";
        List<Transaction> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                Transaction trx = new Transaction(
                        rs.getInt("id"),
                        LocalDate.parse(rs.getString("trx_date")),
                        TransactionType.valueOf(rs.getString("trx_type")),
                        rs.getString("category"),
                        new BigDecimal(rs.getString("amount")),
                        rs.getString("note")
                );
                list.add(trx);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat data transaksi: " + e.getMessage(), e);
        }
        return list;
    }

    public void deleteById(int id) {
        String sql = "DELETE FROM transactions WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghapus transaksi: " + e.getMessage(), e);
        }
    }
}
