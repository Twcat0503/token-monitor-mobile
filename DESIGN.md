---
name: Token Monitor Mobile
description: A read-only Android client that answers "how much quota is left, and will it last?" in the platform's own language.
colors:
  indigo: "#3D4CB8"
  on-indigo: "#FFFFFF"
  indigo-night: "#BBC3FF"
  on-indigo-night: "#1C2670"
  indigo-wash: "#DFE2FF"
  on-indigo-wash: "#17206B"
  indigo-wash-night: "#333E8F"
  on-indigo-wash-night: "#E4E7FF"
  slate: "#474D70"
  slate-night: "#C4C8E2"
  slate-wash: "#D3D8F5"
  slate-wash-night: "#3A4062"
  critical: "#BA1F18"
  critical-night: "#FF897C"
  critical-wash: "#FFDAD5"
  on-critical-wash: "#5B0A06"
  critical-wash-night: "#7E1A13"
  on-critical-wash-night: "#FFDAD5"
  stale-amber: "#8F4700"
  stale-amber-night: "#F5B14C"
  stale-wash: "#FFE3C2"
  on-stale-wash: "#5A2B00"
  stale-wash-night: "#573500"
  on-stale-wash-night: "#FFDDB0"
  ground: "#ECEDF5"
  sheet: "#FFFFFF"
  inset: "#ECEDF5"
  ink: "#15161D"
  ink-muted: "#545867"
  ground-night: "#0F1016"
  sheet-night: "#1A1C25"
  inset-night: "#272A36"
  ink-night: "#E9EAF2"
  ink-muted-night: "#B1B5C6"
typography:
  figure-hero:
    fontFamily: "Geist, sans-serif"
    fontSize: "84sp"
    fontWeight: 600
    lineHeight: "84sp"
    letterSpacing: "-3sp"
    fontFeature: "tnum"
  figure-row:
    fontFamily: "Geist, sans-serif"
    fontSize: "24sp"
    fontWeight: 600
    lineHeight: "28sp"
    letterSpacing: "-0.4sp"
    fontFeature: "tnum"
  figure-inline:
    fontFamily: "Geist, sans-serif"
    fontSize: "15sp"
    fontWeight: 400
    lineHeight: "20sp"
    fontFeature: "tnum"
  headline-md:
    fontFamily: "Geist, sans-serif"
    fontSize: "28sp"
    fontWeight: 600
    lineHeight: "36sp"
    letterSpacing: "-0.5sp"
    fontFeature: "tnum"
  title-lg:
    fontFamily: "Geist, sans-serif"
    fontSize: "22sp"
    fontWeight: 600
    lineHeight: "28sp"
    letterSpacing: "-0.2sp"
    fontFeature: "tnum"
  title-md:
    fontFamily: "Geist, sans-serif"
    fontSize: "16sp"
    fontWeight: 600
    lineHeight: "24sp"
    fontFeature: "tnum"
  body-lg:
    fontFamily: "Roboto, sans-serif"
    fontSize: "16sp"
    fontWeight: 400
    lineHeight: "24sp"
  body-md:
    fontFamily: "Roboto, sans-serif"
    fontSize: "14sp"
    fontWeight: 400
    lineHeight: "20sp"
  label-lg:
    fontFamily: "Roboto, sans-serif"
    fontSize: "14sp"
    fontWeight: 500
    lineHeight: "20sp"
rounded:
  segment-inner: "4dp"
  switch-inner: "6dp"
  bar-inner: "8dp"
  group: "20dp"
  sheet: "32dp"
  full: "999dp"
spacing:
  segment-gap: "2dp"
  heading-gap: "10dp"
  sheet-margin: "12dp"
  segment-x: "16dp"
  segment-y: "14dp"
  text-edge: "28dp"
  section-gap: "28dp"
