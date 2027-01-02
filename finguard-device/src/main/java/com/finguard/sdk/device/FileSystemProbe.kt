package com.finguard.sdk.device

/**
 * A minimal, injectable view of the device file system: the only question a file based
 * [IntegrityCheck] needs to ask is whether a path is present.
 *
 * Keeping the probe this small (interface segregation) lets a check depend on an abstraction
 * rather than on [java.io.File] directly (dependency inversion), so detection logic can be
 * tested with an in memory fake and no rooted device or real files.
 *
 * Usage:
 * ```kotlin
 * val check = SuBinaryCheck(RealFileSystemProbe())
 * ```
 */
interface FileSystemProbe {
    /**
     * Reports whether something exists at [path].
     *
     * @param path an absolute file system path, such as "/system/bin/su".
     * @return true when a file or directory exists at [path], false otherwise.
     */
    fun exists(path: String): Boolean
}
