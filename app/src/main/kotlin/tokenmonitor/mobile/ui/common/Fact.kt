package tokenmonitor.mobile.ui.common

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import tokenmonitor.mobile.R
import tokenmonitor.mobile.ui.theme.Look

/**
 * One line of what is known about a session, a day or a trend; [figure] values are set in the figure face, and a fact
 * that names something with its own page opens it with [onClick].
 */
class Fact(
    @param:StringRes val label: Int,
    val value: @Composable () -> String,
    val figure: Boolean = false,
    val onClick: (() -> Unit)? = null,
) {
    constructor(@StringRes label: Int, value: String, figure: Boolean = false, onClick: (() -> Unit)? = null) :
        this(label, { value }, figure, onClick)
}

/** [facts] as one list group. */
@Composable
fun FactGroup(facts: List<Fact>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        facts.forEachIndexed { index, fact -> FactSegment(fact, index, facts.size) }
    }
}

@Composable
fun FactSegment(fact: Fact, index: Int, count: Int) {
    Segment(index, count, onClick = fact.onClick, onClickLabel = stringResource(R.string.action_open_detail)) {
        Row(
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(fact.label),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
            Text(
                fact.value(),
                style = if (fact.figure) Look.figures.inline else MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .weight(1f)
                    .alignByBaseline(),
            )
        }
    }
}
