package com.finguard.sdk.device

/**
 * An [IntegrityCheck] that looks for a root `su` binary on the device file system.
 *
 * The presence of an `su` binary is one of the clearest signals that a device is rooted and
 * that client side controls can be bypassed. The paths to inspect come from
 * [RootDetectionConfig.suBinaryPaths], and the file system is reached through an injected
 * [FileSystemProbe] so the detection can be tested without a rooted device.
 *
 * The reported detail is deliberately the fixed string "su binary present": it never includes
 * the matched path, so the finding can be logged and audited without revealing file system
 * layout (see [IntegrityCheckOutcome.Failed]).
 *
 * Usage:
 * ```kotlin
 * val check = SuBinaryCheck() // inspects the real file system with default paths
 * ```
 *
 * @param fileSystem how the check reaches the file system; defaults to [RealFileSystemProbe].
 * @param config the paths to inspect; defaults to [RootDetectionConfig] with secure defaults.
 */
class SuBinaryCheck(
    private val fileSystem: FileSystemProbe = RealFileSystemProbe(),
    private val config: RootDetectionConfig = RootDetectionConfig(),
) : IntegrityCheck {
    override val id: String = "root-su-binary"

    /**
     * @return [IntegrityCheckOutcome.Failed] when any configured `su` path is present,
     *   otherwise [IntegrityCheckOutcome.Passed].
     */
    override fun inspect(): IntegrityCheckOutcome =
        if (config.suBinaryPaths.any(fileSystem::exists)) {
            IntegrityCheckOutcome.Failed("su binary present")
        } else {
            IntegrityCheckOutcome.Passed
        }
}
