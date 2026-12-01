package io.github.thisisartman.collectibles.mockup

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * #306 (owner, 2026-12-01: "add a one handed mode since foldables exist too. taskbar-esque panel probably"). A tall
 * phone or an unfolded foldable (Phone), or the whole tablet (Tablet), three ways:
 *  A  a slim taskbar along the bottom edge: Nearby, +, My book, Settings; the page above it
 *  B  the same buttons as a short vertical rail at the bottom of the hand's edge (Left / Right)
 *  C  Android's one-handed mode: pull the handle at the bottom down and the whole page drops to the lower half;
 *     tap the space above, or push the handle up, to bring it back
 * The buttons work: each switches the page.
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page one-handed
 */
private class OneHandDest(val label: String, val icon: ImageVector)

private val ONE_HAND_DESTS = listOf(
    OneHandDest("Nearby", Icons.Filled.LocationOn),
    OneHandDest("Scan or add", Icons.Filled.Add),
    OneHandDest("My book", Icons.AutoMirrored.Filled.List),
    OneHandDest("Settings", Icons.Filled.Settings),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneHandedPage() {
    var opt by rememberSaveable { mutableIntStateOf(0) }
    var phone by rememberSaveable { mutableStateOf(true) }
    var leftHand by rememberSaveable { mutableStateOf(false) }
    var dest by rememberSaveable { mutableIntStateOf(0) }
    var pulled by rememberSaveable { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceDim) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val frameH: Dp = if (phone) minOf(maxHeight - 120.dp, 900.dp) else maxHeight
            val frame = if (phone) Modifier.align(Alignment.Center).padding(top = 72.dp).width(minOf(412.dp, maxWidth - 32.dp)).height(frameH)
                .clip(RoundedCornerShape(32.dp)).border(BorderStroke(6.dp, Color(0xFF202020)), RoundedCornerShape(32.dp))
            else Modifier.fillMaxSize()
            val topPad = if (phone) 24.dp else 72.dp   // the tablet page sits under the mockup switches
            Box(frame.background(MaterialTheme.colorScheme.surface)) {
                when (opt) {
                    // A: the taskbar along the bottom edge
                    0 -> Column(Modifier.fillMaxSize()) {
                        OneHandScreen(ONE_HAND_DESTS[dest].label, Modifier.weight(1f).fillMaxWidth(), topPad)
                        Surface(color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 4.dp) {
                            Row(Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                ONE_HAND_DESTS.forEachIndexed { i, d -> TaskButton(d, dest == i, slim = true) { dest = i } }
                            }
                        }
                    }
                    // B: a short rail at the bottom of the hand's edge
                    1 -> Box(Modifier.fillMaxSize()) {
                        val railW = 80.dp
                        OneHandScreen(
                            ONE_HAND_DESTS[dest].label,
                            Modifier.fillMaxSize().padding(start = if (leftHand) railW else 0.dp, end = if (leftHand) 0.dp else railW), topPad,
                        )
                        Surface(
                            Modifier.align(if (leftHand) Alignment.BottomStart else Alignment.BottomEnd).width(railW),
                            shape = if (leftHand) RoundedCornerShape(topEnd = 24.dp) else RoundedCornerShape(topStart = 24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 4.dp,
                        ) {
                            Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ONE_HAND_DESTS.forEachIndexed { i, d -> TaskButton(d, dest == i, slim = false) { dest = i } }
                            }
                        }
                    }
                    // C: the whole page drops to the lower half
                    else -> {
                        val drop by animateDpAsState(if (pulled) frameH * 0.45f else 0.dp, label = "drop")
                        if (pulled) BackHandler { pulled = false }
                        // What shows above the dropped page: tap to bring it back
                        Box(
                            Modifier.fillMaxWidth().height(drop).background(MaterialTheme.colorScheme.surfaceDim).clickable { pulled = false },
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            if (pulled) Column(Modifier.padding(bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Filled.KeyboardArrowUp, null)
                                Text("Tap here to go back", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Column(Modifier.fillMaxWidth().height(frameH).offset(y = drop)) {
                            OneHandScreen(ONE_HAND_DESTS[dest].label, Modifier.weight(1f).fillMaxWidth(), if (pulled) 16.dp else topPad)
                            NavigationBar(windowInsets = WindowInsets(0, 0, 0, 0)) {
                                ONE_HAND_DESTS.forEachIndexed { i, d ->
                                    NavigationBarItem(selected = dest == i, onClick = { dest = i }, icon = { Icon(d.icon, null) }, label = { Text(d.label, maxLines = 1) })
                                }
                            }
                            // The handle: pull down to drop the page, push up to bring it back
                            Box(
                                Modifier.fillMaxWidth().height(28.dp).background(MaterialTheme.colorScheme.surfaceContainer)
                                    .pointerInput(Unit) {
                                        detectVerticalDragGestures { _, dy -> if (dy > 6f) pulled = true else if (dy < -6f) pulled = false }
                                    }.clickable { pulled = !pulled },
                                contentAlignment = Alignment.Center,
                            ) { Box(Modifier.size(48.dp, 5.dp).background(MaterialTheme.colorScheme.outline, RoundedCornerShape(3.dp))) }
                        }
                    }
                }
            }

            // Mockup switches only
            Column(Modifier.align(Alignment.TopCenter).padding(top = 8.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SingleChoiceSegmentedButtonRow {
                        listOf("A", "B", "C").forEachIndexed { i, l ->
                            SegmentedButton(selected = opt == i, onClick = { opt = i; pulled = false }, shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(l) }
                        }
                    }
                    SingleChoiceSegmentedButtonRow {
                        listOf(true to "Phone", false to "Tablet").forEachIndexed { i, (v, l) ->
                            SegmentedButton(selected = phone == v, onClick = { phone = v; pulled = false }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(l) }
                        }
                    }
                    if (opt == 1) SingleChoiceSegmentedButtonRow {
                        listOf(true to "Left", false to "Right").forEachIndexed { i, (v, l) ->
                            SegmentedButton(selected = leftHand == v, onClick = { leftHand = v }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(l) }
                        }
                    }
                }
                Text("Mockup only", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** One taskbar or rail button; + is a filled button, the others an icon over its label. */
@Composable
private fun TaskButton(d: OneHandDest, selected: Boolean, slim: Boolean, onClick: () -> Unit) {
    if (d.icon == Icons.Filled.Add) {
        Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(if (slim) 48.dp else 56.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(d.icon, d.label) }
        }
    } else Column(Modifier.clickable(onClick = onClick).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(56.dp, if (slim) 28.dp else 32.dp).background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(d.icon, null) }
        Text(d.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A stand-in page: its title at the top (the hard reach), then something to scroll. Nearby shows the map. */
@Composable
private fun OneHandScreen(title: String, modifier: Modifier, topPad: Dp) {
    Column(modifier) {
        Text(title, Modifier.padding(start = 20.dp, end = 20.dp, top = topPad, bottom = 12.dp), style = MaterialTheme.typography.headlineMedium)
        if (title == "Nearby") {
            SearchBar(Modifier.padding(horizontal = 16.dp))
            MapBlock(Modifier.fillMaxWidth().fillMaxHeight().padding(top = 12.dp), search = false, locate = false)
        } else {
            val rows = when (title) {
                "My book" -> listOf("Manhole cards · 24/222", "Station stamps · 26/316", "Ekitags · 29/39", "Goshuin · 8", "Dam cards · 1/46", "Roadside stations · 1/64", "Museum stamps · 7")
                "Settings" -> listOf("Appearance", "Alerts", "Notifications", "Backup and data", "Catalogue", "Help and about")
                else -> listOf("Scan", "Type code", "Search", "Add")
            }
            LazyColumn(Modifier.fillMaxSize()) {
                items(rows) { r ->
                    Text(r, Modifier.fillMaxWidth().clickable {}.padding(horizontal = 20.dp, vertical = 16.dp), style = MaterialTheme.typography.bodyLarge)
                    HorizontalDivider()
                }
            }
        }
    }
}
