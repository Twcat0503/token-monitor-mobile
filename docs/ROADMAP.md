# Roadmap

What works, what comes next, and what this project will not do. Finished work is described in the [changelog](../CHANGELOG.md). Last updated: 2026-12-25.

## Where the project stands

The first release, `v0.1.0`, is on the [Releases page](../../../releases/latest). The app connects to a hub, shows Overview, Usage, Limits and Devices, keeps the last data for offline use, has four home-screen widgets, and follows one limit or the token speed live in a notification.

## In progress: `v0.2.0`

What this release takes over from the desktop app, and what it leaves out, is explained in [the comparison](research/desktop-features.md).

- [x] Shorter texts in the app, in both languages
- [x] Trends for one tool or model, the tools and models of a range, and the change against the time before
- [x] Sessions: search, filter by tool, and sort by time, tokens or cost
- [x] Overview: optional sections for the last 7 days, projects and sessions
- [x] Hiding single windows of an account
- [x] Quick Settings tile that starts and stops live mode (checked on Android 8, 12, 15 and 17 emulators, and on a phone with ColorOS 17)
- [x] Live mode with the token speed only, which shows nothing while no model works (checked on Android 12 and 17 emulators; on a phone with ColorOS 17 while a model works)
- [x] The computers and models behind the token speed, a setting for each part of how it is shown, and a choice of icons for live mode (checked on Android 12 and 17 emulators with three computers at work; on a phone with ColorOS 17 with one computer and one icon)
- [x] Diagnostics report for bug reports, without addresses, secrets, names or figures
- [x] The interface rebuilt on Material 3 Expressive, with page motion, predictive back, wallpaper colors, and widgets and icon to match (checked on Android 8, 15 and 17 emulators)
- [x] New pictures for the README
- [x] The tile, the widgets, live mode and the back gesture on a phone with ColorOS 17
- [ ] The other pages of the new interface on a phone, then the [release checklist](RELEASING.md)

## Next

- [ ] Live mode for several hours on battery with the screen off. ColorOS pauses the app then, and how that adds up over hours is unknown
- [ ] TalkBack on the setup, settings and detail pages, and in Chinese. The four tabs and the live mode screen were checked in English before the new interface, and need another look
- [ ] A decision on registering the app for Android developer verification, before March 2027 ([what it means](RELEASING.md#what-can-wait))
- [ ] More phones in the [guide's table](guide.md#supported-phones), as [device reports](../SUPPORT.md) arrive

## Known gaps

- In ColorOS's widget picker, the previews have not been checked again since their last fix.
- The rebuilt widgets have been seen on an emulator's launcher only, not on ColorOS.
- Direct `println` calls are caught in review only. The automatic check needs a detekt feature that does not work with this build setup yet ([ADR-0006](adr/0006-static-analysis-with-detekt.md)).

## Ideas for later

- Exact token figures instead of short ones
- Hiding single tools, and a calendar of coming subscription charges, as the desktop app has
- A note on costs that leave out tokens without a known price (`unpricedTokens`)
- Wear OS tile
- Usage lists with their detail beside them on tablets
- Pairing by QR code, if upstream ships it ([PR #1596](https://github.com/Javis603/token-monitor/pull/1596))
- An optional push relay for background updates (needs an architecture decision)

## Out of scope

iOS, HarmonyOS NEXT, Google Play, writing to the hub, and collecting usage on the phone. The reasons are in [ADR-0002](adr/0002-android-native-kotlin-compose-apk.md) and [ADR-0003](adr/0003-read-only-hub-client.md).

## Phases

Decision records and design notes refer to these phases by number.

| Phase | Content | Status |
| --- | --- | --- |
| 0 | Repository, rules and records | Done |
| 1 | Research: hub protocol, other clients, persistent display | Done |
| 2 | Build, modules, static analysis and CI | Done |
| 3 | Hub connection, first screens, settings, sample data | Done |
| 4 | Offline snapshot and home-screen widgets | Done |
| 5 | Usage, trends, balances and subscriptions | Done |
| 6 | Live stream, live mode, diagnostics export | Done; the export is new in `v0.2.0` |
| 7 | Live Updates and other persistent surfaces | The tile is new in `v0.2.0`; the long live mode check is open |
| 8 | Polish and first release | Done: `v0.1.0`, 2026-12-24 |

The numbers changed twice: live data was Phase 4 until 2026-12-05 and Phase 5 until 2026-12-06, and persistent surfaces were Phase 6 until 2026-12-06. ADR-0007 and ADR-0008 use the older numbers.
