# Panduan Instalasi Lingkungan Pengembangan (`instalasi.md`)

Dokumen ini berisi instruksi bagi AI Agent (**OpenCode / DeepSeek**) untuk memeriksa dan menginstal seluruh prasyarat sistem yang dibutuhkan sebelum membangun aplikasi Java Swing (`panduan.md` & `code.md`).

---

## 1. Daftar Kebutuhan Sistem
1. **Java Development Kit (JDK) 17 atau 21 (LTS)** — sudah mencakup library `javax.swing` bawaan.
2. **Apache Maven (3.8+)** — untuk mengunduh dependensi (`sqlite-jdbc`, `flatlaf`) serta melakukan *compile* dan *packaging*.
3. **Git** *(opsional, disarankan)* — untuk pencatatan versi proyek.

*(Catatan: SQLite tidak perlu diinstal terpisah karena driver `sqlite-jdbc` sudah tertanam di dalam proyek Maven).*

---

## 2. Instruksi Eksekusi untuk Agent (OpenCode)

Agent harus menjalankan langkah-langkah berikut secara berurutan di terminal:

### Langkah 1: Deteksi OS & Cek Instalasi yang Sudah Ada
Jalankan perintah pengecekan terlebih dahulu:
```bash
uname -a || ver
java -version
javac -version
mvn -version
```
* Jika `javac -version` menampilkan versi **17 atau lebih tinggi** DAN `mvn -version` berhasil muncul, **lewati Langkah 2** dan langsung masuk ke **Langkah 3**.
* Jika salah satu atau keduanya belum terpasang (`command not found` / `is not recognized`), lanjutkan ke **Langkah 2** sesuai OS yang terdeteksi.

---

### Langkah 2: Instalasi Otomatis Sesuai Sistem Operasi

#### A. Jika OS adalah **Windows** (Gunakan `winget`)
Jalankan perintah berikut di PowerShell / Command Prompt:
```powershell
winget install --id EclipseAdoptium.Temurin.17.JDK -e --accept-source-agreements --accept-package-agreements
winget install --id Apache.Maven -e --accept-source-agreements --accept-package-agreements
```
*(Alternatif jika `winget` tidak tersedia dan menggunakan `choco`)*:
```powershell
choco install temurin17 maven -y
```
Setelah instalasi di Windows selesai, perbarui variabel PATH pada sesi terminal aktif atau minta pengguna membuka ulang terminal jika perintah `java`/`mvn` belum terbaca.

#### B. Jika OS adalah **Linux (Ubuntu / Debian)**
Jalankan perintah berikut:
```bash
sudo apt-get update
sudo apt-get install -y openjdk-17-jdk maven
```

#### C. Jika OS adalah **macOS** (Gunakan Homebrew)
Jalankan perintah berikut:
```bash
brew install openjdk@17 maven
sudo ln -sfn $(brew --prefix)/opt/openjdk@17/libexec/openjdk.jdk /Library/Java/JavaVirtualMachines/openjdk-17.jdk
```

---

### Langkah 3: Verifikasi Akhir & Uji Unduh Dependensi
1. Pastikan variabel `JAVA_HOME` mengarah ke direktori JDK 17+ dan kedua perintah berikut berjalan tanpa error:
   ```bash
   java -version
   mvn -version
   ```
2. Jika file `pom.xml` sudah ada di folder proyek, jalankan perintah berikut untuk mengunduh seluruh dependensi (`sqlite-jdbc` & `flatlaf`) ke cache lokal:
   ```bash
   mvn dependency:resolve
   ```

---

## 3. Prompt Siap Pakai untuk OpenCode

Taruh file `instalasi.md` ini bersama `panduan.md` dan `code.md` di folder proyek, lalu kirim *prompt* berikut ke OpenCode:

> "Baca `@instalasi.md` dan jalankan seluruh langkah pengecekan serta instalasi JDK 17 dan Apache Maven di komputer saya sesuai sistem operasi yang aktif. Pastikan `java -version`, `javac -version`, dan `mvn -version` berjalan normal. Jika instalasi membutuhkan izin administrator/sudo atau restart terminal, beri tahu saya secara spesifik. Setelah lingkungan siap, lanjutkan dengan membaca `@panduan.md` dan `@code.md` untuk membangun seluruh file proyek dan verifikasi dengan `mvn clean compile`."