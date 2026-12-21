package com.novaroot.app

import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Read-only device facts exposed by Android's Build API and selected boot properties.
 * Values that the OS does not expose are intentionally reported as unknown.
 */
data class DeviceSnapshot(
    val brand: String,
    val manufacturer: String,
    val model: String,
    val device: String,
    val android: String,
    val sdk: Int,
    val soc: String,
    val abi: String,
    val hardware: String,
    val board: String,
    val bootloaderState: String,
    val verifiedBootState: String,
    val buildId: String,
    val fingerprint: String,
    val securityPatch: String
) {
    companion object {
        fun empty() = DeviceSnapshot(
            brand = "",
            manufacturer = "",
            model = "",
            device = "",
            android = "",
            sdk = Build.VERSION.SDK_INT,
            soc = "",
            abi = "",
            hardware = "",
            board = "",
            bootloaderState = "Tidak diketahui",
            verifiedBootState = "Tidak diketahui",
            buildId = "",
            fingerprint = "",
            securityPatch = ""
        )
    }
}

data class RootCheckResult(
    val title: String,
    val message: String,
    val hasRoot: Boolean,
    val checkedAt: String
) {
    companion object {
        fun notChecked() = RootCheckResult(
            title = "Belum diperiksa",
            message = "Tekan Periksa Root untuk menjalankan tes read-only.",
            hasRoot = false,
            checkedAt = ""
        )
    }
}

object DeviceDiagnostics {
    suspend fun readDeviceSnapshot(): DeviceSnapshot = withContext(Dispatchers.IO) {
        val flashLocked = readSystemProperty("ro.boot.flash.locked")
        val vbmetaDeviceState = readSystemProperty("ro.boot.vbmeta.device_state")
        val verifiedBoot = readSystemProperty("ro.boot.verifiedbootstate")

        val socManufacturer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MANUFACTURER.orEmpty().trim()
        } else {
            ""
        }
        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.orEmpty().trim()
        } else {
            ""
        }
        val soc = listOf(socManufacturer, socModel)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" ")
            .ifBlank { "Tidak disediakan oleh Android" }

        DeviceSnapshot(
            brand = Build.BRAND.orEmpty().cleanOrUnknown(),
            manufacturer = Build.MANUFACTURER.orEmpty().cleanOrUnknown(),
            model = Build.MODEL.orEmpty().cleanOrUnknown(),
            device = Build.DEVICE.orEmpty().cleanOrUnknown(),
            android = Build.VERSION.RELEASE.orEmpty().cleanOrUnknown(),
            sdk = Build.VERSION.SDK_INT,
            soc = soc,
            abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().cleanOrUnknown(),
            hardware = Build.HARDWARE.orEmpty().cleanOrUnknown(),
            board = Build.BOARD.orEmpty().cleanOrUnknown(),
            bootloaderState = interpretBootloaderState(flashLocked, vbmetaDeviceState),
            verifiedBootState = interpretVerifiedBootState(verifiedBoot),
            buildId = Build.ID.orEmpty().cleanOrUnknown(),
            fingerprint = Build.FINGERPRINT.orEmpty().cleanOrUnknown(),
            securityPatch = Build.VERSION.SECURITY_PATCH.orEmpty().cleanOrUnknown()
        )
    }

    /**
     * Runs only "id" through su. It does not change device state.
     * A timeout can mean the superuser approval dialog is still awaiting the user's response.
     */
    suspend fun checkRootAccess(): RootCheckResult = withContext(Dispatchers.IO) {
        val timestamp = timestampNow()
        var process: Process? = null
        try {
            process = ProcessBuilder("su", "-c", "id")
                .redirectErrorStream(true)
                .start()

            val completed = process.waitFor(15, TimeUnit.SECONDS)
            if (!completed) {
                process.destroyForcibly()
                return@withContext RootCheckResult(
                    title = "Pemeriksaan timeout",
                    message = "Perintah su belum selesai. Periksa apakah dialog izin superuser menunggu persetujuan.",
                    hasRoot = false,
                    checkedAt = timestamp
                )
            }

            val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
            val granted = isRootUid(process.exitValue(), output)
            if (granted) {
                RootCheckResult(
                    title = "Akses root terdeteksi",
                    message = "Perintah id mengembalikan uid=0. NovaRoot tidak mengubah sistem.",
                    hasRoot = true,
                    checkedAt = timestamp
                )
            } else {
                RootCheckResult(
                    title = "Root tidak terkonfirmasi",
                    message = output.take(180).ifBlank {
                        "su tidak memberi akses root atau tidak tersedia."
                    },
                    hasRoot = false,
                    checkedAt = timestamp
                )
            }
        } catch (_: IOException) {
            RootCheckResult(
                title = "Root tidak tersedia",
                message = "Perintah su tidak ditemukan atau tidak dapat dijalankan pada perangkat ini.",
                hasRoot = false,
                checkedAt = timestamp
            )
        } catch (error: SecurityException) {
            RootCheckResult(
                title = "Pemeriksaan dibatasi",
                message = error.message?.take(180) ?: "Sistem menolak menjalankan pemeriksaan.",
                hasRoot = false,
                checkedAt = timestamp
            )
        } catch (error: Exception) {
            RootCheckResult(
                title = "Pemeriksaan gagal",
                message = error.message?.take(180) ?: "Terjadi kesalahan saat memeriksa akses root.",
                hasRoot = false,
                checkedAt = timestamp
            )
        } finally {
            process?.destroy()
        }
    }

    fun timestampNow(): String =
        SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault()).format(Date())

    private fun readSystemProperty(name: String): String {
        var process: Process? = null
        return try {
            process = ProcessBuilder("/system/bin/getprop", name)
                .redirectErrorStream(true)
                .start()
            if (!process.waitFor(2, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                return ""
            }
            if (process.exitValue() == 0) {
                process.inputStream.bufferedReader().use { it.readText().trim() }
            } else {
                ""
            }
        } catch (_: Exception) {
            ""
        } finally {
            process?.destroy()
        }
    }
}

internal fun interpretBootloaderState(flashLocked: String, vbmetaDeviceState: String): String {
    return when (flashLocked.trim()) {
        "0" -> "Terbuka"
        "1" -> "Terkunci"
        else -> when (vbmetaDeviceState.trim().lowercase(Locale.ROOT)) {
            "unlocked" -> "Terbuka"
            "locked" -> "Terkunci"
            else -> "Tidak diketahui"
        }
    }
}

internal fun interpretVerifiedBootState(value: String): String = when (value.trim().lowercase(Locale.ROOT)) {
    "green" -> "Green • terverifikasi"
    "orange" -> "Orange • unlocked"
    "yellow" -> "Yellow • kunci khusus"
    "red" -> "Red • verifikasi gagal"
    else -> "Tidak diketahui"
}

internal fun isRootUid(exitCode: Int, output: String): Boolean {
    if (exitCode != 0) return false
    return Regex("""\buid=0(?:\(|\s|$)""").containsMatchIn(output)
}

private fun String.cleanOrUnknown(): String = trim().ifBlank { "Tidak diketahui" }
