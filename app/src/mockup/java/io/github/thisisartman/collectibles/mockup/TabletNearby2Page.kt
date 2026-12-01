package io.github.thisisartman.collectibles.mockup

import androidx.compose.ui.draw.clip

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * #151, round 2 (owner, 2026-11-30): controls at the bottom corners, like a game controller: bottom left + over Nearby,
 * bottom right Settings over My book (Nearby and My book on the phone's sides). The list sits beside the left or right
 * corner (left- or right-handed), as a pull-up sheet or a pinned panel. The sheet can be pulled down out of the way;
 * a handle stays, and Nearby brings it back. My book and Settings switch the page.
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page tablet-nearby-2
 */
private enum class Pane { SHEET, PINNED }
private enum class Tab { NEARBY, BOOK, SETTINGS }

internal val CORNER_W = 104.dp      // width of each bottom-corner control column
internal val PANEL_W = 420.dp
internal val PEEK = 36.dp           // what's left of a sheet pulled down: its handle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabletNearby2Page() {
    var pane by rememberSaveable { mutableStateOf(Pane.SHEET) }
    var leftHand by rememberSaveable { mutableStateOf(true) }
    var tab by rememberSaveable { mutableStateOf(Tab.NEARBY) }
    val scope = rememberCoroutineScope()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val maxH = maxHeight
            // Portrait tablets get their own layout (owner, 2026-11-30): the sheet spans between the two corner islands
            val portrait = maxWidth < maxHeight
            val peekPx = with(density) { PEEK.toPx() }
            val halfPx = with(density) { (maxH * 0.45f).toPx() }
            val fullPx = with(density) { (maxH - 72.dp).toPx() }
            val sheetH = remember { Animatable(halfPx) }
            fun snapTo(target: Float) = scope.launch { sheetH.animateTo(target, spring(stiffness = 500f)) }
            val dismissed = sheetH.value <= peekPx + 1f
            // Back: My book or Settings return to Nearby; a put-away sheet comes back before Back leaves
            androidx.activity.compose.BackHandler(enabled = tab != Tab.NEARBY) { tab = Tab.NEARBY }
            androidx.activity.compose.BackHandler(enabled = tab == Tab.NEARBY && dismissed) { snapTo(halfPx) }

            // The page
            when (tab) {
                Tab.NEARBY -> MapBlock(Modifier.fillMaxSize(), search = false, locate = false)
                Tab.BOOK -> BookMock(Modifier.fillMaxSize())
                Tab.SETTINGS -> SettingsMock(Modifier.fillMaxSize())
            }

            // The list, beside the chosen corner
            if (tab == Tab.NEARBY) {
                val sideAlign = if (leftHand) Alignment.BottomStart else Alignment.BottomEnd
                val sidePad = if (leftHand) Modifier.padding(start = CORNER_W) else Modifier.padding(end = CORNER_W)
                if (pane == Pane.PINNED) {
                    Surface(Modifier.align(sideAlign).then(sidePad).width(PANEL_W).fillMaxHeight(), color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                        ListPane(Modifier.fillMaxSize(), search = true)
                    }
                } else {
                    val place = if (portrait) Modifier.align(Alignment.BottomCenter).padding(horizontal = CORNER_W).fillMaxWidth()
                    else Modifier.align(sideAlign).then(sidePad).width(PANEL_W)
                    Surface(
                        place.height(with(density) { sheetH.value.toDp() }),
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), shadowElevation = 8.dp,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column {
                            // The handle: drag up or down; let go and it settles at put away, half or full
                            Box(
                                Modifier.fillMaxWidth().height(PEEK).pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragEnd = {
                                            val v = sheetH.value
                                            snapTo(listOf(peekPx, halfPx, fullPx).minBy { abs(it - v) })
                                        },
                                    ) { _, dy -> scope.launch { sheetH.snapTo((sheetH.value - dy).coerceIn(peekPx, fullPx)) } }
                                }.clickable { if (dismissed) snapTo(halfPx) },
                                contentAlignment = Alignment.Center,
                            ) { Box(Modifier.size(40.dp, 5.dp).background(MaterialTheme.colorScheme.outline, RoundedCornerShape(3.dp))) }
                            if (!dismissed) ListPane(Modifier.fillMaxSize(), search = true, searchTop = 0.dp)
                        }
                    }
                }
                // My location (owner, 2026-11-30). Landscape: beside the island on the other side from the list (list
                // left: by My book; list right: by Nearby). Portrait: it is the only thing that moves, so it follows the
                // hand: left-handed above Nearby, right-handed above My book
                val islandAlign = when {
                    portrait -> if (leftHand) Alignment.BottomStart else Alignment.BottomEnd
                    else -> if (leftHand) Alignment.BottomEnd else Alignment.BottomStart
                }
                val locPad = when {
                    portrait && leftHand -> Modifier.padding(start = (CORNER_W - 56.dp) / 2, bottom = 184.dp)
                    portrait -> Modifier.padding(end = (CORNER_W - 56.dp) / 2, bottom = 184.dp)
                    leftHand -> Modifier.padding(end = CORNER_W, bottom = 16.dp)
                    else -> Modifier.padding(start = CORNER_W, bottom = 16.dp)
                }
                Surface(
                    Modifier.align(islandAlign).then(locPad).size(56.dp),
                    shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer,
                ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.MyLocation, "My location") } }
            }

            // Bottom left: + over Nearby
            CornerPad(Modifier.align(Alignment.BottomStart)) {
                FloatingActionButton(onClick = {}) { Icon(Icons.Filled.Add, "Scan or add") }
                CornerItem(Icons.Filled.LocationOn, "Nearby", tab == Tab.NEARBY) {
                    // Nearby again brings a put-away sheet back, as on the phone
                    if (tab == Tab.NEARBY && pane == Pane.SHEET && dismissed) snapTo(halfPx)
                    tab = Tab.NEARBY
                }
            }
            // Bottom right: Settings over My book
            CornerPad(Modifier.align(Alignment.BottomEnd)) {
                CornerItem(Icons.Filled.Settings, "Settings", tab == Tab.SETTINGS) { tab = Tab.SETTINGS }
                CornerItem(Icons.AutoMirrored.Filled.List, "My book", tab == Tab.BOOK) { tab = Tab.BOOK }
            }

            // Mockup switches only
            Row(Modifier.align(Alignment.TopCenter).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow {
                    listOf(true to "Left-handed", false to "Right-handed").forEachIndexed { i, (l, t) ->
                        SegmentedButton(selected = leftHand == l, onClick = { leftHand = l }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(t) }
                    }
                }
            }
        }
    }
}

