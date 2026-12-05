package io.github.thisisartman.collectibles.mockup

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * "Add photos" mockup (owner, 2026-12-06, after the Lunacy page): picking several photos lives inside Add (the + card
 * stays Scan, Add, Trip); Share to Meguri opens the same review. Real Ekitag screenshots from the S24 run, pushed to
 * files/addphotos/<time>.jpg; nothing is saved. Round 3 adds the OpenStreetMap search, the date picker, the bubble
 * pointing at a photo, and the two Keio follow-ups (Download Tokyo, Add as a custom spot).
 *
 * Name reading: the name line under the tag comes first. When it has no 駅 (rally tags such as the JR-Tobu 20th
 * anniversary one read just 大宮), the station name at the bottom of the tag art confirms it, so both Omiya tags are Ready.
 */
private class TagShot(val file: String, val ja: String, val date: String, val artName: String? = null)
private class TagGroup(val name: String, val shots: List<TagShot>, val note: String, val own: Boolean = false, val why: String? = null)

private val S = mapOf(
    "niigata" to TagShot("234511", "新潟駅", "2026.05.24"),
    "kashi1" to TagShot("234006", "柏崎駅", "2026.04.03"), "kashi2" to TagShot("234233", "柏崎駅", "2026.04.03"),
    "urasa1" to TagShot("234019", "浦佐駅", "2026.04.03"), "urasa2" to TagShot("234158", "浦佐駅", "2026.01.04"),
    "nagaoka" to TagShot("234033", "長岡駅", "2026.04.03"),
    "kanamachi" to TagShot("233414", "金町駅", "2025.12.31"), "shichiri" to TagShot("233505", "七里ヶ浜駅", "2025.12.30"),
    "ueno" to TagShot("233858", "上野駅", "2025.12.30"), "kamakura" to TagShot("233940", "鎌倉駅", "2025.12.30"),
    "omiyakoen" to TagShot("234345", "大宮公園駅", "2026.07.15"), "kitaomiya" to TagShot("234358", "北大宮駅", "2026.07.15"),
    "kawagoe" to TagShot("234411", "川越市駅", "2026.07.14"), "tabata" to TagShot("234428", "田端駅", "2026.07.14"),
    "nippori" to TagShot("234458", "日暮里駅", "2026.07.12"),
    "omiya1" to TagShot("234318", "大宮駅", "2026.07.15"), "omiya2" to TagShot("234331", "大宮", "2026.07.15", artName = "大宮駅"),
    "yomiuri" to TagShot("234441", "京王よみうりランド駅", "2026.07.12"),
)

private val READY = listOf(
    TagGroup("Niigata Station", listOf(S.getValue("niigata")), "Ekitag, collected 24 May 2026"),
    TagGroup("Kashiwazaki Station", listOf(S.getValue("kashi1"), S.getValue("kashi2")), "2 Ekitags, both 3 Apr 2026"),
    TagGroup("Urasa Station", listOf(S.getValue("urasa1"), S.getValue("urasa2")), "2 Ekitags, 4 Jan and 3 Apr 2026"),
    TagGroup("Nagaoka Station", listOf(S.getValue("nagaoka")), "Ekitag, collected 3 Apr 2026"),
    TagGroup("Omiya Station", listOf(S.getValue("omiya1"), S.getValue("omiya2")), "2 Ekitags, both 15 Jul 2026"),
)
private val OWN = listOf(
    "kanamachi" to "Kanamachi Station", "shichiri" to "Shichirigahama Station", "ueno" to "Ueno Station",
    "kamakura" to "Kamakura Station", "omiyakoen" to "Omiya-koen Station", "kitaomiya" to "Kita-Omiya Station",
    "kawagoe" to "Kawagoeshi Station", "tabata" to "Tabata Station", "nippori" to "Nippori Station",
).map { (k, n) -> val s = S.getValue(k); TagGroup(n, listOf(s), "Ekitag, collected " + nice(s.date), own = true) }
private const val KEIO = "Keio-yomiuri-land Station"
private fun keioGroup(state: String) = TagGroup(KEIO, listOf(S.getValue("yomiuri")), "Ekitag, collected 12 Jul 2026",
    own = state == "own", why = if (state == "check") "Keio Line isn't in your downloaded regions" else null)

