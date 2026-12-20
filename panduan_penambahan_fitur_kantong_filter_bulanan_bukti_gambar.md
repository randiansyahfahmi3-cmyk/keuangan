# Panduan Penambahan Fitur: Kantong (Multi-Rekening), Filter Per Bulan, & Bukti Gambar

Dokumen ini merupakan panduan teknis untuk menambahkan tiga fitur baru pada aplikasi desktop **Keuangan** (`D:\keuangan`, Java 17 + Swing + SQLite) tanpa merusak data transaksi yang sudah tersimpan di `keuangan.db`.

---

## 1. Ringkasan Fitur & Desain Arsitektur

| Fitur | Tujuan | Perubahan Skema (`transactions`) | Perilaku Aplikasi |
| :--- | :--- | :--- | :--- |
| **Kantong (Multi-Rekening)** | Memisahkan catatan transaksi dan saldo per rekening/dompet (mis. `Utama`, `BCA`, `BRI`, `GoPay`, `Tunai`). | `wallet TEXT NOT NULL DEFAULT 'Utama'` | Dropdown editable di dialog Tambah/Edit (bisa pilih atau ketik kantong baru) + filter kantong di layar utama. |
| **Filter Per Bulan** | Melihat arus kas dan saldo pada periode bulan tertentu (`YYYY-MM`). | *Tidak perlu kolom baru* (memanfaatkan format tanggal `YYYY-MM-DD`). | Dropdown filter **Bulan** (`Semua Bulan` + daftar bulan unik dari DB) yang otomatis menghitung ulang kartu ringkasan. |
| **Bukti Upload Gambar** | Melampirkan foto struk/bukti transfer secara **opsional** (boleh dikosongkan). | `receipt_path TEXT` (nullable) | Gambar disalin ke folder lokal `receipts/` dengan nama unik; DB hanya menyimpan path relatifnya agar ringan. |

---

## 2. Langkah 1: Cadangkan Database & Perbarui `.gitignore`

Sebelum memodifikasi struktur tabel SQLite, wajib membuat cadangan database saat ini dan memastikan folder penyimpanan gambar bukti tidak ikut terunggah ke GitHub.

1. **Backup `keuangan.db` melalui PowerShell:**
   ```powershell
   $stamp = Get-Date -Format "yyyy-MM-dd_HH-mm"
   Copy-Item "D:\keuangan\keuangan.db" "D:\backup-keuangan\keuangan_sebelum_v1.1_$stamp.db" -Force
   ```

2. **Tambahkan `receipts/`, `dist-input/`, dan `dist-app/` ke `D:\keuangan\.gitignore`:**
   ```gitignore
   target/
   *.db
   *.db-wal
   *.db-shm
   .opencode/
   receipts/
   dist-input/
   dist-app/
   ```

---

## 3. Langkah 2: Rancangan Perubahan Kode per Lapisan

### A. Lapisan Repository (`DatabaseManager.java` & `TransactionRepository.java`)
* **Migrasi Otomatis & Aman:** Saat `DatabaseManager` menginisialisasi koneksi, jalankan `PRAGMA table_info(transactions)` untuk mengecek daftar kolom yang sudah ada:
  * Jika kolom `wallet` belum ada, jalankan:
    ```sql
    ALTER TABLE transactions ADD COLUMN wallet TEXT NOT NULL DEFAULT 'Utama';
    ```
  * Jika kolom `receipt_path` belum ada, jalankan:
    ```sql
    ALTER TABLE transactions ADD COLUMN receipt_path TEXT;
    ```
  * Dengan cara ini, seluruh transaksi lama otomatis masuk ke kantong **`Utama`** tanpa menghapus `keuangan.db`.
* **Query Filter & Daftar Unik:**
  * Tambahkan metode untuk mengambil daftar bulan unik: `SELECT DISTINCT substr(date, 1, 7) AS ym FROM transactions ORDER BY ym DESC`.
  * Tambahkan metode untuk mengambil daftar kantong unik: `SELECT DISTINCT wallet FROM transactions ORDER BY wallet ASC`.
  * Perbarui query pengambilan transaksi agar mendukung filter opsional `month` (`Semua Bulan` vs `YYYY-MM`) dan `wallet` (`Semua Kantong` vs nama kantong tertentu).

