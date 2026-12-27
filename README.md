# JRX Booster

Game booster generik untuk Android (Device Manager, boost, clean, DND, ubah resolusi/DPI via Shizuku).

## Cara build APK (lewat GitHub)
1. Buat repo baru, upload isi folder ini (atau extract zip ke root repo).
2. Push ke branch `main`.
3. Buka tab **Actions** di GitHub → workflow "Build APK" jalan otomatis.
4. Setelah selesai, buka run-nya → bagian **Artifacts** → unduh `JRXBooster-debug` (isinya .apk).

## Syarat di HP
- Install & aktifkan Shizuku (via ADB wireless debugging atau root), start service-nya.
- Buka JRX Booster → izinkan akses Shizuku saat diminta.

## Fitur
- Device Manager: baterai, RAM, storage, CPU freq.
- Boost: hentikan proses background aplikasi non-sistem.
- System Clean: `pm trim-caches` lewat Shizuku.
- Do Not Disturb toggle.
- Display: `wm size` / `wm density` custom + reset — butuh Shizuku.
- **Game Space**: daftar game (tambah dari installed apps, launch, hapus).
  Launch game otomatis start floating game bar.
- **Floating game bar**: handle bulat mengambang (bisa digeser), tap untuk
  buka panel. Isi panel:
  - Screenshot (`screencap` via Shizuku, langsung masuk galeri)
  - Record (`screenrecord` via Shizuku, start/stop, file ke `Movies/JRXBooster`)
  - Stats overlay toggle (FPS, CPU%, GPU% best-effort, RAM%, baterai, jam)
  - Crosshair overlay toggle (reticle statis, ukuran/opacity/warna lewat
    `CrosshairPrefs` — belum ada UI pengaturan di MainActivity, baru
    hardcoded default merah/24dp/80%)
  - Mode: Normal / Battery Saver / Performance (cycle sekali tap)
  - Boost (kill background + trim cache, sama kayak tombol di halaman utama)

## Perlu izin manual di HP
- **Overlay**: tombol "Aktifkan Overlay" di halaman utama → izinkan
  "Tampil di atas aplikasi lain". Wajib buat game bar/crosshair/stats.
- **Shizuku**: seperti sebelumnya.
- **Storage**: screenshot/record ditulis via shell (Shizuku), jadi biasanya
  gak kena scoped storage — tapi kalau gagal, cek HP butuh izin storage
  tambahan.

## Belum diisi / perlu kamu lengkapi
- Icon launcher custom (sementara pakai icon sistem default).
- Signing config untuk release build (workflow baru build `assembleDebug`, cukup untuk install manual, bukan untuk Play Store).
- UI pengaturan crosshair (size/opacity/color) belum ada — sementara default
  tetap dan harus diubah lewat `CrosshairPrefs.set()` manual kalau mau beda.
- Edge-swipe-from-bottom asli belum ada (lihat catatan di `GameBarService.kt`):
  sekarang pakai tap-handle yang bisa digeser, bukan gesture sistem.
