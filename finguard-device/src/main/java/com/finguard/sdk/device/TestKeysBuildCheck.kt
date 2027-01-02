package com.finguard.sdk.device

/**
 * An [IntegrityCheck] that flags a build signed with dangerous (non production) build tags.
 *
 * Android exposes the signing tags of the running system image as `Build.TAGS`. A production
 * image is signed with a vendor release key and reports `release-keys`; an image reporting
 * `test-keys` was signed with the public AOSP test keys, which typically means a custom ROM
 * or an engineering build where the usual platform protections cannot be relied on.
 *
 * The tags are passed in as a plain string (the app supplies `Build.TAGS`) rather than read
 * from the Android framework here, so the check depends on no platform class and can be
 * tested on the JVM. The tags to treat as dangerous come from
 * [RootDetectionConfig.dangerousBuildTags].
 *
 * The reported detail names only the matched dangerous tag, which is drawn from the
 * configured list rather than from the supplied tags, so no unexpected content in `Build.TAGS`
 * can ever reach a report or log.
 *
 * Usage:
 * ```kotlin
 * val check = TestKeysBuildCheck(android.os.Build.TAGS.orEmpty())
 * ```
 *
 * @param buildTags the device's build tags, as reported by `Build.TAGS`.
 * @param config the tags to treat as dangerous; defaults to [RootDetectionConfig] defaults.
 */
class TestKeysBuildCheck(
    private val buildTags: String,
    private val config: RootDetectionConfig = RootDetectionConfig(),
) : IntegrityCheck {
    override val id: String = "root-test-keys-build"

    /**
     * @return [IntegrityCheckOutcome.Failed] naming the first configured dangerous tag found
     *   in [buildTags], otherwise [IntegrityCheckOutcome.Passed].
     */
    override fun inspect(): IntegrityCheckOutcome {
        val matchedTag = config.dangerousBuildTags.firstOrNull(buildTags::contains)
        return if (matchedTag != null) {
            IntegrityCheckOutcome.Failed("build signed with dangerous tag: $matchedTag")
        } else {
            IntegrityCheckOutcome.Passed
        }
    }
}
