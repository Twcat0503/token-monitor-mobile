---
version: 1
slug: "app-src-main-kotlin-tokenmonitor-mobile-ui"
primary_target: "app/src/main/kotlin/tokenmonitor/mobile/ui"
related_targets: []
---

# Phase 3 app screens

Scope: the Android app's screens: overview, limits, devices, connection setup and settings, sample-data mode, plus the app icon. Mode: Operate.

Audience and job: people who run their own hub and know its address and secret. Glance: how much quota is left and when it returns, then today's usage and cost, then whether every computer still reports.

States that must be handled best (confirmed): a window close to its limit (≥ 80% used), and a device that stopped reporting. Must not feel like an untouched Material template, and must not be dense.

Constraints: Material 3 navigation and controls; system Back; edge-to-edge; en + zh-TW; synthetic data in screenshots; absent values shown as unknown; freshness from the payload.

## Direction contract

THESIS: Quota read like a station departure board: every window states what is left and the minute it comes back. Refuses the dashboard of donut rings and tile grids.

OWN-WORLD: Swiss railway clock and International Typographic Style. White ground (near-black in dark), black ink, departure-board navy as the committed shell field, one signal red reserved for the hand: the most urgent window and the critical state. Flush-left grid with tabular figures, square fields, hairline rules, no shadows, no gradients. Type adapted during the build: Geist (bundled, OFL) for headings and every figure, Roboto for body copy, because the craft floor refuses the platform sans as the display voice; tracking is 0 on body and label styles.

STORY: The user sees the tightest window's remaining share and its return time at once, scans every window in reset order, notices a stale device, and can open the full limits or devices list in one tap.

FIRST VIEWPORT: Navy top app bar flows into a navy board filling the top third: one kicker line with provider, window and plan, remaining percent as the hero figure, a meter with the time hand, then the return time with the countdown at the line's end. Below on white: a stale-device line when any device is stale, then departure rows sorted by reset time, then a today strip (tokens, cost, devices reporting) and month / all-time rows. Material navigation bar on the page ground with a hairline and no indicator pill: Overview, Limits, Devices; settings in the app bar.

FORM: Station Clock, candidate 5 of 7 on the ordered list; seed:851e6da31a8ea5be. Signature move: the departure-board rows with a minute-stepped countdown and the red hand on the most urgent window. Raises: full-contrast figures (Datamatics), one numeral style on a three-step ladder (Emigre), one figure owns the board (Factory sleeve), pace tick at elapsed window time (Labanotation), stepped motion without easing (acetate manual).

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Direction contract: Overview layout (2026-12-06)

Extension inside the established world (no concept round). Confirmed: Models and Tools sections with an in-section period switch (today / month / all time, remembered), ranking metric (tokens or cost) in Settings; quota section styles list / compact / text, compact keeps the reset time; Settings → Overview layout: board window, quota sort (reset time / least left / provider), quota style, sections with order and show / hide, item counts with "show all"; the board stays first but can be hidden; Restore defaults covers all of it.

THESIS: The Overview becomes the user's own departure hall: they choose which boards hang and in what order, without the hall turning into a dashboard of cards. Refuses widget-grid customisation, drag handles on cards and tabbed panels.

OWN-WORLD: Unchanged Station Clock. New sections are hairline-ruled rows on the page ground with tabular Geist figures on the inline step; the period switch is three plain text options on the section heading's baseline, the chosen one in ink with a 2 dp ink rule under it, the others muted; no pills, no segmented buttons. Compact rows: name, 4 dp meter with hand, figure, reset time; text rows: name, figure, reset time.

STORY: The user hides what they never read, moves today's usage above the windows, pins the window they care about to the board, and sees which models and tools spent today's tokens; one tap on "Show all" opens the rest in place.

FIRST VIEWPORT: Unchanged by default: board, freshness, stale line, all windows (list), today strip, month and all time, then Models and Tools (5 rows each, today, by tokens). Ranking row: name left on body-lg, tokens right on the inline step, cost in a fixed column after it.

