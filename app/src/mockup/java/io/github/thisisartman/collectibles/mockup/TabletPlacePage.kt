package io.github.thisisartman.collectibles.mockup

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * #151, round 3 (owner, 2026-11-30): what opens when a place is tapped, on the decided layout (corner islands, sheet,
 * left- or right-handed). Five ways, as other apps do it:
 *  A  same sheet: the place replaces the list, with a back arrow (Google Maps on tablets)
 *  B  second panel beside the list (list and detail, as Android Settings and Gmail on tablets)
 *  C  a small card first; tap or pull it up for the whole page (Google Maps on phones)
 *  D  full page over everything (Meguri on the phone today)
 *  E  a floating window over a dimmed map
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page tablet-place
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabletPlacePage() {
    var option by rememberSaveable { mutableStateOf(0) }
    var leftHand by rememberSaveable { mutableStateOf(true) }
    var picked by remember { mutableStateOf<MockPlace?>(null) }
    var cardOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val maxH = maxHeight
            val portrait = maxWidth < maxHeight
            val peekPx = with(density) { PEEK.toPx() }
            val halfPx = with(density) { (maxH * 0.45f).toPx() }
            val fullPx = with(density) { (maxH - 72.dp).toPx() }
            val sheetH = remember { Animatable(halfPx) }
            fun snapTo(t: Float) = scope.launch { sheetH.animateTo(t, spring(stiffness = 500f)) }
            val dismissed = sheetH.value <= peekPx + 1f
            // Back (owner, 2026-11-30: Back must work everywhere): the open card, then the place, then a put-away sheet
            androidx.activity.compose.BackHandler(enabled = picked != null) { if (option == 2 && cardOpen) cardOpen = false else picked = null }
            androidx.activity.compose.BackHandler(enabled = picked == null && dismissed) { snapTo(halfPx) }
            // A: the sheet grows to hold the place, and goes back to where it was after
            LaunchedEffect(picked, option) { if (option == 0) snapTo(if (picked != null) fullPx else halfPx) }

            MapBlock(Modifier.fillMaxSize(), search = false, locate = false)

            val sideAlign = if (leftHand) Alignment.BottomStart else Alignment.BottomEnd
            val otherAlign = if (leftHand) Alignment.BottomEnd else Alignment.BottomStart
            val sidePad = if (leftHand) Modifier.padding(start = CORNER_W) else Modifier.padding(end = CORNER_W)
            val sheetPlace = if (portrait) Modifier.align(Alignment.BottomCenter).padding(horizontal = CORNER_W).fillMaxWidth()
            else Modifier.align(sideAlign).then(sidePad).width(PANEL_W)

            // The sheet: the list, or (A) the place
            Surface(
                sheetPlace.height(with(density) { sheetH.value.toDp() }),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column {
                    Box(
                        Modifier.fillMaxWidth().height(PEEK).pointerInput(Unit) {
                            detectVerticalDragGestures(onDragEnd = {
                                val v = sheetH.value; snapTo(listOf(peekPx, halfPx, fullPx).minBy { abs(it - v) })
                            }) { _, dy -> scope.launch { sheetH.snapTo((sheetH.value - dy).coerceIn(peekPx, fullPx)) } }
                        }.clickable { if (dismissed) snapTo(halfPx) },
                        contentAlignment = Alignment.Center,
                    ) { Box(Modifier.size(40.dp, 5.dp).background(MaterialTheme.colorScheme.outline, RoundedCornerShape(3.dp))) }
                    if (!dismissed) {
                        val p = picked
                        if (option == 0 && p != null) PlaceMock(p, onBack = { picked = null })
                        else ListPane(Modifier.fillMaxSize(), search = true, searchTop = 0.dp, onTap = { picked = it; cardOpen = false })
                    }
                }
            }

            val p = picked
            when {
                p == null || option == 0 -> {}
                // B: a second panel beside the list (portrait: above it)
                option == 1 -> {
                    val place = if (portrait) Modifier.align(Alignment.TopCenter).padding(horizontal = CORNER_W, vertical = 72.dp).fillMaxWidth().fillMaxHeight(0.42f)
                    else Modifier.align(sideAlign).padding(start = if (leftHand) CORNER_W + PANEL_W + 12.dp else 0.dp, end = if (leftHand) 0.dp else CORNER_W + PANEL_W + 12.dp)
                        .width(PANEL_W).fillMaxHeight().padding(vertical = 12.dp)
                    Surface(place, shape = RoundedCornerShape(28.dp), shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
                        PlaceMock(p, onClose = { picked = null })
                    }
                }
                // C: a small card on the map side; tap or pull up for the whole page
                option == 2 -> {
                    val place = if (portrait) Modifier.align(Alignment.TopCenter).padding(horizontal = CORNER_W, vertical = 72.dp).fillMaxWidth()
                    else Modifier.align(otherAlign).padding(start = if (leftHand) 0.dp else CORNER_W + 8.dp, end = if (leftHand) CORNER_W + 8.dp else 0.dp, bottom = 96.dp).width(PANEL_W)
                    Surface(
                        place.then(if (cardOpen) Modifier.fillMaxHeight(0.82f) else Modifier),
                        shape = RoundedCornerShape(28.dp), shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface,
                    ) {
                        if (cardOpen) PlaceMock(p, onClose = { picked = null; cardOpen = false })
                        else PlaceCard(p, onOpen = { cardOpen = true }, onClose = { picked = null })
                    }
                }
                // D: the whole screen, as the phone does today
                option == 3 -> Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        PlaceMock(p, onBack = { picked = null }, modifier = Modifier.widthIn840())
                    }
                }
                // E: a floating window over a dimmed map
                else -> Box(Modifier.fillMaxSize().background(Color(0x88000000)).clickable { picked = null }, contentAlignment = Alignment.Center) {
                    Surface(
                        Modifier.width(640.dp).fillMaxHeight(if (portrait) 0.7f else 0.86f).clickable(enabled = false) {},
                        shape = RoundedCornerShape(28.dp), shadowElevation = 12.dp, color = MaterialTheme.colorScheme.surface,
                    ) { PlaceMock(p, onClose = { picked = null }) }
                }
            }

            // My location and the corner islands, as decided (hidden behind D's full page)
            if (!(option == 3 && p != null)) {
                val islandAlign = if (portrait) (if (leftHand) Alignment.BottomStart else Alignment.BottomEnd) else otherAlign
                val locPad = when {
                    portrait && leftHand -> Modifier.padding(start = (CORNER_W - 56.dp) / 2, bottom = 184.dp)
                    portrait -> Modifier.padding(end = (CORNER_W - 56.dp) / 2, bottom = 184.dp)
                    leftHand -> Modifier.padding(end = CORNER_W, bottom = 16.dp)
                    else -> Modifier.padding(start = CORNER_W, bottom = 16.dp)
                }
                if (!(option == 2 && p != null && !portrait)) Surface(
                    Modifier.align(islandAlign).then(locPad).size(56.dp), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer,
                ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.MyLocation, "My location") } }
                CornerPad(Modifier.align(Alignment.BottomStart)) {
                    FloatingActionButton(onClick = {}) { Icon(Icons.Filled.Add, "Scan or add") }
                    CornerItem(Icons.Filled.LocationOn, "Nearby", true) { if (dismissed) snapTo(halfPx) }
                }
                CornerPad(Modifier.align(Alignment.BottomEnd)) {
                    CornerItem(Icons.Filled.Settings, "Settings", false) {}
                    CornerItem(Icons.AutoMirrored.Filled.List, "My book", false) {}
                }
            }

            // Mockup switches only
            Row(Modifier.align(Alignment.TopCenter).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow {
                    listOf("A", "B", "C", "D", "E").forEachIndexed { i, l ->
                        SegmentedButton(selected = option == i, onClick = { option = i; picked = null; cardOpen = false }, shape = SegmentedButtonDefaults.itemShape(i, 5)) { Text(l) }
                    }
                }
                SingleChoiceSegmentedButtonRow {
                    listOf(true to "Left-handed", false to "Right-handed").forEachIndexed { i, (l, t) ->
                        SegmentedButton(selected = leftHand == l, onClick = { leftHand = l }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(t) }
                    }
                }
            }
        }
    }
}

