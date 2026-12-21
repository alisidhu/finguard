package com.finguard.sdk.network

/**
 * A certificate pinning policy: the trusted pins for each host plus an expiry after which
 * the policy must be refreshed.
 *
 * Build one with [create]. The policy is validated up front: it must cover at least one
 * host, every host must carry a mandatory backup pin (see [HostPins]), and it may not be
 * already expired at creation time.
 *
 * Expiry follows the same reasoning as HPKP: pins are a promise about the near future, so a
 * policy carries [expiresAtEpochMillis]. Callers check [isExpired] before enforcing pins and
 * stop pinning once a policy has lapsed, rather than risk locking users out with stale pins.
 *
 * Usage:
 * ```kotlin
 * val policy = PinningPolicy.create(
 *     hosts = listOf(HostPins.of("api.bank.example", listOf(primaryPin, backupPin))),
 *     expiresAtEpochMillis = System.currentTimeMillis() + 90L * 24 * 60 * 60 * 1000,
 * )
 * ```
 */
class PinningPolicy private constructor(
    private val hostsByName: Map<String, HostPins>,
    val expiresAtEpochMillis: Long,
) {
    /** The hosts this policy pins. */
    val pinnedHosts: Set<String>
        get() = hostsByName.keys

    /** Returns the pins configured for [hostname], or null when the host is not pinned. */
    fun pinsFor(hostname: String): HostPins? = hostsByName[hostname]

    /** True once [nowEpochMillis] is at or past [expiresAtEpochMillis]. */
    fun isExpired(nowEpochMillis: Long): Boolean = nowEpochMillis >= expiresAtEpochMillis

    companion object {
        /**
         * Builds a validated [PinningPolicy].
         *
         * @param hosts the pinned hosts; at least one is required.
         * @param expiresAtEpochMillis when the policy lapses, in milliseconds since the Unix epoch.
         * @param nowEpochMillis the current time, injected for testing; defaults to the system clock.
         * @throws PinningConfigException if no hosts are supplied, two hosts share a name, or the
         *   policy is already expired.
         */
        fun create(
            hosts: List<HostPins>,
            expiresAtEpochMillis: Long,
            nowEpochMillis: Long = System.currentTimeMillis(),
        ): PinningPolicy {
            if (hosts.isEmpty()) {
                throw PinningConfigException("A pinning policy must cover at least one host")
            }
            val hostsByName = LinkedHashMap<String, HostPins>(hosts.size)
            for (host in hosts) {
                if (hostsByName.put(host.hostname, host) != null) {
                    throw PinningConfigException("Duplicate pins supplied for host '${host.hostname}'")
                }
            }
            if (expiresAtEpochMillis <= nowEpochMillis) {
                throw PinningConfigException(
                    "Pinning policy expiry $expiresAtEpochMillis is not in the future (now $nowEpochMillis)",
                )
            }
            return PinningPolicy(hostsByName, expiresAtEpochMillis)
        }
    }
}