private fun nice(d: String): String {
    val (y, m, day) = d.split(".")
    val mon = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")[m.toInt() - 1]
    return "${day.toInt()} $mon $y"
}
private fun millis(d: String): Long {
    val (y, m, day) = d.split(".").map { it.toInt() }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(y, m - 1, day) }.timeInMillis
}
private fun fromMillis(ms: Long): String =
    SimpleDateFormat("yyyy.MM.dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(ms)

/** The tag art from a screenshot (the top half of the Ekitag detail page), small enough for a list. */
@Composable
private fun rememberTag(file: String): ImageBitmap? {
    val ctx = LocalContext.current
    return remember(file) {
        val f = File(ctx.getExternalFilesDir("addphotos"), "$file.jpg")
        if (!f.exists()) return@remember null
        val b = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 4 }) ?: return@remember null
        val top = (b.height * 0.10).toInt(); val h = (b.height * 0.42).toInt()
        val side = minOf(b.width, h)
        Bitmap.createBitmap(b, (b.width - side) / 2, top, side, side).asImageBitmap()
    }
}

@Composable
private fun Thumb(shot: TagShot, size: Int, flag: Boolean = false, onClick: (() -> Unit)? = null) {
    val img = rememberTag(shot.file)
    Box {
        Box(
            Modifier.size(size.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF4F2EE))
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (img != null) Image(img, null, Modifier.fillMaxSize().padding(4.dp), contentScale = ContentScale.Fit)
            else Text(shot.ja, color = Color.DarkGray, style = MaterialTheme.typography.labelSmall)
        }
        if (flag) Box(
            Modifier.align(Alignment.TopEnd).padding(2.dp).size(20.dp).clip(CircleShape).background(Color(0xFFF0A44B)),
            contentAlignment = Alignment.Center,
        ) { Text("?", color = Color(0xFF2A2010), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium) }
    }
}

@Composable
private fun Explain(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun AddPhotosPage() {
    var step by remember { mutableStateOf(1) }
    var sheet by remember { mutableStateOf<TagShot?>(null) }
    var noDate by remember { mutableStateOf(false) }
    var keio by remember { mutableStateOf("check") }      // check, ready (Tokyo downloaded), own (custom spot)
    var overlay by remember { mutableStateOf<String?>(null) } // regions, custom
    var note by remember { mutableStateOf<String?>(null) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1 to "1 Add", 2 to "2 Review", 3 to "3 One photo", 4 to "No date").forEach { (n, l) ->
                FilterChip(step == n, {
                    step = n; noDate = n == 4; overlay = null; note = null
                    if (n == 2) keio = "check"
                    sheet = if (n >= 3) S.getValue("omiya2") else null
                }, { Text(l) })
            }
        }
        Box(Modifier.weight(1f)) {
            when (step) {
                1 -> AddStep(onPick = { step = 2 })
                else -> ReviewStep(keio, note,
                    onPhoto = { sheet = it; noDate = false; step = 3 },
                    onDownload = { overlay = "regions" }, onCustom = { overlay = "custom" })
            }
            sheet?.let { s -> key(s, noDate) { OnePhotoSheet(s, noDate, onClose = { sheet = null; step = 2 }) } }
            when (overlay) {
                "regions" -> RegionsScreen(onBack = { overlay = null }, onDone = {
                    overlay = null; keio = "ready"; note = "Tokyo downloaded. $KEIO moved to Ready."
                })
                "custom" -> CustomSpotSheet(onClose = { overlay = null }, onSave = {
                    overlay = null; keio = "own"; note = "Added as a custom spot."
                })
            }
        }
    } }
}

// ---------- 1. Add: the New collectible form with photos at the top ----------
@Composable
private fun AddStep(onPick: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("New collectible", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary), modifier = Modifier.fillMaxWidth().clickable(onClick = onPick),
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.PhotoLibrary, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text("From your photos", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Explain("Pick one or many. You check what Meguri read before anything is added.")
                Spacer(Modifier.height(12.dp))
                Button(onClick = onPick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Choose photos") }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("Or type it in", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField("", {}, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), enabled = false)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Card", "Stamp", "Other").forEach { FilterChip(false, {}, { Text(it) }, enabled = false) }
        }
        Spacer(Modifier.height(12.dp))
        Explain("Sharing photos from the gallery opens the same review.")
    }
}

