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
  pale-ink: "#B9BDC7"
  night: "#0D0E12"
  night-ink: "#EEEFF2"
  night-ink-muted: "#A6AAB5"
  night-outline: "#6E7380"
  night-hairline: "#2B2E36"
  night-meter-track: "#2A2D35"
  night-pale-ink: "#484C57"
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
  widget-figure-board:
    fontFamily: "sans-serif"
    fontSize: "48sp"
    fontWeight: 500
  widget-figure-compact:
    fontFamily: "sans-serif"
    fontSize: "36sp"
    fontWeight: 500
  widget-figure-strip:
    fontFamily: "sans-serif"
    fontSize: "22sp"
    fontWeight: 500
  widget-caption:
    fontFamily: "sans-serif"
    fontSize: "14sp"
    fontWeight: 400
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
  subscription-row:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.figure-inline}"
    padding: "14dp 16dp"
  subscription-row-ended:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink-muted}"
    typography: "{typography.figure-inline}"
    padding: "14dp 16dp"
  provider-total-row:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.figure-inline}"
    padding: "12dp 16dp"
  state-line-stale:
    textColor: "{colors.stale-amber}"
    typography: "{typography.body-md}"
    padding: "0dp 16dp 12dp 16dp"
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
  figure-cell:
    textColor: "{colors.ink}"
    typography: "{typography.figure-row}"
  ranking-row:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.body-lg}"
    padding: "12dp 16dp"
    height: "48dp"
  ranking-row-unattributed:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink-muted}"
    typography: "{typography.body-lg}"
    padding: "12dp 16dp"
    height: "48dp"
  composition-bar:
    backgroundColor: "{colors.meter-track}"
    rounded: "{rounded.none}"
    height: "10dp"
    padding: "0dp 16dp"
  composition-row:
    textColor: "{colors.ink}"
    typography: "{typography.body-lg}"
    padding: "12dp 16dp"
  composition-marker:
    backgroundColor: "{colors.pale-ink}"
    rounded: "{rounded.none}"
    size: "8dp"
  note:
    textColor: "{colors.ink-muted}"
    typography: "{typography.body-md}"
    padding: "14dp 16dp"
  page-switch:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.label-lg}"
    padding: "0dp 8dp"
    height: "48dp"
  page-switch-unselected:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink-muted}"
    typography: "{typography.label-lg}"
    padding: "0dp 8dp"
    height: "48dp"
  session-row:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.body-lg}"
    padding: "12dp 16dp"
    height: "48dp"
  session-caption:
    textColor: "{colors.ink-muted}"
    typography: "{typography.body-sm}"
  session-name:
    textColor: "{colors.ink}"
    typography: "{typography.title-lg}"
    padding: "12dp 16dp 0dp 16dp"
  fact-row:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.body-lg}"
    padding: "12dp 16dp"
    height: "48dp"
  fact-label:
    textColor: "{colors.ink-muted}"
    typography: "{typography.body-md}"
  metric-cell:
    textColor: "{colors.ink}"
    typography: "{typography.figure-row}"
    height: "48dp"
  metric-cell-unselected:
    textColor: "{colors.ink-muted}"
    typography: "{typography.figure-row}"
    height: "48dp"
  daily-bar:
    backgroundColor: "{colors.ink}"
    rounded: "{rounded.none}"
    height: "120dp"
    padding: "8dp 16dp 0dp 16dp"
  calendar-day:
    backgroundColor: "{colors.meter-track}"
    rounded: "{rounded.none}"
  calendar-key-step:
    backgroundColor: "{colors.pale-ink}"
    rounded: "{rounded.none}"
    size: "10dp"
  day-step:
    textColor: "{colors.ink-muted}"
    typography: "{typography.body-md}"
    height: "48dp"
  widget-single-window:
    backgroundColor: "{colors.navy-shell}"
    textColor: "{colors.on-shell}"
    typography: "{typography.widget-figure-board}"
    padding: "16dp"
  widget-single-window-compact:
    backgroundColor: "{colors.navy-shell}"
    textColor: "{colors.on-shell}"
    typography: "{typography.widget-figure-compact}"
    padding: "12dp"
  widget-all-windows:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.widget-figure-strip}"
    padding: "12dp"
  widget-today:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.widget-figure-compact}"
    padding: "12dp"
  widget-summary-band:
    backgroundColor: "{colors.navy-shell}"
    textColor: "{colors.on-shell}"
    typography: "{typography.widget-figure-compact}"
    padding: "12dp"
  widget-summary-strip:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    typography: "{typography.widget-figure-strip}"
    padding: "12dp"
  widget-stamp:
    textColor: "{colors.ink-muted}"
    typography: "{typography.widget-caption}"
  widget-stamp-stale:
    textColor: "{colors.stale-amber}"
    typography: "{typography.widget-caption}"
  widget-stamp-stale-on-shell:
    textColor: "{colors.stale-amber-night}"
    typography: "{typography.widget-caption}"
---

# Design System: Token Monitor Mobile

## Overview

**Creative North Star: "The Station Clock"**

Quota is read the way a traveller reads a departure board: every window states what is left and the minute it comes back. Money reads the same way: a balance states what is left and a spend window what it spent, each in its own currency, and a recorded plan states the day it next charges over the days left. The system is Swiss railway clock and International Typographic Style carried onto Material 3: a white ground (near-black at night), black ink, one committed field of departure-board navy, and a single signal red that belongs to the clock's hand. It refuses the dashboard of donut rings, tile grids and tonal cards.

Density is calm, not sparse and not packed. One figure owns the top of the Overview, set very large on the navy board; everything below sits on a flush-left grid of hairline-ruled rows, where tabular figures line up in columns of reset times and percentages. Depth does not exist: no shadows, no gradients, no tonal elevation. Hierarchy comes only from the navy field, the numeral ladder and the hairlines.

Usage reads as the board's manifest: where a period's tokens went, itemised by what carried them, by workspace and by conversation, with every figure accounted for down to a named remainder ("Unattributed", "No project"). Every index stays a ledger of names and figures: no avatars, message bubbles, status pills or card stacks. Proportion is one flat bar cut on a neutral ramp, keyed by rows that carry the figures; there are no rings, stacked areas or KPI tiles. Trends lays the same ledger along the calendar, one mark per day: an ink column for each day of a range and a square on the same neutral ramp for each day of the year, so the shape of the work shows before any figure is read. No line charts, gradient fills, multi-hue heatmaps or tooltips.

Time moves like a station clock. The countdown steps once a minute, on the minute, with no easing, and nothing on screen glides or pulses to suggest liveness. Freshness is stated in words and amber, never implied by motion.

User display settings never change the system: forcing light or dark swaps between the same two palettes, "used" percentages change only the figure and its label (meters keep filling with what is left, and critical still means little left), and 萬 / 億 token units stay on the numeral ladder.

