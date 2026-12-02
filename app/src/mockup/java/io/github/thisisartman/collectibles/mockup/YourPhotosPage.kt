package io.github.thisisartman.collectibles.mockup

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.thisisartman.collectibles.data.CollectiblesDb
import io.github.thisisartman.collectibles.data.Item
import io.github.thisisartman.collectibles.data.ItemType
import io.github.thisisartman.collectibles.data.Photo
import io.github.thisisartman.collectibles.photo.PhotoStore
import io.github.thisisartman.collectibles.ui.LocalTypeColors
import io.github.thisisartman.collectibles.ui.kindLabel
import io.github.thisisartman.collectibles.ui.label
import io.github.thisisartman.collectibles.ui.pluralLabel
import io.github.thisisartman.collectibles.ui.typeIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

/** One photo kept in Meguri, with the thing it belongs to and what it weighs (originals kept after an edit apart). */
private class Shot(val photo: Photo, val item: Item, val kind: Int, val bytes: Long, val originalBytes: Long)

private class Pair2(val a: Shot, val b: Shot, val exact: Boolean)

private class Data(val shots: List<Shot>, val pairs: List<Pair2>?) // pairs: null while still checking

private sealed interface Screen {
    data object Home : Screen
    data class Group(val type: ItemType, val kind: Int?) : Screen
    data object Duplicates : Screen
    data object Space : Screen
    data object Names : Screen
}

/** Plural names for a type's kinds of photo. In the app these become strings (en and ja). */
@Composable
private fun kindPlural(kind: Int): String = when (kind) {
    io.github.thisisartman.collectibles.R.string.kind_card -> "Cards"
    io.github.thisisartman.collectibles.R.string.kind_manhole -> "Manhole covers"
    io.github.thisisartman.collectibles.R.string.kind_station_stamp -> "Station stamps"
    io.github.thisisartman.collectibles.R.string.kind_ekitag -> "Ekitags"
    io.github.thisisartman.collectibles.R.string.kind_station -> "Station photos"
    io.github.thisisartman.collectibles.R.string.kind_place -> "Location photos"
    io.github.thisisartman.collectibles.R.string.kind_goshuin -> "Goshuin"
    io.github.thisisartman.collectibles.R.string.kind_shrine -> "Shrine and temple photos"
    io.github.thisisartman.collectibles.R.string.photo_kind_stamp -> "Stamps"
    io.github.thisisartman.collectibles.R.string.kind_item -> "Photos of the collectible"
    else -> stringResource(kind)
}

private fun mb(b: Long) = if (b >= 1_000_000) "%.1f MB".format(b / 1_000_000.0) else "${b / 1000} KB"

internal fun bold(text: String) = androidx.compose.ui.text.buildAnnotatedString {
    var at = 0
    Regex("[0-9][0-9.]*").findAll(text).forEach { m ->
        append(text.substring(at, m.range.first))
        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold)); append(m.value); pop()
        at = m.range.last + 1
    }
    append(text.substring(at))
}

/** 64-bit difference hash of a small grey copy: near copies differ in only a few bits. */
private fun dHash(bmp: Bitmap): Long {
    val s = Bitmap.createScaledBitmap(bmp.copy(Bitmap.Config.ARGB_8888, false), 9, 8, true)
    var h = 0L
    for (y in 0 until 8) for (x in 0 until 8) {
        fun grey(px: Int) = ((px shr 16 and 255) * 30 + (px shr 8 and 255) * 59 + (px and 255) * 11)
        if (grey(s.getPixel(x, y)) > grey(s.getPixel(x + 1, y))) h = h or (1L shl (y * 8 + x))
    }
    return h
}

private suspend fun loadShots(ctx: Context, db: CollectiblesDb): List<Shot> = withContext(Dispatchers.IO) {
    val d = db.dao()
    val items = d.allItems().associateBy { it.id }
    val itemOfFind = d.allFinds().associate { it.id to it.itemId }
    d.allPhotos().filter { PhotoStore.isApp(it.contentUri) }.mapNotNull { p ->
        val item = itemOfFind[p.acquisitionId]?.let { items[it] } ?: return@mapNotNull null
        val orig = p.originalUri?.let { PhotoStore.file(ctx, it).length() } ?: 0L
        Shot(p, item, kindLabel(item.type, p.role), PhotoStore.file(ctx, p.contentUri).length(), orig)
    }
}

