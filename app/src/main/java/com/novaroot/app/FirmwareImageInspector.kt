package com.novaroot.app

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

enum class FirmwarePartition(val displayName: String) {
    BOOT("boot"),
    INIT_BOOT("init_boot"),
    VENDOR_BOOT("vendor_boot"),
    RECOVERY("recovery"),
    UNKNOWN("Belum dikenali")
}

data class FirmwareInspection(
    val partition: FirmwarePartition,
    val formatName: String,
    val headerVersion: Int?,
    val accepted: Boolean,
    val message: String
)

/**
 * Conservative, read-only signature/header inspection.
 *
 * This does not prove the image belongs to the currently attached phone, its firmware
 * build, or its exact physical partition. Filename-based partition detection is only
 * a candidate hint and is checked against the magic/header where possible.
 */
object FirmwareImageInspector {
    private const val BOOT_HEADER_VERSION_OFFSET = 40
    private const val BOOT_V3_MIN_HEADER_SIZE = 1580
    private const val VENDOR_BOOT_VERSION_OFFSET = 8
    private const val VENDOR_BOOT_HEADER_SIZE_OFFSET = 2096
    private const val VENDOR_BOOT_V3_MIN_HEADER_SIZE = 2112
    private const val VENDOR_BOOT_V4_MIN_HEADER_SIZE = 2128
    private const val LEGACY_BOOT_V1_MIN_HEADER_SIZE = 1648
    private const val LEGACY_BOOT_V2_MIN_HEADER_SIZE = 1660
    private const val MAX_HEADER_SIZE = 64 * 1024

    private val bootMagic = "ANDROID!".toByteArray(Charsets.US_ASCII)
    private val vendorBootMagic = "VNDRBOOT".toByteArray(Charsets.US_ASCII)

    fun inspect(fileName: String, header: ByteArray, fileSize: Long): FirmwareInspection {
        val partition = detectPartitionCandidate(fileName)

        if (fileSize <= 0L) {
            return rejected(partition, "Ukuran file kosong atau tidak valid.")
        }
        if (header.size < 8) {
            return rejected(partition, "File terlalu kecil untuk memiliki header image Android.")
        }

        return when {
            header.startsWith(bootMagic) -> inspectBootImage(partition, header, fileSize)
            header.startsWith(vendorBootMagic) -> inspectVendorBootImage(partition, header, fileSize)
            header.startsWith(byteArrayOf(0x43, 0x72, 0x41, 0x55)) ->
                rejected(partition, "File dikenali sebagai paket OTA payload, bukan raw partition image.")
            header.startsWith(byteArrayOf(0x50, 0x4B, 0x03, 0x04)) ->
                rejected(partition, "File dikenali sebagai arsip ZIP. Ekstrak image partisi terlebih dahulu.")
            header.startsWith(byteArrayOf(0x04, 0x22, 0x4D, 0x18)) ->
                rejected(partition, "File tampak memakai kompresi LZ4. Dekompresi belum didukung.")
            header.startsWith(byteArrayOf(0x1F, 0x8B.toByte())) ->
                rejected(partition, "File tampak memakai kompresi GZIP. Dekompresi belum didukung.")
            else -> rejected(partition, "Magic header tidak dikenali sebagai Android boot atau vendor_boot image.")
        }
    }

    fun detectPartitionCandidate(fileName: String): FirmwarePartition {
        val normalized = fileName
            .substringAfterLast('/')
            .lowercase(Locale.ROOT)
            .replace(Regex("\\.(img|bin|lz4|gz|xz|br)$"), "")

        return when {
            Regex("(^|[._-])init[_-]?boot($|[._-])").containsMatchIn(normalized) ->
                FirmwarePartition.INIT_BOOT
            Regex("(^|[._-])vendor[_-]?boot($|[._-])").containsMatchIn(normalized) ->
                FirmwarePartition.VENDOR_BOOT
            Regex("(^|[._-])recovery($|[._-])").containsMatchIn(normalized) ->
                FirmwarePartition.RECOVERY
            Regex("(^|[._-])boot($|[._-])").containsMatchIn(normalized) ->
                FirmwarePartition.BOOT
            else -> FirmwarePartition.UNKNOWN
        }
    }

