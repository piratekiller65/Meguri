package io.github.thisisartman.collectibles.mockup

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * #309 (owner, 2026-12-01): upright sheets on a tablet mostly fill 90% of the height, whatever is in them. A sample
 * "New item" form over Nearby, between the corner islands (landscape: beside the left island), three ways:
 *  A  fill to 90% (today)
 *  B  sized to what is in it, up to 90%
 *  C  half height, with a handle to pull it up to 90%
 * Short / Long switches the form, so each option shows with little and with a lot in it. Save stays at the sheet's
 * bottom in all three; a long form scrolls above it. + opens the sheet again.
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page tablet-sheet-height
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabletSheetHeightPage() {
    var opt by rememberSaveable { mutableIntStateOf(0) }
    var long by rememberSaveable { mutableStateOf(false) }
    var open by rememberSaveable { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    Surface(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val portrait = maxWidth < maxHeight
            val maxH = maxHeight
            val density = LocalDensity.current
            val halfPx = with(density) { (maxH * 0.5f).toPx() }
            val fullPx = with(density) { (maxH * 0.9f).toPx() }
            val sheetH = remember(halfPx) { Animatable(halfPx) }
            fun snapTo(t: Float) = scope.launch { sheetH.animateTo(t, spring(stiffness = 500f)) }

            MapBlock(Modifier.fillMaxSize(), search = false, locate = false)
            CornerPad(Modifier.align(Alignment.BottomStart)) {
                FloatingActionButton(onClick = { open = true; scope.launch { sheetH.snapTo(halfPx) } }) { Icon(Icons.Filled.Add, "Scan or add") }
                CornerItem(Icons.Filled.LocationOn, "Nearby", true) {}
            }
            CornerPad(Modifier.align(Alignment.BottomEnd)) {
                CornerItem(Icons.Filled.Settings, "Settings", false) {}
                CornerItem(Icons.AutoMirrored.Filled.List, "My book", false) {}
            }

            if (open) {
                BackHandler { open = false }
                val place = if (portrait) Modifier.align(Alignment.BottomCenter).padding(horizontal = CORNER_W).fillMaxWidth()
                else Modifier.align(Alignment.BottomStart).padding(start = CORNER_W).width(PANEL_W)
                val height = when (opt) {
                    0 -> Modifier.height(maxH * 0.9f)
                    1 -> Modifier.heightIn(max = maxH * 0.9f)
                    else -> Modifier.height(with(density) { sheetH.value.toDp() })
                }
                Surface(
                    place.then(height), shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column {
                        // C: drag the handle, or tap it, between half and 90%
                        val drag = if (opt == 2) Modifier.pointerInput(halfPx, fullPx) {
                            detectVerticalDragGestures(
                                onDragEnd = { snapTo(if (abs(sheetH.value - halfPx) < abs(sheetH.value - fullPx)) halfPx else fullPx) },
                            ) { _, dy -> scope.launch { sheetH.snapTo((sheetH.value - dy).coerceIn(halfPx * 0.6f, fullPx)) } }
                        }.clickable { snapTo(if (sheetH.value < fullPx - 1f) fullPx else halfPx) } else Modifier
                        Box(Modifier.fillMaxWidth().height(PEEK).then(drag), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(40.dp, 5.dp).background(MaterialTheme.colorScheme.outline, RoundedCornerShape(3.dp)))
                        }
                        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("New item", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                            IconButton(onClick = { open = false }) { Icon(Icons.Filled.Close, "Close") }
                        }
                        // B: the form sets the height; A and C: the form fills the sheet and Save sits at its bottom
                        Column(
                            Modifier.weight(1f, fill = opt != 1).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) { NewItemForm(long) }
                        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = { open = false }, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                            Button(onClick = { open = false }, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Save") }
                        }
                    }
                }
            }

            // Mockup switches only
            Column(Modifier.align(Alignment.TopCenter).padding(top = 8.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SingleChoiceSegmentedButtonRow {
                        listOf("A", "B", "C").forEachIndexed { i, l ->
                            SegmentedButton(selected = opt == i, onClick = { opt = i; open = true; scope.launch { sheetH.snapTo(halfPx) } }, shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(l) }
                        }
                    }
                    SingleChoiceSegmentedButtonRow {
                        listOf(false to "Short", true to "Long").forEachIndexed { i, (v, l) ->
                            SegmentedButton(selected = long == v, onClick = { long = v; open = true }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(l) }
                        }
                    }
                }
                Text("Mockup only", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The sample form: the short one is names and type; the long one adds the rest of Edit details. */
@Composable
private fun NewItemForm(long: Boolean) {
    var type by rememberSaveable { mutableIntStateOf(0) }
    SheetField("Name in English", "Urasa Station")
    SheetField("Name in Japanese", "浦佐駅")
    Text("Type", style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Stamp", "Card").forEachIndexed { i, t -> FilterChip(selected = type == i, onClick = { type = i }, label = { Text(t) }) }
    }
    if (long) {
        SheetField("Google Maps link", "")
        SheetField("Address", "Urasa, Minamiuonuma, Niigata")
        Text("Position on the map", style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Not set", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = {}) { Text("Use where I am") }
        }
        SheetField("Prefecture", "Niigata")
        SheetField("Line", "Joetsu Shinkansen")
        SheetField("Hours", "6:00 to 23:00")
        SheetField("Notes", "The stamp is by the ticket gate. Ask at the window if it isn't out.", lines = 4)
    }
}

@Composable
private fun SheetField(label: String, start: String, lines: Int = 1) {
    var v by rememberSaveable(label) { mutableStateOf(start) }
    OutlinedTextField(v, { v = it }, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = lines == 1, minLines = lines)
}
