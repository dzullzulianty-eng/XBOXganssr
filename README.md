# NovaRoot

NovaRoot is an Android root-management companion built with Kotlin and Jetpack Compose.

## Current milestone
- Indonesian dashboard with a dark / neon-green theme.
- Device information read from Android.
- Read-only root status check using `su -c id`.
- GitHub Actions workflow builds a debug APK artifact.

## Build
Push to `main`, then open the **Actions** tab and download the `NovaRoot-debug-apk` artifact after **Build NovaRoot APK** succeeds.

## Safety
This version does not exploit Android, bypass or unlock a bootloader, or flash partitions. Root installation tools are informational placeholders pending device-specific verification.
