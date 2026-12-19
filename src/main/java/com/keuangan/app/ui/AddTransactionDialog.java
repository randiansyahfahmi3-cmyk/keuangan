package com.keuangan.app.ui;

import com.keuangan.app.model.Transaction;
import com.keuangan.app.model.TransactionType;
import com.keuangan.app.service.TransactionService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class AddTransactionDialog extends JDialog {
    private final TransactionService service;
    private final int editingId;
    private boolean saved = false;

    private final JComboBox<TransactionType> typeCombo = new JComboBox<>(TransactionType.values());
    private final JComboBox<String> categoryCombo = new JComboBox<>(new String[]{
            "Gaji", "Bonus", "Makan & Minum", "Transportasi", "Tagihan", "Belanja", "Hiburan", "Lainnya"
    });
    private final JTextField dateField = new JTextField(LocalDate.now().toString(), 15);
    private final JTextField amountField = new JTextField(15);
    private final JTextField noteField = new JTextField(20);

    public AddTransactionDialog(Frame owner, TransactionService service) {
        this(owner, service, 0);
    }

    public AddTransactionDialog(Frame owner, TransactionService service, int transactionId) {
        super(owner, transactionId > 0 ? "Edit Transaksi" : "Tambah Transaksi Baru", true);
        this.service = service;
        this.editingId = transactionId;

        if (editingId > 0) {
            Transaction existing = service.getAllTransactions().stream()
                    .filter(t -> t.getId() == editingId)
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Transaksi dengan ID " + editingId + " tidak ditemukan."));

            typeCombo.setSelectedItem(existing.getType());
            categoryCombo.setSelectedItem(existing.getCategory());
            categoryCombo.getEditor().setItem(existing.getCategory());
            dateField.setText(existing.getDate().toString());
            amountField.setText(existing.getAmount().toPlainString());
            noteField.setText(existing.getNote() == null ? "" : existing.getNote());
        }

        initUi();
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
        addRow(formPanel, gbc, 2, "Tanggal (YYYY-MM-DD):", dateField);
        addRow(formPanel, gbc, 3, "Nominal (Rp):", amountField);
        addRow(formPanel, gbc, 4, "Catatan:", noteField);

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
            LocalDate date = LocalDate.parse(dateField.getText().trim());

            String rawAmount = amountField.getText().trim().replace(".", "").replace(",", ".");
            if (rawAmount.isEmpty()) {
                throw new IllegalArgumentException("Nominal tidak boleh kosong.");
            }
            BigDecimal amount = new BigDecimal(rawAmount);
            String note = noteField.getText();

            if (editingId > 0) {
                service.updateTransaction(new Transaction(editingId, date, type, category, amount, note));
            } else {
                service.addTransaction(date, type, category, amount, note);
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

    public boolean isSaved() {
        return saved;
    }
}
