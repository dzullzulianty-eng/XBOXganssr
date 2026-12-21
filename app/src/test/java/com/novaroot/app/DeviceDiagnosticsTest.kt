package com.novaroot.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceDiagnosticsTest {
    @Test
    fun bootloaderUsesFlashLockedWhenAvailable() {
        assertEquals("Terbuka", interpretBootloaderState("0", "locked"))
        assertEquals("Terkunci", interpretBootloaderState("1", "unlocked"))
    }

    @Test
    fun bootloaderFallsBackToVbmetaState() {
        assertEquals("Terbuka", interpretBootloaderState("", "unlocked"))
        assertEquals("Terkunci", interpretBootloaderState("", "locked"))
        assertEquals("Tidak diketahui", interpretBootloaderState("", ""))
    }

    @Test
    fun verifiedBootValuesAreMappedWithoutGuessingUnknownState() {
        assertTrue(interpretVerifiedBootState("green").startsWith("Green"))
        assertTrue(interpretVerifiedBootState("orange").startsWith("Orange"))
        assertTrue(interpretVerifiedBootState("yellow").startsWith("Yellow"))
        assertTrue(interpretVerifiedBootState("red").startsWith("Red"))
        assertEquals("Tidak diketahui", interpretVerifiedBootState(""))
    }

    @Test
    fun rootDetectionRequiresUidZeroAndSuccessfulExit() {
        assertTrue(isRootUid(0, "uid=0(root) gid=0(root)"))
        assertFalse(isRootUid(1, "uid=0(root)"))
        assertFalse(isRootUid(0, "uid=1000(u0_a123)"))
        assertFalse(isRootUid(0, "no uid output"))
    }
}
