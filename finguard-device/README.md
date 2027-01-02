# FinGuard Device Module

Purpose: assess device integrity by running a set of independent checks (root, emulator,
debugger, tampering, hooking) and aggregating them into a single, explainable verdict.

Threat mitigated: a compromised device (rooted, emulated, hooked or being debugged) can
bypass client side controls and tamper with a banking session. FinGuard surfaces those
signals so the app can step up verification or block a sensitive action, and lists exactly
which checks failed so the block can be explained and audited.

Install:

```kotlin
implementation("io.github.alisidhu.finguard:core:1.0.0")
implementation("io.github.alisidhu.finguard:device:1.0.0")
```

## Status

Available today:

- `IntegrityCheck`: the interface every detector implements.
- `IntegrityCheckOutcome`: `Passed`, or `Failed` with a non sensitive detail.
- `DeviceIntegrityAssessor`: runs a list of checks and aggregates them into a
  `DeviceIntegrity` report (trusted only when every check passes), failing closed if a check
  throws.
- `FileSystemProbe` and `RealFileSystemProbe`: a minimal, injectable view of the file system
  so file based checks can be tested without a rooted device.
- `RootDetectionConfig`: configurable `su` binary paths and dangerous build tags, each with a
  secure default, so no detection list is hard coded.
- `SuBinaryCheck`: flags a root `su` binary found on the device file system.
- `TestKeysBuildCheck`: flags a build signed with dangerous tags such as `test-keys`.

Roadmap (not yet implemented): emulator and debugger checks, APK signature verification,
native Frida/Xposed checks, and an `IntegrityPolicy` that chooses allow, warn or block per
build.

## Root detection

Root checks are ordinary `IntegrityCheck`s, so they slot straight into the assessor. Each one
is a small, single purpose class, and the lists they inspect are configuration, not constants.

```kotlin
val assessor = DeviceIntegrityAssessor(
    listOf(
        SuBinaryCheck(), // inspects the real file system with RootDetectionConfig defaults
        TestKeysBuildCheck(android.os.Build.TAGS.orEmpty()),
    ),
)

val integrity = assessor.assess()
if (!integrity.isTrusted) blockSensitiveAction(integrity.issues)
```

```mermaid
flowchart TB
  Cfg["RootDetectionConfig<br/>su paths + dangerous build tags,<br/>secure defaults"]
  Cfg --> Su["SuBinaryCheck"]
  Cfg --> Tk["TestKeysBuildCheck"]
  Probe["FileSystemProbe<br/>injectable, RealFileSystemProbe on device"] --> Su
  Tags["Build.TAGS supplied by the app"] --> Tk
  Su -->|"any su path present"| SuF["Failed: su binary present"]
  Su -->|"none present"| SuP["Passed"]
  Tk -->|"dangerous tag found"| TkF["Failed: names only the matched tag"]
  Tk -->|"none found"| TkP["Passed"]
  SuF --> Agg["DeviceIntegrityAssessor"]
  SuP --> Agg
  TkF --> Agg
  TkP --> Agg
  Agg --> V["DeviceIntegrity<br/>untrusted if any check failed"]
```

Detection lists live in `RootDetectionConfig`, never hard coded in the checks, so an app can
extend them. Findings stay non sensitive: `SuBinaryCheck` reports a fixed message and never
the matched path, and `TestKeysBuildCheck` names only a tag drawn from its configured list,
so nothing unexpected in `Build.TAGS` can reach a report or log.

## Usage

```kotlin
// Supply the checks you want; each is a small, single purpose IntegrityCheck.
val assessor = DeviceIntegrityAssessor(
    listOf(
        object : IntegrityCheck {
            override val id = "root-su-binary"
            override fun inspect(): IntegrityCheckOutcome =
                if (suBinaryExists()) IntegrityCheckOutcome.Failed("su binary present")
                else IntegrityCheckOutcome.Passed
        },
    ),
)

val integrity: DeviceIntegrity = assessor.assess()
if (!integrity.isTrusted) {
    // integrity.issues lists one line per failing check, e.g. "root-su-binary: su binary present"
    blockSensitiveAction(integrity.issues)
}
```

## How it works

```mermaid
flowchart TB
  Start["assess()"] --> Run["Run each installed IntegrityCheck"]
  Run --> C1["root check"]
  Run --> C2["emulator check"]
  Run --> C3["debugger check"]
  C1 --> O{"Outcome"}
  C2 --> O
  C3 --> O
  O -->|Passed| Agg["Aggregate"]
  O -->|Failed| Agg
  O -.->|"check throws"| Fail["Fail closed: treat as Failed,<br/>record only the exception type"]
  Fail --> Agg
  Agg --> V{"Any failing check?"}
  V -->|no| Trusted["DeviceIntegrity(isTrusted = true)"]
  V -->|yes| Untrusted["DeviceIntegrity(isTrusted = false,<br/>issues = one line per failing check)"]
```

The device is trusted only when every check passes; one failing check marks it untrusted and
contributes a labelled line to the report, so a verdict can always be explained. A check that
cannot complete is treated as a failure (fail closed), and only its exception type is
recorded so no stray detail leaks into a report or log.

Notes:

- Requires `finguard-core`.
- Depends only on `finguard-core`; no dependency on other feature modules.
