package nl.ncaj.theme.win9x

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import nl.ncaj.compose.resource.ico.IcoImage
import nl.ncaj.theme.win9x.components_overview.generated.resources.Res
import nl.ncaj.theme.win9x.components_overview.generated.resources.ico
import nl.ncaj.theme.win9x.controls.MenuBar
import nl.ncaj.theme.win9x.controls.MenuItemOptionButton
import nl.ncaj.theme.win9x.controls.Text
import nl.ncaj.theme.win9x.controls.Window

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val schemes = remember {
                listOf(
                    "Windows Standard (95)" to Win9xColorSchemes.windowsStandard(),
                    "Windows 98" to Win9xColorSchemes.windows98(),
                    "Desert" to Win9xColorSchemes.desert(),
                    "Rainy Day" to Win9xColorSchemes.rainyDay(),
                    "High Contrast Black" to Win9xColorSchemes.highContrastBlack(),
                    "High Contrast White" to Win9xColorSchemes.highContrastWhite(),
                    "High Contrast #1" to Win9xColorSchemes.highContrast1(),
                )
            }
            var selectedSchemeIndex by remember { mutableIntStateOf(0) }
            val soundSchemes = remember {
                listOf(
                    "Windows Default" to Win9xSoundSchemes.windowsDefault(),
                    "Windows 98 (All Events)" to Win9xSoundSchemes.windows98Full(),
                    "System Beep" to Win9xSoundSchemes.systemBeep(),
                    "No Sounds" to Win9xSoundSchemes.none(),
                )
            }
            var selectedSoundSchemeIndex by remember { mutableIntStateOf(0) }

            Win9xTheme(
                colorScheme = schemes[selectedSchemeIndex].second,
                soundScheme = soundSchemes[selectedSoundSchemeIndex].second,
            ) {
                Window(
                    title = "Component Overview",
                    icon = { IcoImage(Res.ico.directory_open, null) },
                    menuBar = {
                        MenuBar {
                            menu(title = "Scheme", mnemonic = 'S') { state ->
                                schemes.forEachIndexed { index, (name, _) ->
                                    val key = "scheme_$index"
                                    MenuItemOptionButton(
                                        label = name,
                                        modifier = Modifier.menuItem(key),
                                        selected = state.selectedItem == key,
                                        checked = selectedSchemeIndex == index,
                                        onCheckChanged = { if (it) selectedSchemeIndex = index },
                                    )
                                }
                            }
                            menu(title = "Sounds", mnemonic = 'o') { state ->
                                soundSchemes.forEachIndexed { index, (name, _) ->
                                    val key = "sound_$index"
                                    MenuItemOptionButton(
                                        label = name,
                                        modifier = Modifier.menuItem(key),
                                        selected = state.selectedItem == key,
                                        checked = selectedSoundSchemeIndex == index,
                                        onCheckChanged = { if (it) selectedSoundSchemeIndex = index },
                                    )
                                }
                            }
                        }
                    },
                    statusBar = {
                        segment(weight = 1f) {
                            Text("Ready")
                        }
                        segment {
                            Text("CAPS")
                        }
                    },
                    content = { Overview(itemsPerRow = 1) },
                )
            }
        }
    }
}
