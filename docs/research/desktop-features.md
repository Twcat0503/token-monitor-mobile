# What the desktop app offers, and what the phone takes over

Which features, displays and settings [Token Monitor](https://github.com/Javis603/token-monitor)'s desktop app has, which of them this app has too, and what `v0.2.0` adds.

- Read at upstream commit `fd8d234e` (`v0.113.0`), 2026-12-24: the texts and settings in `src/electron/renderer/`, the documents in `docs/`, and the published screenshots.
- The hub's side of each feature is in [hub-api.md](hub-api.md). Between the commit that document pins and this one, the endpoints the app reads did not change in a way that matters to it.
- "Phone" is what this app does. A feature is only taken over when the hub already sends what it needs, because the phone collects nothing and writes nothing ([ADR-0003](../adr/0003-read-only-hub-client.md)).

## Features and displays

| Desktop | Phone in `v0.1.0` | Decision |
| --- | --- | --- |
| Total tokens and cost with period buttons: day, yesterday, week, 7 days, 30 days, month, total | Today, this month, all time; 7, 30 and 90 days on Trends | **`v0.2.0`**: the ranges on Trends also list their tools and models |
| Trends filtered by one tool or one model | Whole days only; a day's detail names its tools and models | **`v0.2.0`** |
| Change against the time before | No | **`v0.2.0`**: a Trends range against the same number of days before it |
| Trends as a candlestick chart, or stacked by tool with a colour each | One bar per day in ink | No. The design has no colour per vendor, and the filter answers the same question |
| Sessions: search by title, tool, model or ID; filter by tool; sort | Newest first only | **`v0.2.0`** |
| Projects, devices and tools that unfold their parts in place | A detail page for each tool, model, project, session and day | Have it |
| Limits: one or several accounts, reset times, a tick for the time left | Have it, plus balances, grants and spending | Have it |
| History of a limit's use | No | Not possible: the desktop keeps it in its own files and the hub does not send it |
| Subscriptions: monthly total, next charge, how many times the price was used | Have it | Have it |
| Subscriptions: calendar, sorting, spending per year | No | Later |
| Live token speed, per second or per minute | In live mode's notification | Have it |
| Service status pages, updates of the tools, Discord, plugins | No | Out of scope: other network peers, or things only a computer can do |

## Settings

| Desktop | Phone in `v0.1.0` | Decision |
| --- | --- | --- |
| Home: which modules show, their order, how many rows each | Have it for windows, today, this month and all time, models, tools | **`v0.2.0`** adds projects, sessions and the last 7 days |
| Limits: which windows of an account show | A whole account can be hidden | **`v0.2.0`**: single windows too |
| Limits as rows, as text or as bars | Have it | Have it |
| Tools: hide, pin, reorder | Ranked by tokens or cost | Later, if asked for: hiding a tool makes lists disagree with their totals |
| Theme, language, currency and rate, token units, used or left, low-limit threshold | Have it | Have it |
| Exact or short token figures | Short | Later: exact figures need wider columns in every list and widget |
| Text size, reduced motion | Android's own settings | Have it |
| Window size, transparency, tray icon, floating bubble | Widgets, live mode | Not on a phone |
| Diagnostic report without private values, to attach to an issue | No | **`v0.2.0`** |

## Texts

The desktop's settings use labels of two to eight Chinese characters, and at most one short sentence below them. The phone's explained more than that: some rows had three sentences. `v0.2.0` keeps to this:

- A label says what the setting is. A second line shows its value, or what a switch does when the label cannot.
- One sentence each, without "please", and without repeating the label.
- What a user must know before a choice stays: what leaves the phone, what is deleted, what uses battery.
- Errors keep both parts, what happened and what to do, because they are read when something is wrong.
- Details move to the [user guide](../guide.md).
