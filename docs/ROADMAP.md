# Roadmap

What works, what comes next, and what this project will not do. Finished work is described in the [changelog](../CHANGELOG.md). Last updated: 2026-12-23.

## Where the project stands

The app is usable today if you [build it yourself](../CONTRIBUTING.md#development-setup). It connects to a hub, shows Overview, Usage, Limits and Devices, keeps the last data for offline use, has four home-screen widgets, and follows one limit or the token speed live in a notification. No version has been released yet.

## Next: the first release, `v0.1.0`

The [release plan](RELEASING.md) has the details and the order of work.

- [x] Release builds can be signed, and one task prepares the files of a release
- [ ] Updates from inside the app ([ADR-0009](adr/0009-in-app-updates-from-github-releases.md))
- [ ] Registration of the app for Android developer verification
- [ ] An accessibility pass, including how TalkBack reads every screen aloud
- [ ] Checks of the release build on a phone, and of live mode on Android 15 and earlier
- [ ] Live mode for several hours on battery with the screen off. ColorOS pauses the app then, and how that adds up over hours is unknown

## After the first release

- [ ] Quick Settings tile that starts and stops live mode
- [ ] Diagnostics export for bug reports, with addresses, secrets and names removed
- [ ] More phones in the [guide's table](guide.md#supported-phones), as [device reports](../SUPPORT.md) arrive

## Known gaps

- In ColorOS's widget picker, the previews have not been checked again since their last fix.
- "Today's usage" at 2×1 on ColorOS can hide the amber square when the cost is long; the amber line below it still shows.
- "Quota window" at 2×2 cuts the "Reset at …" line in Traditional Chinese at the largest font sizes.
- Widgets in the dark theme have not been compared with the design since their last changes.
- Direct `println` calls are caught in review only. The automatic check needs a detekt feature that does not work with this build setup yet ([ADR-0006](adr/0006-static-analysis-with-detekt.md)).

## Ideas for later

- A note on costs that leave out tokens without a known price (`unpricedTokens`)
- Live token speed without a limit to follow
- Wear OS tile
- Usage lists with their detail beside them on tablets
- Pairing by QR code, if upstream ships it ([PR #1596](https://github.com/Javis603/token-monitor/pull/1596))
- Predictive back animations between the app's own screens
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
| 5 | Usage, trends, balances and subscriptions | Done, except the TalkBack check |
| 6 | Live stream, live mode, diagnostics export | The export is open |
| 7 | Live Updates and other persistent surfaces | The tile and the long live mode check are open |
| 8 | Polish and first release | In progress |

The numbers changed twice: live data was Phase 4 until 2026-12-05 and Phase 5 until 2026-12-06, and persistent surfaces were Phase 6 until 2026-12-06. ADR-0007 and ADR-0008 use the older numbers.
