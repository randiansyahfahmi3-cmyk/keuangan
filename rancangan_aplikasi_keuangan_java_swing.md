# Rancangan Aplikasi Keuangan Pribadi (`panduan.md`)

Dokumen ini adalah spesifikasi arsitektur utama untuk aplikasi desktop **Catatan Keuangan Pribadi** berbasis Java Swing dan SQLite. Gunakan dokumen ini bersama `code.md` sebagai acuan tunggal bagi AI Agent (OpenCode / DeepSeek).

---

## 1. Spesifikasi Teknologi
* **Bahasa & Runtime:** Java 17 (LTS) atau lebih baru
* **Build Tool:** Apache Maven
* **UI Framework:** Java Swing + **FlatLaf** (`com.formdev:flatlaf:3.5.4`) untuk tampilan modern
* **Database Lokal:** SQLite (`org.xerial:sqlite-jdbc:3.47.1.0`) — file database `keuangan.db` otomatis dibuat di folder kerja aplikasi
* **Packaging:** `maven-shade-plugin` untuk menghasilkan *executable JAR* mandiri

---

## 2. Arsitektur & Struktur Paket
Aplikasi menerapkan pemisahan tanggung jawab (*Layered Architecture*) agar kode UI tidak tercampur dengan SQL maupun perhitungan nominal:

```text
keuangan-swing/
├── pom.xml
├── panduan.md
├── code.md
└── src/main/java/com/keuangan/app/
    ├── Main.java                       # Entry point & inisialisasi LookAndFeel (EDT)
    ├── model/
    │   ├── TransactionType.java        # Enum: PEMASUKAN, PENGELUARAN
    │   ├── Transaction.java            # Entitas transaksi (BigDecimal & LocalDate)
    │   └── FinancialSummary.java       # Record ringkasan (Pemasukan, Pengeluaran, Saldo)
    ├── repository/
    │   ├── DatabaseManager.java        # Koneksi SQLite & auto-create tabel
    │   └── TransactionRepository.java  # Query CRUD (INSERT, SELECT, DELETE)
    ├── service/
    │   └── TransactionService.java     # Validasi bisnis, kalkulasi saldo, & ekspor CSV
    └── ui/
        ├── TransactionTableModel.java  # Adapter data untuk JTable + format Rupiah
        ├── AddTransactionDialog.java   # Form modal tambah transaksi
        └── MainFrame.java              # Jendela utama (Summary, Filter, Tabel, Aksi)
```

---

## 3. Skema Database SQLite (`keuangan.db`)
Tabel `transactions` dibuat otomatis oleh `DatabaseManager` saat aplikasi pertama kali dijalankan:

| Kolom | Tipe SQLite | Keterangan |
|---|---|---|
| `id` | `INTEGER PRIMARY KEY AUTOINCREMENT` | ID unik transaksi |
| `trx_date` | `TEXT NOT NULL` | Format ISO-8601 (`YYYY-MM-DD`) |
| `trx_type` | `TEXT NOT NULL` | `PEMASUKAN` atau `PENGELUARAN` |
| `category` | `TEXT NOT NULL` | Kategori (Gaji, Makan, Transportasi, dll.) |
| `amount` | `TEXT NOT NULL` | Disimpan sebagai String `BigDecimal` agar presisi 100% |
| `note` | `TEXT` | Catatan tambahan (opsional) |

---

## 4. Aturan Teknis & Integritas Data
1. **Presisi Mata Uang:** Dilarang menggunakan `double` atau `float`. Seluruh perhitungan menggunakan `java.math.BigDecimal`.
2. **Thread Safety Swing:** Seluruh inisialisasi dan pembaruan UI dijalankan di *Event Dispatch Thread* (`SwingUtilities.invokeLater`).
3. **Alur Data:**
   `MainFrame / AddTransactionDialog` $\rightarrow$ `TransactionService` (validasi) $\rightarrow$ `TransactionRepository` (SQLite) $\rightarrow$ refresh `TransactionTableModel` & kartu saldo.

---

## 5. Cara Menggunakan File Ini di OpenCode
1. Taruh `panduan.md` dan `code.md` di dalam folder proyek kosong (misal: `keuangan-swing`).
2. Jalankan `opencode` di folder tersebut dan kirim *prompt* berikut:

> "Baca `@panduan.md` sebagai rancangan arsitektur dan `@code.md` sebagai referensi implementasi penuh. Buatkan seluruh struktur folder dan file (`pom.xml` serta semua file `.java` di `src/main/java/com/keuangan/app/`) persis sesuai isi `@code.md`. Jangan mengubah nama package, nama kelas, maupun skema database. Setelah semua file dibuat, jalankan `mvn clean compile` untuk memverifikasi tidak ada error."