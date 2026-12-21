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

## Build
Push to `main`, then open the **Actions** tab and download the `NovaRoot-debug-apk` artifact after **Build NovaRoot APK** succeeds.

## Safety
This version does not exploit Android, bypass or unlock a bootloader, or flash partitions. Root installation tools are informational placeholders pending device-specific verification.