FORM: seed: none (pinned) "models and tools on Overview, switched in place; the compact style keeps the reset time"; extension of the Overview composition.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Decisions from the Overview layout build (2026-12-06)

- Approved, with the preview "75%  8:50" and "29%  Fri": the compact style shows the reset as a clock time today and a weekday (or date) on other days. A weekday-plus-time attempt squeezed every compact name to "Claude · …"; the text style keeps the full weekday and time.
- Build decision: compact and text rows lay out provider, window kind and account tag by priority (tag, then window kind, then provider, which ellipsizes first), and size their figure and reset columns from the section's widest texts with no fixed minimum. At large font sizes the compact meter is dropped when the name would keep fewer than seven body ems.
- Build decision: every Overview section, month and all time included, starts with its own heading, so any order keeps sections apart.

## Finish review of the Overview layout (2026-12-06): fix, then verdict

- Round 1: eight material fixes (section separation, heading rhythm, one-line compact, reset column, text alignment, pinned-window state, count dialog titles, DESIGN.md meter width); all scored resolved in the verdict pass, the reset column as a cited adaptation of the approved form above.
- Verdict pass found R1: at font scale 1.3 the compact rows lost the window kind; fixed by the priority layout above.


## Direction contract: Usage tab, tools and models (2026-12-07)

Extension inside the established world (no concept round; the structure was chosen in two question rounds). Confirmed: a fourth destination, Usage, between Overview and Limits; one period switch for the tab (today / month / all time, remembered); the period's totals and token composition as a segmented bar plus detail rows and a cache-hit line; Tools and Models lists; a tool opens its detail (its models with an Unattributed remainder, its composition), a model opens the symmetric detail (the tools that used it); Overview's model and tool rows open the same details. Projects / sessions and trends join this tab in later pull requests.

THESIS: Usage reads as the departure board's manifest: where the tokens went, itemised by what carried them, every figure accounted for down to a named remainder. Refuses the analytics dashboard: donut rings, stacked-area charts, KPI tiles.

OWN-WORLD: Unchanged Station Clock. The composition is one flat 10 dp bar on the page ground, cut into square segments with 2 dp gaps, on a five-step neutral ramp from ink (output) to pale grey (cache read), with unclassified drawn as the empty meter track; under it legend rows with an 8 dp square swatch, the component's name, tokens and share in inline figures. No hue enters: red and amber keep their meanings, navy stays the shell.

STORY: The user opens Usage, picks This month, sees that most tokens were cache reads and how often the cache hit, scans which tools and models spent them, taps a tool to see which models it ran and how much is unattributed, and returns with system Back.

FIRST VIEWPORT: Navy top bar "Usage"; the freshness line; the heading "Tokens" with the period switch on its baseline; the period's tokens and cost on the row step, as the today strip sets them; the composition bar across the page margins; the legend rows and the cache-hit line; then the Tools heading and its ranking rows. Detail: navy bar with a back arrow and the tool or model name, the same period switch, its tokens and cost with its share of the period, its composition, then its Models (or Tools) rows with Unattributed last in muted ink. Signature interaction: every ranking row, here and on Overview, opens its detail with one tap.

FORM: seed: none (pinned) "a new Usage tab" · "a segmented bar with detail rows" · "a model detail symmetric to the tool detail"; extension of the Overview ranking rows and today strip.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Decisions from the Usage build (2026-12-07)

- Build decision: what the hub did not send is a muted sentence where the figures would be, never an empty state: no token split, no per-tool model split, or a period not split by tool or model (a tool missing from an unsplit period is unknown, not "Nothing in this period").
- Build decision: without the hub's word that the components are complete, or with one part missing, the remainder is Unclassified and the cache-hit line is hidden, because uncached input may hide in it.
- Build decision: the Usage tab icon is Material Symbols `analytics` (outlined / filled) instead of `stacked_bar_chart`, whose outlined and filled forms are identical, so the filled-when-selected rule holds.

