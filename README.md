# FinGuard SDK

Enterprise-grade Android security SDK for fintech and banking applications.

[![](https://jitpack.io/v/alisidhu/finguard.svg)](https://jitpack.io/#alisidhu/finguard)

---

## Why FinGuard?

FinGuard is designed to help Android developers build secure, production-ready financial applications using modern Android security standards.

---

## Core Features

- AES-GCM encryption
- Android Keystore integration
- Biometric authentication
- SSL certificate pinning
- Root and emulator detection
- Secure preference storage
- Token lifecycle management
- Encrypted application logging

## Modular install

Pick only the modules you need:

```kotlin
// All modules
implementation("com.github.alisidhu:finguard:1.0.0")

// Or individual modules
implementation("com.github.alisidhu.finguard:finguard-crypto:1.0.0")
implementation("com.github.alisidhu.finguard:finguard-storage:1.0.0")
```

Quick start:

```kotlin
FinGuard.init(
    SecurityConfig.Default.copy(
        featureFlags =
            FeatureFlags(
                crypto = true,
                storage = true,
                networkDefense = true,
                authentication = false,
                deviceIntegrity = true,
                secureLogging = true
            )
    )
)

val encrypted = FinGuard.crypto().encrypt("secret".toByteArray())
```

---

## Status

v1.0.0 — Published on JitPack

---

## Author

**Muhammad Ali**  
FinTech Mobile Architecture & Security Specialist  
GitHub: https://github.com/alisidhu

---

## License

MIT
