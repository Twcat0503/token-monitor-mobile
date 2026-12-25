<p align="right"><strong>EN</strong> | <a href="./guide.zh-TW.md">繁中</a></p>

# User guide

How to set up Token Monitor Mobile and read what it shows. Something missing or unclear? [Tell us](../SUPPORT.md).

## How it works

```text
your computers ── report usage ──▶ your Token Monitor hub ◀── read only ── this app
```

- Token Monitor's desktop widget or headless agent runs on each computer and reports usage to your **hub**.
- The **hub** is a small server you run yourself, on your own machine (Node) or as a Cloudflare Worker. It merges the reports of all your computers.
- This app reads the hub with the same shared secret your computers use. It never writes to it.

## What you need

- A phone or tablet with Android 8.0 or later.
- A Token Monitor hub that your phone can reach, and its secret. The [upstream documentation](https://github.com/Javis603/token-monitor#readme) explains how to set one up.

No hub yet? You can still look around with sample data.

## Install

1. Open the project's [newest release](../../../releases/latest).
2. Under **Assets**, download the file that ends in `.apk` and open it.
3. The first time, Android asks you to allow your browser or file manager to install apps.

The app is not planned for Google Play. You can also [build it yourself](../CONTRIBUTING.md#development-setup); that version is signed with a different key, so uninstall it before you install a release.

Versions marked **Pre-release**, such as `v0.1.0-rc.1`, are for testing. They are signed with the same key, so a later version installs over them and keeps your settings. The app never offers you one as an update.

### Check the download

Android makes sure that an update is signed with the same key as the app you have. For the first install you can check the key yourself, with `apksigner` from the Android SDK:

```sh
apksigner verify --print-certs token-monitor-mobile-0.1.0.apk
```

The SHA-256 digest of the certificate must be this one. `apksigner` prints it in lower case and without colons.

```text
70:87:00:CE:59:39:B8:30:3C:66:02:88:05:BC:2F:DD:27:59:B7:D4:C0:A7:A0:EC:74:C5:52:0D:A5:B4:03:AF
```

### Updates

Releases can update themselves. Settings → Updates has:

- **Check for updates** asks GitHub for a newer version and shows what is new in it.
- **Download and install** fetches it, checks that the file is complete and signed with the same key, and hands it to Android. The first time, Android wants you to allow the app to install updates; the button leads to that page. Android closes the app while it installs, and live mode ends. Your hub, settings and widgets stay.
- **Check automatically** is off at first. Turned on, the app asks once a day at most, while it is open. A dot on the Settings icon says that an update waits; nothing is downloaded until you tap.

The section is missing in versions you built yourself, and when a store or an updater app installed the app.

## Connect your hub

1. Open the app and enter the **hub address**, for example `https://hub.example.com`.
2. Enter the hub's **secret**. It is stored encrypted on the phone. Never put it in the address.
3. Tap **Test and connect**. If something is wrong, the message says what; see [Troubleshooting](#troubleshooting).

To try the app without a hub, tap **Try with sample data**. You can switch sample data on and off later under Settings → Data.

Use `https://` wherever you can. Plain `http://` is accepted only for addresses in your own network or VPN. On Android 17 and later, the app asks for local network access when your hub is in your own network.

## Read the screens

| You see | It means |
| --- | --- |
| A large percentage at the top of Overview | The main window: what is left of the limit closest to running out. You can pin another one under Settings → Display → Overview layout → Main window |
| A bar with a dot on it | The bar is what is left of the limit; the dot marks how much of the period's time is left. A bar that ends before its dot means you are using the limit faster than time passes |
| The bar moves as a wave | Live mode is following this limit |
| Red with an exclamation mark | Almost used up: 20 % or less is left. You can change this to 10 or 30 % under Settings → Accounts → Low limit |
| Amber, or "as of …" | The data is older than it should be, or a computer has stopped reporting |
| "—" | Unknown. The hub did not send this value; it does not mean zero |

Providers limit usage by periods such as five hours, a day or a week. The app calls each of them a **window**; one account can have several.

### Model names

Tools can report one model under several names, such as `claude-opus-5` and `anthropic/claude-opus-5`. **Settings → Display → Model names** decides how the app lists them; names that are put together add up.

| Choice | What it does |
| --- | --- |
| Same as computers (default) | Uses the aliases and grouping from Token Monitor on your computers. For this, turn on **Model aliases and grouping** under **Additional sync** there. Until then, names stay as reported |
| Merge duplicates | Puts names together that differ only in spelling or in the provider before the `/` |
| Strip prefixes | The same, and drops the provider from every other name too |
| As reported | Every name as the tools report it |

You edit aliases on the computer; the app only reads them. They also apply with the second and third choice.

### Costs

Costs are estimates by the hub, in US dollars. Prices you set for a model in Token Monitor are already included. The app can show them in 14 currencies, at a built-in rate or one you enter. Balances and subscriptions stay in their own currency.

While the app is open it refreshes every 60 seconds; pull down to refresh at once. When the hub cannot be reached, the last figures stay on screen with their time.

### Look closer

- **Usage → Trends** shows 7, 30 or 90 days, how they compare with the same number of days before, and the tools and models of those days. Tap a tool or model for its own days, a bar or a calendar square for one day, and **Tokens** or **Estimated cost** to switch between the two.
- **Usage → Sessions** has a search field for titles, projects, tools and models. Under it you choose the order (newest, most tokens or highest cost) and a single tool.
- Rows with figures open a page with their details.

Usage that the hub cannot assign to a tool, model or project is listed as **Unattributed** or **No project**, so that the rows add up to the total.

## Make it yours

Everything here is in **Settings** and stays on the phone.

| To change | Go to |
| --- | --- |
| What Overview shows, in which order, and how many rows | Display → Overview layout. **Last 7 days**, **Projects** and **Sessions** are off at first |
| An account's nickname or plan, or whether it is shown | Accounts → Manage accounts. Tap the account to choose which of its limits are shown; hidden ones leave Overview, Limits and the widgets |
| How accounts are labelled | Accounts → Account label: nicknames only, or plans only, if you do not want to see email addresses |
| Theme, language, token units, percentages as left or used | Display |
| Colors taken from your wallpaper (Android 12 and later, off at first) | Display → Wallpaper colors. Widgets and the live notification keep the app's own colors |
| Currency and exchange rate | Currency |
| Everything back to the start | Restore defaults. Your hub and widgets stay |

## Live mode

Live mode follows one window in real time and keeps it in a notification while you use other apps.

1. Tap the live mode icon in the top bar.
2. Choose what to follow: a window, or **Token speed only** (below).
3. Choose what to show first, or which speed to show, and when to end: when the window resets (if that is within 12 hours), or after 1, 3 or 8 hours.
4. Tap **Start**.

It ends by itself, when you tap **Stop**, or when you swipe the notification away. It never starts or resumes on its own.

**Quick Settings tile:** the **Live mode** tile starts live mode with what you followed last and for the same length, and stops it again, without opening the app. On Android 13 and later, add it from the live mode screen under **On this phone**. On older versions, open Quick Settings, tap the pencil and drag the tile in. When live mode cannot start that way, for example because notifications are off or that window is gone, the tile opens the live mode screen instead.

**Shown first** decides what leads the notification and stands in the status bar. You can change it while live mode runs:

- **Quota**: what is left of the window, or what is used, as you chose for the rest of the app.
- **Output speed**: output tokens per second.
- **Token burn**: all tokens per minute, cached input included.

Both speeds are the latest reading. They come from work the hub has timed, so a reading appears when a reply is finished, not while it is being written. After 3 minutes without a new one, the notification goes back to the quota. A computer set to upload every 10 minutes or more gives a reading only that often. When a window is almost used up, that always comes first in the notification's text.

**Token speed only** follows no window. While a model works, the notification and the status bar show the speed and nothing else. A few seconds after the work ends, or while a tool waits for your answer, the speed is gone from the status bar and the lock screen. Tools that do not report when they are done keep it for up to 3 minutes. One quiet notification stays in the notification shade, because Android requires one as long as live mode runs; on Android 15 and earlier its icon may stay in the status bar too. Swiping it away ends live mode.

**Where the speed comes from:** while live mode runs, its screen lists every computer at work and the models on it, each with its own speed. The speeds of several computers add up. The speed of one computer is the average over the replies it is working on, so its models do not add up to it.

**How it is shown** has a setting for each part, and you can change them while live mode runs:

| Setting | What it does | At first |
| --- | --- | --- |
| Models | Names the models at work in the notification, the fastest first | On |
| Computers | Names the computers at work, with their speeds when there are several. Anyone who sees your notifications can read these names. While it is off, the notification only says how many computers are added up | Off |
| Both speeds | Shows output speed and token burn together, the one you chose first | Off |
| Computers counted | Adds up all computers, takes the fastest at the moment, or follows a single one | All |
| Between replies | How long the last speed stays while a session is still at work: 8 or 30 seconds, 1 or 3 minutes. It is never shorter than "After the work" | 3 minutes |
| After the work | How long it stays once every session has finished its turn, with the same choices | 8 seconds |

When live mode follows a window, the notification has no room for names or a second speed, so only **Computers counted** and **Between replies** are offered, once a speed is shown first.

**Icon**, under **On this phone**, is the mark in the notification, the status bar and your phone maker's capsule: a clock, the live sign, lightning, a gauge or the app's logo.

Some things are up to Android and the phone maker, and no app can change them:

- The status bar and the capsule hold about seven characters beside the icon, so they show one speed and no names.
- Expanded, a Live Update has three lines of text. With more computers or models than that, each computer gets one line with its fastest model, and the last line says how many are left out.
- The color of the icon, and the size, shape and animation of the capsule.

On Android 16 and later the notification can also show in the status bar and in your phone maker's capsule. Many phones keep this off for new apps. The live mode screen tells you whether it is on, names the switch and opens the page it is on.

## Widgets

Long-press your home screen, choose widgets, and look for Token Monitor Mobile.

| Widget | Default size | Shows |
| --- | --- | --- |
| Quota window | 2×2 | One window: what is left and when it resets. Follows the one with the least left, or one you choose |
| All windows | 4×2 | Every window in the order it resets |
| Today's usage | 2×1 | Today's tokens and cost, and this month's on larger sizes |
| Summary | 4×2 | The window with the least left, today's usage and how many computers are reporting |

All of them can be resized. Widgets show the last data the app has fetched, and say from when it is. To keep them current while the app is closed, turn on **Settings → Widgets → Background refresh** (every 15 or 30 minutes or every hour, off by default). The refresh icon on larger widgets fetches once.

## Supported phones

The app and its widgets need Android 8.0. How live mode looks depends on the system:

| System | Live mode shows in | Checked on a real phone |
| --- | --- | --- |
| Android 8 to 15 | An ordinary ongoing notification | Not yet |
| Android 16 and later | The status bar and lock screen | Not yet, apart from the systems below |
| OPPO, ColorOS 16 and later | Fluid Cloud, after you turn on a switch for the app | Yes, on ColorOS 17 |
| OnePlus, OxygenOS 16 | Live Alerts, after you turn on a switch for the app | Not yet |
| Samsung, One UI 8 and later | Reported to reach the Now Bar | Not yet |
| Xiaomi, vivo, Honor, Huawei | An ordinary notification, and the status bar where the system shows Live Updates. Their own capsules need approval from the maker | Not yet |

On ColorOS the system pauses the app while the screen is off; the figures catch up shortly after you turn it on.

Tried it on your phone? A [persistent display report](../SUPPORT.md) helps fill this table. The sources behind it are in the [persistent display survey](research/persistent-display.md).

## Troubleshooting

| Message or problem | What to do |
| --- | --- |
| "The hub could not be reached" | Check the address, and that the phone is on the right network or VPN |
| "The hub rejected this secret" | Enter the secret again. It is the one your computers use |
| "The hub has no secret set" | Set a secret on the hub first; without one it refuses data requests |
| "This address is not a Token Monitor hub" | Another service answers at this address. Check the port and path |
| "The hub redirects elsewhere" | Enter the address it redirects to. The app does not follow redirects, to protect your secret |
| "Public addresses need https://" | Set up HTTPS for the hub, or reach it through your network or VPN |
| "Secure connection failed" | The hub's HTTPS certificate is invalid or has expired |
| "Local network access is off" | Allow "Nearby devices" for the app in Android's settings, under its permissions |
| "Only letters without accents, digits and symbols work" | Copy the secret again without the spaces or line breaks around it, or type it |
| "Signed with a different key, so it was not installed" | The file is not from this project, or your copy of the app is not. Do not install it by hand; look at the release page first |
| Live mode ends early | Allow background activity for the app in Android's settings; some phones close apps in the background |
| Widgets show old figures | Turn on background refresh, or tap a widget to open the app |
| A provider is missing | Limits hides providers that are not set up; the switch at the end of the page shows them. Also check Settings → Accounts → Manage accounts for hidden accounts and limits |

### Report a problem

**Settings → About → Diagnostics** writes a report you can attach to a bug report: the app and Android version, the phone model, your display and refresh settings, how Android treats the app in the background, and what the app logged since it started. It leaves out your hub's address, the secret, emails, account keys, and every figure and name from your hub. Nothing is sent on its own: read the report first, then share or copy it.

Still stuck? See [Support](../SUPPORT.md), and remove addresses, secrets, emails and device names from anything you post.

## Privacy in short

The app talks to your hub and, when you check for an update, to GitHub, which learns nothing about your hub. It has no analytics, ads or crash reporting, and is left out of Android backups. Widgets and notifications never show your hub's address or account emails, and the live notification names your computers only if you turn that on. The details are in [Privacy](privacy.md).
