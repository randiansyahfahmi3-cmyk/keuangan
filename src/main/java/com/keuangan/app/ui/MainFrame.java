package com.keuangan.app.ui;

import com.keuangan.app.model.FinancialSummary;
import com.keuangan.app.model.Transaction;
import com.keuangan.app.model.TransactionType;
import com.keuangan.app.service.TransactionService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

public class MainFrame extends JFrame {
    private final TransactionService service;
    private final TransactionTableModel tableModel = new TransactionTableModel();
    private final JTable table = new JTable(tableModel);

    private final JLabel incomeValueLabel = new JLabel("Rp 0");
    private final JLabel expenseValueLabel = new JLabel("Rp 0");
    private final JLabel balanceValueLabel = new JLabel("Rp 0");

    private final JButton editButton = new JButton("Edit");
    private final JButton viewReceiptButton = new JButton("Lihat Bukti");

    private final JComboBox<String> filterTypeCombo = new JComboBox<>(new String[]{"Semua", "Pemasukan", "Pengeluaran"});
    private final JComboBox<String> filterMonthCombo = new JComboBox<>();
    private final JComboBox<String> filterWalletCombo = new JComboBox<>();
    private final JTextField searchField = new JTextField(16);
    private final DecimalFormat currencyFormat;

    private boolean suppressFilterEvents = false;

    public MainFrame(TransactionService service) {
        super("Catatan Keuangan Pribadi");
        this.service = service;

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("id-ID"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        this.currencyFormat = new DecimalFormat("Rp #,##0", symbols);

        initUi();
        refreshData();
    }

    private void initUi() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1120, 680);
        setMinimumSize(new Dimension(980, 560));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel topContainer = new JPanel(new BorderLayout(10, 10));
        topContainer.add(createSummaryPanel(), BorderLayout.NORTH);
        topContainer.add(createFilterPanel(), BorderLayout.SOUTH);

        configureTable();
        JScrollPane scrollPane = new JScrollPane(table);

        JPanel bottomPanel = createActionPanel();

