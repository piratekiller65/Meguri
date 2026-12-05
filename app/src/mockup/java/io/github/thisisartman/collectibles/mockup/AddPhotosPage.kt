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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
 * "Add photos" mockup, complete version (owner, 2026-12-06): every photo carries its own state, every action regroups
 * the review, and the Case menu switches to edge cases so the flow can be checked for bugs before it is built.
 * Real Ekitag screenshots from the S24 run in files/addphotos/<time>.jpg; nothing is saved.
 *
 * Name reading: the name line under the tag first; when it has no 駅, the station name on the tag art confirms it.
 * Names come from our lists first; read but not in the lists = custom spot ("Ready, uncategorised").
 */
private data class Cand(val name: String, val why: String, val inList: Boolean = true)

private data class PS(
    val id: Int, val file: String, val ja: String, val tagDate: String?, val art: String? = null,
    val cands: List<Cand> = emptyList(), val pick: Int? = null, val own: Boolean = false, val why: String? = null,
    val date: String? = tagDate, val type: String = "Ekitag", val skipped: Boolean = false,
    val already: Boolean = false, val dup: Boolean = false, val region: String? = null, val plain: Boolean = false,
) {
    val match: String? get() = pick?.let { cands.getOrNull(it)?.name }
    val key: String get() = match ?: if (plain) "Photo $id" else ja
    val section: String get() = when { skipped -> "skip"; why != null -> "check"; own -> "own"; else -> "ready" }
}

private data class G(val key: String, val section: String, val shots: List<PS>)

private const val KEIO = "Keio-yomiuri-land Station"
private val OWN_NAMES = setOf("Kanamachi Station", "Shichirigahama Station", "Ueno Station", "Kamakura Station", "Omiya-koen Station",
    "Kita-Omiya Station", "Kawagoeshi Station", "Tabata Station", "Nippori Station", KEIO)

private fun realSet(): List<PS> {
    var i = 0
    fun p(file: String, ja: String, date: String?, cands: List<Cand>, pick: Int? = 0, own: Boolean = false, art: String? = null,
          why: String? = null, region: String? = null) =
        PS(++i, file, ja, date, art, cands, pick, own, why, region = region)
    fun one(n: String) = listOf(Cand(n, "Name matches"))
    fun mine(n: String) = listOf(Cand(n, "Read from the photo", inList = false))
    return listOf(
        p("234511", "新潟駅", "2026.05.24", one("Niigata Station")),
        p("234006", "柏崎駅", "2026.04.03", one("Kashiwazaki Station")),
        p("234233", "柏崎駅", "2026.04.03", one("Kashiwazaki Station")),
        p("234019", "浦佐駅", "2026.04.03", one("Urasa Station")),
        p("234158", "浦佐駅", "2026.01.04", one("Urasa Station")),
        p("234033", "長岡駅", "2026.04.03", one("Nagaoka Station")),
        p("234318", "大宮駅", "2026.07.15", listOf(Cand("Omiya Station", "Name matches"), Cand("Omiya-koen Station", "Also has 大宮 in its name", false))),
        p("234331", "大宮", "2026.07.15", listOf(Cand("Omiya Station", "The tag reads 大宮駅"), Cand("Omiya-koen Station", "Also has 大宮 in its name", false)), art = "大宮駅"),
        p("233414", "金町駅", "2025.12.31", mine("Kanamachi Station"), own = true),
        p("233505", "七里ヶ浜駅", "2025.12.30", mine("Shichirigahama Station"), own = true),
        p("233858", "上野駅", "2025.12.30", mine("Ueno Station"), own = true),
        p("233940", "鎌倉駅", "2025.12.30", mine("Kamakura Station"), own = true),
        p("234345", "大宮公園駅", "2026.07.15", mine("Omiya-koen Station"), own = true),
        p("234358", "北大宮駅", "2026.07.15", mine("Kita-Omiya Station"), own = true),
        p("234411", "川越市駅", "2026.07.14", mine("Kawagoeshi Station"), own = true),
        p("234428", "田端駅", "2026.07.14", mine("Tabata Station"), own = true),
        p("234458", "日暮里駅", "2026.07.12", mine("Nippori Station"), own = true),
        p("234441", "京王よみうりランド駅", "2026.07.12", emptyList(), pick = null, why = "Keio Line isn't in your downloaded regions", region = "Tokyo"),
    )
}

