---
name: Token Monitor Mobile
description: A read-only Android client that reads plan quota like a station departure board.
colors:
  navy-shell: "#1F2A6B"
  navy-shell-night: "#1A2359"
  on-shell: "#FFFFFF"
  on-shell-muted: "#B9C1E8"
  on-shell-muted-night: "#AEB6E0"
  shell-track: "#3A4690"
  shell-track-night: "#323D80"
  hand-red: "#FF4B3E"
  hand-red-night: "#FF5A4E"
  critical-red: "#C8201A"
  critical-red-night: "#FF6A5E"
  stale-amber: "#A35200"
  stale-amber-night: "#F2A93B"
  paper: "#FFFFFF"
  ink: "#111216"
  ink-muted: "#555A66"
  outline-grey: "#8A8F9C"
  hairline: "#DADCE2"
  meter-track: "#E4E6EB"
  night: "#0D0E12"
  night-ink: "#EEEFF2"
  night-ink-muted: "#A6AAB5"
  night-outline: "#6E7380"
  night-hairline: "#2B2E36"
  night-meter-track: "#2A2D35"
  primary-night: "#B4BDF2"
typography:
  figure-hero:
    fontFamily: "Geist, sans-serif"
    fontSize: "88sp"
    fontWeight: 500
    lineHeight: "88sp"
    letterSpacing: "-2.5sp"
    fontFeature: "tnum"
  figure-row:
    fontFamily: "Geist, sans-serif"
    fontSize: "26sp"
    fontWeight: 500
    lineHeight: "30sp"
    letterSpacing: "-0.4sp"
    fontFeature: "tnum"
  figure-inline:
    fontFamily: "Geist, sans-serif"
    fontSize: "15sp"
    fontWeight: 400
    lineHeight: "20sp"
    letterSpacing: "0sp"
    fontFeature: "tnum"
  headline-md:
    fontFamily: "Geist, sans-serif"
    fontSize: "28sp"
    fontWeight: 500
    lineHeight: "36sp"
    letterSpacing: "-0.25sp"
    fontFeature: "tnum"
  headline-sm:
    fontFamily: "Geist, sans-serif"
    fontSize: "24sp"
    fontWeight: 500
    lineHeight: "32sp"
    letterSpacing: "0sp"
    fontFeature: "tnum"
  title-lg:
    fontFamily: "Geist, sans-serif"
    fontSize: "22sp"
    fontWeight: 500
    lineHeight: "28sp"
    letterSpacing: "0sp"
    fontFeature: "tnum"
  title-md:
    fontFamily: "Geist, sans-serif"
    fontSize: "16sp"
    fontWeight: 600
    lineHeight: "24sp"
    letterSpacing: "0sp"
    fontFeature: "tnum"
  title-sm:
    fontFamily: "Geist, sans-serif"
    fontSize: "14sp"
    fontWeight: 600
    lineHeight: "20sp"
    letterSpacing: "0sp"
    fontFeature: "tnum"
  body-lg:
    fontFamily: "Roboto, sans-serif"
    fontSize: "16sp"
    fontWeight: 400
    lineHeight: "24sp"
    letterSpacing: "0sp"
  body-md:
    fontFamily: "Roboto, sans-serif"
    fontSize: "14sp"
    fontWeight: 400
    lineHeight: "20sp"
    letterSpacing: "0sp"
  body-sm:
    fontFamily: "Roboto, sans-serif"
    fontSize: "12sp"
    fontWeight: 400
    lineHeight: "16sp"
    letterSpacing: "0sp"
  label-lg:
    fontFamily: "Roboto, sans-serif"
    fontSize: "14sp"
    fontWeight: 500
    lineHeight: "20sp"
    letterSpacing: "0sp"
  label-md:
    fontFamily: "Roboto, sans-serif"
    fontSize: "12sp"
    fontWeight: 500
    lineHeight: "16sp"
    letterSpacing: "0sp"
rounded:
  none: "0dp"
  field: "2dp"
