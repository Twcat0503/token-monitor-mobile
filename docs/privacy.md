# Privacy

These are design commitments for the app. The app is not released yet; this page will be updated if an implementation detail changes, and every change is listed in the changelog.

## What the app stores on the device

| Data | Where | Why |
| --- | --- | --- |
| Hub URL | App-private storage | To connect to your hub |
| Hub secret | App-private storage, encrypted with an Android Keystore key | To authenticate to your hub |
| Last successful hub response (`/api/stats`) and when it was fetched | App-private storage | To show the last numbers on a cold start or while offline, and to feed widgets. Deleted when you disconnect or switch hubs; sample data is never stored |
| Display settings: currency, exchange rate, sample-data switch | App-private storage | Your preferences |
| Widget settings: the quota window each widget follows (provider and window name, plus a one-way digest of the hub's account key so the widget keeps following one of several accounts; never the key itself), and when the widget previews were last published | App-private storage | Your widget choices; removing a widget deletes its choice |
| Background refresh settings (on or off, interval, unmetered only) and when the last fetch failed, kept with a digest of the hub address, not the address | App-private storage | To refresh widgets on your schedule and to say on them that the last refresh failed; the failure mark is removed by the next successful fetch, a disconnect or a hub change |

Uninstalling the app or clearing its storage deletes all of it. Android cloud backup and device-to-device transfer are disabled for all app data, so a new phone needs the hub address and secret entered again.

## What the app sends, and to whom

- Only `GET` requests to the hub you configure, authenticated with your secret in a request header.
- Requests happen only while the app is open, when you tap a widget's refresh action, or on a background schedule if you turn one on (off by default; every 15 or 30 minutes or every hour, optionally only on unmetered networks, and skipped while no widget is placed).
- HTTPS is required, except for loopback, private-network and VPN (100.64.0.0/10) IP addresses you type yourself. Redirects are never followed, so the secret cannot be forwarded to another address.
- No analytics, advertising, crash-reporting or other third-party services. The app makes no network request to anyone except your hub. Exchange rates are built in or typed by you; the app never downloads them.

## What can appear outside the app

Persistent surfaces (notifications, Live Updates, OEM capsules, widgets, Quick Settings tile) show the numbers you choose, such as token totals or limit percentages, and the plan name your hub reports for an account (for example "Max"). They never show the hub URL, the secret, account emails, account names or device names.

Inside the app, the Limits screen and the widget's window picker show the account email (or account name) your hub reports, so several accounts of one provider can be told apart. Whether notifications are visible on the lock screen is controlled by Android's notification settings.

## Diagnostics

The app keeps no log files by default. If you export diagnostics to attach to a bug report, the export is generated on demand and redacted: URLs, secrets, emails, account keys and device names are replaced before you see or share it.
