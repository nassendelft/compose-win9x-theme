package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.statusBarBorder

class StatusBarScope {
    internal val segments = mutableListOf<Segment>()

    fun segment(
        weight: Float? = null,
        content: @Composable () -> Unit,
    ) = segments.add(Segment(weight, content))
}

internal class Segment(
    val weight: Float? = null,
    val content: @Composable () -> Unit,
)

/**
 * Windows 9x status bar with `1.dp` sunken segment panes, optional trailing [sizeGrip], and an
 * optional single-pane temporary [message] mode for menu or toolbar descriptions.
 */
@Composable
fun StatusBar(
    modifier: Modifier = Modifier,
    message: String? = null,
    sizeGrip: (@Composable () -> Unit)? = null,
    content: StatusBarScope.() -> Unit,
) {
    val scope = StatusBarScope().apply(content)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Win9xTheme.colorScheme.buttonFace)
            .heightIn(min = 23.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        if (message != null) {
            StatusBarPane(
                modifier = Modifier.weight(1f),
                sizeGrip = sizeGrip,
            ) {
                Text(
                    text = message,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            scope.segments.forEachIndexed { index, segment ->
                if (index != 0) Spacer(Modifier.width(1.dp))
                val showGripInSegment = index == scope.segments.lastIndex && sizeGrip != null
                StatusBarPane(
                    modifier = segment.weight?.let { Modifier.weight(it) } ?: Modifier,
                    sizeGrip = if (showGripInSegment) sizeGrip else null,
                    content = segment.content,
                )
            }
            if (scope.segments.isEmpty() && sizeGrip != null) {
                Spacer(Modifier.weight(1f))
                sizeGrip()
            }
        }
    }
}

@Composable
private fun StatusBarPane(
    modifier: Modifier = Modifier,
    sizeGrip: (@Composable () -> Unit)?,
    content: @Composable () -> Unit,
) {
    val showGrip = sizeGrip != null
    Box(
        modifier = modifier
            .statusBarBorder()
            .padding(
                start = 4.dp,
                top = 4.dp,
                end = if (showGrip) 1.dp else 4.dp,
                bottom = if (showGrip) 1.dp else 4.dp,
            ),
    ) {
        Box(
            modifier = Modifier.padding(
                end = if (showGrip) 14.dp else 0.dp,
                bottom = if (showGrip) 3.dp else 0.dp,
            ),
        ) {
            content()
        }
        if (sizeGrip != null) {
            Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                sizeGrip()
            }
        }
    }
}
