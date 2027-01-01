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

## Applying pins to OkHttp

`OkHttpCertificatePinnerFactory` turns a validated `PinningPolicy` into an OkHttp
`CertificatePinner` with no extra configuration. Each host's pins are added under that host's
name, including wildcard patterns such as `*.bank.example` (matched against one subdomain level
by OkHttp).

```kotlin
val pinner = OkHttpCertificatePinnerFactory.create(policy)
val client =
    OkHttpClient.Builder()
        .certificatePinner(pinner)
        .build()
```

Expiry is not encoded in the `CertificatePinner` because OkHttp has no notion of it; check
`policy.isExpired(nowEpochMillis)` and rebuild the client without the pinner once the policy
has lapsed.

## Transport security: TLS floor and no cleartext

Pinning only helps once a connection is encrypted, so the module also refuses weak transports.

`TlsConfig` sets the lowest TLS version FinGuard will negotiate. The floor is TLS 1.2 by
default and cannot be lowered: TLS 1.1, TLS 1.0 and SSL 3.0 are refused at construction with a
`TlsConfigException`. `connectionSpec()` turns the floor into an OkHttp `ConnectionSpec`.

```kotlin
val spec = TlsConfig().connectionSpec() // offers TLS 1.2 and 1.3 only
val client = OkHttpClient.Builder().connectionSpecs(listOf(spec)).build()
```

`CleartextGuard` refuses http URLs outright, so a request can never leave the device
unencrypted even if an endpoint is misconfigured or an https URL is rewritten to http:

```kotlin
CleartextGuard.requireEncrypted(request.url) // throws CleartextBlockedException on http
```

The refusal names only the host, never the path or query, so a blocked request cannot leak a
token into a log.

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

- `PinningPolicy`, `HostPins`, `CertificatePin`: available.
- `OkHttpCertificatePinnerFactory` (maps a `PinningPolicy` to an OkHttp `CertificatePinner`):
  available.
- `TlsConfig` (TLS 1.2+ floor) and `CleartextGuard` (blocks http): available (this release).
- The `NetworkService` that calls `secureRequest`: in progress, tracked in the backlog.

Notes:
- Requires `finguard-core`.
- Controlled by the `networkDefense` feature flag.
