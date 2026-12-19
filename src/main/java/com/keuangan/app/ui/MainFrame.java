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

    private final JComboBox<String> filterTypeCombo = new JComboBox<>(new String[]{"Semua", "Pemasukan", "Pengeluaran"});
    private final JTextField searchField = new JTextField(18);
    private final DecimalFormat currencyFormat;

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
        setSize(950, 620);
        setMinimumSize(new Dimension(780, 480));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        // 1. Bagian Atas: Kartu Ringkasan + Bar Filter
        JPanel topContainer = new JPanel(new BorderLayout(10, 10));
        topContainer.add(createSummaryPanel(), BorderLayout.NORTH);
        topContainer.add(createFilterPanel(), BorderLayout.SOUTH);

        // 2. Bagian Tengah: Tabel Riwayat Transaksi
        configureTable();
        JScrollPane scrollPane = new JScrollPane(table);

        // 3. Bagian Bawah: Tombol Aksi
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
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panel.add(new JLabel("Filter Tipe:"));
        panel.add(filterTypeCombo);
        panel.add(Box.createHorizontalStrut(10));
        panel.add(new JLabel("Cari Kategori/Catatan:"));
        panel.add(searchField);

        JButton applyFilterBtn = new JButton("Terapkan");
        JButton resetFilterBtn = new JButton("Reset");

        applyFilterBtn.addActionListener(e -> refreshTableOnly());
        searchField.addActionListener(e -> refreshTableOnly());
        filterTypeCombo.addActionListener(e -> refreshTableOnly());
        resetFilterBtn.addActionListener(e -> {
            filterTypeCombo.setSelectedIndex(0);
            searchField.setText("");
            refreshTableOnly();
        });

        panel.add(applyFilterBtn);
        panel.add(resetFilterBtn);
        return panel;
    }

    private void configureTable() {
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);

        // Sembunyikan lebar ID agar ringkas
        table.getColumnModel().getColumn(0).setPreferredWidth(45);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(1).setPreferredWidth(100);
        table.getColumnModel().getColumn(2).setPreferredWidth(110);
        table.getColumnModel().getColumn(3).setPreferredWidth(140);
        table.getColumnModel().getColumn(4).setPreferredWidth(140);
        table.getColumnModel().getColumn(5).setPreferredWidth(320);

        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(4).setCellRenderer(rightRenderer);

        editButton.setEnabled(false);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                editButton.setEnabled(table.getSelectedRowCount() == 1
                        && table.getSelectedRow() != -1);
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
        addButton.addActionListener(e -> onAddTransaction());

        rightActions.add(deleteButton);
        rightActions.add(editButton);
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
        int viewRow = table.getSelectedRow();
        if (viewRow == -1 || table.getSelectedRowCount() != 1) {
            JOptionPane.showMessageDialog(this,
                    "Pilih satu transaksi pada tabel terlebih dahulu.",
                    "Informasi", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // Konversi ke indeks model agar tetap benar jika sorter/filter JTable aktif.
        int modelRow = table.convertRowIndexToModel(viewRow);
        Transaction trx = tableModel.getTransactionAt(modelRow);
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
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this,
                    "Pilih satu transaksi pada tabel terlebih dahulu.",
                    "Informasi", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Transaction trx = tableModel.getTransactionAt(selectedRow);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Hapus transaksi '" + trx.getCategory() + "' sebesar " + currencyFormat.format(trx.getAmount()) + "?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            service.deleteTransaction(trx.getId());
            refreshOnEdt();
        }
    }

    private void onExportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan CSV");
        chooser.setSelectedFile(new File("laporan-keuangan.csv"));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".csv")) {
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
        SwingUtilities.invokeLater(this::refreshData);
    }

    private void refreshData() {
        FinancialSummary summary = service.getSummary();
        incomeValueLabel.setText(formatRupiah(summary.totalIncome()));
        expenseValueLabel.setText(formatRupiah(summary.totalExpense()));
        balanceValueLabel.setText(formatRupiah(summary.balance()));
        refreshTableOnly();
    }

    private void refreshTableOnly() {
        TransactionType selectedType = switch (filterTypeCombo.getSelectedIndex()) {
            case 1 -> TransactionType.PEMASUKAN;
            case 2 -> TransactionType.PENGELUARAN;
            default -> null;
        };
        List<Transaction> filtered = service.filterTransactions(selectedType, searchField.getText());
        tableModel.setTransactions(filtered);
    }

    private String formatRupiah(BigDecimal amount) {
        return currencyFormat.format(amount);
    }
}
