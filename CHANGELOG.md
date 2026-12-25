# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning 2.0.0](https://semver.org/spec/v2.0.0.html).

Each entry describes the change from a user's or contributor's point of view, in a sentence or two. Add entries under `[Unreleased]` in the same pull request as the change; the release process moves them under a version heading. The links at the bottom compare the versions.

## [Unreleased]

### Added

- **Trends** for one tool or model, the tools and models of the chosen days, and how those days compare with the same number of days before.
- **Sessions**: search by title, project, tool or model, show a single tool, and sort by time, tokens or cost.
- **Overview**: three more sections you can turn on under Overview layout, for the last 7 days, projects and sessions.
- **Accounts**: hide single limits of an account instead of the whole account. Limits says at its end how many are hidden.
- **Quick Settings tile** that starts live mode with what you followed last and for the same length, and stops it. On Android 13 and later you can add it from the live mode screen.
- **Live mode with the token speed only**: it follows no window, shows the speed while a model works, and leaves the status bar and the lock screen when the work ends. It also works with a hub that reports no limits.
- **Where the token speed comes from**: live mode names the models at work in its notification, and the computers if you turn that on. Its screen lists every computer at work with its models, each with its own speed.
- **Settings for the token speed in live mode**: which names it shows, one speed or both, whether all computers are added up, the fastest is taken or a single one is followed, and how long the last speed stays between replies and after the work.
- **Live mode's icon** in the notification, the status bar and the phone maker's capsule is yours to choose from five.
- **Diagnostics** under Settings → About: a report for bug reports that you read before you share it. It has no hub address, secret, email, account key, or figure from your hub.
- **Wallpaper colors** under Settings → Display, on Android 12 and later: the app takes its colors from your wallpaper. Off by default.
- For contributors: [a comparison with the desktop app](docs/research/desktop-features.md), with what this app takes over from it and what it leaves out.

### Changed

- **A new look for the whole app**, built from Material 3 Expressive: rounded sheets and grouped rows, one filled block for the window with the least left, choices in sheets from the bottom of the screen, and larger touch targets.
- **Motion**: pages change with the times and curves of Android itself, a back gesture shows the page it leads to before you let go and follows your finger, also from another tab back to Overview (ColorOS 17 does not report the finger's way to apps, so there the page moves once you let go), controls answer a touch, and the bar of the window that live mode follows moves as a wave. Android's "Remove animations" setting turns all of it off.
- Widgets, their previews, the live notification and the app icon follow the new look.
- The large window on the Overview is now called "Main window", and the time left in a period is a dot on the bar instead of a line.
- For contributors: the interface has a [decision record](docs/adr/0012-material-3-expressive-interface.md), a [survey of the current Android guidance](docs/research/android-ui.md) and a new [design system](DESIGN.md).
- Shorter texts throughout the app, in both languages. Some settings have new names: "Account note" is now "Account label", the "almost used up" threshold "Low limit", and "Refresh in the background" "Background refresh".

### Fixed

- A day whose computers sent no split by tool or model now says so, instead of listing everything as unattributed.
- Turning on sample data or changing the hub while the old hub does not answer now shows the new data at once. The screens used to stay empty for up to a minute.
- After disconnecting, "Try with sample data" opens the Overview instead of Settings.
- Trends and the last 7 days load by themselves once the hub answers again after a failure, without a pull to refresh.
- The Overview counts the time since a computer last reported up to now, as Devices does, instead of up to the last refresh.
- With very large text, Usage no longer breaks the names of the token parts in the middle of a word.
- Leaving "Change hub" while the connection test runs keeps the hub you had. The test used to go on and could still switch it.
- An answer that arrives after you disconnect or change the hub is thrown away. It could bring the old hub's figures back to the widgets.
- Background refresh keeps showing the interval you chose after you change the hub or turn on sample data.
- A secret with a character that cannot be sent, such as a hidden one that was copied along, now gets a message under its field instead of failing in the test.
- A damaged settings file no longer keeps the app from starting: that file starts over with its defaults.
- The result of a connection test is no longer hidden behind the keyboard.
- Limits no longer closes the app when almost nothing of a top-up has been spent.
- A live session whose reset time the hub corrects by more than 30 minutes right after the start goes on until the corrected time instead of ending.
- A balance without a limit can no longer be the main window of the Overview or be followed by live mode, where it had nothing to show.
- Two quick taps on a row open its page once.
- Searching sessions no longer finds them by an internal id you cannot see.
- With large text, the "All windows" widget keeps the names of its limits and leaves out the reset times when there is no room for both.
- Compact rows on the Overview shorten the bar before they cut a name.
- The message about local network access names the permission as Android does: "Nearby devices".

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
