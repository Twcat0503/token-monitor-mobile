# ADR-0012: Material 3 Expressive interface with its own page stack

- Status: Accepted
- Date: 2026-12-24

## Context

Up to `v0.1.0` the app drew its own look, a railway departure board: square fields, hairlines, a navy shell and no motion. It was legible, but it took nothing from the platform it runs on. Pages changed without a transition, a back gesture showed nothing of where it led, controls did not answer a touch, and the app ignored the colors people choose for their phone.

Since November 2026 Material 3 Expressive is stable in Compose (`material3` 1.5.0). Google's guidance, the installed library and one current app of the same kind were read before this decision; the findings and their sources are in [the interface survey](../research/android-ui.md).

## Decision

1. **The interface is built from Material 3 Expressive components**: `MaterialExpressiveTheme` with the expressive motion scheme, segmented lists, connected button groups, the short navigation bar, shape-changing buttons, the wavy progress indicator, bottom sheets for choices.
2. **Three tones carry every page.** A *ground* behind the title and the navigation, a *sheet* with rounded shoulders for the content, and an *inset* for whatever needs a container on the sheet. No container lies inside another one of its kind.
3. **Colors come from a color scheme only.** The default is the app's own indigo. On Android 12 and later, "Wallpaper colors" in Settings uses the phone's scheme instead. Red (critical) follows the scheme's error role; amber (data stopped arriving) is fixed. Widgets and the live notification keep the app's own palette.
4. **The app keeps its own small page stack** (`PageStack.kt`) on Compose's `SeekableTransitionState` and `PredictiveBackHandler`, so a back gesture shows the real page behind the current one.
5. **Experimental APIs are allowed where the stable library has no equivalent**, each with an opt-in on the function that uses it: `LoadingIndicator` and its pull-to-refresh form, `ModalBottomSheet`, `PullToRefreshBox`. They are wrapped in one file each, so a changed signature is one edit.
6. **Motion uses the theme's springs**, or the time and curve that Android's or Material's guide gives for that transition (leaving pages, tab changes). Nothing moves without a cause, except the wave that marks a running live session. The system's "Remove animations" setting stops all of it.

## Consequences

- Controls look and behave as on other current Android apps, and later Material updates arrive with the library.
- The previous design system is replaced, not extended: `DESIGN.md` describes the new one.
- Minor updates of `material3` can break the experimental calls. They must be checked when the version catalog changes.
- With wallpaper colors the app cannot promise its own contrast values. The roles are paired as Material pairs them, and states never rest on color alone.

## Alternatives considered

- **Keep the departure board and add motion.** The square, borderless language has no states to animate and no container for the new components.
- **Navigation 3 or Navigation Compose.** A new dependency and serializable routes for eight pages whose state already lives in one place. The stack here is under 200 lines.
- **Wallpaper colors as the default.** The app would have no look of its own, and red and amber would have to compete with whatever the wallpaper brings.
- **Material's own navigation transitions with predictive back.** Only in `material3` 1.6 alpha.
