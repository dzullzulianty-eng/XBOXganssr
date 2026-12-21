package com.novaroot.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class FirmwareImageInspectorTest {
    @Test
    fun recognizesBootImageVersionThree() {
        val header = androidBootHeader(version = 3)
        val result = FirmwareImageInspector.inspect("boot.img", header, 4096L)
        assertTrue(result.accepted)
        assertEquals(FirmwarePartition.BOOT, result.partition)
        assertEquals(3, result.headerVersion)
    }

    @Test
    fun recognizesLegacyBootHeaderWhenPageSizeIsValid() {
        val header = androidBootHeader(version = 0)
        putInt(header, 36, 2048)
        val result = FirmwareImageInspector.inspect("recovery.img", header, 4096L)
        assertTrue(result.accepted)
        assertEquals(FirmwarePartition.RECOVERY, result.partition)
        assertEquals(0, result.headerVersion)
    }

    @Test
    fun initBootRequiresVersionFour() {
        val older = FirmwareImageInspector.inspect("init_boot.img", androidBootHeader(3), 4096L)
        val current = FirmwareImageInspector.inspect("init_boot.img", androidBootHeader(4), 4096L)
        assertFalse(older.accepted)
        assertTrue(current.accepted)
    }

    @Test
    fun legacyBootV1RejectsTruncatedRecoveryDtbo() {
        val header = androidBootHeader(version = 1)
        putInt(header, 1632, 8192)
        val result = FirmwareImageInspector.inspect("recovery.img", header, 4096L)
        assertFalse(result.accepted)
    }

    @Test
    fun rejectsBootImageWhoseDeclaredKernelDoesNotFitFile() {
        val header = androidBootHeader(version = 3)
        putInt(header, 8, 8192)
        val result = FirmwareImageInspector.inspect("boot.img", header, 4096L)
        assertFalse(result.accepted)
    }

    @Test
    fun vendorBootVersionThreeIsRecognized() {
        val header = vendorBootHeader(version = 3)
        val result = FirmwareImageInspector.inspect("vendor_boot.img", header, 8192L)
        assertTrue(result.accepted)
        assertEquals(3, result.headerVersion)
    }

    @Test
    fun vendorBootRequiresVendorMagicAndSupportedHeader() {
        val header = vendorBootHeader(version = 4)
        val result = FirmwareImageInspector.inspect("vendor_boot.img", header, 8192L)
        assertTrue(result.accepted)
        assertEquals(FirmwarePartition.VENDOR_BOOT, result.partition)
        assertEquals(4, result.headerVersion)

        val mismatch = FirmwareImageInspector.inspect("vendor_boot.img", androidBootHeader(4), 4096L)
        assertFalse(mismatch.accepted)
    }

    @Test
    fun rejectsCompressedArchiveAndUnknownData() {
        val zip = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
        val payload = byteArrayOf(0x43, 0x72, 0x41, 0x55)
        val unknown = byteArrayOf(0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07)
        assertFalse(FirmwareImageInspector.inspect("boot.zip", zip, 100).accepted)
        assertFalse(FirmwareImageInspector.inspect("payload.bin", payload, 100).accepted)
        assertFalse(FirmwareImageInspector.inspect("boot.img", unknown, 100).accepted)
    }

    @Test
    fun partitionDetectionChecksSpecificNamesBeforeBoot() {
        assertEquals(FirmwarePartition.INIT_BOOT, FirmwareImageInspector.detectPartitionCandidate("init_boot.img"))
        assertEquals(FirmwarePartition.VENDOR_BOOT, FirmwareImageInspector.detectPartitionCandidate("vendor_boot.img"))
        assertEquals(FirmwarePartition.RECOVERY, FirmwareImageInspector.detectPartitionCandidate("recovery_a.img"))
        assertEquals(FirmwarePartition.BOOT, FirmwareImageInspector.detectPartitionCandidate("boot_b.img"))
        assertEquals(FirmwarePartition.UNKNOWN, FirmwareImageInspector.detectPartitionCandidate("vbmeta.img"))
    }

    private fun androidBootHeader(version: Int): ByteArray {
        val bytes = ByteArray(4096)
        "ANDROID!".toByteArray(Charsets.US_ASCII).copyInto(bytes, 0)
        if (version <= 2) {
            putInt(bytes, 36, 2048)
        } else {
            putInt(bytes, 20, 1580)
        }
        putInt(bytes, 40, version)
        if (version == 4) putInt(bytes, 1580, 0)
        return bytes
    }

    private fun vendorBootHeader(version: Int): ByteArray {
        val bytes = ByteArray(4096)
        "VNDRBOOT".toByteArray(Charsets.US_ASCII).copyInto(bytes, 0)
        putInt(bytes, 8, version)
        putInt(bytes, 12, 4096)
        putInt(bytes, 2096, if (version == 4) 2128 else 2112)
        return bytes
    }

    private fun putInt(bytes: ByteArray, offset: Int, value: Int) {
        ByteBuffer.wrap(bytes, offset, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(value)
    }
}
