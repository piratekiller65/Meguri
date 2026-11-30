package io.github.thisisartman.collectibles.mockup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * #151, first decision: Nearby on a wide window. A, B and C share the navigation rail (decided 2026-11-24) and differ
 * only in where the list goes. Placeholders on purpose: the question is the arrangement, not the map or the tiles.
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page tablet-nearby
 */
internal data class MockPlace(val name: String, val km: String, val ring: Color, val done: Boolean)

internal val PLACES = listOf(
    MockPlace("Urasa", "3.2 km", Color(0xFFC8243B), true),
    MockPlace("Hakkaisan Ropeway", "4.7 km", Color(0xFFA62A6E), true),
    MockPlace("Itsukamachi", "4.8 km", Color(0xFFC8243B), true),
    MockPlace("Yairo", "5.1 km", Color(0xFFC8243B), true),
    MockPlace("Koide", "9.5 km", Color(0xFFC8243B), false),
    MockPlace("Echigo-Horinouchi", "10 km", Color(0xFFC8243B), false),
    MockPlace("Muikamachi", "11 km", Color(0xFF00806A), false),
    MockPlace("Michi-no-Eki Minamiuonuma", "12 km", Color(0xFFC0601A), false),
    MockPlace("Saguri River Dam", "14 km", Color(0xFF5B6770), false),
    MockPlace("Ojiya", "18 km", Color(0xFFC8243B), false),
    MockPlace("Echigo-Yuzawa", "27 km", Color(0xFFC8243B), false),
    MockPlace("Tokamachi", "31 km", Color(0xFFC8243B), false),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabletNearbyPage() {
    var option by rememberSaveable { mutableStateOf(0) }
    // In a Surface, so text takes the theme's colour in dark mode too
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { Row(Modifier.fillMaxSize()) {
        NavigationRail(header = {
            FloatingActionButton(onClick = {}, Modifier.padding(top = 8.dp)) { Icon(Icons.Filled.Add, contentDescription = "Scan or add") }
        }) {
            Spacer(Modifier.height(12.dp))
            NavigationRailItem(selected = true, onClick = {}, icon = { Icon(Icons.Filled.LocationOn, null) }, label = { Text("Nearby") })
            NavigationRailItem(selected = false, onClick = {}, icon = { Icon(Icons.AutoMirrored.Filled.List, null) }, label = { Text("My book") })
        }
        Box(Modifier.weight(1f).fillMaxHeight()) {
            when (option) {
                // A: the map fills the window; the list is a fixed pane on the right
                0 -> Row(Modifier.fillMaxSize()) {
                    MapBlock(Modifier.weight(1f).fillMaxHeight(), search = false)
                    VerticalDivider()
                    ListPane(Modifier.width(400.dp).fillMaxHeight(), search = true)
                }
                // B: the list is a pane on the left, beside the rail; the map fills the rest
                1 -> Row(Modifier.fillMaxSize()) {
                    ListPane(Modifier.width(400.dp).fillMaxHeight(), search = true)
                    VerticalDivider()
                    MapBlock(Modifier.weight(1f).fillMaxHeight(), search = false)
                }
                // C: the phone's sheet, floating over the full map at the bottom left
                else -> Box(Modifier.fillMaxSize()) {
                    MapBlock(Modifier.fillMaxSize(), search = true)
                    Surface(
                        Modifier.align(Alignment.BottomStart).padding(start = 16.dp).width(420.dp).fillMaxHeight(0.62f),
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), shadowElevation = 8.dp,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column {
                            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Box(Modifier.size(32.dp, 4.dp).background(MaterialTheme.colorScheme.outline, RoundedCornerShape(2.dp)))
                            }
                            ListPane(Modifier.fillMaxSize(), search = false)
                        }
                    }
                }
            }
            // The switch for the mockup only: A, B, C
            SingleChoiceSegmentedButtonRow(Modifier.align(Alignment.TopCenter).padding(top = 12.dp)) {
                listOf("A", "B", "C").forEachIndexed { i, label ->
                    SegmentedButton(selected = option == i, onClick = { option = i }, shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(label) }
                }
            }
        }
    } }
}

@Composable
internal fun SearchBar(modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 2.dp) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, null)
            Text("Search stamps and cards", Modifier.padding(start = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The map, as a plain block with a few pins and the location button. */
@Composable
internal fun MapBlock(modifier: Modifier, search: Boolean, locate: Boolean = true) {
    BoxWithConstraints(modifier.background(Color(0xFFE8E4DA))) {
        val w = maxWidth; val h = maxHeight
        listOf(0.25f to 0.30f, 0.45f to 0.55f, 0.62f to 0.35f, 0.35f to 0.70f, 0.75f to 0.62f, 0.55f to 0.20f).forEachIndexed { i, (x, y) ->
            Box(
                Modifier.offset(w * x, h * y).size(44.dp).background(Color.White, CircleShape)
                    .border(BorderStroke(4.dp, if (i % 3 == 0) Color(0xFFA62A6E) else Color(0xFFC8243B)), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Train, null, Modifier.size(22.dp), tint = Color(0xFF8A8A8A)) }
        }
        Box(Modifier.offset(w * 0.5f, h * 0.48f).size(16.dp).background(Color(0xFF2F6FE0), CircleShape).border(3.dp, Color.White, CircleShape))
        if (search) SearchBar(Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 72.dp).width(420.dp))
        if (locate) Surface(Modifier.align(Alignment.BottomEnd).padding(16.dp).size(56.dp), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.MyLocation, "My location") }
        }
        Text("Map", Modifier.align(Alignment.Center), color = Color(0x55000000), style = MaterialTheme.typography.displaySmall)
    }
}

/** The list: search (in A and B), the Places / Collectibles switch, sort and help, then the tiles. */
@Composable
internal fun ListPane(modifier: Modifier, search: Boolean, searchTop: androidx.compose.ui.unit.Dp = 72.dp, onTap: ((MockPlace) -> Unit)? = null) {
    Column(modifier.background(MaterialTheme.colorScheme.surface)) {
        if (search) SearchBar(Modifier.padding(start = 16.dp, end = 16.dp, top = searchTop, bottom = 8.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row {
                    Box(Modifier.size(56.dp, 40.dp).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) { Icon(Icons.Filled.LocationOn, "Places") }
                    Box(Modifier.size(56.dp, 40.dp), contentAlignment = Alignment.Center) { Icon(Icons.Filled.GridView, "Collectibles") }
                }
            }
            Text("Places", Modifier.padding(start = 12.dp).weight(1f), style = MaterialTheme.typography.titleMedium)
            Icon(Icons.AutoMirrored.Filled.Sort, "Sort", Modifier.padding(12.dp))
            Icon(Icons.AutoMirrored.Filled.HelpOutline, "Help", Modifier.padding(12.dp))
        }
        LazyVerticalGrid(GridCells.Adaptive(112.dp), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(PLACES) { p -> Tile(p, onTap) }
        }
    }
}

@Composable
internal fun Tile(p: MockPlace, onTap: ((MockPlace) -> Unit)? = null) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()
        .then(if (onTap != null) Modifier.clickable { onTap(p) } else Modifier)) {
        Box(
            Modifier.size(76.dp).border(BorderStroke(5.dp, p.ring), CircleShape).padding(8.dp).background(Color(0xFFEFE6D6), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Train, null, Modifier.size(30.dp), tint = p.ring) }
        Text(p.name, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(p.km, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
