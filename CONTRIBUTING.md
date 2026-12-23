# Contributing

Thanks for helping. This guide explains how to propose changes; the binding project rules live in [AGENTS.md](AGENTS.md) and apply equally to human contributors and coding agents. All documents are listed in the [documentation index](docs/README.md).

## Ways to help

- **Persistent display reports** — the most valuable contribution. Every phone brand handles ongoing notifications, Live Updates and capsules differently, and we can only verify devices we own. Use the *Persistent display report* issue form.
- **Bug reports and feature requests** — use the matching issue form.
- **Code and documentation** — see the workflow below.

Problems with the hub itself, the desktop widget or the headless agent belong in the [upstream Token Monitor repository](https://github.com/Javis603/token-monitor/issues).

## Before you start

1. Read [AGENTS.md](AGENTS.md), especially the hub protocol, privacy and records sections.
2. For anything larger than a small fix, open an issue first so we can agree on the approach.
3. Check [docs/ROADMAP.md](docs/ROADMAP.md) to see what is planned and what is out of scope.

## Development setup

You will need:

- Android Studio (latest stable), or JDK 17+ with the Android SDK command-line tools. The SDK packages the build needs (platform 37.2, build tools) are installed by Android Studio, or downloaded by Gradle when their licenses are accepted.
- An emulator or a device with USB / wireless debugging.
- Optionally your own Token Monitor hub; unit tests use synthetic fixtures and never need one.

To try the app, clone the repository, run `./gradlew assembleDebug` (`.\gradlew.bat assembleDebug` on Windows) and install the APK from `app/build/outputs/apk/debug/` on your phone. Android Studio's Run button does the same. The [user guide](docs/guide.md) takes it from there.

All build and test commands are listed in [AGENTS.md § 3](AGENTS.md#3-commands).

## Workflow

1. Fork the repository and create a branch from `main`: `feat/<topic>`, `fix/<topic>` or `docs/<topic>`.
2. Make one logical change. Keep code comments to the *why*.
3. Run the checks listed in [AGENTS.md § Commands](AGENTS.md#3-commands).
4. Update the records listed in [AGENTS.md § Project records](AGENTS.md#9-project-records) — at least `CHANGELOG.md`, and `docs/SITEMAP.md` if files were added, moved or removed.
5. Commit with [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/) in English, for example `feat(surface): add ColorOS fluid cloud adapter`.
6. Open a pull request and fill in the template, including what you could not test. The CI check must pass before the pull request can be merged. Pull requests are squash-merged, so write the pull request title as a Conventional Commit too: it becomes the commit message on `main`.

## Screenshots, logs and fixtures

Before you post anything publicly, remove or replace:

- hub URLs and secrets,
- account emails, account hashes and plan names tied to a person,
- device ids and hostnames,
- project folder names and session titles,
- your own usage, cost and account figures.

The app's sample-data mode and the synthetic values in [AGENTS.md § Privacy](AGENTS.md#7-privacy-and-security-hard-rules) are safe to use.

## Language

Issues and discussions are welcome in English or Chinese (Traditional or Simplified). Code, identifiers, commit messages and the canonical docs are written in English.

## License

By contributing, you agree that your contributions are licensed under the project's [MIT License](LICENSE).