private val CASES = listOf("18 photos", "1 photo", "No date", "All unclear", "Not an Ekitag", "Same photo twice", "Already have one", "No connection")

private fun build(case: String): List<PS> {
    val r = realSet()
    return when (case) {
        "1 photo" -> r.take(1)
        "No date" -> r.map { if (it.file == "234331" || it.file == "234511") it.copy(tagDate = null, date = null) else it }
        "All unclear" -> r.map { it.copy(pick = null, own = false, why = "Read, but no match found", region = null) }
        "Not an Ekitag" -> r + PS(r.size + 1, "", "", null, plain = true, type = "Other", why = "Not an Ekitag screenshot")
        "Same photo twice" -> r + r[0].copy(id = r.size + 1, dup = true)
        "Already have one" -> r.map { if (it.file == "234006" || it.file == "234233") it.copy(already = true) else it }
        else -> r
    }
}

private fun groups(ps: List<PS>): List<G> =
    ps.filter { !it.skipped }.groupBy { it.section to it.key }.map { (k, v) -> G(k.second, k.first, v) }

private fun nice(d: String): String {
    val (y, m, day) = d.split(".")
    return "${day.toInt()} ${MON[m.toInt() - 1]} $y"
}
private fun noYear(d: String): String { val (_, m, day) = d.split("."); return "${day.toInt()} ${MON[m.toInt() - 1]}" }
private val MON = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private fun millis(d: String): Long {
    val (y, m, day) = d.split(".").map { it.toInt() }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(y, m - 1, day) }.timeInMillis
}
private fun fromMillis(ms: Long): String =
    SimpleDateFormat("yyyy.MM.dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(ms)

private fun plural(type: String, n: Int) = when {
    n == 1 -> if (type == "Other") "Photo" else type
    type == "Goshuin" -> "$n goshuin"
    type == "Other" -> "$n photos"
    else -> "$n ${type}s"
}

/** The grey line under a card's name: type and count, then the date(s). */
private fun noteFor(g: G): String {
    val ps = g.shots.filter { !it.dup }
    val n = ps.size
    val t = plural(ps.first().type, n)
    val dates = ps.map { it.date }.distinct()
    val known = dates.filterNotNull().sorted()
    return when {
        known.isEmpty() -> "$t, date unavailable"
        n == 1 -> "$t, collected ${nice(known[0])}"
        dates.size == 1 -> "$t, ${if (n == 2) "both" else "all"} ${nice(known[0])}"
        dates.size == 2 && null in dates -> "$t, ${nice(known[0])} and one without a date"
        dates.size == 2 -> if (known[0].take(4) == known[1].take(4)) "$t, ${noYear(known[0])} and ${nice(known[1])}" else "$t, ${nice(known[0])} and ${nice(known[1])}"
        else -> "$t, ${dates.size} dates"
    }
}

/** What an OpenStreetMap station search returns for the names in this set (stations only). */
private data class Osm(val ja: String, val en: String, val pref: String, val lines: String)
private val OSM = listOf(
    Osm("大宮駅", "Omiya Station", "Saitama", "JR East and Tobu"),
    Osm("大宮公園駅", "Omiya-koen Station", "Saitama", "Tobu Urban Park Line"),
    Osm("北大宮駅", "Kita-Omiya Station", "Saitama", "Tobu Urban Park Line"),
    Osm("大宮駅", "Omiya Station", "Kyoto", "Hankyu Kyoto Line"),
    Osm("京王よみうりランド駅", KEIO, "Tokyo", "Keio Sagamihara Line"),
    Osm("よみうりランド前駅", "Yomiuri-Land-mae Station", "Kanagawa", "Odakyu Odawara Line"),
    Osm("新潟駅", "Niigata Station", "Niigata", "JR East"),
    Osm("鎌倉駅", "Kamakura Station", "Kanagawa", "JR East and Enoden"),
    Osm("上野駅", "Ueno Station", "Tokyo", "JR East and Tokyo Metro"),
)
private fun osmSearch(q: String): List<Osm> {
    val t = q.trim().removeSuffix("駅")
    if (t.isEmpty()) return emptyList()
    return OSM.filter { it.ja.contains(t) || it.en.contains(t, ignoreCase = true) }
}
private fun osmName(o: Osm) = if (OSM.count { it.en == o.en } > 1 && o.pref != "Saitama") "${o.en} (${o.pref})" else o.en
private val LIST_NAMES = setOf("Niigata Station", "Kashiwazaki Station", "Urasa Station", "Nagaoka Station", "Omiya Station")

/** The tag art from a screenshot (the top half of the Ekitag detail page), small enough for a list. */
@Composable
private fun rememberTag(file: String): ImageBitmap? {
    val ctx = LocalContext.current
    return remember(file) {
        if (file.isEmpty()) return@remember null
        val f = File(ctx.getExternalFilesDir("addphotos"), "$file.jpg")
        if (!f.exists()) return@remember null
        val b = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 4 }) ?: return@remember null
        val top = (b.height * 0.10).toInt(); val h = (b.height * 0.42).toInt()
        val side = minOf(b.width, h)
        Bitmap.createBitmap(b, (b.width - side) / 2, top, side, side).asImageBitmap()
    }
}

