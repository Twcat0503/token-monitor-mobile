# Privacy

These are design commitments for the app. The app has no stable release yet; this page will be updated if an implementation detail changes, and every change is listed in the changelog.

## What the app stores on the device

| Data | Where | Why |
| --- | --- | --- |
| Hub URL | App-private storage | To connect to your hub |
| Hub secret | App-private storage, encrypted with an Android Keystore key | To authenticate to your hub |
| Last successful hub response (`/api/stats`), when it was fetched, and the model names your computers share | App-private storage | To show the last numbers on a cold start or while offline, and to feed widgets. Deleted when you disconnect or switch hubs; sample data is never stored |
| Display settings: currency, exchange rate, sample-data switch, account note, the "almost used up" threshold, theme, token units, percentages, the Usage tab's page, period, trend range and metric, and the Overview layout (including the board's pinned window, named like a widget's, never by account key). The app language is kept by Android's per-app language setting | App-private storage | Your preferences; Settings → Restore defaults clears them (except sample data) together with the account choices |
| Account choices: the nickname and plan you typed for an account and whether it is hidden, keyed by the provider and a one-way digest of the hub's account key (never the key) | App-private storage | To show your own names and hide accounts; never sent to the hub |
| Widget settings: the quota window each widget follows (provider and window name, plus a one-way digest of the hub's account key so the widget keeps following one of several accounts; never the key itself), and when the widget previews were last published | App-private storage | Your widget choices; removing a widget deletes its choice |
| Background refresh settings (on or off, interval, unmetered only) and when the last fetch failed, kept with a digest of the hub address, not the address | App-private storage | To refresh widgets on your schedule and to say on them that the last refresh failed; the failure mark is removed by the next successful fetch, a disconnect or a hub change |
| Updates: whether the automatic check is on, when GitHub was last asked, and the description of a newer version it named | App-private storage | To ask at most once a day and to keep an update on offer. A downloaded update is deleted once Android has it, or when the download fails |

Uninstalling the app or clearing its storage deletes all of it. Android cloud backup and device-to-device transfer are disabled for all app data, so a new phone needs the hub address and secret entered again.

## What the app sends, and to whom

- To the hub you configure: only `GET` requests, authenticated with your secret in a request header.
- To GitHub: requests for the newest release of this app, only when you tap "Check for updates" or "Download and install", or once a day at most while the app is open if you turn on "Check automatically" (off by default). They carry nothing about you, your phone or your hub, and use a separate connection that has no access to the hub's address or secret. As with any request, GitHub sees your network address and the time. Versions you build yourself never contact GitHub.
- Requests to the hub happen only while the app is open, while a live session you started runs (it keeps one connection to `/api/stats/stream` open, polls `/api/stats` when that fails, and ends at the time you chose), when you tap a widget's refresh action, or on a background schedule if you turn one on (off by default; every 15 or 30 minutes or every hour, optionally only on unmetered networks, and skipped while no widget is placed). Daily History (`/api/history`) is requested only while the Trends page or a day's detail is on screen, and the subscription list (`/api/subscriptions`) only while Limits is; both are kept in memory only. The model names your computers share (`/api/sync/settings/modelAliases`) are requested when the hub says they changed, and kept with the last snapshot.
- HTTPS is required, except for loopback, private-network and VPN (100.64.0.0/10) IP addresses you type yourself. The hub's redirects are never followed, so the secret cannot be forwarded to another address.
- No analytics, advertising, crash-reporting or other third-party services. The app makes no network request to anyone else. Exchange rates are built in or typed by you; the app never downloads them.

## What can appear outside the app

Persistent surfaces (notifications, Live Updates, OEM capsules, widgets, Quick Settings tile) show the numbers you choose, such as token totals or limit percentages, the plan name your hub reports for an account (for example "Max") or the one you typed, and a nickname you gave an account. The live mode notification shows one window's name, what is left, its reset time, that account label and, if you choose it, the token speed of all your computers together. They never show the hub URL, the secret, account emails or account names from the hub, or device names.

Inside the app, the Limits screen, the accounts settings and the widget's window picker show the account email (or account name) your hub reports, so several accounts of one provider can be told apart. Settings → Accounts → Account note can limit this to your nicknames or to plans only; the accounts settings list still shows what the hub sends, so you can tell which account you are naming. Whether notifications are visible on the lock screen is controlled by Android's notification settings. A live session itself is not stored: closing the app's process ends it.

## Diagnostics

The app keeps no log files. A diagnostics export for bug reports is planned and not built yet: it will be generated on demand and redacted, with URLs, secrets, emails, account keys and device names replaced before you see or share it.
