# NusaCash

Sistem pencatatan keuangan berbasis Android dengan AI scan struk (Gemini), auto-sync ke Google Spreadsheet, notifikasi Telegram otomatis, dan web app yang bisa di-install & dipakai mencatat (PWA). Tampilan memakai tema "Candy Pastel" (pink-lavender, sudut membulat, font Nunito) di aplikasi maupun web.

## Fitur

- Input transaksi manual (pemasukan/pengeluaran) dengan banyak akun
- **Scan struk** menggunakan Gemini Vision AI: ekstrak otomatis merchant, tanggal, total, kategori, dan deskripsi
- **Transfer antar akun** (tercatat sebagai pasangan transaksi keluar/masuk)
- **Budget bulanan** per kategori dengan peringatan Telegram saat tembus 80% / 100%
- **Goal tabungan** dengan progress, auto-debit bulanan, dan notifikasi milestone (25/50/75/100%)
- **Transaksi berulang** (harian/mingguan/bulanan/tahunan) dieksekusi otomatis di latar belakang
- **Auto-sync** dua arah ke Google Spreadsheet (offline-first: simpan lokal dulu, lalu push/pull)
- **Notifikasi otomatis** ke Telegram tiap transaksi tercatat, plus bot perintah `/saldo` & `/bulan`
- **Notifikasi "pencatatan berhasil"** di HP dengan kalimat singkat dari Gemini (pesan bawaan saat offline/tanpa API key). Aplikasi tidak membaca notifikasi aplikasi lain.
- **Keamanan**: kunci PIN + biometrik dengan auto-lock
- **Pindah HP / multi-device** lewat berbagi konfigurasi (file JSON atau QR)
- **Backup Google Drive** untuk snapshot lengkap data lokal dan pengaturan, termasuk fitur pemulihan
- **Pengingat harian** untuk mencatat transaksi
- **Web app (PWA)** yang bisa di-install dan dipakai menambah/mengubah/menghapus transaksi, transfer, budget, goal, dan transaksi berulang; sinkron via backend yang sama (lihat `web-dashboard/`)
- Riwayat transaksi tersimpan offline (Room DB) dengan retry sync

## Arsitektur

```
┌─────────────────┐         ┌──────────────────┐
│  Android App    │  HTTPS  │  Google Apps     │
│  (Kotlin +      ├────────▶│  Script Web App  │
│   Compose)      │  JSON   │  (Backend)       │
└────────┬────────┘         └─────┬────────┬───┘
         │                        │        │
         │ Gemini API             │        │
         │ (scan struk)           ▼        ▼
         ▼                  ┌─────────┐ ┌──────────┐
   ┌──────────┐             │ Google  │ │ Telegram │
   │ Gemini   │             │ Sheets  │ │ Bot API  │
   │ Vision   │             └─────────┘ └──────────┘
   └──────────┘
```

## Struktur Folder

```
catat keuangan/
├── android/             # Project Android Studio (Kotlin + Compose)
├── apps-script/         # Backend Google Apps Script (Code.gs)
├── web-dashboard/       # Web app PWA, bisa di-install & edit (HTML/CSS/JS statis)
└── docs/
    └── SETUP.md         # Panduan setup lengkap
```

> Catatan: `apps-script/Code.gs` otomatis disalin ke `android/app/src/main/assets/code.gs`
> saat build (Gradle task `syncAppsScript`), supaya aplikasi bisa menampilkan kode backend
> terbaru di layar bantuan.

## Quick Start

1. **Setup backend** → ikuti `docs/SETUP.md` bagian "Google Apps Script"
2. **Setup Telegram Bot** → ikuti `docs/SETUP.md` bagian "Telegram"
3. **Setup Gemini API** → ikuti `docs/SETUP.md` bagian "Gemini"
4. **Build Android app** → buka folder `android/` di Android Studio, isi `local.properties`, lalu Run

Detail lengkap ada di [`docs/SETUP.md`](docs/SETUP.md).

## Stack Teknologi

| Layer | Teknologi |
|-------|-----------|
| UI | Jetpack Compose, Material 3 |
| Arsitektur | MVVM, Repository Pattern |
| DB Lokal | Room |
| HTTP | OkHttp + Kotlinx Serialization |
| Kamera | CameraX |
| AI | Google Gemini 2.5 Flash |
| QR | ZXing (generate) + ML Kit Barcode (scan) |
| Background | WorkManager (recurring & pengingat) |
| Backend | Google Apps Script |
| Notifikasi | Telegram Bot API |
| Web App | HTML/CSS/JS statis (PWA + service worker) + Chart.js + jsPDF |


NAMA                        nominal
alamat                      tanggal 