// ---------- 2. Review ----------
@Composable
private fun ReviewStep(keio: String, note: String?, onPhoto: (TagShot) -> Unit, onDownload: () -> Unit, onCustom: () -> Unit) {
    var progress by remember { mutableFloatStateOf(if (keio == "check") 0f else 1f) }
    LaunchedEffect(Unit) { while (progress < 1f) { delay(140); progress = (progress + 1f / 18f).coerceAtMost(1f) } }
    val ticked = remember { mutableStateOf((READY + OWN).map { it.name }.toSet()) }
    LaunchedEffect(keio) { if (keio != "check") ticked.value = ticked.value + KEIO }
    val kg = keioGroup(keio)
    val readyCount = READY.size + OWN.size + if (keio != "check") 1 else 0
    val count = ticked.value.size
    val tick: (TagGroup) -> Unit = { g -> ticked.value = ticked.value.toggle(g.name) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 96.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Close, null); Spacer(Modifier.width(16.dp))
                Text("Add 18 photos", style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(Modifier.height(8.dp))
            if (progress < 1f) {
                Text("Reading ${(progress * 18).toInt().coerceAtLeast(1)} of 18", style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
            } else Explain("Ticked ones are added.")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CountChip("$readyCount ready", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                if (keio == "check") CountChip("1 to check", Color(0xFF4A3A22), Color(0xFFF0A44B))
            }
            note?.let {
                Spacer(Modifier.height(10.dp))
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(Modifier.width(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (keio == "check") {
                Section("Check these", "Not sure, so not ticked.", Color(0xFFF0A44B))
                var tip by remember { mutableStateOf(true) }
                if (tip) InfoBubble("Tap a photo to fix it") { tip = false }
                GroupCard(kg, kg.name in ticked.value, onPhoto, onDownload, onCustom) { tick(kg) }
            }
            Section("Ready", "Sure matches.")
            READY.forEach { GroupCard(it, it.name in ticked.value, onPhoto) { tick(it) } }
            if (keio == "ready") GroupCard(kg, kg.name in ticked.value, onPhoto) { tick(kg) }
            Section("Ready, uncategorised", "Read, but not in your region list yet. Added as a custom spot where it belongs. A later update may add it to the list.")
            if (keio == "own") GroupCard(kg, kg.name in ticked.value, onPhoto) { tick(kg) }
            OWN.forEach { GroupCard(it, it.name in ticked.value, onPhoto) { tick(it) } }
        }
        Surface(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), color = MaterialTheme.colorScheme.background) {
            Button(onClick = {}, modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 52.dp)) {
                Text(if (count == 1) "Add 1 item" else "Add $count items")
            }
        }
    }
}

/** Shown the first 3 times the review opens (always here in the mockup); the arrow points at the photo below. */
@Composable
private fun InfoBubble(text: String, onDismiss: () -> Unit) {
    val bg = MaterialTheme.colorScheme.inverseSurface
    Column {
        Surface(shape = RoundedCornerShape(12.dp), color = bg) {
            Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.TouchApp, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.inverseOnSurface)
                Spacer(Modifier.width(8.dp))
                Text(text, color = MaterialTheme.colorScheme.inverseOnSurface, style = MaterialTheme.typography.bodyMedium)
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Got it", tint = MaterialTheme.colorScheme.inverseOnSurface) }
            }
        }
        // arrow down onto the middle of the first photo (card padding 12 + half of 56)
        Canvas(Modifier.padding(start = 30.dp).size(width = 20.dp, height = 10.dp)) {
            drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height); close() }, bg)
        }
    }
}

private fun Set<String>.toggle(s: String) = if (s in this) this - s else this + s

