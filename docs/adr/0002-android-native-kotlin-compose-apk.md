# ADR-0002: Android-only native app in Kotlin and Compose, distributed as an APK

- Status: Accepted
- Date: 2026-12-05

## Context

The goal is a phone client for a Token Monitor hub whose most important feature is keeping a compact summary visible through system surfaces: ongoing notifications, Android 16 Live Updates, OEM capsules, widgets and Quick Settings tiles. All of these are platform APIs that need native code regardless of the UI framework.

Other facts:

- Upstream is building an official iOS app with widgets and Live Activities ([prior art](../research/prior-art.md)); an iOS client here would duplicate it and would need macOS build infrastructure the project does not have.
- HarmonyOS NEXT does not run APKs and would need a separate ArkTS codebase.
- ColorOS is the first OEM system the app is checked on.
- Play Store distribution adds policy review for foreground-service types and special permissions, with little benefit for a self-hosted companion.

## Decision

- Platform: **Android only.**
- Language and UI: **Kotlin with Jetpack Compose and Material 3**; widgets with **Jetpack Glance**.
- Structure: a pure Kotlin/JVM `core` module (models, parsing, JSON Patch, formatting) and an `app` module (Android UI, notifications, widgets, services, surface adapters).
- SDK levels: `minSdk 26`; `compileSdk` and `targetSdk` follow the latest stable API.
- Distribution: **signed APKs attached to GitHub Releases** (sideloading). The release signing key never enters the repository.
- Written from scratch; existing MIT-licensed community clients are references only.

## Consequences

- Full access to platform and OEM notification APIs, no bridge layer.
- No automatic updates through a store; the app may later check GitHub Releases for new versions (needs its own decision).
- Android developer verification (rolling out from 2026-09-30, global in 2027) applies to sideloaded installs; the package name and release signing key should be registered in Google's open-source app registry before the first public release ([survey § 6](../research/persistent-display.md#6-distribution-note-android-developer-verification)).
- Sideloaded apps cannot rely on OEM allowlists granted to store apps; some OEM capsules may be unreachable (see [ADR-0004](0004-persistent-surface-adapters.md)).
- Contributors need Android Studio or JDK 21 plus the Android SDK.

## Alternatives considered

- **Flutter / React Native / Kotlin Multiplatform with shared UI** — every persistent surface would still be native code; the shared layer adds tooling without saving work for an Android-only scope.
- **iOS in addition** — duplicates upstream's official app; no macOS build host.
- **HarmonyOS NEXT** — separate ArkTS codebase and partner approval for Live View Kit; out of scope.
- **Google Play distribution** — policy review for foreground-service types and permissions; can be revisited by a new ADR.
- **Forking a community Android client** — faster start, but their architectures each target one or two surfaces; the adapter design here is the core of the project.
