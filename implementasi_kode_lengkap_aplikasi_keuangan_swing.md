# Implementasi Kode Lengkap (`code.md`)

Seluruh kode di bawah ini sudah disesuaikan dengan spesifikasi pada `panduan.md` dan siap dibuat menjadi file proyek oleh OpenCode.

---

## 1. `pom.xml`
Lokasi: `pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.keuangan</groupId>
    <artifactId>keuangan-swing</artifactId>
    <version>1.0.0</version>
    <packaging>jar</packaging>

    <properties>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <!-- SQLite JDBC Driver -->
        <dependency>
            <groupId>org.xerial</groupId>
            <artifactId>sqlite-jdbc</artifactId>
            <version>3.47.1.0</version>
        </dependency>

        <!-- FlatLaf Modern Look & Feel -->
        <dependency>
            <groupId>com.formdev</groupId>
            <artifactId>flatlaf</artifactId>
            <version>3.5.4</version>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.codehaus.mojo</groupId>
                <artifactId>exec-maven-plugin</artifactId>
                <version>3.5.0</version>
                <configuration>
                    <mainClass>com.keuangan.app.Main</mainClass>
                </configuration>
            </plugin>

            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-shade-plugin</artifactId>
                <version>3.6.0</version>
                <executions>
                    <execution>
                        <phase>package</phase>
                        <goals>
                            <goal>shade</goal>
                        </goals>
                        <configuration>
                            <createDependencyReducedPom>false</createDependencyReducedPom>
                            <transformers>
                                <transformer implementation="org.apache.maven.plugins.shade.resource.ManifestResourceTransformer">
                                    <mainClass>com.keuangan.app.Main</mainClass>
                                </transformer>
                            </transformers>
                            <filters>
                                <filter>
                                    <artifact>*:*</artifact>
                                    <excludes>
                                        <exclude>META-INF/*.SF</exclude>
                                        <exclude>META-INF/*.DSA</exclude>
                                        <exclude>META-INF/*.RSA</exclude>
                                    </excludes>
                                </filter>
                            </filters>
                        </configuration>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

---

## 2. Layer Model (`com.keuangan.app.model`)

### `TransactionType.java`
Lokasi: `src/main/java/com/keuangan/app/model/TransactionType.java`

```java
package com.keuangan.app.model;

public enum TransactionType {
    PEMASUKAN("Pemasukan"),
    PENGELUARAN("Pengeluaran");

    private final String label;

    TransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
```

### `Transaction.java`
Lokasi: `src/main/java/com/keuangan/app/model/Transaction.java`

```java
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

    public Transaction() {
    }

    public Transaction(int id, LocalDate date, TransactionType type, String category, BigDecimal amount, String note) {
        this.id = id;
        this.date = date;
        this.type = type;
        this.category = category;
        this.amount = amount;
        this.note = note;
    }

    public Transaction(LocalDate date, TransactionType type, String category, BigDecimal amount, String note) {
        this(0, date, type, category, amount, note);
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
}
```

### `FinancialSummary.java`
Lokasi: `src/main/java/com/keuangan/app/model/FinancialSummary.java`

```java
package com.keuangan.app.model;

import java.math.BigDecimal;

public record FinancialSummary(
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal balance
) {
}
```

---

## 3. Layer Repository (`com.keuangan.app.repository`)

### `DatabaseManager.java`
Lokasi: `src/main/java/com/keuangan/app/repository/DatabaseManager.java`

```java
package com.keuangan.app.repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:keuangan.db";

    public DatabaseManager() {
        initDatabase();
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    private void initDatabase() {
        String sql = """
                CREATE TABLE IF NOT EXISTS transactions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    trx_date TEXT NOT NULL,
                    trx_type TEXT NOT NULL,
                    category TEXT NOT NULL,
                    amount TEXT NOT NULL,
                    note TEXT
                );
                """;
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menginisialisasi database SQLite: " + e.getMessage(), e);
        }
    }
}
```

### `TransactionRepository.java`
Lokasi: `src/main/java/com/keuangan/app/repository/TransactionRepository.java`

```java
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
```

---

## 4. Layer Service (`com.keuangan.app.service`)

### `TransactionService.java`
Lokasi: `src/main/java/com/keuangan/app/service/TransactionService.java`

```java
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
```

---

## 5. Layer UI (`com.keuangan.app.ui`)

### `TransactionTableModel.java`
Lokasi: `src/main/java/com/keuangan/app/ui/TransactionTableModel.java`

```java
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
    private final String[] columns = {"ID", "Tanggal", "Tipe", "Kategori", "Nominal", "Catatan"};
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
            case 5 -> trx.getNote();
            default -> "";
        };
    }

    private String formatRupiah(BigDecimal amount) {
        return currencyFormat.format(amount);
    }
}
```

### `AddTransactionDialog.java`
Lokasi: `src/main/java/com/keuangan/app/ui/AddTransactionDialog.java`

```java
package com.keuangan.app.ui;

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
    private boolean saved = false;

    private final JComboBox<TransactionType> typeCombo = new JComboBox<>(TransactionType.values());
    private final JComboBox<String> categoryCombo = new JComboBox<>(new String[]{
            "Gaji", "Bonus", "Makan & Minum", "Transportasi", "Tagihan", "Belanja", "Hiburan", "Lainnya"
    });
    private final JTextField dateField = new JTextField(LocalDate.now().toString(), 15);
    private final JTextField amountField = new JTextField(15);
    private final JTextField noteField = new JTextField(20);

    public AddTransactionDialog(Frame owner, TransactionService service) {
        super(owner, "Tambah Transaksi Baru", true);
        this.service = service;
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

            service.addTransaction(date, type, category, amount, note);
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
```

### `MainFrame.java`
Lokasi: `src/main/java/com/keuangan/app/ui/MainFrame.java`

```java
package com.keuangan.app.ui;

import com.keuangan.app.model.FinancialSummary;
import com.keuangan.app.model.Transaction;
import com.keuangan.app.model.TransactionType;
import com.keuangan.app.service.TransactionService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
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
        addButton.addActionListener(e -> onAddTransaction());

        rightActions.add(deleteButton);
        rightActions.add(addButton);

        panel.add(leftActions, BorderLayout.WEST);
        panel.add(rightActions, BorderLayout.EAST);
        return panel;
    }

    private void onAddTransaction() {
        AddTransactionDialog dialog = new AddTransactionDialog(this, service);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            refreshData();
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
            refreshData();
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
```

---

## 6. Entry Point (`Main.java`)
Lokasi: `src/main/java/com/keuangan/app/Main.java`

```java
package com.keuangan.app;

import com.formdev.flatlaf.FlatLightLaf;
import com.keuangan.app.repository.DatabaseManager;
import com.keuangan.app.repository.TransactionRepository;
import com.keuangan.app.service.TransactionService;
import com.keuangan.app.ui.MainFrame;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        FlatLightLaf.setup();

        SwingUtilities.invokeLater(() -> {
            DatabaseManager dbManager = new DatabaseManager();
            TransactionRepository repository = new TransactionRepository(dbManager);
            TransactionService service = new TransactionService(repository);

            MainFrame frame = new MainFrame(service);
            frame.setVisible(true);
        });
    }
}
```