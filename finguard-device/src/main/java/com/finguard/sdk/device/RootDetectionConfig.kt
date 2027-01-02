package com.finguard.sdk.device

/**
 * Configuration for the root related integrity checks ([SuBinaryCheck], [TestKeysBuildCheck]).
 *
 * Everything an integrating app might reasonably tune lives here, with a secure default, so
 * the checks hold no hard coded detection lists. The defaults detect the common cases out of
 * the box; an app can extend them (for example to match a vendor specific root manager) by
 * supplying its own lists, but it should add to the defaults rather than shrink below them.
 *
 * @property suBinaryPaths absolute paths that a check treats as evidence of a root `su`
 *   binary. Defaults to [DEFAULT_SU_BINARY_PATHS], the locations root tools commonly install.
 * @property dangerousBuildTags build tags that indicate a non production, potentially
 *   untrustworthy build. Defaults to [DEFAULT_DANGEROUS_BUILD_TAGS]; `test-keys` means the
 *   system image was signed with public AOSP test keys rather than a vendor release key.
 */
data class RootDetectionConfig(
    val suBinaryPaths: List<String> = DEFAULT_SU_BINARY_PATHS,
    val dangerousBuildTags: List<String> = DEFAULT_DANGEROUS_BUILD_TAGS,
) {
    companion object {
        /** Locations a root `su` binary is commonly installed to across devices and root tools. */
        val DEFAULT_SU_BINARY_PATHS: List<String> =
            listOf(
                "/system/bin/su",
                "/system/xbin/su",
                "/system/sbin/su",
                "/sbin/su",
                "/su/bin/su",
                "/vendor/bin/su",
                "/system/bin/.ext/.su",
                "/system/usr/we-need-root/su-backup",
                "/system/xbin/daemonsu",
                "/data/local/su",
                "/data/local/bin/su",
                "/data/local/xbin/su",
                "/cache/su",
            )

        /** Build tags that mark a build as non production, and so not to be trusted. */
        val DEFAULT_DANGEROUS_BUILD_TAGS: List<String> = listOf("test-keys")
    }
}
