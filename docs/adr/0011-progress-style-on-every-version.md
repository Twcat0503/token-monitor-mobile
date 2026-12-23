# ADR-0011: One progress bar for the live notification on every Android version

- Status: Accepted
- Date: 2026-12-23
- Supersedes: the "Live notification" table of [ADR-0004](0004-persistent-surface-adapters.md) (the rest of ADR-0004 stays)

## Context

ADR-0004 planned three looks for the live notification: `MetricStyle` with up to three figures on API 37, `ProgressStyle` on API 36, and plain text below. That was before either style had been seen on a phone, and before live mode was built.

What was learned since ([survey, section 5.1](../research/persistent-display.md)):

- On ColorOS 17.0.1 (API 37) both styles are promoted, and the capsule looks the same with either: the icon and the short critical text.
- The `MetricStyle` card shows labels large and values small, and cuts the labels at the column edge ("Session (%", "Weekly (%").
- The `ProgressStyle` card shows the title, one line of text and a wide bar. Two segments mark the threshold with a thin break.
- Live mode follows **one** window. Its share, its threshold and its reset time are one figure, one bar and one line of text, not three metrics of equal weight.

## Decision

| Device | Rendering |
| --- | --- |
| API 36 and later | `NotificationCompat.ProgressStyle` with two segments that meet at the threshold, short critical text, promotion requested |
| API 26 – 35 | The same ongoing notification with `BigTextStyle` and a plain progress bar |

A figure without a share, or a window that has gone, shows the text without a bar.

`MetricStyle` is not used in the app. The debug-only probe keeps posting it, so that other phones can still be compared.

## Consequences

- One look to design, translate and test from API 36 on, and the same content below it.
- The bar shows what the app shows everywhere else: what is left, and where "almost used up" begins.
- Several windows side by side in one notification are not possible. The widgets show that.
- One UI 9 reportedly puts `MetricStyle` notifications in the Now Bar without a switch. If a device report shows that `ProgressStyle` is left out there, this decision needs another look.

## Alternatives considered

- **`MetricStyle` on API 37 as planned.** Cut labels and small values on the only system it was checked on, for figures live mode does not have.
- **`MetricStyle` on some phone makers only.** Two looks to keep in step, without a device that needs it.
- **Three windows as metrics.** It turns a session about one window into the ambient overview that Android's guidelines ask not to promote.
