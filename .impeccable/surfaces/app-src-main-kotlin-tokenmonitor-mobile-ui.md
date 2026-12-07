---
version: 1
slug: "app-src-main-kotlin-tokenmonitor-mobile-ui"
primary_target: "app/src/main/kotlin/tokenmonitor/mobile/ui"
related_targets: []
---

# Phase 3 app screens

Scope: the Android app's screens: overview, limits, devices, connection setup and settings, sample-data mode, plus the app icon. Mode: Operate.

Audience and job: the maintainer first (knows hub and secret), other self-hosters second. Glance: how much quota is left and when it returns, then today's usage and cost, then whether every computer still reports.

States that must be handled best (user-confirmed): a window close to its limit (≥ 80% used), and a device that stopped reporting. Must not feel like an untouched Material template, and must not be dense.

Constraints: Material 3 navigation and controls; system Back; edge-to-edge; en + zh-TW; synthetic data in screenshots; absent values shown as unknown; freshness from the payload.

## Direction contract

THESIS: Quota read like a station departure board: every window states what is left and the minute it comes back. Refuses the dashboard of donut rings and tile grids.

OWN-WORLD: Swiss railway clock and International Typographic Style. White ground (near-black in dark), black ink, departure-board navy as the committed shell field, one signal red reserved for the hand: the most urgent window and the critical state. Flush-left grid with tabular figures, square fields, hairline rules, no shadows, no gradients. Type adapted during the build: Geist (bundled, OFL) for headings and every figure, Roboto for body copy, because the craft floor refuses the platform sans as the display voice; tracking is 0 on body and label styles.

STORY: The user sees the tightest window's remaining share and its return time at once, scans every window in reset order, notices a stale device, and can open the full limits or devices list in one tap.

FIRST VIEWPORT: Navy top app bar flows into a navy board filling the top third: one kicker line with provider, window and plan, remaining percent as the hero figure, a meter with the time hand, then the return time with the countdown at the line's end. Below on white: a stale-device line when any device is stale, then departure rows sorted by reset time, then a today strip (tokens, cost, devices reporting) and month / all-time rows. Material navigation bar on the page ground with a hairline and no indicator pill: Overview, Limits, Devices; settings in the app bar.

FORM: Station Clock, candidate 5 of 7 on the ordered list; seed:851e6da31a8ea5be. Signature move: the departure-board rows with a minute-stepped countdown and the red hand on the most urgent window. Raises: full-contrast figures (Datamatics), one numeral style on a three-step ladder (Emigre), one figure owns the board (Factory sleeve), pace tick at elapsed window time (Labanotation), stepped motion without easing (acetate manual).

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Direction contract: Overview layout (2026-12-06)

Extension inside the established world (no concept round). User-confirmed: Models and Tools sections with an in-section period switch (today / month / all time, remembered), ranking metric (tokens or cost) in Settings; quota section styles list / compact / text, compact keeps the reset time; Settings → Overview layout: board window, quota sort (reset time / least left / provider), quota style, sections with order and show / hide, item counts with "show all"; the board stays first but can be hidden; Restore defaults covers all of it.

THESIS: The Overview becomes the user's own departure hall: they choose which boards hang and in what order, without the hall turning into a dashboard of cards. Refuses widget-grid customisation, drag handles on cards and tabbed panels.

OWN-WORLD: Unchanged Station Clock. New sections are hairline-ruled rows on the page ground with tabular Geist figures on the inline step; the period switch is three plain text options on the section heading's baseline, the chosen one in ink with a 2 dp ink rule under it, the others muted; no pills, no segmented buttons. Compact rows: name, 4 dp meter with hand, figure, reset time; text rows: name, figure, reset time.

STORY: The user hides what they never read, moves today's usage above the windows, pins the window they care about to the board, and sees which models and tools spent today's tokens; one tap on "Show all" opens the rest in place.

FIRST VIEWPORT: Unchanged by default: board, freshness, stale line, all windows (list), today strip, month and all time, then Models and Tools (5 rows each, today, by tokens). Ranking row: name left on body-lg, tokens right on the inline step, cost in a fixed column after it.

FORM: seed: none (pinned) "總覽加入模型與工具區塊…區塊內切換…精簡樣式也保留重置時間"; extension of the Overview composition.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Decisions from the Overview layout build (2026-12-06)

- User-approved (shape round, the option "精簡樣式也保留重置時間" whose preview read "75%  8:50" and "29%  週五"): the compact style shows the reset as a clock time today and a weekday (or date) on other days. A weekday-plus-time attempt squeezed every compact name to "Claude · …"; the text style keeps the full weekday and time.
- Build decision: compact and text rows lay out provider, window kind and account tag by priority (tag, then window kind, then provider, which ellipsizes first), and size their figure and reset columns from the section's widest texts with no fixed minimum. At large font sizes the compact meter is dropped when the name would keep fewer than seven body ems.
- Build decision: every Overview section, month and all time included, starts with its own heading, so any order keeps sections apart.

## Finish review of the Overview layout (2026-12-06): fix, then verdict

- Round 1: eight material fixes (section separation, heading rhythm, one-line compact, reset column, text alignment, pinned-window state, count dialog titles, DESIGN.md meter width); all scored resolved in the verdict pass, the reset column as a cited adaptation of the user-approved form above.
- Verdict pass found R1: at font scale 1.3 the compact rows lost the window kind; fixed by the priority layout above.


