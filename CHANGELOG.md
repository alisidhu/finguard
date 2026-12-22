# Changelog

All notable changes to FinGuard are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project aims to follow [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- `finguard-network`: `CertificatePinnerFactory` maps a validated `PinningPolicy` to an
  OkHttp `CertificatePinner`, pinning each host to its configured pins and honouring OkHttp
  wildcard host patterns. A pinned host that presents an unpinned certificate fails closed.
