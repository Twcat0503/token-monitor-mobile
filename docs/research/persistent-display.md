# Persistent display survey

| | |
| --- | --- |
| Last reviewed | 2026-12-05; sections 5.1 (Fluid Cloud) and 6 on 2026-12-23; live mode with the token speed only (sections 1 and 5.1) on 2026-12-25 |
| Scope | Ways a sideloaded third-party Android app can keep a small summary visible: Live Updates, ongoing notifications, OEM capsules and islands, widgets, Quick Settings tiles, lock screen / AOD |
| Hardware checks | ColorOS 17.0.1 / Android 17 (API 37), international build |
| Decision record | [ADR-0004](../adr/0004-persistent-surface-adapters.md) |

## Evidence levels

Every claim carries one of these labels. Upgrade a label only with new evidence, and add the date.

| Label | Meaning |
| --- | --- |
| **device-verified** | Verified by this project on real hardware; the entry names the system version and API level |
| **community-device** | A public device report by someone else (GitHub issue / code with logs) |
| **emulator-verified** | Verified by this project on a named Android emulator image; says nothing about OEM builds |
| **official-doc** | Google or OEM developer documentation |
| **secondary** | News, forums, third-party vendor docs (for example cloud-push providers) |
| **unknown** | Could not be confirmed; listed under open questions |

Device-verified results so far: widgets and the Quick Settings tile on ColorOS (section 3), and Live Updates in Fluid Cloud (section 5.1). The verification backlog is at the end.

## Summary for a sideloaded app

| Surface | Usable without OEM approval? | Requirements | Plan |
| --- | --- | --- | --- |
| Standard ongoing notification | Yes | `POST_NOTIFICATIONS` (API 33+); user can dismiss it on API 34+ | Universal fallback |
| Android Live Update (promoted ongoing) | Yes | API 36+ (full support from 36.1); `POST_PROMOTED_NOTIFICATIONS`; eligibility rules; per-app user toggle | Primary surface during live mode |
| OPPO / OnePlus Fluid Cloud, Live Alerts | Yes on ColorOS / OxygenOS 16+, through standard Live Updates (device-verified on ColorOS 17, 2026-12-06) | Per-app toggle 「流體雲顯示即時活動」, off by default for sideloaded apps | Same code as Live Updates + guidance screen |
| OPPO private Fluid Cloud / Seedling / Breeno cards | No | Partner status, OPPO push, store listing | Not implemented |
| Samsung Now Bar / Live Notifications | Probably, through standard Live Updates (One UI 8+); MetricStyle reported to appear automatically on One UI 9 | Possibly a developer option on One UI 8 betas | Same code; guidance if not promoted |
| Xiaomi focus notification / Super Island (private) | No | Developer verification, published app, scene review, OAID allowlist | Not implemented; rely on standard Live Updates if HyperOS maps them (unconfirmed) |
| vivo Atomic Island (private) | No | vivo push SDK + email application | Not implemented |
| Honor capsule | Unclear | No public third-party API found | Rely on standard Live Updates (one community report) |
| Huawei Live Window (HarmonyOS 4, APK) | No | AppGallery Connect permission, fixed scenes | Not implemented |
| HarmonyOS NEXT / 5 / 6 | Not applicable | Cannot run APKs | Out of scope |
| Home-screen widget (AppWidget / Glance) | Yes | Background refresh ≥ 15 min via WorkManager | Secondary surface |
| Quick Settings tile | Yes | Visible only when the shade is open | Live mode toggle with a subtitle |
| Lock-screen widgets (ColorOS 16) | No | System widgets only | Not applicable |
| Always-on display | No direct API | Live Updates / MetricStyle may appear on AOD (Pixel) | Comes for free where supported |

## 1. Android Live Updates (AOSP)

### Eligibility

