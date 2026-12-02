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
import io.github.thisisartman.collectibles.data.PlaceLookup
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
    data class Found(val name: String) : Look
    data object None : Look
    data object Offline : Look
    data class Done(val name: String) : Look
}

/**
 * Owner, 2026-12-02: places named in one language only, each looked up on OpenStreetMap on its own or all at once.
 * A name found is shown to confirm or edit; none found offers to type it. Mockup: the lookups are real, nothing is saved.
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

    suspend fun lookUp(p: OneName) {
        state[p.item.id] = Look.Busy
        val r = PlaceLookup.lookup(p.item.nameJa, p.item.lat, p.item.lng, japanese = !p.missingEn)
        val name = r.hits.firstNotNullOfOrNull { if (p.missingEn) it.nameEn else it.nameJa }
        state[p.item.id] = when {
            r.offline -> Look.Offline
            name != null -> Look.Found(name)
            else -> Look.None
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Text("Review place names", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        }
        Text(
            "Look each one up on OpenStreetMap, or all of them at once. You check every name before it is added.",
            Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = {
                runningAll = true
                scope.launch {
                    // One request a second, as OpenStreetMap's lookup service asks
                    val todo = places.filter { state[it.item.id] == null || state[it.item.id] == Look.Idle || state[it.item.id] == Look.Offline }
                    done = 0; total = todo.size
                    todo.forEach { lookUp(it); done++; delay(1100) }
                    runningAll = false
                }
            },
            enabled = !runningAll && places.isNotEmpty(),
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
        ) { Text(if (runningAll) "Looking up…" else "Look up all (${places.size})") }
        if (runningAll) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
            androidx.compose.material3.LinearProgressIndicator(progress = { if (total == 0) 0f else done / total.toFloat() }, modifier = Modifier.fillMaxWidth())
            Text(bold("Looking up ${done + 1} of $total"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        }
        LazyColumn(Modifier.weight(1f)) {
            listOf(false to "No Japanese name", true to "No English name").forEach { (missingEn, head) ->
            val group = places.filter { it.missingEn == missingEn }
            if (group.isNotEmpty()) item(key = "head-$missingEn") {
                Text(bold("$head (${group.size})"), Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            items(group, key = { it.item.id }) { p ->
                val look = state[p.item.id] ?: Look.Idle
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.item.nameJa, style = MaterialTheme.typography.bodyLarge)
                            Text(stringResource(p.item.type.label()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        when (look) {
                            Look.Idle, Look.Offline -> OutlinedButton(onClick = { scope.launch { lookUp(p) } }, enabled = !runningAll) { Text(if (look == Look.Offline) "Try again" else "Look up") }
                            Look.Busy -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                            is Look.Done -> Icon(Icons.Filled.CheckCircle, contentDescription = "Added", tint = MaterialTheme.colorScheme.primary)
                            else -> {}
                        }
                    }
                    when (look) {
                        is Look.Found -> Column(Modifier.padding(top = 8.dp)) {
                            Text(bold("Found: ${look.name}"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Is this name correct?", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                                Button(onClick = { state[p.item.id] = Look.Done(look.name) }) { Text("Yes, add it") }
                                OutlinedButton(onClick = { editing = p to look.name }) { Text("Edit") }
                            }
                        }
                        Look.None -> Column(Modifier.padding(top = 8.dp)) {
                            Text("Could not find a name. Add it yourself?", style = MaterialTheme.typography.bodyMedium)
                            OutlinedButton(onClick = { editing = p to "" }, modifier = Modifier.padding(top = 4.dp)) { Text("Add name") }
                        }
                        Look.Offline -> Text("No connection. Try again when you're online.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp))
                        is Look.Done -> Text(bold("Added: ${look.name} (mockup, not saved)"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
                        else -> {}
                    }
                }
                HorizontalDivider()
            }
            }
            item { Text("Names from OpenStreetMap contributors.", Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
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
fun NameReviewPage(db: CollectiblesDb) {
    val places by produceState<List<OneName>?>(null) { value = oneNamePlaces(db) }
    places?.let { NameReview(it, back = {}) } ?: Text("…", Modifier.padding(24.dp))
}