spacing:
  hairline-gap: "2dp"
  inline-gap: "6dp"
  marker: "8dp"
  signal-gap: "12dp"
  row-vertical: "14dp"
  page-margin: "16dp"
  column-gap: "16dp"
  board-bottom: "20dp"
  section-top: "28dp"
  touch-min: "48dp"
  row-min: "56dp"
components:
  top-bar:
    backgroundColor: "{colors.navy-shell}"
    textColor: "{colors.on-shell}"
    typography: "{typography.title-lg}"
    rounded: "{rounded.none}"
  board:
    backgroundColor: "{colors.navy-shell}"
    textColor: "{colors.on-shell}"
    typography: "{typography.figure-hero}"
    padding: "4dp 16dp 20dp 16dp"
  departure-row:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.figure-row}"
    padding: "14dp 16dp"
  departure-row-critical:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.critical-red}"
    typography: "{typography.figure-row}"
    padding: "14dp 16dp"
  signal-line-stale:
    textColor: "{colors.stale-amber}"
    typography: "{typography.body-md}"
    padding: "10dp 16dp"
    height: "48dp"
  section-heading:
    textColor: "{colors.ink-muted}"
    typography: "{typography.title-sm}"
    padding: "28dp 16dp 8dp 16dp"
  navigation-bar:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.label-md}"
  button-primary:
    backgroundColor: "{colors.navy-shell}"
    textColor: "{colors.on-shell}"
    typography: "{typography.label-lg}"
    rounded: "{rounded.field}"
    padding: "14dp 20dp"
  text-field:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.body-lg}"
    rounded: "{rounded.field}"
---

# Design System: Token Monitor Mobile

## Overview

**Creative North Star: "The Station Clock"**

Quota is read the way a traveller reads a departure board: every window states what is left and the minute it comes back. The system is Swiss railway clock and International Typographic Style carried onto Material 3: a white ground (near-black at night), black ink, one committed field of departure-board navy, and a single signal red that belongs to the clock's hand. It refuses the dashboard of donut rings, tile grids and tonal cards.

Density is calm, not sparse and not packed. One figure owns the top of the Overview, set very large on the navy board; everything below sits on a flush-left grid of hairline-ruled rows, where tabular figures line up in columns of reset times and percentages. Depth does not exist: no shadows, no gradients, no tonal elevation. Hierarchy comes only from the navy field, the numeral ladder and the hairlines.

Time moves like a station clock. The countdown steps once a minute, on the minute, with no easing, and nothing on screen glides or pulses to suggest liveness. Freshness is stated in words and amber, never implied by motion.

User display settings never change the system: forcing light or dark swaps between the same two palettes, "used" percentages change only the figure and its label (meters keep filling with what is left, and critical still means little left), and 萬 / 億 token units stay on the numeral ladder.

**Key Characteristics:**
- One navy field: the top app bar and, on Overview, the board under it, as one continuous band.
- One numeral style on a three-step ladder (88sp, 26sp, 15sp), always tabular.
- One red, for the hand and for what is about to run out; amber for what stopped updating.
- Hairline rules and 8dp square markers instead of cards, chips and badges.
- Square corners: 2dp on controls, 0dp everywhere else.
- A fixed palette; no dynamic color.

## Colors

A white-and-ink page with a single navy field and two signal colors that each mean exactly one thing.

### Primary
- **Departure-Board Navy** (navy-shell): the shell. Fills the top app bar on every screen, the Overview board, the setup intro band and the first-load band, so the app never flashes an empty white frame. It is also Material's `primary`: the filled button and the selected navigation icon. At night the shell deepens to navy-shell-night while primary text and icons on the dark page switch to the light periwinkle primary-night.

### Secondary
- **Clock-Hand Red** (hand-red): the hand. Drawn as the 2dp time tick on the board's meter and as the square marker beside the board's critical line. Tuned bright enough to read on navy; never used for text on the page ground.
- **Signal Red** (critical-red): the critical state on the page ground. A critical row's figure, meter fill and hand, its 8dp marker, and blocking connection errors on setup. Mapped to Material's `error` slot. Critical means a window at or below the user's threshold (Settings: 10, 20 or 30% left; 20% by default).

