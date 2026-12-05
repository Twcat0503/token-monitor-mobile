# ADR-0005: Runtime logging through one wrapper with mandatory redaction

- Status: Accepted
- Date: 2026-12-05

## Context

The app handles a long-lived shared secret, a private hub URL and identity-bearing fields (account keys, hostnames, project labels). Android logs are readable through `adb logcat` and are routinely pasted into public bug reports. Persistent-surface problems are also notoriously device-specific, so users need a safe way to hand over diagnostics.

## Decision

- **One wrapper.** Feature code logs only through the app's logging wrapper; direct `android.util.Log`, `println` and `printStackTrace` are not allowed outside it (enforced by lint or static analysis once Phase 2 pins the tools).
- **Tags** use `TMM/<Area>`, for example `TMM/Hub`, `TMM/Stream`, `TMM/Surface`, `TMM/Widget`. Messages are English, short and stable enough to grep.
- **Levels:**

  | Level | Use |
  | --- | --- |
  | `ERROR` | A failure the user will notice (cannot reach hub, surface failed to post) |
  | `WARN` | Recovered or degraded state (reconnecting, fallback surface chosen) |
  | `INFO` | Lifecycle milestones (live mode started/stopped, adapter selected) |
  | `DEBUG` / `VERBOSE` | Development detail; compiled out of release builds |

- **Redaction is mandatory.** Any value that could contain a URL, secret, email, device name, account key, project label or session title passes through one redactor before it reaches the log or an export. The redactor replaces values with stable placeholders (`<hub>`, `<secret>`, `<device#1>`), so a log still shows *which* device without revealing *what* it is. Unit tests cover the redactor.
- **No log files by default.** For diagnostics, the app keeps a bounded in-memory ring buffer of recent `INFO`+ events. "Export diagnostics" produces a redacted text report (app version, Android/OEM build, chosen surface adapters, recent events) that the user reviews before sharing.
- **No third-party crash reporting or analytics** ([AGENTS.md § 7](../../AGENTS.md#7-privacy-and-security-hard-rules)).

## Consequences

- Logs are safe to paste into public issues by default.
- Slight friction for developers: raw values need an explicit debug-only path, which is the point.
- The redactor becomes security-relevant code and is reviewed as such.

## Alternatives considered

- **Timber or another logging library** — adds a dependency for what a small wrapper does; redaction would still be custom.
- **Persistent rolling log files** — useful for long-running live sessions, but a standing privacy risk; can be added later as an opt-in with its own ADR.
- **Crash-reporting SDK** — conflicts with the no-third-party-network rule.
