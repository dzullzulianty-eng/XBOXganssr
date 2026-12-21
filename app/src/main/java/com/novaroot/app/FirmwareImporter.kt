package com.novaroot.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID

data class FirmwareImportResult(
    val sourceName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256: String,
    val inspection: FirmwareInspection,
    val storedPrivately: Boolean,
    val privateCopyName: String?
)

object FirmwareImporter {
    const val MAX_IMAGE_SIZE_BYTES = 1024L * 1024L * 1024L
    private const val MIN_FREE_SPACE_RESERVE_BYTES = 48L * 1024L * 1024L
    private const val BUFFER_SIZE = 64 * 1024
    private const val HEADER_SAMPLE_SIZE = 4096

    suspend fun importImage(context: Context, uri: Uri): FirmwareImportResult =
        withContext(Dispatchers.IO) {
            val metadata = readMetadata(context, uri)
            if (metadata.sizeBytes > MAX_IMAGE_SIZE_BYTES) {
                throw IOException("File melebihi batas 1 GiB untuk tahap pemeriksaan ini.")
            }

            val folder = File(context.filesDir, "firmware-imports")
            if (!folder.exists() && !folder.mkdirs()) {
                throw IOException("Penyimpanan privat NovaRoot tidak dapat disiapkan.")
            }
            if (!folder.isDirectory) {
                throw IOException("Lokasi penyimpanan firmware bukan direktori.")
            }

            val available = folder.usableSpace
            if (metadata.sizeBytes > 0L &&
                metadata.sizeBytes > available - MIN_FREE_SPACE_RESERVE_BYTES
            ) {
                throw IOException("Ruang kosong tidak cukup. NovaRoot menyisakan minimal 48 MiB untuk keamanan sistem.")
            }
            if (metadata.sizeBytes <= 0L && available < MIN_FREE_SPACE_RESERVE_BYTES + 1L) {
                throw IOException("Ruang kosong tidak cukup untuk mengimpor file yang ukurannya belum diketahui.")
            }

            val temporary = File.createTempFile("nova_fw_", ".part", folder)
            try {
                val digest = MessageDigest.getInstance("SHA-256")
                val header = ByteArray(HEADER_SAMPLE_SIZE)
                var headerCount = 0
                var totalBytes = 0L

                val input = context.contentResolver.openInputStream(uri)
                    ?: throw IOException("Android tidak dapat membuka file yang dipilih.")

                input.use { source ->
                    FileOutputStream(temporary).use { destination ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            val count = source.read(buffer)
                            if (count < 0) break
                            if (count == 0) continue

                            if (totalBytes > MAX_IMAGE_SIZE_BYTES - count) {
                                throw IOException("File melewati batas 1 GiB saat dibaca.")
                            }
                            totalBytes += count.toLong()

                            if (headerCount < header.size) {
                                val copyCount = minOf(count, header.size - headerCount)
                                System.arraycopy(buffer, 0, header, headerCount, copyCount)
                                headerCount += copyCount
                            }

                            digest.update(buffer, 0, count)
                            destination.write(buffer, 0, count)

                            if (totalBytes % (16L * 1024L * 1024L) < count &&
                                folder.usableSpace < MIN_FREE_SPACE_RESERVE_BYTES
                            ) {
                                throw IOException("Impor dihentikan agar ruang kosong internal minimal 48 MiB tetap tersedia.")
                            }
                        }
                        destination.fd.sync()
                    }
                }

                if (totalBytes == 0L) {
                    throw IOException("File kosong.")
                }

                val sha256 = digest.digest().toHexString()
                val inspection = FirmwareImageInspector.inspect(
                    fileName = metadata.displayName,
                    header = header.copyOf(headerCount),
                    fileSize = totalBytes
                )

                if (!inspection.accepted) {
                    return@withContext FirmwareImportResult(
                        sourceName = metadata.displayName,
                        mimeType = metadata.mimeType,
                        sizeBytes = totalBytes,
                        sha256 = sha256,
                        inspection = inspection,
                        storedPrivately = false,
                        privateCopyName = null
                    )
                }

                val safeName = sanitizeFileName(metadata.displayName)
                val privateName = "${UUID.randomUUID().toString().take(8)}_$safeName"
                val finalFile = File(folder, privateName)
                if (!temporary.renameTo(finalFile)) {
                    throw IOException("Image valid, tetapi salinan privat tidak dapat disimpan.")
                }

                FirmwareImportResult(
                    sourceName = metadata.displayName,
                    mimeType = metadata.mimeType,
                    sizeBytes = totalBytes,
                    sha256 = sha256,
                    inspection = inspection,
                    storedPrivately = true,
                    privateCopyName = privateName
                )
            } finally {
                if (temporary.exists()) temporary.delete()
            }
        }

    private fun readMetadata(context: Context, uri: Uri): SourceMetadata {
        var displayName = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null }
            ?: "firmware_image"
        var sizeBytes = -1L

        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) cursor.getString(nameIndex)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) sizeBytes = cursor.getLong(sizeIndex)
            }
        }

        return SourceMetadata(
            displayName = displayName,
            sizeBytes = sizeBytes,
            mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
        )
    }

    private fun sanitizeFileName(value: String): String {
        val cleaned = value
            .substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.', '_')
            .take(80)
        return cleaned.ifBlank { "firmware_image.img" }
    }

    private fun ByteArray.toHexString(): String = joinToString("") {
        (it.toInt() and 0xFF).toString(16).padStart(2, '0')
    }

    private data class SourceMetadata(
        val displayName: String,
        val sizeBytes: Long,
        val mimeType: String
    )
}
