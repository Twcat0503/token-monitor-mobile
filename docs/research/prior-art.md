# Prior art: related open-source clients

Last reviewed: 2026-12-05. Star counts and activity are snapshots from that day.

This survey informs design decisions; it is not a dependency list. The app is written from scratch ([ADR-0002](../adr/0002-android-native-kotlin-compose-apk.md)). If code is ever adapted from an MIT-licensed project below, the source file carries a credit line and the changelog mentions it.

## Upstream Token Monitor

| Item | State on 2026-12-05 |
| --- | --- |
| [Javis603/token-monitor](https://github.com/Javis603/token-monitor) | MIT, ~4.1k stars, desktop widget + Node hub + Cloudflare Worker hub, near-daily releases (v0.105.0) |
| Issue [#991](https://github.com/Javis603/token-monitor/issues/991) — native iPhone and Apple Watch client | Open. The maintainer is building an official iOS app (widgets and Live Activities) on branch `feat/ios-app-refresh` |
| PR [#995](https://github.com/Javis603/token-monitor/pull/995), [#1296](https://github.com/Javis603/token-monitor/pull/1296) — iOS app | Open |
| PR [#1241](https://github.com/Javis603/token-monitor/pull/1241) — Android remote hub viewer | Open; later republished as a standalone repository (below) |
| PR [#542](https://github.com/Javis603/token-monitor/pull/542) — Android companion for LAN gateway discovery | Open |
| PR [#1596](https://github.com/Javis603/token-monitor/pull/1596) — QR code for phone pairing in the desktop app | Open. If merged, the app can offer scan-to-pair |
| Issue [#1191](https://github.com/Javis603/token-monitor/issues/1191) — mobile web dashboard served by the hub | Open |

Takeaway: an official iOS client is in progress; there is no official Android client. Our scope (Android only) does not overlap with upstream's current work.

## Community Android clients

| Repository | License | Notable features | What we learn |
| --- | --- | --- | --- |
| [The-Minion-oOo/token-monitor-android](https://github.com/The-Minion-oOo/token-monitor-android) | MIT | Kotlin + Compose, Android 8+, v4 stream, widgets, time-boxed "Live" mode (30 s polling up to 1 hour with a Stop action), Samsung status-bar chip on Android 17+, background refresh off by default and Wi-Fi only | Time-boxed live mode and conservative background defaults are a good battery/UX trade-off |
| [Mikaela0127/token-monitor-android](https://github.com/Mikaela0127/token-monitor-android) | MIT | From upstream PR #1241; widgets in four sizes; Xiaomi HyperOS Super Island / focus notification, off by default | Xiaomi only shows the island for apps it has authorized (App Id, device allowlist, scene review) — an OEM capsule may be impossible for a sideloaded app |
| [JerrySkywalker/token-monitor-companion](https://github.com/JerrySkywalker/token-monitor-companion) | MIT | Android 11+ and Wear OS; Wear tile; phone foreground service relays snapshots to the watch | Wear OS is a possible later extension; pairing via QR code |
| [HCen229/Token-Monitor-Android](https://github.com/HCen229/Token-Monitor-Android) | MIT | Compose + Material 3; LAN peer-to-peer instead of the hub; Android 16 promoted ongoing notifications; Xiaomi Focus Notification V3; status-bar capsule slots | Confirms the Android 16 Live Updates path is usable by a third-party app; useful notes on fallback chains |
| [AoXIUy/token-monitor-For-Android](https://github.com/AoXIUy/token-monitor-For-Android) | MIT | TypeScript-based Android client | Not native |

## Other clients and adjacent projects

| Repository | License | Type | Note |
| --- | --- | --- | --- |
| [Mikaela0127/token-monitor-ios](https://github.com/Mikaela0127/token-monitor-ios) | MIT | SwiftUI | Port of the Android viewer |
| [jseramn/token-monitor-mobile](https://github.com/jseramn/token-monitor-mobile), [AgathonLi/token-monitor-web](https://github.com/AgathonLi/token-monitor-web) | MIT | PWA / web | Read-only web clients for a hub |
| [Cyxiaobin/token-monitor-mobile](https://github.com/Cyxiaobin/token-monitor-mobile) | none stated | Web | Mobile page for a host-mode hub |
| [guberm/Codex-Usage-Android](https://github.com/guberm/Codex-Usage-Android) | MIT | Android | Codex-only; Quick Settings tile and configurable notifications |
| [JustLookAtNow/codex-usage-android](https://github.com/JustLookAtNow/codex-usage-android) | none stated | Android | Codex-only; widget, Keystore encryption, periodic refresh |
| [junhoyeo/tokscale](https://github.com/junhoyeo/tokscale) | MIT | CLI (Rust) | Usage collector that Token Monitor builds on |

Repositories with no license are all rights reserved: read them for ideas only, never copy code.

## How this project differs

- **Systematic persistent display research.** Existing clients each target one or two surfaces. This project documents every major Android version and OEM mechanism with sources and verification status, and implements them as interchangeable adapters with a guaranteed fallback.
- **OPPO / ColorOS first.** None of the surveyed clients documents ColorOS Fluid Cloud; this project checks its surfaces on ColorOS first.
- **Strict privacy rules** written into the repository rules, including redacted diagnostics.
