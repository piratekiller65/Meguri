package io.github.thisisartman.collectibles.mockup

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.thisisartman.collectibles.data.CollectiblesDb
import io.github.thisisartman.collectibles.data.Item
import io.github.thisisartman.collectibles.data.ItemType
import io.github.thisisartman.collectibles.ui.label
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A place in your collection with one name: [missingEn] when it is named only in Japanese, else only in English. */
internal class OneName(val item: Item, val missingEn: Boolean)

private fun hasJa(s: String) = s.any { it.code >= 0x3000 }

/** Places only: a manhole card's name is a card's, not somewhere OpenStreetMap would know. */
internal suspend fun oneNamePlaces(db: CollectiblesDb): List<OneName> = withContext(Dispatchers.IO) {
    val d = db.dao()
    val mine = d.allFinds().map { it.itemId }.toSet()
    d.allItems().filter { it.id in mine && it.type != ItemType.MANHOLE_CARD && it.type != ItemType.CUSTOM }.mapNotNull { i ->
        when {
            !hasJa(i.nameJa) -> OneName(i, missingEn = false)
            i.nameRomaji.isNullOrBlank() -> OneName(i, missingEn = true)
            else -> null
        }
    }.sortedWith(compareBy({ it.item.type.ordinal }, { it.item.nameJa }))
}

/** The card at the top of Your Photos (and of My book): it says so once, and opens the review. */
@Composable
internal fun NameNotice(places: List<OneName>, onReview: () -> Unit) {
    val jaOnly = places.count { it.missingEn }
    val enOnly = places.size - jaOnly
    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Translate, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(bold("${places.size} places have only one name"), style = MaterialTheme.typography.titleSmall)
                Text(
                    bold(listOfNotNull(jaOnly.takeIf { it > 0 }?.let { "$it only in Japanese" }, enOnly.takeIf { it > 0 }?.let { "$it only in English" }).joinToString(" | ")),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(onClick = onReview) { Text("Review") }
        }
    }
}

private sealed interface Look {
    data object Idle : Look
    data object Busy : Look
    /** A name found; [check] when it was matched by name alone, so it is left out of Add all. */
    data class Found(val name: String, val source: String, val check: Boolean) : Look
    data object None : Look
    data object Offline : Look
    /** Added; [link] is the full Google Maps address when the name was copied from Maps. */
    data class Done(val name: String, val link: String? = null) : Look
}

/** What Google Maps' Share, Copy puts on the clipboard: the name first, then perhaps an address and a link. */
private fun nameFromCopied(text: String): String? =
    text.substringBefore("http").lines().map { it.trim().trimEnd('·', '-', '|').trim() }.firstOrNull { it.isNotBlank() }?.takeIf { it.length <= 80 }

/**
 * The full Google Maps address for what was copied (owner, 2026-12-03: full links, never short ones). Share, Copy gives a
 * maps.app.goo.gl link; following its redirects once, without opening the page, gives https://www.google.com/maps/place/...
 */
private suspend fun fullMapsLink(text: String): String? = withContext(Dispatchers.IO) {
    var url = Regex("https?://\\S+").find(text)?.value ?: return@withContext null
    repeat(6) {
        val host = runCatching { java.net.URL(url).host }.getOrNull() ?: return@withContext null
        if (host.endsWith("google.com") && url.contains("/maps")) return@withContext url
        if (!host.endsWith("goo.gl") && !host.endsWith("google.com")) return@withContext null
        val c = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
            instanceFollowRedirects = false; connectTimeout = 8_000; readTimeout = 8_000; requestMethod = "HEAD"
            setRequestProperty("User-Agent", io.github.thisisartman.collectibles.data.UserAgent.value)
        }
        val next = runCatching { c.responseCode; c.getHeaderField("Location") }.getOrNull().also { c.disconnect() } ?: return@withContext null
        url = java.net.URL(java.net.URL(url), next).toString()
    }
    null
}

/**
 * Owner, 2026-12-02: places named in one language only. Each is looked up on OpenStreetMap, then Wikidata, on its own or
 * all at once; a name found is confirmed, edited, or added with the rest (Add all leaves name-only matches out). None
 * found: search Google Maps, copy the name there, and come back to it. Mockup: the lookups are real, nothing is saved.
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page names-review
 */
