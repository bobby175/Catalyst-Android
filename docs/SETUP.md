# Panduan Setup Lengkap

Ikuti langkah-langkah berikut secara berurutan.

## 1. Google Spreadsheet

1. Buka [Google Sheets](https://sheets.google.com) dan buat spreadsheet baru, beri nama `NusaCash`.
2. Rename sheet pertama menjadi `Transaksi`.
3. Buat baris header pada baris 1:

   | A | B | C | D | E | F | G | H | I | J |
   |---|---|---|---|---|---|---|---|---|---|
   | Tanggal | Tipe | Kategori | Merchant | Deskripsi | Jumlah | Sumber | ID | Akun | Jam |

   > Sheet tambahan (`Budgets`, `Goals`, `Recurring`) akan dibuat otomatis oleh
   > Apps Script saat fitur terkait dipakai, jadi tidak perlu dibuat manual.
   > Kalau header belum ada, Apps Script juga akan membuatnya otomatis.

4. Catat **Spreadsheet ID** dari URL (bagian setelah `/d/` dan sebelum `/edit`).

## 2. Google Apps Script (Backend)

1. Di spreadsheet tadi, klik menu **Extensions → Apps Script**.
2. Hapus kode default, paste isi file [`apps-script/Code.gs`](../apps-script/Code.gs).
3. Klik **Project Settings (gear icon)** dan tambahkan **Script Properties**:
   - `SHEET_ID` → Spreadsheet ID dari URL spreadsheet (wajib)
   - `TELEGRAM_BOT_TOKEN` → token bot Telegram (lihat langkah 3)
   - `TELEGRAM_CHAT_ID` → chat ID Telegram (lihat langkah 3)
   - `WEBHOOK_SECRET` → string acak panjang (mis. hasil generator password, simpan untuk Android)
4. Klik **Deploy → New deployment**:
   - Type: **Web app**
   - Execute as: **Me**
   - Who has access: **Anyone**
   - Klik **Deploy**, izinkan permission.
5. Catat **Web app URL** yang muncul (akan dipakai Android).

> Setiap kali kamu mengubah `Code.gs`, **Manage deployments → Edit → Version: New version → Deploy** supaya perubahan ter-publish.

## 3. Telegram Bot

1. Buka Telegram, chat [@BotFather](https://t.me/BotFather).
2. Kirim `/newbot`, ikuti instruksi, simpan **HTTP API token** yang diberikan.
3. Cari bot kamu, kirim `/start` dulu supaya bot bisa kirim pesan ke kamu.
4. Untuk dapat **chat ID**, buka di browser:
   ```
   https://api.telegram.org/bot<TOKEN>/getUpdates
   ```
   Cari nilai `"chat":{"id": ...}`. Itu chat ID kamu.
5. Masukkan token dan chat ID ke Script Properties pada langkah 2.

## 4. Google Gemini API

1. Buka [Google AI Studio](https://aistudio.google.com/apikey).
2. Klik **Create API Key**, simpan key yang muncul.
3. Model yang dipakai: `gemini-2.5-flash` (multimodal, cepat, mendukung OCR struk). Aplikasi sudah menonaktifkan fitur "thinking" agar respons cepat.

## 5. Android App

1. Install [Android Studio](https://developer.android.com/studio) (Hedgehog atau lebih baru).
2. Buka folder `android/` sebagai project. Jika ada prompt "Gradle wrapper missing", klik **OK** agar Android Studio men-generate `gradlew` + `gradle-wrapper.jar` otomatis. (Alternatif manual: jalankan `gradle wrapper` di folder `android/`.)
3. Buat file `android/local.properties` (atau edit yang sudah ada) dan tambahkan:
   ```properties
   sdk.dir=C:\\Users\\<username>\\AppData\\Local\\Android\\Sdk
   GEMINI_API_KEY=your_gemini_api_key
   WEBHOOK_URL=https://script.google.com/macros/s/.../exec
   WEBHOOK_SECRET=string_yang_sama_dengan_apps_script
   ```
4. Sync Gradle, lalu **Run** ke device/emulator (Android 7.0+).

> **Build release (opsional):** kredensial signing dibaca dari `local.properties`,
> bukan di-hardcode. Untuk menghasilkan APK release ter-tandatangan, tambahkan juga
> `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, dan
> `RELEASE_KEY_PASSWORD` (lihat `local.properties.example`). Kalau dikosongkan,
> build release tetap jalan tapi APK-nya unsigned. Jangan commit `local.properties`
> maupun file `*.keystore` — keduanya sudah ada di `.gitignore`.

## 6. Tes Alur End-to-End

1. Buka aplikasi → tap tombol **+** → pilih **Scan Struk**.
2. Foto struk belanja, tunggu Gemini ekstrak data.
3. Konfirmasi data, simpan.
4. Cek:
   - Spreadsheet → ada baris baru
   - Telegram → dapat notifikasi pesan transaksi

## 7. Backup ke Google Drive

Fitur ini memakai pemilih dokumen bawaan Android, jadi tidak memerlukan Google OAuth Client ID atau kredensial tambahan.

1. Buka **Pengaturan → Backup & Pindah**.
2. Tekan **Backup ke Google Drive**.
3. Pada pemilih lokasi, pilih **Drive**, tentukan folder, lalu tekan **Simpan**.
4. Untuk mengembalikan data, tekan **Pulihkan Backup Data** dan pilih file JSON tadi.

Backup mencakup transaksi, budget, goal dan kontribusinya, transaksi berulang, serta pengaturan aplikasi. Pemulihan mengganti seluruh data lokal saat ini. File backup juga memuat API key dan secret, jadi simpan hanya di Drive pribadi dan jangan membagikannya.

## Troubleshooting

- **401 dari webhook** → `WEBHOOK_SECRET` di Android dan Apps Script tidak sama.
- **Gemini error 403** → API key salah atau quota habis.
- **Telegram tidak masuk** → cek `TELEGRAM_CHAT_ID` benar dan kamu sudah `/start` ke bot.
- **Sheet tidak ter-update** → pastikan deployment Apps Script di-redeploy setelah edit kode.
