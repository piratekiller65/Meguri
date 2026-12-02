package io.github.thisisartman.collectibles.mockup

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.thisisartman.collectibles.data.CollectiblesDb
import io.github.thisisartman.collectibles.data.ItemType
import io.github.thisisartman.collectibles.ui.LocalTypeColors
import io.github.thisisartman.collectibles.ui.customIconRes
import io.github.thisisartman.collectibles.ui.label
import io.github.thisisartman.collectibles.ui.typeIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One kind of thing in the collection, with what this phone holds of it (read from the dev copy's own data). */
private class Kind(val key: String, val type: ItemType, val customName: String?, val customIcon: String?, val customColor: Long?, val finds: Int, val photos: Int, val yours: Int)

/**
 * Owner, 2026-12-02: Back up and Restore as one page each with one button, choosing what goes in or comes back by
 * kind ("only my cards"). Mockup only: nothing is saved or restored; the counts are this phone's real ones.
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page data-pick
 */
@Composable
fun DataPickPage(db: CollectiblesDb) {
    val ctx = LocalContext.current
    var kinds by remember { mutableStateOf<List<Kind>?>(null) }
    LaunchedEffect(Unit) {
        kinds = withContext(Dispatchers.IO) {
            val d = db.dao()
            val items = d.allItems().associateBy { it.id }
            val custom = d.allCollectionTypes().associateBy { it.id }
            val finds = d.allFinds()
            val photosByFind = d.allPhotos().groupingBy { it.acquisitionId }.eachCount()
            val keyOf = { i: io.github.thisisartman.collectibles.data.Item -> if (i.type == ItemType.CUSTOM) "c:" + i.customTypeId else i.type.name }
            val byKind = finds.groupBy { f -> items[f.itemId]?.let(keyOf) ?: "?" }
            val yoursByKind = items.values.filter { it.origin == io.github.thisisartman.collectibles.data.Origin.USER }.groupingBy(keyOf).eachCount()
            byKind.filterKeys { it != "?" }.map { (key, fs) ->
                val item = items.getValue(fs.first().itemId)
                val c = item.customTypeId?.let { custom[it] }
                Kind(key, item.type, c?.name, c?.icon, c?.color, fs.size, fs.sumOf { photosByFind[it.id] ?: 0 }, yoursByKind[key] ?: 0)
            }.sortedByDescending { it.finds }
        }
    }
    var restore by remember { mutableStateOf(false) }
    val off = remember { mutableStateListOf<String>() }
    var withPhotos by remember { mutableStateOf(true) }
    var replace by remember { mutableStateOf(false) }
    val all = kinds.orEmpty()
    val picked = all.filter { it.key !in off }
    val finds = picked.sumOf { it.finds }
    val photos = if (withPhotos) picked.sumOf { it.photos } else 0

    Column(Modifier.fillMaxSize()) {
        // Mockup only: flips between the two pages
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            listOf("Back up", "Restore").forEachIndexed { i, t ->
                SegmentedButton(selected = restore == (i == 1), onClick = { restore = i == 1 }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text("Mockup: $t") }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {}) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Text(if (restore) "Restore" else "Back up", style = MaterialTheme.typography.titleLarge)
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            if (restore) item {
                // The file comes first: the list below is what that file holds
                Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("meguri-backup-2026-12-01.zip", style = MaterialTheme.typography.titleSmall)
                            Text("1 Dec, 21:40 · ${all.sumOf { it.finds }} finds · ${all.sumOf { it.photos }} photos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { Toast.makeText(ctx, "Would open the file picker", Toast.LENGTH_SHORT).show() }) { Text("Change") }
                    }
                }
            }
            item { Header(if (restore) "What to bring back" else "What goes in") }
            item {
                val state = when (off.size) { 0 -> ToggleableState.On; all.size -> ToggleableState.Off; else -> ToggleableState.Indeterminate }
                PickRow(onClick = { if (off.isEmpty()) off.addAll(all.map { it.key }) else off.clear() }) {
                    Text("Everything", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    TriStateCheckbox(state = state, onClick = null)
                }
            }
            items(all.size) { i ->
                val k = all[i]
                val on = k.key !in off
                PickRow(onClick = { if (on) off.add(k.key) else off.remove(k.key) }) {
                    val color = k.customColor?.let { Color(it) } ?: LocalTypeColors.current.of(k.type)
                    Box(Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                        Icon(painterResource(k.customIcon?.let { customIconRes(it) } ?: typeIcon(k.type)), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(k.customName ?: stringResource(k.type.label()), style = MaterialTheme.typography.bodyLarge)
                        val bits = listOfNotNull("${k.finds} finds", "${k.photos} photos".takeIf { k.photos > 0 }, "${k.yours} added by you".takeIf { k.yours > 0 })
                        Text(bits.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Checkbox(checked = on, onCheckedChange = null)
                }
            }
            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item {
                PickRow(onClick = { withPhotos = !withPhotos }) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.padding(start = 6.dp, end = 20.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Photos", style = MaterialTheme.typography.bodyLarge)
                        Text(if (restore) "The pictures of the finds ticked above" else "Pictures of the finds ticked above. Off makes a small file of just the list", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = withPhotos, onCheckedChange = null)
                }
            }
            if (restore) {
                item { Header("How") }
                item {
                    Way(!replace, "Add to what's here", "Nothing here is removed. Where the backup and this phone differ, you pick.") { replace = false }
                    Way(replace, "Replace what's here", "Only for the kinds ticked: they become exactly what the backup has. The rest stays. Your current data is saved to Downloads first.") { replace = true }
                }
            } else item {
                Text("Saved to Downloads › Meguri. The weekly backup always takes everything.", Modifier.padding(horizontal = 16.dp, vertical = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        // One button, pinned: what it will do, then the action
        Surface(tonalElevation = 3.dp) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    when {
                        picked.isEmpty() -> "Tick at least one kind"
                        restore && replace -> "Replaces ${picked.size} of ${all.size} kinds with $finds finds, $photos photos"
                        restore -> "Adds what's missing from $finds finds, $photos photos"
                        else -> "$finds finds, $photos photos"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(
                    onClick = { Toast.makeText(ctx, "Mockup: nothing was " + if (restore) "restored" else "saved", Toast.LENGTH_SHORT).show() },
                    enabled = picked.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(if (restore) "Restore" else "Back up") }
            }
        }
    }
}

@Composable
private fun Header(text: String) =
    Text(text, Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

@Composable
private fun PickRow(onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) =
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Checkbox, onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )

@Composable
private fun Way(selected: Boolean, title: String, sub: String, onClick: () -> Unit) =
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.RadioButton, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(end = 12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
