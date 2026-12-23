# Releasing

How a release is made, and what is left before the first one. Phases and their status stay in the [roadmap](ROADMAP.md); the reasons behind updates and signing are in [ADR-0009](adr/0009-in-app-updates-from-github-releases.md).

Last updated: 2026-12-23. There is no stable release yet; `v0.1.0-rc.1` is the test version that comes before it.

## Plan for `v0.1.0`

### What it contains

Everything on `main` (Overview, Usage, Limits, Devices, four widgets, live mode) plus updates from inside the app. ADR-0009 puts the updates in the first release, because a version without them cannot update itself.

### What blocks it

In this order; each row is one pull request unless it says otherwise. Done so far: the dependency updates, the decision on the live notification's look ([ADR-0011](adr/0011-progress-style-on-every-version.md)), release signing in the build, and the in-app updates, tried with two versions signed by a throwaway key on Android 8, 11 and 12 emulators against a local stand-in for GitHub.

| # | Work | Done when |
| --- | --- | --- |
| 1 | Create the [signing key](#signing-key), outside the repository (no pull request). The `applicationId` stays as it is | The key opens from an offline backup on a second medium. Neither can change after the first release without everyone reinstalling |
| 2 | Register the package name and the key's fingerprint in the Android Developer Console, as Google's [guide for open-source apps](https://developer.android.com/developer-verification/guides/open-source-app-registration) describes (no pull request; needs a verified account) | The console lists the app |
| 3 | Checks of the signed release build, listed below | Every line is ticked or its gap is named in the release notes |

### Checks before the first release

The release build is shrunk by R8. A tick below means that a release build signed with a throwaway key was checked on emulators, with the date and the API levels.

- [x] Release build: connect to a hub, refresh, open every tab, place each widget and tap its refresh, start and stop live mode, restart the phone (2026-12-23, API 26, 31 and 35, without the refresh on the widgets; on API 37 all but the widgets and the restart)
- [x] The same on a phone, with a real hub and the refresh on the widgets included (2026-12-23, `v0.1.0-rc.1`, ColorOS 17, API 37)
- [x] The hub secret survives an update from one signed version to the next (2026-12-23, API 26, 30 and 31, through the in-app update)
- [ ] An in-app update on ColorOS and other phones, from the real GitHub address: install the pre-release `v0.1.0-rc.1` and update it to `v0.1.0` as soon as that is published
- [x] Live mode's notification and the widgets on Android 8, 12 and 15 emulators, below Live Updates (2026-12-23)
- [x] TalkBack speech on the four tabs and the live mode screen (2026-12-23, API 37, in English)
- [ ] Live mode for several hours on battery with the screen off, with and without background activity allowed
- [x] `en` and `zh-TW` strings read through side by side (2026-12-23)

### What can wait

The Quick Settings tile, the diagnostics export and further OEM guidance go to `v0.2.0`. Nothing in `v0.1.0` depends on them, and a first release brings the device reports they need.

## Versioning

- `versionName` follows [SemVer](https://semver.org/). Between releases, `main` carries the next version with `-dev`, such as `0.2.0-dev`.
- `versionCode` goes up by one for every signed APK that is handed to anyone, test versions included. Android and the in-app update compare this number, so it is never reused or lowered.
- Test versions are GitHub pre-releases such as `v0.1.0-rc.1`. GitHub's "latest release" address skips drafts and pre-releases, so the in-app update never offers them. `v0.1.0-rc.1` has `versionCode` 1, so `v0.1.0` gets 2 or more.

## Every release

### Prepare

1. `main` is green, and no open issue or pull request blocks the release.
2. Open a pull request `chore: release vX.Y.Z` that
   - sets `versionName` and `versionCode` in `app/build.gradle.kts`,
   - moves `[Unreleased]` in `CHANGELOG.md` under `[X.Y.Z] - YYYY-MM-DD`, leaves an empty `[Unreleased]` and adds the compare links,
   - adds the [release notes](release-notes/README.md) that the app shows, in both languages,
   - brings both READMEs with their screenshots (sample data only), both user guides (how to install), `SECURITY.md`, `privacy.md` and the roadmap up to date.
3. Merge it once CI passes.

A test version needs only the version numbers and the release notes. Its changes stay under `[Unreleased]` until the stable release. When publishing it, mark the GitHub release as a pre-release.

### Build and check

1. Check out the merge commit with a clean working tree.
2. Run everything CI runs ([AGENTS.md § 3](../AGENTS.md#3-commands)), then `releaseFiles` with `keystore.properties` present. It writes the signed APK, its checksum and `update.json` to `app/build/release/`, and stops when the key or the release notes are missing.
3. Check the APK with the SDK's `apksigner verify --print-certs`: the certificate fingerprint matches the previous release.
4. Install it over the previous release on a phone. The hub, settings and widgets are still there, and the version in Settings → About is the new one.

### Publish

1. Tag the merge commit `vX.Y.Z` and create a **draft** release from it, with the changelog section as its notes.
2. Attach the three files from `app/build/release/`, their names unchanged because the app builds the download address from them, and `app/build/outputs/mapping/release/mapping.txt`, which turns a shortened crash report back into readable names.
3. Read the draft once more, then publish. Releases in this repository are immutable: files can be neither added nor replaced afterwards, and a mistake means a new patch version.

### Afterwards

1. The previous version offers the update, installs it and starts.
2. Open a pull request that sets the next `-dev` version.
3. Tick the release in the roadmap.

## Signing key

One maintainer creates it once, for all future versions. `keytool` comes with every JDK, Android Studio's included. It asks for a password; the file and the password belong in two places that do not fail together, such as a password manager and an offline drive.

```sh
keytool -genkeypair -keystore token-monitor-mobile.jks -alias release -keyalg RSA -keysize 4096 -validity 10950 -dname "CN=Token Monitor Mobile"
```

The name after `CN=` is in every APK for anyone to read, so it names the project and no person. To sign, put a file `keystore.properties` in the repository's root folder. Git ignores it.

```properties
storeFile=/path/outside/the/repository/token-monitor-mobile.jks
storePassword=…
keyAlias=release
repository=owner/name
```

`repository` is the GitHub repository that publishes the releases, and where the app then looks for updates. A build without it has no Updates section, because no release could replace an app signed with another key.

`storeFile` takes forward slashes on Windows as well. `keytool -list -v -keystore token-monitor-mobile.jks` shows the certificate's SHA-256 fingerprint.

- The key and its passwords never enter the repository, GitHub secrets, CI, issues or logs. `*.jks`, `*.keystore` and `keystore.properties` are ignored by Git.
- Its certificate fingerprint is public. The user guides publish it from the first release on, so anyone can compare a downloaded APK with it.
- Losing the key ends updates for everyone who installed the app. A leaked key lets someone else sign an update that Android accepts. Either way, the only way forward is a new `applicationId` or a reinstall, announced in the user guides and the release notes.