        root.add(topContainer, BorderLayout.NORTH);
        root.add(scrollPane, BorderLayout.CENTER);
        root.add(bottomPanel, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JPanel createSummaryPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 3, 12, 0));
        panel.add(createCard("Total Pemasukan", incomeValueLabel, new Color(22, 163, 74)));
        panel.add(createCard("Total Pengeluaran", expenseValueLabel, new Color(220, 38, 38)));
        panel.add(createCard("Sisa Saldo", balanceValueLabel, new Color(37, 99, 235)));
        return panel;
    }

    private JPanel createCard(String title, JLabel valueLabel, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(4, 6));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 214, 220), 1, true),
                new EmptyBorder(12, 14, 12, 14)
        ));
        card.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.PLAIN, 13f));
        titleLabel.setForeground(new Color(100, 116, 139));

        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 20f));
        valueLabel.setForeground(accentColor);

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel createFilterPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));

        panel.add(new JLabel("Bulan:"));
        panel.add(filterMonthCombo);

        panel.add(new JLabel("Kantong:"));
        panel.add(filterWalletCombo);

        panel.add(new JLabel("Tipe:"));
        panel.add(filterTypeCombo);

        panel.add(new JLabel("Cari:"));
        panel.add(searchField);

        JButton applyFilterBtn = new JButton("Terapkan");
        JButton resetFilterBtn = new JButton("Reset");

        applyFilterBtn.addActionListener(e -> applyFiltersAndRefresh());
        searchField.addActionListener(e -> applyFiltersAndRefresh());

        filterMonthCombo.addActionListener(e -> {
            if (!suppressFilterEvents) {
                applyFiltersAndRefresh();
            }
        });
        filterWalletCombo.addActionListener(e -> {
            if (!suppressFilterEvents) {
                applyFiltersAndRefresh();
            }
        });
        filterTypeCombo.addActionListener(e -> {
            if (!suppressFilterEvents) {
                applyFiltersAndRefresh();
            }
        });

        resetFilterBtn.addActionListener(e -> {
            suppressFilterEvents = true;
            try {
                if (filterMonthCombo.getItemCount() > 0) {
                    filterMonthCombo.setSelectedIndex(0);
                }
                if (filterWalletCombo.getItemCount() > 0) {
                    filterWalletCombo.setSelectedIndex(0);
                }
                filterTypeCombo.setSelectedIndex(0);
                searchField.setText("");
            } finally {
                suppressFilterEvents = false;
            }
            applyFiltersAndRefresh();
        });

        panel.add(applyFilterBtn);
        panel.add(resetFilterBtn);
        return panel;
    }

    private void configureTable() {
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);

        table.getColumnModel().getColumn(0).setPreferredWidth(45);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(1).setPreferredWidth(100); // Tanggal
        table.getColumnModel().getColumn(2).setPreferredWidth(100); // Tipe
        table.getColumnModel().getColumn(3).setPreferredWidth(130); // Kategori
        table.getColumnModel().getColumn(4).setPreferredWidth(130); // Nominal
        table.getColumnModel().getColumn(5).setPreferredWidth(110); // Kantong
        table.getColumnModel().getColumn(6).setPreferredWidth(260); // Catatan
        table.getColumnModel().getColumn(7).setPreferredWidth(70);  // Bukti

        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(4).setCellRenderer(rightRenderer);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(7).setCellRenderer(centerRenderer);

        editButton.setEnabled(false);
        viewReceiptButton.setEnabled(false);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean hasSingleSelection = table.getSelectedRowCount() == 1 && table.getSelectedRow() != -1;
                editButton.setEnabled(hasSingleSelection);
                viewReceiptButton.setEnabled(hasSingleSelection);
            }
        });

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openEditSelectedTransaction();
                }
            }
        });
    }

    private JPanel createActionPanel() {
        JPanel panel = new JPanel(new BorderLayout());

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton exportCsvButton = new JButton("Ekspor CSV");
        exportCsvButton.addActionListener(e -> onExportCsv());
        leftActions.add(exportCsvButton);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton deleteButton = new JButton("Hapus Terpilih");
        JButton addButton = new JButton("+ Tambah Transaksi");
        addButton.putClientProperty("JButton.buttonType", "default");

        deleteButton.addActionListener(e -> onDeleteSelected());
        editButton.addActionListener(e -> openEditSelectedTransaction());
        viewReceiptButton.addActionListener(e -> onViewReceipt());
        addButton.addActionListener(e -> onAddTransaction());

        rightActions.add(deleteButton);
        rightActions.add(editButton);
        rightActions.add(viewReceiptButton);
        rightActions.add(addButton);

        panel.add(leftActions, BorderLayout.WEST);
        panel.add(rightActions, BorderLayout.EAST);
        return panel;
    }

    private void onAddTransaction() {
        AddTransactionDialog dialog = new AddTransactionDialog(this, service);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refreshOnEdt();
        }
    }

    private void openEditSelectedTransaction() {
        Transaction trx = getSelectedTransactionOrWarn();
        if (trx == null) {
            return;
        }

        try {
            AddTransactionDialog dialog = new AddTransactionDialog(this, service, trx.getId());
            dialog.setVisible(true);
            if (dialog.isSaved()) {
                refreshOnEdt();
            }
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onDeleteSelected() {
        Transaction trx = getSelectedTransactionOrWarn();
        if (trx == null) {
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Hapus transaksi '" + trx.getCategory() + "' sebesar " + currencyFormat.format(trx.getAmount()) + "?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            service.deleteTransaction(trx.getId());
            refreshOnEdt();
        }
    }

    private void onViewReceipt() {
        Transaction trx = getSelectedTransactionOrWarn();
        if (trx == null) {
            return;
        }

        String receiptPath = trx.getReceiptPath();
        if (receiptPath == null || receiptPath.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Transaksi ini belum memiliki bukti gambar.",
                    "Bukti Tidak Ada", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        File file = new File(receiptPath);
        if (!file.isFile()) {
            JOptionPane.showMessageDialog(this,
                    "File bukti tidak ditemukan:\n" + file.getPath() +
                            "\n\nPastikan file masih ada di folder receipts/.",
                    "Bukti Tidak Ditemukan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            if (!Desktop.isDesktopSupported()) {
                JOptionPane.showMessageDialog(this,
                        "Fitur buka file tidak didukung pada sistem ini.\nLokasi file: " + file.getAbsolutePath(),
                        "Tidak Didukung", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Desktop desktop = Desktop.getDesktop();
            if (!desktop.isSupported(Desktop.Action.OPEN)) {
                JOptionPane.showMessageDialog(this,
                        "Aksi buka file tidak didukung pada sistem ini.\nLokasi file: " + file.getAbsolutePath(),
                        "Tidak Didukung", JOptionPane.WARNING_MESSAGE);
                return;
            }
            desktop.open(file);
        } catch (IOException | UnsupportedOperationException ex) {
            JOptionPane.showMessageDialog(this,
                    "Gagal membuka bukti gambar: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Transaction getSelectedTransactionOrWarn() {
        int viewRow = table.getSelectedRow();
        if (viewRow == -1 || table.getSelectedRowCount() != 1) {
            JOptionPane.showMessageDialog(this,
                    "Pilih satu transaksi pada tabel terlebih dahulu.",
                    "Informasi", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }

        int modelRow = table.convertRowIndexToModel(viewRow);
        Transaction trx = tableModel.getTransactionAt(modelRow);
        if (trx == null) {
            JOptionPane.showMessageDialog(this,
                    "Data transaksi tidak ditemukan. Silakan muat ulang.",
                    "Informasi", JOptionPane.INFORMATION_MESSAGE);
        }
        return trx;
    }

    private void onExportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan CSV");
        chooser.setSelectedFile(new File("laporan-keuangan.csv"));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
                file = new File(file.getAbsolutePath() + ".csv");
            }
            try {
                service.exportToCsv(tableModel.getCurrentData(), file);
                JOptionPane.showMessageDialog(this,
                        "Data berhasil diekspor ke:\n" + file.getAbsolutePath(),
                        "Ekspor Berhasil", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        "Gagal mengekspor CSV: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void refreshOnEdt() {
        if (SwingUtilities.isEventDispatchThread()) {
            refreshData();
        } else {
            SwingUtilities.invokeLater(this::refreshData);
        }
    }

    private void refreshData() {
        reloadFilterOptions();
        applyFiltersAndRefresh();
    }

    private void reloadFilterOptions() {
        String selectedMonth = (String) filterMonthCombo.getSelectedItem();
        String selectedWallet = (String) filterWalletCombo.getSelectedItem();

        suppressFilterEvents = true;
        try {
            filterMonthCombo.removeAllItems();
            filterMonthCombo.addItem("Semua Bulan");
            for (String month : service.getDistinctMonths()) {
                if (month != null && !month.isBlank()) {
                    filterMonthCombo.addItem(month);
                }
            }
            restoreComboSelection(filterMonthCombo, selectedMonth, "Semua Bulan");

            filterWalletCombo.removeAllItems();
            filterWalletCombo.addItem("Semua Kantong");
            for (String wallet : service.getDistinctWallets()) {
                if (wallet != null && !wallet.isBlank()) {
                    filterWalletCombo.addItem(wallet);
                }
            }
            restoreComboSelection(filterWalletCombo, selectedWallet, "Semua Kantong");
        } finally {
            suppressFilterEvents = false;
        }
    }

    private void restoreComboSelection(JComboBox<String> combo, String previousValue, String defaultValue) {
        if (previousValue == null || previousValue.isBlank()) {
            combo.setSelectedItem(defaultValue);
            return;
        }
        for (int i = 0; i < combo.getItemCount(); i++) {
            String item = combo.getItemAt(i);
            if (previousValue.equalsIgnoreCase(item)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
        combo.setSelectedItem(defaultValue);
    }

    private void applyFiltersAndRefresh() {
        TransactionType selectedType = switch (filterTypeCombo.getSelectedIndex()) {
            case 1 -> TransactionType.PEMASUKAN;
            case 2 -> TransactionType.PENGELUARAN;
            default -> null;
        };

        String monthFilter = (String) filterMonthCombo.getSelectedItem();
        String walletFilter = (String) filterWalletCombo.getSelectedItem();
        String keyword = searchField.getText();

        List<Transaction> filtered = service.filterTransactions(selectedType, keyword, monthFilter, walletFilter);
        tableModel.setTransactions(filtered);

        FinancialSummary summary = service.calculateSummary(filtered);
        incomeValueLabel.setText(formatRupiah(summary.totalIncome()));
        expenseValueLabel.setText(formatRupiah(summary.totalExpense()));
        balanceValueLabel.setText(formatRupiah(summary.balance()));

        boolean hasSingleSelection = table.getSelectedRowCount() == 1 && table.getSelectedRow() != -1;
        editButton.setEnabled(hasSingleSelection);
        viewReceiptButton.setEnabled(hasSingleSelection);
    }

    private String formatRupiah(BigDecimal amount) {
        return currencyFormat.format(amount);
    }
}
