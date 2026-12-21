# NovaRoot — Tahap Pengembangan

Dokumen ini menjadi peta kerja utama NovaRoot. Tahap dikerjakan berurutan agar setiap kemampuan dapat diuji sebelum fitur yang lebih berisiko ditambahkan.

## Prinsip proyek

- NovaRoot adalah pendamping pengelolaan root Android, bukan aplikasi untuk membobol perangkat.
- Tidak ada eksploit untuk melewati kunci bootloader, FRP, PIN, atau proteksi keamanan lain.
- Pengguna harus memiliki perangkat dan menyetujui setiap tindakan yang dapat mengubah sistem.
- Tidak ada proses flashing otomatis sebelum perangkat, firmware, partisi target, dan metode pemulihan diverifikasi.
- Dukungan setiap merek/model harus dibuktikan lewat pengujian; NovaRoot tidak menjanjikan root universal untuk semua Android.
- Berkas asli tidak boleh ditimpa. Buat salinan cadangan dan checksum sebelum proses yang mengubah berkas.

## Roadmap

| Tahap | Fokus | Hasil yang harus tersedia | Status |
|---|---|---|---|
| 0 | Fondasi proyek dan build | Struktur Android yang konsisten, konfigurasi Gradle/SDK, workflow CI, APK debug yang berhasil dibuat dan diarsipkan | Build debug CI pertama berhasil; stabilitas build berulang masih perlu dipantau |
| 1 | Dashboard NovaRoot | Tema hitam-hijau, navigasi, kartu fitur, informasi perangkat, maskot, dan status awal yang tidak mengarang kondisi root | Dashboard sudah berhasil dikompilasi ke APK; uji tampilan di perangkat nyata masih menunggu |
| 2 | Diagnostik perangkat | Model, produsen, Android/API, ABI, fingerprint/build, SoC bila tersedia, status bootloader dan Verified Boot bila tersedia, serta pemeriksaan root read-only | Unit test dan build APK CI berhasil; menunggu uji perangkat nyata |
| 3 | Pengelola berkas firmware | Pemilih SAF, identifikasi raw boot/vendor_boot, ukuran, SHA-256, salinan privat terpisah, dan pemeriksaan struktur header | Unit test dan build APK CI berhasil; uji impor file nyata pada perangkat masih menunggu |
| 4 | Integrasi patch Magisk | Alur bantuan menggunakan rilis resmi Magisk, pencocokan image dengan firmware perangkat yang tepat, patch pada perangkat bila didukung, dan verifikasi berkas hasil patch | Direncanakan |
| 5 | Profil kompatibilitas | Matriks perangkat per model, chipset, versi Android, jenis partisi boot, metode OEM, dan hasil pengujian; perangkat yang belum diverifikasi ditandai belum didukung | Direncanakan |
| 6 | Asisten instalasi dan pemulihan | Petunjuk resmi untuk bootloader yang telah dibuka pengguna, pemeriksaan pra-instalasi, instruksi pemulihan/rollback, dan konfirmasi berulang sebelum tindakan sistem | Direncanakan |
| 7 | Manajemen superuser | Deteksi manajer root yang terpasang, status izin, log pemeriksaan, dan pintasan ke aplikasi manajer resmi; tidak meminta izin root tanpa kebutuhan jelas | Direncanakan |
| 8 | Pengujian dan rilis | Pengujian unit/UI, uji perangkat nyata, pemeriksaan keamanan, penandatanganan rilis, changelog, dan distribusi APK/AAB | Direncanakan |

## Rincian kriteria penyelesaian

### Tahap 0 — Fondasi dan build
- Workflow GitHub Actions harus selesai dengan status sukses.
- APK debug harus benar-benar muncul sebagai artifact.
- Kesalahan kompilasi diperbaiki sebelum menambah fitur yang lebih kompleks.
- Catat versi Gradle, Android Gradle Plugin, Kotlin, JDK, compile SDK, dan target SDK.

