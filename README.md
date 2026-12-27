# StudyQuest (Android) — Real-Life RPG untuk Materi Kuliah

Mengubah file materi kuliah (**PDF, PPT/PPTX, DOC/DOCX, TXT**) menjadi petualangan **Dungeon RPG interaktif** lengkap dengan visual animasi bergerak, bedah kode baris-per-baris, suara narator otomatis, mini-game, dan integrasi Gemini AI custom.

## Fitur Utama (v2.0.0)
- **1 Dungeon = 1 Mata Kuliah:** Setiap file pertemuan menjadi *Floor* yang saling terikat dengan *Lore Connection* dan *Final Boss* lintas pertemuan.
- **Upload Checklist Seleksi Topik:** Pindai dulu semua bab/slide di dalam PDF, PPT, atau DOC lalu centang hanya materi yang diajarkan di kelas / masuk ujian.
- **Visual Animasi Bergerak Real-Time:** Kanvas animasi **Binary Tree**, **Array/Stack Memori**, dan **Flow Pipeline** yang bergerak mengikuti langkah penjelasan.
- **Bedah Kode Baris-per-Baris + Live Memory Watch:** Setiap baris kode disorot dengan penjelasan detail, simulasi variabel, dan sinkronisasi real-time ke visualisasi struktur data.
- **Suara Narator Global (`id-ID`):** Menggunakan Android `TextToSpeech` di semua penjelasan materi, animasi, bedah kode (*Auto-Run* sinkron), jawaban AI Mentor, Mini-Game, dan Boss Battle.
- **4 Mini-Game Interaktif:** *Concept Match*, *Sequence Builder*, *Myth vs Fact*, dan *Rune Fill-in*.
- **Custom Gemini AI + Fallback Offline:** Atur API Key, pilih preset (`gemini-2.5-flash` / `gemini-2.5-pro`) atau **Custom Model ID** bebas di tab **Hero & AI**.
- **Siap Update:** Dilengkapi `schemaVersion` penyimpanan lokal, **GitHub Actions** auto-build APK, dan tombol **Cek Update GitHub** langsung dari dalam aplikasi.

## Build Lokal
```bash
gradle testDebugUnitTest assembleDebug
```
APK hasil build tersedia di `app/build/outputs/apk/debug/app-debug.apk`.
