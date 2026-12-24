# Interface survey: Material 3 Expressive, system behavior and a current app

Last reviewed: 2026-12-25. This is what the redesign for `v0.2.0` ([ADR-0012](../adr/0012-material-3-expressive-interface.md)) is based on. "Read from the library" means that the value was taken from the compiled `material3` 1.5.0 and `animation` 1.13.1 that the app uses, not from a web page.

## 1. Motion

| Finding | Source |
| --- | --- |
| Springs replace easing and duration. *Expressive* overshoots a little and is meant for most situations; *standard* is for purely functional products | [How it works](https://m3.material.io/styles/motion/overview/how-it-works) |
| *Spatial* springs move position, size and corners. *Effects* springs change color and opacity and never overshoot | [Specs](https://m3.material.io/styles/motion/overview/specs) |
| Fast is for small controls, default for parts of the screen, slow for the whole screen | same |
| Tabs of a navigation bar: the old page fades out quickly, then the new one fades in. Pages one level apart: a horizontal move with a fade. Peers: a slide without a fade | [Transition patterns](https://m3.material.io/styles/motion/transitions/transition-patterns) |

| Changing pages still runs on easing and duration, not on springs, and should not bounce | [Applying transitions](https://m3.material.io/styles/motion/transitions/applying-transitions) |
| For moving forward and back, use what the platform does; when animations are reduced, no sliding or scaling | same |

Damping and stiffness, read from the library:

| | Fast | Default | Slow |
| --- | --- | --- | --- |
| Expressive, spatial | 0.6 / 800 | 0.8 / 380 | 0.8 / 200 |
| Standard, spatial | 0.9 / 1400 | 0.9 / 700 | 0.9 / 300 |
| Effects, both schemes | 1 / 3800 | 1 / 1600 | 1 / 800 |

### Times for changing pages

Three official sources give the same picture. AOSP is the source code of Android itself, read on the `main` branch; Compose is `NavigationTransitions.kt` on the `androidx-main` branch, which is part of `material3` 1.6 alpha.

| | Android between activities ([open](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/res/res/anim/activity_open_enter.xml), [close](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/res/res/anim/activity_close_exit.xml)) | Material 3 for Compose ([source](https://android.googlesource.com/platform/frameworks/support/+/refs/heads/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/NavigationTransitions.kt)) | This app |
| --- | --- | --- | --- |
| Way of both pages | 96 dp | 20 % of the width | 96 dp |
| Time and curve of the movement | 450 ms, emphasized | Compose's default spring | 450 ms, emphasized |
| Upper page fades in | 83 ms after 50 ms | 90 ms after 50 ms | 90 ms after 50 ms |
| Upper page fades out | 83 ms after 35 ms; at once after a gesture | 90 ms after 50 ms | 90 ms, at once |
| Between tabs | – | out 90 ms, then in 210 ms, both linear, with a change of size | the same times, without the change of size, which Material's page on transitions does not mention |

The emphasized curve consists of two Bézier curves; [the tokens](https://m3.material.io/styles/motion/easing-and-duration/tokens-specs) give them as a path for Android.

## 2. Predictive back

- The page follows the finger, shrinks to 90 % at most and stays 8 dp clear of the edge; letting go completes the way back, moving the finger back cancels it ([design guide](https://developer.android.com/design/ui/mobile/guides/patterns/predictive-back)).
- `PredictiveBackHandler` delivers the progress as a flow; a cancelled gesture arrives as a `CancellationException` ([Compose guide](https://developer.android.com/develop/ui/compose/system/predictive-back-progress)).
- With `targetSdk` 36 and later the gesture is on by default. The gesture preview needs Android 14 or later; below that, Back completes at once.
- `SeekableTransitionState` can hold a page transition at any fraction. Read from the library: it carries no experimental annotation.

What the system does between activities, from [CrossActivityBackAnimation](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/libs/WindowManager/Shell/src/com/android/wm/shell/back/CrossActivityBackAnimation.kt) and [its default form](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/libs/WindowManager/Shell/src/com/android/wm/shell/back/DefaultCrossActivityBackAnimation.kt). The app does the same:

| Part | Value |
| --- | --- |
| The finger's way to the page's | curve (0.1, 0.1, 0, 1), also in the design guide |
| From the left edge | the page moves right until 8 dp are left |
| From the right edge | the page shrinks towards the middle |
| Up and down | follows the finger with a slowing curve, over half the height of the screen, until 8 dp are left |
| The page behind | starts 96 dp to the left and shrinks along, under a shade of 20 %, in the dark theme 80 % |
| Corners | those of the screen |
| After letting go | 450 ms on the emphasized curve; the upper page is gone after 90 ms, the shade fades evenly over the whole time |
| A quick flick | both pages are pressed smaller for a moment by a spring (damping 0.75, stiffness 200) that takes up the speed of the gesture |
| Cancelled | a spring without bounce, stiffness 1500. Android runs it itself and reports the progress back down to 0 before the cancellation arrives |

Not every phone reports how far a gesture has come. On ColorOS 17.0.1 (API 37), checked on 2026-12-25, the app hears that a gesture has started and that it led back, and nothing in between: while the finger moved, the page was redrawn 0 times, against 17 times for the same movement on an emulator with API 37. There the page keeps still until the finger is lifted, and then goes back with the same movement as everywhere.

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