@Composable
private fun CountChip(text: String, bg: Color, fg: Color) {
    Box(Modifier.clip(RoundedCornerShape(16.dp)).background(bg).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Section(title: String, explain: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Spacer(Modifier.height(18.dp))
    Text(title, style = MaterialTheme.typography.titleSmall, color = color)
    Explain(explain)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun GroupCard(
    g: TagGroup, on: Boolean, onPhoto: (TagShot) -> Unit,
    onDownload: (() -> Unit)? = null, onCustom: (() -> Unit)? = null, onTick: () -> Unit,
) {
    val choices = g.why != null && onDownload != null
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = if (choices) Alignment.Top else Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                g.shots.forEach { s -> Thumb(s, 56, flag = g.why != null) { onPhoto(s) } }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(g.name, style = MaterialTheme.typography.titleSmall)
                Text(g.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (g.own) Text("Custom, not in the region list", style = MaterialTheme.typography.bodySmall, color = Color(0xFF5DBB8A))
                g.why?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Color(0xFFF0A44B)) }
                if (choices) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = onDownload!!, contentPadding = PaddingValues(horizontal = 12.dp), modifier = Modifier.heightIn(min = 40.dp)) {
                        Column {
                            Text("1. Download Tokyo")
                            Text("Settings → Regions → Tokyo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = onCustom!!, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("2. Add as a custom spot") }
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(40.dp).clip(CircleShape).then(
                    if (on) Modifier.background(MaterialTheme.colorScheme.primary)
                    else Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape),
                ).clickable(onClick = onTick),
                contentAlignment = Alignment.Center,
            ) { if (on) Icon(Icons.Filled.Check, "Ticked", tint = MaterialTheme.colorScheme.onPrimary) }
        }
    }
}

// ---------- 3. One photo ----------
private class Match(val name: String, val why: String)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun OnePhotoSheet(s: TagShot, noDate: Boolean, onClose: () -> Unit) {
    var search by remember { mutableStateOf(false) }
    var dateOpen by remember { mutableStateOf(false) }
    var date by remember { mutableStateOf(if (noDate) null else s.date) }
    val matches = remember {
        mutableStateOf(listOf(
            Match("Omiya Station", if (s.artName != null) "The tag reads ${s.artName}" else "Name matches"),
            Match("Omiya-koen Station", "Also has 大宮 in its name"),
        ))
    }
    var pick by remember { mutableStateOf(0) }
    var type by remember { mutableStateOf("Ekitag") }
    BackHandler(onBack = { if (search) search = false else onClose() })
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(onClick = onClose)) {
        Surface(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().clickable(enabled = false) {},
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                Text("This photo", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Row {
                    Thumb(s, 112)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Read from the photo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(s.ja, style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.width(4.dp))
                            TextButton(onClick = { search = true }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                                Icon(Icons.Filled.Search, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("OpenStreetMap")
                            }
                        }
                        Text(date ?: "Date unavailable", style = MaterialTheme.typography.titleMedium,
                            color = if (date == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                        Text("Ekitag screenshot", style = MaterialTheme.typography.labelMedium, color = Color(0xFF5DBB8A))
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("What is it?", style = MaterialTheme.typography.titleSmall)
                Explain("Best match first.")
                matches.value.forEachIndexed { i, m ->
                    Row(Modifier.fillMaxWidth().clickable { pick = i }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(pick == i, { pick = i })
                        Column {
                            Text(m.name)
                            Text(m.why, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Type", style = MaterialTheme.typography.titleSmall)
                Explain("Decides which square the photo fills.")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Ekitag", "Station stamp", "Goshuin", "Other").forEach { FilterChip(type == it, { type = it }, { Text(it) }) }
                }
                Spacer(Modifier.height(12.dp))
                Text("Collected", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(date?.let { nice(it) } ?: "Date unavailable", Modifier.weight(1f),
                        color = if (date == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                    TextButton(onClick = { dateOpen = true }) { Text(if (date == null) "Add date" else "Change") }
                }
                Explain(when {
                    date == null -> "No date on the tag."
                    date == s.date && !noDate -> "From the tag."
                    else -> "Set by you."
                })
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = onClose) { Text("Skip") }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = onClose) { Text("Done") }
                }
            }
        }
        if (search) OsmSearch(s.ja, onBack = { search = false }, onPick = { m ->
            matches.value = matches.value + m; pick = matches.value.size - 1; search = false
        })
    }
    if (dateOpen) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date?.let { millis(it) } ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { dateOpen = false },
            confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { date = fromMillis(it) }; dateOpen = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { dateOpen = false }) { Text("Cancel") } },
        ) { DatePicker(state, title = { Text("Collected", Modifier.padding(start = 24.dp, top = 16.dp)) }) }
    }
}