### Tahap 1 — Dashboard
- Status root dimulai sebagai **Belum diperiksa**.
- Informasi perangkat dibaca dari sistem, bukan nilai contoh yang ditulis tetap.
- Status bootloader dan Verified Boot boleh menampilkan **Tidak diketahui** bila properti tidak tersedia.
- Seluruh kartu fitur yang belum tersedia harus ditandai sebagai panduan/placeholder, bukan tombol yang berpura-pura melakukan instalasi.

### Tahap 2 — Diagnostik
- Pemeriksaan awal harus bersifat read-only.
- Baca model, brand, manufacturer, device codename, hardware, board, fingerprint, build ID, ABI, patch keamanan, Android/API, serta SoC bila API menyediakan nilainya.
- Baca properti boot hanya jika tersedia; nilai kosong tidak boleh ditafsirkan sebagai perangkat aman atau bootloader terkunci.
- Catat waktu pemeriksaan lokal tanpa mengunggah data perangkat.
- Pemeriksaan root hanya menjalankan `su -c id`; timeout dapat berarti dialog persetujuan masih menunggu.
- Uji interpretasi status bootloader, Verified Boot, dan parsing `uid=0` dengan unit test.

### Tahap 3 — Firmware Manager (read-only)
- Gunakan Android Storage Access Framework untuk meminta pengguna memilih file; jangan meminta izin seluruh penyimpanan.
- Impor secara streaming dengan batas ukuran, pengecekan ruang kosong, dan SHA-256.
- Kenali magic/header boot image dan vendor_boot; nama file hanya petunjuk kandidat partisi.
- Simpan salinan privat terpisah dan jangan mengubah file sumber.
- Tolak format tak dikenal, file terkompresi, arsip OTA, header rusak, atau ketidaksesuaian magic dan kandidat nama partisi.
- Tampilkan bahwa model/build belum diverifikasi. Header standar tidak cukup untuk membuktikan asal firmware.
- Belum ada ekstraksi ramdisk, patch, unlock, atau flashing.

### Tahap 4 — Integrasi patch Magisk
- Tolak image yang fingerprint/model/build-nya tidak cocok atau belum dapat diverifikasi.
- Jangan pernah menggunakan boot image dari perangkat lain.
- Simpan image asli dan hasil patch sebagai berkas terpisah.
- Tampilkan checksum dan peringatan bahwa image yang salah dapat menyebabkan bootloop.
- Gunakan Magisk dari kanal/rilis resminya; jangan mengemas APK Magisk yang dimodifikasi atau mengambil image firmware dari sumber yang tidak jelas.

### Tahap 5–6 — Kompatibilitas dan instalasi
- Mulai dari satu model uji yang dimiliki dan dapat dipulihkan, bukan klaim dukungan semua merek.
- Prosedur unlock harus mengikuti metode resmi OEM dan menjelaskan kemungkinan penghapusan data.
- Tahap awal hanya menyiapkan panduan dan pemeriksaan. Eksekusi flashing baru boleh dipertimbangkan setelah metode resmi dan pemulihan untuk model tersebut diuji secara khusus.
- Selalu sediakan langkah berhenti jika syarat tidak terpenuhi.

### Tahap 7–8 — Manajemen dan rilis
- Tampilkan izin superuser secara transparan dan minimalkan akses.
- Jangan mengumpulkan log atau informasi perangkat di server tanpa persetujuan.
- Rilis publik hanya setelah build reproducible, pengujian perangkat, dan catatan risiko tersedia.

## Kriteria rilis minimum

NovaRoot belum boleh disebut siap untuk memasang root sampai:
1. Build CI berhasil dan artifact APK dapat diunduh.
2. Dashboard dan diagnostik diuji di perangkat Android nyata.
3. Dukungan model/firmware ditetapkan berdasarkan hasil uji.
4. Alur patch dan pemulihan memiliki verifikasi serta dokumentasi.
5. Tidak ada fitur yang mengklaim sukses sebelum sistem benar-benar mengonfirmasi hasilnya.