/** The slow part, run after the page is up. In the app each photo's fingerprint is kept when it is added. */
private suspend fun findPairs(ctx: Context, shots: List<Shot>): List<Pair2> = withContext(Dispatchers.IO) {
    // Exact copies: the same bytes. Looks alike: a near-identical picture (a few bits apart), not already an exact copy
    val md5 = shots.associateWith { s ->
        runCatching { MessageDigest.getInstance("MD5").digest(PhotoStore.file(ctx, s.photo.contentUri).readBytes()).joinToString("") { "%02x".format(it) } }.getOrDefault(s.photo.id)
    }
    val hash = shots.associateWith { s -> PhotoStore.thumbnail(ctx, s.photo.contentUri, 64)?.let { dHash(it) } }
    val pairs = mutableListOf<Pair2>()
    for (i in shots.indices) for (j in i + 1 until shots.size) {
        val a = shots[i]; val b = shots[j]
        if (md5[a] == md5[b]) pairs += Pair2(a, b, true)
        else {
            val ha = hash[a] ?: continue; val hb = hash[b] ?: continue
            // Two shots of the same thing may be framed differently, so they match more loosely than two different
            // things that only share a card frame or a stamp shape
            val limit = if (a.item.id == b.item.id) 18 else 5
            if (java.lang.Long.bitCount(ha xor hb) <= limit) pairs += Pair2(a, b, false)
        }
    }
    pairs
}

/**
 * Owner, 2026-12-02: Your Photos as a page to manage them, not only read them. The breakdown by type and kind, each
 * opening its photos; select to share or remove; duplicates (exact copies, and look-alikes to decide); space taken by
 * the originals kept after edits; and, on a photo, "Go to page", which in the app opens its page scrolled to it and
 * highlighted for a second. Mockup: the photos and numbers are this phone's; nothing is removed, shared or cleared.
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page your-photos
 */
@Composable
fun YourPhotosPage(db: CollectiblesDb) {
    val ctx = LocalContext.current
    val data by produceState<Data?>(null) {
        val shots = loadShots(ctx, db)
        value = Data(shots, null)
        value = Data(shots, findPairs(ctx, shots))
    }
    val oneName by produceState(emptyList<OneName>()) { value = oneNamePlaces(db) }
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var viewing by remember { mutableStateOf<Shot?>(null) }
    BackHandler(enabled = viewing != null || screen != Screen.Home) { if (viewing != null) viewing = null else screen = Screen.Home }
    val d = data
    Box(Modifier.fillMaxSize()) {
        when {
            d == null -> Column(Modifier.padding(24.dp)) { Text("Reading your photos…") }
            else -> when (val s = screen) {
                Screen.Home -> Home(d, oneName, open = { screen = it })
                Screen.Names -> NameReview(oneName, back = { screen = Screen.Home })
                is Screen.Group -> GroupGrid(d.shots.filter { it.item.type == s.type && (s.kind == null || it.kind == s.kind) }, s, back = { screen = Screen.Home }) { viewing = it }
                Screen.Duplicates -> Duplicates(d.pairs.orEmpty(), back = { screen = Screen.Home }) { viewing = it }
                Screen.Space -> Space(d.shots, back = { screen = Screen.Home })
            }
        }
        viewing?.let { v -> Viewer(v, close = { viewing = null }) }
    }
}

@Composable
private fun Bar(title: String, back: (() -> Unit)?, actions: @Composable () -> Unit = {}) =
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { back?.invoke() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        actions()
    }

