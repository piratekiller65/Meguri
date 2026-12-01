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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * #306 round 2 (owner, 2026-12-01: "one-handed = everything on the hand's side"). A tablet or an unfolded foldable,
 * landscape or portrait. Nearby, +, My book, Settings and My location gather in ONE bottom corner on the hand's side,
 * styled like the controller islands, four ways (Cluster):
 *  1  a vertical stack: one tall island up the hand's edge, + at the bottom
 *  2  an L wrapping the corner: Settings and My book up the edge, Nearby, My location (and Search) along the bottom,
 *     + in the corner
 *  3  a 2x2 block: the biggest cell is + in the corner, then Nearby, My book, Settings; My location (and Search) sit
 *     on a small island above the block
 *  4  a thumb arc: + at the corner, the rest on a quarter circle around it, on a quarter-disc backing
 * Hand: Left or Right; everything mirrors.
 * Landscape: the sheet (Nearby's tiles) is on the hand's side, PANEL_W wide, full height, search bar at its top; the map
 * fills the other side. With the stack the sheet sits beside the island; the wider clusters sit in the sheet's bottom
 * corner and the tiles stop above them.
 * Portrait: the sheet runs full width along the bottom, opens at half height, drags taller on its handle or stows to
 * it; the map is always visible above. The cluster overlaps the sheet's hand-side corner; the sheet's content is
 * padded away from it on the hand's side. Search: A in the sheet's header, B a bar just above the sheet's top edge,
 * C a Search button in the cluster that opens search in the sheet.
 * Nearby, My book and Settings change the sheet's title and content; the map is drawn once and never changes.
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page one-handed-2
 */
private enum class OhTab(val title: String) { NEARBY("Nearby"), BOOK("My book"), SETTINGS("Settings") }

/** One cluster button. */
private class OhItem(val icon: ImageVector, val label: String, val selected: Boolean, val onClick: () -> Unit)

private val ARM = 88.dp       // the L's arm thickness
private val ARC_R_4 = 160.dp  // the arc's radius with four buttons on it
private val ARC_R_5 = 184.dp  // ... and with five (Search added)

/** The room the cluster takes in the corner, its 8 dp margins included, so the sheet's content can keep clear. */
private fun clusterSize(kind: Int, extra: Int): DpSize = when (kind) {
    0 -> DpSize(CORNER_W, 92.dp + 70.dp * (4 + extra))
    1 -> DpSize(ARM + 80.dp * (2 + extra) + 8.dp + 16.dp, ARM + 10.dp + 70.dp * 2 + 16.dp)
    2 -> DpSize(188.dp + 16.dp, 188.dp + 8.dp + 72.dp + 16.dp)
    else -> DpSize(arcSide(extra) + 16.dp, arcSide(extra) + 16.dp)
}

// Room for the button at 45 degrees: the pivot sits 44 dp in from both edges
private fun arcSide(extra: Int): Dp = (if (extra > 0) ARC_R_5 else ARC_R_4) + 100.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneHanded2Page() {
    var kind by rememberSaveable { mutableIntStateOf(0) }
    var leftHand by rememberSaveable { mutableStateOf(false) }
    var searchOpt by rememberSaveable { mutableIntStateOf(0) }
    var halfWidth by rememberSaveable { mutableStateOf(false) }  // portrait sheet: panel width or 50% of the screen
    var tab by rememberSaveable { mutableStateOf(OhTab.NEARBY) }
    var searching by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val portrait = maxWidth < maxHeight
            val maxH = maxHeight
            val density = LocalDensity.current
            val peekPx = with(density) { PEEK.toPx() }
            val halfPx = with(density) { (maxH * 0.5f).toPx() }
            val fullPx = with(density) { (maxH * 0.9f).toPx() }
            val sheetH = remember(halfPx) { Animatable(halfPx) }
            fun snapTo(t: Float) = scope.launch { sheetH.animateTo(t, spring(stiffness = 500f)) }
            fun atLeastHalf() { if (portrait && sheetH.value < halfPx - 1f) snapTo(halfPx) }
            val stowed = portrait && sheetH.value <= peekPx + 1f
            BackHandler(enabled = searching) { searching = false }
            BackHandler(enabled = !searching && tab != OhTab.NEARBY) { tab = OhTab.NEARBY }

            val searchC = portrait && searchOpt == 2
            val extra = if (searchC) 1 else 0
            val cs = clusterSize(kind, extra)
            val handAlign = if (leftHand) Alignment.BottomStart else Alignment.BottomEnd
            fun handPad(d: Dp) = if (leftHand) Modifier.padding(start = d) else Modifier.padding(end = d)

            // The map: drawn once, first, whatever the tab; only the sheet changes
            MapBlock(Modifier.fillMaxSize(), search = false, locate = false)

            if (!portrait) {
                // Landscape: the sheet on the hand's side, full height; beside the stack, or over the wider clusters
                val beside = true
                Surface(
                    Modifier.align(if (leftHand) Alignment.TopStart else Alignment.TopEnd).then(handPad(if (beside) CORNER_W else 0.dp))
                        .width(PANEL_W).fillMaxHeight(),
                    color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp,
                ) {
                    Column(Modifier.fillMaxSize().padding(bottom = if (beside) 0.dp else cs.height)) {
                        SearchBar(Modifier.padding(start = 16.dp, end = 16.dp, top = 72.dp, bottom = 4.dp))
                        SheetBody(tab, Modifier.weight(1f))
                    }
                }
            } else {
                // Portrait: on the hand's side, attached beside the cluster (owner, 2026-12-01: full width is less
                // reachable); panel width or 50% of the screen; half height to start
                val sheetW = if (halfWidth) maxWidth * 0.5f else PANEL_W
                Surface(
                    Modifier.align(handAlign).then(handPad(cs.width)).width(sheetW).height(with(density) { sheetH.value.toDp() }),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column {
                        // The handle: drag; let go and it settles at stowed, half or 90%. A tap brings a stowed sheet back
                        Box(
                            Modifier.fillMaxWidth().height(PEEK).pointerInput(halfPx, fullPx) {
                                detectVerticalDragGestures(
                                    onDragEnd = { val v = sheetH.value; snapTo(listOf(peekPx, halfPx, fullPx).minBy { abs(it - v) }) },
                                ) { _, dy -> scope.launch { sheetH.snapTo((sheetH.value - dy).coerceIn(peekPx, fullPx)) } }
                            }.clickable { if (stowed) snapTo(halfPx) },
                            contentAlignment = Alignment.Center,
                        ) { Box(Modifier.size(40.dp, 5.dp).background(MaterialTheme.colorScheme.outline, RoundedCornerShape(3.dp))) }
                        if (!stowed) Column(Modifier.fillMaxSize()) {
                            when {
                                searchOpt == 0 -> SearchBar(Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                                searchC && searching -> Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    SearchBar(Modifier.weight(1f))
                                    IconButton(onClick = { searching = false }) { Icon(Icons.Filled.Close, "Close search") }
                                }
                            }
                            SheetBody(tab, Modifier.weight(1f))
                        }
                    }
                }
                // B: the search bar rides just above the sheet's top edge
                if (searchOpt == 1) SearchBar(
                    Modifier.align(handAlign).then(handPad(cs.width)).width(sheetW)
                        .padding(bottom = with(density) { sheetH.value.toDp() } + 8.dp).padding(horizontal = 8.dp),
                )
            }

            // The cluster, last so it sits over the sheet's corner
            fun go(t: OhTab) { tab = t; if (t != OhTab.NEARBY) searching = false; atLeastHalf() }
            val nearby = OhItem(Icons.Filled.LocationOn, "Nearby", tab == OhTab.NEARBY) { go(OhTab.NEARBY) }
            val book = OhItem(Icons.AutoMirrored.Filled.List, "My book", tab == OhTab.BOOK) { go(OhTab.BOOK) }
            val settings = OhItem(Icons.Filled.Settings, "Settings", tab == OhTab.SETTINGS) { go(OhTab.SETTINGS) }
            val locate = OhItem(Icons.Filled.MyLocation, "My location", false) {}
            val search = if (searchC) OhItem(Icons.Filled.Search, "Search", searching) { tab = OhTab.NEARBY; searching = true; atLeastHalf() } else null
            val add = OhItem(Icons.Filled.Add, "Scan or add", false) {}
            Box(Modifier.align(handAlign)) {
                when (kind) {
                    0 -> StackCluster(listOfNotNull(search, book, locate, nearby, settings), add)
                    1 -> LCluster(leftHand, up = listOf(settings, book), along = listOfNotNull(nearby, locate, search), add = add)
                    2 -> BlockCluster(leftHand, nearby, book, settings, listOfNotNull(locate, search), add)
                    else -> ArcCluster(leftHand, listOfNotNull(book, settings, search, locate, nearby), add)
                }
            }

            // Mockup switches only
            Column(
                Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(24.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SingleChoiceSegmentedButtonRow {
                        listOf("1", "2", "3", "4").forEachIndexed { i, l ->
                            SegmentedButton(selected = kind == i, onClick = { kind = i }, shape = SegmentedButtonDefaults.itemShape(i, 4)) { Text(l) }
                        }
                    }
                    SingleChoiceSegmentedButtonRow {
                        listOf(true to "Left", false to "Right").forEachIndexed { i, (v, l) ->
                            SegmentedButton(selected = leftHand == v, onClick = { leftHand = v }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(l) }
                        }
                    }
                    if (portrait) SingleChoiceSegmentedButtonRow {
                        listOf(false to "Panel", true to "50%").forEachIndexed { i, (v, l) ->
                            SegmentedButton(selected = halfWidth == v, onClick = { halfWidth = v }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(l) }
                        }
                    }
                    if (portrait) SingleChoiceSegmentedButtonRow {
                        listOf("A", "B", "C").forEachIndexed { i, l ->
                            SegmentedButton(selected = searchOpt == i, onClick = { searchOpt = i; searching = false }, shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(l) }
                        }
                    }
                }
                Text("Mockup only", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** 1: one tall island: + at the top, Settings at the bottom (owner, 2026-12-01). */
@Composable
private fun StackCluster(items: List<OhItem>, add: OhItem) {
    CornerPad(Modifier) {
        Box(Modifier.padding(bottom = 10.dp)) { FloatingActionButton(onClick = add.onClick) { Icon(add.icon, add.label) } }
        items.forEach { CornerItem(it.icon, it.label, it.selected, it.onClick) }
    }
}

/** 2: an L wrapping the corner on one backing: [up] climbs the hand's edge, [along] runs along the bottom, + in the corner. */
@Composable
private fun LCluster(leftHand: Boolean, up: List<OhItem>, along: List<OhItem>, add: OhItem) {
    val w = ARM + 80.dp * along.size + 8.dp
    val h = ARM + 10.dp + 70.dp * up.size
    val density = LocalDensity.current
    val armPx = with(density) { ARM.toPx() }
    val rPx = with(density) { 28.dp.toPx() }
    val shape = GenericShape { size, _ ->
        // The union of the upright arm and the bottom arm
        val upright = androidx.compose.ui.graphics.Path().apply {
            addRoundRect(androidx.compose.ui.geometry.RoundRect(
                if (leftHand) Rect(0f, 0f, armPx, size.height) else Rect(size.width - armPx, 0f, size.width, size.height),
                androidx.compose.ui.geometry.CornerRadius(rPx),
            ))
        }
        val bottom = androidx.compose.ui.graphics.Path().apply {
            addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(0f, size.height - armPx, size.width, size.height), androidx.compose.ui.geometry.CornerRadius(rPx)))
        }
        op(upright, bottom, androidx.compose.ui.graphics.PathOperation.Union)
    }
    Surface(Modifier.padding(8.dp).size(w, h), shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 6.dp) {
        Box(Modifier.fillMaxSize()) {
            val edge = if (leftHand) Alignment.TopStart else Alignment.TopEnd
            Column(Modifier.align(edge).width(ARM).padding(top = 0.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                up.forEach { CornerItem(it.icon, it.label, it.selected, it.onClick) }
            }
            Box(Modifier.align(if (leftHand) Alignment.BottomStart else Alignment.BottomEnd).size(ARM), contentAlignment = Alignment.Center) {
                FloatingActionButton(onClick = add.onClick) { Icon(add.icon, add.label) }
            }
            // The bottom arm, outward from the corner
            Row(
                Modifier.align(if (leftHand) Alignment.BottomStart else Alignment.BottomEnd).then(if (leftHand) Modifier.padding(start = ARM) else Modifier.padding(end = ARM)).height(ARM),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (if (leftHand) along else along.reversed()).forEach { OhTile(it, Modifier.size(72.dp, 72.dp)) }
            }
        }
    }
}

/** 3: a 2x2 block, + the biggest cell in the corner; the extras (My location, Search) on a small island above it. */
@Composable
private fun BlockCluster(leftHand: Boolean, nearby: OhItem, book: OhItem, settings: OhItem, extras: List<OhItem>, add: OhItem) {
    val big = 96.dp; val small = 76.dp
    Column(Modifier.padding(8.dp), horizontalAlignment = if (leftHand) Alignment.Start else Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 6.dp) {
            Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                extras.forEach { OhTile(it, Modifier.size(72.dp, 64.dp)) }
            }
        }
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 6.dp) {
            Column(Modifier.padding(8.dp)) {
                // Top row: My book on the hand's edge, Settings inward. Bottom row: + in the corner, Nearby inward
                Row {
                    val edgeCell = @Composable { OhTile(book, Modifier.size(big, small)) }
                    val innerCell = @Composable { OhTile(settings, Modifier.size(small, small)) }
                    if (leftHand) { edgeCell(); innerCell() } else { innerCell(); edgeCell() }
                }
                Row {
                    val corner = @Composable {
                        Box(Modifier.size(big), contentAlignment = Alignment.Center) {
                            Surface(onClick = add.onClick, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer, shadowElevation = 2.dp, modifier = Modifier.size(80.dp)) {
                                Box(contentAlignment = Alignment.Center) { Icon(add.icon, add.label, Modifier.size(36.dp)) }
                            }
                        }
                    }
                    val inner = @Composable { OhTile(nearby, Modifier.size(small, big)) }
                    if (leftHand) { corner(); inner() } else { inner(); corner() }
                }
            }
        }
    }
}