## Finish review of the Usage tab (2026-12-07): fix, then verdict

- Round 1 (SHIP AFTER FIXES): three material fixes (details lacked the freshness line and pull to refresh; an unattributed remainder whose cost the named rows already spent read "$0.00" instead of unknown, and sample data showed it; a detail's period switch moved only the top detail) and two minor ones (a single missing component map read as zero; the Usage tab icon had no outlined form).
- Verdict pass: all five resolved, no regression found; verdict SHIP. Screens checked on the emulator only; the device check and a TalkBack pass are owed with the next Phase 5 screen.

## Direction contract: Usage projects and sessions (2026-12-07)

Extension inside the established world (no concept round; one question round). Confirmed: the Usage tab gains a segmented switch at its top, "Tools & models | Projects | Sessions", each its own page under the shared, remembered period; sessions are named by their conversation title, else "project · tool"; sessions list most recently used first, with subagent and review sessions folded under the session that started them (the parent row carries the group's total; the children are listed in its detail). Titles and project labels appear on screen only, never on widgets, in logs or exports.

THESIS: The manifest gains two more indexes, by workspace and by conversation, and stays a ledger: every row is a name and its figures, and what is outside every project is a named row too. Refuses chat-app chrome: avatars, message bubbles, status pills, card stacks.

OWN-WORLD: Unchanged Station Clock. The segmented switch is the period switch's grammar at full width: three words on the page ground, the chosen one in ink over a 2 dp rule, a hairline under the row; no pills, no tonal fills. Session rows are ranking rows with a second muted line (tool, project, last-used time, subagent count) in body small; figures stay in the shared measured columns.

STORY: The user opens Usage, taps Sessions, sees today's conversations newest first with their tokens and cost, taps the one that ran long, reads its models, composition, context and the subagents it started, then switches to Projects to see which workspace the month went to and how much sat outside any project.

FIRST VIEWPORT: Navy top bar "Usage"; the three-word segment row under it; the freshness line; the section heading ("Projects" or "Sessions") with the period switch on its baseline; then the rows. Sessions on All time say in a sentence that the hub keeps sessions for today and this month only. Project detail: navy bar with the project label, the period switch, tokens, cost and share, then Tools, Models (Unattributed last) and the project's sessions. Session detail: navy bar with the session name, the period as a heading (no switch: a session belongs to its period), tokens, cost and share, a short list of facts (tool, project, started, last used, messages, latest model, context when known), the composition with explicit uncached input, Models, then Subagents with "This session" first.

FORM: seed: none (pinned) "the conversation title, else the project" · "a segmented switch at the top of Usage" · "most recent first, subagents folded under their parent"; extension of the Usage tab, its ranking rows and its details.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Decisions from the projects and sessions build (2026-12-07)

- Build decision: the page switch stays pinned under the bar while the page scrolls, and each page keeps its own scroll position; its three words sit on the page margins (first left, last right) instead of equal thirds, because "Tools & models" does not fit a third at font scale 1.3.
- Build decision: a session's detail bar says "Session" and the page leads with the full name in title size, because titles are sentences the bar would cut; tool, model and project names stay in the bar.
- Build decision: the session detail keeps the order every detail opens with (figures, then the composition) and puts the facts after it, under "About this session"; the parent-session fact opens the parent.
- Build decision: a project's tools and models are tokens only (the hub sends no costs for them), so their cost column is left empty, not filled with dashes, and keeps the width of the sessions' cost column below so every token figure lines up; those rows open nothing, since a tool's or model's own detail shows the whole period, not the project.
- Build decision: a session row's caption counts subagents and background reviews apart ("1 subagent", "1 review"); a project's own session list leaves the project out of the captions; caption parts wrap as whole parts, so a time such as 上午11:53 never breaks, a line never ends in a separator, and the parts of a line share a baseline (Latin and CJK fallback faces differ in ascent).
- Build decision: when the hub sent no project split for the period, the incomplete note is not shown next to the "did not split" note.
- Build decision: a subagent that started its own subagent folds, with it, under the session that started the chain; opened from that list it shows its own figures only, and its parent-session fact leads to its direct parent.
- Build decision: a session's "Last used" fact is the group's, so it matches the time on the session's row; the subagent heading names what the children are (Subagents, Background reviews, or both).

## Finish review of projects and sessions (2026-12-07): fix, then verdict

- Round 1 (SHIP AFTER FIXES): three material fixes (the subagent heading called background reviews subagents; a session's "Last used" fact was its own time, not the group's on its row; a project's tokens-only Tools and Models lists did not line up with its Sessions list), minor ones (an absent project or tool showed "—" totals next to "Nothing in this period"; a caption line could end in a separator; the facts heading repeated "Session"; a nested subagent opens alone; four-line rows at font scale 1.3) and a ceiling (the parent-session fact should open the parent).
- Verdict pass: every design finding resolved, no regression; the 1-token Unattributed row in sample session models was fixed with them. Accepted as decisions: the nested subagent and the four-line rows at 1.3.
- TalkBack on the emulator (focus and activation; its speech engine failed, so nothing spoken was heard): project, session and subagent rows and the parent fact each focus as one node and open on double tap; the page and period switches mark the chosen word selected. The pass found fact rows merging inside their padding, apart from their click target; fixed, no regression. Spoken output and a real device are still owed, as with the Usage tab.

## Direction contract: Usage trends (2026-12-07)

Extension inside the established world (no concept round; one question round). Confirmed: a fourth page, Trends, on the Usage tab's page switch, drawn from the hub's History (`/api/history`); daily bars in one ink with a range switch (7 / 30 / 90 days) and a Tokens | Cost switch, days without usage left blank, a tapped day opening its detail (figures, tools, models, its composition when known); a year calendar of twelve small months, three to a row, levels 0–4 and blank days without usage, a tapped day opening the same detail; average output speed for today, this month and all time (timed output tokens over timed duration), a sentence when the hub did not report it, and the speed on a model's detail.

THESIS: Trends is the timetable's history: the same ledger laid out along the calendar, one mark per day, so the shape of the work shows before any figure is read. Refuses the analytics dashboard: line charts with gradient fills, multi-hue heatmaps, tooltips, KPI tiles.

OWN-WORLD: Unchanged Station Clock. Bars are square-ended ink columns on the page ground over a hairline baseline, a hairline at the peak with its figure; the calendar's cells are squares on the composition bar's neutral ramp (level 4 is ink) with days without usage drawn as the empty meter track, today ringed in ink. No hue enters: red and amber keep their meanings, navy stays the shell. The range totals are the metric switch: tokens and cost as two figure cells, the chosen one in ink over the switch's 2 dp ink rule, the other muted.

STORY: The user opens Usage, taps Trends, sees the last 30 days as columns, switches to Cost and notices one tall day, taps it and reads which tools and models spent it, goes back, scrolls to the year and sees the streak of busy weeks, then reads today's average output speed.

FIRST VIEWPORT: Navy top bar "Usage"; the four-word page switch; the freshness line; the heading "Daily" with the range switch on its baseline; the tokens and cost cells for the range; the bars across the page margins with the first and last dates under the baseline. Below: the heading "Past 12 months", the calendar 3 × 4 with a Less–More key, active days and streaks as figure cells; then "Output speed" with Today, This month and All time. Day detail: navy bar with the date; tokens and cost, messages and active time; the composition or a sentence why it is missing; Tools and Models with Unattributed last; rows open nothing; on today, a sentence that History can trail the live figures.

FORM: seed: none (pinned) "one-ink bars, tap a day for its detail" · "twelve small months, 3×4" · "average output speed by period"; extension of the Usage tab's switches, figure cells, composition ramp and details.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Decisions from the trends build (2026-12-07)

- Build decision: the page switch keeps its words on the page margins while they fit; when large text leaves no room for four (360 dp at font scale 1.3), the row scrolls sideways and brings the chosen word into view, rather than wrapping or shrinking the words.
- Build decision: the range's tokens and cost cells are the metric switch (selectable tabs, the chosen figure in ink over a 2 dp ink rule); there is no second Tokens | Cost control.
- Build decision: a bar's column is its target at the full chart height, with no ripple (it would not read on a column a few dp wide); a press shows the meter's empty track behind the bar. Columns and calendar days sit edge to edge, so they are exact touch targets: the platform's 48 dp widening would only reach into neighbours and drew TalkBack's focus a cell away from the day.
- Build decision: days without a History row are neither focusable nor clickable; a day with a row stays a target even where the chosen metric draws it blank (tokens but no cost), and TalkBack reads it as "weekday, month day: figure" in that metric, "$0.00" included. A calendar day keeps the platform's bounded ripple, which reads on a 15 dp square; a column shows the meter track instead, since a ripple would not read a few dp wide.
- Build decision: streak figures carry their unit ("6 days") and the captions stay short ("Current streak", "Longest streak") so the three cells fit one line at font scale 1.3.
- Build decision: on today's (or a later) day detail, the note that History can trail the live figures sits above the heading, not between the totals and the composition.
- Build decision: a day older than 30 days without a composition says that devices send components for the latest 30 days only, instead of the generic "not split" note.
- Build decision: sample History adds up to the sample's today and all time but not to its month, because squeezing the month's tokens into its first days drew spikes no real month has.
- Build decision (review): calendar days before History's first row are not drawn at all, and a muted line under the heading says when History begins; a day without a row after that is the empty track. Daily columns need no such mark, since an empty day is blank either way. A range without rows sums to 0 and $0.00 (no row means no recorded usage), while an empty `daily` is a note, not zeros.
- Build decision (review): the day detail leads with two muted links, the previous and next days with usage ("‹ Mon, Nov 30", "Thu, Dec 3 ›"), 48 dp tall, each replacing the day in the detail stack so Back still returns to Trends. They give every day a reach of one wide 7-day column plus steps, since calendar days (about 15 dp) and 30- and 90-day columns stay exact and small. They sit in the page, not the navy bar, where a long date title would be cut beside two icons.
- Build decision (review): the key line names the metric shaded ("Shaded by cost") on the left margin, with Less–More on the right; the first month shows its year, as January does.
- Build decision (review): the range's tokens and cost keep the Usage totals' 1 : 1.3 split while the three-cell rows below use thirds; two cells cannot share a grid with three, and the totals match every other Usage page.

## Finish review of trends (2026-12-07): fix, then verdict

- Round 1 (SHIP AFTER FIXES): three material fixes (days before History began were drawn as days without usage; no way to reach a single day through a target of at least 24 dp; the day detail ranked tools and models by the Overview metric instead of the Trends metric), minor ones (a range without usage showed "—" totals; no year on the first month; the calendar did not name its metric; a two-to-three column grid mismatch, accepted above; the zh-TW speed note's wording) and ceiling notes (a press hidden under the finger at 90 days, the peak figure at the right edge rather than over the peak bar).
- Verdict pass (SHIP): all eight findings resolved (the grid mismatch as a recorded decision), no material regression. Its one nit, the step links' chevrons sitting inside the page margin by their glyph's own inset, was fixed after the pass: the chevron side of each link gives back 7 dp, so the glyph edges meet the margins.
- Not checked: TalkBack's spoken output and a real device (owed since the Usage tab); accessibility was judged from uiautomator semantics and bounds on the emulator.

## Direction contract: Limits credits, balances and subscriptions (2026-12-07)

Extension inside the established world (no concept round; defaults accepted on 2026-12-07, with money in its own currency). Phase 5's last screen: money windows read in their own terms, and the hub's shared subscription list (`/api/subscriptions`) shown on Limits, read only while Limits is on screen and again when `subscriptionsUpdatedAt` moves.

THESIS: On Limits, money is one more departure. A balance or a spend limit is a row like any quota, a credit grant's expiry and a plan's next charge are times on the board, and a recorded subscription is a timetable entry with its price where a row's figure sits. Refuses the billing dashboard: cards, plan badges, pie charts, savings tiles, upsell tone.

OWN-WORLD: Unchanged Station Clock. Credits and spend rows stay departure rows: the figure is the money in its own currency (points bare), the reset column is empty for a balance that never resets and says "Expires" where the hub marks an expiry, a spend window keeps its meter and turns critical-red like any quota at the threshold, and a balance's derived meter is ink only, never red. A balance's grants and spend by period are caption lines under its name. Under each account, its subscription is one more row: the next charge (or the end of coverage) over the days left in the time column, "Subscription" or "Top-ups" with caption parts (plan, price per cadence, time subscribed, paid so far; for top-ups the last one, this month, burn and run-out), and the price or this month's top-ups as the figure. At the end of Limits, "Subscriptions": the monthly total as a figure cell, each provider's total with its month of API use and the value multiple, records no shown account carries, and a note that API use is equivalent pricing, not money owed. No new hue: an ended plan is muted, not red.

STORY: The user opens Limits on the bus, sees the DeepSeek balance at ¥48.60 with a half-empty ink meter and "this month ¥31.40" under it, scrolls to Claude and reads that Max renews on the 20th, in 13 days, $800 paid so far, then reaches Subscriptions at the end and sees $120 a month against about $56 of API use this month.

FIRST VIEWPORT: Unchanged top (navy bar "Limits", the freshness line, the first provider). A provider block: heading with plan and account, its windows as departure rows, money rows with their captions, then the subscription row before the closing hairline. End of the list: the "Subscriptions" heading, the monthly total, provider rows, unmatched records, the note; then hidden accounts and the not-configured toggle.

FORM: seed: none (pinned) "the contract's defaults" · "money in its own currency"; extension of the departure row, caption line, figure cell and note.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict and DESIGN.md

## Decisions from the credits build (2026-12-07)

- Money keeps its own currency everywhere a window shows it, the "All windows" widget included; only the subscription totals, which add currencies together, are converted to the display currency through USD at the display rates.
- A spend window's figure is the money spent and its caption says so ("Spent of a $20.00 limit"); the meter still draws the share left and turns red at the threshold. A credits window's figure is the money left.
- Records bind to configured accounts only, by the ladder upstream uses (account key and its aliases, email, profile name, the provider's only account). Records of hidden accounts leave both the board and the totals; records whose account is not on Limits close the section under their own line, named by provider.
- The time column carries a plan's next charge, last day paid for, or end, over the days left or "ended"; the caption never repeats it. A top-up ledger's run-out day sits in the time column only (TalkBack still reads it); its burn caption ends "until it runs out", so the date reads as the run-out day.
- Prices and this month's top-ups use the inline figure, the same step as the provider totals, so a yearly price never outweighs a window's figure or the monthly total.
- Money caption parts may wrap to three lines rather than be cut; other caption parts keep one line.
- The list is fetched only while Limits is on screen; stale, loading and failed lines sit under the "Subscriptions" heading, before any figure.

## Finish review of credits and subscriptions (2026-12-07): fix, then verdict

Round 1, disposition fix: subscription prices used the row figure and outweighed quota figures and the total (fixed: inline figure); a spend figure did not say it was spent (fixed: "Spent of a … limit"); a top-up ledger repeated its run-out day in the caption (fixed: time column and TalkBack only, the burn caption naming what the date is); the stale line came after the figures and failed or loading lines had no heading (fixed: all three under the heading); the zh-TW unbound line named the tab "Limits" (fixed: 額度頁); the spoken value multiple did not say of what (fixed: "API use is … times the price", on screen "0.2× price"); the contract still read "pending" (fixed). Minor, fixed: the zh-TW grant caption keeps the date with 到期. Kept: the date-over-days time column, the ink-only balance meter, muted ended plans, red only for a spend window at the threshold, each currency as its own.

## Decisions from the wide-window build (2026-12-23)

- Reason: on a phone on its side the navigation bar took a quarter of the height and pushed the board's reset time off the first view, and on a tablet every row stretched across the window, about 1,100 dp between a name and its figure.
- Build decision: the wide layout leaves portrait phones unchanged, compared pixel by pixel on the emulator (only clock times differ).
- Build decision: Material's 600 dp and 480 dp breakpoints pick the rail and the short bar; whether Overview splits depends on the room beside the rail, not on a class, so both panes always keep a width their rows read in.
- Build decision: the page column stays on the left edge instead of being centred, because the title, the headings and every row share that edge.
- Build decision: the board's return time has a line of its own under "Resets" and the countdown, so a long countdown (Traditional Chinese at font scale 1.3) cannot break it in two.
- Found with real data, which the sample data does not show: long window names squeezed the provider out of compact rows (now two lines below four letters), meters differed in length with the percentage's width, and a shrunk figure lifted its caption.
- Not done: Usage lists with their detail beside them on tablets (ROADMAP, later ideas).

## Decisions from the token speed and model names build (2026-12-23)

- Both choices are ordinary value rows with the existing choice dialog; no new component, color or motion.
- Live mode still follows a window: the speed takes the percentage's place in front of the line and in the chip, and what is left follows it. The bar stays the window's.
- The app calls the speed "Latest", not "now": the hub sends it when a reply is finished, and it stays for 3 minutes. Without a reading the quota takes its place, never a zero.
- "Almost used up" outranks the speed in the notification's text.
- Model names are resolved before any screen reads the data, so lists, details, trends and shares agree. Nothing marks a merged name; "As reported" shows the originals.

## Decisions from the desktop comparison build (2026-12-24)

- Extension inside the established world; which desktop features came over and why is in `docs/research/desktop-features.md`.
- Texts: a label says what a setting is, its second line gives the value or what the switch does. What leaves the phone, what is deleted and what uses battery stays on screen; the rest moved to the guide.
- A trend of one tool or model is a page of the detail stack, not a filter on Trends: the page title says whose days these are, and Back returns to the whole.
- The comparison with the days before is a sentence without an arrow or color. It disappears rather than compare a part with a whole.
- An empty split from the hub reads as unknown, not as "nothing used": the day keeps its place without a column, and a note says so.
- Session search, order and tool sit under the period switch. The order is remembered, the search and the tool are not, so a list never opens narrowed.
- The new Overview sections are off at first, so an update changes nobody's Overview.
- In Overview layout, "Lists" follows "Sections": its rows come and go with the sections, and above them they moved the switch under the finger.
- Single limits are hidden with check boxes in the account's dialog, saved with the nickname and plan; the accounts list and the end of Limits say how many are hidden.
- The tile starts the last window and length without a question; whatever keeps it from starting is explained on the live mode screen, which it opens instead.
- Following only the token speed is the first entry of the list of windows, not a switch beside it: it answers the same question, what to follow. The section below then asks which speed instead of what comes first, and has no quota to offer.
- While no model works, the live mode page says so in the row of the speed, and one line under it explains the notification that has to stay.
- How the speed is shown comes after the Start button and stays there while a session runs: it can wait, and Start keeps its place on the first screen.
- The names of computers in the notification are off at first, and the switch says who may read them. The page itself always lists them, as Devices does.
- The icon belongs to "On this phone", beside the place it is seen in. Its sheet shows the pictures, not only their names.
- Checked on emulators: API 26 and 35 (release build), 31 and 37; English and Traditional Chinese; light and dark; font scale 1.0 and 1.3; sample data and a stand-in hub with synthetic data. Not done: a phone, TalkBack's speech on the new parts, a separate finish review.

## Unresolved

- None open.

## Direction contract: Material 3 Expressive redesign (2026-12-24)

Replaces the Station Clock world for every screen, widget and the live notification (no concept round: the direction is pinned by the request). All functions, texts and data rules of v0.2.0 stay; look, structure and motion change. Mode: Operate. Evidence: docs/research/android-ui.md, ADR-0012.

THESIS: A calm instrument in the platform's own language: one figure says how much is left, one meter says whether it will last until the reset, and everything under the finger answers. Refuses the dashboard of equal cards, and refuses to pass for an official Claude or Token Monitor app.

OWN-WORLD: Three tones: a pale indigo ground, a white sheet with 32 dp shoulders, insets in the ground's tone at 20 dp corners. In dark the sheet is lighter than the ground. Indigo is the only accent; red means nearly used up, amber means data stopped arriving, and both always come with a word or a sign. Geist for headings and all figures, Roboto for body copy. Filled segments with 2 dp gaps instead of rules; no shadows, gradients, blur, serif or borrowed brand signs. Optional wallpaper colors follow the same tone rules.

STORY: The user opens the app and reads one large share and the time it returns; the meter's dot tells them whether the quota will last. They scan the other windows as one group, switch a period with one tap, open a detail that slides in over the page, and see where they are going before a back gesture completes.

FIRST VIEWPORT: On the ground: the page's title and, at the right, Live and Settings as one connected pair. The sheet rises under it with round shoulders. First block on it: the leading window in primary container, its name, the share at 84 sp, a 16 dp pace meter, the reset time with its countdown. Below: a quiet freshness line, then "All windows" as segments, each with name and share on one line, a full-width meter, reset time and countdown. At the foot, on the sheet's own tone, the navigation bar with labels, filled icons and a pill.

FORM: seed: none (pinned) "redo the front end's UI/UX, look up the newest Android component and motion guides and the system's components and animation, and use the Claude app's UI/UX as reference". Signature move: the pace meter, what is left as a rounded bar with a dot at the time that is left, the same in the app, the widgets and the notification; it becomes a moving wave only while live mode follows that window. Second: the back gesture that shows the real page behind.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

### Decisions made while building

- Selected choices use the secondary role; the primary one is kept for main actions and fills.
- In dark the sheet is `surfaceContainerLow`, so that it also stands off its groups with wallpaper colors.
- A critical row in the compact and text styles carries the round exclamation sign, not only red.
- The page behind a back gesture does not move. Moved aside, it left a bare strip beside the shrunken page.
- An account's address never breaks inside. A short plan stands beside the window's name, a longer label gets a line of its own.
- Each tab keeps its scroll position per data source, so a newly connected hub starts at the top.
- Widgets and the live notification keep the app's own palette, also when the app follows the wallpaper.

### Finish review (2026-12-24)

Run in the build thread, not by a separate reviewer.

disposition: ship

- persistence: pass. PRODUCT.md, ADR-0012, the survey, this contract and the new DESIGN.md exist. There was no comp round, because the request pins the direction.
- fidelity: faithful to the contract. Adaptation: the freshness line stands under the main window instead of over the list, and rows show their meter in the full style only.
- ceiling: reached for this mode. Material's shape changes, springs, the wave and the predictive back page are in use, each with a cause.
- material_fixes: none open. Found and fixed in the review: an address that broke in the middle beside "Almost used up" at 1.3 text size, and a label on the live mode page that wrapped in Traditional Chinese.
- keep: one filled block per page, and red and amber always with a sign or a word.

Seen on emulators: API 26 and 35 (release build) and 37; English and Traditional Chinese; light, dark and wallpaper colors; text sizes 1.0, 1.3 and 1.5; a phone upright and on its side, a tablet; gesture and three-button navigation; animations removed; sample data and a stand-in hub with synthetic data. Not done: a phone, the ColorOS launcher and capsule with the new look, TalkBack's speech.
