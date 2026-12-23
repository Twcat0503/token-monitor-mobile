# ADR-0009: In-app updates from GitHub Releases

- Status: Accepted
- Date: 2026-12-23

## Context

The app is distributed as a signed APK on GitHub Releases ([ADR-0002](0002-android-native-kotlin-compose-apk.md)). Without a store, a user has to notice a new release, download it and open the file. Updating from inside the app removes those steps, but it touches three existing commitments:

- `AGENTS.md` section 7 and [privacy.md](../privacy.md) say the configured hub is the only network peer.
- The app holds the hub secret, so an update must never be a way to replace it with someone else's build.
- Installing packages needs a sensitive permission, `REQUEST_INSTALL_PACKAGES`.

Platform facts (read 2026-12-23):

- An app that updates itself may skip the system's confirmation on API 31+ when it requests `USER_ACTION_NOT_REQUIRED`, declares `UPDATE_PACKAGES_WITHOUT_USER_ACTION`, holds `REQUEST_INSTALL_PACKAGES` and the new version targets a recent API level (35 or higher on Android 17). It must still handle `STATUS_PENDING_USER_ACTION` ([SessionParams](https://developer.android.com/reference/android/content/pm/PackageInstaller.SessionParams)). Whether ColorOS adds a confirmation of its own is unknown.
- Android refuses an update signed with another key and, by default, a lower version code.
- Files attached to the newest release have a fixed address, `/releases/latest/download/<name>` ([GitHub docs](https://docs.github.com/en/repositories/releasing-projects-on-github/linking-to-releases)). It redirects twice, ending at `release-assets.githubusercontent.com` (observed on a public project).
- GitHub's REST API allows 60 requests an hour per address without a login. The maintainer's network had already used them up when this was written, so phones behind shared addresses would fail often.
- Developer verification reaches all install sources on certified devices during 2027, with March 2027 as the target for other stores. Installing or updating an unregistered app then needs the user's one-time "advanced flow" ([distributor guide](https://developer.android.com/developer-verification/guides/distributor-resources)).

## Decision

### What the user sees

- Settings → About gets an "Updates" section with "Check for updates". Nothing is requested until the user taps it.
- An optional "Check automatically" switch, **off by default**, checks at most once a day while the app is open. No background job and no notification.
- When there is a newer version: its number, size and release notes in the app's language, then "Download and install". Nothing downloads or installs without that tap.
- The first time, a short explanation leads to Android's "Install unknown apps" page for this app. After installing, Android closes the app; the page says so beforehand.
- Every failure has its own message: no connection, file does not match, signed with another key, not enough space, cancelled, refused by the system. Each one offers the release page in the browser as the way out.

### Where updates come from

- Each release carries the APK and a small `update.json`: format version, `versionCode`, `versionName`, `minSdk`, the APK's file name, size and SHA-256, and notes in `en` and `zh-TW`. A build task writes it from the signed APK, never by hand.
- The app reads `https://github.com/<repository>/releases/latest/download/update.json` and builds the APK's address itself from the version and file name. An address inside the file is never followed.
- A separate HTTP client, sharing nothing with `HubClient`: HTTPS only, redirects only to `github.com` and `release-assets.githubusercontent.com`, size limits, no cookies, a generic user agent. It has no access to the hub address or secret.

### What is checked before installing

1. Size and SHA-256 match `update.json`.
2. The APK has this app's package name and a higher `versionCode`.
3. Its signing certificate is the one the installed app has.

Android repeats the last two when it installs. The checksum only catches damaged files, because it comes from the same place as the APK. **The signing key is what protects against a hijacked GitHub account**, so it stays off GitHub: releases are signed on the maintainer's machine, not in CI.

### How it installs

- A `PackageInstaller` session fed from app-private cache; the file is deleted afterwards. No storage permission, no `FileProvider`.
- The section is hidden in debug builds (their key never matches a release) and when another installer owns the app, such as a store or an updater app.

### Placement

`core` holds the `update.json` parser, version comparison, address building and the download with its checks, tested against MockWebServer. `app` holds the certificate check, the installer session and the screen.

## Consequences

- "The hub is the only network peer" becomes "the hub, and GitHub when you check for updates". `AGENTS.md`, `privacy.md` and both READMEs change in the same pull request as the first request to GitHub. GitHub sees the phone's address and the time of a check.
- The first version with this feature is the first that can update itself, so it belongs in `v0.1.0`.
- Losing the signing key ends updates for everyone: a new key means uninstalling and setting up again. The key needs an offline backup before the first release. For the same reason, phones running debug builds must reinstall once to move to a release.
- An unregistered app would make updates fail or need the advanced flow from 2027 on, so registering the package name and key comes before `v0.1.0`.
- `REQUEST_INSTALL_PACKAGES` would need a justification if the app ever moves to Google Play (a new ADR).

## Alternatives considered

- **Only show that a version exists and open the browser** — no new permission, but it leaves the steps this is meant to remove. Kept as the way out when installing fails.
- **GitHub's REST API** — richer data, but the per-address limit makes it unreliable.
- **Updater apps such as Obtainium** — already work with GitHub Releases and need no code; worth a line in the README, but they are one more app to install.
- **An F-Droid repository** — good for reach, but another app and another release process.
- **Google Play in-app updates** — only for apps installed from Play.
- **Installing silently in the background** — an app that holds a secret should not replace itself without a tap.