/** 4: + at the corner, the rest on a quarter circle around it, on a quarter-disc backing. */
@Composable
private fun ArcCluster(leftHand: Boolean, items: List<OhItem>, add: OhItem) {
    val side = arcSide(if (items.size > 4) 1 else 0)
    val r = if (items.size > 4) ARC_R_5 else ARC_R_4
    val pivot = 44.dp   // the + button's centre, from both edges of the corner
    val shape = GenericShape { size, _ ->
        if (leftHand) {
            moveTo(0f, size.height); lineTo(0f, 0f)
            arcTo(Rect(-size.width, 0f, size.width, size.height * 2), 270f, 90f, false)
        } else {
            moveTo(size.width, size.height); lineTo(size.width, 0f)
            arcTo(Rect(0f, 0f, size.width * 2, size.height * 2), 270f, -90f, false)
        }
        close()
    }
    Surface(Modifier.padding(8.dp).size(side), shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 6.dp) {
        Box(Modifier.fillMaxSize()) {
            items.forEachIndexed { i, item ->
                // 0 = straight up the hand's edge, 90 = straight along the bottom
                val a = (PI / 2) * i / (items.size - 1)
                val dx = pivot + r * sin(a).toFloat()
                val dy = pivot + r * cos(a).toFloat()
                val x = if (leftHand) dx - 34.dp else side - dx - 34.dp
                OhTile(item, Modifier.offset(x, side - dy - 34.dp).size(68.dp), round = true)
            }
            val px = if (leftHand) pivot - 36.dp else side - pivot - 36.dp
            Surface(
                onClick = add.onClick, shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, shadowElevation = 2.dp,
                modifier = Modifier.offset(px, side - pivot - 36.dp).size(72.dp),
            ) { Box(contentAlignment = Alignment.Center) { Icon(add.icon, add.label, Modifier.size(32.dp)) } }
        }
    }
}

