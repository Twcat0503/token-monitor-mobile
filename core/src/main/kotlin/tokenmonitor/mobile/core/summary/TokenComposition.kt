package tokenmonitor.mobile.core.summary

import tokenmonitor.mobile.core.model.ComponentMaps
import tokenmonitor.mobile.core.model.HistoryDay
import tokenmonitor.mobile.core.model.PeriodSummary
import tokenmonitor.mobile.core.model.SessionSummary

/** The kinds of token the hub tells apart, in the order the composition bar draws them. */
enum class TokenPart { CacheRead, CacheWrite, Input, Output, Unclassified }

/**
 * A period's, tool's or model's tokens split by kind (docs/research/hub-api.md, "Token components"). [input] is
 * prompt input that missed the cache, which the hub never sends: it is what is left of the total once the other
 * parts are taken out. [unclassified] is the part the hub could not split. [inputKnown] is false when that
 * remainder could not be told apart from input, so any uncached input is hidden inside [unclassified].
 */
data class TokenComposition(
    val total: Long,
    val cacheRead: Long,
    val cacheWrite: Long,
    val input: Long,
    val output: Long,
    val unclassified: Long,
    val inputKnown: Boolean = true,
) {
    /** The parts with any tokens, in [TokenPart] order. */
    val parts: List<Pair<TokenPart, Long>>
        get() = listOf(
            TokenPart.CacheRead to cacheRead,
            TokenPart.CacheWrite to cacheWrite,
            TokenPart.Input to input,
            TokenPart.Output to output,
            TokenPart.Unclassified to unclassified,
        ).filter { it.second > 0 }

    /** Cache reads as a share of all classified prompt input; null when there is none or input is unknown. */
    val cacheHitShare: Double?
        get() {
            val prompt = cacheRead + cacheWrite + input
            return if (prompt > 0 && inputKnown) cacheRead.toDouble() / prompt else null
        }
}

/**
 * Builds [TokenComposition]s the way upstream's readers do (`liveComponentValues`,
 * `src/electron/renderer/fixedPeriodRanges.js`): each part is capped by what the earlier ones left, and the
 * remainder is input only when the hub says the period is exact or sends its unclassified count. Otherwise, or
 * when one of the parts is missing, the remainder is unclassified, never guessed to be input.
 */
object TokenCompositions {
    fun period(summary: PeriodSummary?): TokenComposition? = summary?.let {
        compose(
            Parts(it.totalTokens, it.cacheReadTokens, it.cacheWriteTokens, it.outputTokens, it.unclassifiedTokens),
            it.tokenComponentsExact,
        )
    }

    /** [tool] is a hub client id such as `claude`. */
    fun tool(summary: PeriodSummary?, tool: String): TokenComposition? =
        summary?.let { compose(parts(it.clients?.get(tool), it.clientComponents, tool), it.tokenComponentsExact) }

    fun model(summary: PeriodSummary?, model: String): TokenComposition? =
        summary?.let { compose(parts(it.models?.get(model), it.modelComponents, model), it.tokenComponentsExact) }

    /**
     * A History day's composition; null when none of its tokens are split, as on rows older than the 30 days
     * devices upload components for.
     */
    fun day(day: HistoryDay): TokenComposition? = compose(
        Parts(day.tokens, day.cacheReadTokens, day.cacheWriteTokens, day.outputTokens, day.unclassifiedTokens),
        day.componentsExact,
    )?.takeIf { it.unclassified < it.total }

    /**
     * The summed composition of [sessions], which send uncached input themselves. Any part a session lacks makes
     * the input share unknown, and what the parts leave of the total is unclassified.
     */
    fun sessions(sessions: List<SessionSummary>): TokenComposition? {
        val total = sessions.map { it.totalTokens }.sumOrNull()?.takeIf { it >= 0 } ?: return null
        val read = sessions.map { it.cacheReadTokens }.sumOrNull()
        val write = sessions.map { it.cacheWriteTokens }.sumOrNull()
        val out = sessions.map { it.outputTokens }.sumOrNull()
        val input = sessions.map { it.inputTokens }.sumOrNull()
        if (listOf(read, write, out, input).all { it == null }) return null
        val cacheRead = (read ?: 0).coerceIn(0, total)
        val cacheWrite = (write ?: 0).coerceIn(0, total - cacheRead)
        val output = (out ?: 0).coerceIn(0, total - cacheRead - cacheWrite)
        val left = total - cacheRead - cacheWrite - output
        val uncached = (input ?: 0).coerceIn(0, left)
        return TokenComposition(
            total = total,
            cacheRead = cacheRead,
            cacheWrite = cacheWrite,
            input = uncached,
            output = output,
            unclassified = left - uncached,
            inputKnown = read != null && write != null && out != null && input != null,
        )
    }

    private class Parts(
        val total: Long?,
        val cacheRead: Long?,
        val cacheWrite: Long?,
        val output: Long?,
        val unclassified: Long?,
    )

    private fun parts(total: Long?, maps: ComponentMaps?, name: String) = Parts(
        total = total,
        cacheRead = maps?.cacheRead?.let { it[name] ?: 0 },
        cacheWrite = maps?.cacheWrite?.let { it[name] ?: 0 },
        output = maps?.output?.let { it[name] ?: 0 },
        unclassified = maps?.unclassified?.let { it[name] ?: 0 },
    )

    private fun compose(parts: Parts, exact: Boolean?): TokenComposition? {
        val total = parts.total?.takeIf { it >= 0 } ?: return null
        if (parts.cacheRead == null && parts.cacheWrite == null && parts.output == null) return null
        val cacheRead = (parts.cacheRead ?: 0).coerceIn(0, total)
        val cacheWrite = (parts.cacheWrite ?: 0).coerceIn(0, total - cacheRead)
        val output = (parts.output ?: 0).coerceIn(0, total - cacheRead - cacheWrite)
        val remainder = total - cacheRead - cacheWrite - output
        val unclassified = unclassified(parts, exact, remainder)
        return TokenComposition(
            total = total,
            cacheRead = cacheRead,
            cacheWrite = cacheWrite,
            input = remainder - (unclassified ?: remainder),
            output = output,
            unclassified = unclassified ?: remainder,
            inputKnown = unclassified != null || remainder == 0L,
        )
    }

    /** The unclassified part of [remainder], or null when it cannot be told apart from uncached input. */
    private fun unclassified(parts: Parts, exact: Boolean?, remainder: Long): Long? = when {
        parts.cacheRead == null || parts.cacheWrite == null || parts.output == null -> null
        parts.unclassified != null -> parts.unclassified.coerceIn(0, remainder)
        exact == true -> 0
        else -> null
    }
}
