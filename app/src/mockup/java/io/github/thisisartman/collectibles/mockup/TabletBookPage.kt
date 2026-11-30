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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * #151, round 4 (owner, 2026-11-30): My book and Settings on the decided layout (corner islands; places open in the
 * same sheet). My book: A map + sheet, B dashboard, C collections beside the chosen one, D the phone page wider.
 * Settings: A in the sheet over the map, B sections beside the chosen one (Android Settings on tablets), C one wide page.
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page tablet-book
 */
private data class MockCollection(val name: String, val got: Int, val of: Int?, val sub: String, val ring: Color)

private val COLLECTIONS = listOf(
    MockCollection("Manhole cards", 24, 222, "3 prefectures", Color(0xFF3F6FB5)),
    MockCollection("Station stamps", 26, 316, "24 lines", Color(0xFFC8243B)),
    MockCollection("Ekitags", 29, 39, "2 prefectures", Color(0xFF00806A)),
    MockCollection("Goshuin", 8, null, "3 prefectures", Color(0xFF8E44AD)),
    MockCollection("Dam cards", 1, 46, "3 prefectures", Color(0xFF5B6770)),
    MockCollection("Roadside stations", 1, 64, "3 prefectures", Color(0xFFC0601A)),
    MockCollection("Museum stamps", 7, null, "1 prefecture", Color(0xFFA62A6E)),
)
private val PREFS = listOf(Triple("Niigata", 15, 48), Triple("Tokyo", 9, 101), Triple("Saitama", 0, 73))
private val SETTINGS = listOf(
    "Appearance" to "Light · Meguri · English", "Alerts" to "Off · 500 m · 7 categories", "Notifications" to "All on",
    "Backup and data" to "Weekly backup on", "Catalogue" to "Saitama, Niigata, Tokyo, Gunma", "Help and about" to "Version 0.8.0",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabletBookPage() {
    // "Picked" (owner, 2026-11-30) is the default: landscape = list beside detail in a full-height sheet, portrait = A
    var bookOpt by rememberSaveable { mutableStateOf(4) }
    var setOpt by rememberSaveable { mutableStateOf(3) }
    var leftHand by rememberSaveable { mutableStateOf(true) }
    var tab by rememberSaveable { mutableStateOf("book") }
    var collection by rememberSaveable { mutableStateOf<String?>(null) }
    var section by rememberSaveable { mutableStateOf<String?>(null) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val portrait = maxWidth < maxHeight
            val sideAlign = if (leftHand) Alignment.BottomStart else Alignment.BottomEnd
            val sidePad = if (leftHand) Modifier.padding(start = CORNER_W) else Modifier.padding(end = CORNER_W)
            val sheetPlace = if (portrait) Modifier.align(Alignment.BottomCenter).padding(horizontal = CORNER_W).fillMaxWidth()
            else Modifier.align(sideAlign).then(sidePad).width(PANEL_W)
            // Side by side: the list and the chosen one are both on screen, so Back doesn't step out of the chosen one
            val bookSide = bookOpt == 2 || (bookOpt == 4 && !portrait)
            val setSide = setOpt == 1 || (setOpt == 3 && !portrait)
            // Back: out of a collection or a section first, then Settings to My book
            androidx.activity.compose.BackHandler(enabled = tab == "book" && collection != null && !bookSide) { collection = null }
            androidx.activity.compose.BackHandler(enabled = tab == "settings" && section != null && !setSide) { section = null }
            androidx.activity.compose.BackHandler(enabled = tab == "settings" && (section == null || setSide)) { tab = "book"; section = null }
            @Composable
            fun InSheet(content: @Composable () -> Unit) {
                MapBlock(Modifier.fillMaxSize(), search = false, locate = false)
                // Portrait: only as tall as what's in it, so things stay near the bottom (owner, 2026-11-30)
                val sized = if (portrait) sheetPlace.heightIn(max = maxHeight * 0.9f).wrapContentHeight(Alignment.Bottom) else sheetPlace.fillMaxHeight(0.9f)
                Surface(
                    sized, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column {
                        Box(Modifier.fillMaxWidth().height(PEEK), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(40.dp, 5.dp).background(MaterialTheme.colorScheme.outline, RoundedCornerShape(3.dp)))
                        }
                        content()
                    }
                }
            }
            // The area between the islands, for full pages
            val page = Modifier.fillMaxSize().padding(start = CORNER_W, end = CORNER_W, top = 64.dp)
            // Picked, landscape: the sheet goes all the way to the top, list on the left, the chosen one on the right
            @Composable
            fun FullSheet(list: @Composable () -> Unit, detail: @Composable () -> Unit) {
                MapBlock(Modifier.fillMaxSize(), search = false, locate = false)
                Surface(
                    Modifier.align(Alignment.BottomCenter).padding(start = CORNER_W, end = CORNER_W, top = 64.dp).fillMaxSize(),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column {
                        Box(Modifier.fillMaxWidth().height(PEEK), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(40.dp, 5.dp).background(MaterialTheme.colorScheme.outline, RoundedCornerShape(3.dp)))
                        }
                        Row(Modifier.fillMaxSize()) {
                            Box(Modifier.width(PANEL_W).fillMaxHeight()) { list() }
                            VerticalDivider()
                            Box(Modifier.weight(1f).fillMaxHeight()) { detail() }
                        }
                    }
                }
            }

            if (tab == "book") {
                val c = collection
                when (bookOpt) {
                    // A: map of where you collected, My book in the sheet; a collection opens in the same sheet
                    0 -> InSheet {
                        if (c == null) BookHome(Modifier.fillMaxSize(), cols = 2) { collection = it }
                        else CollectionDetail(c, Modifier.fillMaxSize(), onBack = { collection = null })
                    }
                    // B: dashboard: totals, then the map and the collections side by side
                    1 -> if (c == null) Column(page) {
                        Totals()
                        Row(Modifier.fillMaxSize().padding(top = 12.dp)) {
                            MapBlock(Modifier.weight(1f).fillMaxHeight().padding(16.dp), search = false, locate = false)
                            Box(Modifier.weight(1f)) { CollectionsGrid(cols = 2) { collection = it } }
                        }
                    } else CollectionDetail(c, page, onBack = { collection = null })
                    // C: collections on the hand's side, the chosen one beside them
                    2 -> Row(page) {
                        val list = @Composable { Box(Modifier.width(PANEL_W).fillMaxHeight()) { BookHome(Modifier.fillMaxSize(), cols = 2, selected = c ?: COLLECTIONS[0].name) { collection = it } } }
                        val detail = @Composable { Box(Modifier.weight(1f).fillMaxHeight()) { CollectionDetail(c ?: COLLECTIONS[0].name, Modifier.fillMaxSize(), onBack = null) } }
                        if (leftHand) { list(); VerticalDivider(); detail() } else { detail(); VerticalDivider(); list() }
                    }
                    // D: the phone page, wider
                    3 -> if (c == null) BookHome(page, cols = 4) { collection = it } else CollectionDetail(c, page, onBack = { collection = null })
                    // Picked: landscape C in a full-height sheet, left to right whatever the hand; portrait A
                    else -> if (portrait) InSheet {
                        if (c == null) BookHome(Modifier, cols = 2) { collection = it }
                        else CollectionDetail(c, Modifier, onBack = { collection = null })
                    } else FullSheet(
                        list = { BookHome(Modifier.fillMaxSize(), cols = 2, selected = c ?: COLLECTIONS[0].name) { collection = it } },
                        detail = { CollectionDetail(c ?: COLLECTIONS[0].name, Modifier.fillMaxSize(), onBack = null) },
                    )
                }
            } else {
                val s = section
                when (setOpt) {
                    0 -> InSheet { if (s == null) SettingsList(Modifier.fillMaxSize()) { section = it } else SettingsDetail(s, Modifier.fillMaxSize(), onBack = { section = null }) }
                    1 -> Row(page) {
                        val list = @Composable { Box(Modifier.width(PANEL_W).fillMaxHeight()) { SettingsList(Modifier.fillMaxSize(), selected = s ?: "Alerts") { section = it } } }
                        val detail = @Composable { Box(Modifier.weight(1f).fillMaxHeight()) { SettingsDetail(s ?: "Alerts", Modifier.fillMaxSize(), onBack = null) } }
                        if (leftHand) { list(); VerticalDivider(); detail() } else { detail(); VerticalDivider(); list() }
                    }
                    2 -> if (s == null) SettingsList(page) { section = it } else SettingsDetail(s, page, onBack = { section = null })
                    // Picked: as My book
                    else -> if (portrait) InSheet {
                        if (s == null) SettingsList(Modifier) { section = it } else SettingsDetail(s, Modifier, onBack = { section = null })
                    } else FullSheet(
                        list = { SettingsList(Modifier.fillMaxSize(), selected = s ?: "Alerts") { section = it } },
                        detail = { SettingsDetail(s ?: "Alerts", Modifier.fillMaxSize(), onBack = null) },
                    )
                }
            }

            CornerPad(Modifier.align(Alignment.BottomStart)) {
                FloatingActionButton(onClick = {}) { Icon(Icons.Filled.Add, "Scan or add") }
                CornerItem(Icons.Filled.LocationOn, "Nearby", false) {}
            }
            CornerPad(Modifier.align(Alignment.BottomEnd)) {
                CornerItem(Icons.Filled.Settings, "Settings", tab == "settings") { tab = "settings"; section = null }
                CornerItem(Icons.AutoMirrored.Filled.List, "My book", tab == "book") { tab = "book"; collection = null }
            }

            // Mockup switches only
            Row(Modifier.align(Alignment.TopCenter).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (tab == "book") {
                    Text("My book")
                    SingleChoiceSegmentedButtonRow {
                        listOf("A", "B", "C", "D", "Picked").forEachIndexed { i, l -> SegmentedButton(selected = bookOpt == i, onClick = { bookOpt = i; collection = null }, shape = SegmentedButtonDefaults.itemShape(i, 5)) { Text(l) } }
                    }
                } else {
                    Text("Settings")
                    SingleChoiceSegmentedButtonRow {
                        listOf("A", "B", "C", "Picked").forEachIndexed { i, l -> SegmentedButton(selected = setOpt == i, onClick = { setOpt = i; section = null }, shape = SegmentedButtonDefaults.itemShape(i, 4)) { Text(l) } }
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

@Composable
private fun Totals() {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf("98" to "finds", "8" to "categories", "8" to "today").forEach { (n, l) ->
            Surface(Modifier.weight(1f), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(n, style = MaterialTheme.typography.headlineSmall); Text(l, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Ring(n: String, color: Color, size: Dp = 72.dp) {
    Box(Modifier.size(size).border(BorderStroke(6.dp, color), CircleShape), contentAlignment = Alignment.Center) { Text(n, style = MaterialTheme.typography.labelLarge) }
}

@Composable
private fun CollectionsGrid(cols: Int, selected: String? = null, onOpen: (String) -> Unit) {
    LazyVerticalGrid(GridCells.Fixed(cols), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(COLLECTIONS) { c ->
            Surface(
                Modifier.clickable { onOpen(c.name) }, shape = RoundedCornerShape(20.dp),
                color = if (c.name == selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Ring(if (c.of != null) "${c.got}/${c.of}" else "${c.got}", c.ring)
                    Text(c.name, Modifier.padding(top = 8.dp)); Text(c.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun BookHome(modifier: Modifier, cols: Int, selected: String? = null, onOpen: (String) -> Unit) {
    Column(modifier) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("My book", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            Text("Collection check", color = MaterialTheme.colorScheme.primary)
            IconButton(onClick = {}) { Icon(Icons.Filled.MoreVert, "More options") }
        }
        Box(Modifier.padding(top = 8.dp)) { Totals() }
        Text("Your collections", Modifier.padding(start = 16.dp, top = 16.dp), style = MaterialTheme.typography.titleMedium)
        CollectionsGrid(cols, selected, onOpen)
    }
}

@Composable
private fun CollectionDetail(name: String, modifier: Modifier, onBack: (() -> Unit)?) {
    val c = COLLECTIONS.first { it.name == name }
    Column(modifier.verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text(name, Modifier.padding(start = if (onBack == null) 16.dp else 0.dp), style = MaterialTheme.typography.headlineSmall)
        }
        MapBlock(Modifier.fillMaxWidth().height(220.dp).padding(horizontal = 16.dp), search = false, locate = false)
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PREFS.forEach { (pref, got, of) ->
                Surface(Modifier.weight(1f), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Ring("$got/$of", c.ring, 64.dp); Text(pref, Modifier.padding(top = 6.dp)) }
                }
            }
        }
        Text("Recently collected", Modifier.padding(start = 16.dp), style = MaterialTheme.typography.titleMedium)
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("Tsubame", "Niigata-shi", "Nagaoka", "Albirex BB").forEach { n ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(64.dp).background(Color(0xFFEFE6D6), CircleShape).border(4.dp, c.ring, CircleShape)); Text(n, style = MaterialTheme.typography.labelSmall) }
            }
        }
    }
}

@Composable
private fun SettingsList(modifier: Modifier, selected: String? = null, onOpen: (String) -> Unit) {
    Column(modifier) {
        Text("Settings", Modifier.padding(16.dp), style = MaterialTheme.typography.headlineSmall)
        LazyColumn {
            items(SETTINGS) { (t, sub) ->
                Column(
                    Modifier.fillMaxWidth().background(if (t == selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                        .clickable { onOpen(t) }.padding(horizontal = 16.dp, vertical = 14.dp),
                ) { Text(t, style = MaterialTheme.typography.titleMedium); Text(sub, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun SettingsDetail(name: String, modifier: Modifier, onBack: (() -> Unit)?) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text(name, Modifier.padding(start = if (onBack == null) 16.dp else 0.dp), style = MaterialTheme.typography.headlineSmall)
        }
        listOf("When to alert" to "Off · Travelling · Always", "Distance" to "200 m · 500 m · 1 km", "Distance by category" to "Station stamps 200 m, manhole cards 1 km",
            "Location updates" to "Low power · High priority", "Quiet hours" to "22:00 to 7:00").forEach { (t, v) ->
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(t, style = MaterialTheme.typography.titleMedium); Text(v, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        }
    }
}
