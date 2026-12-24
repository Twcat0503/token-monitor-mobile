# Interface survey: Material 3 Expressive, system behavior and a current app

Last reviewed: 2026-12-24. This is what the redesign for `v0.2.0` ([ADR-0012](../adr/0012-material-3-expressive-interface.md)) is based on. "Read from the library" means that the value was taken from the compiled `material3` 1.5.0 and `animation` 1.13.1 that the app uses, not from a web page.

## 1. Motion

| Finding | Source |
| --- | --- |
| Springs replace easing and duration. *Expressive* overshoots a little and is meant for most situations; *standard* is for purely functional products | [How it works](https://m3.material.io/styles/motion/overview/how-it-works) |
| *Spatial* springs move position, size and corners. *Effects* springs change color and opacity and never overshoot | [Specs](https://m3.material.io/styles/motion/overview/specs) |
| Fast is for small controls, default for parts of the screen, slow for the whole screen | same |
| Tabs of a navigation bar: the old page fades out quickly, then the new one fades in. Pages one level apart: a horizontal move with a fade. Peers: a slide without a fade | [Transition patterns](https://m3.material.io/styles/motion/transitions/transition-patterns) |

Damping and stiffness, read from the library:

| | Fast | Default | Slow |
| --- | --- | --- | --- |
| Expressive, spatial | 0.6 / 800 | 0.8 / 380 | 0.8 / 200 |
| Standard, spatial | 0.9 / 1400 | 0.9 / 700 | 0.9 / 300 |
| Effects, both schemes | 1 / 3800 | 1 / 1600 | 1 / 800 |

## 2. Predictive back

- The page follows the finger, shrinks to 90 % at most and stays 8 dp clear of the edge; letting go completes the way back, moving the finger back cancels it ([design guide](https://developer.android.com/design/ui/mobile/guides/patterns/predictive-back)).
- `PredictiveBackHandler` delivers the progress as a flow; a cancelled gesture arrives as a `CancellationException` ([Compose guide](https://developer.android.com/develop/ui/compose/system/predictive-back-progress)).
- With `targetSdk` 36 and later the gesture is on by default. The gesture preview needs Android 14 or later; below that, Back completes at once.
- `SeekableTransitionState` can hold a page transition at any fraction. Read from the library: it carries no experimental annotation.

## 3. Components

| Component | What the guidance asks for | Used for |
| --- | --- | --- |
| [Lists](https://m3.material.io/components/lists/guidelines) | Filled items with a small gap form a group; dividers only for complex lists without containers | Quota windows, rankings, sessions, devices, settings |
| [Button groups](https://m3.material.io/components/button-groups/guidelines) | Connected groups replace segmented buttons; one line; the chosen one changes shape | Periods, Usage views, ranges, figures |
| [Navigation bar](https://m3.material.io/components/navigation-bar/guidelines) | 3 – 5 destinations, labels always shown, filled icon and indicator for the current one; a rail on wide windows | Main navigation |
| [Bottom sheets](https://m3.material.io/components/bottom-sheets/guidelines) | An alternative to menus and simple dialogs; a visible way to close | Every choice in Settings and Live |
| [Progress](https://m3.material.io/components/progress-indicators/guidelines) | A loading indicator below 5 s; a wave makes a long process feel less static | First load, pull to refresh, update download; the wave marks live mode |
| [App bars](https://m3.material.io/components/app-bars/guidelines) | At most two actions; a small bar for dense pages | Title and its two buttons |
| [Shape](https://m3.material.io/styles/shape/corner-radius-scale) | Corners inside a container: outer radius minus the distance between them | 32 dp sheet, 12 dp margin, 20 dp groups |
| [Type](https://m3.material.io/styles/typography/applying-type) | Display sizes for short numerals, emphasized styles for what matters | The leading window's share |

### What is stable in `material3` 1.5.0

Read from the library, with the [release notes](https://developer.android.com/jetpack/androidx/releases/compose-material3) and the [November 2026 announcement](https://developer.android.com/blog/posts/jetpack-compose-november-2026-release).

- **Stable:** `MaterialExpressiveTheme`, `MotionScheme`, `SegmentedListItem`, connected `ToggleButton`s, `ShortNavigationBar`, `WideNavigationRail`, buttons that change shape when pressed, `LinearWavyProgressIndicator`.
- **Experimental:** `LoadingIndicator` and `PullToRefreshDefaults.LoadingIndicator`, `MaterialShapes`, `ModalBottomSheet`, `PullToRefreshBox`, `TopAppBar`.

## 4. The Claude app's redesign as a reference

The Android app of Claude moved to Material 3 Expressive in November 2026 ([9to5Google](https://9to5google.com/2026/11/23/claude-android-material-3-update/), [Android Headlines](https://www.androidheadlines.com/2026/11/claude-android-material-3-expressive-redesign.html)). Read from published screenshots, not from the app:

| Seen there | Taken over |
| --- | --- |
| Content on a white sheet with large rounded top corners, title and buttons on a grey ground behind it | Yes, as the page frame |
| Round buttons that float on the ground; two actions joined into a pair | Yes |
| Plain rows, trailing muted figures, no dividers | Yes, as segmented groups |
| Choices in a floating sheet with a round close button, a centered title and a pill for the current choice | Yes |
| Navigation bar in the page's color without a line above it | Yes |
| Its own brand colors, serif greeting, symbol | No. This app has its own color and typeface and must not look official |
| Back gesture without a preview of the previous page, which reviewers criticized | Done differently: the previous page is shown |

## 5. Open points

- Reports mention stronger background blur in Android 17's system surfaces. No official guide for apps was found, so the app uses none.
- How the expressive components read in TalkBack is checked with the accessibility tree on an emulator; a spoken check on a phone is still owed.
