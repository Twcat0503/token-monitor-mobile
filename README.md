<p align="right"><strong>EN</strong> | <a href="./README.zh-TW.md">繁中</a></p>

# Token Monitor Mobile

An unofficial, read-only Android companion for a [Token Monitor](https://github.com/Javis603/token-monitor) hub. See your AI coding tools' token usage, estimated cost and plan limits on your phone, and keep the numbers in view from the status bar, lock screen and home screen.

> [!IMPORTANT]
> **Early development — there is no release yet.** Progress is tracked in the [roadmap](docs/ROADMAP.md).
> This project is not affiliated with or endorsed by the Token Monitor project.

## How it works

```text
desktop widget / headless agent ── POST /api/ingest ──▶ Token Monitor hub ◀── GET /api/stats, SSE stream ── this app
```

Your computers keep reporting usage to your own hub, as they do today. The app only reads from the hub using the same shared secret; it never writes to it and never collects usage on the phone.

## Planned features

- **Overview** — today, this month and all-time tokens with estimated cost.
- **Usage** — where the tokens went: token composition, tools and models, projects, today's and this month's sessions, and trends by day with a 12-month calendar and output speed.
- **Limits** — each provider account's usage windows (for example 5-hour and weekly) with reset times, its balances and spend limits in their own currency, and the subscriptions recorded on your hub with their next charge and what they cost a month.
- **Devices** — which machines are reporting and which have gone stale.
- **Live mode** — real-time updates over the hub's SSE stream, shown in an ongoing notification for a time you choose.
- **Persistent surfaces** — Android 16 Live Updates, OEM capsules where the system allows third-party apps, home-screen widgets and a Quick Settings tile, each with a fallback to a standard notification.

## Requirements

- Android 8.0 (API 26) or newer. Some surfaces need newer Android or a specific OEM system; see the support matrix below.
- A Token Monitor hub the phone can reach (self-hosted Node hub or Cloudflare Worker) and its shared secret. To set one up, follow the [upstream documentation](https://github.com/Javis603/token-monitor#readme).
- HTTPS is strongly recommended. Plain HTTP is accepted only for addresses on your LAN or VPN.

## Persistent display support

What the documentation research found so far (not yet verified on devices):

- **Android 16+** — Live Updates: a status-bar chip and a pinned card on the lock screen and in the shade. Android 17 adds a compact metric layout.
- **OPPO / OnePlus (ColorOS / OxygenOS 16+)** — Live Updates appear in Fluid Cloud / Live Alerts after you enable a per-app system toggle; the app will walk you through it.
- **Samsung (One UI 8 / 9)** — Live Updates are reported to reach the Now Bar.
- **Xiaomi, vivo, Honor, Huawei** — their private capsule APIs need vendor approval and are not supported; you still get the standard notification, plus the Live Update chip wherever the system shows it.
- **Every phone** — home-screen widget and Quick Settings tile.

Live Updates are used only while you run a live session, as Android's guidelines intend. The full survey is in [docs/research/persistent-display.md](docs/research/persistent-display.md); a per-device support matrix will replace this list once surfaces are verified on real hardware. Device reports are very welcome — use the **Persistent display report** issue form.

## Privacy

The hub secret is stored encrypted on the device, the app talks to no server other than your hub, and it contains no analytics or ads. Details: [docs/privacy.md](docs/privacy.md).

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md) and [AGENTS.md](AGENTS.md) (the project rules, for humans and coding agents alike). Everyone taking part agrees to the [Code of Conduct](CODE_OF_CONDUCT.md). Report security issues privately as described in [SECURITY.md](SECURITY.md).

## Acknowledgements

- [Token Monitor](https://github.com/Javis603/token-monitor) (MIT) defines the hub and its HTTP protocol. The display currency list and built-in exchange rates are adapted from its `src/shared/currency.js`.
- [Geist](https://github.com/vercel/geist-font) typeface (SIL Open Font License 1.1) and [Material Symbols](https://github.com/google/material-design-icons) icons (Apache License 2.0).
- Other community clients are listed in [docs/research/prior-art.md](docs/research/prior-art.md). This app is written from scratch; any code adapted from MIT-licensed projects is credited in the file and in the changelog.

## License

[MIT](LICENSE)