    private fun inspectBootImage(
        partition: FirmwarePartition,
        header: ByteArray,
        fileSize: Long
    ): FirmwareInspection {
        val version = readIntLe(header, BOOT_HEADER_VERSION_OFFSET)
            ?: return rejected(partition, "Header boot image terpotong sebelum nomor versinya.")

        if (version !in 0..4) {
            return rejected(partition, "Versi header boot image $version belum didukung untuk pemeriksaan.")
        }

        if (version <= 2) {
            val pageSize = readIntLe(header, 36)
                ?: return rejected(partition, "Header legacy tidak lengkap.")
            if (!isValidPageSize(pageSize)) {
                return rejected(partition, "Nilai page size pada header legacy tidak valid.")
            }

            val requiredHeaderSize = when (version) {
                1 -> LEGACY_BOOT_V1_MIN_HEADER_SIZE
                2 -> LEGACY_BOOT_V2_MIN_HEADER_SIZE
                else -> 44
            }
            if (header.size < requiredHeaderSize || fileSize < requiredHeaderSize) {
                return rejected(partition, "Header boot image legacy v$version terpotong.")
            }

            val kernelSize = readUInt32Le(header, 8)
                ?: return rejected(partition, "Ukuran kernel pada header legacy tidak tersedia.")
            val ramdiskSize = readUInt32Le(header, 16)
                ?: return rejected(partition, "Ukuran ramdisk pada header legacy tidak tersedia.")
            val secondSize = readUInt32Le(header, 24)
                ?: return rejected(partition, "Ukuran second stage pada header legacy tidak tersedia.")
            val recoveryDtboSize = if (version >= 1) {
                readUInt32Le(header, 1632)
                    ?: return rejected(partition, "Ukuran recovery DTBO pada header v1/v2 tidak tersedia.")
            } else {
                0L
            }
            val dtbSize = if (version >= 2) {
                readUInt32Le(header, 1648)
                    ?: return rejected(partition, "Ukuran DTB pada header v2 tidak tersedia.")
            } else {
                0L
            }
            val minimumSize = pageSize.toLong() +
                alignToPage(kernelSize, pageSize.toLong()) +
                alignToPage(ramdiskSize, pageSize.toLong()) +
                alignToPage(secondSize, pageSize.toLong()) +
                alignToPage(recoveryDtboSize, pageSize.toLong()) +
                alignToPage(dtbSize, pageSize.toLong())
            if (minimumSize > fileSize) {
                return rejected(partition, "Ukuran file lebih kecil daripada komponen minimum yang dinyatakan header boot image legacy.")
            }
        } else {
            val declaredHeaderSize = readIntLe(header, 20)
                ?: return rejected(partition, "Header boot image modern tidak lengkap.")
            if (declaredHeaderSize !in BOOT_V3_MIN_HEADER_SIZE..MAX_HEADER_SIZE ||
                declaredHeaderSize.toLong() > fileSize ||
                declaredHeaderSize > header.size
            ) {
                return rejected(partition, "Ukuran header boot image modern tidak masuk akal atau terpotong.")
            }

            val kernelSize = readUInt32Le(header, 8)
                ?: return rejected(partition, "Ukuran kernel pada header modern tidak tersedia.")
            val ramdiskSize = readUInt32Le(header, 12)
                ?: return rejected(partition, "Ukuran ramdisk pada header modern tidak tersedia.")
            val signatureSize = if (version == 4) {
                readUInt32Le(header, 1580)
                    ?: return rejected(partition, "Ukuran signature pada header v4 tidak tersedia.")
            } else {
                0L
            }
            val pageSize = 4096L
            val minimumSize = pageSize +
                alignToPage(kernelSize, pageSize) +
                alignToPage(ramdiskSize, pageSize) +
                alignToPage(signatureSize, pageSize)
            if (minimumSize > fileSize) {
                return rejected(partition, "Ukuran file lebih kecil daripada komponen minimum yang dinyatakan header boot image modern.")
            }
        }

        if (partition == FirmwarePartition.VENDOR_BOOT) {
            return rejected(
                partition,
                "Nama file menunjukkan vendor_boot, tetapi isinya memakai magic ANDROID! (boot image biasa)."
            )
        }
        if (partition == FirmwarePartition.INIT_BOOT && version < 4) {
            return rejected(
                partition,
                "Nama file menunjukkan init_boot, tetapi header yang terbaca bukan versi 4."
            )
        }

        val partitionMessage = if (partition == FirmwarePartition.UNKNOWN) {
            "Format Android boot image dikenali (header v$version), tetapi partisi tidak dapat ditentukan dari nama file. Asal image tetap harus diverifikasi."
        } else {
            "Format Android boot image dikenali (header v$version) dan cocok secara dasar dengan kandidat nama partisi ${partition.displayName}. Ini belum membuktikan kecocokan model atau build."
        }

        return FirmwareInspection(
            partition = partition,
            formatName = "Android boot image",
            headerVersion = version,
            accepted = true,
            message = partitionMessage
        )
    }

