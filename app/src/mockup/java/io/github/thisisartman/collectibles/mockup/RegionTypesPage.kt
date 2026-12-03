package io.github.thisisartman.collectibles.mockup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.thisisartman.collectibles.data.ItemType
import io.github.thisisartman.collectibles.ui.pluralLabel
import io.github.thisisartman.collectibles.ui.typeIcon

/**
 * Regions card with a tick for every type (owner, 2026-12-03: "tick option along with the other types, so ppl can choose
 * what they wanna track or look for"). Dummy Niigata numbers, no downloads, no database: the last line says what a tap
 * would do. A = a ticked list, B = icon chips.
 */
private class Pk(val type: ItemType, val items: Int, val kb: Int, val core: Boolean)

private val NIIGATA = listOf(
    Pk(ItemType.MANHOLE_CARD, 48, 4, true), Pk(ItemType.EKI_STAMP, 199, 14, true), Pk(ItemType.EKITAG, 20, 2, true),
    Pk(ItemType.DAM_CARD, 60, 5, true), Pk(ItemType.GOSHUIN, 3264, 74, false), Pk(ItemType.ROADSIDE_STATION, 42, 6, false),
)
private const val MAP_MB = 36

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegionTypesPage() {
    var variant by remember { mutableStateOf("A") }
    var onPhone by remember { mutableStateOf(false) }
    // What the phone has in the "on phone" state: the main types and the map
    val had = remember { NIIGATA.filter { it.core }.map { it.type }.toSet() }
    var ticked by remember { mutableStateOf(NIIGATA.filter { it.core }.map { it.type }.toSet()) }
    var withMap by remember { mutableStateOf(true) }
    var said by remember { mutableStateOf("Nothing tapped yet") }
    fun reset(phone: Boolean) { onPhone = phone; ticked = had; withMap = true; said = "Nothing tapped yet" }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Mockup: types on the Regions card", style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            FilterChip(variant == "A", { variant = "A" }, { Text("A list") })
            FilterChip(variant == "B", { variant = "B" }, { Text("B chips") })
            Spacer(Modifier.size(8.dp))
            FilterChip(!onPhone, { reset(false) }, { Text("New") })
            FilterChip(onPhone, { reset(true) }, { Text("On phone") })
        }

        Card(Modifier.fillMaxWidth().padding(top = 16.dp)) {
            Column(Modifier.padding(14.dp)) {
                Text("Niigata", style = MaterialTheme.typography.titleMedium)
                if (onPhone) Text(
                    "On this phone with its map", Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                fun flip(t: ItemType) { ticked = if (t in ticked) ticked - t else ticked + t }
                if (variant == "A") Column(Modifier.padding(top = 4.dp)) {
                    NIIGATA.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
                            Checkbox(p.type in ticked, { flip(p.type) })
                            Icon(painterResource(typeIcon(p.type)), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(p.type.pluralLabel()), Modifier.padding(start = 8.dp).weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text("${p.items}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (!onPhone) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
                        Checkbox(withMap, { withMap = it })
                        Text("Offline map ($MAP_MB MB)", style = MaterialTheme.typography.bodyMedium)
                    }
                } else Column(Modifier.padding(top = 8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NIIGATA.forEach { p ->
                            FilterChip(
                                p.type in ticked, { flip(p.type) },
                                { Text(stringResource(p.type.pluralLabel()) + " " + p.items) },
                                leadingIcon = { Icon(painterResource(typeIcon(p.type)), null, Modifier.size(18.dp)) },
                            )
                        }
                        if (!onPhone) FilterChip(withMap, { withMap = !withMap }, { Text("Map $MAP_MB MB") })
                    }
                }

                val adds = NIIGATA.filter { it.type in ticked && (!onPhone || it.type !in had) }
                val drops = if (onPhone) NIIGATA.filter { it.type in had && it.type !in ticked } else emptyList()
                val kb = adds.sumOf { it.kb }
                if (!onPhone) Button(
                    onClick = { said = "Would download: " + adds.joinToString { it.type.name } + if (withMap) " + map" else "" },
                    enabled = adds.isNotEmpty(), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 8.dp),
                ) { Text("Download (" + (if (withMap) "$MAP_MB MB" else "$kb kB") + ")") }
                else {
                    if (adds.isNotEmpty() || drops.isNotEmpty()) {
                        if (drops.isNotEmpty()) Text(
                            "Unticked types leave this phone. Places you've collected or edited stay.",
                            Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                said = "Would download: " + adds.joinToString { it.type.name }.ifEmpty { "nothing" } +
                                    "; would remove: " + drops.joinToString { it.type.name }.ifEmpty { "nothing" }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 8.dp),
                        ) { Text(if (adds.isNotEmpty()) "Save changes ($kb kB)" else "Save changes") }
                    }
                    TextButton(onClick = { said = "Would ask, then remove all of Niigata" }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Remove") }
                }
            }
        }
        Text(said, Modifier.padding(top = 16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
    }
}
