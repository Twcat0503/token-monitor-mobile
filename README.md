<p align="right"><strong>EN</strong> | <a href="./README.zh-TW.md">繁中</a></p>

# Token Monitor Mobile

An unofficial Android app for [Token Monitor](https://github.com/Javis603/token-monitor). It answers one question at a glance: how much of my AI plans is left, and when does it come back?

Token Monitor collects the usage of AI coding tools on your computers and brings it together in a hub that you run yourself. This app reads that hub and shows the numbers on your phone. It only reads: it never changes anything on the hub and collects nothing on the phone. The only other server it contacts is GitHub, when you check for an app update.

> [!NOTE]
> There is no stable release yet. The [user guide](docs/guide.md) explains what you need and how to try the app today.

## Features

- **Overview** — the limit closest to running out, every other limit in the order it resets, and today's tokens and estimated cost. You choose the sections and their order.
- **Usage** — where the tokens went, by tool, model, project and session, with daily trends, a 12-month calendar and output speed.
- **Limits** — every provider account with its usage windows and reset times, balances and spend limits, and the subscriptions recorded on your hub.
- **Devices** — which computers are reporting and which have stopped.
- **Live mode** — follow one limit in real time from a notification, for as long as you choose, with what is left or the current token speed up front. On Android 16 and later it also shows in the status bar, on the lock screen, and in the phone maker's capsule where the system allows it.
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
