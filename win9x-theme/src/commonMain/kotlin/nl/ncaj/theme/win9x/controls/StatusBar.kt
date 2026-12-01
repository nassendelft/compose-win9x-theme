package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.statusBarBorder

class StatusBarScope {
    internal val segments = mutableListOf<Segment>()

    fun segment(
        weight: Float? = null,
        content: @Composable () -> Unit
    ) = segments.add(Segment(weight, content))
}

internal class Segment(
    val weight: Float? = null,
    val content: @Composable () -> Unit,
)

@Composable
fun StatusBar(
    modifier: Modifier = Modifier,
    sizeGrip: (@Composable () -> Unit)? = null,
    content: StatusBarScope.() -> Unit,
) {
    val scope = StatusBarScope().apply(content)
    Row(
        modifier = modifier.heightIn(min = 23.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        scope.segments.forEachIndexed { index, segment ->
            if (index != 0) Spacer(Modifier.width(1.dp))
            val showGripInSegment = index == scope.segments.lastIndex && sizeGrip != null
            Box(
                modifier = Modifier
                    .then(segment.weight?.let { Modifier.weight(it) } ?: Modifier)
                    .statusBarBorder()
                    .padding(
                        start = 4.dp,
                        top = 4.dp,
                        end = if (showGripInSegment) 1.dp else 4.dp,
                        bottom = if (showGripInSegment) 1.dp else 4.dp,
                    ),
            ) {
                Box(
                    modifier = Modifier.padding(
                        end = if (showGripInSegment) 14.dp else 0.dp,
                        bottom = if (showGripInSegment) 3.dp else 0.dp,
                    ),
                ) {
                    segment.content()
                }
                if (showGripInSegment) {
                    Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                        sizeGrip()
                    }
                }
            }
        }
        if (scope.segments.isEmpty() && sizeGrip != null) {
            Spacer(Modifier.weight(1f))
            sizeGrip()
        }
    }
}