### Tertiary
- **Stale Amber** (stale-amber): data that stopped updating. Stale device lines and markers, a provider marked stale, a failed refresh, the hub's own stale state, and the cleartext-address note on setup.

### Neutral
- **Paper** (paper) and **Night** (night): the page ground in light and dark.
- **Ink** (ink) and **Night Ink** (night-ink): body text, figures and the meter fill of a healthy window.
- **Muted Ink** (ink-muted, night-ink-muted): captions, countdowns, section headings, unselected navigation.
- **Outline Grey** (outline-grey, night-outline): the time tick on a healthy row's meter, and Material outlines.
- **Hairline** (hairline, night-hairline): every rule between rows and the line above the navigation bar.
- **Meter Track** (meter-track, night-meter-track): the empty part of a row meter.
- **On-Shell White** (on-shell), **On-Shell Muted** (on-shell-muted) and **Shell Track** (shell-track): text, secondary text and the empty meter on navy.

### Named Rules
**The One Red Rule.** Red means "this runs out or stops you" and nothing else: the board's hand, a critical window, a blocking error. No red decoration, no red brand accents, no red for merely negative numbers.

**The Red-Off-Navy Rule.** Red text never sits on navy; it fails contrast. On the board the critical state is white text led by a hand-red square marker.

**The Fixed Palette Rule.** No dynamic color. Navy, red and amber carry meaning, and wallpaper-derived colors would blur it.

## Typography

