package com.finguard.sdk.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Behaviour and attack tests for [TestKeysBuildCheck].
 *
 * The check is fed the build tags as a plain string, exactly as an app passes `Build.TAGS`,
 * so the detection can be tested on the JVM without an Android build.
 */
class TestKeysBuildCheckTest {
    @Test
    fun `a release-keys build passes`() {
        assertEquals(IntegrityCheckOutcome.Passed, TestKeysBuildCheck("release-keys").inspect())
    }

    @Test
    fun `a test-keys build is detected`() {
        assertTrue(TestKeysBuildCheck("test-keys").inspect() is IntegrityCheckOutcome.Failed)
    }

    @Test
    fun `a test-keys tag among other tags is detected`() {
        assertTrue(TestKeysBuildCheck("release-keys,test-keys").inspect() is IntegrityCheckOutcome.Failed)
    }

    @Test
    fun `the detail names only the matched known tag and not the raw build tags`() {
        val outcome = TestKeysBuildCheck("dev-keys,test-keys,secret-internal-tag").inspect() as IntegrityCheckOutcome.Failed

        assertTrue(outcome.detail.contains("test-keys"))
        assertFalse(outcome.detail.contains("secret-internal-tag"))
    }

    @Test
    fun `blank build tags pass`() {
        assertEquals(IntegrityCheckOutcome.Passed, TestKeysBuildCheck("   ").inspect())
    }

    @Test
    fun `a dangerous tag supplied through config is detected`() {
        val config = RootDetectionConfig(dangerousBuildTags = listOf("dev-keys"))
        val check = TestKeysBuildCheck("dev-keys", config)

        assertTrue(check.inspect() is IntegrityCheckOutcome.Failed)
    }

    @Test
    fun `the check has a stable non blank id`() {
        assertEquals("root-test-keys-build", TestKeysBuildCheck("release-keys").id)
    }
}