/** A corner's controls on a rounded backing, so they read over the map. */
@Composable
internal fun CornerPad(modifier: Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier.padding(8.dp).width(CORNER_W - 16.dp), shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 6.dp,
    ) { Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) { content() } }
}

@Composable
internal fun CornerItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        // A rounded tap highlight, like the rest of the app (owner, 2026-12-01)
        Modifier.padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(64.dp, 36.dp).background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null) }
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val BOOK = listOf("Manhole cards" to "24/222", "Station stamps" to "26/316", "Ekitags" to "29/39", "Goshuin" to "8", "Dam cards" to "1/46", "Roadside stations" to "1/64", "Museum stamps" to "7", "Places" to "1")

@Composable
private fun BookMock(modifier: Modifier) {
    Column(modifier.padding(start = CORNER_W, end = CORNER_W, top = 64.dp)) {
        Text("My book", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(16.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf("98" to "finds", "8" to "categories", "8" to "today").forEach { (n, l) ->
                Surface(Modifier.weight(1f), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(n, style = MaterialTheme.typography.headlineSmall); Text(l, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Text("Your collections", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp))
        LazyVerticalGrid(GridCells.Adaptive(160.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(BOOK) { (name, n) ->
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(72.dp).border(BorderStroke(6.dp, MaterialTheme.colorScheme.primary), CircleShape), contentAlignment = Alignment.Center) { Text(n, style = MaterialTheme.typography.labelLarge) }
                        Text(name, Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsMock(modifier: Modifier) {
    val rows = listOf("Appearance" to "Light · Meguri · English", "Alerts" to "Off · 500 m · 7 categories", "Notifications" to "All on",
        "Backup and data" to "Weekly backup on", "Catalogue" to "Saitama, Niigata, Tokyo, Gunma", "Help and about" to "Version 0.8.0")
    Column(modifier.padding(start = CORNER_W, end = CORNER_W, top = 64.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(16.dp))
        LazyColumn {
            items(rows) { (t, s) ->
                Column(Modifier.fillMaxWidth().clickable {}.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(t, style = MaterialTheme.typography.titleMedium); Text(s, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider()
            }
        }
    }
}
