package tokenmonitor.mobile.core.log

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * The text a user reviews and shares with a bug report. English and one fact per line whatever the app's language,
 * so that whoever reads the report can search it.
 */
object DiagnosticsReport {
    /** [verbatim] is for values the system defines, such as a build name whose version would read as an address. */
    data class Fact(val name: String, val value: String, val verbatim: Boolean = false)

    data class Section(val title: String, val facts: List<Fact>)

    /** Everything is redacted once more: an event may be older than the value that has to be hidden in it. */
    fun text(sections: List<Section>, events: List<LogEvent>, at: Instant, redactor: Redactor): String = buildString {
        appendLine("Token Monitor Mobile diagnostics")
        appendLine("Created ${time(at)}. Times are UTC.")
        sections.forEach { section ->
            appendLine()
            appendLine(section.title)
            section.facts.forEach { fact ->
                val value = if (fact.verbatim) fact.value else redactor.redact(fact.value)
                appendLine("${fact.name}: $value")
            }
        }
        appendLine()
        appendLine("Recent events")
        val lines = latest(events.map { redactor.redact(line(it)) })
        if (lines.isEmpty()) appendLine("none since the app started")
        lines.forEach(::appendLine)
    }.trimEnd()

    private fun line(event: LogEvent) =
        "${time(event.at)} ${event.level.name.uppercase()} ${event.tag} ${event.message}"

    /** The last lines that fit in [MAX_EVENT_CHARS], which keeps the text small enough for Android to hand over. */
    private fun latest(lines: List<String>): List<String> {
        var left = MAX_EVENT_CHARS
        return lines.takeLastWhile { line ->
            left -= line.length
            left >= 0
        }
    }

    private fun time(at: Instant): String = TIME.format(at)

    private val TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneOffset.UTC)
    private const val MAX_EVENT_CHARS = 60_000
}
