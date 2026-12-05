# ADR-0001: Record architecture decisions and keep project records

- Status: Accepted
- Date: 2026-12-05

## Context

The project is public and will be worked on by different people and by coding agents across many sessions. Knowledge that lives only in chat history or in someone's head is lost: why a library was chosen, which phone brands were verified, what changed between releases. The repository itself must carry that history in a form that is standard, easy to maintain and easy to review.

## Decision

The project keeps four kinds of records, each with one job:

| Record | Format | Answers |
| --- | --- | --- |
| `CHANGELOG.md` | [Keep a Changelog 1.1.0](https://keepachangelog.com/en/1.1.0/) + [SemVer](https://semver.org/) | What changed for users and contributors, per release |
| `docs/adr/` | ADR in the lightweight template from [docs/adr/README.md](README.md) | Why a significant decision was made, and what was rejected |
| `docs/SITEMAP.md` | Table of tracked files and folders | Where things are and what each one is responsible for |
| `docs/research/` | Dated notes with source links and verification status | What we learned about external systems (hub protocol, Android, OEMs) |

Rules:

- Records are updated in the same pull request as the change they describe (enforced by review and the PR template).
- Accepted ADRs are immutable; decisions change by superseding.
- Research claims carry a source type, a URL and a date; device findings say which device and OS build verified them.
- Code comments explain *why*; history belongs in Git and the changelog, not in comments.

## Consequences

- Reviewers can check that records were updated as part of the definition of done.
- A small, steady cost per change; in exchange, new contributors and agents can rebuild context from the repository alone.
- The changelog is written for readers, not generated from commit messages; Conventional Commits still make the Git history scannable.

## Alternatives considered

- **Generated changelog from commits only** — cheap, but commit messages describe implementation steps rather than user-facing changes.
- **Wiki** — separated from code review, so it drifts.
- **A single free-form dev log** — hard to search and never pruned; decisions, changes and research get mixed together.
