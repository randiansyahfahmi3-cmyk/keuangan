package com.keuangan.app.repository;

import com.keuangan.app.model.Transaction;
import com.keuangan.app.model.TransactionType;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class TransactionRepository {
    private final DatabaseManager dbManager;

    public TransactionRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public void save(Transaction trx) {
        String sql = "INSERT INTO transactions (trx_date, trx_type, category, amount, note, wallet, receipt_path) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, trx.getDate().toString());
            pstmt.setString(2, trx.getType().name());
            pstmt.setString(3, trx.getCategory());
            pstmt.setString(4, trx.getAmount().toPlainString());
            pstmt.setString(5, nullToEmpty(trx.getNote()));
            pstmt.setString(6, normalizeWallet(trx.getWallet()));
            setNullableString(pstmt, 7, trx.getReceiptPath());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan transaksi: " + e.getMessage(), e);
        }
    }

    public void update(Transaction trx) {
        String sql = "UPDATE transactions SET trx_date = ?, trx_type = ?, category = ?, amount = ?, note = ?, wallet = ?, receipt_path = ? WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, trx.getDate().toString());
            pstmt.setString(2, trx.getType().name());
            pstmt.setString(3, trx.getCategory());
            pstmt.setString(4, trx.getAmount().toPlainString());
            pstmt.setString(5, nullToEmpty(trx.getNote()));
            pstmt.setString(6, normalizeWallet(trx.getWallet()));
            setNullableString(pstmt, 7, trx.getReceiptPath());
            pstmt.setInt(8, trx.getId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memperbarui transaksi: " + e.getMessage(), e);
        }
    }

    public List<Transaction> findAll() {
        String sql = "SELECT id, trx_date, trx_type, category, amount, note, wallet, receipt_path " +
                "FROM transactions ORDER BY trx_date DESC, id DESC";
        List<Transaction> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat data transaksi: " + e.getMessage(), e);
        }
        return list;
    }

    public List<String> findDistinctWallets() {
        String sql = "SELECT DISTINCT wallet FROM transactions " +
                "WHERE wallet IS NOT NULL AND TRIM(wallet) <> '' ORDER BY wallet ASC";
        List<String> wallets = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                String wallet = rs.getString("wallet");
                if (wallet != null && !wallet.trim().isEmpty()) {
                    wallets.add(wallet.trim());
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat daftar kantong: " + e.getMessage(), e);
        }
        return wallets;
    }

    public List<String> findDistinctMonths() {
        String sql = "SELECT DISTINCT substr(trx_date, 1, 7) AS ym FROM transactions " +
                "WHERE trx_date IS NOT NULL AND LENGTH(trx_date) >= 7 ORDER BY ym DESC";
        List<String> months = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                String ym = rs.getString("ym");
                if (ym != null && !ym.trim().isEmpty()) {
                    months.add(ym.trim());
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat daftar bulan: " + e.getMessage(), e);
        }
        return months;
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

    private Transaction mapRow(ResultSet rs) throws SQLException {
        return new Transaction(
                rs.getInt("id"),
                LocalDate.parse(rs.getString("trx_date")),
                TransactionType.valueOf(rs.getString("trx_type")),
                rs.getString("category"),
                new BigDecimal(rs.getString("amount")),
                rs.getString("note"),
                normalizeWallet(rs.getString("wallet")),
                rs.getString("receipt_path")
        );
    }

    private String normalizeWallet(String wallet) {
        if (wallet == null || wallet.trim().isEmpty()) {
            return "Utama";
        }
        return wallet.trim();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private void setNullableString(PreparedStatement pstmt, int index, String value) throws SQLException {
        if (value == null || value.trim().isEmpty()) {
            pstmt.setString(index, null);
        } else {
            pstmt.setString(index, value.trim());
        }
    }
}