@Composable
private fun Thumb(p: PS, size: Int, flag: Boolean = false, onClick: (() -> Unit)? = null) {
    val img = rememberTag(p.file)
    Box {
        Box(
            Modifier.size(size.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF4F2EE))
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            when {
                img != null -> Image(img, null, Modifier.fillMaxSize().padding(4.dp), contentScale = ContentScale.Fit)
                p.plain -> Icon(Icons.Filled.Image, null, Modifier.size((size / 2).dp), tint = Color.Gray)
                else -> Text(p.ja, color = Color.DarkGray, style = MaterialTheme.typography.labelSmall)
            }
        }
        if (flag) Box(
            Modifier.align(Alignment.TopEnd).padding(2.dp).size(20.dp).clip(CircleShape).background(Color(0xFFF0A44B)),
            contentAlignment = Alignment.Center,
        ) { Text("?", color = Color(0xFF2A2010), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium) }
    }
}

@Composable
private fun Explain(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = color)
}

private val ORANGE = Color(0xFFF0A44B)
private val GREEN = Color(0xFF5DBB8A)

@Composable
fun AddPhotosPage() {
    var step by remember { mutableStateOf(1) }
    var case by remember { mutableStateOf(CASES[0]) }
    var photos by remember { mutableStateOf(build(CASES[0])) }
    var unticked by remember { mutableStateOf(setOf<String>()) }
    var sheet by remember { mutableStateOf<Int?>(null) }
    var overlay by remember { mutableStateOf<Pair<String, Int>?>(null) } // regions or custom, for a photo id
    var note by remember { mutableStateOf<String?>(null) }
    var finished by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var run by remember { mutableStateOf(0) }  // restarts the reading animation
    val offline = case == "No connection"
    fun reset(c: String) {
        case = c; photos = build(c); unticked = emptySet(); sheet = null; overlay = null; note = null; finished = false; run++; step = 2
    }
    fun update(id: Int, f: (PS) -> PS) {
        val before = photos.first { it.id == id }
        val after = f(before)
        photos = photos.map { if (it.id == id) after else it }
        unticked = unticked - after.key
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            FilterChip(step == 1, { step = 1; sheet = null; overlay = null }, { Text("1 Add") })
            FilterChip(step == 2, { reset(case) }, { Text("2 Review") })
            Box {
                FilterChip(false, { menu = true }, { Text("Case: $case") }, trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) })
                DropdownMenu(menu, { menu = false }) {
                    CASES.forEach { c -> DropdownMenuItem({ Text(c) }, { menu = false; reset(c) }) }
                }
            }
        }
        Box(Modifier.weight(1f)) {
            when {
                step == 1 -> AddStep(onPick = { reset(case) })
                finished -> FinishedScreen(photos, unticked, onDone = { finished = false; step = 1 })
                else -> key(run) {
                    ReviewStep(photos, unticked, note,
                        onPhoto = { sheet = it },
                        onTick = { k -> unticked = if (k in unticked) unticked - k else unticked + k },
                        onPutBack = { id -> update(id) { it.copy(skipped = false) } },
                        onDownload = { id -> overlay = "regions" to id },
                        onCustom = { id -> overlay = "custom" to id },
                        onAdd = { finished = true },
                        onExit = { step = 1 })
                }
            }
            sheet?.let { id ->
                val p = photos.first { it.id == id }
                key(id) {
                    OnePhotoSheet(p, offline,
                        onClose = { sheet = null },
                        onDone = { np ->
                            val was = p.section
                            update(id) { np }; sheet = null
                            if (np.section != was) note = when (np.section) {
                                "own" -> "${np.key} moved to Ready, uncategorised."
                                "ready" -> "${np.key} moved to Ready."
                                else -> null
                            }
                        },
                        onSkip = { update(id) { it.copy(skipped = true) }; sheet = null; note = "Skipped 1 photo." },
                        onDownload = { sheet = null; overlay = "regions" to id },
                        onCustom = { sheet = null; overlay = "custom" to id })
                }
            }
            overlay?.let { (what, id) ->
                val p = photos.first { it.id == id }
                when (what) {
                    "regions" -> RegionsScreen(p.region ?: "Tokyo", offline, onBack = { overlay = null }, onDone = {
                        overlay = null
                        update(id) { it.copy(cands = listOf(Cand(KEIO, "In Tokyo, just downloaded")), pick = 0, why = null, region = null, own = false) }
                        note = "Tokyo downloaded. $KEIO moved to Ready."
                    })
                    else -> CustomSpotSheet(p, onClose = { overlay = null }, onSave = { name, type, date ->
                        overlay = null
                        update(id) { it.copy(cands = listOf(Cand(name, "Custom spot", false)), pick = 0, own = true, why = null, region = null, type = type, date = date) }
                        note = "$name added as a custom spot, in Ready, uncategorised."
                    })
                }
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
private fun ReviewStep(
    photos: List<PS>, unticked: Set<String>, note: String?,
    onPhoto: (Int) -> Unit, onTick: (String) -> Unit, onPutBack: (Int) -> Unit,
    onDownload: (Int) -> Unit, onCustom: (Int) -> Unit, onAdd: () -> Unit, onExit: () -> Unit,
) {
    val total = photos.count { !it.dup }
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (progress < 1f) { delay(90); progress = (progress + 1f / total).coerceAtMost(1f) } }
    var confirm by remember { mutableStateOf(false) }
    BackHandler { confirm = true }
    val gs = groups(photos)
    val check = gs.filter { it.section == "check" }
    val ready = gs.filter { it.section == "ready" }
    val own = gs.filter { it.section == "own" }
    val skipped = photos.filter { it.skipped }
    val count = (ready + own).count { it.key !in unticked }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 96.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { confirm = true }) { Icon(Icons.Filled.Close, "Stop adding") }
                Spacer(Modifier.width(4.dp))
                Text(if (total == 1) "Add 1 photo" else "Add $total photos", style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(Modifier.height(4.dp))
            if (progress < 1f) {
                Text("Reading ${(progress * total).toInt().coerceAtLeast(1)} of $total", style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
            } else Explain("Ticked ones are added.")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (ready.size + own.size > 0) CountChip("${ready.size + own.size} ready", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                if (check.isNotEmpty()) CountChip("${check.size} to check", Color(0xFF4A3A22), ORANGE)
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
            if (check.isNotEmpty()) {
                Section("Check these", "Not sure, so not ticked.", ORANGE)
                var tip by remember { mutableStateOf(true) }
                if (tip) InfoBubble("Tap a photo to fix it") { tip = false }
                check.forEach { g -> GroupCard(g, false, onPhoto, onDownload, onCustom) { onPhoto(g.shots.first().id) } }
            }
            if (ready.isNotEmpty()) {
                Section("Ready", "Sure matches.")
                ready.forEach { g -> GroupCard(g, g.key !in unticked, onPhoto) { onTick(g.key) } }
            }
            if (own.isNotEmpty()) {
                Section("Ready, uncategorised", "Read, but not in your region list yet. Added as a custom spot where it belongs. A later update may add it to the list.")
                own.forEach { g -> GroupCard(g, g.key !in unticked, onPhoto) { onTick(g.key) } }
            }
            if (skipped.isNotEmpty()) {
                Section("Skipped", "Not added.")
                skipped.forEach { p ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Thumb(p, 40)
                        Spacer(Modifier.width(12.dp))
                        Text(p.match ?: p.ja.ifEmpty { "Photo" }, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { onPutBack(p.id) }) { Text("Put back") }
                    }
                }
            }
            if (gs.isEmpty()) {
                Spacer(Modifier.height(24.dp))
                Text("Every photo is skipped.", style = MaterialTheme.typography.titleSmall)
                Explain("Put one back, or close to stop.")
            }
        }
        Surface(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), color = MaterialTheme.colorScheme.background) {
            Button(onClick = onAdd, enabled = count > 0 && progress >= 1f, modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 52.dp)) {
                Text(when { count == 0 -> "Nothing ticked"; count == 1 -> "Add 1 item"; else -> "Add $count items" })
            }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Stop adding?") },
        text = { Text("Nothing has been added yet.") },
        confirmButton = { TextButton(onClick = { confirm = false; onExit() }) { Text("Stop") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Keep going") } },
    )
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
        Canvas(Modifier.padding(start = 30.dp).size(width = 20.dp, height = 10.dp)) {
            drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height); close() }, bg)
        }
    }
}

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
    g: G, on: Boolean, onPhoto: (Int) -> Unit,
    onDownload: ((Int) -> Unit)? = null, onCustom: ((Int) -> Unit)? = null, onTick: () -> Unit,
) {
    val first = g.shots.first()
    val isCheck = g.section == "check"
    val choices = isCheck && first.region != null && onDownload != null
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = if (choices) Alignment.Top else Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                g.shots.filter { !it.dup }.take(3).forEach { s -> Thumb(s, 56, flag = isCheck) { onPhoto(s.id) } }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (first.plain && first.match == null) "Photo without a name" else g.key, style = MaterialTheme.typography.titleSmall)
                Text(noteFor(g), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (g.section == "own") Explain("Custom, not in the region list", GREEN)
                if (g.shots.any { it.already }) Explain("Already collected. The photos are added to it.", GREEN)
                if (g.shots.any { it.dup }) Explain("The same photo was picked twice, so it's added once.")
                first.why?.let { Explain(it, ORANGE) }
                if (choices) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = { onDownload!!(first.id) }, contentPadding = PaddingValues(horizontal = 12.dp), modifier = Modifier.heightIn(min = 40.dp)) {
                        Column {
                            Text("1. Download ${first.region}")
                            Text("Settings → Catalogue → ${first.region}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = { onCustom!!(first.id) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("2. Add as a custom spot") }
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
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun OnePhotoSheet(
    p: PS, offline: Boolean, onClose: () -> Unit, onDone: (PS) -> Unit, onSkip: () -> Unit,
    onDownload: () -> Unit, onCustom: () -> Unit,
) {
    var search by remember { mutableStateOf(false) }
    var dateOpen by remember { mutableStateOf(false) }
    var date by remember { mutableStateOf(p.date) }
    var cands by remember { mutableStateOf(p.cands) }
    var pick by remember { mutableStateOf(p.pick) }
    var type by remember { mutableStateOf(p.type) }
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
                    Thumb(p, 112)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Read from the photo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (p.plain) "No name found" else p.ja, style = MaterialTheme.typography.titleLarge,
                            color = if (p.plain) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                        Text(date?.let { nice(it) } ?: "Date unavailable", style = MaterialTheme.typography.titleMedium,
                            color = if (date == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                        Text(if (p.plain) "Photo" else "Ekitag screenshot", style = MaterialTheme.typography.labelMedium, color = GREEN)
                    }
                }
                TextButton(onClick = { search = true }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Icon(Icons.Filled.Search, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Search OpenStreetMap")
                }
                Spacer(Modifier.height(8.dp))
                Text("What is it?", style = MaterialTheme.typography.titleSmall)
                if (cands.isEmpty()) {
                    Explain(if (p.plain) "Search for the place, or add it as a custom spot." else "No match in your regions.")
                    if (p.region != null) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = onDownload, contentPadding = PaddingValues(horizontal = 12.dp)) {
                            Column {
                                Text("1. Download ${p.region}")
                                Text("Settings → Catalogue → ${p.region}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    TextButton(onClick = onCustom, contentPadding = PaddingValues(horizontal = 12.dp)) {
                        Text(if (p.region != null) "2. Add as a custom spot" else "Add as a custom spot")
                    }
                } else {
                    Explain("Best match first.")
                    cands.forEachIndexed { i, m ->
                        Row(Modifier.fillMaxWidth().clickable { pick = i }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(pick == i, { pick = i })
                            Column {
                                Text(m.name)
                                Explain(if (m.inList) m.why else "${m.why}. Custom, not in the region list")
                            }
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
                    date == p.tagDate -> "From the tag."
                    else -> "Set by you."
                })
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = onSkip) { Text("Skip") }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = {
                        val chosen = pick?.let { cands.getOrNull(it) }
                        onDone(p.copy(
                            cands = cands, pick = pick, type = type, date = date,
                            why = if (chosen != null) null else p.why,
                            own = chosen?.let { !it.inList } ?: p.own,
                            region = if (chosen != null) null else p.region,
                        ))
                    }) { Text("Done") }
                }
            }
        }
        if (search) OsmSearch(if (p.plain) "" else p.ja, offline, onBack = { search = false }, onPick = { o ->
            val name = osmName(o)
            val at = cands.indexOfFirst { it.name == name }
            if (at >= 0) pick = at
            else { cands = cands + Cand(name, "From OpenStreetMap, ${o.pref}", name in LIST_NAMES); pick = cands.size - 1 }
            search = false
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

/** OpenStreetMap station search, opened from the sheet with the read name filled in. */
@Composable
private fun OsmSearch(query: String, offline: Boolean, onBack: () -> Unit, onPick: (Osm) -> Unit) {
    var q by remember { mutableStateOf(query) }
    var tries by remember { mutableStateOf(0) }
    Surface(Modifier.fillMaxSize().clickable(enabled = false) {}, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                OutlinedTextField(q, { q = it }, Modifier.weight(1f), singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, null) }, label = { Text("Search OpenStreetMap") })
            }
            Spacer(Modifier.height(8.dp))
            val results = osmSearch(q)
            when {
                offline -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WifiOff, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Text("No connection. Search works when you're online.", Modifier.weight(1f))
                    }
                    TextButton(onClick = { tries++ }) { Text(if (tries == 0) "Try again" else "Try again ($tries)") }
                }
                q.isBlank() -> Explain("Type a station name.")
                results.isEmpty() -> Explain("No stations found for “$q”.")
                else -> {
                    Explain("Stations only. Tap one to use it.")
                    Spacer(Modifier.height(8.dp))
                    results.forEach { o ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onPick(o) }.padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Place, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("${o.en}  ${o.ja}", style = MaterialTheme.typography.titleSmall)
                                Explain("${o.pref}, ${o.lines}")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text("© OpenStreetMap contributors", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------- Follow-ups ----------
/** "1. Download Tokyo": Regions opens with the region marked; the download runs, then the review comes back. */
@Composable
private fun RegionsScreen(region: String, offline: Boolean, onBack: () -> Unit, onDone: () -> Unit) {
    BackHandler(onBack = onBack)
    var p by remember { mutableFloatStateOf(-1f) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(p >= 0f) {
        if (p < 0f) return@LaunchedEffect
        while (p < 1f) {
            delay(120); p = (p + 0.06f).coerceAtMost(1f)
            if (offline && p > 0.2f) { failed = true; p = -1f; return@LaunchedEffect }
        }
        delay(700); onDone()
    }
    Surface(Modifier.fillMaxSize().clickable(enabled = false) {}, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text("Regions", style = MaterialTheme.typography.headlineSmall)
            }
            Explain("$region is marked because one of your photos needs it.")
            Spacer(Modifier.height(12.dp))
            listOf("Niigata", "Saitama").forEach { n ->
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(n, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.Filled.CheckCircle, null, Modifier.size(18.dp), tint = GREEN)
                    Spacer(Modifier.width(6.dp))
                    Text("Downloaded", style = MaterialTheme.typography.bodySmall, color = GREEN)
                }
            }
            Surface(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(region, style = MaterialTheme.typography.titleMedium)
                            Explain("Has $KEIO")
                        }
                        when {
                            p < 0f -> Button(onClick = { failed = false; p = 0f }) { Text(if (failed) "Try again" else "Download") }
                            p < 1f -> Text("Downloading", style = MaterialTheme.typography.bodySmall)
                            else -> Text("Downloaded", style = MaterialTheme.typography.bodySmall, color = GREEN)
                        }
                    }
                    if (p >= 0f) LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                    if (failed) { Spacer(Modifier.height(8.dp)); Explain("Download stopped. No connection.", ORANGE) }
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

/** "Add as a custom spot": name, type, place, date; Save puts it in Ready, uncategorised. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CustomSpotSheet(p: PS, onClose: () -> Unit, onSave: (String, String, String?) -> Unit) {
    BackHandler(onBack = onClose)
    val guess = p.match ?: OSM.firstOrNull { it.ja == p.ja }?.en ?: ""
    var name by remember { mutableStateOf(guess) }
    var type by remember { mutableStateOf(p.type) }
    var date by remember { mutableStateOf(p.date) }
    var dateOpen by remember { mutableStateOf(false) }
    val place = OSM.firstOrNull { it.ja == p.ja }
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(onClick = onClose)) {
        Surface(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().clickable(enabled = false) {},
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                Text("Add as a custom spot", style = MaterialTheme.typography.titleLarge)
                Explain("It stays yours. If a later update adds it, it moves into the list.")
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    isError = name.isBlank(), supportingText = { if (name.isBlank()) Text("Needs a name") })
                Spacer(Modifier.height(8.dp))
                Text("Type", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Ekitag", "Station stamp", "Goshuin", "Other").forEach { FilterChip(type == it, { type = it }, { Text(it) }) }
                }
                Spacer(Modifier.height(14.dp))
                Text("What is this place?", style = MaterialTheme.typography.titleSmall)
                var kind by remember { mutableStateOf("Station") }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Station", "City or town", "Shrine or temple", "Roadside station", "Dam", "Spot").forEach { FilterChip(kind == it, { kind = it }, { Text(it) }) }
                }
                Spacer(Modifier.height(14.dp))
                Text("Place", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Place, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        if (place != null) {
                            Text("${place.en}, ${place.pref}")
                            Explain("From OpenStreetMap")
                        } else {
                            Text("No place yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Explain("Pick it on the map")
                        }
                    }
                    TextButton(onClick = {}) { Text(if (place != null) "Change" else "Pick") }
                }
                Spacer(Modifier.height(10.dp))
                Text("Collected", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(date?.let { nice(it) } ?: "Date unavailable", Modifier.weight(1f),
                        color = if (date == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                    TextButton(onClick = { dateOpen = true }) { Text(if (date == null) "Add date" else "Change") }
                }
                Spacer(Modifier.height(16.dp))
                Row {
                    OutlinedButton(onClick = onClose) { Text("Cancel") }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { onSave(name.trim(), type, date) }, enabled = name.isNotBlank()) { Text("Save") }
                }
            }
        }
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

// ---------- 4. Finished ----------
@Composable
private fun FinishedScreen(photos: List<PS>, unticked: Set<String>, onDone: () -> Unit) {
    val gs = groups(photos).filter { (it.section == "ready" || it.section == "own") && it.key !in unticked }
    val inList = gs.count { it.section == "ready" }
    val custom = gs.count { it.section == "own" }
    val pics = gs.sumOf { g -> g.shots.count { !it.dup } }
    BackHandler(onBack = onDone)
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.CheckCircle, null, Modifier.size(56.dp), tint = GREEN)
        Spacer(Modifier.height(16.dp))
        Text(if (gs.size == 1) "Added 1 item" else "Added ${gs.size} items", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        if (inList > 0) Text(if (inList == 1) "1 in your regions" else "$inList in your regions")
        if (custom > 0) Text(if (custom == 1) "1 custom spot" else "$custom custom spots")
        Text(if (pics == 1) "1 photo" else "$pics photos", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Done") }
        TextButton(onClick = onDone) { Text("Open My book") }
    }
}
