package nl.ncaj.theme.win9x.controls

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import nl.ncaj.theme.win9x.LocalContentEnabled
import nl.ncaj.theme.win9x.Win9xTheme
import nl.ncaj.theme.win9x.vector.ArrowDown
import nl.ncaj.theme.win9x.vector.Icons
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Windows 9x menu button that displays a trailing drop-down arrow and opens a [PopupMenu].
 *
 * Uses a pressed appearance while the pointer is held down, transitions to the option-set
 * (dithered) appearance once released with the menu open, and toggles closed when clicked again.
 */
@Composable
fun MenuButton(
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    mnemonic: Char? = null,
    menu: @Composable MenuScope.(MenuState) -> Unit = {},
) {
    val effectiveEnabled = enabled && LocalContentEnabled.current
    var displayMenu by remember { mutableStateOf(false) }
    var lastDismissMark by remember { mutableStateOf<TimeMark?>(null) }
    val colorScheme = Win9xTheme.colorScheme
    val arrowPainter = rememberVectorPainter(Icons.ArrowDown)

    Column(modifier) {
        OptionSetButton(
            state = if (displayMenu) OptionSetState.On else OptionSetState.Off,
            onClick = {
                val recentlyDismissed = lastDismissMark?.let {
                    it.elapsedNow().inWholeMilliseconds <= MenuDismissReopenGuardMillis
                } ?: false
                if (recentlyDismissed && !displayMenu) {
                    lastDismissMark = null
                } else {
                    displayMenu = !displayMenu
                }
            },
            enabled = effectiveEnabled,
            mnemonic = mnemonic,
            modifier = Modifier.onPreviewKeyEvent { event ->
                if (effectiveEnabled && event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                    displayMenu = true
                    true
                } else {
                    false
                }
            },
            content = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    label()
                    Spacer(Modifier.width(5.dp))
                    if (effectiveEnabled) {
                        Image(
                            painter = arrowPainter,
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colorScheme.buttonText),
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = arrowPainter,
                                contentDescription = null,
                                modifier = Modifier.offset(1.dp, 1.dp),
                                colorFilter = ColorFilter.tint(colorScheme.buttonHighlight),
                            )
                            Image(
                                painter = arrowPainter,
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(colorScheme.grayText),
                            )
                        }
                    }
                }
            },
        )
        if (displayMenu && effectiveEnabled) {
            Box {
                PopupMenu(
                    onDismissRequested = {
                        displayMenu = false
                        lastDismissMark = TimeSource.Monotonic.markNow()
                    },
                    menu = menu,
                )
            }
        }
    }
}