components:
  main-button:
    backgroundColor: "{colors.indigo}"
    textColor: "{colors.on-indigo}"
    typography: "{typography.title-md}"
    rounded: "{rounded.full}"
    height: "56dp"
  side-button:
    backgroundColor: "{colors.slate-wash}"
    rounded: "{rounded.full}"
    height: "40dp"
  bar-button:
    backgroundColor: "{colors.sheet}"
    textColor: "{colors.ink}"
    rounded: "{rounded.full}"
    size: "48dp"
  segment:
    backgroundColor: "{colors.inset}"
    textColor: "{colors.ink}"
    typography: "{typography.body-lg}"
    rounded: "{rounded.group}"
    padding: "14dp 16dp"
  lead-window:
    backgroundColor: "{colors.indigo-wash}"
    textColor: "{colors.on-indigo-wash}"
    rounded: "{rounded.group}"
    padding: "18dp 16dp"
  lead-window-critical:
    backgroundColor: "{colors.critical-wash}"
    textColor: "{colors.on-critical-wash}"
    rounded: "{rounded.group}"
    padding: "18dp 16dp"
  signal-line:
    backgroundColor: "{colors.stale-wash}"
    textColor: "{colors.on-stale-wash}"
    rounded: "{rounded.group}"
---

# Design System: Token Monitor Mobile

How the app looks and behaves, read from the code that ships. Why it is built this way is in [ADR-0012](docs/adr/0012-material-3-expressive-interface.md); the Android guidance behind it is in [the interface survey](docs/research/android-ui.md). The tokens live in `app/src/main/kotlin/tokenmonitor/mobile/ui/theme/`, the shared components in `ui/common/`.

## Overview

**Creative North Star: "The Pace Meter"**

A calm instrument in the platform's own language. One figure says how much is left, one meter says whether it will last until the reset, and everything under the finger answers. People open the app for a few seconds in the middle of other work, so the first screen settles the question and the rest is one step away.

Pages are made of Material 3 Expressive parts in three quiet tones. Indigo is the only accent. Red and amber are signals with one meaning each. The app does not try to look like the desktop app, like Token Monitor's own clients, or like the AI products whose limits it shows; it is unofficial and has a look of its own.

**Key Characteristics:**

- One filled block per page at most: the window that matters now.
- A sheet with round shoulders on a tinted ground, and groups of rows on the sheet.
- One meter for every limit, the same in the app, the widgets and the live notification.
- Figures in Geist with tabular digits, body copy in the system font.
- Choices come up from the bottom; pages slide in from the side.
- Motion explains where something went. The only thing that moves by itself is the wave of a running live session.

## Colors

One indigo on tinted neutrals of the same hue, and two signals that never decorate.

### Primary

