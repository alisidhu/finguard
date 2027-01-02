package com.finguard.sdk.device

import java.io.File

/**
 * The production [FileSystemProbe], backed by [java.io.File].
 *
 * This is the default probe an app gets when it constructs a file based check without
 * supplying its own, so on a device the check inspects the real file system. It is a thin
 * adapter with no logic of its own; the detection logic and its tests live in the checks that
 * depend on [FileSystemProbe].
 */
class RealFileSystemProbe : FileSystemProbe {
    /**
     * @return true when a file or directory exists at [path] on the device file system.
     */
    override fun exists(path: String): Boolean = File(path).exists()
}
