# Architecture decision records

An architecture decision record (ADR) captures one significant decision: its context, the choice, and its consequences. See [ADR-0001](0001-record-architecture-decisions.md) for why and how this project uses them.

## Index

| ADR | Title | Status |
| --- | --- | --- |
| [0001](0001-record-architecture-decisions.md) | Record architecture decisions and keep project records | Accepted |
| [0002](0002-android-native-kotlin-compose-apk.md) | Android-only native app in Kotlin and Compose, distributed as an APK | Accepted |
| [0003](0003-read-only-hub-client.md) | Read-only hub client with header auth and a stream-first update model | Accepted |
| [0004](0004-persistent-surface-adapters.md) | Persistent surfaces as capability-detected adapters with a guaranteed fallback | Accepted; its notification styles are superseded by 0011 |
| [0005](0005-runtime-logging-and-redaction.md) | Runtime logging through one wrapper with mandatory redaction | Accepted |
| [0006](0006-static-analysis-with-detekt.md) | Static analysis and formatting with detekt 2 in plain mode | Accepted |
| [0007](0007-hub-http-client-in-core.md) | The hub HTTP client lives in the pure-JVM `core` module | Accepted |
| [0008](0008-last-snapshot-cache-for-surfaces.md) | One persisted last snapshot feeds the app and every persistent surface | Accepted |
| [0009](0009-in-app-updates-from-github-releases.md) | In-app updates from GitHub Releases | Accepted |
| [0010](0010-shared-model-names.md) | Shared model names from the hub | Accepted |
| [0011](0011-progress-style-on-every-version.md) | One progress bar for the live notification on every Android version | Accepted |
| [0012](0012-material-3-expressive-interface.md) | Material 3 Expressive interface with its own page stack | Accepted |

## Writing a new ADR

1. Copy the template below to `NNNN-short-kebab-title.md` with the next free number.
2. Start with status `Proposed`; change it to `Accepted` when the pull request is merged.
3. Never rewrite an accepted ADR. To change a decision, write a new ADR and mark the old one `Superseded by ADR-NNNN`. Edits that leave the decision untouched are fine: typos, links, and removing personal details.
4. Add the ADR to the index above and to [docs/SITEMAP.md](../SITEMAP.md).

```markdown
# ADR-NNNN: Title

- Status: Proposed | Accepted | Superseded by ADR-NNNN | Deprecated
- Date: YYYY-MM-DD

## Context

What forces are at play? What problem needs a decision?

## Decision

What we will do.

## Consequences

What becomes easier or harder, and what follow-up work this creates.

## Alternatives considered

Each option with the reason it was not chosen.
```
