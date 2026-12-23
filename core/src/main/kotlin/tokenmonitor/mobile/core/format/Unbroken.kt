package tokenmonitor.mobile.core.format

private const val NBSP = '\u00A0'
private const val JOINER = '\u2060'

/**
 * This text without a place to break a line, for a figure that reads wrong in halves ("resets 8:32 PM"). Chinese may
 * otherwise break between any two characters, and so between a time of day and its hour; "tok/s" after the slash.
 */
fun String.unbroken(): String = buildString {
    for (char in this@unbroken) {
        val next = if (char == ' ') NBSP else char
        if (isNotEmpty() && mayBreak(last(), next)) append(JOINER)
        append(next)
    }
}

private fun mayBreak(before: Char, after: Char): Boolean = when {
    before == NBSP || after == NBSP -> false
    else -> before == '/' || before.isIdeograph() || after.isIdeograph()
}

private fun Char.isIdeograph(): Boolean = Character.isIdeographic(code)