- **Indigo** (#3D4CB8, dark #BBC3FF): the one main action of a page, the fill of every meter, the strongest step of charts, the switch that is on.
- **Indigo Wash** (#DFE2FF, dark #333E8F): the main window while there is quota left.

### Secondary

- **Slate** (#474D70, dark #C4C8E2): the chosen part of a connected switch.
- **Slate Wash** (#D3D8F5, dark #3A4062): the chosen row of a list, the pill behind the current tab, secondary buttons.

### Tertiary

- **Critical** (#BA1F18, dark #FF897C) on **Critical Wash** (#FFDAD5, dark #7E1A13): a window at or below the user's low limit, and an error that stops the user.
- **Stale Amber** (#8F4700, dark #F5B14C) on **Stale Wash** (#FFE3C2, dark #573500): data that stopped arriving. Fixed, also with wallpaper colors.

### Neutral

- **Ground** (#ECEDF5, dark #0F1016): behind the title and, on wide windows, the navigation rail.
- **Sheet** (#FFFFFF, dark #1A1C25): the page itself, and the round buttons that float on the ground.
- **Inset** (#ECEDF5, dark #272A36): whatever needs a container on the sheet, such as groups, fields and unchosen options.
- **Ink** (#15161D, dark #E9EAF2) for text and **Muted Ink** (#545867, dark #B1B5C6) for what supports it. Muted ink reaches 6:1 on the inset and 7:1 on the sheet.

### Named Rules

**The Three Tones Rule.** Ground, sheet, inset, in that order. In light the ground is the darker one; in dark each step is lighter than the one under it. No container stands inside another one of its kind.

**The Two Signals Rule.** Red means "almost used up, or this stopped you". Amber means "the data stopped arriving". Both always come with a sign or a word, so nothing rests on color alone.

**The Quiet Choice Rule.** Indigo is kept for main actions and fills. A choice that is simply selected uses slate, so a page of switches does not compete with its button.

**The One Scheme Rule.** Every color comes from the color scheme through `Tones`. With "Wallpaper colors" (Android 12 and later) the same rules run on the phone's scheme. Widgets and the live notification always keep the app's own palette, because the color behind them is not known.

## Typography

**Display Font:** Geist (bundled, SIL Open Font License), for headings and all figures
**Body Font:** the system font, usually Roboto; Noto Sans for Traditional Chinese

**Character:** Geist's even, slightly mechanical digits carry the numbers. Everything read as a sentence stays in the font the rest of the phone uses.

### Hierarchy

- **Hero figure** (600, 84sp/84sp, -3sp): what is left of the main window. One per page. It shrinks before it wraps.
- **Row figure** (600, 24sp/28sp): totals and the figure that ends a row of the full window list.
- **Inline figure** (400, 15sp/20sp): tokens, costs and times in dense rows.
- **Headline** (600, 28sp/36sp): the title of the four main pages.
- **Title large** (600, 22sp/28sp): the title of every page opened from there.
- **Title medium** (600, 16sp/24sp): section headings, a window's name, button text.
- **Body** (400, 16sp/24sp and 14sp/20sp): rows, and what explains them in muted ink.

### Named Rules

**The Tabular Rule.** Every number uses tabular digits, and a column is as wide as its widest value, so figures line up from row to row.

**The Unbroken Identity Rule.** A name may wrap, but an account's address or plan moves to the next line whole. A long one gets a line of its own.

**The Unknown Rule.** A value the hub did not send is "—", never zero, and TalkBack says that it is unknown.

## Layout

Every page is a title row on the ground and one sheet that takes the rest. The title row is 72 dp high, 52 dp when the window is under 480 dp high. Lists scroll on the sheet and under its shoulders.

- The sheet's margin is 12 dp; text starts at 28 dp, inside a group and outside it, so every line of a page shares one left edge.
- Sections are 28 dp apart, a heading 10 dp above its group, segments of a group 2 dp apart.
- From 600 dp of width the bottom bar becomes a rail on the ground, and the main window stands beside the list when both fit (300 to 400 dp for the window, at least 320 dp for the list).
- The page's column stops at 640 dp and stays at the left, so a figure is never far from its name.
- Where the system shows three buttons instead of a gesture bar, the sheet's tone at 92 % lies behind them.

At large text a switch leaves its heading's line and takes the full width, a compact row gives up its meter before its name, and a table becomes two lines.

## Elevation & Depth

There are no shadows. Depth is tone alone: ground, sheet, inset. What lies above the page is a floating sheet over a scrim, and during a back gesture the page behind is shaded as the system does it: by 20 %, in the dark theme by 80 %.

**The No Lines Rule.** Groups are set apart by the 2 dp gap and their corners. There are no dividers and no outlined boxes; the only outline is that of Material's filter chips on the Sessions page.

## Shapes

Corners follow what they sit in. The sheet has 32 dp shoulders; a group lies 12 dp inside it and has 20 dp corners, so the two curves share a center. Corners between two segments of one group are 4 dp.

Shape also shows state, on Material's springs: a pressed or chosen segment rounds off to 20 dp on all corners, a pressed button gets squarer, a chosen part of a connected switch becomes a pill.

## Components

### Buttons

- **Main button:** indigo, 56 dp high, fully round, title-medium text. One per page.
- **Side button:** slate wash, 40 dp high, or 56 dp beside a main button and for "Stop".
- **Bar button:** a 48 dp circle in the sheet's tone on the ground. Two that belong together (live mode and Settings) are joined with a 2 dp gap and 8 dp inner corners. The live button turns indigo while a session runs.

### Navigation

Four destinations in Material's short navigation bar, in the sheet's own tone, with labels at all times; the current one has a filled icon on a slate-wash pill. On wide windows the same four are a 96 dp rail.

### The main window (signature)

The only filled block of the Overview, also used by live mode and the widgets. Name and plan on top, "Almost used up" as a red pill when it applies, the share as the hero figure, the meter at 16 dp, then the reset time with its countdown. Its figure rolls when it changes. The block is indigo wash, or critical wash at the low limit.

### The pace meter (signature)

What is left is a rounded bar from the left, the rest a paler bar after a 3 dp gap. A dot, 42 % of the meter's height, marks how much of the period's time is left. A bar that ends before its dot is being used up faster than time passes. While live mode follows the window the fill becomes a moving wave, which stands still when animations are off, and the dot shows only past its end. A window without a length has no dot, and a balance has no red.

### Segments and groups

Rows are Material's segmented list items on the inset: 16 dp beside the text, 14 dp above and below. A row that opens something names it to TalkBack. A row with a switch is one touch target. A chosen option turns slate wash, rounds off and carries a check.

### Window rows

Name and plan with the share on one line, a full-width meter under them, then the reset time and the countdown. The compact style puts name, a 48 dp meter, share and reset time on one line; the text style leaves the meter out. A critical row shows the round exclamation sign before its figure.

### Connected switches

Period, range and page are chosen with connected buttons, 36 dp high in a 48 dp target, beside the section's heading when they fit.

### Sheets

Every choice, form and explanation comes in a floating sheet, 8 dp from the window's edges with 32 dp corners, a handle and a close button. Rows in it have the corners that follow. Choosing closes the sheet first and then changes the page, so the change is seen. Only what takes something away asks in a dialog.

### Charts

Daily bars with rounded tops in indigo on the inset, and a 12-month calendar in five steps of the same ramp with a key that names the metric. A day is a touch target of its own and is spoken with its date and figure. Today has a ring.

### Lines that say something is wrong

An amber line in stale wash names what stopped reporting and since when, and opens Devices. Data that is out of date is marked where it is shown. An error says what happened and what to do, and leaves the last figures on the page.

### Widgets

Four Glance widgets in the app's own palette, light and dark with the system. "Quota window" is the main window as a block, "Summary" puts it above today's figures, "All windows" is a group of rows on the sheet, "Today's usage" is the sheet with two figures. Figures step from 48 to 36 to 22 sp by the room there is; captions are never below 14 sp. A widget says from when its data is and drops parts in a fixed order: decoration first, the share last.

### The live notification

The system's `ProgressStyle` with the app's meter colors: what is left and the rest, with a break at the low limit, and red once what is left falls below it. It has no custom layout, so that Android can promote it.

A session that follows only the token speed has no bar: the speed is the title, and the line below names the models at work, the computers if the user wants them named, or else the kind of speed. The number of computers in a sum stands beside the app's name when they are not named. Expanded, each model and computer has a line with its speed, the fastest first; where the lines run out, each computer gets one. While no model works it asks for no promotion and hides from the lock screen, so only the line in the shade is left.

The small icon is the user's choice of five filled or strong shapes. All of them work in one tint, because the system colors them.

### Icon

Two meters in white on indigo, one long and one short. The themed layer is the same drawing in one tint.

### Motion

Shapes and meters run on Material's expressive springs. Changing pages takes the times and curves of Android's own change between activities, as Material asks for moving forward and back, so the app feels like the system around it. The sources are in [docs/research/android-ui.md](docs/research/android-ui.md). Android's "Remove animations" setting stops all of it.

- **Opening a page:** both pages move 96 dp to the left in 450 ms on the emphasized curve. The new one fades in within 90 ms, after 50 ms.
- **Going back:** the same way in the other direction. The page that leaves is gone after 90 ms, and the one below takes touches from then on.
- **Going back by gesture:** the page shrinks to 90 % with the corners of the screen and follows the finger up and down, always 8 dp clear of the edge. From the left edge it moves to the right, from the right edge it shrinks in place. The real page behind it moves along, 96 dp to the left and shaded. Letting go finishes the way back; a quick flick presses both pages down for a moment first. Moving the finger back cancels it.
- **Going back from another tab to Overview by gesture:** the content of the tab shrinks in the same way, then the tabs change.
- **Changing tabs, or one day for the next:** the old page fades out in 90 ms before the new one fades in within 210 ms. They are equals, so nothing slides.
- **Figures and meters:** a new value rolls or grows from the old one. Nothing plays on first show.

## Do's and Don'ts

### Do:

- **Do** lead with what is left and when it returns; usage follows, devices come last.
- **Do** use `Look.tones` and the color scheme. A literal color belongs in `Colors.kt` only.
- **Do** put a sign or a word next to every red or amber.
- **Do** keep touch targets at 48 dp, also where the drawing is smaller.
- **Do** use the shared segment, sheet and switch before drawing a new one.
- **Do** check each change in both languages, both themes and at 1.3 text size.
- **Do** say what a phone cannot do and which setting changes it.

### Don't:

- **Don't** put a container inside a container of the same tone, or make a grid of equal cards.
- **Don't** add shadows, gradients, blur or divider lines.
- **Don't** use red for a figure that is only negative, or for a balance.
- **Don't** show a missing value as zero, or old data without its time.
- **Don't** animate for decoration, or on first show.
- **Don't** break an address, a time or an amount across lines.
- **Don't** borrow marks, colors or type from Token Monitor, Claude or any provider whose limits are shown.
