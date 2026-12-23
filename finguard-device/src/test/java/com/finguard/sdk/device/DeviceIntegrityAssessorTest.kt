package com.finguard.sdk.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Behaviour and attack tests for [DeviceIntegrityAssessor].
 *
 * The fakes below stand in for real detectors so the aggregation logic can be tested without
 * a device: [PassingCheck] always passes, [FailingCheck] always reports a detection, and
 * [ThrowingCheck] blows up to exercise the fail closed path.
 */
class DeviceIntegrityAssessorTest {
    private class PassingCheck(override val id: String) : IntegrityCheck {
        override fun inspect(): IntegrityCheckOutcome = IntegrityCheckOutcome.Passed
    }

    private class FailingCheck(override val id: String, private val detail: String) : IntegrityCheck {
        override fun inspect(): IntegrityCheckOutcome = IntegrityCheckOutcome.Failed(detail)
    }

    private class ThrowingCheck(override val id: String, private val error: RuntimeException) : IntegrityCheck {
        override fun inspect(): IntegrityCheckOutcome = throw error
    }

    @Test
    fun `no checks means the device is trusted with no issues`() {
        val integrity = DeviceIntegrityAssessor(emptyList()).assess()

        assertTrue(integrity.isTrusted)
        assertTrue(integrity.issues.isEmpty())
    }

    @Test
    fun `a device is trusted when every check passes`() {
        val assessor =
            DeviceIntegrityAssessor(
                listOf(PassingCheck("root"), PassingCheck("emulator"), PassingCheck("debugger")),
            )

        val integrity = assessor.assess()

        assertTrue(integrity.isTrusted)
        assertTrue(integrity.issues.isEmpty())
    }

    @Test
    fun `a single failing check marks the device untrusted`() {
        val assessor =
            DeviceIntegrityAssessor(
                listOf(PassingCheck("emulator"), FailingCheck("root", "su binary present")),
            )

        val integrity = assessor.assess()

        assertFalse(integrity.isTrusted)
        assertEquals(listOf("root: su binary present"), integrity.issues)
    }

    @Test
    fun `every failing check contributes one issue in the order supplied`() {
        val assessor =
            DeviceIntegrityAssessor(
                listOf(
                    FailingCheck("root", "su binary present"),
                    PassingCheck("emulator"),
                    FailingCheck("debugger", "debugger attached"),
                ),
            )

        val integrity = assessor.assess()

        assertFalse(integrity.isTrusted)
        assertEquals(
            listOf("root: su binary present", "debugger: debugger attached"),
            integrity.issues,
        )
    }

    @Test
    fun `a check that throws fails closed instead of crashing the assessment`() {
        val assessor =
            DeviceIntegrityAssessor(
                listOf(
                    PassingCheck("emulator"),
                    ThrowingCheck("root", IllegalStateException("boom")),
                ),
            )

        val integrity = assessor.assess()

        assertFalse(integrity.isTrusted)
        assertEquals(1, integrity.issues.size)
        assertTrue(integrity.issues.single().startsWith("root: "))
    }

    @Test
    fun `a thrown exception message is never leaked into the report`() {
        val secret = "token=super-secret-value"
        val assessor = DeviceIntegrityAssessor(listOf(ThrowingCheck("root", RuntimeException(secret))))

        val integrity = assessor.assess()

        assertFalse(integrity.issues.single().contains(secret))
    }

    @Test
    fun `duplicate check ids are rejected at construction`() {
        assertThrows(IllegalArgumentException::class.java) {
            DeviceIntegrityAssessor(listOf(PassingCheck("root"), FailingCheck("root", "x")))
        }
    }

    @Test
    fun `a blank check id is rejected at construction`() {
        assertThrows(IllegalArgumentException::class.java) {
            DeviceIntegrityAssessor(listOf(PassingCheck("   ")))
        }
    }
}