/** A cluster cell: icon over its label; the tap highlight is a rounded square (owner, 2026-12-01). */
@Composable
private fun OhTile(it: OhItem, modifier: Modifier, round: Boolean = false) {
    Column(
        modifier.clip(if (round) CircleShape else RoundedCornerShape(16.dp))
            .background(if (it.selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .clickable(onClick = it.onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(it.icon, null)
        Text(
            it.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, textAlign = TextAlign.Center,
            color = if (it.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val OH_BOOK = listOf("Manhole cards · 24/222", "Station stamps · 26/316", "Ekitags · 29/39", "Goshuin · 8", "Dam cards · 1/46", "Roadside stations · 1/64", "Museum stamps · 7", "Places · 1")
private val OH_SETTINGS = listOf("Appearance", "Alerts", "Notifications", "Backup and data", "Catalogue", "Help and about")

/** The sheet under its search: the title, then Nearby's tiles or a stub list for My book and Settings. */
@Composable
private fun SheetBody(tab: OhTab, modifier: Modifier) {
    Column(modifier) {
        Text(tab.title, Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp), style = MaterialTheme.typography.titleLarge)
        if (tab == OhTab.NEARBY) {
            LazyVerticalGrid(GridCells.Adaptive(112.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(PLACES) { p -> Tile(p) }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(if (tab == OhTab.BOOK) OH_BOOK else OH_SETTINGS) { r ->
                    Text(r, Modifier.fillMaxWidth().clickable {}.padding(horizontal = 20.dp, vertical = 16.dp), style = MaterialTheme.typography.bodyLarge)
                    HorizontalDivider()
                }
            }
        }
    }
}