@Composable
private fun Home(d: Data, oneName: List<OneName>, open: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val total = d.shots.sumOf { it.bytes }
    val origs = d.shots.filter { it.originalBytes > 0 }
    val exact = d.pairs?.count { it.exact } ?: 0
    val alike = (d.pairs?.size ?: 0) - exact
    val byType = d.shots.groupBy { it.item.type }.toList().sortedByDescending { it.second.size }
    val openTypes = remember { mutableStateListOf<ItemType>() }
    LazyColumn(Modifier.fillMaxSize()) {
        item { Bar("Your Photos", back = { Toast.makeText(ctx, "Back to Data & backup", Toast.LENGTH_SHORT).show() }) }
        // Owner, 2026-12-02: places named in one language only, pointed out at the top (also on My book)
        if (oneName.isNotEmpty()) item { NameNotice(oneName) { open(Screen.Names) } }
        item {
            Text(bold("${d.shots.size} photos | ${mb(total + origs.sumOf { it.originalBytes })} on this phone"), Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodyLarge)
        }
        // Clean up first: the two things to do
        item {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tile(Modifier.weight(1f), Icons.Outlined.ContentCopy, "Duplicates", when {
                    d.pairs == null -> "Checking…"
                    d.pairs.isEmpty() -> "None found"
                    else -> "$exact exact | $alike look alike"
                }, busy = d.pairs == null) { if (d.pairs != null) open(Screen.Duplicates) }
                Tile(Modifier.weight(1f), Icons.Outlined.Storage, "Free up space", if (origs.isEmpty()) "Nothing to clear" else "${mb(origs.sumOf { it.originalBytes })} can be cleared") { open(Screen.Space) }
            }
        }
        item { Text("By type", Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
        byType.forEach { (type, shots) ->
            item(key = type.name) {
                val expanded = type in openTypes
                val color = LocalTypeColors.current.of(type)
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                  Row(
                    Modifier.weight(1f).clickable { open(Screen.Group(type, null)) }.heightIn(min = 64.dp).padding(start = 16.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                        Icon(androidx.compose.ui.res.painterResource(typeIcon(type)), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(type.pluralLabel()), style = MaterialTheme.typography.bodyLarge)
                        Text(bold("${shots.size} photos | ${mb(shots.sumOf { it.bytes })}"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                    Box(Modifier.width(1.dp).heightIn(min = 32.dp).background(MaterialTheme.colorScheme.outlineVariant))
                    IconButton(modifier = Modifier.padding(horizontal = 8.dp), onClick = { if (expanded) openTypes.remove(type) else openTypes.add(type) }) {
                        Icon(if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = if (expanded) "Hide kinds" else "Show kinds")
                    }
                }
                if (expanded) Column(Modifier.padding(start = 66.dp)) {
                    shots.groupBy { it.kind }.toList().sortedByDescending { it.second.size }.forEach { (kind, ks) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { open(Screen.Group(type, kind)) }.heightIn(min = 48.dp).padding(end = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(kindPlural(kind), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(bold("${ks.size} | ${mb(ks.sumOf { it.bytes })}"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item { Text("Mockup: your real photos and numbers. Nothing is removed, shared or cleared.", Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
    }
}

@Composable
private fun Tile(modifier: Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, busy: Boolean = false, onClick: () -> Unit) =
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))
                if (busy) androidx.compose.material3.CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            }
            Spacer(Modifier.heightIn(min = 8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(bold(sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

@Composable
private fun Thumb(shot: Shot, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(null, shot.photo.id) { value = withContext(Dispatchers.IO) { PhotoStore.thumbnail(ctx, shot.photo.contentUri, 300) } }
    Box(modifier.aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
        bmp?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
private fun GroupGrid(shots: List<Shot>, s: Screen.Group, back: () -> Unit, view: (Shot) -> Unit) {
    val ctx = LocalContext.current
    var selecting by remember { mutableStateOf(false) }
    val picked = remember { mutableStateListOf<String>() }
    val title = stringResource(s.type.pluralLabel()) + (s.kind?.let { " | " + kindPlural(it) } ?: "")
    Column(Modifier.fillMaxSize()) {
        Bar(if (selecting) "${picked.size} selected" else title, back = { if (selecting) { selecting = false; picked.clear() } else back() }) {
            TextButton(onClick = { selecting = !selecting; picked.clear() }) { Text(if (selecting) "Done" else "Select") }
        }
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.weight(1f).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(shots, key = { it.photo.id }) { shot ->
                val on = shot.photo.id in picked
                Box(Modifier.clickable { if (selecting) { if (on) picked.remove(shot.photo.id) else picked.add(shot.photo.id) } else view(shot) }) {
                    Thumb(shot, if (on) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)) else Modifier)
                    if (on) Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).background(Color.White, CircleShape))
                }
            }
        }
        if (selecting) Surface(tonalElevation = 3.dp) {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { Toast.makeText(ctx, "Would share ${picked.size} photos", Toast.LENGTH_SHORT).show() }, enabled = picked.isNotEmpty(), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Share, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Share")
                }
                Button(onClick = { Toast.makeText(ctx, "Would remove ${picked.size} photos (after asking)", Toast.LENGTH_SHORT).show() }, enabled = picked.isNotEmpty(), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Delete, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Remove")
                }
            }
        }
    }
}

@Composable
private fun Duplicates(pairs: List<Pair2>, back: () -> Unit, view: (Shot) -> Unit) {
    val ctx = LocalContext.current
    val gone = remember { mutableStateListOf<String>() }
    Column(Modifier.fillMaxSize()) {
        Bar("Duplicates", back)
        if (pairs.isEmpty()) Text("No duplicates found.", Modifier.padding(16.dp))
        LazyColumn(Modifier.weight(1f)) {
            listOf(true to "Exact copies", false to "Looks alike").forEach { (exact, head) ->
                val list = pairs.filter { it.exact == exact }
                if (list.isNotEmpty()) item {
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                        Text(bold("$head (${list.size})"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(if (exact) "The same picture is in Meguri twice. Keep one." else "Very similar pictures. Keep both, or remove the one you don't want.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(list.filter { it.a.photo.id !in gone && it.b.photo.id !in gone }) { p ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(p.a, p.b).forEach { s ->
                            Column(Modifier.weight(1f)) {
                                Box(Modifier.clickable { view(s) }) { Thumb(s) }
                                Text(s.item.nameJa, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                Text(bold(stringResource(s.kind) + " | " + mb(s.bytes)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(onClick = { gone += s.photo.id; Toast.makeText(ctx, "Would remove this one, keep the other", Toast.LENGTH_SHORT).show() }, modifier = Modifier.fillMaxWidth()) { Text("Remove") }
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun Space(shots: List<Shot>, back: () -> Unit) {
    val ctx = LocalContext.current
    val origs = shots.filter { it.originalBytes > 0 }
    val big = shots.sortedByDescending { it.bytes }.take(6)
    Column(Modifier.fillMaxSize()) {
        Bar("Free up space", back)
        LazyColumn(Modifier.weight(1f)) {
            item {
                Surface(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Originals kept after edits", style = MaterialTheme.typography.titleSmall)
                        Text(bold("${origs.size} photos | ${mb(origs.sumOf { it.originalBytes })}"), style = MaterialTheme.typography.bodyMedium)
                        Text("Meguri keeps the photo as it was before you edited it, so an edit can be undone. Clearing them keeps your edited photos; only the undo goes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))
                        Button(onClick = { Toast.makeText(ctx, "Would clear ${mb(origs.sumOf { it.originalBytes })} (after asking)", Toast.LENGTH_SHORT).show() }, enabled = origs.isNotEmpty()) { Text("Clear originals") }
                    }
                }
            }
            item { Text("Largest photos", Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
            items(big) { s ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Thumb(s, Modifier.size(56.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.item.nameJa, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        Text(bold(stringResource(s.kind) + " | " + mb(s.bytes)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { Toast.makeText(ctx, "Would remove this photo (after asking)", Toast.LENGTH_SHORT).show() }) { Text("Remove") }
                }
            }
        }
    }
}

/** A photo full size: "Go to page" (like a chat app's "Show in chat") takes you to where it lives. */
@Composable
private fun Viewer(shot: Shot, close: () -> Unit) {
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(null, shot.photo.id) { value = withContext(Dispatchers.IO) { PhotoStore.load(ctx, shot.photo.contentUri, 1600) } }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        bmp?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
        IconButton(onClick = close, modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) { Icon(Icons.Outlined.Close, contentDescription = "Close", tint = Color.White) }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.6f)).padding(16.dp)) {
            Text(shot.item.nameJa, color = Color.White, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(shot.kind) + " | " + stringResource(shot.item.type.label()), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
            Button(onClick = { Toast.makeText(ctx, "Would open ${shot.item.nameJa}, scroll to this photo and highlight it", Toast.LENGTH_LONG).show() }, modifier = Modifier.padding(top = 10.dp).fillMaxWidth()) { Text("Go to page") }
        }
    }
}
