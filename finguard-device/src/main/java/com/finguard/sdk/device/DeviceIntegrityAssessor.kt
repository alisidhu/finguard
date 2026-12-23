package com.finguard.sdk.device

import com.finguard.sdk.core.DeviceIntegrity

/**
 * Runs a set of independent [IntegrityCheck]s and aggregates their outcomes into one
 * [DeviceIntegrity] report.
 *
 * The device is reported as trusted only when every check passes. A single failing check
 * marks the device untrusted, and every failing check contributes one line to
 * [DeviceIntegrity.issues], labelled with its [IntegrityCheck.id], so a caller can explain
 * and a QA team can debug exactly why a device was rejected.
 *
 * Fail closed: if a check throws, the assessor treats it as a failure rather than letting the
 * exception escape or silently trusting the device. A detector that cannot complete is itself
 * a sign something is wrong, so the secure default is to distrust. Only the exception's type
 * is recorded, never its message, so a stray detail can never leak into a report or log.
 *
 * All checks always run; the assessor does not short circuit on the first failure, so the
 * report lists every problem found in one pass.
 *
 * The check list is the configuration: an integrating app installs only the detections it
 * wants by supplying them here, each with its own dependencies.
 *
 * Usage:
 * ```kotlin
 * val assessor = DeviceIntegrityAssessor(listOf(SuBinaryCheck(), EmulatorCheck()))
 * val integrity = assessor.assess()
 * if (!integrity.isTrusted) blockSensitiveAction(integrity.issues)
 * ```
 *
 * @throws IllegalArgumentException if two checks share an [IntegrityCheck.id] or an id is
 *   blank, because that would make a finding impossible to attribute to one check.
 */
class DeviceIntegrityAssessor(
    private val checks: List<IntegrityCheck>,
) {
    init {
        val seenIds = HashSet<String>(checks.size)
        for (check in checks) {
            require(check.id.isNotBlank()) { "An IntegrityCheck id must not be blank" }
            require(seenIds.add(check.id)) { "Duplicate IntegrityCheck id '${check.id}'" }
        }
    }

    /**
     * Runs every check and aggregates the outcomes.
     *
     * @return a [DeviceIntegrity] that is trusted only when no check failed, with one issue
     *   line per failing check in the order the checks were supplied.
     */
    fun assess(): DeviceIntegrity {
        val issues = mutableListOf<String>()
        for (check in checks) {
            val outcome = runCatchingClosed(check)
            if (outcome is IntegrityCheckOutcome.Failed) {
                issues += "${check.id}$ISSUE_SEPARATOR${outcome.detail}"
            }
        }
        return DeviceIntegrity(isTrusted = issues.isEmpty(), issues = issues)
    }

    /**
     * Invokes a check, converting any thrown exception into a [IntegrityCheckOutcome.Failed]
     * so one misbehaving check can never crash the assessment or trust the device by default.
     */
    @Suppress("TooGenericExceptionCaught")
    private fun runCatchingClosed(check: IntegrityCheck): IntegrityCheckOutcome =
        try {
            check.inspect()
        } catch (ex: Exception) {
            IntegrityCheckOutcome.Failed("check failed to run (${ex.javaClass.simpleName})")
        }

    private companion object {
        /** Separates a check id from its detail in an aggregated issue line. */
        private const val ISSUE_SEPARATOR = ": "
    }
}
