package com.keuangan.app.service;

import com.keuangan.app.model.FinancialSummary;
import com.keuangan.app.model.Transaction;
import com.keuangan.app.model.TransactionType;
import com.keuangan.app.repository.TransactionRepository;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

public class TransactionService {
    private final TransactionRepository repository;

    public TransactionService(TransactionRepository repository) {
        this.repository = repository;
    }

    public void addTransaction(LocalDate date, TransactionType type, String category, BigDecimal amount, String note) {
        if (date == null) {
            throw new IllegalArgumentException("Tanggal transaksi tidak boleh kosong.");
        }
        if (type == null) {
            throw new IllegalArgumentException("Tipe transaksi wajib dipilih.");
        }
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Kategori tidak boleh kosong.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Nominal harus lebih besar dari 0.");
        }

        Transaction trx = new Transaction(
                date,
                type,
                category.trim(),
                amount,
                note == null ? "" : note.trim()
        );
        repository.save(trx);
    }

    public void updateTransaction(Transaction trx) {
        if (trx == null) {
            throw new IllegalArgumentException("Transaksi tidak boleh kosong.");
        }
        if (trx.getId() <= 0) {
            throw new IllegalArgumentException("ID transaksi tidak valid.");
        }

        LocalDate date = trx.getDate();
        TransactionType type = trx.getType();
        String category = trx.getCategory();
        BigDecimal amount = trx.getAmount();
        String note = trx.getNote();

        if (date == null) {
            throw new IllegalArgumentException("Tanggal transaksi tidak boleh kosong.");
        }
        if (type == null) {
            throw new IllegalArgumentException("Tipe transaksi wajib dipilih.");
        }
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Kategori tidak boleh kosong.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Nominal harus lebih besar dari 0.");
        }

        Transaction updated = new Transaction(
                trx.getId(),
                date,
                type,
                category.trim(),
                amount,
                note == null ? "" : note.trim()
        );
        repository.update(updated);
    }

    public void deleteTransaction(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("ID transaksi tidak valid.");
        }
        repository.deleteById(id);
    }

    public List<Transaction> getAllTransactions() {
        return repository.findAll();
    }

    public List<Transaction> filterTransactions(TransactionType typeFilter, String keyword) {
        String kw = keyword == null ? "" : keyword.trim().toLowerCase();
        return repository.findAll().stream()
                .filter(t -> typeFilter == null || t.getType() == typeFilter)
                .filter(t -> kw.isEmpty()
                        || t.getCategory().toLowerCase().contains(kw)
                        || (t.getNote() != null && t.getNote().toLowerCase().contains(kw)))
                .collect(Collectors.toList());
    }

    public FinancialSummary getSummary() {
        List<Transaction> all = repository.findAll();
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;

        for (Transaction t : all) {
            if (t.getType() == TransactionType.PEMASUKAN) {
                income = income.add(t.getAmount());
            } else if (t.getType() == TransactionType.PENGELUARAN) {
                expense = expense.add(t.getAmount());
            }
        }
        BigDecimal balance = income.subtract(expense);
        return new FinancialSummary(income, expense, balance);
    }

    public void exportToCsv(List<Transaction> transactions, File targetFile) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(targetFile, StandardCharsets.UTF_8))) {
            writer.write("ID,Tanggal,Tipe,Kategori,Nominal,Catatan");
            writer.newLine();
            for (Transaction t : transactions) {
                String safeCategory = escapeCsv(t.getCategory());
                String safeNote = escapeCsv(t.getNote());
                writer.write(String.format("%d,%s,%s,%s,%s,%s",
                        t.getId(),
                        t.getDate(),
                        t.getType().name(),
                        safeCategory,
                        t.getAmount().toPlainString(),
                        safeNote));
                writer.newLine();
            }
        }
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
