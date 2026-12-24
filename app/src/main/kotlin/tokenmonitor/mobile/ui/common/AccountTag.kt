package tokenmonitor.mobile.ui.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

/** An en space: a clear gap before the note without a separator that would read as part of the name. */
private const val GAP = "\u2002"

/** Holds "Max · user@example.com" together, so a note without room moves to the next line whole. */
private const val NBSP = '\u00A0'

/**
 * [text] followed by [tag] in smaller muted type, the account note that tells several accounts of one provider
 * apart (`AccountLabels`). One text, so a long name and its note wrap together.
 */
@Composable
@ReadOnlyComposable
fun withAccountTag(text: String, tag: String?, color: Color): AnnotatedString = buildAnnotatedString {
    append(text)
    if (tag != null) {
        append(GAP)
        withStyle(SpanStyle(color = color, fontSize = MaterialTheme.typography.bodyMedium.fontSize)) {
            append(tag.replace(' ', NBSP))
        }
    }
}
