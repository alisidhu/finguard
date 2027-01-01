package com.finguard.sdk.device

/**
 * One independent device integrity check, such as looking for a root binary, an emulator
 * fingerprint or an attached debugger.
 *
 * Each check is a small, single purpose class behind this interface, so a new detection is a
 * new [IntegrityCheck] rather than another branch inside a growing detector (open/closed).
 * [DeviceIntegrityAssessor] runs a list of them and aggregates their outcomes into a single
 * report.
 *
 * Implementations must not throw to signal a detection: return [IntegrityCheckOutcome.Failed]
 * instead. The assessor still guards against unexpected exceptions by failing closed, but a
 * check that models detections as failures keeps the reported [id] and detail meaningful.
 *
 * Usage:
 * ```kotlin
 * class SuBinaryCheck : IntegrityCheck {
 *     override val id = "root-su-binary"
 *     override fun inspect(): IntegrityCheckOutcome =
 *         if (suBinaryExists()) IntegrityCheckOutcome.Failed("su binary present")
 *         else IntegrityCheckOutcome.Passed
 * }
 * ```
 */
interface IntegrityCheck {
    /**
     * Stable identifier for this check, used to label its finding in the aggregated report,
     * for example "root-su-binary" or "emulator-build-fingerprint". It must be unique within
     * an assessor and must not contain secrets or user data.
     */
    val id: String

    /**
     * Inspects the relevant aspect of the device and reports whether it looks trustworthy.
     *
     * @return [IntegrityCheckOutcome.Passed] when nothing suspicious was found, otherwise
     *   [IntegrityCheckOutcome.Failed] describing the detection.
     */
    fun inspect(): IntegrityCheckOutcome
}
