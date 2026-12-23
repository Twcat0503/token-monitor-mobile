# Releasing

How a release is made, and what is left before the first one. Phases and their status stay in the [roadmap](ROADMAP.md); the reasons behind updates and signing are in [ADR-0009](adr/0009-in-app-updates-from-github-releases.md).

Last updated: 2026-12-23. No release exists yet. Steps marked *not built yet* describe the plan, not something that works today.

## Plan for `v0.1.0`

### What it contains

Everything on `main` (Overview, Usage, Limits, Devices, four widgets, live mode) plus updates from inside the app. ADR-0009 puts the updates in the first release, because a version without them cannot update itself.

### What blocks it

In this order; each row is one pull request unless it says otherwise.

| # | Work | Done when |
| --- | --- | --- |
| 1 | Merge the open dependency updates, one at a time | `main` is green after each |
| 2 | ADR for `ProgressStyle` on every Android version, superseding the `MetricStyle` row of [ADR-0004](adr/0004-persistent-surface-adapters.md) | Accepted and listed in the ADR index |
| 3 | Settle the `applicationId` and create the signing key (outside the repository) | The key opens from an offline backup on a second medium. Neither can change after the first release without everyone reinstalling |
| 4 | Release signing in the build, *not built yet* | `assembleRelease` signs when the gitignored `keystore.properties` is present and still builds an unsigned APK without it, as in CI |
| 5 | Registration of the package name and key in the [open-source app registry](https://developer.android.com/developer-verification/guides/open-source-app-registration) (no pull request) | The registry lists the app |
| 6 | In-app updates, part 1, *not built yet*: the build task that writes `update.json`; manifest, version comparison and checked download in `core` | Unit tests cover a wrong size, a wrong checksum, a refused redirect and an older version |
| 7 | In-app updates, part 2, *not built yet*: Settings → About → Updates, the installer session, and every text that says the hub is the only server the app contacts (READMEs, user guides, privacy page, `AGENTS.md`) | Two signed test versions update on ColorOS and on Android 8, 11 and 12 emulators |
| 8 | Checks of the signed release build, listed below | Every line is ticked or its gap is named in the release notes |

### Checks before the first release

The release build is shrunk by R8, and so far only debug builds have been run on hardware.

- [ ] Release build: connect to a hub, refresh, open every tab, place each widget, start and stop live mode, restart the phone
- [ ] The hub secret survives an update from one signed version to the next
- [ ] Live mode's notification and the widgets on Android 8, 12 and 15 emulators (below Live Updates)
- [ ] TalkBack speech on the four tabs and the live mode screen
- [ ] Live mode for several hours on battery with the screen off, with and without background activity allowed
- [ ] `en` and `zh-TW` strings read through once in the app

### What can wait

The Quick Settings tile, the diagnostics export and further OEM guidance go to `v0.2.0`. Nothing in `v0.1.0` depends on them, and a first release brings the device reports they need.

## Versioning

- `versionName` follows [SemVer](https://semver.org/). `main` carries the next version with `-dev` (now `0.1.0-dev`).
- `versionCode` goes up by one for every signed APK that is handed to anyone, test versions included. Android and the in-app update compare this number, so it is never reused or lowered.
- Test versions are GitHub pre-releases such as `v0.1.0-rc.1`. GitHub's "latest release" address skips drafts and pre-releases, so the in-app update never offers them.

## Every release

### Prepare

1. `main` is green, and no open issue or pull request blocks the release.
2. Open a pull request `chore: release vX.Y.Z` that
   - sets `versionName` and `versionCode` in `app/build.gradle.kts`,
   - moves `[Unreleased]` in `CHANGELOG.md` under `[X.Y.Z] - YYYY-MM-DD`, leaves an empty `[Unreleased]` and adds the compare links,
   - brings both READMEs, both user guides (how to install), `SECURITY.md`, `privacy.md` and the roadmap up to date.
3. Merge it once CI passes.

### Build and check

1. Check out the merge commit with a clean working tree.
2. Run everything CI runs ([AGENTS.md § 3](../AGENTS.md#3-commands)), then `assembleRelease` with the signing configuration present.
3. Check the APK with the SDK's `apksigner verify --print-certs`: the certificate fingerprint matches the previous release.
4. Install it over the previous release on a phone. The hub, settings and widgets are still there, and the version in Settings → About is the new one.

### Publish

1. Tag the merge commit `vX.Y.Z` and create a **draft** release from it, with the changelog section as its notes.
2. Attach the APK, its SHA-256 checksum file and `update.json`.
3. Read the draft once more, then publish. Releases in this repository are immutable: files can be neither added nor replaced afterwards, and a mistake means a new patch version.

### Afterwards

1. The previous version offers the update, installs it and starts.
2. Open a pull request that sets the next `-dev` version.
3. Tick the release in the roadmap.

## Signing key

- The key and its passwords never enter the repository, GitHub secrets, CI, issues or logs. `*.jks`, `*.keystore` and `keystore.properties` are ignored by Git.
- Its certificate fingerprint is public. The user guides publish it from the first release on, so anyone can compare a downloaded APK with it.
- Losing the key ends updates for everyone who installed the app. A leaked key lets someone else sign an update that Android accepts. Either way, the only way forward is a new `applicationId` or a reinstall, announced in the user guides and the release notes.