**Key Characteristics:**
- One navy field: the top app bar and, on Overview, the board under it, as one continuous band.
- One numeral style on a three-step ladder (88sp, 26sp, 15sp), always tabular.
- One red, for the hand and for what is about to run out; amber for what stopped updating.
- Hairline rules and 8dp square markers instead of cards, chips and badges.
- Proportion as one flat neutral bar keyed by figure rows, never a ring or a hue.
- Days as square-ended ink columns and neutral squares, never a line chart or a hue.
- Square corners: 2dp on controls, 0dp everywhere else.
- A fixed palette; no dynamic color.

## Colors

A white-and-ink page with a single navy field and two signal colors that each mean exactly one thing.

### Primary
- **Departure-Board Navy** (navy-shell): the shell. Fills the top app bar on every screen, the Overview board, the setup intro band and the first-load band, so the app never flashes an empty white frame. It is also Material's `primary`: the filled button and the selected navigation icon. At night the shell deepens to navy-shell-night while primary text and icons on the dark page switch to the light periwinkle primary-night.

### Secondary
- **Clock-Hand Red** (hand-red): the hand. Drawn as the 2dp time tick on the board's meter and as the square marker beside the board's critical line. Tuned bright enough to read on navy; never used for text on the page ground.
- **Signal Red** (critical-red): the critical state on the page ground. A critical row's figure, meter fill and hand, its 8dp marker, and blocking connection errors on setup. Mapped to Material's `error` slot. Critical means a window at or below the user's threshold (Settings: 10, 20 or 30% left; 20% by default). Only a window with a share left can be critical: a balance's derived meter and an ended subscription never turn red.

### Tertiary
- **Stale Amber** (stale-amber): data that stopped updating. Stale device lines and markers, a provider marked stale, a failed refresh, the hub's own stale state, subscriptions that could not refresh or load, and the cleartext-address note on setup.

### Neutral
- **Paper** (paper) and **Night** (night): the page ground in light and dark.
- **Ink** (ink) and **Night Ink** (night-ink): body text, figures and the meter fill of a healthy window and of a balance; on Trends, the daily columns, the calendar's top level and today's ring.
- **Muted Ink** (ink-muted, night-ink-muted): captions, countdowns, section headings, unselected navigation, notes where the hub sent no figures, the "Unattributed" row, the unchosen metric figure, a subscription row's days left and every part of an ended plan's row; on the composition bar, uncached input; on the calendar, level 3.
- **Outline Grey** (outline-grey, night-outline): the time tick on a healthy row's meter, and Material outlines; on the composition bar, cache writes, and the 1dp edge of the unclassified marker; the daily chart's 1dp baseline and the calendar's level 2.
- **Pale Ink** (pale-ink, night-pale-ink): the lightest step of the composition ramp, cache reads, sitting between Outline Grey and Meter Track in both themes; the calendar's level 1. Used nowhere else.
- **Hairline** (hairline, night-hairline): every rule between rows, the line above the navigation bar, and the daily chart's peak line.
- **Meter Track** (meter-track, night-meter-track): the empty part of a row meter; on the composition bar, the unclassified part; a calendar day without usage, and a pressed daily column behind its bar.
- **On-Shell White** (on-shell), **On-Shell Muted** (on-shell-muted) and **Shell Track** (shell-track): text, secondary text and the empty meter on navy.

### Named Rules
**The One Red Rule.** Red means "this runs out or stops you" and nothing else: the board's hand, a critical window, a blocking error. No red decoration, no red brand accents, no red for merely negative numbers. An ended plan is muted and a balance's meter stays ink: neither is a quota running out.

**The Red-Off-Navy Rule.** Red text never sits on navy; it fails contrast. On the board the critical state is white text led by a hand-red square marker.

**The Fixed Palette Rule.** No dynamic color. Navy, red and amber carry meaning, and wallpaper-derived colors would blur it.

**The Neutral Ramp Rule.** Parts of a whole are told apart by lightness, never by hue: ink (output), muted ink (uncached input), outline grey (cache write), pale ink (cache read) and the empty track (unclassified). The year calendar's five levels climb the same ramp: meter track (0), pale ink (1), outline grey (2), muted ink (3), ink (4). Red and amber stay reserved for critical and stale, and navy stays the shell.

### Home-screen widgets

