# Tahap 2 — Diagnostik Perangkat

## Data yang dibaca
NovaRoot membaca data secara lokal menggunakan Android `Build` API:
- Produsen, merek, model, codename perangkat.
- Versi Android dan API level.
- SoC manufacturer/model hanya jika versi API menyediakan nilai.
- ABI utama, hardware, board.
- Build ID, fingerprint, dan security patch level.

NovaRoot juga mencoba membaca tiga properti boot melalui `getprop`:
- `ro.boot.flash.locked`
- `ro.boot.vbmeta.device_state`
- `ro.boot.verifiedbootstate`

Properti ini tidak selalu tersedia atau dapat dibaca pada semua perangkat. Karena itu, hasil yang kosong selalu ditampilkan sebagai **Tidak diketahui**, bukan disimpulkan sebagai terkunci atau aman.

## Pemeriksaan root
Tombol Periksa Root menjalankan satu perintah read-only:
```sh
su -c id
```
Hasil hanya disebut berhasil bila proses keluar dengan kode 0 dan output benar-benar menunjukkan `uid=0`. Pemeriksaan dapat memunculkan permintaan izin dari pengelola superuser. Bila dialog tidak dijawab dalam 15 detik, aplikasi menampilkan timeout dan tidak melakukan tindakan lain.

## Privasi
- Data perangkat tidak diunggah ke server.
- Tidak meminta izin lokasi, kontak, telepon, atau penyimpanan penuh.
- Tidak membaca nomor seri atau IMEI.
- Waktu pemeriksaan hanya ditampilkan lokal dalam sesi aplikasi.

## Batasan
- Nilai SoC dapat tidak disediakan atau berupa kode internal, bukan nama pemasaran chipset.
- Status bootloader dan Verified Boot bergantung pada properti yang diekspos firmware.
- Informasi diagnostik tidak membuktikan bahwa perangkat kompatibel untuk root.
- Belum ada tindakan unlock bootloader, patch image, atau flashing di tahap ini.