/** OpenStreetMap search, opened from the read name. Results are what an OSM name search for 大宮 returns (stations only). */
@Composable
private fun OsmSearch(query: String, onBack: () -> Unit, onPick: (Match) -> Unit) {
    var q by remember { mutableStateOf(query) }
    val results = listOf(
        Triple("大宮駅", "Omiya Station", "Saitama, JR East and Tobu"),
        Triple("大宮公園駅", "Omiya-koen Station", "Saitama, Tobu Urban Park Line"),
        Triple("北大宮駅", "Kita-Omiya Station", "Saitama, Tobu Urban Park Line"),
        Triple("大宮駅", "Omiya Station", "Kyoto, Hankyu Kyoto Line"),
    )
    Surface(Modifier.fillMaxSize().clickable(enabled = false) {}, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                OutlinedTextField(q, { q = it }, Modifier.weight(1f), singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, null) }, label = { Text("Search OpenStreetMap") })
            }
            Spacer(Modifier.height(8.dp))
            Explain("Stations only. Tap one to use it.")
            Spacer(Modifier.height(8.dp))
            results.forEach { (ja, en, where) ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .clickable { onPick(Match(en, "From OpenStreetMap, ${where.substringBefore(",")}")) }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Place, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("$en  $ja", style = MaterialTheme.typography.titleSmall)
                        Text(where, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text("© OpenStreetMap contributors", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------- Keio follow-ups ----------
/** "1. Download Tokyo": Regions opens with Tokyo marked; the download runs, then the review comes back with Keio in Ready. */
@Composable
private fun RegionsScreen(onBack: () -> Unit, onDone: () -> Unit) {
    BackHandler(onBack = onBack)
    var p by remember { mutableFloatStateOf(-1f) }
    LaunchedEffect(p >= 0f) {
        if (p < 0f) return@LaunchedEffect
        while (p < 1f) { delay(120); p = (p + 0.06f).coerceAtMost(1f) }
        delay(700); onDone()
    }
    Surface(Modifier.fillMaxSize().clickable(enabled = false) {}, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text("Regions", style = MaterialTheme.typography.headlineSmall)
            }
            Explain("Tokyo is marked because one of your photos needs it.")
            Spacer(Modifier.height(12.dp))
            listOf("Niigata" to true, "Saitama" to true).forEach { (n, _) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(n, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.Filled.CheckCircle, null, Modifier.size(18.dp), tint = Color(0xFF5DBB8A))
                    Spacer(Modifier.width(6.dp))
                    Text("Downloaded", style = MaterialTheme.typography.bodySmall, color = Color(0xFF5DBB8A))
                }
            }
            Surface(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Tokyo", style = MaterialTheme.typography.titleMedium)
                            Text("Has $KEIO", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        when {
                            p < 0f -> Button(onClick = { p = 0f }) { Text("Download") }
                            p < 1f -> Text("Downloading", style = MaterialTheme.typography.bodySmall)
                            else -> Text("Downloaded", style = MaterialTheme.typography.bodySmall, color = Color(0xFF5DBB8A))
                        }
                    }
                    if (p >= 0f) LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                }
            }
            listOf("Kanagawa", "Chiba").forEach { n ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(n, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = {}) { Text("Download") }
                }
            }
            Spacer(Modifier.height(12.dp))
            Explain("When it's done you go back to your photos.")
        }
    }
}

/** "2. Add as a custom spot": name, type, place (from OpenStreetMap), date; Save puts it in Ready, uncategorised. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomSpotSheet(onClose: () -> Unit, onSave: () -> Unit) {
    BackHandler(onBack = onClose)
    var name by remember { mutableStateOf(KEIO) }
    var type by remember { mutableStateOf("Ekitag") }
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(onClick = onClose)) {
        Surface(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().clickable(enabled = false) {},
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                Text("Add as a custom spot", style = MaterialTheme.typography.titleLarge)
                Explain("It stays yours. If a later update adds it, it moves into the list.")
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(14.dp))
                Text("Type", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Ekitag", "Station stamp", "Goshuin", "Other").forEach { FilterChip(type == it, { type = it }, { Text(it) }) }
                }
                Spacer(Modifier.height(14.dp))
                Text("Place", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Place, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Keio-yomiuri-land Station, Inagi, Tokyo")
                        Text("From OpenStreetMap", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = {}) { Text("Change") }
                }
                Spacer(Modifier.height(10.dp))
                Text("Collected", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("12 Jul 2026", Modifier.weight(1f))
                    TextButton(onClick = {}) { Text("Change") }
                }
                Spacer(Modifier.height(16.dp))
                Row {
                    OutlinedButton(onClick = onClose) { Text("Cancel") }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = onSave) { Text("Save") }
                }
            }
        }
    }
}
