# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

Primary: the maintainer, a developer who runs AI coding tools (Claude Code, Codex and others) on several computers that report to a self-hosted Token Monitor hub. They already know their hub address and shared secret, and read technical error causes without hand-holding.

Secondary: other people who already run a Token Monitor hub and install the APK from GitHub Releases. They get the same app; no separate beginner flow is planned.

The job: away from the desk or in the middle of a session, pick up the phone and know how much plan quota is left and when it resets, then today's usage and cost, then whether every computer is still reporting.

## Product Purpose

An unofficial, read-only Android companion for a Token Monitor hub. It shows token usage, estimated cost, provider plan limits and device freshness, and later keeps a compact summary visible through Android's persistent surfaces (ongoing notification, Live Updates, OEM capsules, widgets, Quick Settings tile).

Success: the question "how much quota do I have left, and when does it come back?" is answered at a glance, with numbers the user can trust to be current or clearly marked as stale.

## Positioning

A native Android client that reads only the user's own hub: no account, no cloud service, no analytics, and no network peer other than the hub. It brings the hub's numbers to Android's persistent surfaces instead of asking the user to open an app or a desktop window.

## Operating Context

- The hub is either the self-hosted Node hub or the Cloudflare Worker, reached over HTTPS, or over plain HTTP on a LAN or VPN IP address.
- Authentication is the hub's shared secret, sent in a request header; the app never writes to the hub.
- Usage keeps being collected by the desktop widget or headless agent on each computer; the phone only reads.
- Distribution is a signed APK on GitHub Releases (sideloading). The reference test device is an OPPO Find X8 on ColorOS 17.
- Interface languages: English and Traditional Chinese (Taiwan), shipped together.

## Capabilities and Constraints

- Data the hub provides: today, this month and all-time totals (tokens, estimated cost in USD, per-tool and per-model breakdowns); provider plan limits as windows (5-hour session, weekly, billing) with used percentage or remaining credits and reset times; reporting devices with a stale flag; freshness thresholds in the payload.
- Providers a device has not set up arrive as `notConfigured`; they are hidden by default.
- A value the hub did not send is shown as unknown, never as zero. Freshness comes from the payload, not from hard-coded thresholds.
- Identity-bearing values (hub address, secret, account emails and keys, device names) never appear in screenshots, logs or exports; screenshots use synthetic data only.
- Sample-data mode shows the app with synthetic data, without a hub.
- Cost currency follows the upstream Token Monitor approach, adapted to the single-network-peer rule: the hub's USD estimate is shown in USD by default; the user may pick a display currency from the upstream list (USD first, then AUD, BRL, CAD, CHF, CNY, EUR, GBP, HKD, INR, JPY, KRW, SGD, TWD), converted with a manual rate override or else upstream's built-in rate. There is no automatic daily rate, because fetching one would contact a third party. Converted amounts remain estimates.
- Read-only: no hub settings, no subscriptions editing, no writes of any kind.
- Persistent surfaces (live mode, notifications, widgets, tile) arrive in later phases; the screens come first.

## Brand Commitments

- Name: Token Monitor Mobile.
- Unofficial: never use the upstream Token Monitor logo or branding in a way that suggests the app is official; say "unofficial" where the relationship is explained.
- Voice: plain and direct; technical terms such as hub, secret, HTTPS and quota are fine. zh-TW copy uses Taiwan usage.

## Evidence on Hand

- Synthetic hub responses in `core/src/test/resources/fixtures/`.
- No release, users, testimonials, metrics or press exist yet; none may be invented.

## Product Principles

1. Quota first: remaining headroom and its reset time lead, usage and cost follow, devices come last.
2. Truthful freshness: every number carries its age; stale and unknown are shown, never hidden or turned into zero.
3. Private by construction: only the user's hub is contacted, and identities stay out of anything that can leave the phone.
4. A glance, then the detail: the first view answers the question; breakdowns are one step away.
5. Native, not novel: follow Android conventions and surface guidelines so the app behaves like part of the phone.