**Display Font:** Geist (bundled variable TTF, SIL OFL 1.1), weights 400, 500 and 600
**Body Font:** the platform sans, Roboto on stock Android (Material's default family)
**Label Font:** the platform sans, same as body

**Character:** Geist gives the figures and headings a precise, engineered voice close to station signage; the platform sans keeps reading copy native and quiet. The pairing splits by job: Geist for anything that names or counts, the system font for anything you read as a sentence.

### Hierarchy
- **Hero figure** (Geist 500, 88sp, line 88sp, tracking -2.5sp, tabular): the board's remaining percent. One per screen, only on Overview.
- **Row figure** (Geist 500, 26sp, line 30sp, tracking -0.4sp, tabular): the figure that ends each departure row, the board's return time, the today strip values (auto-sized down to the inline step when a value is long).
- **Inline figure** (Geist 400, 15sp, line 20sp, tabular): reset times and countdowns in the row's time column (time of day at 500), month and all-time totals, device token counts, the board's "Resets" label and countdown.
- **Headline** (Geist 500, 28sp/36sp on the setup intro; 24sp/32sp for provider names on Limits and the board's empty state).
- **Title** (Geist, 22sp/28sp 500 for the top app bar title; 16sp/24sp 600 for the board identity line and empty-state titles; 14sp/20sp 600 for section headings).
- **Body** (system sans 400, 16sp/24sp, 14sp/20sp, 12sp/16sp, tracking 0): window names, list titles, signal lines, captions and detail lines.
- **Label** (system sans 500, 14sp/20sp for buttons and the board's critical line; 12sp/16sp for navigation labels; tracking 0, sentence case).

### Named Rules
**The Numeral Ladder Rule.** Every figure uses one of three steps: hero 88sp, row 26sp, inline 15sp. All are Geist with tabular digits ("tnum"), so columns of times and percentages align. No fourth size, no proportional digits.

**The Geist-Names-and-Counts Rule.** Display, headline and title styles and every figure are Geist; body and label styles stay on the platform sans with letter spacing 0. The platform sans is never the display voice.

**The No-Eyebrow Rule.** Nothing is set small, uppercase and tracked above a heading. The line above the hero figure is a title-weight identity line in sentence case that carries data (provider and window, plus the account tag when needed), not a decorative kicker.

## Layout

A single compact column on a flush-left grid. Every screen shares one left edge: the 16dp page margin, which the top app bar title also uses. Content lists are lazy columns of full-width rows separated by inset hairlines (inset 16dp at both ends).

Overview reads top to bottom in priority order: the navy board (tightest window as identity line, hero figure, meter, return time with the countdown at the line's end, critical line), then the freshness line, a stale-device line when any device is stale, the departure rows sorted by reset time, a three-cell today strip (tokens, cost, devices reporting) and month and all-time rows.

A departure row is three columns with 16dp gaps: a time column (reset time over countdown), a flexible middle (window name, optional detail line, meter, 6dp apart) and a right-aligned figure column of at least 56dp. Rows pad 14dp vertically. Section headings sit 28dp below the previous block and 8dp above their rows.

Figure columns are sized in inline figures, not fixed dp: the column width is the inline figure's font size converted to dp times a figure count (4.3 for token totals). The time column is measured instead: as wide as the longest reset time and countdown in the user's language ("12:59 PM", "28 d 23 h", "23 小時 59 分"), and never narrower than 5.6 figures, because Chinese countdowns are wider than the figure count that fits English. Android 14 and later scale large text nonlinearly, so a fixed dp width would lag behind its text at large font scales.

Tappable rows are at least 48dp tall (signal lines) or 56dp (settings and switch rows). The layout is edge-to-edge; the navy bar extends under the status bar.

## Elevation & Depth

The system is flat. There are no shadows, no gradients and no tonal elevation: the navigation bar sets tonal elevation to 0 and sits on the page ground. Depth is replaced by one figure-ground contrast, the navy field against the white page, and by hairline rules.

### Named Rules
**The Flat Board Rule.** Nothing casts a shadow or carries a gradient. Separate with a hairline or with the navy field, never with elevation or a tinted card.

**The One Band Rule.** On Overview the navy top bar flows straight into the navy board with no rule or gap between them; they read as one field.

## Shapes

Square. Controls (buttons, text fields, dialogs and menus through Material's small and medium shapes) take a 2dp corner, the minimum that still reads as a control. Large and extra-large shapes are 0dp. Signal markers are 8dp filled squares, never dots. Meters are flat rectangles with square ends; the hand is a 2dp-wide rectangle that overhangs the bar above and below. Material's switch keeps its stock stadium track, the one rounded form on screen.

### Named Rules
**The Square Field Rule.** No pills, no rounded cards, no circular badges. Corners are 2dp on controls and 0dp elsewhere.

## Components

### Buttons
- **Shape:** squared (2dp).
- **Primary:** filled navy with white label (label-lg); the setup Connect button is full width with 14dp by 20dp padding and shows an 18dp white progress ring while testing.
- **Text buttons:** Material text buttons in primary; on settings, the row of text buttons is pulled back 12dp so the label starts on the page margin.
- **States:** Material's state layers; no custom hover or press treatments.

### Inputs / Fields
- **Style:** Material outlined text field with the 2dp field shape, full width, on the page ground.
- **Error:** Material error color (critical-red) on the outline and supporting text. The cleartext note under a valid HTTP address is stale-amber.
- **Secret:** hidden by default, with a visibility toggle icon in the trailing slot.

### Navigation
- **Top app bar:** navy-shell container in every state (scrolled too), white title in Geist title-lg, white icons. Settings lives in the app bar as an icon button; sub-screens show a back arrow.
- **Navigation bar:** three destinations (Overview, Limits, Devices) on the page ground with a hairline above, tonal elevation 0 and a transparent indicator. The selected item shows its filled icon in primary navy and its label in ink; unselected items use outlined icons and muted ink.

### Lists and rows
- **Corner Style:** none; rows are full width.
- **Background:** the page ground.
- **Border:** hairline rules between rows, inset 16dp.
- **Internal Padding:** 14dp vertical, 16dp horizontal.

### The Board (signature)
The navy band under the top app bar on Overview, owned by the tightest window: an identity line (provider and window joined by " · ", title-md, white, followed by the account tag in on-shell-muted when the provider reports several accounts), the hero figure with a muted "left" beside it on a shared baseline, a 10dp meter (white fill on shell-track, hand-red time tick), then "Resets" over the return time on the row step with the countdown right-aligned, and the critical line when the window is at or below the critical threshold. TalkBack reads the board as one sentence. With no limits it shows a headline and a muted explanation instead.

### The Departure Row (signature)
One quota window per row: reset time over countdown, then the window name with its meter, then what is left. A critical row turns its figure, meter fill and hand critical-red and adds an 8dp red square before the figure; a healthy row has an ink fill and an outline-grey hand. TalkBack reads the whole row as one description, including the critical state.

### Meter
A flat bar where the fill is the share of quota left and the hand is a 2dp tick at the share of the window's time left. When the fill stops short of the hand, the quota runs out before the window resets. Row meters are 4dp high; the board's is 10dp. No fill is drawn when the share is unknown.

### Signal Line
An 8dp square marker and one line of body-md text in the signal color, at least 48dp tall; tappable when it leads somewhere (the stale-device line opens Devices). Used for stale devices, a failed refresh and the hub's stale state.

### Account Tag

The note that tells several accounts of one provider apart: the account's plan, or its email (else account name) when the plans match, in body-md muted ink after the name it belongs to, separated by an en space and wrapping with it. Overview rows and the board carry it only when the provider reports more than one account; the Limits provider heading always carries the full note, plan and account joined by " · ", in body-md muted ink on the heading's baseline. Persistent surfaces carry the plan, or a nickname the user typed, never an email or account name from the hub. The user's own plan and nickname replace the hub's everywhere, and Settings decides whether the note shows the account, only nicknames, or only the plan.

### Ranking row and period switch

A model or tool on one row: its name on body-lg (two lines at most), tokens and estimated cost in inline-figure columns on the right, hairlines between rows. The section heading carries the period switch on its right: three words in label-lg, the chosen one in ink over a 2dp ink rule, the others muted, each a 48dp target; no pills or segmented buttons. A capped section ends with a "Show all (N)" text row in primary.

### Compact and text window rows

The all-windows section's alternatives to the departure row. Compact: one line with provider, window kind and account tag, measured by priority (the tag keeps its width, then the window kind, and the provider ellipsizes first), a 4dp meter 48dp wide with its hand, the figure at inline medium and the reset as a clock time today or a weekday later. Text: the same line without the meter and with the full reset time (weekday and clock time); an 8dp red square leads the figure when critical, as on the departure row. In both, the figure and reset columns share one width per section, measured from the widest text, so figures line up. Both keep critical red on the figure (and the compact meter fill) and read as one sentence to TalkBack. Every Overview section, month and all time included, starts with its own heading, so any order keeps sections apart.

### Unknown value
An absent value renders as an em dash ("—") on its normal style, and TalkBack reads it as "Unknown". Absent is never shown as zero.

### Motion
The countdown clock steps once a minute on the minute with no easing or transition. There are no custom animations; only Material's own pull-to-refresh and progress indicators move.

## Do's and Don'ts

### Do:
- **Do** keep every figure on the numeral ladder (88sp, 26sp, 15sp) in Geist with tabular digits.
- **Do** start every screen's content on the 16dp page margin and separate rows with inset hairlines.
- **Do** size figure columns from the inline figure's font size, so they widen with the user's font scale.
- **Do** reserve red for the hand, a window at or below the critical threshold (20% left by default), and blocking errors; use amber for anything stale.
- **Do** show critical on navy as white text led by a hand-red square.
- **Do** render an absent value as "—" that TalkBack reads as "Unknown".
- **Do** step time once a minute, on the minute, with no easing.
- **Do** draw the meter fill as quota left and the hand as window time left.

### Don't:
- **Don't** add shadows, gradients, tonal elevation or tinted cards.
- **Don't** round anything beyond 2dp; no pills, rounded cards or circular badges.
- **Don't** turn on dynamic color or add a second accent hue.
- **Don't** set red text on navy.
- **Don't** use the platform sans for display, headline, title or figure styles, or add letter spacing to body and label styles.
- **Don't** add small uppercase tracked eyebrows or kickers above headings.
- **Don't** show an absent value as 0 or 0%.
- **Don't** animate figures, meters or countdowns to suggest liveness.
- **Don't** use donut rings, gauges or tile grids for quota.
