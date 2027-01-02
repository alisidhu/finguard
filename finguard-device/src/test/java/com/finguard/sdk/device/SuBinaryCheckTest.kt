package com.finguard.sdk.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Behaviour and attack tests for [SuBinaryCheck].
 *
 * [FakeFileSystemProbe] stands in for a real device's file system so the detection logic can
 * be tested without root, by declaring exactly which paths are reported as present.
 */
class SuBinaryCheckTest {
    private class FakeFileSystemProbe(private val presentPaths: Set<String>) : FileSystemProbe {
        override fun exists(path: String): Boolean = path in presentPaths
    }

    @Test
    fun `a device with no su binary passes`() {
        val check = SuBinaryCheck(FakeFileSystemProbe(emptySet()))

        assertEquals(IntegrityCheckOutcome.Passed, check.inspect())
    }

    @Test
    fun `an su binary on a default path is detected`() {
        val check = SuBinaryCheck(FakeFileSystemProbe(setOf("/system/bin/su")))

        val outcome = check.inspect()

        assertTrue(outcome is IntegrityCheckOutcome.Failed)
    }

    @Test
    fun `any one configured su path being present fails the check`() {
        val config = RootDetectionConfig(suBinaryPaths = listOf("/a/su", "/b/su", "/c/su"))
        val check = SuBinaryCheck(FakeFileSystemProbe(setOf("/c/su")), config)

        assertTrue(check.inspect() is IntegrityCheckOutcome.Failed)
    }

    @Test
    fun `the detection detail names no file system path`() {
        val check = SuBinaryCheck(FakeFileSystemProbe(setOf("/system/xbin/su")))

        val outcome = check.inspect() as IntegrityCheckOutcome.Failed

        assertFalse(outcome.detail.contains("/"))
    }

    @Test
    fun `an empty su path configuration detects nothing`() {
        val config = RootDetectionConfig(suBinaryPaths = emptyList())
        val check = SuBinaryCheck(FakeFileSystemProbe(setOf("/system/bin/su")), config)

        assertEquals(IntegrityCheckOutcome.Passed, check.inspect())
    }

    @Test
    fun `the check has a stable non blank id`() {
        assertEquals("root-su-binary", SuBinaryCheck(FakeFileSystemProbe(emptySet())).id)
    }

    @Test
    fun `root checks plug into the DeviceIntegrityAssessor`() {
        val assessor =
            DeviceIntegrityAssessor(
                listOf(
                    SuBinaryCheck(FakeFileSystemProbe(setOf("/sbin/su"))),
                    TestKeysBuildCheck("test-keys"),
                ),
            )

        val integrity = assessor.assess()

        assertFalse(integrity.isTrusted)
        assertEquals(2, integrity.issues.size)
        assertTrue(integrity.issues.any { it.startsWith("root-su-binary: ") })
        assertTrue(integrity.issues.any { it.startsWith("root-test-keys-build: ") })
    }
}
