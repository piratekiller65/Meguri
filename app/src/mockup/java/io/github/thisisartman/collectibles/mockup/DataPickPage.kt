package io.github.thisisartman.collectibles.mockup

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.text.withStyle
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
private class Kind(val key: String, val type: ItemType, val customName: String?, val customIcon: String?, val customColor: Long?, val finds: Int, val photos: Int)

private enum class Part { COLLECTIBLES, PHOTOS, TRIPS, SETTINGS }

private fun n(count: Int, one: String, many: String) = "$count " + if (count == 1) one else many

/** Owner, 2026-12-02: the numbers stand out. */
private fun boldNumbers(text: String) = androidx.compose.ui.text.buildAnnotatedString {
    var at = 0
    Regex("\\d+").findAll(text).forEach { m ->
        append(text.substring(at, m.range.first))
        withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)) { append(m.value) }
        at = m.range.last + 1
    }
    append(text.substring(at))
}

/**
 * Owner, 2026-12-02 (second round): Back up and Restore each in a popup with one button. The popup shows a few parts
 * (Collectibles, Photos, Trips, Settings); Collectibles opens to its kinds. All ticked reads "Everything"; anything
 * unticked reads "Custom". Mockup only: nothing is saved or restored; the counts are this phone's real ones.
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page data-pick
 */
