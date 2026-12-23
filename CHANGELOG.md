# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning 2.0.0](https://semver.org/spec/v2.0.0.html).

Each entry describes the change from a user's or contributor's point of view, in a sentence or two. Add entries under `[Unreleased]` in the same pull request as the change; the release process moves them under a version heading. The links at the bottom compare the versions.

## [Unreleased]

## [0.1.0] - 2026-12-24

The first release. Fixes to features that were never released are not listed; they are in the Git history.

### Added

#### Connecting to a hub

- Setup screen with a connection test that says what is wrong: unreachable, not a hub, missing or rejected secret, certificate problems and more.
- The secret is stored encrypted with an Android Keystore key and sent only in a request header. The app never writes to the hub and never follows redirects.
- HTTPS is required except for loopback, private-network and VPN addresses. On Android 17 and later the app asks for local network access when the hub needs it.
- Sample data for trying the app without a hub.
- The last data is kept on the phone for offline use and deleted when you disconnect or change the hub. It is left out of Android backups.

#### Screens

- **Overview**: the window with the least left as one large figure, with a meter that also marks the time left; every other window; today's, this month's and all-time tokens and estimated cost; rankings of models and tools. Sections can be reordered and hidden, and windows shown as a list, compact or as text.
- **Usage**: tokens by kind (cache read, cache write, input, output), by tool, model, project and session, each with its own detail page.
- **Trends** on Usage: tokens or cost by day for 7, 30 or 90 days, a 12-month calendar with streaks, a detail page for each day, and average output speed.
- **Limits**: every provider account with its windows and reset times, balances with their grants and spending, spend limits, and the subscriptions recorded on the hub with their next charge and monthly total. Money the hub reports in a currency of its own is never converted, except to add up subscriptions.
- **Devices**: the computers that report to the hub, those that stopped first.
- Missing values show as "—", never as zero, and out-of-date data is marked with its time.
- Layouts for wide windows such as tablets, foldables and phones on their side.
- One model under several names counts as one, with the aliases and grouping your computers share through the hub, or with a grouping you choose on the phone.
- English and Traditional Chinese, light and dark, and descriptions for TalkBack.

#### Settings

- Accounts: nicknames, plan corrections, hidden accounts, how accounts are labelled, and the threshold for "almost used up" (10, 20 or 30 % left). All of it stays on the phone.
- Display: theme, language, token units (K / M / B or 萬 / 億), percentages as left or used, the Overview layout, model names, 14 currencies with a built-in or your own exchange rate, and one action that restores the defaults.
- Updates: check GitHub for a newer version when you tap, or once a day if you turn that on, then download and install it from the app. The file's size, checksum, version and signing key are checked first.

#### Widgets

- Four home-screen widgets: "Quota window", "All windows", "Today's usage" and "Summary". They adapt to their size, follow the system theme and say from when their data is.
- A refresh action on larger sizes, and an optional background refresh every 15, 30 or 60 minutes, off by default.

#### Live mode

- Follow one window in real time from an ongoing notification, until it resets or for 1, 3 or 8 hours. It ends on its own, with Stop, or when the notification is dismissed, and never starts by itself.
- Choose what it shows first: what is left of the window, the output speed in tokens per second, or the token burn per minute, over all your computers.
- On Android 16 and later the notification is a Live Update, shown in the status bar or the phone maker's capsule. The live mode screen says whether the phone allows it and opens the setting.
- The live connection applies the hub's updates only when they follow without a gap, reconnects by itself, and falls back to asking once a minute.

#### For contributors

- Two modules: `core`, plain Kotlin with the hub client, parsing and calculations, and `app`, the Android side. Unit tests run without a phone or a hub.
- CI with both builds, unit tests, Android lint and detekt; Dependabot for dependencies.
- Release builds are signed when the maintainer's key is present, and build unsigned for everyone else. The `releaseFiles` task prepares the APK, its checksum and the `update.json` that in-app updates read.
- One logging wrapper that removes addresses, secrets, emails, account keys and device names before anything is logged.
- A debug-only probe that posts test notifications and a test tile, for checking how a phone shows them.
- Documentation: READMEs with screenshots and a user guide in English and Traditional Chinese, a [documentation index](docs/README.md), project rules, architecture decisions, a hub API reference, a survey of persistent display across phone makers, and a [release checklist](docs/RELEASING.md).
- No document describes anyone's own phone, computer, network or usage; `AGENTS.md` makes that a rule.

[Unreleased]: ../../compare/v0.1.0...HEAD
[0.1.0]: ../../releases/tag/v0.1.0