## Direction contract: Usage tab, tools and models (2026-12-07)

Extension inside the established world (no concept round; the structure was chosen in two question rounds). User-confirmed: a fourth destination, Usage, between Overview and Limits; one period switch for the tab (today / month / all time, remembered); the period's totals and token composition as a segmented bar plus detail rows and a cache-hit line; Tools and Models lists; a tool opens its detail (its models with an Unattributed remainder, its composition), a model opens the symmetric detail (the tools that used it); Overview's model and tool rows open the same details. Projects / sessions and trends join this tab in later pull requests.

THESIS: Usage reads as the departure board's manifest: where the tokens went, itemised by what carried them, every figure accounted for down to a named remainder. Refuses the analytics dashboard: donut rings, stacked-area charts, KPI tiles.

OWN-WORLD: Unchanged Station Clock. The composition is one flat 10 dp bar on the page ground, cut into square segments with 2 dp gaps, on a five-step neutral ramp from ink (output) to pale grey (cache read), with unclassified drawn as the empty meter track; under it legend rows with an 8 dp square swatch, the component's name, tokens and share in inline figures. No hue enters: red and amber keep their meanings, navy stays the shell.

STORY: The user opens Usage, picks This month, sees that most tokens were cache reads and how often the cache hit, scans which tools and models spent them, taps a tool to see which models it ran and how much is unattributed, and returns with system Back.

FIRST VIEWPORT: Navy top bar "Usage"; the freshness line; the heading "Tokens" with the period switch on its baseline; the period's tokens and cost on the row step, as the today strip sets them; the composition bar across the page margins; the legend rows and the cache-hit line; then the Tools heading and its ranking rows. Detail: navy bar with a back arrow and the tool or model name, the same period switch, its tokens and cost with its share of the period, its composition, then its Models (or Tools) rows with Unattributed last in muted ink. Signature interaction: every ranking row, here and on Overview, opens its detail with one tap.

FORM: seed: none (pinned) "新增「用量」分頁" · "分段條 + 明細列" · "要，跟工具明細對稱"; extension of the Overview ranking rows and today strip.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Decisions from the Usage build (2026-12-07)

- Build decision: what the hub did not send is a muted sentence where the figures would be, never an empty state: no token split, no per-tool model split, or a period not split by tool or model (a tool missing from an unsplit period is unknown, not "Nothing in this period").
- Build decision: without the hub's word that the components are complete, or with one part missing, the remainder is Unclassified and the cache-hit line is hidden, because uncached input may hide in it.
- Build decision: the Usage tab icon is Material Symbols `analytics` (outlined / filled) instead of `stacked_bar_chart`, whose outlined and filled forms are identical, so the filled-when-selected rule holds.

## Finish review of the Usage tab (2026-12-07): fix, then verdict

- Round 1 (SHIP AFTER FIXES): three material fixes (details lacked the freshness line and pull to refresh; an unattributed remainder whose cost the named rows already spent read "$0.00" instead of unknown, and sample data showed it; a detail's period switch moved only the top detail) and two minor ones (a single missing component map read as zero; the Usage tab icon had no outlined form).
- Verdict pass: all five resolved, no regression found; verdict SHIP. Screens checked on the emulator only; the device check and a TalkBack pass are owed with the next Phase 5 screen.

## Direction contract: Usage projects and sessions (2026-12-07)

Extension inside the established world (no concept round; one question round). User-confirmed: the Usage tab gains a segmented switch at its top, "Tools & models | Projects | Sessions", each its own page under the shared, remembered period; sessions are named by their conversation title, else "project · tool"; sessions list most recently used first, with subagent and review sessions folded under the session that started them (the parent row carries the group's total; the children are listed in its detail). Titles and project labels appear on screen only, never on widgets, in logs or exports.

THESIS: The manifest gains two more indexes, by workspace and by conversation, and stays a ledger: every row is a name and its figures, and what is outside every project is a named row too. Refuses chat-app chrome: avatars, message bubbles, status pills, card stacks.

OWN-WORLD: Unchanged Station Clock. The segmented switch is the period switch's grammar at full width: three words on the page ground, the chosen one in ink over a 2 dp rule, a hairline under the row; no pills, no tonal fills. Session rows are ranking rows with a second muted line (tool, project, last-used time, subagent count) in body small; figures stay in the shared measured columns.

STORY: The user opens Usage, taps Sessions, sees today's conversations newest first with their tokens and cost, taps the one that ran long, reads its models, composition, context and the subagents it started, then switches to Projects to see which workspace the month went to and how much sat outside any project.

FIRST VIEWPORT: Navy top bar "Usage"; the three-word segment row under it; the freshness line; the section heading ("Projects" or "Sessions") with the period switch on its baseline; then the rows. Sessions on All time say in a sentence that the hub keeps sessions for today and this month only. Project detail: navy bar with the project label, the period switch, tokens, cost and share, then Tools, Models (Unattributed last) and the project's sessions. Session detail: navy bar with the session name, the period as a heading (no switch: a session belongs to its period), tokens, cost and share, a short list of facts (tool, project, started, last used, messages, latest model, context when known), the composition with explicit uncached input, Models, then Subagents with "This session" first.

FORM: seed: none (pinned) "對話標題，沒有時用專案" · "Usage 頂部加分段切換" · "最近使用在前，子代理收在父項下"; extension of the Usage tab, its ranking rows and its details.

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

## Unresolved

- None open.
