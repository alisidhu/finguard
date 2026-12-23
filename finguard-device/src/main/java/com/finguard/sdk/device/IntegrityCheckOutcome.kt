package com.finguard.sdk.device

/**
 * The result of running a single [IntegrityCheck].
 *
 * A check reports [Passed] when the inspected aspect of the device looks trustworthy, or
 * [Failed] with a human readable [Failed.detail] describing what was detected. The detail is
 * meant for a report or an audit log, so it must never contain secrets or user data.
 */
sealed class IntegrityCheckOutcome {
    /** The device passed this check: the inspected aspect looks trustworthy. */
    data object Passed : IntegrityCheckOutcome()

    /**
     * The device failed this check.
     *
     * @property detail a short, non sensitive description of what was detected, such as
     *   "su binary present". It is surfaced in [com.finguard.sdk.core.DeviceIntegrity.issues].
     */
    data class Failed(val detail: String) : IntegrityCheckOutcome()
}
