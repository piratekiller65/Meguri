package io.github.thisisartman.collectibles.mockup

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.io.File

/**
 * "Add photos" mockup (owner, 2026-12-06, after the Lunacy page): picking several photos lives inside Add (the + card
 * stays Scan, Add, Trip); Share to Meguri opens the same review; every part explains itself. Real Ekitag screenshots
 * from the S24 run, pushed to files/addphotos/<time>.jpg; nothing is saved. Steps: 1 Add, 2 Review, 3 One photo.
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page add-photos
 */
private class TagShot(val file: String, val ja: String, val date: String)
private class TagGroup(val name: String, val type: String, val shots: List<TagShot>, val note: String, val own: Boolean = false, val why: String? = null)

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
    "omiya1" to TagShot("234318", "大宮駅", "2026.07.15"), "omiya2" to TagShot("234331", "大宮", "2026.07.15"),
    "yomiuri" to TagShot("234441", "京王よみうりランド駅", "2026.07.12"),
)

private val READY = listOf(
    TagGroup("Niigata Station", "Ekitag", listOf(S.getValue("niigata")), "Collected 24 May 2026"),
    TagGroup("Kashiwazaki Station", "Ekitag", listOf(S.getValue("kashi1"), S.getValue("kashi2")), "2 tags, both 3 Apr 2026"),
    TagGroup("Urasa Station", "Ekitag", listOf(S.getValue("urasa1"), S.getValue("urasa2")), "2 tags: 4 Jan and 3 Apr 2026"),
    TagGroup("Nagaoka Station", "Ekitag", listOf(S.getValue("nagaoka")), "Collected 3 Apr 2026"),
)
private val OWN = listOf(
    "kanamachi" to "Kanamachi Station", "shichiri" to "Shichirigahama Station", "ueno" to "Ueno Station",
    "kamakura" to "Kamakura Station", "omiyakoen" to "Omiya-koen Station", "kitaomiya" to "Kita-Omiya Station",
    "kawagoe" to "Kawagoeshi Station", "tabata" to "Tabata Station", "nippori" to "Nippori Station",
).map { (k, n) -> val s = S.getValue(k); TagGroup(n, "Ekitag", listOf(s), "Collected " + nice(s.date), own = true) }
private val CHECK = listOf(
    TagGroup("Omiya Station", "Ekitag", listOf(S.getValue("omiya1"), S.getValue("omiya2")), "2 tags, both 15 Jul 2026",
        why = "One tag reads 大宮 without 駅. Tap it to say whether it is Omiya Station too."),
    TagGroup("Keio-yomiuri-land Station", "Ekitag", listOf(S.getValue("yomiuri")), "Collected 12 Jul 2026", own = true,
        why = "The Keio Line isn't in your regions. Add it as your own, or get Tokyo in Regions first."),
)

private fun nice(d: String): String {
    val (y, m, day) = d.split(".")
    val mon = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")[m.toInt() - 1]
    return "${day.toInt()} $mon $y"
}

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
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1 to "1 Add", 2 to "2 Review", 3 to "3 One photo").forEach { (n, l) ->
                FilterChip(step == n, { step = n; sheet = if (n == 3) S.getValue("omiya2") else null }, { Text(l) })
            }
        }
        Box(Modifier.weight(1f)) {
            when (step) {
                1 -> AddStep(onPick = { step = 2 })
                else -> ReviewStep(onPhoto = { sheet = it; step = 3 })
            }
            sheet?.let { s -> OnePhotoSheet(s, onClose = { sheet = null; step = 2 }) }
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
                Explain("Pick one photo or many. Meguri reads each one, the station name and the date on an Ekitag screenshot, and shows you what it found before anything is added.")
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
        Explain("The rest of the form stays as it is today. Sharing photos to Meguri from the gallery opens the same review as Choose photos.")
    }
}

