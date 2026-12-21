# NovaRoot

NovaRoot is an Android root-management companion built with Kotlin and Jetpack Compose.

## Current milestone
- Indonesian dashboard with a dark / neon-green theme.
- Device information read from Android.
- Read-only root status check using `su -c id`.
- GitHub Actions workflow builds a debug APK artifact.

## Development roadmap

See [DEVELOPMENT_ROADMAP.md](DEVELOPMENT_ROADMAP.md) for the phased plan, milestones, and release criteria.

## Tahap 2 — Diagnostik perangkat

Implementasi diagnostik lokal dan batasannya dijelaskan di [dokumen Tahap 2](docs/PHASE2_DEVICE_DIAGNOSTICS.md). Unit test dan build APK pada GitHub Actions telah berhasil; validasi pada perangkat fisik masih diperlukan.

## Tahap 3 — Firmware Manager

Firmware Manager read-only dijelaskan di [dokumen Tahap 3](docs/PHASE3_FIRMWARE_MANAGER.md). Fitur ini memilih file melalui Android document picker, memeriksa struktur header dan panjang komponen dasar, menghitung SHA-256, serta menyimpan salinan privat jika format dikenali. Unit test dan build APK CI berhasil; kecocokan model/build dan uji impor pada perangkat nyata masih harus diverifikasi.

## Build
Push to `main`, then open the **Actions** tab and download the `NovaRoot-debug-apk` artifact after **Build NovaRoot APK** succeeds.

## Safety
This version does not exploit Android, bypass or unlock a bootloader, or flash partitions. Root installation tools are informational placeholders pending device-specific verification.
