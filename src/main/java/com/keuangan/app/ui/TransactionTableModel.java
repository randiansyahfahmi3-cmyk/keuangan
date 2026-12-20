package com.keuangan.app.ui;

import com.keuangan.app.model.Transaction;

import javax.swing.table.AbstractTableModel;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TransactionTableModel extends AbstractTableModel {
    private final String[] columns = {"ID", "Tanggal", "Tipe", "Kategori", "Nominal", "Kantong", "Catatan", "Bukti"};
    private List<Transaction> data = new ArrayList<>();
    private final DecimalFormat currencyFormat;

    public TransactionTableModel() {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("id-ID"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        this.currencyFormat = new DecimalFormat("Rp #,##0", symbols);
    }

    public void setTransactions(List<Transaction> transactions) {
        this.data = new ArrayList<>(transactions);
        fireTableDataChanged();
    }

    public Transaction getTransactionAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= data.size()) {
            return null;
        }
        return data.get(rowIndex);
    }

    public List<Transaction> getCurrentData() {
        return new ArrayList<>(data);
    }

    @Override
    public int getRowCount() {
        return data.size();
    }

    @Override
    public int getColumnCount() {
        return columns.length;
    }

    @Override
    public String getColumnName(int column) {
        return columns[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Transaction trx = data.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> trx.getId();
            case 1 -> trx.getDate().toString();
            case 2 -> trx.getType().getLabel();
            case 3 -> trx.getCategory();
            case 4 -> formatRupiah(trx.getAmount());
            case 5 -> normalizeWallet(trx.getWallet());
            case 6 -> trx.getNote() == null ? "" : trx.getNote();
            case 7 -> hasReceipt(trx) ? "Lihat" : "-";
            default -> "";
        };
    }

    private boolean hasReceipt(Transaction trx) {
        String path = trx.getReceiptPath();
        return path != null && !path.trim().isEmpty();
    }

    private String normalizeWallet(String wallet) {
        if (wallet == null || wallet.trim().isEmpty()) {
            return "Utama";
        }
        return wallet.trim();
    }

    private String formatRupiah(BigDecimal amount) {
        return currencyFormat.format(amount);
    }
}
