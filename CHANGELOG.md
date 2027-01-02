# Changelog

All notable changes to FinGuard are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- `finguard-device`: root detection checks. `SuBinaryCheck` flags a root `su` binary found on
  the device file system through an injectable `FileSystemProbe` (`RealFileSystemProbe` on a
  device), and `TestKeysBuildCheck` flags a build signed with dangerous tags such as
  `test-keys`. Both read their detection lists from `RootDetectionConfig`, which carries the
  well known `su` paths and dangerous tags as secure defaults. Findings never leak the matched
  path or the raw `Build.TAGS`.
- `finguard-device`: `IntegrityCheck` interface and `IntegrityCheckOutcome` for single
  purpose device integrity detectors, and `DeviceIntegrityAssessor` which runs a set of
  checks and aggregates them into a `DeviceIntegrity` report. The device is trusted only
  when every check passes, each failing check contributes one labelled issue line, and a
  check that throws fails closed without leaking its exception message.
- `finguard-network`: `OkHttpCertificatePinnerFactory` maps a validated `PinningPolicy` to an
  OkHttp `CertificatePinner`, applying each host's SHA-256 pins (wildcard hosts included).
- `finguard-network`: `TlsConfig` enforces a TLS 1.2+ floor (TLS 1.1, 1.0 and SSL 3.0 refused)
  and builds an OkHttp `ConnectionSpec`, and `CleartextGuard` refuses http URLs with a
  `CleartextBlockedException` that names only the host.