private fun Modifier.widthIn840() = this.then(Modifier.fillMaxHeight()).then(Modifier.width(840.dp))

/** A stand-in place page: the real one's parts, in its order, with Add photo and Collect pinned at the bottom. */
@Composable
private fun PlaceMock(p: MockPlace, onBack: (() -> Unit)? = null, onClose: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxHeight()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("Station", Modifier.weight(1f).padding(start = if (onBack == null) 16.dp else 0.dp), style = MaterialTheme.typography.titleLarge)
            if (onClose != null) IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(72.dp).border(BorderStroke(6.dp, p.ring), CircleShape).padding(8.dp).background(Color(0xFFEFE6D6), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Train, null, Modifier.size(30.dp), tint = p.ring)
                }
                Column(Modifier.padding(start = 14.dp)) {
                    Text(p.name, style = MaterialTheme.typography.headlineSmall)
                    Text("Station · Joetsu Line · ${p.km} · 1 of 2", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Station stamp" to true, "Ekitag" to false).forEach { (t, got) ->
                    Surface(shape = RoundedCornerShape(16.dp), color = if (got) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text(if (got) "$t · Collected" else t, Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                    }
                }
            }
            FilledTonalButton(onClick = {}) { Icon(Icons.Filled.Directions, null); Text("Directions · ${p.km}", Modifier.padding(start = 8.dp)) }
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                Row(Modifier.padding(14.dp)) {
                    Icon(Icons.Filled.Info, null); Text("Not every station has a stamp. If you can't see one, ask at the ticket gate.", Modifier.padding(start = 10.dp))
                }
            }
            Text("Photos", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Station stamp", "Ekitag", "Station photo", "Other").forEach { t ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(76.dp).border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Filled.AddAPhoto, null) }
                        Text(t, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        // Pinned, as on the phone
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = {}, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Add photo") }
            Button(onClick = {}, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Collect") }
        }
    }
}

/** C's small card: name, distance, Collect; tap it for the whole page. */
@Composable
private fun PlaceCard(p: MockPlace, onOpen: () -> Unit, onClose: () -> Unit) {
    Column(Modifier.clickable(onClick = onOpen).padding(16.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(40.dp, 5.dp).background(MaterialTheme.colorScheme.outline, RoundedCornerShape(3.dp)))
        }
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).border(BorderStroke(5.dp, p.ring), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Filled.Train, null, tint = p.ring) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(p.name, style = MaterialTheme.typography.titleLarge)
                Text("Station · ${p.km} · 1 of 2", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close") }
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = {}) { Icon(Icons.Filled.Directions, null); Text("Directions", Modifier.padding(start = 6.dp)) }
            Button(onClick = {}) { Text("Collect") }
        }
    }
}