The widgets add no colors. They take the app's roles as fixed day / night pairs instead of Glance's wallpaper-derived default theme. On navy (the single-window widget and the summary's top band): navy-shell (navy-shell-night at night), on-shell figures and identity line in both themes, on-shell-muted captions, and a board meter of on-shell fill on shell-track crossed by the hand-red hand. On paper (all windows, today's usage, the summary's strip): paper (night) ground, ink figures, muted-ink captions, hairline rules, and row meters with an ink fill on meter-track and an outline-grey hand; a window at or below the critical threshold turns its fill, hand, figure and 8dp square critical-red. Stale data and a failed refresh are amber with a square, as in the app. The pickers' static previews draw the same values from day and night color resources.

**The Bright Amber on Navy Rule.** On navy, stale and a failed refresh use stale-amber-night in both themes, because stale-amber fails contrast on navy. On paper the amber keeps its day / night pair.

## Typography

**Display Font:** Geist (bundled variable TTF, SIL OFL 1.1), weights 400, 500 and 600
**Body Font:** the platform sans, Roboto on stock Android (Material's default family)
**Label Font:** the platform sans, same as body

**Character:** Geist gives the figures and headings a precise, engineered voice close to station signage; the platform sans keeps reading copy native and quiet. The pairing splits by job: Geist for anything that names or counts, the system font for anything you read as a sentence.

### Hierarchy
- **Hero figure** (Geist 500, 88sp, line 88sp, tracking -2.5sp, tabular): the board's remaining percent. One per screen, only on Overview.
- **Row figure** (Geist 500, 26sp, line 30sp, tracking -0.4sp, tabular): the figure that ends each departure row (a share, or the money a balance has left or a spend window spent), the board's return time, and every figure cell: the today strip values, the subscriptions' monthly total, the Usage totals and Trends' range totals, activity and speed cells (auto-sized down to the inline step when a value is long).
- **Inline figure** (Geist 400, 15sp, line 20sp, tabular): reset times and countdowns in the row's time column (time of day at 500), month and all-time totals, device token counts, the board's "Resets" label and countdown, ranking tokens and costs, composition tokens and shares, and the cache-hit share; on Limits, a subscription row's day (500) over its days left, its price or this month's top-ups, and each provider's monthly total.
- **Headline** (Geist 500, 28sp/36sp on the setup intro; 24sp/32sp for provider names on Limits, the Subscriptions heading as their peer, and the board's empty state).
- **Title** (Geist, 22sp/28sp 500 for the top app bar title and a session's name at the head of its detail; 16sp/24sp 600 for the board identity line and empty-state titles; 14sp/20sp 600 for section headings).
- **Body** (system sans 400, 16sp/24sp, 14sp/20sp, 12sp/16sp, tracking 0): window names, list titles, signal lines, captions and detail lines; a session row's caption is 12sp, a fact's label 14sp and its value 16sp; the daily chart's peak figure and dates, month labels and the calendar key are 12sp, the day steps 14sp.
- **Label** (system sans 500, 14sp/20sp for buttons, the board's critical line and the words of the period, range and page switches; 12sp/16sp for navigation labels; tracking 0, sentence case).

### Named Rules
**The Numeral Ladder Rule.** Every figure uses one of three steps: hero 88sp, row 26sp, inline 15sp. All are Geist with tabular digits ("tnum"), so columns of times and percentages align. No fourth size, no proportional digits.

**The Left-Outweighs-Price Rule.** What a window has left or spent takes the row figure; what something costs (a plan's price, this month's top-ups, a provider's monthly total) takes the inline figure, one step down, so a price never outweighs what is left. The one money figure on the row step outside a window is the subscriptions' monthly total, as a figure cell.

**The Geist-Names-and-Counts Rule.** Display, headline and title styles and every figure are Geist; body and label styles stay on the platform sans with letter spacing 0. The platform sans is never the display voice.

**The No-Eyebrow Rule.** Nothing is set small, uppercase and tracked above a heading. The line above the hero figure is a title-weight identity line in sentence case that carries data (provider and window, plus the account tag when needed), not a decorative kicker.

### Home-screen widgets

**Widget Font:** the device's default family (Roboto on stock Android), weights 400 and 500.

Glance cannot load the bundled Geist, set letter spacing or turn on tabular figures, so widgets are the one place where the platform sans names and counts (an approved exception). Figures, the identity line, a departure row's reset time and this month's figures are medium (500); every other line is regular (400). Line heights are not fixed: each widget measures its texts ahead with the device's own font at the platform's sp conversion, never smaller than at the default font size, and picks the arrangement from those measurements.

- **Board figure** (500, 48sp): the single-window board, and the summary's band when it is tall enough for the board.
- **Compact figure** (500, 36sp): the single window one cell row high, the board when 48sp would drop its identity line, today's figures where they fit.
- **Strip figure** (500, 22sp): the step below 36sp; departure-row figures on all windows, the summary's strip.
- **Caption** (400, 14sp): every line of words: reset lines, stamps, "left", strip captions, "N more", message bodies. It is also the last figure step, where even 22sp does not fit.

**The Widget Ladder Rule.** On widgets, figures step 48, 36 and 22sp over 14sp captions, and the step is chosen by what fits the widget's current size, never by a fixed cell count. No other sizes on widgets; the app keeps its own ladder.

## Layout

A single compact column on a flush-left grid. Every screen shares one left edge: the 16dp page margin, which the top app bar title also uses. Content lists are lazy columns of full-width rows separated by inset hairlines (inset 16dp at both ends).

Wide windows (600dp and up: a phone on its side, an unfolded foldable, a tablet) restructure instead of stretching. The navigation bar becomes a rail under the full-width navy bar, and a page's column stops at 640dp on the shared left edge, so a figure stays near the name it belongs to; the room beside it stays empty and still scrolls the list. Overview puts the board in a pane of its own when the room beside the rail holds both: 44% of it, between 300 and 400dp, next to a list of at least 320dp. Narrower than that, the board stays on top of the list. Lists and the board pane run to the bottom edge and clear the system's navigation area with their own padding. On windows shorter than 480dp the top app bar drops from 64 to 48dp, the height of its targets.

Overview reads top to bottom in priority order: the navy board (tightest window as identity line, hero figure, meter, return time with the countdown at the line's end, critical line), then the freshness line, a stale-device line when any device is stale, the departure rows sorted by reset time, a three-cell today strip (tokens, cost, devices reporting) and month and all-time rows.

A departure row is three columns with 16dp gaps: a time column (reset time over countdown), a flexible middle (window name, optional detail line, meter, 6dp apart) and a right-aligned figure column wide enough for any percentage ("100%", or two figures with the critical square), so the meters of a list are equally long. Rows pad 14dp vertically. Section headings sit 28dp below the previous block and 8dp above their rows.

Limits is one block per provider account: the headline-sm provider heading, its departure rows (a balance's grants and spend captions under its first credits row), then the account's subscription rows, closed by a hairline. After the last block come the Subscriptions section, the hidden-accounts line and the not-set-up toggle. Subscription rows share the departure row's measured time column, so their days line up with reset times above them.

Figure columns are sized in inline figures, not fixed dp: the column width is the inline figure's font size converted to dp times a figure count (4.3 for token totals). The time column is measured instead: as wide as the longest reset time and countdown in the user's language ("12:59 PM", "28 d 23 h", "23 小時 59 分"), and never narrower than 5.6 figures, because Chinese countdowns are wider than the figure count that fits English. Android 14 and later scale large text nonlinearly, so a fixed dp width would lag behind its text at large font scales.

Usage has four pages, picked by the page switch pinned under the top app bar ("Tools & models | Projects | Sessions | Trends", a hairline under it); the page scrolls beneath it, and each page keeps its own scroll position. Every page then starts with the freshness line. Tools & models: the "Tokens" heading carrying the period switch, the period's figure cells (tokens, estimated cost), the composition bar across the page margins 20dp below the cells, then 12dp of space and the composition rows and the cache-hit line, then Tools and Models under their own headings. Projects: the "Projects" heading carrying the period switch, then the project rows with "No project" last. Sessions: the "Sessions" heading carrying the period switch, then the session rows, most recently used first. Trends: the "Daily" heading carrying the range switch (14dp above it, like every heading that carries a switch), the range's tokens and cost as the metric switch, the daily bars across the page margins; then "Past 12 months", the year calendar with its key, and the three activity cells 20dp below it; then "Output speed" with three cells and a note. Rows of three cells (activity, speed) split in thirds; the range's two cells keep the Usage totals' 1 : 1.3 split.

A tool or model detail repeats the Tools & models order for its part of the period (three figure cells), then lists the other side: a tool's models, or a model's tools, with Unattributed last. A project detail has the heading and switch, three figure cells, then Tools, Models and the project's Sessions; it has no composition. A session detail leads with the session's name, then the "Tokens" heading with the period where the switch would be, three figure cells, the composition, "About this session", Models, and the Subagents list when the session started any. A day detail leads with its day steps, then the today note on today, the "Tokens" heading, two figure cells (tokens, estimated cost), the composition, "About this day", Tools and Models.

Tappable rows are at least 48dp tall (signal lines, ranking, session and fact rows) or 56dp (settings and switch rows). Composition and ranking rows pad 12dp vertically. The layout is edge-to-edge; the navy bar extends under the status bar.

### Home-screen widgets

Each widget fills its launcher cells as one tap target and one TalkBack sentence. Content sits inside 16dp padding on the single-window board and 12dp everywhere else. Every widget tries its fullest arrangement first and steps down until all its texts fit; a text that does not fit switches to a shorter form before anything is cut with an ellipsis, and optional texts (the identity line, "left", this month) drop out before figures shrink past their step. Widgets never scroll.

Inside: 8dp between a figure and its square or its "left"; 6dp between a stamp's square and its text; 16dp between strip cells, with the cost cell taking 1.3 shares of the spare room as in the app's strip; on all windows, 12dp between the time, name and figure columns and 5dp above and below each row. The refresh action is a 48dp target in a corner, and text stops short of it.

| Widget | Default | Smallest (dp) | Largest (dp) |
| --- | --- | --- | --- |
| Single window | 2×2 | 110 × 110 | 420 × 240 |
| All windows | 4×2 | 250 × 180 | 520 × 480 |
| Today's usage | 2×1 | 110 × 40 | 420 × 240 |
| Summary | 4×2 | 250 × 180 | 520 × 360 |

## Elevation & Depth

The system is flat. There are no shadows, no gradients and no tonal elevation: the navigation bar sets tonal elevation to 0 and sits on the page ground. Depth is replaced by one figure-ground contrast, the navy field against the white page, and by hairline rules.

### Named Rules
**The Flat Board Rule.** Nothing casts a shadow or carries a gradient. Separate with a hairline or with the navy field, never with elevation or a tinted card.

**The One Band Rule.** On Overview the navy top bar flows straight into the navy board with no rule or gap between them; they read as one field. On a wide window the board is a navy pane hanging from the bar down to the bottom edge, still without a rule or gap.

A Usage detail (tool, model, project, session or day) does not float over the main screen: it replaces it whole, with no shadow, scrim or transition.

### Home-screen widgets

Widgets are flat too: one solid ground, no shadow of their own and no gradient. On the summary the navy band flows straight into the paper strip with no rule or gap, as the bar flows into the board on Overview.

## Shapes

Square. Controls (buttons, text fields, dialogs and menus through Material's small and medium shapes) take a 2dp corner, the minimum that still reads as a control. Large and extra-large shapes are 0dp. Signal markers are 8dp filled squares, never dots. Meters are flat rectangles with square ends; the hand is a 2dp-wide rectangle that overhangs the bar above and below. The composition bar is the same flat 10dp rectangle cut into square-ended segments with 2dp gaps of page ground. Daily columns are square-ended rectangles standing on the baseline; calendar days are squares with 2dp gaps, and today's ring is a square 1.5dp ink border, not a circle. Material's switch keeps its stock stadium track, the one rounded form on screen.

### Named Rules
**The Square Field Rule.** No pills, no rounded cards, no circular badges. Corners are 2dp on controls and 0dp elsewhere.

### Home-screen widgets

A widget's outer edge takes the launcher's own widget radius (the platform's system widget background radius, from Android 12 on; older launchers draw widgets square). This is an approved exception and the only corner the system does not set. Everything inside stays square: meters, the hand, 8dp markers, hairlines and the summary's navy band. Layouts carry no bitmaps; meters are solid boxes sized from the widget's current size, and the refresh glyph is a vector drawable.

**The System Edge Rule.** Only a widget's outer edge follows the launcher's radius; nothing inside it rounds.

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
- **Top app bar:** navy-shell container in every state (scrolled too), white title in Geist title-lg on one line (a title that does not fit ends in an ellipsis), white icons. Live mode and Settings live in the app bar as icon buttons (live mode's dot fills its inner ring while a session runs, and TalkBack adds "On"); sub-screens show a back arrow. While an app update waits, a white 8dp square sits at the Settings icon's top right corner, and TalkBack adds "Update available".
- **Navigation bar:** four destinations (Overview, Usage, Limits, Devices) on the page ground with a hairline above, tonal elevation 0 and a transparent indicator. Icons are Material Symbols pairs (Usage takes `analytics`). The selected item shows its filled icon in primary navy and its label in ink; unselected items use outlined icons and muted ink.
- **Navigation rail:** the same four destinations, icons and colors down the start side of a wide window, 80dp wide on the page ground under the navy bar, closed by a vertical hairline. It scrolls when large text makes it taller than the window.
- **Usage page switch:** pinned under the top app bar on the Usage tab, on the page ground: "Tools & models", "Projects", "Sessions" and "Trends" in the period switch's grammar at full width (see Ranking row and period switch), the first word on the left page margin and the last on the right, a full-width hairline under the row. When large text leaves no room for all four (360dp at font scale 1.3), the row scrolls sideways and brings the chosen word into view; the words never wrap or shrink. The choice is remembered, like the period.
- **Details:** tool, model, project, session and day details stack over the main screen with no navigation bar (see Usage detail).

### Lists and rows
- **Corner Style:** none; rows are full width.
- **Background:** the page ground.
- **Border:** hairline rules between rows, inset 16dp.
- **Internal Padding:** 14dp vertical, 16dp horizontal.

### The Board (signature)
The navy band under the top app bar on Overview, owned by the tightest window: an identity line (provider and window joined by " · ", title-md, white, followed by the account tag in on-shell-muted when the provider reports several accounts), the hero figure with a muted "left" beside it on a shared baseline, a 10dp meter (white fill on shell-track, hand-red time tick), then "Resets" over the return time on the row step with the countdown right-aligned, and the critical line when the window is at or below the critical threshold. TalkBack reads the board as one sentence. With no limits it shows a headline and a muted explanation instead.

### The Departure Row (signature)
One quota window per row: reset time over countdown, then the window name with its meter, then what is left. A critical row turns its figure, meter fill and hand critical-red and adds an 8dp red square before the figure; a healthy row has an ink fill and an outline-grey hand. TalkBack reads the whole row as one description, including the critical state.

- **Money window:** a spend window's figure is what it spent, a credits or balance window's what is left, each in its own currency (points bare). On Limits a caption under the name says what is known, in this order: the window's length, "Expires, does not reset" or "Resets or expires", and "Spent of a $X limit" (a spend figure) or "Limit $X". A money window without a reset leaves its time column empty, not "—". The first credits row of an account carries two more caption lines: its grants, soonest expiry first ("$10.00 until Dec 31", "no expiry", "expired"), then its spend by period ("$1.20 spent today · $8.40 this week").
- **Caption wrapping:** caption parts break only between parts, as on the session row; a part that carries money wraps to at most three lines instead of being cut with an ellipsis, so an amount is never lost at large font sizes.

### Meter
A flat bar where the fill is the share of quota left and the hand is a 2dp tick at the share of the window's time left. When the fill stops short of the hand, the quota runs out before the window resets. Row meters are 4dp high; the board's is 10dp. No fill is drawn when the share is unknown.

A balance the hub sends no percentage for gets a derived meter: ink fill on the track and no hand, for display only. It measures this month's inferred funds, not a quota, so it is never critical and never red.

### Subscription row
A recorded plan or top-up ledger in the provider block it binds to, on the departure row's grid (14dp vertical padding, 16dp gaps, hairlines).

- **Time column:** a plan's next charge, the last day it is paid for, or the day it ended (month and day, inline 500) over the days left ("12 d", "today") or "ended" in muted inline figures; a top-up ledger's run-out day over its days left, or nothing when the run-out cannot be projected (points, an unknown currency). The day is never repeated in the caption.
- **Middle:** "Subscription" or "Top-ups this month" in body-lg ("Provider · Plan" for a record bound to no shown account), then caption parts: plan name, "renews monthly" / "does not renew" / "not started", how long it has run, what has been paid; for a ledger, the last top-up, the total and the daily burn ("about $1.10 a day until it runs out"). Parts follow the money caption wrapping.
- **Figure:** the price, or this month's top-ups, in the record's own currency on the inline figure (the Left-Outweighs-Price Rule), at least 56dp wide.
- **Ended:** title, day and figure turn muted ink; never red.
- **Accessibility:** one sentence: title, "Price $20.00", "Next charge Dec 21" / "Paid until …" / "Ended …", then the parts.

### Subscriptions section
The closing block of Limits, shown only when the hub keeps records (or is loading or failed to load them).

- **Heading:** "Subscriptions" in headline-sm ink, 28dp above and 10dp below, a peer of the provider headings, not a muted section heading.
- **State lines:** directly under the heading and before any figure, one body-md line 12dp above what follows: "Could not refresh subscriptions; showing the last copy." in stale amber above the figures it leaves in place, the failed first read in stale amber with the connection message, "Loading subscriptions…" in muted ink. No square: the line sits under its own heading, not in the page's signal stack.
- **Monthly total:** one figure cell, the money a month for active plans and this month's top-ups, 12dp above the rows.
- **Provider totals:** hairline-ruled rows with 12dp vertical padding: the provider name in body-lg over a caption ("≈$42.00 API use this month · 0.2× price"), and its monthly total on the inline figure, baseline-aligned with the name, on one line. Read as one sentence ("API use is 0.2 times the price").
- **Unbound records:** under a muted body-md line ("Recorded for accounts that are not on Limits", 16dp above, 4dp below), subscription rows naming their provider.
- **Closing note:** a muted body-md line saying API use is an estimate at API prices, not money owed.

### Signal Line
An 8dp square marker and one line of body-md text in the signal color, at least 48dp tall; tappable when it leads somewhere (the stale-device line opens Devices). Used for stale devices, a failed refresh and the hub's stale state.

### Account Tag

The note that tells several accounts of one provider apart: the account's plan, or its email (else account name) when the plans match, in body-md muted ink after the name it belongs to, separated by an en space and wrapping with it. Overview rows and the board carry it only when the provider reports more than one account; the Limits provider heading always carries the full note, plan and account joined by " · ", in body-md muted ink on the heading's baseline. Persistent surfaces carry the plan, or a nickname the user typed, never an email or account name from the hub. The user's own plan and nickname replace the hub's everywhere, and Settings decides whether the note shows the account, only nicknames, or only the plan.

### Ranking row and period switch

A model, tool or project on one row: its name on body-lg (two lines at most), tokens and estimated cost in inline-figure columns on the right, hairlines between rows. The section heading carries the period switch on its right: three words in label-lg, the chosen one in ink over a 2dp ink rule, the others muted, each a 48dp target announced as a tab; no pills or segmented buttons. The Usage page switch is the same word, at the width of the page, and Trends' range switch ("7 days", "30 days", "90 days") is the same switch on the "Daily" heading. A capped section ends with a "Show all (N)" text row in primary.

- **Tappable:** every named row, on Overview, on Usage and on a detail, opens its detail for the section's period: a tool's, a model's or a project's. Session rows and the parent-session fact do the same (see Session row and Usage detail). The whole row is the target, at least 48dp tall with 12dp vertical padding, and TalkBack announces the action as "Show details" ("查看明細"). Nothing marks it as tappable: no chevron, no card, no tint. Rows that would open a view of something else open nothing: a project's own tools and models (their details show the whole period, not the project) and the "This session" row.
- **Unattributed:** usage the hub counted but could not name ends the list as one "Unattributed" row in muted ink, after the ranked rows whatever the sort; on Projects the same remainder is "No project". It opens nothing.
- **Tokens only:** where the hub sends a breakdown in tokens alone (a project's tools and models), the cost column stays an empty slot, never a column of dashes, as wide as the cost column of the sessions listed under it, so every token figure on the page lines up. When its tokens are known but no cost is left, its cost is unknown and reads "—", never a zero; a remainder with no tokens and a cost that rounds to nothing is not shown.
- **Unknown split:** when the hub sent no split by tool, model or project at all, the list's heading stays and a note replaces the rows (see Note).

### Session row

A conversation as a ranking row with a second line: its name on body-lg (two lines at most) over a caption in body-sm muted ink, and its tokens and cost in the ranking's measured columns, on the name's first baseline. The name is the conversation's title, else its project and tool joined by " · " ("demo-app · Claude"). The caption says, in this order and only what is known: the tool and the project when a title does not already name them (a project's own list leaves its project out), "Background review" for a review, the clock time it was last used, and how many subagents and reviews it started, counted apart ("1 subagent · 1 review").

- **Caption parts:** each part stays whole; lines break only between parts, the " · " separator sits only between two parts on one line, never at a line's end, and the parts of a line share a baseline (Latin and CJK fallback faces differ in ascent). TalkBack reads the parts as one list.
- **Order and folding:** most recently used first; subagent and review sessions are folded under the session that started the chain, and the row carries the whole group's tokens, cost and last use.
- **Screen only:** session titles and project labels appear on the app's screens and nowhere else: never on widgets, notifications, logs or exports.

### Figure cell

A figure on the row step (Geist 500, 26sp, tabular, ink) over its caption in body-sm muted ink, read by TalkBack as one item. A long figure steps down toward the inline step on one line instead of wrapping, in the full step's height so the captions of neighbouring cells stay level; an absent figure is "—", read as "Unknown". Cells sit side by side with 16dp gaps, tokens taking one share of the width and cost 1.3 shares. Used by the today strip (tokens, cost, devices reporting) and by Usage totals: tokens and "Estimated cost" for a period, plus "Of the period" on a detail. That share is never rounded down to a false zero: anything above 0 and under 1% reads "<1%".

- **Metric switch:** on Trends the range's tokens and estimated cost are the Tokens | Cost switch; there is no second control. Each cell is a selectable tab at least 48dp tall; the chosen figure is ink over a 2dp ink rule 4dp under its caption, the other figure muted, and both captions stay muted. The pair keeps the 1 : 1.3 split. A range without rows reads 0 and $0.00 (no row is no recorded usage).
- **Activity:** "Active days", "Current streak" and "Longest streak" as three cells in thirds; streak figures carry their unit ("6 days") so the captions stay short enough for one line at font scale 1.3.
- **Output speed:** "Today", "This month" and "All time" in thirds, the figure as "55 tok/s" (one decimal below 10, so a slow model does not read as a round figure; unknown is "—"), followed by a Note that says how it is measured. When the hub reported no speed for any period, one Note replaces the cells.

### Token composition bar

How a period's (or one tool's or model's) tokens divide into kinds.

- **Bar:** one flat bar 10dp high across the page margins, segments in proportion with square ends and 2dp gaps of page ground. Parts with no tokens are left out; a part too small to see keeps a 2dp sliver, taken from the widest segment. Order and color follow the Neutral Ramp Rule: cache read (pale-ink), cache write (outline grey), uncached input (muted ink), output (ink), unclassified (meter track).
- **Rows:** under the bar, after 12dp, one hairline-ruled row per part with 12dp vertical padding: an 8dp square marker in the part's color (unclassified, which is the empty track, gets a 1dp outline-grey edge so it shows), the part's name on body-lg, then tokens and share in inline figures. The token and share columns are measured from the widest text across all rows (at least 4.3 and 3 inline figures wide), so every row lines up. Shares use the same "<1%" rule as the figure cell.
- **Cache-hit line:** a last ruled row, "Cache hits, of input", in body-md muted ink, with its share in ink in the share column.
- **Accessibility:** the bar is silent to TalkBack; the rows carry every figure, each row read as one item.
- **Absent:** when the hub did not split the tokens by kind, a note ("The hub did not split these tokens by kind.") takes the bar's place. An empty bar is never drawn.

### Daily bars

The range's days in the chosen metric, one column per day, scaled to the range's busiest day.

- **Chart:** 120dp tall across the page margins, 8dp under the metric cells. Each column is ink, square-ended, standing on a 1dp outline-grey baseline, with 2dp of page ground between columns (1dp once a column is 6dp wide or less); a day with usage is never shorter than 1dp. A hairline across the top marks the peak, with the peak's figure in body-sm muted ink right-aligned above it. Under the baseline, after 6dp, the first and last dates in body-sm muted ink on the margins. No gridlines, axis labels, tooltips or fills.
- **Target:** a column is its own target at the full chart height, so a short bar is as easy to hit as a tall one. There is no ripple, which would not read on a column a few dp wide; a press shows the meter track behind the bar. A tap opens the day's detail, announced as "Show details".
- **Accessibility:** a column is read as "weekday, month day: figure" in the chosen metric; a day without a History row is blank, neither focusable nor clickable, while a day with a row stays a target even where the chosen metric draws it blank ("$0.00"). The peak figure is silent.
- **Absent:** a range with no usage at all is a Note ("No usage in these days."), not an empty chart.

### Year calendar

The past twelve months as small month grids, each day a square shaded by the chosen metric.

- **Grid:** three months to a row, 12dp between months and 16dp between rows; each month a body-sm ink label (the first month and every January carry the year, "Jan 2026") 4dp above its weeks, one week per line starting on the locale's first weekday, square cells with 2dp gaps.
- **Levels:** five steps on the neutral ramp (see the Neutral Ramp Rule), the hub's own level when it sent one. A day inside History without usage, or at level 0 in the chosen metric, is the meter track. Today is ringed in a 1.5dp ink border with the fill inset inside it.
- **Undrawn:** days before History's first row and after the last day covered are not drawn at all, since History holds no record for them, not a record of none; when History starts inside the calendar a muted line under the heading says "History begins on Mar 4, 2026." (a Note).
- **Key:** under the grid, one line: the metric shaded ("Shaded by tokens", "Shaded by cost") in body-sm muted ink on the left margin, and on the right "Less", the five 10dp level squares 2dp apart, "More", in body-sm muted ink. The key is silent to TalkBack.
- **Target:** a day with a row opens its detail; month labels are headings. Days are read like daily columns.

Columns and calendar days sit edge to edge, so they are exact touch targets: the platform's 48dp widening is turned off for them, because it would only reach into the neighbours and draw TalkBack's focus a cell away from the day. Every day still has a wide path: a 7-day column, then the day detail's steps.

### Usage detail

One tool's, model's, project's or session's part of a period, or one History day, pushed over the main screen.

- **Bar:** the navy top app bar with a back arrow and the tool or model name or the project label as its title; a session's bar says "Session", because a title is a sentence the bar would cut; a day's bar is its date ("Wed, Dec 2, 2026"). No settings action and no navigation bar.
- **Order:** the freshness line first, then the same "Tokens" heading and period switch, three figure cells (tokens, estimated cost, "Of the period"), the composition, then the other side's ranking rows (a tool's Models, a model's Tools) with Unattributed last. Pull to refresh works as on the main screen. A model's detail adds one fact row after its composition, "Average output speed" in inline figures ("55 tok/s"), when the hub timed that model.
- **Day:** the day steps first, then on today (or a later day) the Note "History can trail today's live figures by a few minutes." above the "Tokens" heading; two figure cells (tokens, estimated cost); the composition, or for a day older than 30 days without one the Note that the hub keeps the split for the latest 30 days only; "About this day" as fact rows (Messages, Active time; a zero the hub sends for unknown is left out); then Tools and Models ranked by the Trends metric, Unattributed last. These rows open nothing: a tool's or model's own detail shows a whole period, not the day.
- **Day steps:** two muted links at the top of a day detail, the previous and next days with usage ("‹ Mon, Nov 30", "Thu, Dec 3 ›"), each body-md muted ink with a 20dp Material Symbols chevron in muted ink, 48dp tall, the glyph edges on the page margins. A step replaces the day in place, so Back still returns to Trends; it is announced as "Previous day with usage, Monday, November 30". They sit in the page, not the navy bar, where a long date would be cut beside two icons.
- **Project:** the heading and switch, the three figure cells, then Tools and Models in tokens only (Unattributed last), then the project's Sessions as session rows. No composition.
- **Session:** the full name first, in Geist title-lg on the page margin 12dp under the freshness line ("Background review" under it in body-md muted ink for a review); then the "Tokens" heading with the period as a muted label-lg word where the switch would be, since a session belongs to its period; the three figure cells; the composition; "About this session"; Models; and, when the session started others, "Subagents", "Background reviews" or "Subagents and reviews", listing "This session" first with its own figures, then each child as a session row.
- **Facts:** "About this session" is a hairline-ruled list of label and value rows, at least 48dp tall with 12dp vertical padding: the label in body-md muted ink on the left, the value right-aligned on its baseline in body-lg ink, or in inline figures for counts ("Messages") and context ("118K of 200K · 59%"). The rows are Tool, Project ("No project" outside every project), Parent session, Started, Last used (the group's, matching the row), Messages, Latest model and Context; a fact the hub did not send is left out, never shown as "—". The parent-session fact opens the parent's detail; the other facts are read as one item each and open nothing.
- **Following:** a row opens its detail on top of this one, so a model can be followed to every tool that ran it, a project to its sessions, and a subagent back to its parent.
- **Period:** the switch moves every open detail at once except sessions and days, and the Usage tab's period too when the details were opened from Usage, so no screen Back returns to disagrees about the period.
- **Back:** system Back or the arrow removes the top detail and returns to the screen below at the scroll position it was left at.
- **Absent:** when the period has no tokens or cost for this tool, model or project, the note for an unsplit period ("The hub did not split this period by project.") or the plain line "Nothing in this period." replaces the figure cells and everything under them; no cells of "—" are drawn for a target the period does not list. A session the period no longer lists says so in a note.

### Note

A muted sentence where figures would be, for something the hub did not send: body-md in muted ink on the page margin with 14dp vertical padding, no square, no icon and no empty-state title. It says what is missing ("The hub did not say which models this tool ran.") and never stands in a zero. A note also says why a list is short or empty when the hub's data is: sessions on All time ("The hub keeps sessions for today and this month only."), a project breakdown some devices did not send details for, sessions left out to fit the sync upload limit. Where the hub sent no project split at all, only that note shows, not the incomplete one beside it. On Trends a note stands for History that is loading, that this hub does not keep ("Update the hub to see trends."), that failed to load, that is empty, or that could not refresh ("showing the last copy", above the charts it leaves in place). A note is not a signal: amber stays for stale data.

### Compact and text window rows

The all-windows section's alternatives to the departure row. Compact: one line with provider, window kind and account tag, measured by priority (the tag keeps its width, then the window kind, and the provider ellipsizes first; when fewer than four of its characters would be left, the line breaks instead: provider and tag, then the window kind on a second line), a 4dp meter 48dp wide with its hand, the figure at inline medium and the reset as a clock time today or a weekday later. Text: the same line without the meter and with the full reset time (weekday and clock time); an 8dp red square leads the figure when critical, as on the departure row. In both, the figure and reset columns share one width per section, measured from the widest text, so figures line up. Both keep critical red on the figure (and the compact meter fill) and read as one sentence to TalkBack. Every Overview section, month and all time included, starts with its own heading, so any order keeps sections apart.

### Unknown value
An absent value renders as an em dash ("—") on its normal style, and TalkBack reads it as "Unknown". Absent is never shown as zero. A whole missing breakdown (no split by kind, tool, model or project) is a Note, not a row of dashes, an empty state or zeros.

### Live mode
- **Screen:** a page under the top app bar. Idle, a navy band as on setup (headline and one paragraph), then "Window" and "Shown first" (quota, output speed or token burn) as value rows opening a choice dialog, "Ends" as 56dp radio rows, and Start as the primary button. Running, the band holds the window's name, "Live until" with the time left, and the end in row figures, with Stop in Start's place and "Shown first" under it, its caption the latest speed ("Latest: 72 tok/s") or that there was none in the last 3 minutes. The window's figures stay on Overview.
- **On this phone:** value rows that open the system's pages: the place Live Updates appear under the maker's name (Status bar, Fluid Cloud, Live Alerts) with its state in the caption, and "If it stops early". A blocked permission is a critical-red line under Start with a text button; the reason a session ended is a note above the choices.
- **Notification:** the system draws it. The app gives it the clock glyph, navy-shell as its color, the window's name, one line ("Almost used up · 18% left · resets 8:32 PM", or with a speed first "72 tok/s · 58% left · resets 10:25 PM"; "Almost used up" always leads; a line that wraps breaks only after a " · ", never inside a part) and a bar of what is left with a break at the critical threshold (no point: ColorOS draws one as a glowing handle). The bar is critical-red at or below it and otherwise in the system's color. Clock times only; the chip or capsule holds one figure alone: the percentage, or the speed in short units ("72 t/s", "153K/m") while there is one. A speed changes without animation.

### Updates
In Settings, between About and the third-party notices, and only in copies of the app that can update themselves. "Check for updates" is a value row whose caption is the state (checking, newest version). A newer version follows on the page ground: "Version 0.2.0 is available" in title-md, its notes in body-md ink, what will happen in muted ink, the primary button with the size in its label, and the release page as a text button. While it downloads, a 4dp square-ended bar in the meter's colors replaces the offer, with Cancel under it. A failure is one critical-red sentence under the button. No dialog: nothing here needs an interruption.

### Motion
The countdown clock steps once a minute on the minute with no easing or transition. There are no custom animations; only Material's own pull-to-refresh and progress indicators move.

### Home-screen widgets

Four Glance widgets, each an existing component at widget scale. Times are absolute clock times; there are no countdowns and no relative ages, because widgets do not redraw every minute. Absent is "—", read as "Unknown", as in the app.

#### Single window (the Board)

- **Ground and tap:** navy; the whole widget opens Limits. It follows the tightest window by default, or a window the user picked; windows without a share (credits) are not offered in the picker. Several instances can follow different windows.
- **Arrangements, tried in order:** the board with its identity line at 48sp, then at 36sp (which window this is outranks a large figure), then the board without the identity line at 48sp, then one cell row at 36sp, then at 22sp, then the strip.
- **Board:** the identity line (provider and window joined by " · ", plus the plan when it fits) at 14sp medium on top; the figure anchored to the bottom with a muted "left" on its baseline when it fits beside "100%"; the 10dp board meter; then the reset line ("Resets 10:58 PM") and the stamp on one row, or on two lines when one row does not hold both.
- **One cell row, wide** (content at least 240dp wide): the reset time, and the stamp under it where the height allows, beside the figure, with the 4dp meter across the bottom; the identity line joins on top when there is height to spare.
- **One cell row, narrow:** the figure over the reset line. Height to spare goes first to the identity line, then to the 4dp meter between figure and reset line; while the data is stale the amber stamp takes the meter's place.
- **Strip** (shorter than one cell row): the figure at 22sp and, if it fits, the reset clock time.
- **Critical:** a hand-red 8dp square leads the white figure (the Red-Off-Navy Rule). **Stale:** the amber stamp with its square; where no stamp is shown, the amber square follows the figure instead.
- **Reset passed:** the figure becomes "—" without "left", the meter loses its fill and hand, and the line reads "Reset at 10:55 PM · tap to refresh" (short form "Reset at 10:55 PM", never the bare clock). No reset time reads "No reset time reported" (short form "No reset time").

#### All windows (Departure Rows)

- **Ground and tap:** paper; the whole widget opens Limits.
- **Rows:** every window in reset order. The time column holds the reset time (14sp medium) over its weekday or date when not today, or a muted "Reset" once it has passed; the middle holds the name (14sp) over the 4dp row meter, 3dp apart; the right column holds the figure at 22sp medium, or 14sp when the name column would fall below 64dp. All rows share one width per column, so times and figures line up. Hairlines between rows.
- **Critical:** the 8dp critical-red square leads the figure, and the figure, fill and hand turn critical-red. **Passed:** the time is muted, the figure is "—" and the meter has no fill or hand.
- **Overflow:** at most ten rows; rows that do not fit become "N more" at the left of a footer line, with the stamp at its right and the refresh action at the bottom right beside it.
- **Name shortening:** "Provider · Window · Plan" when it fits. Otherwise the provider gives way first ("Antigra… · Gemini 5-hour"), while the window kind and plan keep their width; a provider cut below four characters names nothing, so it is dropped instead ("Session · Max"), and the end of the text is cut only when even that does not fit.

#### Today's usage (the today strip)

- **Ground and tap:** paper; the whole widget opens Overview.
- **Arrangements, tried in order:** the board with this month (figures at 36sp, then 22sp), one row at 36sp, the board without this month (36sp, then 22sp), one row at 22sp, the board at 14sp, then the bare figures.
- **Board:** two cells, tokens and cost, each a figure over its caption, then the stamp line 4dp below. Captions are full ("Tokens today", "Cost today") over the plain stamp, or short ("Tokens", "Cost") over "Today · as of 9:14 PM". With this month: 8dp, a hairline, 8dp, "This month" and its two figures at 14sp medium in the same columns.
- **One row:** the cells with full captions, and the stamp at the row's end, shortened to the bare clock before the row gives up.
- **Bare:** the two figures, whose units say what they are, over one line that keeps "Today" and as much of the stamp as fits; while stale, the amber square follows the cost.
- **Day turned:** once the phone's date has moved past the fetch's, today's tokens and cost read "—" and the stamp line reads "as of Dec 6" on its own, never after "Today" and never the bare date. This month reads "—" the same way once the month has turned.
- **Short cost form:** the full amount is tried in every arrangement first. Only where none fits does the cost switch to two significant digits (`NT$5.8K`, or `NT$5.8千` with 萬 / 億 token units); TalkBack still reads the full amount.

#### Summary (the board flowing into the strip)

- **Ground and tap:** a navy band over a paper strip with no seam; the whole widget opens Overview.
- **Band:** the single-window panel in whichever arrangement fits the band's height (the board with its 48sp figure on a tall widget, the one-row arrangement with its identity line on a 4×2), with the refresh action in its corner.
- **Strip:** tokens, cost and devices reporting at 22sp (14sp when they do not fit), captions full ("Tokens today", "Cost today", "Devices reporting") or short ("Reporting") as width allows, the cost cell taking 1.3 shares of the spare room. The cost uses the same short form as today's usage. While any device has stopped reporting, an amber square leads the reporting figure.
- **Count line:** "2 devices stopped reporting" in amber with its square, a count only, joins the strip only where the band above still keeps its identity line.

#### Shared parts

- **Stamp:** "as of 9:14 PM" in muted captions; amber with a leading 8dp square once the data is older than the hub's threshold. A failed refresh reads "Couldn't refresh · as of 3:22 AM" (short form "Couldn't refresh") in amber with its square, and the figures stay. Sample mode shows "Sample data" in its place.
- **Refresh action:** a 20dp vector refresh glyph centred in a 48dp target, white on navy and ink on paper, muted while a refresh runs. Top right on the board and on one-row arrangements with an identity line, on the summary's band and on today's board with this month; bottom right on all windows, beside the stamp it refreshes. It appears only where the content leaves the corner free (the identity line outranks it) and only for a hub snapshot, never on sample data or a message.
- **Message states:** a 14sp medium title (two lines at most) and, when there is room for about three and a half caption lines, a body below it: "Connect a hub" / "Tap to set up the app", "No data yet" / "Open the app to load", the no-limits message, and on the single window "This window is no longer reported" / "Tap to pick another", whose tap opens the picker. Messages sit on the widget's own ground (navy for the single window and the summary, paper for the others).
- **Picker previews:** synthetic sample data with no "as of" stamp, whose time would stay frozen, and no "Sample data" mark.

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
- **Do** show parts of a whole as one flat 10dp bar on the neutral ramp, keyed by hairline-ruled rows that carry the tokens and shares.
- **Do** make every named ranking row and session row open its detail with one tap, at least 48dp tall, announced as "Show details".
- **Do** switch Usage pages with the period switch's words at full width (chosen in ink over a 2dp rule, 48dp targets), pinned under the bar, each page keeping its own scroll position.
- **Do** keep a session row's caption parts whole, with " · " only between parts on one line.
- **Do** draw a day as one square-ended ink column or one square on the neutral ramp's five levels, today ringed 1.5dp in ink.
- **Do** make days set edge to edge exact touch targets, and give every day a wide path as well (a 7-day column, then the day detail's 48dp steps).
- **Do** end an attributed list with "Unattributed" in muted ink, so the rows add up to the total.
- **Do** write a muted Note where the hub sent no split, and "<1%" for a share above zero that rounds below 1%.
- **Do** show a money window's money in its own currency: what a balance has left, what a spend window spent, and say "Spent of a … limit" when the figure is spent.
- **Do** set prices, top-ups and subscription totals on the inline figure, a step below what a window has left.
- **Do** let a caption part that carries money wrap to three lines rather than cut it with an ellipsis.
- **Do** say a section's stale, loading or failed state directly under its heading, before any figure.
- **Do** keep widget figures on the widget ladder (48sp, 36sp, 22sp, captions 14sp) in the device's sans at medium weight, choosing the step by what fits.
- **Do** switch a widget text that does not fit to its shorter form (the reset clock, "Couldn't refresh", the short cost `NT$5.8K`) before anything is cut with an ellipsis.
- **Do** keep each widget one tap target and one TalkBack sentence; the 48dp refresh action is the only other target.
- **Do** use stale-amber-night for stale and a failed refresh on navy, in both themes.
- **Do** give a widget's outer edge the launcher's radius and keep everything inside it square.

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
- **Don't** give composition parts a hue, or use red, amber or navy in a breakdown.
- **Don't** add chevrons, cards or tints to mark a row as tappable.
- **Don't** let TalkBack read the composition bar; the rows say it.
- **Don't** show countdowns or relative ages on a widget; it shows clock times and an "as of" stamp.
- **Don't** put bitmaps in widget layouts; meters are solid boxes sized from the widget's size.
- **Don't** show device names, the hub address, account emails or account names on a widget; it carries the plan or the user's nickname, and stale devices only as a count.
- **Don't** use red on a widget for anything but the hand and a window at or below the critical threshold, or amber for anything but stale data and a failed refresh.
- **Don't** let a widget scroll; rows past what fits become "N more".
- **Don't** label an earlier day's figures as today's; once the date has turned they read "—" and the stamp dates the snapshot.
- **Don't** cut a provider name to fewer than four characters; drop it instead.
- **Don't** show session titles or project labels anywhere but the app's screens: never on widgets, notifications, logs or exports.
- **Don't** fill a tokens-only breakdown's cost column with dashes; leave the slot empty at the width of the costs it lines up with.
- **Don't** draw trends as line charts, gradient fills, multi-hue heatmaps or tooltips, or give a day a hue.
- **Don't** draw a day History holds no record for as a day without usage; leave it undrawn and say when History begins.
- **Don't** turn an ended plan or a balance's derived meter red; an ended plan is muted, a balance meter is ink.
- **Don't** convert a record's or a balance's money into another currency on its row, or repeat a subscription row's day in its caption.
