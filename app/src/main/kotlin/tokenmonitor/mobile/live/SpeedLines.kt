package tokenmonitor.mobile.live

import android.content.Context
import tokenmonitor.mobile.R
import tokenmonitor.mobile.core.live.RateReading
import tokenmonitor.mobile.core.live.RateSource
import tokenmonitor.mobile.core.live.TokenRate
import tokenmonitor.mobile.data.DisplaySettings
import tokenmonitor.mobile.ui.common.liveText

/** Where a token speed comes from, in words: its computers and models as far as they may be named, fastest first. */
internal class SpeedLines(private val context: Context, private val display: DisplaySettings) {
    private val prefs = display.speed
    private val figure = display.liveFigure.asSpeed

    /** One line without speeds, for the collapsed notification; null when there is nothing to name. */
    fun brief(reading: RateReading): String? = when {
        prefs.computers -> reading.sourcesBy(figure).joinToString(SEPARATOR) { source ->
            val models = if (prefs.models) names(source.modelsBy(figure)) else ""
            if (models.isEmpty()) name(source) else context.getString(R.string.live_source, name(source), models)
        }

        prefs.models -> names(reading.modelsBy(figure))

        else -> ""
    }.ifEmpty { null }

    /**
     * At most [most] lines for the expanded notification: one for each computer and model, with its speed where there
     * are several. Where that is too much, each computer gets one line, and the last line counts what is left out.
     */
    fun full(reading: RateReading, most: Int): String? {
        val sources = reading.sourcesBy(figure)
        val models = reading.modelsBy(figure)
        val lines = when {
            prefs.computers -> sources.flatMap { computer(it, alone = sources.size == 1) }
                .takeIf { it.size <= most || sources.size == 1 } ?: sources.map(::inOneLine)

            prefs.models -> models.map { (name, rate) -> line(name, rate.takeIf { models.size > 1 }) }

            else -> emptyList()
        }
        val rest = lines.size - most + 1
        val shown = if (rest <= 1) lines else lines.take(most - 1) + more(rest)
        return shown.joinToString("\n").ifEmpty { null }
    }

    /** How many computers a sum is made of, where [brief] and [full] do not name them; null for one. */
    fun count(reading: RateReading): String? = reading.sources.size.takeIf { it > 1 && !prefs.computers }
        ?.let { context.resources.getQuantityString(R.plurals.live_computers_count, it, it) }

    private fun computer(source: RateSource, alone: Boolean): List<String> {
        val models = if (prefs.models) source.modelsBy(figure) else emptyList()
        val rate = source.rate.takeUnless { alone }
        val single = models.singleOrNull()
        if (single != null) {
            return listOf(
                line(context.getString(R.string.live_source, name(source), single.first), rate),
            )
        }
        return listOf(line(name(source), rate)) + models.map { (name, own) -> INDENT + line(name, own) }
    }

    /** The computer with its speed and fastest model; the others are only counted. */
    private fun inOneLine(source: RateSource): String {
        val models = if (prefs.models) source.modelsBy(figure) else emptyList()
        val others = models.size - 1
        val first = models.firstOrNull()?.first?.let { if (others > 0) "$it +$others" else it }
        return listOfNotNull(line(name(source), source.rate), first).joinToString(SEPARATOR)
    }

    private fun more(count: Int): String = context.resources.getQuantityString(R.plurals.widget_more, count, count)

    private fun line(name: String, rate: TokenRate?): String =
        listOfNotNull(name, rate?.liveText(context.resources, display, figure)).joinToString(SEPARATOR)

    private fun name(source: RateSource): String = source.name?.value ?: context.getString(R.string.device_unnamed)

    private fun names(models: List<Pair<String, TokenRate>>): String = models.joinToString { it.first }

    private companion object {
        const val SEPARATOR = " · "

        /** No-break spaces, which the notification does not trim away. */
        const val INDENT = "\u00A0\u00A0\u00A0"
    }
}
