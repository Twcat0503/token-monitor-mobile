# ADR-0006: Static analysis and formatting with detekt 2 in plain mode

- Status: Accepted
- Date: 2026-12-05

## Context

[AGENTS.md § 10](../../AGENTS.md#10-coding-conventions) asks for a pinned formatter and static analysis, and [ADR-0005](0005-runtime-logging-and-redaction.md) asks for a machine check against direct `android.util.Log`, `println` and `printStackTrace` outside the logging wrapper.

The build uses AGP 9.5.3 with built-in Kotlin and the new DSL, Kotlin 2.5.0 and Gradle 9.9.3. State of detekt on 2026-12-05:

- **1.23.8**, the last stable release (2025-02), is built against Kotlin 2.0.21, AGP 8.8.1 and Gradle 8.12.1. Support for AGP 9's new DSL exists only in 2.x ([detekt#8981](https://github.com/detekt/detekt/issues/8981)).
- **2.0.0-alpha.7** (2026-11-29) is built against Gradle 9.9.3, AGP 9.5.3 and Kotlin 2.4.21, and tested on JDK 25 ([compatibility table](https://detekt.dev/docs/introduction/compatibility)). Its type-resolution tasks (`detektMain`, `detekt<Variant>`) have open problems under AGP built-in Kotlin: generated classes such as `R` and `BuildConfig` are unresolved and cause false findings ([detekt#9402](https://github.com/detekt/detekt/issues/9402)); variant tasks no longer depend on the Kotlin compile task ([detekt#9937](https://github.com/detekt/detekt/issues/9937)); source-set tasks are not created ([detekt#9198](https://github.com/detekt/detekt/issues/9198)). Kotlin 2.5.0 support is pending ([detekt#9786](https://github.com/detekt/detekt/issues/9786)).
- The plain `detekt` task analyses sources without type resolution and is unaffected by those issues.

## Decision

- Use detekt **2.0.0-alpha.7** (`dev.detekt`) in every module, with its **ktlint wrapper** (`dev.detekt:detekt-rules-ktlint-wrapper`) as the formatter. One tool covers both concerns.
- Run only the **plain `detekt` task**. It is part of `check`, so CI and the definition of done include it. Do not wire the type-resolution tasks into `check` yet.
- Configuration lives in `config/detekt/detekt.yml` and only lists differences from the defaults (`buildUponDefaultConfig = true`). It includes:
  - The Compose settings from detekt's Compose guide.
  - `ForbiddenImport` for `android.util.Log`.
- The ktlint code style stays at the wrapper default (`intellij_idea`, the Kotlin coding conventions); line length comes from `.editorconfig`.
- The future logging wrapper is the only file allowed to import `android.util.Log`, through a file-level `@Suppress("ForbiddenImport")` with a comment pointing here.

## Consequences

- Enforced now without type resolution:
  - `import android.util.Log` (`ForbiddenImport`)
  - `printStackTrace()` (`PrintStackTrace`)
  - Formatting (ktlint rules)
  - detekt's default style and complexity rules
- **Not enforced yet:** `println` and other `ForbiddenMethodCall` checks need type resolution. So does a fully qualified `android.util.Log.d(...)` call written without an import. Both are left to code review until the type-resolution tasks work under AGP built-in Kotlin.
- Formatting fixes are applied with `detekt --auto-correct`.
- Alpha releases may change configuration keys or rule defaults between versions. Dependabot groups detekt updates; each update is reviewed against the release notes and verified with `check`.
- Follow-up: when a detekt release fixes detekt#9402 and detekt#9937 (or reaches stable):
  1. Wire `detektMain` / `detekt<Variant>` into `check`.
  2. Enable `ForbiddenMethodCall` for `kotlin.io.print` / `kotlin.io.println`.
  3. Record the change in a new ADR.

## Alternatives considered

- **detekt 1.23.8**: the only stable line, but it predates AGP 9's new DSL and Kotlin 2.1+.
- **ktlint Gradle plugin plus a custom Android Lint check**: Android Lint has full type information through UAST, so a custom detector could catch every `Log` and `println` call. It needs a separate lint-checks module tied to the AGP version, plus detector and test code to maintain. Kept as the fallback if detekt 2 stalls.
- **Spotless with ktlint, no static analysis**: formats code but does not cover the logging rule or general code smells.
