package io.github.thisisartman.collectibles.mockup

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * #306 / #287 (owner, 2026-12-01: tall phones such as an Ultra or a Flip get no one-handed mode; "the search bar moves
 * to the bottom, and the sheet opens at 50% and can be stowed"). A ~412 x 915 dp phone frame: today's Nearby and
 * bottom bar (Nearby, the gold +, My book), with the search bar at the bottom, two ways:
 *  A  in the sheet's header, under the handle
 *  B  a bar just above the sheet's top edge, riding it as it moves
 * The sheet opens at half the space above the bar; drag its handle up to 90% or down to stow it to the handle. Tap a
 * stowed handle, or Nearby, to bring it back to half.
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page tall-phone
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TallPhonePage() {
    var opt by rememberSaveable { mutableIntStateOf(0) }
    var book by rememberSaveable { mutableStateOf(false) }
    var nearbyTick by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceDim) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val frameH: Dp = minOf(maxHeight - 120.dp, 915.dp)
            Box(
                Modifier.align(Alignment.Center).padding(top = 72.dp).width(minOf(412.dp, maxWidth - 32.dp)).height(frameH)
                    .clip(RoundedCornerShape(32.dp)).border(BorderStroke(6.dp, Color(0xFF202020)), RoundedCornerShape(32.dp))
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.fillMaxSize()) {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                        val areaH = maxHeight
                        val density = LocalDensity.current
                        val peekPx = with(density) { PEEK.toPx() }
                        val halfPx = with(density) { (areaH * 0.5f).toPx() }
                        val fullPx = with(density) { (areaH * 0.9f).toPx() }
                        val sheetH = remember(halfPx) { Animatable(halfPx) }
                        fun snapTo(t: Float) = scope.launch { sheetH.animateTo(t, spring(stiffness = 500f)) }
                        val stowed = sheetH.value <= peekPx + 1f
                        BackHandler(enabled = book) { book = false }

                        if (book) TallBookStub(Modifier.fillMaxSize())
                        else {
                            MapBlock(Modifier.fillMaxSize(), search = false, locate = false)
                            // My location rides above the sheet, at the right, as today
                            val sheetDp = with(density) { sheetH.value.toDp() }
                            Surface(
                                Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = sheetDp + if (opt == 1) 80.dp else 16.dp).size(56.dp),
                                shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer, shadowElevation = 2.dp,
                            ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.MyLocation, "My location") } }
                            Surface(
                                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(sheetDp),
                                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), shadowElevation = 8.dp,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Column {
                                    // The handle: drag; let go and it settles at stowed, half or 90%
                                    Box(
                                        Modifier.fillMaxWidth().height(PEEK).pointerInput(halfPx, fullPx) {
                                            detectVerticalDragGestures(
                                                onDragEnd = { val v = sheetH.value; snapTo(listOf(peekPx, halfPx, fullPx).minBy { abs(it - v) }) },
                                            ) { _, dy -> scope.launch { sheetH.snapTo((sheetH.value - dy).coerceIn(peekPx, fullPx)) } }
                                        }.clickable { if (stowed) snapTo(halfPx) },
                                        contentAlignment = Alignment.Center,
                                    ) { Box(Modifier.size(40.dp, 5.dp).background(MaterialTheme.colorScheme.outline, RoundedCornerShape(3.dp))) }
                                    if (!stowed) {
                                        if (opt == 0) SearchBar(Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                                        ListPane(Modifier.fillMaxSize(), search = false)
                                    }
                                }
                            }
                            // B: the search bar rides just above the sheet's top edge
                            if (opt == 1) SearchBar(Modifier.align(Alignment.BottomCenter).padding(bottom = sheetDp + 8.dp).padding(horizontal = 16.dp))
                        }

                        // Nearby again, on Nearby, brings a stowed sheet back to half
                        LaunchedEffect(nearbyTick) { if (nearbyTick > 0 && sheetH.value <= peekPx + 1f) snapTo(halfPx) }
                    }
                    // Today's bottom bar, unchanged: Nearby, the gold +, My book
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer, windowInsets = WindowInsets(0, 0, 0, 0)) {
                        NavigationBarItem(selected = !book, onClick = { if (book) book = false else nearbyTick++ }, icon = { Icon(Icons.Filled.Place, null) }, label = { Text("Nearby") })
                        Box(Modifier.weight(1f).align(Alignment.CenterVertically), contentAlignment = Alignment.Center) {
                            Box(
                                Modifier.size(56.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(MaterialTheme.colorScheme.primary).clickable {},
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Filled.Add, "Log a find", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp)) }
                        }
                        NavigationBarItem(selected = book, onClick = { book = true }, icon = { Icon(Icons.AutoMirrored.Filled.List, null) }, label = { Text("My book") })
                    }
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
                        listOf("A", "B").forEachIndexed { i, l ->
                            SegmentedButton(selected = opt == i, onClick = { opt = i }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(l) }
                        }
                    }
                }
                Text("Mockup only", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private val TALL_BOOK = listOf("Manhole cards · 24/222", "Station stamps · 26/316", "Ekitags · 29/39", "Goshuin · 8", "Dam cards · 1/46", "Roadside stations · 1/64", "Museum stamps · 7")

@Composable
private fun TallBookStub(modifier: Modifier) {
    Column(modifier) {
        Text("My book", Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp), style = MaterialTheme.typography.headlineMedium)
        LazyColumn(Modifier.fillMaxSize()) {
            items(TALL_BOOK) { r ->
                Text(r, Modifier.fillMaxWidth().clickable {}.padding(horizontal = 20.dp, vertical = 16.dp), style = MaterialTheme.typography.bodyLarge)
                HorizontalDivider()
            }
        }
    }
}
