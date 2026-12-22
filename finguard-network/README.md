# FinGuard Network Module

Purpose: hardened HTTP client with TLS enforcement and certificate pinning.

Threat mitigated: a man in the middle who presents a valid but attacker controlled
certificate (a user installed CA, a compromised public CA, or a corporate proxy) can read
and modify traffic unless the app pins the server's own key. Certificate pinning closes that
gap by trusting only a known set of public keys.

Install:
```kotlin
implementation("io.github.alisidhu.finguard:core:1.0.0")
implementation("io.github.alisidhu.finguard:network:1.0.0")
```

## Pinning policy

`PinningPolicy` is the validated configuration an app supplies before any pinning happens.
It is pure configuration with no network side effects, so it is cheap to build and test.

```kotlin
val policy =
    PinningPolicy.create(
        hosts =
            listOf(
                HostPins.of(
                    hostname = "api.bank.example",
                    base64Pins =
                        listOf(
                            "47DEQpj8HBSa+/TImW+5JCeuQeRkm5NMpJWZG3hSuFU=", // current key
                            "RJipDtKpvdbjun3xZl08F1QoAWr4ZTzjzjzjzjzjzjQ=", // backup key
                        ),
                ),
            ),
        expiresAtEpochMillis = System.currentTimeMillis() + 90L * 24 * 60 * 60 * 1000,
    )
```

The policy is validated up front and rejects, with a `PinningConfigException`:

- a pin that is not Base64 of exactly 32 bytes (a SHA-256 digest),
- a host with fewer than two distinct pins, so a **backup pin is mandatory** and rotating the
  server certificate to its backup key never locks users out,
- a policy with no hosts, or a policy that is already expired at creation time.

Callers check `policy.isExpired(nowEpochMillis)` before enforcing pins and stop pinning once a
policy has lapsed, rather than risk locking users out with stale pins.

## Applying pins to a client

`CertificatePinnerFactory` maps a validated `PinningPolicy` to an OkHttp `CertificatePinner`,
the only place FinGuard touches OkHttp's pinning types. Each host's pins are registered under
its name exactly as configured, so OkHttp wildcard patterns (`*.bank.example` for direct
subdomains, `**.bank.example` for any depth) are honoured.

```kotlin
val pinner = CertificatePinnerFactory.fromPolicy(policy)
val client = OkHttpClient.Builder().certificatePinner(pinner).build()
```

A request to a pinned host that presents a certificate outside the configured pins fails
closed with an `SSLPeerUnverifiedException`, so a man in the middle cannot complete the
connection. The factory only translates configuration; callers still check
`policy.isExpired(...)` before installing the pinner.

## How it works

```mermaid
sequenceDiagram
  participant App
  participant Net as finguard-network
  participant Server
  App->>Net: secureRequest(endpoint)
  Net->>Net: refuse http and TLS below 1.2
  Net->>Server: TLS handshake
  Server-->>Net: certificate chain
  Net->>Net: SHA-256 of public keys vs primary and backup pins
  alt pin matches and policy not expired
    Net->>Server: send request
    Server-->>App: response
  else no match
    Net-->>App: PinValidationException, connection closed
    Net->>Net: notify pin failure listener, no secrets in event
  end
```

A backup pin is mandatory, so rotating the server certificate never locks users out.

## Status

- `PinningPolicy`, `HostPins`, `CertificatePin`, and `CertificatePinnerFactory` (mapping a
  policy to an OkHttp `CertificatePinner`, including wildcard hosts): available (this release).
- TLS 1.2+ enforcement, cleartext blocking, and the `NetworkService` that calls
  `secureRequest`: in progress, tracked in the backlog.

Notes:
- Requires `finguard-core`.
- Controlled by the `networkDefense` feature flag.
