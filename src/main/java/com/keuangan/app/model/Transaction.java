package com.keuangan.app.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Transaction {
    private int id;
    private LocalDate date;
    private TransactionType type;
    private String category;
    private BigDecimal amount;
    private String note;
    private String wallet;
    private String receiptPath;

    public Transaction() {
    }

    public Transaction(int id, LocalDate date, TransactionType type, String category, BigDecimal amount, String note) {
        this(id, date, type, category, amount, note, "Utama", null);
    }

    public Transaction(LocalDate date, TransactionType type, String category, BigDecimal amount, String note) {
        this(0, date, type, category, amount, note, "Utama", null);
    }

    public Transaction(int id, LocalDate date, TransactionType type, String category,
                       BigDecimal amount, String note, String wallet, String receiptPath) {
        this.id = id;
        this.date = date;
        this.type = type;
        this.category = category;
        this.amount = amount;
        this.note = note;
        this.wallet = wallet;
        this.receiptPath = receiptPath;
    }

    public Transaction(LocalDate date, TransactionType type, String category,
                       BigDecimal amount, String note, String wallet, String receiptPath) {
        this(0, date, type, category, amount, note, wallet, receiptPath);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
        this.type = type;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getWallet() {
        return wallet;
    }

    public void setWallet(String wallet) {
        this.wallet = wallet;
    }

    public String getReceiptPath() {
        return receiptPath;
    }

    public void setReceiptPath(String receiptPath) {
        this.receiptPath = receiptPath;
    }
}