### B. Lapisan Model & Service (`Transaction.java`, `TransactionService.java`)
* Tambahkan properti `private String wallet;` dan `private String receiptPath;` beserta *getter/setter* pada `Transaction.java`.
* Pastikan jika `wallet` kosong atau `null` saat disimpan, nilainya otomatis diisi `"Utama"`.
* Pastikan `receiptPath` boleh bernilai `null` atau string kosong apabila pengguna tidak mengunggah gambar bukti.

### C. Lapisan UI (`AddTransactionDialog.java`, `TransactionTableModel.java`, `MainFrame.java`)
* **Dialog Tambah / Edit (`AddTransactionDialog.java`):**
  * Tambahkan komponen `JComboBox<String>` dengan `setEditable(true)` untuk **Kantong** (isi awal: `Utama`, `BCA`, `Mandiri`, `BRI`, `E-Wallet`, `Tunai` digabung dengan daftar kantong dari database).
  * Tambahkan bagian **Bukti Gambar (Opsional)**:
    * Label status nama file bukti (default: `Belum ada bukti dipilih`).
    * Tombol **Pilih Gambar** menggunakan `JFileChooser` dengan filter ekstensi gambar (`jpg`, `jpeg`, `png`, `webp`).
    * Tombol **Hapus Bukti** untuk mengosongkan lampiran jika pengguna batal melampirkan foto.
  * Saat tombol **Simpan** ditekan: jika pengguna memilih file gambar baru dari luar folder `receipts/`, salin file tersebut ke folder `receipts/` (buat folder jika belum ada) dengan format nama `bukti_yyyyMMdd_HHmmss_<namaAsli>` dan simpan path relatif `receipts/<namaFileBaru>`.
* **Tabel & Layar Utama (`TransactionTableModel.java` & `MainFrame.java`):**
  * Tambahkan kolom **Kantong** dan kolom **Bukti** (menampilkan `"Ada"` jika `receiptPath` terisi, atau `"-"` jika kosong).
  * Tambahkan panel filter di bagian atas tabel:
    * Dropdown **Bulan** (`Semua Bulan`, `2026-12`, dst.)
    * Dropdown **Kantong** (`Semua Kantong`, `Utama`, dst.)
  * Setiap kali filter berubah, muat ulang tabel **dan** hitung ulang kartu ringkasan (**Total Pemasukan**, **Total Pengeluaran**, **Saldo**) berdasarkan transaksi yang lolos filter.
  * Tambahkan tombol **Lihat Bukti** di bar aksi bawah (sejajar dengan Tambah, Edit, Hapus). Saat diklik:
    * Jika transaksi terpilih memiliki `receiptPath` dan file-nya ada di disk, buka gambar menggunakan `Desktop.getDesktop().open(file)` (atau tampilkan pratinjau di `JDialog`).
    * Jika transaksi terpilih tidak memiliki bukti, tampilkan peringatan informatif (`JOptionPane`).

---

## 4. Langkah 3: Eksekusi Implementasi via OpenCode

Buka terminal di `D:\keuangan`, jalankan `opencode`, lalu kirimkan *prompt* berikut:

