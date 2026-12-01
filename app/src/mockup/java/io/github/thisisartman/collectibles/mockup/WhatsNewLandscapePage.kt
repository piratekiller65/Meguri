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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * #298 item 5 (owner, 2026-12-01): in landscape, What's new is a full-height sheet with three lines in it. Three ways:
 *  A  full height (today)
 *  B  sized to what is in it, at the bottom on the hand's side (Left / Right)
 *  C  full height, with chips for older releases and the earlier notes under this one
 * Close puts it away; Settings opens it again (as Help and about › What's new does).
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page whatsnew-landscape
 */
private class ShortRelease(val version: String, val date: String, val lines: List<String>)

private val SHORT_RELEASES = listOf(
    ShortRelease("0.8.0", "1 Dec", listOf("Corner buttons on tablets, where your thumbs are", "Nearby's list stows down to its handle", "Settings › Appearance › Handedness")),
    ShortRelease("0.7.4", "29 Nov", listOf("An extra tap on My book no longer closes Meguri", "The map draws new pins without the old ones", "Faster start on older phones")),
    ShortRelease("0.7.3", "29 Nov", listOf("Hold a tile and slide to collect", "Nearby shows the nearest few in each section", "Stamps and Cards are proper tabs")),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsNewLandscapePage() {
    var opt by rememberSaveable { mutableIntStateOf(0) }
    var open by rememberSaveable { mutableStateOf(true) }
    var leftHand by rememberSaveable { mutableStateOf(false) }
    var picked by rememberSaveable { mutableIntStateOf(0) }
    Surface(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val portrait = maxWidth < maxHeight
            val fullH = maxHeight
            MapBlock(Modifier.fillMaxSize(), search = false, locate = false)
            CornerPad(Modifier.align(Alignment.BottomStart)) {
                CornerItem(Icons.Filled.Add, "Scan or add", false) {}
                CornerItem(Icons.Filled.LocationOn, "Nearby", true) {}
            }
            CornerPad(Modifier.align(Alignment.BottomEnd)) {
                CornerItem(Icons.Filled.Settings, "Settings", false) { open = true }
                CornerItem(Icons.AutoMirrored.Filled.List, "My book", false) {}
            }

            if (open) {
                BackHandler { open = false }
                // Upright: between the islands, as the other sheets; landscape: beside an island
                val onLeft = if (opt == 1) leftHand else false
                val side = when {
                    portrait -> Modifier.align(Alignment.BottomCenter).padding(horizontal = CORNER_W).fillMaxWidth()
                    onLeft -> Modifier.align(Alignment.BottomStart).padding(start = CORNER_W).width(PANEL_W)
                    else -> Modifier.align(Alignment.BottomEnd).padding(end = CORNER_W).width(PANEL_W)
                }
                val height = if (opt == 1) Modifier.heightIn(max = fullH - 72.dp) else Modifier.padding(top = 72.dp).fillMaxHeight()
                Surface(side.then(height), shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), tonalElevation = 2.dp, shadowElevation = 8.dp) {
                    Column(Modifier.padding(bottom = 16.dp)) {
                        Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(32.dp, 4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(2.dp)))
                        }
                        Row(Modifier.padding(start = 24.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("What's new", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                            IconButton(onClick = { open = false }) { Icon(Icons.Filled.Close, "Close") }
                        }
                        if (opt == 2) {
                            Row(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SHORT_RELEASES.forEachIndexed { i, r -> FilterChip(selected = picked == i, onClick = { picked = i }, label = { Text(r.version) }) }
                            }
                            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                ReleaseNotes(SHORT_RELEASES[picked])
                                // The earlier ones under it, so the height is used
                                SHORT_RELEASES.forEachIndexed { i, r ->
                                    if (i > picked) { HorizontalDivider(); ReleaseNotes(r, Modifier.clickable { picked = i }) }
                                }
                            }
                        } else ReleaseNotes(SHORT_RELEASES[0], Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
                    }
                }
            }

            // Mockup switches only
            Column(Modifier.align(Alignment.TopCenter).padding(top = 8.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SingleChoiceSegmentedButtonRow {
                        listOf("A", "B", "C").forEachIndexed { i, l ->
                            SegmentedButton(selected = opt == i, onClick = { opt = i; open = true; picked = 0 }, shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(l) }
                        }
                    }
                    if (opt == 1) SingleChoiceSegmentedButtonRow {
                        listOf(true to "Left", false to "Right").forEachIndexed { i, (v, l) ->
                            SegmentedButton(selected = leftHand == v, onClick = { leftHand = v; open = true }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(l) }
                        }
                    }
                }
                Text("Mockup only", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ReleaseNotes(r: ShortRelease, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) { Text(r.version, Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) }
            Spacer(Modifier.width(10.dp)); Text(r.date, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        r.lines.forEach { Row { Text("•  "); Text(it, style = MaterialTheme.typography.bodyMedium) } }
    }
}
