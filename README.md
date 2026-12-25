<p align="right"><strong>EN</strong> | <a href="./README.zh-TW.md">繁中</a></p>

# Token Monitor Mobile

An unofficial Android app for [Token Monitor](https://github.com/Javis603/token-monitor). It answers one question at a glance: how much of my AI plans is left, and when does it come back?

Token Monitor collects the usage of AI coding tools on your computers and brings it together in a hub that you run yourself. This app reads that hub and shows the numbers on your phone. It only reads: it never changes anything on the hub and collects nothing on the phone. The only other server it contacts is GitHub, when you check for an app update.

> [!NOTE]
> Download the app from the [Releases page](../../releases/latest). The [user guide](docs/guide.md) explains what you need and how to install it.

<p align="center">
  <img src="docs/images/en/overview.png" width="30%" alt="Overview: 18% of a limit left, when it resets, and the other limits below">
  <img src="docs/images/en/trends.png" width="30%" alt="Usage, Trends: tokens and cost of 30 days, a bar for each day, and the tools used in them">
  <img src="docs/images/en/limits.png" width="30%" alt="Limits: each account's windows, credits and subscription">
</p>
<p align="center">
  <img src="docs/images/en/widgets.png" width="45%" alt="Two home-screen widgets: all limits, and a summary with today's tokens and cost">
  <img src="docs/images/en/live.png" width="45%" alt="Live mode's notification: 18% left and when it resets, with a bar and a Stop button">
</p>
<p align="center"><sub>Overview, trends, limits, two of the four widgets, and the live notification, with the app's sample data.</sub></p>

## Features

- **Overview** — the limit closest to running out, every other limit in the order it resets, and today's tokens and estimated cost. You choose the sections and their order, and which accounts and limits to show.
- **Usage** — where the tokens went, by tool, model, project and session, with search, daily trends for everything or a single tool or model, a 12-month calendar and output speed.
- **Limits** — every provider account with its usage windows and reset times, balances and spend limits, and the subscriptions recorded on your hub.
- **Devices** — which computers are reporting and which have stopped.
- **Live mode** — follow one limit in real time from a notification, for as long as you choose, with what is left or the current token speed up front. Or follow the token speed alone, shown only while a model works, with the models and, if you want, the computers behind it. On Android 16 and later it also shows in the status bar, on the lock screen, and in the phone maker's capsule where the system allows it. A Quick Settings tile starts and stops it.
- **Widgets** — four home-screen widgets: one limit, all limits, today's usage, and a summary.
- **Honest numbers** — the app always says how old its figures are, and a value the hub did not send is shown as unknown, never as zero.
- **Updates** — the app can check GitHub for a newer version, and download and install it when you tap.
- **Made to fit** — English and Traditional Chinese, light and dark, 14 display currencies, phones and tablets, and sample data for trying the app without a hub.

## Acknowledgements

- [Token Monitor](https://github.com/Javis603/token-monitor) (MIT) defines the hub and its protocol. The currency list, the built-in exchange rates, and the rules for model names and token speed are adapted from it.
- [Geist](https://github.com/vercel/geist-font) typeface (SIL Open Font License 1.1) and [Material Symbols](https://github.com/google/material-design-icons) icons (Apache License 2.0).
- [Other community clients](docs/research/prior-art.md) that showed what is possible. This app is written from scratch.

## Open source

Released under the [MIT License](LICENSE). This project is not affiliated with or endorsed by the Token Monitor project.

Contributions and device reports are welcome: start with [CONTRIBUTING.md](CONTRIBUTING.md). Everything else, from setup to design decisions, is listed in the [documentation index](docs/README.md).