@Composable
fun DataPickPage(db: CollectiblesDb) {
    var kinds by remember { mutableStateOf<List<Kind>>(emptyList()) }
    LaunchedEffect(Unit) {
        kinds = withContext(Dispatchers.IO) {
            val d = db.dao()
            val items = d.allItems().associateBy { it.id }
            val custom = d.allCollectionTypes().associateBy { it.id }
            val photosByFind = d.allPhotos().groupingBy { it.acquisitionId }.eachCount()
            d.allFinds().filter { it.itemId in items }
                .groupBy { f -> items.getValue(f.itemId).let { if (it.type == ItemType.CUSTOM) "c:" + it.customTypeId else it.type.name } }
                .map { (key, fs) ->
                    val item = items.getValue(fs.first().itemId)
                    val c = item.customTypeId?.let { custom[it] }
                    Kind(key, item.type, c?.name, c?.icon, c?.color, fs.size, fs.sumOf { photosByFind[it.id] ?: 0 })
                }.sortedByDescending { it.finds }
        }
    }
    var open by remember { mutableStateOf<Boolean?>(null) } // false: Back up, true: Restore
    var weekly by remember { mutableStateOf(false) }
    val oneName by androidx.compose.runtime.produceState(emptyList<OneName>()) { value = oneNamePlaces(db) }
    var names by remember { mutableStateOf(false) }
    if (names) {
        androidx.activity.compose.BackHandler { names = false }
        NameReview(oneName, back = { names = false })
        return
    }
    val ctx = LocalContext.current
    // The whole of Settings › Data & backup as it is today, rows in the same order with the same words; only
    // what Back up now and Restore backup open is new (owner, 2026-12-02: "mock up the whole page")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {}) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
            Text(stringResource(io.github.thisisartman.collectibles.R.string.settings_data), style = MaterialTheme.typography.headlineSmall)
        }
        Section(stringResource(io.github.thisisartman.collectibles.R.string.data_section))
        SettingRow(stringResource(io.github.thisisartman.collectibles.R.string.cat_yours), stringResource(io.github.thisisartman.collectibles.R.string.settings_collections_sub)) {
            Toast.makeText(ctx, "Opens Custom types (unchanged)", Toast.LENGTH_SHORT).show()
        }
        SettingRow(stringResource(io.github.thisisartman.collectibles.R.string.photos_kept), n(kinds.sumOf { it.photos }, "photo", "photos")) {
            Toast.makeText(ctx, "Opens Your Photos (next to rework)", Toast.LENGTH_SHORT).show()
        }
        if (oneName.isNotEmpty()) NameNotice(oneName) { names = true }
        Section(stringResource(io.github.thisisartman.collectibles.R.string.backup_section))
        SettingRow(stringResource(io.github.thisisartman.collectibles.R.string.more_backup), "Back up your data to your preferred folder") { open = false }
        // As today: the row opens the weekly page, the switch turns it on or off
        Row(Modifier.fillMaxWidth().heightIn(min = 72.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clickable { Toast.makeText(ctx, "Opens Weekly backup (unchanged)", Toast.LENGTH_SHORT).show() }.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(stringResource(io.github.thisisartman.collectibles.R.string.more_auto), style = MaterialTheme.typography.titleMedium)
                Text(
                    if (weekly) stringResource(io.github.thisisartman.collectibles.R.string.more_auto_sub_on) else stringResource(io.github.thisisartman.collectibles.R.string.more_auto_sub_off),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(Modifier.width(1.dp).heightIn(min = 32.dp).background(MaterialTheme.colorScheme.outlineVariant))
            androidx.compose.material3.Switch(
                checked = weekly,
                onCheckedChange = { weekly = it; Toast.makeText(ctx, if (it) "Weekly backup on. Saves all your data every week." else "Weekly backup off", Toast.LENGTH_SHORT).show() },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        SettingRow(stringResource(io.github.thisisartman.collectibles.R.string.restore_backup), "Restore all, or some, of your data") { open = true }
        Text(
            "Mockup: the rows are today's; Back up now and Restore backup open the new popups. Nothing is saved or restored.",
            Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary,
        )
    }
    open?.let { restore -> PickDialog(restore, kinds) { open = null } }
}

@Composable
private fun Section(text: String) =
    Text(text, Modifier.padding(start = 16.dp, top = 20.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

@Composable
private fun SettingRow(title: String, sub: String, onClick: () -> Unit) =
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

@Composable
private fun PickDialog(restore: Boolean, kinds: List<Kind>, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val offKinds = remember { mutableStateListOf<String>() }
    val offParts = remember { mutableStateListOf<Part>() }
    var expanded by remember { mutableStateOf(false) }
    var clash by remember { mutableStateOf(false) }
    val everything = offKinds.isEmpty() && offParts.isEmpty()
    val collectiblesState = when (offKinds.size) { 0 -> ToggleableState.On; kinds.size -> ToggleableState.Off; else -> ToggleableState.Indeterminate }
    val picked = kinds.filter { it.key !in offKinds }
    val nothing = picked.isEmpty() && Part.TRIPS in offParts && Part.SETTINGS in offParts
    fun toggle(p: Part) { if (p in offParts) offParts.remove(p) else offParts.add(p) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (restore) "Restore" else "Back up") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (restore) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            // One line; a long name loses its middle, keeping the date at the end
                            Text("meguri-backup-2026-12-01.zip", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.MiddleEllipsis)
                            Text("1 Dec, 21:40", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { Toast.makeText(ctx, "Would open the file picker", Toast.LENGTH_SHORT).show() }) { Text("Change") }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                }
                // What it takes, as a plain line (owner: on the right in colour it looked like a button)
                Text(
                    androidx.compose.ui.text.buildAnnotatedString {
                        append(if (restore) "What to restore: " else "What to back up: ")
                        withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)) { append(if (everything) "Everything" else "Custom") }
                    },
                    Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Collectibles: one box for all of them, the arrow opens the kinds
                Line(role = Role.Checkbox, onClick = { if (offKinds.isEmpty()) offKinds.addAll(kinds.map { it.key }) else offKinds.clear() }) {
                    TriStateCheckbox(state = collectiblesState, onClick = null)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Collectibles", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            boldNumbers(if (offKinds.isEmpty()) n(kinds.sumOf { it.finds }, "find", "finds") + " | " + n(kinds.size, "type", "types")
                            else "${picked.size} of ${kinds.size} types | " + n(picked.sumOf { it.finds }, "find", "finds")),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = if (expanded) "Hide types" else "Show types")
                    }
                }
                AnimatedVisibility(expanded) {
                    Column(Modifier.padding(start = 28.dp)) {
                        kinds.forEach { k ->
                            val on = k.key !in offKinds
                            Line(role = Role.Checkbox, onClick = { if (on) offKinds.add(k.key) else offKinds.remove(k.key) }) {
                                Checkbox(checked = on, onCheckedChange = null)
                                Spacer(Modifier.width(10.dp))
                                val color = k.customColor?.let { Color(it) } ?: LocalTypeColors.current.of(k.type)
                                Box(Modifier.size(24.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                                    Icon(painterResource(k.customIcon?.let { customIconRes(it) } ?: typeIcon(k.type)), contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(k.customName ?: stringResource(k.type.label()), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Text(boldNumbers(k.finds.toString()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                val photos = picked.sumOf { it.photos }
                PartLine(Part.PHOTOS !in offParts, "Photos", if (picked.isEmpty()) "Tick a type to take its photos" else n(photos, "photo", "photos") + " taken/added", enabled = picked.isNotEmpty()) { toggle(Part.PHOTOS) }
                PartLine(Part.TRIPS !in offParts, "Trips", "Your trip routes, day by day") { toggle(Part.TRIPS) }
                PartLine(Part.SETTINGS !in offParts, "Settings", "Your saved preferences") { toggle(Part.SETTINGS) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !nothing,
                // Restore asks only when some of it is already here (here: the backup is this phone's own, so all of it)
                onClick = { if (restore && picked.isNotEmpty()) clash = true else { Toast.makeText(ctx, "Backup saved: meguri-backup-2026-12-02.zip (mockup)", Toast.LENGTH_SHORT).show(); onClose() } },
            ) { Text(if (restore) "Restore" else "Back up") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
    if (clash) ClashDialog(picked.sumOf { it.finds }, onCancel = { clash = false }) { way ->
        Toast.makeText(ctx, "Restored: $way (mockup)", Toast.LENGTH_SHORT).show(); clash = false; onClose()
    }
}

/**
 * Asked after Restore when some of what is restored is already on the phone (owner, 2026-12-02), in Android's file
 * words (owner: "use Android"): Replace, Skip, Keep both.
 */
@Composable
private fun ClashDialog(already: Int, onCancel: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Some items are already here") },
        text = {
            Column {
                Text(boldNumbers(n(already, "find", "finds") + " in this backup " + (if (already == 1) "is" else "are") + " already on this phone."), Modifier.padding(bottom = 8.dp))
                listOf(
                    Triple("Replace", "Use the backup's copy. What's on the phone is saved to Downloads first.", "the backup's copies used"),
                    Triple("Skip", "Keep what's on the phone and add only what's new.", "only what was new added"),
                    Triple("Keep both", "Keep both as separate finds, like collecting it twice.", "both kept"),
                ).forEach { (title, sub, way) ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(MaterialTheme.shapes.medium).border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium).clickable(role = Role.Button) { onPick(way) }.heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(title, style = MaterialTheme.typography.bodyLarge)
                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancel") } },
    )
}

@Composable
private fun Line(role: Role, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().clickable(role = role, onClick = onClick).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, content = content)

@Composable
private fun PartLine(on: Boolean, title: String, sub: String, enabled: Boolean = true, onClick: () -> Unit) =
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Checkbox, onClick = onClick).heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = on && enabled, onCheckedChange = null, enabled = enabled)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(boldNumbers(sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