// ---------- 2. Review ----------
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewStep(onPhoto: (TagShot) -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (progress < 1f) { delay(140); progress = (progress + 1f / 18f).coerceAtMost(1f) } }
    val ticked = remember { mutableStateOf((READY + OWN).map { it.name }.toSet()) }
    val count = ticked.value.size
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 96.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Close, null); Spacer(Modifier.width(16.dp))
                Text("Add 18 photos", style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(Modifier.height(8.dp))
            if (progress < 1f) {
                val n = (progress * 18).toInt().coerceAtLeast(1)
                Text("Reading photo $n of 18, about ${((1f - progress) * 18 * 1.2f).toInt() + 1} s left", style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
            } else Explain("All 18 read. Ticked groups are added when you tap the button. Untick any you don't want.")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CountChip("13 ready", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                CountChip("2 to check", Color(0xFF4A3A22), Color(0xFFF0A44B))
            }
            Section("Ready", "Meguri is sure what these are. They're ticked already.")
            READY.forEach { GroupCard(it, it.name in ticked.value, onPhoto) { ticked.value = ticked.value.toggle(it.name) } }
            Section("Ready, added as your own", "Meguri read these clearly, but they aren't in its lists for your regions yet. They're added as your own Ekitags, with the date on each tag.")
            OWN.forEach { GroupCard(it, it.name in ticked.value, onPhoto) { ticked.value = ticked.value.toggle(it.name) } }
            Section("Check these", "Meguri isn't sure about these, so they aren't ticked. The orange line says why. Tap a photo to fix it.", Color(0xFFF0A44B))
            CHECK.forEach { GroupCard(it, it.name in ticked.value, onPhoto) { ticked.value = ticked.value.toggle(it.name) } }
        }
        Surface(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), color = MaterialTheme.colorScheme.background) {
            Button(onClick = {}, modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 52.dp)) {
                Text(if (count == 1) "Add 1 item" else "Add $count items")
            }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupCard(g: TagGroup, on: Boolean, onPhoto: (TagShot) -> Unit, onTick: () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                g.shots.forEach { s -> Thumb(s, 56, flag = g.why != null && (s.ja == "大宮" || g.shots.size == 1)) { onPhoto(s) } }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(g.name, style = MaterialTheme.typography.titleSmall)
                Text("${g.type} | ${g.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (g.own) Text("Your own: not in Meguri's list yet", style = MaterialTheme.typography.bodySmall, color = Color(0xFF5DBB8A))
                g.why?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Color(0xFFF0A44B)) }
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
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnePhotoSheet(s: TagShot, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    var pick by remember { mutableStateOf(0) }
    var type by remember { mutableStateOf("Ekitag") }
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
                        Text(s.ja, style = MaterialTheme.typography.titleLarge)
                        Text(s.date, style = MaterialTheme.typography.titleMedium)
                        Text("Ekitag screenshot", style = MaterialTheme.typography.labelMedium, color = Color(0xFF5DBB8A))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Explain("Meguri reads the station name and date printed under the tag. Nothing else on the photo is used.")
                Spacer(Modifier.height(16.dp))
                Text("It is", style = MaterialTheme.typography.titleSmall)
                Explain("Best match first. Meguri compares the name with stations in your regions and with your other photos.")
                val opts = listOf(
                    "Omiya Station" to "Ekitag | same date as your other Omiya tag, so most likely",
                    "Omiya-koen Station" to "Ekitag | also has 大宮 in its name",
                    "Search for another" to "",
                )
                opts.forEachIndexed { i, (t, sub) ->
                    Row(Modifier.fillMaxWidth().clickable { pick = i }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(pick == i, { pick = i })
                        Column {
                            Text(t, color = if (i == 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Type", style = MaterialTheme.typography.titleSmall)
                Explain("Set from the photo's layout. Change it only if Meguri guessed wrong: it decides which square the photo fills.")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Ekitag", "Station stamp", "Goshuin", "Other").forEach { FilterChip(type == it, { type = it }, { Text(it) }) }
                }
                Spacer(Modifier.height(12.dp))
                Text("Collected", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(nice(s.date), Modifier.weight(1f))
                    TextButton(onClick = {}) { Text("Change") }
                }
                Explain("The date printed on the tag. Photos without one use the day the photo was taken.")
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = onClose) { Text("Leave out") }
                    Spacer(Modifier.width(8.dp))
                    Explain("Leave out skips just this photo.")
                    Spacer(Modifier.weight(1f))
                    Button(onClick = onClose) { Text("Done") }
                }
            }
        }
    }
}
