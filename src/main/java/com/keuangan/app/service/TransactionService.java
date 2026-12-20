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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class TransactionService {
    private static final String DEFAULT_WALLET = "Utama";
    private static final DateTimeFormatter RECEIPT_TS = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final TransactionRepository repository;

    public TransactionService(TransactionRepository repository) {
        this.repository = repository;
    }

    public void addTransaction(LocalDate date, TransactionType type, String category, BigDecimal amount, String note) {
        addTransaction(date, type, category, amount, note, DEFAULT_WALLET, null);
    }

    public void addTransaction(LocalDate date, TransactionType type, String category, BigDecimal amount,
                               String note, String wallet, String receiptPath) {
        validateInput(date, type, category, amount);
        Transaction trx = new Transaction(
                date,
                type,
                category.trim(),
                amount,
                normalizeNote(note),
                normalizeWallet(wallet),
                normalizeReceiptPath(receiptPath)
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

        validateInput(trx.getDate(), trx.getType(), trx.getCategory(), trx.getAmount());

        Transaction updated = new Transaction(
                trx.getId(),
                trx.getDate(),
                trx.getType(),
                trx.getCategory().trim(),
                trx.getAmount(),
                normalizeNote(trx.getNote()),
                normalizeWallet(trx.getWallet()),
                normalizeReceiptPath(trx.getReceiptPath())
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

    public List<String> getDistinctWallets() {
        return repository.findDistinctWallets();
    }

    public List<String> getDistinctMonths() {
        return repository.findDistinctMonths();
    }

    public List<Transaction> filterTransactions(TransactionType typeFilter, String keyword) {
        return filterTransactions(typeFilter, keyword, null, null);
    }

    public List<Transaction> filterTransactions(TransactionType typeFilter, String keyword,
                                                String monthFilter, String walletFilter) {
        String kw = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        String month = normalizeFilter(monthFilter, "Semua Bulan");
        String wallet = normalizeFilter(walletFilter, "Semua Kantong");

        return repository.findAll().stream()
                .filter(t -> typeFilter == null || t.getType() == typeFilter)
                .filter(t -> month == null || matchesMonth(t.getDate(), month))
                .filter(t -> wallet == null || normalizeWallet(t.getWallet()).equalsIgnoreCase(wallet))
                .filter(t -> kw.isEmpty()
                        || t.getCategory().toLowerCase(Locale.ROOT).contains(kw)
                        || (t.getNote() != null && t.getNote().toLowerCase(Locale.ROOT).contains(kw))
                        || normalizeWallet(t.getWallet()).toLowerCase(Locale.ROOT).contains(kw))
                .collect(Collectors.toList());
    }

    public FinancialSummary getSummary() {
        return calculateSummary(repository.findAll());
    }

    public FinancialSummary calculateSummary(List<Transaction> transactions) {
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;

        for (Transaction t : transactions) {
            if (t.getType() == TransactionType.PEMASUKAN) {
                income = income.add(t.getAmount());
            } else if (t.getType() == TransactionType.PENGELUARAN) {
                expense = expense.add(t.getAmount());
            }
        }
        BigDecimal balance = income.subtract(expense);
        return new FinancialSummary(income, expense, balance);
    }

    public String storeReceipt(File sourceFile) throws IOException {
        if (sourceFile == null) {
            return null;
        }
        if (!sourceFile.isFile()) {
            throw new IOException("File bukti tidak ditemukan: " + sourceFile.getAbsolutePath());
        }

        Path receiptsDir = Path.of("receipts");
        Files.createDirectories(receiptsDir);

        String originalName = sourceFile.getName();
        String safeName = sanitizeFileName(originalName);
        String stampedName = "bukti_" + LocalDateTime.now().format(RECEIPT_TS) + "_" + safeName;
        Path target = receiptsDir.resolve(stampedName).normalize();

        Path sourcePath = sourceFile.toPath().toAbsolutePath().normalize();
        Path targetAbs = target.toAbsolutePath().normalize();
        if (sourcePath.equals(targetAbs)) {
            return receiptsDir.getFileName().toString() + "/" + stampedName;
        }

        Files.copy(sourcePath, targetAbs, StandardCopyOption.REPLACE_EXISTING);
        return "receipts/" + stampedName;
    }

    public void exportToCsv(List<Transaction> transactions, File targetFile) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(targetFile, StandardCharsets.UTF_8))) {
            writer.write("ID,Tanggal,Tipe,Kategori,Nominal,Kantong,Catatan,Bukti");
            writer.newLine();
            for (Transaction t : transactions) {
                String safeCategory = escapeCsv(t.getCategory());
                String safeWallet = escapeCsv(normalizeWallet(t.getWallet()));
                String safeNote = escapeCsv(t.getNote());
                String safeReceipt = escapeCsv(t.getReceiptPath());
                writer.write(String.format("%d,%s,%s,%s,%s,%s,%s,%s",
                        t.getId(),
                        t.getDate(),
                        t.getType().name(),
                        safeCategory,
                        t.getAmount().toPlainString(),
                        safeWallet,
                        safeNote,
                        safeReceipt));
                writer.newLine();
            }
        }
    }

    private void validateInput(LocalDate date, TransactionType type, String category, BigDecimal amount) {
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
    }

    private boolean matchesMonth(LocalDate date, String yyyyMm) {
        if (date == null || yyyyMm == null || yyyyMm.length() < 7) {
            return false;
        }
        String month = date.toString().substring(0, 7);
        return month.equals(yyyyMm);
    }

    private String normalizeFilter(String value, String allLabel) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || trimmed.equalsIgnoreCase(allLabel)) {
            return null;
        }
        return trimmed;
    }

    private String normalizeWallet(String wallet) {
        if (wallet == null || wallet.trim().isEmpty()) {
            return DEFAULT_WALLET;
        }
        return wallet.trim();
    }

    private String normalizeNote(String note) {
        return note == null ? "" : note.trim();
    }

    private String normalizeReceiptPath(String receiptPath) {
        if (receiptPath == null || receiptPath.trim().isEmpty()) {
            return null;
        }
        return receiptPath.trim().replace('\\', '/');
    }

    private String sanitizeFileName(String name) {
        String base = (name == null || name.isBlank()) ? "bukti" : name.trim();
        base = base.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (base.length() > 80) {
            int dot = base.lastIndexOf('.');
            String ext = dot >= 0 ? base.substring(dot) : "";
            String stem = dot >= 0 ? base.substring(0, dot) : base;
            int maxStem = Math.max(1, 80 - ext.length());
            base = stem.substring(0, Math.min(stem.length(), maxStem)) + ext;
        }
        return base;
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
