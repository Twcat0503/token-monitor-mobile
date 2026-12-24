package tokenmonitor.mobile.core.log

import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DiagnosticsReportTest {
    private val at = Instant.parse("2026-01-15T08:00:00Z")
    private val clock = Clock.fixed(at, ZoneOffset.UTC)

    @Test
    fun `the buffer keeps the latest events from info up`() {
        val buffer = EventBuffer(capacity = 2, clock = clock)
        buffer.write(LogLevel.Debug, "TMM/App", "hidden")
        listOf("one", "two", "three").forEach { buffer.write(LogLevel.Info, "TMM/App", it) }

        assertEquals(listOf("two", "three"), buffer.events().map { it.message })
        buffer.write(LogLevel.Error, "TMM/App", "x".repeat(5_000))
        assertTrue(buffer.events().last().message.length < 2_100)
    }

    @Test
    fun `facts and events are redacted again, but not what the system defines`() {
        val events = listOf(LogEvent(at, LogLevel.Warn, "TMM/Hub", "failed at hub.example.com for user@example.com"))
        val sections = listOf(
            DiagnosticsReport.Section(
                "System",
                listOf(
                    DiagnosticsReport.Fact("Build", "OS_15.0.0.801", verbatim = true),
                    DiagnosticsReport.Fact("Note", "https://hub.example.com/x and 192.168.0.2"),
                ),
            ),
        )
        val redactor = Redactor().apply { setHub("https://hub.example.com") }

        val text = DiagnosticsReport.text(sections, events, at, redactor)

        assertTrue("Build: OS_15.0.0.801" in text)
        assertTrue("2026-01-15 08:00:00 WARN TMM/Hub failed at <hub> for <email>" in text)
        listOf("hub.example.com", "user@example.com", "192.168.0.2").forEach { assertFalse(it in text, it) }
    }

    @Test
    fun `a report stays small enough to share and says when nothing happened`() {
        val many = List(200) { LogEvent(at, LogLevel.Error, "TMM/App", "$it " + "x".repeat(2_000)) }
        val text = DiagnosticsReport.text(emptyList(), many, at, Redactor())

        assertTrue(text.length < 65_000)
        assertTrue("TMM/App 199 " in text)
        assertFalse("TMM/App 0 " in text)
        assertTrue("none since the app started" in DiagnosticsReport.text(emptyList(), emptyList(), at, Redactor()))
    }
}
