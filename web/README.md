# Masajidun — Versi Website & PWA TV Masjid

Folder ini berisi versi **website mandiri (100% statis + PWA offline)** dari **Masajidun** dengan tampilan dan fitur yang sama persis dengan aplikasi Android APK-nya:
- 5 tema dasar, 8 preset interior masjid, 6 ornamen Islami, 4 gaya bingkai, 3 tata letak
- 7 mode layar penuh (Normal, Azan, Iqamah, Sholat, Jumat, Pengumuman, Istirahat)
- Sinkronisasi jadwal salat otomatis (Aladhan API, 49 kota Indonesia + pencarian kota online)
- Hitung mundur azan, iqamah, dan sholat otomatis + audio peringatan Web Audio
- Panel Admin lengkap (termasuk **Cadangan & Pulihkan JSON selektif** yang kompatibel dengan APK Android)
- Khazanah Islami lengkap (99 Asmaul Husna, ayat pilihan, hadis, doa harian)
- Dukungan **offline PWA** (`sw.js` & `manifest.json`) sehingga tetap tampil jika Wi-Fi masjid sempat terputus

Seluruh kode ditulis orisinal khusus untuk proyek Masajidun.

## Cara Menjadikan Website Online Gratis (Kurang dari 1 Menit)

Tidak perlu build atau server backend. Pilih salah satu layanan berikut:

1. **Netlify Drop (Paling Cepat)**
   - Buka `https://app.netlify.com/drop`
   - Tarik (*drag & drop*) seluruh folder `web/` ini (atau ekstrak dulu `masajidun-web.zip` dari menu APK).
   - Website langsung aktif dengan tautan `https://...netlify.app` (header keamanan di `_headers` otomatis aktif).
2. **Cloudflare Pages / Vercel**
   - Upload seluruh isi folder `web/` atau hubungkan repositori GitHub dengan *root/output directory* `web` (header keamanan di `_headers` / `vercel.json` otomatis aktif).
3. **GitHub Pages**
   - Upload isi folder `web/` ke branch/folder Pages (`.nojekyll` sudah tersedia).
4. **Hosting / cPanel**
   - Upload seluruh isi folder `web/` ke `public_html/` (pastikan folder `assets/` dan `fonts/` ikut terupload).

## Tips untuk TV Masjid

- Tambahkan **`?tv=1`** di akhir alamat (contoh: `https://masjid-anda.netlify.app/?tv=1`) agar tombol kontrol bawah otomatis tersembunyi (mode layar TV penuh). Ketuk layar atau tekan `Space`/`Enter` untuk memunculkan kontrol HUD.
- Pintasan remote/keyboard TV:
  - `1` – `7`: Pindah langsung ke 7 mode tampilan
  - `0`: Kembali ke mode otomatis
  - `Panah Kiri / Kanan`: Ganti mode sebelumnya / berikutnya
  - `F`: Masuk / keluar layar penuh browser
  - `Esc`: Tutup panel/dialog atau keluar layar penuh