```text
Implementasikan 3 fitur baru ke proyek Java Swing D:\keuangan (package com.keuangan.app) tanpa menghapus data lama di keuangan.db:

1. Kantong (Multi-Rekening):
   - Di DatabaseManager.java, lakukan migrasi aman memakai PRAGMA table_info(transactions) untuk menambah kolom `wallet TEXT NOT NULL DEFAULT 'Utama'` dan `receipt_path TEXT` jika belum ada.
   - Tambahkan field `wallet` dan `receiptPath` di Transaction.java, serta perbarui TransactionRepository.java (INSERT, UPDATE, SELECT) dan TransactionService.java.
   - Di AddTransactionDialog.java, tambahkan JComboBox<String> yang editable untuk memilih atau mengetik nama Kantong (default: Utama, BCA, Mandiri, BRI, E-Wallet, Tunai, ditambah daftar kantong unik dari database).

2. Filter Per Bulan & Per Kantong:
   - Di MainFrame.java, tambahkan dropdown filter Bulan ("Semua Bulan" + daftar YYYY-MM unik dari transaksi) dan dropdown filter Kantong ("Semua Kantong" + daftar kantong unik).
   - Pastikan setiap perubahan filter memperbarui isi tabel sekaligus menghitung ulang Total Pemasukan, Total Pengeluaran, dan Saldo pada panel ringkasan.
   - Pastikan indeks baris untuk aksi Edit, Hapus, dan Lihat Bukti tetap akurat.

3. Kolom Bukti Gambar (Opsional):
   - Di AddTransactionDialog.java, tambahkan tombol "Pilih Gambar" (JFileChooser filter jpg, jpeg, png) dan "Hapus Bukti". Field ini tidak wajib diisi.
   - Saat disimpan, salin file gambar terpilih ke folder `receipts/` (buat otomatis jika belum ada) dengan nama file ber-timestamp agar tidak bentrok, lalu simpan path relatifnya (`receipts/namafile.ext`) ke kolom `receipt_path`.
   - Di TransactionTableModel.java, tambahkan kolom "Kantong" dan "Bukti" (tampilkan "Ada" jika ada file, "-" jika kosong).
   - Di MainFrame.java, tambahkan tombol "Lihat Bukti" yang membuka file gambar transaksi terpilih menggunakan Desktop.getDesktop().open(...), atau menampilkan pesan jika transaksi tidak memiliki bukti.
```

---

## 5. Langkah 4: Kompilasi, Uji Coba, & Rebuild Aplikasi `.exe`

Setelah OpenCode selesai mengubah kode, lakukan pengujian dan kemas ulang executable Windows:

### 1. Build Fat JAR & Uji Aplikasi
```powershell
cd D:\keuangan
mvn clean package
java -jar D:\keuangan\target\keuangan-swing-1.0.0.jar
```

### 2. Daftar Periksa Pengujian (*Checklist*)
- [ ] **Migrasi Data Lama:** Transaksi yang dibuat sebelum pembaruan tetap muncul dan otomatis berada di kantong `Utama`.
- [ ] **Tambah Kantong Baru:** Input transaksi baru dengan kantong `BCA` **tanpa** memilih bukti gambar berhasil disimpan.
- [ ] **Upload Bukti Opsional:** Input transaksi dengan kantong `E-Wallet` **dengan** gambar `.jpg`/`.png` berhasil menyalin file ke `D:\keuangan\receipts\` dan kolom Bukti menampilkan `Ada`.
- [ ] **Lihat Bukti:** Klik baris berbukti lalu tekan **Lihat Bukti** membuka gambar; menekan tombol pada baris tanpa bukti memunculkan pemberitahuan rapi tanpa error.
- [ ] **Filter Dinamis:** Mengganti filter **Bulan** dan **Kantong** mengubah daftar tabel serta nominal Pemasukan, Pengeluaran, dan Saldo secara akurat.

### 3. Perbarui Bundle `Keuangan.exe` (`jpackage`)
Jika semua pengujian lolos, perbarui aplikasi desktop mandiri agar klik ganda memakai versi terbaru:

```powershell
# Hapus bundle lama dan perbarui JAR input
Remove-Item -Recurse -Force "D:\keuangan\dist-app\Keuangan" -ErrorAction SilentlyContinue
Copy-Item "D:\keuangan\target\keuangan-swing-1.0.0.jar" "D:\keuangan\dist-input\" -Force

# Bangun ulang Keuangan.exe
& "C:\Program Files\Java\jdk-17\bin\jpackage.exe" --type app-image `
  --input D:\keuangan\dist-input `
  --name Keuangan `
  --main-jar keuangan-swing-1.0.0.jar `
  --main-class com.keuangan.app.Main `
  --dest D:\keuangan\dist-app
```

*(Pastikan shortcut ke `D:\keuangan\dist-app\Keuangan\Keuangan.exe` tetap memiliki **Start in** = `D:\keuangan` agar aplikasi membaca `D:\keuangan\keuangan.db` dan folder `D:\keuangan\receipts\` yang sama.)*

### 4. Simpan Perubahan ke Git & GitHub
```powershell
cd D:\keuangan
git status
git add .gitignore pom.xml src/ pandu*.md
git commit -m "feat: tambah kantong multi-rekening, filter bulanan, dan bukti gambar"
git push origin master
```