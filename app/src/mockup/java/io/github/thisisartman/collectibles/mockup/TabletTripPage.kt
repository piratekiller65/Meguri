package io.github.thisisartman.collectibles.mockup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp

/**
 * #151, round 5 (owner, 2026-11-30): Trip, Trip report and Collection check on the decided layout.
 *  Trip:              A plan in the sheet, route on the map   B full-height sheet, plan left, route right
 *  Trip report:       A in the sheet   B days left, report right   C the report large, days across the top
 *  Collection check:  A deck in the sheet   B prefectures left, deck right   C controller: Not yet under the left thumb,
 *                     Collect under the right, the card large in the middle
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page tablet-trip
 */
private val STOPS = listOf("Urasa" to true, "Yairo" to false, "Itsukamachi" to true, "Muikamachi" to false, "Ojiya" to false, "Koide" to true)
private val DAYS = listOf("Nov 29 · 8 finds", "Nov 26 · 1 find", "Nov 24 · 1 find", "Nov 22 · 4 finds")
private val CHECK_PREFS = listOf("Niigata · 33 to check", "Tokyo · 92 to check", "Saitama · 73 to check")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabletTripPage() {
    var screen by rememberSaveable { mutableStateOf(0) }
    var opt by rememberSaveable { mutableStateOf(0) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val portrait = maxWidth < maxHeight
            val maxH = maxHeight
            androidx.activity.compose.BackHandler(enabled = screen != 0) { screen = 0; opt = 0 }
            @Composable
            fun Sheet(full: Boolean, content: @Composable () -> Unit) {
                val place = if (portrait || full) Modifier.align(Alignment.BottomCenter).padding(horizontal = CORNER_W).fillMaxWidth()
                else Modifier.align(Alignment.BottomStart).padding(start = CORNER_W).width(PANEL_W)
                val sized = when {
                    full && !portrait -> place.padding(top = 64.dp).fillMaxHeight()
                    portrait -> place.heightIn(max = maxH * 0.9f).wrapContentHeight(Alignment.Bottom)
                    else -> place.fillMaxHeight(0.9f)
                }
                Surface(sized, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column {
                        Box(Modifier.fillMaxWidth().height(PEEK), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(40.dp, 5.dp).background(MaterialTheme.colorScheme.outline, RoundedCornerShape(3.dp)))
                        }
                        content()
                    }
                }
            }
            @Composable
            fun TwoPane(left: @Composable () -> Unit, right: @Composable () -> Unit) = Row(Modifier.fillMaxSize()) {
                Box(Modifier.width(PANEL_W).fillMaxHeight()) { left() }; VerticalDivider(); Box(Modifier.weight(1f).fillMaxHeight()) { right() }
            }

            MapBlock(Modifier.fillMaxSize(), search = false, locate = false)
            when (screen) {
                0 -> if (opt == 0 || portrait) Sheet(false) { TripPlan(onReport = { screen = 1; opt = 0 }) }
                else Sheet(true) { TwoPane({ TripPlan(onReport = { screen = 1; opt = 0 }) }, { MapBlock(Modifier.fillMaxSize().padding(16.dp), search = false, locate = false) }) }
                1 -> when {
                    opt == 0 || portrait && opt == 1 -> Sheet(false) { Column { TopBar("Trip report") { screen = 0 }; DayChips(); ReportCard(Modifier.padding(16.dp)) } }
                    opt == 1 -> Sheet(true) { TwoPane({ Column { TopBar("Trip report") { screen = 0 }; DAYS.forEachIndexed { i, d -> DayRow(d, i == 0) } } }, { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { ReportCard(Modifier.padding(16.dp).width(420.dp)) } }) }
                    else -> Surface(Modifier.fillMaxSize().padding(horizontal = CORNER_W, vertical = 64.dp), color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(28.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) { TopBar("Trip report") { screen = 0 }; DayChips(); ReportCard(Modifier.padding(16.dp).width(460.dp)) }
                    }
                }
                else -> when {
                    opt == 0 || portrait && opt == 1 -> Sheet(false) { Column { TopBar("Collection check") { screen = 0 }; DeckCard(Modifier.padding(16.dp)); DeckButtons(Modifier.padding(16.dp)) } }
                    opt == 1 -> Sheet(true) { TwoPane({ Column { TopBar("Collection check") { screen = 0 }; Text("Manhole cards", Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium); CHECK_PREFS.forEachIndexed { i, d -> DayRow(d, i == 0) } } }, { Column(horizontalAlignment = Alignment.CenterHorizontally) { DeckCard(Modifier.padding(24.dp).width(420.dp)); DeckButtons(Modifier.padding(16.dp).width(420.dp)) } }) }
                    // C: controller: the card large in the middle, Not yet under the left thumb, Collect under the right
                    else -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.align(Alignment.TopCenter).padding(top = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            TopBar("Collection check · Manhole cards · Niigata") { screen = 0 }
                            DeckCard(Modifier.padding(16.dp).width(if (portrait) 520.dp else 440.dp))
                        }
                        BigRound(Icons.Filled.Close, "Not yet", false, Modifier.align(Alignment.BottomStart).padding(28.dp))
                        BigRound(Icons.Filled.Check, "Collect", true, Modifier.align(Alignment.BottomEnd).padding(28.dp))
                    }
                }
            }

            if (!(screen == 2 && opt == 2)) {
                CornerPad(Modifier.align(Alignment.BottomStart)) {
                    FloatingActionButton(onClick = {}) { Icon(Icons.Filled.Add, "Scan or add") }
                    CornerItem(Icons.Filled.LocationOn, "Nearby", false) {}
                }
                CornerPad(Modifier.align(Alignment.BottomEnd)) {
                    CornerItem(Icons.Filled.Settings, "Settings", false) {}
                    CornerItem(Icons.AutoMirrored.Filled.List, "My book", false) {}
                }
            }

            // Mockup switches only
            Row(Modifier.align(Alignment.TopCenter).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow {
                    listOf("Trip", "Trip report", "Collection check").forEachIndexed { i, l ->
                        SegmentedButton(selected = screen == i, onClick = { screen = i; opt = 0 }, shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(l) }
                    }
                }
                val n = if (screen == 0) 2 else 3
                SingleChoiceSegmentedButtonRow {
                    listOf("A", "B", "C").take(n).forEachIndexed { i, l ->
                        SegmentedButton(selected = opt == i, onClick = { opt = i }, shape = SegmentedButtonDefaults.itemShape(i, n)) { Text(l) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun TripPlan(onReport: () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Trip", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Text("Trip report", Modifier.clickable(onClick = onReport).padding(12.dp), color = MaterialTheme.colorScheme.primary)
        }
        listOf("From" to "Urasa Station", "To" to "Koide Station").forEach { (l, v) ->
            Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(Modifier.padding(14.dp)) { Text(l, Modifier.width(56.dp), color = MaterialTheme.colorScheme.onSurfaceVariant); Text(v) }
            }
        }
        Text("Joetsu Line · 6 stops · 3 to collect", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        STOPS.forEach { (s, get) ->
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).border(BorderStroke(4.dp, Color(0xFFC8243B)), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Filled.Train, null, Modifier.size(18.dp)) }
                Text("$s Station", Modifier.weight(1f).padding(start = 12.dp))
                if (get) Text("Get off", color = MaterialTheme.colorScheme.primary)
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        }
        Button(onClick = {}, Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 48.dp)) { Text("Start trip") }
    }
}

