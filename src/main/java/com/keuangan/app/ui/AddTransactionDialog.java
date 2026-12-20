package com.keuangan.app.ui;

import com.keuangan.app.model.Transaction;
import com.keuangan.app.model.TransactionType;
import com.keuangan.app.service.TransactionService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class AddTransactionDialog extends JDialog {
    private final TransactionService service;
    private final int editingId;
    private boolean saved = false;

    private final JComboBox<TransactionType> typeCombo = new JComboBox<>(TransactionType.values());
    private final JComboBox<String> categoryCombo = new JComboBox<>(new String[]{
            "Gaji", "Bonus", "Makan & Minum", "Transportasi", "Tagihan", "Belanja", "Hiburan", "Lainnya"
    });
    private final JComboBox<String> walletCombo = new JComboBox<>();
    private final JTextField dateField = new JTextField(LocalDate.now().toString(), 15);
    private final JTextField amountField = new JTextField(15);
    private final JTextField noteField = new JTextField(20);
    private final JLabel receiptStatusLabel = new JLabel("Belum ada bukti dipilih");

    private String existingReceiptPath;
    private File selectedReceiptFile;
    private boolean removeReceipt;

    public AddTransactionDialog(Frame owner, TransactionService service) {
        this(owner, service, 0);
    }

    public AddTransactionDialog(Frame owner, TransactionService service, int transactionId) {
        super(owner, transactionId > 0 ? "Edit Transaksi" : "Tambah Transaksi Baru", true);
        this.service = service;
        this.editingId = transactionId;

        populateWalletOptions();
        if (editingId > 0) {
            Transaction existing = service.getAllTransactions().stream()
                    .filter(t -> t.getId() == editingId)
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Transaksi dengan ID " + editingId + " tidak ditemukan."));

            typeCombo.setSelectedItem(existing.getType());
            categoryCombo.setSelectedItem(existing.getCategory());
            categoryCombo.getEditor().setItem(existing.getCategory());
            setWalletValue(existing.getWallet());
            dateField.setText(existing.getDate().toString());
            amountField.setText(existing.getAmount().toPlainString());
            noteField.setText(existing.getNote() == null ? "" : existing.getNote());
            existingReceiptPath = existing.getReceiptPath();
            updateReceiptStatus();
        }

        initUi();
    }

    private void populateWalletOptions() {
        walletCombo.setEditable(true);
        walletCombo.removeAllItems();

        Set<String> options = new LinkedHashSet<>();
        options.add("Utama");
        options.add("BCA");
        options.add("BRI");
        options.add("Mandiri");
        options.add("E-Wallet");
        options.add("Tunai");

        try {
            List<String> fromDb = service.getDistinctWallets();
            for (String w : fromDb) {
                if (w != null && !w.trim().isEmpty()) {
                    options.add(w.trim());
                }
            }
        } catch (Exception ignored) {
            // Jika gagal memuat daftar kantong, opsi bawaan tetap tersedia.
        }

        for (String opt : options) {
            walletCombo.addItem(opt);
        }
        walletCombo.setSelectedItem("Utama");
    }

    private void setWalletValue(String wallet) {
        String normalized = (wallet == null || wallet.trim().isEmpty()) ? "Utama" : wallet.trim();
        boolean found = false;
        for (int i = 0; i < walletCombo.getItemCount(); i++) {
            String item = walletCombo.getItemAt(i);
            if (item != null && item.equalsIgnoreCase(normalized)) {
                walletCombo.setSelectedItem(item);
                found = true;
                break;
            }
        }
        if (!found) {
            walletCombo.addItem(normalized);
            walletCombo.setSelectedItem(normalized);
        }
        walletCombo.getEditor().setItem(normalized);
    }

    private void initUi() {
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(new EmptyBorder(16, 16, 8, 16));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        categoryCombo.setEditable(true);

        addRow(formPanel, gbc, 0, "Tipe Transaksi:", typeCombo);
        addRow(formPanel, gbc, 1, "Kategori:", categoryCombo);
        addRow(formPanel, gbc, 2, "Kantong:", walletCombo);
        addRow(formPanel, gbc, 3, "Tanggal (YYYY-MM-DD):", dateField);
        addRow(formPanel, gbc, 4, "Nominal (Rp):", amountField);
        addRow(formPanel, gbc, 5, "Catatan:", noteField);
        addRow(formPanel, gbc, 6, "Bukti Gambar (Opsional):", createReceiptPanel());

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.setBorder(new EmptyBorder(0, 16, 12, 16));
        JButton cancelButton = new JButton("Batal");
        JButton saveButton = new JButton("Simpan");
        saveButton.putClientProperty("JButton.buttonType", "default");

        cancelButton.addActionListener(e -> dispose());
        saveButton.addActionListener(e -> onSave());

        buttonPanel.add(cancelButton);
        buttonPanel.add(saveButton);

        getRootPane().setDefaultButton(saveButton);
        setLayout(new BorderLayout());
        add(formPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);

        pack();
        setResizable(false);
        setLocationRelativeTo(getOwner());
    }

    private JPanel createReceiptPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 6));
        receiptStatusLabel.setForeground(new Color(71, 85, 105));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton chooseButton = new JButton("Pilih Gambar");
        JButton clearButton = new JButton("Hapus Bukti");
        chooseButton.addActionListener(e -> onChooseReceipt());
        clearButton.addActionListener(e -> onClearReceipt());
        buttons.add(chooseButton);
        buttons.add(clearButton);

        panel.add(receiptStatusLabel, BorderLayout.NORTH);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private void onChooseReceipt() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Pilih Gambar Bukti Transaksi");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.addChoosableFileFilter(new FileNameExtensionFilter(
                "Gambar (JPG, JPEG, PNG)", "jpg", "jpeg", "png"));

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            if (file == null || !file.isFile()) {
                JOptionPane.showMessageDialog(this,
                        "File gambar tidak valid.",
                        "Bukti Gambar", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String name = file.getName().toLowerCase(Locale.ROOT);
            if (!(name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png"))) {
                JOptionPane.showMessageDialog(this,
                        "Format file harus JPG, JPEG, atau PNG.",
                        "Bukti Gambar", JOptionPane.WARNING_MESSAGE);
                return;
            }
            selectedReceiptFile = file;
            removeReceipt = false;
            updateReceiptStatus();
        }
    }

    private void onClearReceipt() {
        selectedReceiptFile = null;
        removeReceipt = true;
        existingReceiptPath = null;
        updateReceiptStatus();
    }

    private void updateReceiptStatus() {
        if (selectedReceiptFile != null) {
            receiptStatusLabel.setText("Bukti baru: " + selectedReceiptFile.getName());
            return;
        }
        if (!removeReceipt && existingReceiptPath != null && !existingReceiptPath.trim().isEmpty()) {
            String name = Path.of(existingReceiptPath.replace("\\", "/")).getFileName().toString();
            receiptStatusLabel.setText("Bukti tersimpan: " + name);
            return;
        }
        receiptStatusLabel.setText("Belum ada bukti dipilih");
    }

    private void addRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, JComponent field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        panel.add(new JLabel(labelText), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    private void onSave() {
        try {
            TransactionType type = (TransactionType) typeCombo.getSelectedItem();
            Object catObj = categoryCombo.getEditor().getItem();
            String category = catObj == null ? "" : catObj.toString();
            Object walletObj = walletCombo.getEditor().getItem();
            String wallet = walletObj == null ? "" : walletObj.toString();
            LocalDate date = LocalDate.parse(dateField.getText().trim());

            String rawAmount = amountField.getText().trim().replace(".", "").replace(",", ".");
            if (rawAmount.isEmpty()) {
                throw new IllegalArgumentException("Nominal tidak boleh kosong.");
            }
            BigDecimal amount = new BigDecimal(rawAmount);
            String note = noteField.getText();

            String receiptPath = resolveReceiptPathForSave();

            if (editingId > 0) {
                service.updateTransaction(new Transaction(editingId, date, type, category, amount, note, wallet, receiptPath));
            } else {
                service.addTransaction(date, type, category, amount, note, wallet, receiptPath);
            }
            saved = true;
            dispose();
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this,
                    "Format tanggal tidak valid. Gunakan format YYYY-MM-DD (contoh: 2026-12-19).",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Nominal harus berupa angka yang valid.",
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(),
                    "Validasi Input", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Terjadi kesalahan: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String resolveReceiptPathForSave() throws Exception {
        if (selectedReceiptFile != null) {
            return service.storeReceipt(selectedReceiptFile);
        }
        if (removeReceipt) {
            return null;
        }
        if (existingReceiptPath == null || existingReceiptPath.trim().isEmpty()) {
            return null;
        }
        return existingReceiptPath.trim();
    }

    public boolean isSaved() {
        return saved;
    }
}
