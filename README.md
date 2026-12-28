# Rimshont

**Rimshont** adalah mod client-side modular orisinal untuk **Minecraft Java 26.2 (Fabric, Java 25)** yang terinspirasi dari studi arsitektur & inventaris fitur `QUASONT!` sebagai referensi konsep — tanpa menyalin bytecode, tekstur, model, atau suara dari mod referensi.

Dirancang agar setiap kali selesai diuji coba di game, fitur baru bisa langsung ditambahkan sebagai modul independen tanpa merombak sistem yang sudah jalan.

## Fitur v0.1 (Siap Uji)

- **Rimshont Studio (Control Center UI)** — buka lewat **Mod Menu** atau tombol **`Right Shift`** (dapat diubah di Controls).
  - Sidebar navigasi dengan indikator status modul (`Aktif` / `Roadmap`)
  - *Search bar* pencarian modul real-time
  - 5 tema warna orisinal: **Obsidian**, **Cinder**, **Canopy**, **Glacier**, **Velvet**
  - Pratinjau karakter 3D *live* di panel kanan
  - Panel otomatis menjadi transparan saat menggeser slider **Viewmodel** di dalam dunia
  - Double-click slider untuk reset ke nilai bawaan, konfirmasi 2-klik untuk *Reset Semua*
- **Config JSON Berversi** (`config/rimshont.json`) — validasi rentang aman, penulisan atomik, dan pemulihan otomatis (`.corrupt.bak`) jika file rusak.
- **Viewmodel First-Person** — atur *Offset / Rotasi / Skala* (X/Y/Z) untuk tangan kosong, tangan memegang item, **dan override khusus per-item** (Keduanya / Kanan / Kiri).
- **Paper Doll HUD** — miniatur karakter 3D ala Bedrock di sudut layar saat sprint, sneak, crawl, berenang, atau gliding (opsi *always show*, ukuran, posisi X/Y, durasi tahan).
- **Arm Inertia** — ayunan halus tangan & item saat kamera berputar (kekuatan, *smoothing*, batas jarak).
- **Bedrock View Bobbing** — mengatur skala ayunan kamera saat berjalan (bawaan `0.50x`).

## Unduh Build

Setiap push ke `main` otomatis membangun JAR menggunakan GitHub Actions (Java 25 + Fabric Loom) dan menerbitkannya ke:
- Tab **Actions** → artifact `rimshont-build`
- Branch **`build-output`** → file `rimshont-0.1.0.jar` & `build.log`

## Toolchain

- Minecraft `26.2`
- Fabric Loader `0.20.1`
- Fabric API `0.161.2+26.2`
- Fabric Loom `1.20-SNAPSHOT`
- Mod Menu `20.0.5` (opsional / *compileOnly*)
- Java `25`
- Lisensi: `EPL-2.0`

Lihat [ROADMAP.md](ROADMAP.md) untuk rencana modul lanjutan.