@Composable
private fun DayChips() {
    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DAYS.take(3).forEachIndexed { i, d ->
            Surface(shape = RoundedCornerShape(12.dp), color = if (i == 0) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) { Text(d, Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) }
        }
    }
}

@Composable
private fun DayRow(t: String, selected: Boolean) {
    Text(t, Modifier.fillMaxWidth().background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent).padding(horizontal = 16.dp, vertical = 16.dp))
    HorizontalDivider()
}

@Composable
private fun ReportCard(modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(20.dp)) {
            Text("Nov 29, 2026", style = MaterialTheme.typography.titleLarge)
            Text("Urasa Station → Koide Station", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("8 finds", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
            listOf("Itsukamachi Station · Station stamp", "Saguri River Dam · Dam card", "Yairo Station · Station stamp", "Muikamachi Station · Ekitag").forEach {
                Text(it, Modifier.padding(vertical = 3.dp))
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = {}) { Text("Share CSV") }; Button(onClick = {}) { Text("Share image") }
            }
        }
    }
}

@Composable
private fun DeckCard(modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(24.dp), color = Color.White, shadowElevation = 6.dp) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(260.dp).background(Color(0xFF2B63B5), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                Box(Modifier.size(180.dp).background(Color(0xFF8A8F96), CircleShape))
            }
            Text("Niigata-ken (Ryuiki Gesuido)", Modifier.padding(top = 12.dp), color = Color.Black, style = MaterialTheme.typography.titleLarge)
            Text("15-000-A001 · 新潟県（流域下水道） A001", color = Color.DarkGray)
        }
    }
}

@Composable
private fun DeckButtons(modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        FilledTonalButton(onClick = {}) { Text("Not yet") }; OutlinedButton(onClick = {}) { Text("Undo") }; Button(onClick = {}) { Text("Collect") }
    }
}

@Composable
private fun BigRound(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, primary: Boolean, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            Modifier.size(96.dp), shape = CircleShape,
            color = if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        ) { Box(contentAlignment = Alignment.Center) { Icon(icon, label, Modifier.size(40.dp)) } }
        Text(label, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleMedium)
    }
}