    private fun inspectVendorBootImage(
        partition: FirmwarePartition,
        header: ByteArray,
        fileSize: Long
    ): FirmwareInspection {
        val version = readIntLe(header, VENDOR_BOOT_VERSION_OFFSET)
            ?: return rejected(partition, "Header vendor_boot terpotong sebelum nomor versinya.")

        if (version !in 3..4) {
            return rejected(partition, "Versi vendor_boot $version tidak termasuk format v3/v4 yang didukung pemeriksa ini.")
        }

        val pageSize = readIntLe(header, 12)
            ?: return rejected(partition, "Page size pada header vendor_boot tidak tersedia.")
        if (!isValidPageSize(pageSize)) {
            return rejected(partition, "Page size pada header vendor_boot tidak valid.")
        }

        val minimumHeaderSize = if (version == 4) {
            VENDOR_BOOT_V4_MIN_HEADER_SIZE
        } else {
            VENDOR_BOOT_V3_MIN_HEADER_SIZE
        }
        val declaredHeaderSize = readIntLe(header, VENDOR_BOOT_HEADER_SIZE_OFFSET)
            ?: return rejected(partition, "Header vendor_boot tidak lengkap.")
        if (header.size < minimumHeaderSize ||
            declaredHeaderSize !in minimumHeaderSize..MAX_HEADER_SIZE ||
            declaredHeaderSize.toLong() > fileSize ||
            declaredHeaderSize > header.size
        ) {
            return rejected(partition, "Ukuran header vendor_boot tidak valid atau file terpotong.")
        }

        val vendorRamdiskSize = readUInt32Le(header, 24)
            ?: return rejected(partition, "Ukuran vendor ramdisk tidak tersedia.")
        val dtbSize = readUInt32Le(header, 2100)
            ?: return rejected(partition, "Ukuran DTB tidak tersedia.")
        val ramdiskTableSize = if (version == 4) {
            readUInt32Le(header, 2112)
                ?: return rejected(partition, "Ukuran vendor ramdisk table tidak tersedia.")
        } else {
            0L
        }
        val bootconfigSize = if (version == 4) {
            readUInt32Le(header, 2124)
                ?: return rejected(partition, "Ukuran bootconfig tidak tersedia.")
        } else {
            0L
        }
        val minimumSize = alignToPage(declaredHeaderSize.toLong(), pageSize.toLong()) +
            alignToPage(vendorRamdiskSize, pageSize.toLong()) +
            alignToPage(dtbSize, pageSize.toLong()) +
            alignToPage(ramdiskTableSize, pageSize.toLong()) +
            alignToPage(bootconfigSize, pageSize.toLong())
        if (minimumSize > fileSize) {
            return rejected(partition, "Ukuran file lebih kecil daripada komponen minimum yang dinyatakan header vendor_boot.")
        }

        if (partition != FirmwarePartition.VENDOR_BOOT && partition != FirmwarePartition.UNKNOWN) {
            return rejected(
                partition,
                "Magic file menunjukkan vendor_boot, tetapi nama file menunjukkan ${partition.displayName}."
            )
        }

        val message = if (partition == FirmwarePartition.UNKNOWN) {
            "Format vendor_boot dikenali (header v$version), tetapi nama file tidak mengidentifikasi partisinya."
        } else {
            "Format vendor_boot dikenali (header v$version). Kecocokan model/build belum diverifikasi."
        }

        return FirmwareInspection(
            partition = partition,
            formatName = "Android vendor_boot image",
            headerVersion = version,
            accepted = true,
            message = message
        )
    }

    private fun rejected(
        partition: FirmwarePartition,
        message: String
    ) = FirmwareInspection(
        partition = partition,
        formatName = "Tidak dikenali / tidak didukung",
        headerVersion = null,
        accepted = false,
        message = message
    )

    private fun readIntLe(bytes: ByteArray, offset: Int): Int? {
        if (offset < 0 || bytes.size < offset + 4) return null
        return ByteBuffer.wrap(bytes, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int
    }

    private fun readUInt32Le(bytes: ByteArray, offset: Int): Long? =
        readIntLe(bytes, offset)?.toLong()?.and(0xFFFF_FFFFL)

    private fun isValidPageSize(pageSize: Int): Boolean =
        pageSize in 2048..65536 && (pageSize and (pageSize - 1)) == 0

    private fun alignToPage(size: Long, pageSize: Long): Long {
        if (size <= 0L) return 0L
        val remainder = size % pageSize
        return if (remainder == 0L) size else size + (pageSize - remainder)
    }

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean {
        if (size < prefix.size) return false
        return prefix.indices.all { this[it] == prefix[it] }
    }
}
