package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.History
import tokenmonitor.mobile.core.model.HistoryDay
import tokenmonitor.mobile.core.parse.HubParser
import tokenmonitor.mobile.core.parse.ParseResult
import tokenmonitor.mobile.core.prefs.RankMetric
import tokenmonitor.mobile.core.sample.SampleHistory
import tokenmonitor.mobile.core.sample.SampleSnapshot
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrendsTest {
    private val history = assertIs<ParseResult.Success<History>>(
        HubParser.parseHistory(assertNotNull(javaClass.getResource("/fixtures/history.json")).readText()),
    ).value

    @Test
    fun `history rows are read in date order and unreadable rows are skipped`() {
        val days = assertNotNull(history.daily)
        assertEquals(listOf("2026-01-12", "2026-01-13", "2026-01-15"), days.map { it.date.toString() })
        val last = days.last()
        assertEquals(125_000, last.tokens)
        assertEquals(1.25, last.costUsd)
        assertEquals(5_400_000, last.activeTimeMs)
        assertEquals(true, last.componentsExact)
        assertEquals(setOf("claude", "codex"), last.clients?.keys)
        assertNull(last.models?.get("model-b")?.costUsd)
        assertEquals(4, last.tokenLevel)
        assertEquals(3, last.costLevel)
        assertNull(days.first().tokenLevel, "a level outside 0–4 is not a level")
        assertNull(days.first().models)
    }

    @Test
    fun `a body without daily rows is no History, not an empty one`() {
        assertNull(assertIs<ParseResult.Success<History>>(HubParser.parseHistory("""{"monthly":[]}""")).value.daily)
        assertEquals(
            emptyList(),
            assertIs<ParseResult.Success<History>>(HubParser.parseHistory("""{"daily":[]}""")).value.daily,
        )
        assertIs<ParseResult.Malformed>(HubParser.parseHistory("not json"))
    }

    @Test
    fun `the range fills every calendar day and leaves days without rows empty`() {
        val end = Trends.end(history, LocalDate.parse("2026-01-15"))
        val week = Trends.days(history, TrendRange.Week, end)

        assertEquals(7, week.size)
        assertEquals(LocalDate.parse("2026-01-09"), week.first().date)
        assertEquals(end, week.last().date)
        assertNull(week.first { it.date == LocalDate.parse("2026-01-14") }.usage)
        assertEquals(205_000, Trends.totals(week).tokens)
        assertEquals(2.15, assertNotNull(Trends.totals(week).costUsd), 1e-9)
        assertEquals(
            SpanTotals(0, 0.0),
            Trends.totals(Trends.days(history, TrendRange.Week, LocalDate.parse("2025-12-01"))),
        )
        val costless = History(listOf(usage(index = 14).copy(tokens = 10)))
        assertEquals(
            SpanTotals(10, null),
            Trends.totals(Trends.days(costless, TrendRange.Week, LocalDate.parse("2026-01-15"))),
        )
    }

    @Test
    fun `History knows where its rows begin and the days with rows around a date`() {
        val rows = History(listOf(14, 11, 12).map { usage(it) })

        assertEquals(LocalDate.parse("2026-01-12"), rows.firstDay)
        assertEquals(LocalDate.parse("2026-01-13"), rows.dayBefore(LocalDate.parse("2026-01-15")))
        assertEquals(LocalDate.parse("2026-01-15"), rows.dayAfter(LocalDate.parse("2026-01-13")))
        assertNull(rows.dayBefore(LocalDate.parse("2026-01-12")))
        assertNull(rows.dayAfter(LocalDate.parse("2026-01-15")))
        assertNull(History(null).firstDay)
    }

    @Test
    fun `trends end on History's last day when it is ahead of the phone`() {
        assertEquals(LocalDate.parse("2026-01-15"), Trends.end(history, LocalDate.parse("2026-01-14")))
        assertEquals(LocalDate.parse("2026-01-20"), Trends.end(history, LocalDate.parse("2026-01-20")))
    }

    @Test
    fun `the calendar is the twelve months ending with the last day's`() {
        val months = Trends.months(LocalDate.parse("2026-01-15"))
        assertEquals(12, months.size)
        assertEquals(YearMonth.parse("2025-02"), months.first())
        assertEquals(YearMonth.parse("2026-01"), months.last())
    }

    @Test
    fun `levels come from the hub and are recomputed against the peak only when missing`() {
        val days = assertNotNull(history.daily)
        assertEquals(4, Trends.level(days.last(), RankMetric.Tokens, history))
        assertEquals(3, Trends.level(days.last(), RankMetric.Cost, history))
        assertEquals(2, Trends.level(days.first(), RankMetric.Tokens, history), "50 000 of a 125 000 peak")
        assertEquals(1, Trends.level(days[1], RankMetric.Tokens, history), "30 000 of a 125 000 peak")
        assertEquals(0, Trends.level(null, RankMetric.Tokens, history))
        assertEquals(4, Trends.level(75.0, 100.0))
        assertEquals(3, Trends.level(50.0, 100.0))
        assertEquals(2, Trends.level(25.0, 100.0))
        assertEquals(1, Trends.level(0.1, 100.0))
        assertEquals(0, Trends.level(0.0, 100.0))
    }

    @Test
    fun `streaks count consecutive active days and spare a last day not yet started`() {
        fun days(vararg active: Boolean) = active.mapIndexed { index, on ->
            TrendDay(LocalDate.parse("2026-01-01").plusDays(index.toLong()), if (on) usage(index) else null)
        }

        assertEquals(Activity(5, 2, 3), Trends.activity(days(true, true, true, false, true, true)))
        assertEquals(Activity(4, 2, 2), Trends.activity(days(true, true, false, true, true, false)))
        assertEquals(Activity(3, 0, 2), Trends.activity(days(true, true, false, true, false, false)))
        assertEquals(Activity(0, 0, 0), Trends.activity(emptyList()))
    }

    @Test
    fun `a day's tools and models keep an unattributed remainder`() {
        val day = assertNotNull(history.daily).last()
        val tools = assertNotNull(TrendParts.parts(day, TrendKind.Tool, RankMetric.Tokens))
        assertEquals(listOf("claude", "codex"), tools.dropLast(1).map { it.name })
        assertEquals(5_000, tools.last().tokens)
        assertTrue(tools.last().unattributed)
        assertNull(TrendParts.parts(assertNotNull(history.daily).first(), TrendKind.Model, RankMetric.Tokens))
    }

    @Test
    fun `a range's tools add up over its days and end with what no tool accounts for`() {
        val week = Trends.days(history, TrendRange.Week, LocalDate.parse("2026-01-15"))
        val tools = assertNotNull(TrendParts.parts(week, TrendKind.Tool, RankMetric.Tokens))

        assertEquals(listOf("claude" to 150_000L, "codex" to 20_000L), tools.dropLast(1).map { it.name to it.tokens })
        assertEquals(35_000, tools.last().tokens, "the day without a split and the day that names less than it used")
        assertNull(
            TrendParts.parts(week.take(5), TrendKind.Model, RankMetric.Tokens),
            "a range whose days have no split by model has none",
        )
        assertEquals(emptyList(), TrendParts.parts(week.take(2), TrendKind.Tool, RankMetric.Tokens))
    }

    @Test
    fun `one tool's trend leaves out days without it and keeps unsplit days unknown`() {
        val week = Trends.days(history, TrendRange.Week, LocalDate.parse("2026-01-15"))
        val codex = TrendParts.only(week, TrendKind.Tool, "codex").associate { it.date.dayOfMonth to it.usage }

        assertEquals(20_000, codex[15]?.tokens)
        assertEquals(0.2, codex[15]?.costUsd)
        assertNull(codex[12], "a day split by tool that does not name it")
        assertNotNull(codex[13], "a day the hub did not split")
        assertNull(codex[13]?.tokens)
    }

    @Test
    fun `an empty split says nothing about a day's tools`() {
        val days = listOf(TrendDay(LocalDate.parse("2026-01-01"), usage(0).copy(tokens = 500, clients = emptyMap())))
        val codex = TrendParts.only(days, TrendKind.Tool, "codex").single().usage

        assertNull(TrendParts.parts(days, TrendKind.Tool, RankMetric.Tokens))
        assertNotNull(codex, "used, but by what is unknown")
        assertNull(codex.tokens)
    }

    @Test
    fun `a range is compared only with a whole, known range before it`() {
        fun day(index: Int, tokens: Long?) = usage(index).copy(tokens = tokens)
        val end = LocalDate.parse("2026-01-14")
        val rows = History((0..13).map { day(it, if (it < 7) 100 else 150) })
        val week = Trends.days(rows, TrendRange.Week, end)
        val before = assertNotNull(Trends.before(rows, week))

        assertEquals(LocalDate.parse("2026-01-01"), before.first().date)
        assertEquals(0.5, assertNotNull(Trends.change(week, before, RankMetric.Tokens)), 1e-9)
        assertNull(Trends.change(week, before, RankMetric.Cost), "no day has a cost")
        assertNull(Trends.before(rows, Trends.days(rows, TrendRange.Week, end.minusDays(1))), "one day too few")
        assertNull(Trends.change(week, before.map { it.copy(usage = null) }, RankMetric.Tokens), "nothing before")
        val gap = before.map { if (it == before.first()) it.copy(usage = day(0, null)) else it }
        assertNull(Trends.change(week, gap, RankMetric.Tokens), "a day that is unknown")
    }

    @Test
    fun `a day's composition follows the component rule and is absent when nothing is split`() {
        val days = assertNotNull(history.daily)
        val exact = assertNotNull(TokenCompositions.day(days.last()))
        assertEquals(18_000, exact.input)
        assertEquals(0, exact.unclassified)
        val inexact = assertNotNull(TokenCompositions.day(days.first()))
        assertEquals(7_000, inexact.unclassified)
        assertEquals(false, inexact.inputKnown)
        assertNull(TokenCompositions.day(days[1]))
    }

    @Test
    fun `sample History adds up to the sample's periods`() {
        val now = Instant.parse("2026-12-07T10:00:00Z")
        val sample = SampleHistory.create(now, ZoneOffset.UTC)
        val days = assertNotNull(sample.daily)
        val today = LocalDate.parse("2026-12-07")

        assertEquals(today, days.last().date)
        assertEquals(SampleSnapshot.TODAY.tokens, days.last().tokens)
        assertEquals(SampleSnapshot.ALL_TIME.tokens, days.sumOf { it.tokens!! })
        assertEquals(SampleSnapshot.ALL_TIME.cost, days.sumOf { it.costUsd!! }, 1e-6)
        assertTrue(days.zipWithNext().all { (a, b) -> a.date < b.date })
        val median = days.map { it.tokens!! }.sorted()[days.size / 2]
        assertTrue(days.all { it.tokens!! < median * 4 }, "no day is a spike no real month has")
        assertTrue(days.all { it.tokenLevel in 1..4 && it.costLevel in 1..4 })
        assertTrue(days.filter { it.date < today.minusDays(29) }.all { TokenCompositions.day(it) == null })
        assertNotNull(TokenCompositions.day(days.last()))
        days.forEach { day ->
            val tools = assertNotNull(TrendParts.parts(day, TrendKind.Tool, RankMetric.Tokens))
            assertTrue(tools.none { it.unattributed }, "sample tools leave no rounding remainder on ${day.date}")
            assertEquals(day.tokens, tools.sumOf { it.tokens ?: 0 })
        }
        assertTrue(Trends.activity(Trends.span(sample, today.minusDays(364), today)).activeDays in 250..330)
    }

    private fun usage(index: Int) = HistoryDay(
        date = LocalDate.parse("2026-01-01").plusDays(index.toLong()),
        tokens = 1,
        costUsd = null,
        messages = null,
        activeTimeMs = null,
        cacheReadTokens = null,
        cacheWriteTokens = null,
        outputTokens = null,
        unclassifiedTokens = null,
        componentsExact = null,
        clients = null,
        models = null,
        tokenLevel = null,
        costLevel = null,
    )
}