@Composable
internal fun NameReview(places: List<OneName>, back: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { mutableStateMapOf<String, Look>() }
    var editing by remember { mutableStateOf<Pair<OneName, String>?>(null) }
    var runningAll by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(0) }
    var total by remember { mutableStateOf(0) }
    // The names in the confirmation, fixed when it opens (lookups still running must not change what you agreed to)
    var askAddAll by remember { mutableStateOf<Pair<List<OneName>, Int>?>(null) }
    // The place sent to Google Maps, read back from the clipboard on return
    var inMaps by remember { mutableStateOf<OneName?>(null) }
    var fromMaps by remember { mutableStateOf<Triple<OneName, String, String?>?>(null) }

    fun left(p: OneName) = state[p.item.id].let { it == null || it == Look.Idle || it == Look.Offline }
    val remaining = places.count { left(it) }
    val sure = places.filter { (state[it.item.id] as? Look.Found)?.check == false }
    val toCheck = places.count { (state[it.item.id] as? Look.Found)?.check == true }

    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) inMaps?.let { p ->
                scope.launch {
                    delay(400) // the clipboard can be read once the window has focus again
                    val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
                    val text = cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()
                    val name = text?.let { nameFromCopied(it) }
                    val link = text?.let { runCatching { fullMapsLink(it) }.getOrNull() }
                    if (name != null && name != p.item.nameJa) fromMaps = Triple(p, NameSources.keepStation(p.item.nameJa, name, p.missingEn), link)
                    inMaps = null
                }
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }

    suspend fun lookUp(p: OneName) {
        state[p.item.id] = Look.Busy
        val r = NameSources.lookup(p.item.nameJa, p.item.lat, p.item.lng, wantEnglish = p.missingEn)
        state[p.item.id] = when {
            r.hit != null -> Look.Found(r.hit.name, r.hit.source, r.hit.byNameOnly)
            r.offline -> Look.Offline
            else -> Look.None
        }
    }

    fun openMaps(p: OneName) {
        val area = listOfNotNull(p.item.municipality, p.item.prefecture).firstOrNull()
        val q = NameSources.core(p.item.nameJa) + (area?.let { " $it" } ?: "")
        val geo = if (p.item.lat != null && p.item.lng != null) "geo:${p.item.lat},${p.item.lng}?q=" else "geo:0,0?q="
        inMaps = p
        runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(geo + android.net.Uri.encode(q)))) }
            .onFailure { inMaps = null; Toast.makeText(ctx, "No maps app on this phone", Toast.LENGTH_SHORT).show() }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Text("Review place names", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        }
        Text(
            "Look each one up, or all of them at once. Names come from OpenStreetMap and Wikidata, and you check them before they are added.",
            Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    runningAll = true
                    scope.launch {
                        val todo = places.filter { left(it) }
                        done = 0; total = todo.size
                        // One place a second, as OpenStreetMap's lookup service asks
                        todo.forEach { lookUp(it); done++; delay(1100) }
                        runningAll = false
                    }
                },
                enabled = !runningAll && remaining > 0,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    when {
                        runningAll -> "Looking up…"
                        remaining == 0 -> "All looked up"
                        remaining == places.size -> "Look up all ($remaining)"
                        else -> "Look up all ($remaining left)"
                    },
                    maxLines = 1,
                )
            }
            OutlinedButton(onClick = { askAddAll = sure to toCheck }, enabled = sure.isNotEmpty(), modifier = Modifier.weight(1f)) {
                Text(if (sure.isEmpty()) "Add all found" else "Add all found (${sure.size})", maxLines = 1)
            }
        }
        if (runningAll) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
            androidx.compose.material3.LinearProgressIndicator(progress = { if (total == 0) 0f else done / total.toFloat() }, modifier = Modifier.fillMaxWidth())
            Text(bold("Looking up ${minOf(done + 1, total)} of $total"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
        LazyColumn(Modifier.weight(1f)) {
            listOf(false to "No Japanese name", true to "No English name").forEach { (missingEn, head) ->
                val group = places.filter { it.missingEn == missingEn }
                if (group.isNotEmpty()) item(key = "head-$missingEn") {
                    Text(bold("$head (${group.size})"), Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                items(group, key = { it.item.id }) { p -> PlaceRow(p, state[p.item.id] ?: Look.Idle, runningAll,
                    lookUp = { scope.launch { lookUp(p) } },
                    accept = { state[p.item.id] = Look.Done(it) },
                    edit = { editing = p to it },
                    maps = { openMaps(p) },
                ) }
            }
            item { Text("Names from OpenStreetMap contributors and Wikidata.", Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }

    askAddAll?.let { (sure, toCheck) -> AlertDialog(
        onDismissRequest = { askAddAll = null },
        title = { Text(bold("Add ${sure.size} names?")) },
        text = {
            Text(
                if (toCheck > 0) bold("$toCheck more were matched by name only. They are left for you to check one by one.")
                else androidx.compose.ui.text.AnnotatedString("Each name is added to its place. You can still change any of them later."),
            )
        },
        confirmButton = {
            TextButton(onClick = {
                sure.forEach { p -> (state[p.item.id] as? Look.Found)?.let { state[p.item.id] = Look.Done(it.name) } }
                Toast.makeText(ctx, "${sure.size} names added (mockup, not saved)", Toast.LENGTH_SHORT).show()
                askAddAll = null
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = { askAddAll = null }) { Text("Cancel") } },
    ) }

    fromMaps?.let { (p, name, link) ->
        AlertDialog(
            onDismissRequest = { fromMaps = null },
            title = { Text("Use this name?") },
            text = {
                Column {
                    Text(p.item.nameJa, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                    Text("Copied from Google Maps.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                    if (link != null) Text(link, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 2, modifier = Modifier.padding(top = 4.dp))
                }
            },
            confirmButton = { TextButton(onClick = { state[p.item.id] = Look.Done(name, link); fromMaps = null }) { Text("Use this") } },
            dismissButton = { TextButton(onClick = { editing = p to name; fromMaps = null }) { Text("Edit") } },
        )
    }

    editing?.let { (p, start) ->
        var text by remember(p.item.id) { mutableStateOf(start) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (p.missingEn) "English name" else "Japanese name") },
            text = {
                Column {
                    Text(p.item.nameJa, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(text, { text = it }, singleLine = true, modifier = Modifier.padding(top = 8.dp).fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = { state[p.item.id] = Look.Done(text.trim()); editing = null; Toast.makeText(ctx, "Name added (mockup, not saved)", Toast.LENGTH_SHORT).show() }, enabled = text.isNotBlank()) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PlaceRow(p: OneName, look: Look, runningAll: Boolean, lookUp: () -> Unit, accept: (String) -> Unit, edit: (String) -> Unit, maps: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.item.nameJa, style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(p.item.type.label()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            when (look) {
                Look.Idle, Look.Offline -> OutlinedButton(onClick = lookUp, enabled = !runningAll) { Text(if (look == Look.Offline) "Try again" else "Look up") }
                Look.Busy -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                is Look.Done -> Icon(Icons.Filled.CheckCircle, contentDescription = "Added", tint = MaterialTheme.colorScheme.primary)
                else -> {}
            }
        }
        when (look) {
            is Look.Found -> Column(Modifier.padding(top = 8.dp)) {
                Text(bold("Found: ${look.name}"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(
                    if (look.check) "Matched by name only, from ${look.source}. Check it is the right place."
                    else "From ${look.source}. Is this name correct?",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (look.check) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Button(onClick = { accept(look.name) }) { Text("Yes, add it") }
                    OutlinedButton(onClick = { edit(look.name) }) { Text("Edit") }
                }
            }
            Look.None -> Column(Modifier.padding(top = 8.dp)) {
                Text("Not found on OpenStreetMap or Wikidata.", style = MaterialTheme.typography.bodyMedium)
                Text("Search Google Maps, then tap Share, then Copy, and come back here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Button(onClick = maps) { Text("Search Google Maps") }
                    OutlinedButton(onClick = { edit("") }) { Text("Type it") }
                }
            }
            Look.Offline -> Text("No connection. Try again when you're online.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp))
            is Look.Done -> Column {
                Text(bold("Added: ${look.name} (mockup, not saved)"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
                look.link?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.padding(top = 2.dp)) }
            }
            else -> {}
        }
    }
    HorizontalDivider()
}

@Composable
fun NameReviewPage(db: CollectiblesDb) {
    val places by produceState<List<OneName>?>(null) { value = oneNamePlaces(db) }
    places?.let { NameReview(it, back = {}) } ?: Text("…", Modifier.padding(24.dp))
}