All conditions must hold ([official-doc](https://developer.android.com/develop/ui/views/notifications/live-update), read 2026-12-05):

- Style is standard, `BigTextStyle`, `CallStyle`, `ProgressStyle` or `MetricStyle`.
- The manifest declares `android.permission.POST_PROMOTED_NOTIFICATIONS` (protection level `normal|appops`, in addition to `POST_NOTIFICATIONS` — [official-doc](https://developer.android.com/reference/android/Manifest.permission)).
- The notification requests promotion: `NotificationCompat.Builder.setRequestPromotedOngoing(true)` or the `EXTRA_REQUEST_PROMOTED_ONGOING` extra.
- It is ongoing (`FLAG_ONGOING_EVENT`) and has a content title.
- It has no custom `RemoteViews`, is not a group summary, is not colorized, and its channel is not `IMPORTANCE_MIN`.
- "OEMs can enforce additional criteria."

### Detecting promotion

- `FLAG_PROMOTED_ONGOING` (`0x00040000`) is set by the system, never by the app; read it from the posted notification ([official-doc](https://developer.android.com/reference/android/app/Notification)).
- `Notification.hasPromotableCharacteristics()` ignores user preferences; `false` means it will never be promoted.
- `NotificationManager.canPostPromotedNotifications()` reflects the per-app user toggle.
- Device check during development: `adb shell dumpsys notification --noredact` and look for `PROMOTED_ONGOING` in the flags (community-device, see OPPO below).

### Sending the user to the toggle

The documentation is inconsistent: the Live Updates guide names `Settings.ACTION_MANAGE_APP_PROMOTED_NOTIFICATIONS`, but the Settings reference only has `Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS` (`"android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS"`, input `EXTRA_APP_PACKAGE`, "a matching Activity may not exist") ([official-doc](https://developer.android.com/reference/android/provider/Settings)). `NotificationManagerCompat` points to the latter, and a community device report on ColorOS 17 used it successfully. Try in order, each guarded: `ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS` → `ACTION_APP_NOTIFICATION_SETTINGS` → `ACTION_APPLICATION_DETAILS_SETTINGS`.

### API levels and AndroidX

| API | Since |
| --- | --- |
| `Notification.ProgressStyle`, `setShortCriticalText`, `FLAG_PROMOTED_ONGOING`, `hasPromotableCharacteristics()`, `canPostPromotedNotifications()`, `ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS` | API 36 |
| `setRequestPromotedOngoing`, `EXTRA_REQUEST_PROMOTED_ONGOING`, `POST_PROMOTED_NOTIFICATIONS` | API 36.1 (Android 16 QPR1) — from reference metadata and one secondary source |
| `Notification.MetricStyle`, semantic style annotations | API 37 |
| AndroidX `NotificationCompat` promotion + `ProgressStyle` | `androidx.core` 1.17.0 |
| AndroidX `NotificationCompat.MetricStyle` | `androidx.core` 1.19.0 (latest stable 1.19.1, 2026-09-23) |

Sources: [Notification.Builder reference](https://developer.android.com/reference/android/app/Notification.Builder), [androidx.core releases](https://developer.android.com/jetpack/androidx/releases/core) (official-doc). A community report shows the compat extra working on an SDK 36 ColorOS build.

### Where it appears and the status-bar chip

- Top of the notification shade (expanded, cannot be collapsed), lock screen, status-bar chip; the Settings constant also mentions always-on displays (official-doc).
- Chip: max 96 dp wide; text under 7 characters is shown in full; if less than half fits, only the icon is shown. Priority: `setShortCriticalText` > MetricStyle critical metric > `when` / chronometer ([official-doc](https://developer.android.com/reference/androidx/core/app/NotificationCompat.Builder)).
- A countdown can be shown without updates via `setWhen(reset)` + `setUsesChronometer(true)` + `setChronometerCountDown(true)`, but only when no short critical text is set.

- **emulator-verified** 2026-12-25 (Android 17, API 37): an expanded Live Update with `BigTextStyle` shows the title, the sub text and three lines of text. A fourth line is cut off without a mark, so the app puts what matters into three.
- **emulator-verified** 2026-12-25 (Android 17, API 37): one notification can leave and enter the status bar while its foreground service runs. Posted again without the promotion request it lost `PROMOTED_ONGOING` and its chip, and posted again with the request it got both back. With `VISIBILITY_SECRET` and an `IMPORTANCE_LOW` channel it also left no icon in the status bar meanwhile.

### Styles relevant to a usage meter

- **ProgressStyle** (API 36): coloured segments, milestone points, tracker icon; compat falls back to the default look below 36 ([official-doc](https://developer.android.com/develop/ui/views/notifications/progress-centric)).
- **MetricStyle** (API 37): up to three metrics (label, value, optional unit; fixed int/float/text/date/time or time difference) and up to three actions; a promoted MetricStyle may omit the title; one metric can be marked critical for the chip ([official-doc](https://developer.android.com/develop/ui/views/notifications/metric-style)). Below API 37 the compat style renders as standard content text.
- **Semantic colors** (API 37): `INFO`, `SAFE`, `CAUTION`, `DANGER` annotations for notifications, metrics and progress parts ([official-doc](https://developer.android.com/about/versions/17/features)).

### Usage guidelines

Live Updates are for ongoing, user-initiated, time-sensitive activities. Ads, promotions, chat, alerts and *ambient information* are listed as inappropriate; a user explicitly starting to follow a background event (a sports score) is acceptable with an Unpin action; dismissed Live Updates must not be reposted (detect with `setDeleteIntent`) ([official-doc](https://developer.android.com/develop/ui/views/notifications/live-update)).

Project interpretation (not an official statement): an always-on usage meter is ambient information. A live session the user starts, that ends on its own, and that offers Stop / Unpin fits the guidelines. Promote only during live mode.

## 2. Foreground services and background limits

| Topic | Finding | Source |
| --- | --- | --- |
| `dataSync` type | 6 h of background runtime per 24 h shared by all dataSync services (target 35+); `onTimeout` must stop within seconds; cannot start from `BOOT_COMPLETED` (target 35+) | [official-doc](https://developer.android.com/develop/background-work/services/fgs/timeout) |
| `specialUse` type | For valid use cases not covered by other types; needs `FOREGROUND_SERVICE_SPECIAL_USE` and a `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` property (used by Play review); no timeout listed | [official-doc](https://developer.android.com/develop/background-work/services/fgs/service-types) |
| Other types | `shortService` ≈ 3 min; `remoteMessaging` and `connectedDevice` do not fit semantically | official-doc (same page) |
| Starting from background | Not allowed (target 31+) except listed cases: user interaction with a notification, widget or activity; battery-optimization exemption; and others. A Quick Settings tile click is **not** listed, but the system allows it: see the tile checks in section 3 | [official-doc](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start) |
| Dismissal | Since API 34 users can swipe away ongoing FGS notifications (except on the lock screen / Clear all) | [official-doc](https://developer.android.com/about/versions/14/behavior-changes-all) |
| Exact alarms | On API 31 to 33 an app targeting 31+ needs `SCHEDULE_EXACT_ALARM` for every exact alarm, also for `setExact` with an `OnAlarmListener`; without it the call throws `SecurityException` and the app dies. From API 34 listener alarms are exempt. Inexact alarms never need it | AOSP `AlarmManagerService.java` at `android-12.0.0_r1`, `android-13.0.0_r1` and `android-14.0.0_r1` (read 2026-12-23); the crash was seen on an API 31 emulator |
| Collapsed progress notification | From Android 12 on, the collapsed standard template shows the title and the bar and leaves the text out; Android 8 and 11 opened it expanded. The app adds the leading figure to the collapsed title there | Seen on API 26, 30, 31 and 35 emulators, 2026-12-23 |
| Jobs + FGS | Since API 16, jobs running alongside an FGS still obey job runtime quotas | [official-doc](https://developer.android.com/about/versions/16/behavior-changes-all) |

## 3. Widgets and Quick Settings tile

- `updatePeriodMillis` below 30 minutes is not honoured; set it to `0` and schedule WorkManager instead ([official-doc](https://developer.android.com/develop/ui/views/appwidgets/advanced)). Periodic work has a 15-minute minimum ([official-doc](https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work)).
- Glance `update` / `updateAll` can be called from anywhere while the app is awake; avoid minute-level updates when it is not ([official-doc](https://developer.android.com/develop/ui/compose/glance/glance-app-widget)).
- Android 17 (target 37): total bitmap memory in `updateAppWidget` above roughly 6 × screen width × height bytes throws `IllegalArgumentException` — keep widget layouts bitmap-free ([official-doc](https://developer.android.com/about/versions/17/behavior-changes-17)).

Glance specifics, checked 2026-12-05 for the Phase 4 widget plan:

| Topic | Finding | Source |
| --- | --- | --- |
| Version | `androidx.glance` 1.2.0 is the stable release (2026-08-26); generated-preview APIs arrived in 1.2.0-alpha01; library `minSdk` is 23 | [official-doc](https://developer.android.com/jetpack/androidx/releases/glance) |
| Fonts | Only system font families; fonts bundled in the app are not supported. `TextStyle` has no letter spacing and no font feature settings, so no tabular figures | [official-doc](https://developer.android.com/develop/ui/compose/glance/build-ui), [official-doc](https://developer.android.com/reference/kotlin/androidx/glance/text/TextStyle) |
| Corners | Android 12+ exposes `system_app_widget_background_radius` (at most 28 dp); inner radius is that value minus the widget padding. `GlanceModifier.cornerRadius` works only on API 31+; older versions need a drawable background | [official-doc](https://developer.android.com/develop/ui/views/appwidgets/enhance) |
| Sizes | Set `targetCellWidth` / `targetCellHeight` (Android 12+) and `minWidth` / `minHeight`; sizes round up to whole cells; the container fills its bounds without extra padding. The docs disagree on `SizeMode`: one page says `Responsive` performs better, the previews page says to prefer `Exact` | [official-doc](https://developer.android.com/develop/ui/views/appwidgets/layouts), [official-doc](https://developer.android.com/design/ui/mobile/guides/widgets/sizing), [official-doc](https://developer.android.com/develop/ui/compose/glance/generated-previews) |
| Picker previews | Android 15+ generated previews come from `providePreview` and `setWidgetPreviews`, rate-limited to about two calls per hour; `previewLayout` covers Android 12–14 and `previewImage` older versions | [official-doc](https://developer.android.com/develop/ui/compose/glance/generated-previews) |
| Theme | The default `GlanceTheme` uses dynamic color on Android 12+; fixed colors need `ColorProviders(light, dark)` or per-element day / night colors | [official-doc](https://developer.android.com/develop/ui/compose/glance/theme) |
| Background limits | Widget receivers have the 10-second broadcast limit, so long work goes to WorkManager; starting a foreground service from `onReceive` / `onUpdate` throws `ForegroundServiceStartNotAllowedException` | [official-doc](https://developer.android.com/develop/ui/compose/glance/create-app-widget), [official-doc](https://developer.android.com/develop/ui/views/appwidgets) |
| Content | Information widgets do not scroll; lists use `LazyColumn`, which becomes a RemoteViews collection; the only gestures are tap and vertical swipe | [official-doc](https://developer.android.com/develop/ui/views/appwidgets/overview), [official-doc](https://developer.android.com/develop/ui/compose/glance/build-ui) |

Observed while building the single-window widget, 2026-12-05, **emulator-verified** on `sdk_gphone64_x86_64`, Android 17 (API 37, build `CE2A.260420.051.A3`), Pixel launcher, 1080 × 2400 at 420 dpi, 4-column grid, Glance 1.2.0:

| Topic | Finding |
| --- | --- |
| Cell sizes | 2×1 ≈ 180 × 100 dp, 2×2 ≈ 180 × 210 dp, 3×1 ≈ 276 × 100 dp, 4×1 ≈ 373 × 100 dp, 4×2 ≈ 373 × 210 dp (`SizeMode.Exact` sizes, cross-checked with UI Automator bounds) |
| Glance sessions | `provideGlance` runs once per session; `update()` / `updateAll()` on a widget whose session is still open only recomposes and re-reads Glance state. Data read before `provideContent` stays stale until the session ends (observed: a redraw about 40 s after the previous one kept the old state), so widgets collect a `Flow` inside the composition and read their per-instance choice with `currentState` |
| Generated previews | `setWidgetPreviews` succeeded three times within about 30 minutes. Reinstalling the APK (`adb install -r`) dropped the published preview and the picker fell back to `previewLayout` until the app published again |
| Previews after a restart | On Android 15 (API 35 emulator, 2026-12-23) a restart dropped all generated previews too. `AppWidgetProviderInfo.generatedPreviewCategories` is 0 when the platform has none, so the app checks it at each start |
| Static preview layout | A `previewLayout` containing a plain `<View>` fails in the picker ("Couldn't add widget"); RemoteViews accepts `FrameLayout` as a spacer |
| Font scale | With font scale 1.3, 14 sp widget text grew about 1.37× while 48 sp text did not grow (Android 14+ non-linear scaling); `TypedValue.applyDimension(COMPLEX_UNIT_SP, …)` gives the size the text view uses. Changing the font scale does not recompose the widget: the host re-applies the old RemoteViews with the new text size until the next redraw |
| Night mode | Day / night `ColorProvider` pairs switch with the system theme without a redraw |
| Manual redraw | `adb shell am broadcast -a androidx.glance.appwidget.action.DEBUG_UPDATE -n <package>/<receiver>` triggers `onUpdate` on a debuggable build |

Observed while building the all-windows, today and summary widgets, 2026-12-06, **emulator-verified** on the same image and launcher:

| Topic | Finding |
| --- | --- |
| Cell sizes | 4×3 ≈ 373 × 321 dp (UI Automator bounds), in addition to the sizes above |
| Generated preview limit | `setWidgetPreviews` for four providers succeeded within one second, so the limit applies per provider; after two rounds within about 15 minutes, all four calls returned `1` (rate-limited) and the picker showed the static `previewLayout` |
| Launcher label cache | After an update that added three providers, the Pixel launcher showed the app name instead of an existing widget's label until the launcher process restarted |
| CJK line height | A line containing Chinese takes the fallback CJK font's line spacing: a zh-TW 14 sp caption line measured about 1.43 × its text size at font scale 1.3, against 1.34 × for Latin text; an overfull Glance column squeezes its last child (a 12 dp meter rendered 7.6 dp tall) |
| Local redraw timing | A one-time WorkManager redraw planned for the stale moment (plus 5 s) ran about two minutes late on an idle emulator, consistent with JobScheduler batching; the widget turned amber then without any network request |
| Open sessions and configuration | With a Glance session open, `update()` recomposes only what reads changed state, so texts built before a per-app language change stayed in the old language; `GlanceAppWidgetReceiver` routes `LOCALE_CHANGED` and `DEBUG_UPDATE` to `onUpdate` (Glance 1.2.0 bytecode), which the app now answers with a full redraw |

Observed while building the refresh action and background refresh, 2026-12-06, **emulator-verified** on the same image:

| Topic | Finding |
| --- | --- |
| Refresh action | A Glance `actionRunCallback` enqueueing expedited one-time work (Android 12+, `RUN_AS_NON_EXPEDITED_WORK_REQUEST` on quota) fetched, saved and redrew two widgets about 0.5 s after the tap, with the app in the background; no foreground service is needed. On Android 8–11 expedited work would need a foreground notification, so it runs there as ordinary work (docs-only) |
| Periodic work | The first run of a new `PeriodicWorkRequest` started at once when enabled (seen as a hub request); `ExistingPeriodicWorkPolicy.UPDATE` with a shorter interval did not start another run; a forced JobScheduler run before the period ended was declined by WorkManager ("executed before schedule") and rescheduled |

Observed 2026-12-06, **device-verified** on ColorOS 17.0.1 (API 37), default home screen grid, density 3.5, system font size 0.9, `zh-TW`, Glance 1.2.0, sideloaded debug build:

| Topic | Finding |
| --- | --- |
| Widget picker | The home screen's edit mode → 「卡片」 opens ColorOS's widget center (`com.coloros.assistantscreen` `CardStoreActivity`). It lists the app's four widgets with their generated previews and a size label; 「新增」 places the widget at that size on the current page, or on a new page when it does not fit |
| Cell sizes | Layout sizes the widgets received (`dumpsys activity top`): 2×2 148 × 148 dp and 2×1 147 × 83 dp, drawn at that size; 4×3 388 × 296 dp, drawn scaled by about 0.795 into a 309 × 235 dp cell. The host (`CustomLauncherAppWidgetHostView`, Launcher3-based) lays such views out larger and scales them down. The two widgets with `targetCellWidth` 4, `targetCellHeight` 2 and `minHeight` 180 dp were placed as 4×3 |
| Text size | With the system font size at 0.9, widget text was drawn at the default size: a 22 sp figure line measured 103 px (22 × 1.34 × 3.5) and 14 sp caption lines 66 px. Layouts sized for 0.9 cut their texts with an ellipsis. Switching the font size to 1.3 for 6 s changed neither the widget text nor the launcher's own labels, so whether ColorOS widgets follow larger font sizes is unconfirmed |
| Generated previews | The widget center measures a generated preview by its content: in the all-windows preview, rows that fill the width collapsed to nothing and the preview was 24 dp wide; the other previews shrank to their content |
| Glance child limit | Not specific to ColorOS: a Glance `Column` with more than 10 children is truncated (logcat `Truncated Column container from 12 to 10 elements`), which dropped the all-windows footer once five rows fitted |
| After an app update | After `adb install -r`, one 2×1 widget was found in a free cell on another page; the others kept their place. The cause was not isolated |
| Card stacks | Dragging one of the app's 2×1 widgets onto another of its 2×1 widgets showed 「目前外掛程式不支援堆疊」 ("this widget does not support stacking yet") and no stack was formed (2026-12-07, same system version). Whether any third-party widget can join a stack, or what a provider would have to declare, is unknown: no public OPPO documentation was found |
| Quick Settings tile | ColorOS's control center editor (「編輯控制中心」 → 「新增快速開關」) lists third-party tiles under the app's name ("TMM probe-Token Monitor Mobile"). An added tile is a round icon with its label underneath; `Tile.subtitle` is not shown. `onStartListening` ran when the panel opened. The editor's remove badge reads 「刪除 null」 for the third-party tile |

- Tiles: active mode via `META_DATA_ACTIVE_TILE` + `requestListeningState()`, one update per listening window; `setSubtitle`, `setStateDescription`, `TOGGLEABLE_TILE`; Google discourages purely informational tiles; `requestAddTileService()` from API 33 ([official-doc](https://developer.android.com/develop/ui/views/quicksettings-tiles)). Third-party tiles must be addable per the CDD.
- Starting live mode from the tile (`LiveTileService`, 2026-12-24, on emulators): `startForegroundService` inside `onClick` worked with the app's process gone. API 26 needs no exemption. On API 31 the service record gave `ACTIVITY_STARTER` as the reason; on API 35 and 37 it gave a temporary allowance, `tile onclick, duration: 15000`. The app still catches a refusal and opens its Live screen with `startActivityAndCollapse`.
- The same tile, display (2026-12-24, emulators): API 35 shows the subtitle ("Until 2:46 AM"); the small tiles of API 31 and 37 show the icon and state only. On API 26 the icon kept its old tint after a tap until the panel was reopened; with system animations off it changed at once, so the panel's own color animation is the cause. `requestAddTileService()` on API 37 asks with a system dialog and lets the user pick the tile's size.
- The same tile on ColorOS, **device-verified** 2026-12-25 on ColorOS 17.0.1 (API 37, `zh-TW`), sideloaded release build: a tap stopped live mode, and the next tap started it with the last window and length. The control center stayed open and the app did not come to the front. The service record gave the same temporary allowance as on emulators, `tile onclick, duration: 15000`. The tile lights up while live mode runs and shows its label only, so the end time is not visible there. ColorOS kept the tile's service bound for at least 50 s after the control center closed, and `am kill` left the process alone meanwhile; a start with the app's process gone has therefore been seen on emulators only.

## 4. Android 17 (API 37) changes that matter

Android 17 was released on 2026-06-16 ([official-doc](https://android-developers.googleblog.com/2026/06/Android-17.html)); minor releases up to 37.2 exist.

- `MetricStyle` and semantic colors (section 1).
- Widget bitmap memory limit (section 3); stricter memory checks for custom-view notifications.
- **Local network permission:** with target 37, connections to LAN addresses need the runtime permission `ACCESS_LOCAL_NETWORK` (NEARBY_DEVICES group); failures typically surface as timeouts. The reference defines local networks as broadcast-capable interfaces such as Wi-Fi and Ethernet and excludes cellular and VPN ([official-doc](https://developer.android.com/privacy-and-security/local-network-permission)). Whether a VPN such as Tailscale is truly exempt is unknown.
- Certificate Transparency is enforced by default for target 37, except for connections using custom trust anchors ([official-doc](https://developer.android.com/privacy-and-security/security-config)). `usesCleartextTraffic` is announced for deprecation.

## 5. OEM mechanisms

### 5.1 OPPO, OnePlus, realme (ColorOS / OxygenOS / realme UI)

**ColorOS timeline** (secondary):

| Date | Version |
| --- | --- |
| 2024-10 | ColorOS 15 / Android 15 |
| 2025-10-30 (CN), 2025-11 (global first wave) | ColorOS 16 / Android 16 ([Gizmochina](https://www.gizmochina.com/2025/11/08/oppo-coloros-16-global-rollout/)) |
| 2026-05 (CN) | ColorOS 16.1 ([Beebom](https://gadgets.beebom.com/news/oppo-confirms-coloros-16-1-rollout-schedule)) |
| 2026-10-16 (CN), from 2026-10-30 (IN/ID/MY) | ColorOS 17 / Android 17 ([Gizmochina](https://www.gizmochina.com/2026/10/14/coloros-17-global-rollout-schedule-for-oppo-oneplus-and-realme-devices/)) |

**Fluid Cloud / Live Alerts through standard Live Updates — the viable path.**

- ColorOS 16 adopted Android 16 Live Updates in a "dual-compatibility" approach agreed with Google (secondary: [163.com / IT Home](https://www.163.com/dy/article/KC3IMBH30511B8LM.html), 2025-10-17). OxygenOS 16 shows Live Updates from any third-party app in Live Alerts once the user enables "Show Live Updates on Live Alerts" for that app (secondary: [Android Authority](https://www.androidauthority.com/oxygenos-16-features-3607625/), 2025-10-16).
- community-device: OPPO PLG110, ColorOS 16.0.7.204, SDK 36, sideloaded debug-signed APK. Only after enabling *Settings → Notifications & status bar → [app] → show live activities in Fluid Cloud* did `dumpsys notification` show `PROMOTED_ONGOING`. Implementation: `android.requestPromotedOngoing=true`, `android.shortCriticalText`, DEFAULT-importance channel, no RemoteViews; "no vendor scene ID required" ([issue](https://github.com/liguobao/ds-harness-remote/issues/597), [PR](https://github.com/liguobao/ds-harness-remote/pull/598), 2026-11-25).
- community-device: OnePlus 13T on ColorOS 17 — with the toggle off, `hasPromotableCharacteristics()` was `true` but `canPostPromotedNotifications()` was `false`; opening `ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS` with `EXTRA_APP_PACKAGE` and enabling the toggle made the capsule appear ([notes](https://github.com/wangzan101/Mika/blob/main/docs/experience/patterns/promoted-task-notifications.md); the note is internally inconsistent about the OS version).
- **device-verified** 2026-12-06 on ColorOS 17.0.1 (API 37, `zh-TW`), with a sideloaded debug build. The debug-only `SurfaceProbeReceiver` posted a synthetic notification: ongoing, content title, `NotificationCompat.ProgressStyle` (androidx.core 1.19.1), `setRequestPromotedOngoing(true)`, `setShortCriticalText("58%")`, a `DEFAULT`-importance channel, no custom views, `setTimeoutAfter` 30 min.
  - A freshly installed app has notifications off. Its page (Settings → notifications → app, `com.oplus.notificationmanager/.AppNotificationSettingsActivity`) shows only 「允許通知」 until they are allowed; then 「流體雲顯示即時活動」 appears second, captioned 「即時活動會以流體雲顯示，不受通知設定的影響」, **off by default**. It is the uid app-op `POST_PROMOTED_NOTIFICATIONS` (`ignore` by default, `allow` when on). `adb shell pm grant` of `POST_NOTIFICATIONS` is refused on this build.
  - `ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS` with `EXTRA_APP_PACKAGE` opens that same app page, with the toggle second.
  - Toggle off: `hasPromotableCharacteristics()` `true`, `canPostPromotedNotifications()` `false`, no `PROMOTED_ONGOING` flag and no capsule.
  - Toggle on: the reposted notification carried `FLAG_PROMOTED_ONGOING` and showed as a Fluid Cloud capsule in the status bar: the small icon on the left and the short critical text on the right, in place of another app's capsule. The notification shade pinned it at the top as a large card with the title, text, icon and the progress bar. The capsule did not time out: it was back 11 min after posting, once the app left the foreground. While the app itself was in the foreground, no capsule was shown.
  - Lock screen: the same card under the clock (title, text, icon, progress bar), with the default lock-screen notification setting. Always-on display (one style tried): clock and battery only, no Live Update.
  - `MetricStyle` (API 37, `NotificationCompat.MetricStyle`): also promoted. The capsule showed the short critical text, which takes precedence over the critical metric. The shade card laid the three metrics out side by side, **label large and value small underneath**, with the unit appended to the label in brackets ("Session (%" cut at the column edge). A `TimeDifference.forTimer` value ran as a countdown, "02:29:47". Keep metric labels very short and units out of them.
  - Plain ongoing notification without a promotion request: no capsule and no status-bar icon (the status bar showed no notification icons for any app). It sat collapsed at the top of the shade (app icon, title, text, no progress bar in the collapsed card).
  - Re-checked 2026-12-23 on the same system version with a newer debug build: the toggle had stayed on across app updates, `ProgressStyle` and `MetricStyle` were promoted, and both showed the capsule with the icon and "58%". The `MetricStyle` card cut two of three labels at the column edge ("Session (%", "Weekly (%"), with the values in small grey figures below. `ProgressStyle` reads better on ColorOS for a quota.

**Live mode on ColorOS** — device-verified 2026-12-23 on ColorOS 17.0.1 (API 37, `zh-TW`), sideloaded debug build, phone charging, default battery settings, connected to a Node hub:

- The `specialUse` foreground service's own notification is promoted (`FOREGROUND_SERVICE` and `PROMOTED_ONGOING` together), on an `IMPORTANCE_LOW` channel. No second notification is needed, and none that makes a sound.
- Tapping the capsule opens the card over the current app, with the title, the text, the sub text on a line of its own, the progress bar and the action button. The shade and the lock screen show the same card, the lock screen with the button too. Stop works from the card, and swiping the card away in the shade fires the delete intent.
- `ProgressStyle` points are drawn as a glowing blue handle, larger than the bar, which reads as the current position. Two segments leave a thin break instead, so the app marks its threshold that way. An uncolored segment is drawn in grey.
- The capsule grows with the short critical text and covers status icons on its right. "100%", "58% left" and 「剩餘 58%」 are shown in full; from about 10 Latin characters the end fades out ("58% left tod…"). With two Live Updates, the newer one is shown between two small arcs. Token speeds ("119 t/s", 「3.3M/分」) are shown in full too.
- The card's text wraps to a second line, and Chinese text wraps between any two characters: 「下午」 stood on one line and 「11:30」 on the next. No-break spaces and word joiners (U+2060) in the text are respected and draw nothing, so the app allows a break only between the parts of the line.
- **The screen being off pauses the app.** ColorOS's freezer (`OplusHansManager` in logcat) exempts a foreground service only while the screen is on (`importance=fg-service`). With the screen off it froze the process once traffic stopped, for 41 s in one case, and let it run again for a job, a binder call or the screen. Freezing cuts the stream's connection; the app reconnected 1 to 3 s after each thaw and the figures moved on. The process and the notification stayed.
- Re-checked 2026-12-25 on the same system version with a release build that has the app's new look: the notification was promoted, the capsule changed from the quota to the token speed once the hub sent one, tapping it opened the card, and Stop worked from the card, from the tile and from the app. The lock screen was not looked at again.
- A session that follows only the token speed, 2026-12-25 on the same system version with a release build: promoted, and the chip text followed each new speed. The opened card shows the speed as its title, the text and the sub text below, the button, and the notification's small icon at the right. The icon is drawn in white although its drawable is black. The same day with the choice of icons: the capsule shows the chosen icon (lightning) in white at its left end and the speed ("120 t/s") at its right, and the notification names the computer and the model once the user turned computers on. Before the first work, and again once the work had ended, the status bar showed neither a capsule nor an icon; the notification had lost `PROMOTED_ONGOING` and stayed in the shade while the foreground service ran on. Not tried: an icon with colors of its own.

**OPPO private channels — not usable.** OPPO's own Fluid Cloud integration (intent sharing via a `IntelligentIntent` content provider, Breeno suggestion card templates, Seedling cards) requires partner status, OPPO push credentials obtained after "confirming the requirement with OPPO", and fixed scenes (taxi, delivery, pickup, match, navigation, task); OS 15 capsules show for about 5 minutes (secondary: [Alibaba Cloud EMAS](https://help.aliyun.com/zh/document_detail/2997310.html); OPPO's own pages at open.oppomobile.com render client-side and could not be read). OPPO push notifications require a store listing (secondary: [Tencent Cloud](https://cloud.tencent.com/document/product/269/132303)). On ColorOS 15 only partner services (for example Amap, Meituan) used Fluid Cloud (secondary: [IT Home](https://www.ithome.com/0/815/879.htm), 2024-12-06).

**Keeping a foreground service alive on ColorOS.**

- No official OPPO developer guidance found. User settings that matter: app info → battery → allow background activity and auto-launch; app management → auto-launch / associated launch; lock the app card in recents; battery saver overrides these (community: [DSH-Android](https://github.com/jackwener/DSH-Android), 2026-11; [dontkillmyapp.com/oppo](https://dontkillmyapp.com/oppo), dated).
- community-device (ColorOS 17, PKJ110): the battery page is not exported, auto-launch pages need signature permissions, and legacy component names (`com.coloros.safecenter…StartupAppListActivity`, `com.oplus.battery/…PowerUsageModelActivity`) no longer exist. Apps can only open the app details page ([ColorLink](https://github.com/Smartin524/ColorLink), 2026-11-24). ColorOS 17 advertises improved background retention (secondary: [ifeng](https://tech.ifeng.com/c/8wUObB36JcW)).

**Other surfaces on ColorOS.**

| Surface | Sideloaded third-party app | Source |
| --- | --- | --- |
| Home-screen widgets | Yes (standard API); ColorOS 17 card stacks refused this app's widgets (section 3). This row used to say ColorOS 16 card stacks accept third-party widgets, citing an IT Home article that does not mention stacks (re-checked 2026-12-07) | device-verified (section 3) |
| Seedling cards | No (partner-only) | secondary: [Juejin](https://juejin.cn/post/7303126570322067466) |
| Lock-screen widgets | No ("no support for third-party widgets", ColorOS 16) | secondary: [Smartprix](https://www.smartprix.com/bytes/coloros-16-vs-ios-26-who-did-lock-screen-customization-better) |
| Lock-screen Live Space (16.1) | Shows Live Alerts and third-party notifications | secondary: [Beebom](https://gadgets.beebom.com/news/coloros-16-1-update-launched-with-live-space-lockscreen-five-window-multitasking-new-ai-features) |
| AOD | No third-party API found | — |
| Quick Settings tile | Yes (CDD) | official-doc: [CDD 3.13](https://android.googlesource.com/platform/compatibility/cdd/+/refs/heads/pie-cts-release/3_software/3_13_quick-settings.md) |

### 5.2 Samsung (One UI)

- One UI 7: no public Now Bar SDK found (secondary: [Android Authority](https://www.androidauthority.com/samsung-now-bar-double-apps-3580334/), 2025-07-23).
- One UI 8 (Android 16): Google confirmed Live Updates integration into the Now Bar; in Beta 3 third-party Live Updates required the developer option "Live notifications for all apps" (secondary: [Android Authority](https://www.androidauthority.com/one-ui-8-live-updates-support-3573794), 2025-07-03). Whether stable builds still gate it is unknown.
- One UI 9 (Android 17): apps using `MetricStyle` reportedly appear in the Now Bar automatically (secondary: [SamMobile](https://www.sammobile.com/news/now-bar-one-ui-9-support-three-more-types-third-party-apps/), 2026-05-21). A community client reports a status-bar chip on Samsung with Android 17+ ([prior art](prior-art.md)).

### 5.3 Xiaomi (HyperOS)

- Private API: native notification with `extras["miui.focus.param"]` (JSON root `param_v2`), `miui.focus.pics`, `miui.focus.actions`; protocol version from `Settings.System notification_focus_protocol` (1/2/3), island support from `persist.sys.feature.island`, permission query via `content://miui.statusbar.notification.public` → `canShowFocus` ([oem-dev-doc](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2131), updated 2026-11-24).
- Access: developer verification, a **published** app, scene pre-review and solution review, test devices allowlisted by OAID (10 devices, 30 days), yearly application with company details ([oem-dev-doc](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2132), [pId=2146](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2146)). Scenes must have a clear start and end; long-running informational use is excluded (secondary: [Alibaba Cloud](https://help.aliyun.com/zh/document_detail/3037956.html)).
- Standard Live Updates mapping to Super Island on HyperOS 3: news only ([Beebom](https://gadgets.beebom.com/news/xiaomi-14-civi-hyperos-3-update-rolling-out-india)); not in Xiaomi's documentation.

### 5.4 vivo (OriginOS)

- Atomic Island: vivo push SDK, email application, `notification.superx.*` extras, user-triggered scenes with start and end, public beta (secondary: [Alibaba Cloud](https://help.aliyun.com/zh/document_detail/3030718.html); vivo's page renders client-side).
- Live Updates mapping: contradictory reports ([TechNews](https://technews.tw/2025/10/15/vivo-originos-6-ai/) says integrated; an OriginOS Global channel says not yet released).

### 5.5 Honor (MagicOS)

- MagicOS 8.0 support page: only some built-in features and YOYO services use the capsule ([oem-announcement](https://www.honor.com/cn/support/content/zh-cn15857659)). HGDC 2026 promised standardized low-cost access without details (secondary: [Sina](https://finance.sina.com.cn/tech/roll/2026-09-17/doc-inisayai3517202.shtml)). One forum report says Android 16 Live Updates enter the capsule ([forum](https://www.locdd.com/t/topic/103174), 2026-10-23).

### 5.6 Huawei

- HarmonyOS 4.x (runs APKs): Live Window through HMS Push with an AppGallery Connect permission and fixed scenes (taxi, delivery, flight, train, queue, pickup, score, rent; timer for tool apps) (secondary: [Alibaba Cloud](https://help.aliyun.com/zh/document_detail/2983768.html)). A usage meter fits none of them.
- HarmonyOS NEXT / 5 / 6: no APK support ([GSMArena](https://www.gsmarena.com/harmonyos_next_wont_have_android_app_support-news-60561.php)); Live View Kit is ArkTS-only.

### 5.7 Google Pixel

Reference implementation of Live Updates since Android 16 QPR1; no extra third-party APIs found.

## 6. Distribution note: Android developer verification

From 2026-09-30, installs through participating stores in Brazil, Indonesia, Singapore and Thailand are subject to developer verification, expanding globally in 2027; unregistered apps need the user to enable an advanced flow ([official-doc](https://developer.android.com/developer-verification)). The global rollout starts in January 2027 with seven stores (Oppo among them), other stores follow by March 2027, and it will gradually cover all installation sources; the advanced flow is needed for updates as well as first installs ([official-doc](https://developer.android.com/developer-verification/guides/distributor-resources), read 2026-12-23). Open-source apps can register their package name and signing key in an [open-source registry](https://developer.android.com/developer-verification/guides/open-source-app-registration). This affects sideloaded releases and is tracked in the roadmap.

What registering takes and what happens without it, read 2026-12-23:

| Way | Cost | Asks for | Limit |
| --- | --- | --- | --- |
| [Limited distribution account](https://developer.android.com/developer-verification/guides/limited-distribution) | Free | Google Account with 2-step verification, payments profile with legal name and address | 50 devices, each authorized by its user |
| [Full distribution account](https://developer.android.com/developer-verification/guides/full-distribution) | 25 US dollars ([FAQ](https://developer.android.com/developer-verification/guides/faq)) | Government ID, proof of address, verified email and phone number | None |
| No registration | Free | Nothing | Users turn on the advanced flow once: developer mode, a restart and a one-day wait. Updates fail while it is off; installs through ADB are not affected |

A limited account can become a full one, not the other way round. Direct APK installs are outside the first phase of September 2026; Google gives no exact day in 2027 for them.

## 7. Open questions and verification backlog

Record the system version and API level with every result, then update the labels above. Debug builds carry a probe for the notification checks: `adb shell am broadcast -a tokenmonitor.mobile.debug.PROBE -n <package>/tokenmonitor.mobile.debug.SurfaceProbeReceiver --es cmd <command>`, with `live` (`ProgressStyle` Live Update; `--es text <text>` sets its short critical text), `metric` (`MetricStyle`), `ongoing` (no promotion request), `cancel` or `status`. It logs the outcome under `TMM/Surface`, and every notification it posts times out after 30 minutes. A Quick Settings tile named "TMM probe" comes with it.

1. ~~Is ColorOS 16 (API 36 or 36.1) or ColorOS 17 (API 37) available for hardware checks?~~ Answered 2026-12-05: ColorOS 17.0.1, Android 17 (API 37), so `MetricStyle` is in reach.
2. ~~Exact name, path and default of the per-app Fluid Cloud toggle on the international ColorOS build; does `ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS` open it?~~ Answered 2026-12-06 (section 5.1): 「流體雲顯示即時活動」 on the app's notification page, off by default, shown once notifications are allowed; the action opens that page.
3. ~~Does a `specialUse` FGS notification itself get promoted, or must the Live Update be a separate notification?~~ Answered 2026-12-23 (section 5.1): it is promoted itself.
4. Fluid Cloud capsule behaviour: time limits, collapse after a few seconds, truncation of `setShortCriticalText`, `IMPORTANCE_LOW` channel eligibility. Answered 2026-12-06 and 2026-12-23 (section 5.1): no time limit seen within 11 min, hidden while the app is in the foreground, texts fade out from about 10 Latin characters, `IMPORTANCE_LOW` is enough. A time limit beyond that is still open.
5. Does ColorOS 17 render `MetricStyle` and semantic colors in the capsule, lock-screen Live Space and AOD? Partly answered 2026-12-06 (section 5.1): `MetricStyle` renders in the shade (labels large, values small); the lock screen shows promoted notifications; the AOD did not. Semantic colors and `MetricStyle` on the lock screen are still open.
6. ~~Can a Quick Settings tile click start the live-mode FGS directly, or is `startActivityAndCollapse` needed?~~ Answered 2026-12-24 (section 3): it starts directly on API 26, 31, 35 and 37 emulators, and since 2026-12-25 also on ColorOS 17.0.1. API 34 and other phone makers' systems are still to be checked.
7. Does `ACCESS_LOCAL_NETWORK` apply to VPN / CGNAT hub addresses?
8. How long does live mode survive with default battery settings versus "allow background activity"? Partly answered 2026-12-23 (section 5.1): with default settings while charging, a session outlived 5 minutes with the screen mostly off, but was paused in between. Hours on battery and "allow background activity" are still open.
9. ~~Do third-party tiles and widgets work in ColorOS's editor and card stacks as expected?~~ Answered 2026-12-06 and 2026-12-07 (section 3): the tile editor offers third-party tiles (no subtitle shown) and the widget center places all four widgets, but card stacks refuse the app's widgets (「目前外掛程式不支援堆疊」). Whether other third-party widgets can be stacked is still open.
