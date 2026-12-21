# LST Widget (Android)

Widget Home Screen Local Sidereal Time: jam sideral besar, GMST, orbit Bumi mini, rasi "Best at 21:00", sunset, langit gelap, dan fase bulan. Semua offline.

## Cara dapat APK
1. Upload isi folder ini ke repo GitHub baru (pastikan folder `.github/workflows` ikut).
2. Buka tab **Actions**. Workflow "Build APK" jalan otomatis (atau klik Run workflow).
3. Selesai (sekitar 3-5 menit): buka tab **Releases** di repo, unduh `LST-Widget.apk`.

## Pasang
1. Buka APK di HP, izinkan "install dari sumber ini".
2. Buka app **LST Widget**: cek bujur/lintang, tekan Simpan, lalu **Mulai service detik**.
3. Tahan Home Screen, Widget, **LST Widget** (4x2).
4. Tap widget untuk ganti warna: putih, merah, cyan.

## HyperOS: supaya detik tidak macet
- Info aplikasi: **Mulai otomatis (Autostart) ON**, **Penghemat baterai: Tanpa batasan**.
- Recents: tahan kartu app, tap ikon **gembok**.
- Izinkan notifikasi (service butuh notifikasi kecil "LST widget aktif").

Detik hanya diperbarui saat layar menyala (hemat baterai). Saat layar mati, widget berhenti dan lanjut lagi begitu layar dibuka.
