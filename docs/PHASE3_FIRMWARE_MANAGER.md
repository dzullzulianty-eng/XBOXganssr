# Tahap 3 — Firmware Manager (read-only)

## Tujuan
Menerima raw Android boot images dari pemilih dokumen Android, memeriksa format dasarnya, menghitung SHA-256, dan membuat salinan privat tanpa mengubah file sumber.

## Alur file
1. Pengguna memilih satu dokumen menggunakan Android Storage Access Framework (`ACTION_OPEN_DOCUMENT` melalui `ActivityResultContracts.OpenDocument`).
2. NovaRoot membaca metadata nama, MIME type, dan ukuran bila disediakan content provider.
3. Konten dibaca secara streaming dengan buffer 64 KiB. Seluruh image tidak dimuat ke RAM.
4. Batas ukuran tahap ini 1 GiB dan aplikasi menjaga ruang kosong internal minimal 48 MiB.
5. SHA-256 dihitung atas byte yang benar-benar diterima dari provider.
6. Sampel header 4 KiB diperiksa untuk mengenali magic boot image atau vendor_boot dan membatasi perhitungan struktur dasar terhadap panjang file.
7. Hanya image dengan format header dasar yang dikenali yang disimpan sebagai salinan di direktori privat aplikasi (`filesDir/firmware-imports`). Nama salinan diberi ID acak agar tidak menimpa impor sebelumnya.
8. File yang tidak dikenal, terkompresi, berupa arsip OTA, terpotong, atau tidak cocok dengan kandidat partisi dari nama file tidak disimpan.

## Pengenalan header
- Android boot image: magic `ANDROID!`; header version dibaca pada offset 40. Pemeriksaan v0-v2 membaca page size serta ukuran kernel, ramdisk, second stage, recovery-DTBO, dan DTB bila versinya memuat komponen tersebut. Pemeriksaan v3-v4 menggunakan page 4096 byte, header_size, kernel, ramdisk, dan signature v4.
- Android vendor_boot: magic `VNDRBOOT`; version dibaca pada offset 8, page size pada offset 12, header_size pada offset 2096, lalu ukuran vendor ramdisk, DTB, vendor ramdisk table, dan bootconfig v4. Pengenalan hanya menerima versi 3 atau 4; ukuran header minimum mengikuti format v3/v4.
- Kandidat partisi diperoleh dari nama file sebagai petunjuk, lalu diperiksa terhadap magic/header. Nama file bukan bukti provenance.
- `init_boot` hanya diterima bila header version 4.
- ZIP, OTA payload, GZIP, LZ4, dan format tidak dikenal ditolak pada tahap ini.

## Batas validasi
Header standar boot image tidak membuktikan model perangkat atau fingerprint firmware asal. Oleh karena itu:
- Firmware Manager tidak menyatakan image kompatibel dengan HP yang sedang digunakan.
- Pemeriksaan model/build masih berstatus **belum diverifikasi**.
- Tidak ada ekstraksi ramdisk, dekompresi, patch, unlock bootloader, flashing, atau akses partisi block device.
- Hasil impor tidak boleh dipakai untuk flashing.

## Privasi dan integritas
- Tidak meminta izin penyimpanan luas; pengguna memilih file melalui system picker.
- Tidak mengunggah image atau checksum.
- File asli hanya dibaca dan tidak dimodifikasi.
- Salinan tersimpan di direktori privat aplikasi.
- File lebih dari 1 GiB ditolak; aplikasi menyisakan minimal 48 MiB ruang internal.
- Header dan ukuran komponen diperiksa, tetapi ini bukan verifikasi tanda tangan AVB atau bukti keaslian firmware.
- File yang tidak valid dihapus dari lokasi sementara.

## Pengujian otomatis
Unit test memeriksa boot v0/v1/v3/v4, kasus file terpotong, vendor_boot v3/v4, nama kandidat partisi, format terkompresi/arsip yang ditolak, dan ketidaksesuaian magic dengan nama file.
