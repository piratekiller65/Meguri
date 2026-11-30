package io.github.thisisartman.collectibles.mockup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * #151, round 7 (owner, 2026-11-30): "What's new" on a tablet. It opens two ways: by itself after an update, and from
 * Settings > Help and about > What's new.
 *  A  the dialog as today, up to 560 dp wide, over the map
 *  B  in the Nearby sheet, like a place: back arrow, version chips to read older releases, the map stays visible
 *  C  a Settings page: versions on the left, the chosen version's notes on the right (portrait: list, then notes)
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page tablet-whatsnew
 */
private class Release(val version: String, val date: String, val story: String, val highlights: List<String>)

private val RELEASES = listOf(
    Release("0.8.0", "Unreleased", "Meguri on a tablet: the buttons move to the corners, where your thumbs are, and Nearby's list sits beside them.",
        listOf("Corner buttons on tablets, like a game controller", "Nearby's list stows down to its handle", "Settings › Appearance › Handedness", "Settings rows read like Android's own: Light, Meguri, English")),
    Release("0.7.4", "29 Nov", "Tap My book, tap it again, and Meguri just left. The map now lets go of the old pins quietly and draws the new ones.",
        listOf("An extra tap on My book no longer crashes Meguri")),
    Release("0.7.3", "29 Nov", "Nearby said there were 336 station stamps near me. That's not nearby, that's half the prefecture.",
        listOf("Hold a tile and slide to collect", "Nearby shows the nearest few in each section", "Stamps and Cards are proper tabs", "Tile size is − and +", "A quick tour for first-timers")),
    Release("0.7.2", "27 Nov", "Notebook stamps, read off the page.", listOf("Scan a stamp notebook page", "Suggestions to photograph a place")),
    Release("0.7.1", "26 Nov", "Places and Collectibles.", listOf("Nearby: Places and Collectibles views", "Every find keeps the date it was added")),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabletWhatsNewPage() {
    var opt by rememberSaveable { mutableIntStateOf(1) }
    var open by rememberSaveable { mutableStateOf(true) }
    var picked by rememberSaveable { mutableIntStateOf(0) }
    var showList by rememberSaveable { mutableStateOf(true) }   // C portrait: list first
    Surface(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val portrait = maxWidth < maxHeight
            val fullH = maxHeight
            when (opt) {
                // A and B sit over Nearby
                0, 1 -> {
                    MapBlock(Modifier.fillMaxSize(), search = false, locate = false)
                    Islands(onNearby = { open = true })
                    if (opt == 0 && open) {
                        BackHandler { open = false }
                        Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable { open = false }, contentAlignment = Alignment.Center) {
                            Surface(Modifier.widthIn(max = 560.dp).fillMaxWidth(0.9f).heightIn(max = fullH * 0.8f).clickable(enabled = false) {}, shape = RoundedCornerShape(28.dp), tonalElevation = 6.dp) {
                                Column(Modifier.padding(24.dp)) {
                                    Icon(Icons.Filled.NewReleases, null, Modifier.align(Alignment.CenterHorizontally), tint = MaterialTheme.colorScheme.primary)
                                    Text("What's new", Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp), style = MaterialTheme.typography.headlineSmall)
                                    Notes(RELEASES[0], Modifier.weight(1f, fill = false).padding(top = 12.dp))
                                    TextButton(onClick = { open = false }, Modifier.align(Alignment.End)) { Text("Close") }
                                }
                            }
                        }
                    }
                    if (opt == 1 && open) {
                        BackHandler { open = false }
                        val m = if (portrait) Modifier.align(Alignment.BottomCenter).padding(horizontal = CORNER_W).fillMaxWidth().heightIn(max = fullH * 0.9f).wrapContentHeight(Alignment.Bottom)
                        else Modifier.align(Alignment.BottomEnd).padding(end = CORNER_W, top = 72.dp).width(PANEL_W).fillMaxHeight()
                        Surface(m, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), tonalElevation = 2.dp, shadowElevation = 8.dp) {
                            Column {
                                Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                                    Box(Modifier.size(32.dp, 4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(2.dp)))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { open = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                                    Text("What's new", style = MaterialTheme.typography.titleLarge)
                                }
                                LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(RELEASES.size) { i -> FilterChip(selected = picked == i, onClick = { picked = i }, label = { Text(RELEASES[i].version) }) }
                                }
                                Notes(RELEASES[picked], Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
                            }
                        }
                    }
                }
                // C: a Settings page, list beside detail
                else -> Column(Modifier.fillMaxSize().padding(top = 56.dp)) {
                    if (portrait && !showList) BackHandler { showList = true }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (portrait && !showList) showList = true }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                        Text("What's new", style = MaterialTheme.typography.titleLarge)
                    }
                    val list = @Composable { m: Modifier ->
                        LazyColumn(m) {
                            items(RELEASES.size) { i ->
                                val r = RELEASES[i]
                                ListItem(
                                    headlineContent = { Text(r.version, fontWeight = if (picked == i) FontWeight.Bold else FontWeight.Normal) },
                                    supportingContent = { Text(r.date) },
                                    colors = ListItemDefaults.colors(containerColor = if (picked == i && !portrait) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent),
                                    modifier = Modifier.clickable { picked = i; showList = false },
                                )
                            }
                        }
                    }
                    if (!portrait) Row(Modifier.fillMaxSize()) {
                        list(Modifier.width(320.dp).fillMaxHeight())
                        Surface(Modifier.weight(1f).fillMaxHeight().padding(start = 8.dp, end = 16.dp, bottom = 16.dp), shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                            Notes(RELEASES[picked], Modifier.padding(24.dp), big = true)
                        }
                    } else if (showList) list(Modifier.fillMaxSize()) else Notes(RELEASES[picked], Modifier.padding(24.dp), big = true)
                }
            }
            // Mockup switch only
            Surface(Modifier.align(Alignment.TopCenter).padding(top = 8.dp), color = Color.Transparent) {
                SingleChoiceSegmentedButtonRow {
                    listOf("A", "B", "C").forEachIndexed { i, l -> SegmentedButton(selected = opt == i, onClick = { opt = i; open = true; showList = true }, shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(l) } }
                }
            }
        }
    }
}

@Composable
private fun Islands(onNearby: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        CornerPad(Modifier.align(Alignment.BottomStart)) {
            CornerItem(Icons.Filled.Add, "Add", false) {}
            CornerItem(Icons.Filled.LocationOn, "Nearby", true, onNearby)
        }
        CornerPad(Modifier.align(Alignment.BottomEnd)) {
            CornerItem(Icons.Filled.Settings, "Settings", false) {}
            CornerItem(Icons.AutoMirrored.Filled.List, "My book", false) {}
        }
    }
}

@Composable
private fun Notes(r: Release, modifier: Modifier, big: Boolean = false) {
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) { Text(r.version, Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) }
            Spacer(Modifier.width(10.dp)); Text(r.date, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(r.story, style = if (big) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium)
        HorizontalDivider()
        Text("Highlights", style = MaterialTheme.typography.titleSmall)
        r.highlights.forEach { Row { Text("•  "); Text(it, style = MaterialTheme.typography.bodyMedium) } }
    }
}
