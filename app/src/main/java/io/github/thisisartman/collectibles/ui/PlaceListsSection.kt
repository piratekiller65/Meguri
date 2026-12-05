package io.github.thisisartman.collectibles.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.thisisartman.collectibles.R
import io.github.thisisartman.collectibles.data.CollectionType
import io.github.thisisartman.collectibles.data.ListImport
import io.github.thisisartman.collectibles.data.PlaceList

/** A file name from a category's name: what file pickers refuse becomes a dash. */
internal fun listFileName(name: String): String = name.trim().replace(Regex("[\\\\/:*?\"<>|]"), "-").ifEmpty { "list" } + ".csv"

/**
 * Your own place lists on Settings › Catalogue (#326; Meguri session for the owner, 2026-12-06: on the existing
 * Catalogue page, not a new Settings layout). One row per imported list with its count, Update (pick the file again),
 * Save as a list and Remove; Import a list; and any category of yours saved as a list file to share.
 */
@Composable
fun PlaceListsSection(vm: MoreViewModel) {
    val context = LocalContext.current
    val types by vm.customTypes.collectAsState()
    val counts by vm.listCounts.collectAsState()
    val lists = types.filter { (counts[it.id] ?: 0) > 0 }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Result<ListImport>?>(null) }
    var confirmRemove by remember { mutableStateOf<CollectionType?>(null) }
    var pickCategory by remember { mutableStateOf(false) }
    var exporting by rememberSaveable { mutableStateOf<String?>(null) }

    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        vm.run {
            val r = vm.importList(uri)
            result = r
            busy = false
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val id = exporting
        exporting = null
        if (uri == null || id == null) return@rememberLauncherForActivityResult
        val name = types.firstOrNull { it.id == id }?.name.orEmpty()
        vm.run {
            val r = vm.exportCategory(id, uri)
            vm.work.say(if (r.isSuccess) context.getString(R.string.lists_saved, listFileName(name)) else context.getString(R.string.lists_save_failed))
        }
    }
    fun export(t: CollectionType) { exporting = t.id; save.launch(listFileName(t.name)) }

    Column(Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.lists_section),
            Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        )
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp))
        lists.forEach { t -> key(t.id) {
            var menu by remember { mutableStateOf(false) }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(t.name, style = MaterialTheme.typography.titleMedium)
                    val n = counts[t.id] ?: 0
                    Text(
                        pluralStringResource(R.plurals.lists_entries, n, n),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // A list has no address to update from: Update picks its file again
                TextButton(onClick = { open.launch(CATALOGUE_TYPES) }, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.lists_update))
                }
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.lists_menu, t.name))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.lists_export)) }, onClick = { menu = false; export(t) })
                        DropdownMenuItem(text = { Text(stringResource(R.string.lists_remove)) }, onClick = { menu = false; confirmRemove = t })
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        } }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { open.launch(CATALOGUE_TYPES) }, enabled = !busy, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.lists_import)) }
            if (types.isNotEmpty()) OutlinedButton(
                onClick = { pickCategory = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.lists_export_category)) }
        }
    }

    result?.let { r ->
        val done = r.getOrNull()
        AlertDialog(
            onDismissRequest = { result = null },
            title = {
                Text(stringResource(if (done != null && done.missingColumns.isEmpty()) R.string.lists_result_title else R.string.lists_failed))
            },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    when {
                        done == null -> {}
                        done.missingColumns.isNotEmpty() -> Text(stringResource(R.string.lists_missing_columns, done.missingColumns.joinToString(", ")))
                        else -> {
                            Text(stringResource(R.string.lists_result, done.added, done.updated, done.unchanged))
                            if (done.skipped.isNotEmpty()) {
                                Text(
                                    pluralStringResource(R.plurals.lists_skipped, done.skipped.size, done.skipped.size),
                                    Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall,
                                )
                                done.skipped.take(SHOWN_ROWS).forEach { s ->
                                    Text(stringResource(R.string.lists_row_problem, s.row, problemText(s.problem)), style = MaterialTheme.typography.bodyMedium)
                                }
                                if (done.skipped.size > SHOWN_ROWS) Text(stringResource(R.string.lists_more_rows, done.skipped.size - SHOWN_ROWS))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { result = null }) { Text(stringResource(android.R.string.ok)) } },
        )
    }
    confirmRemove?.let { t ->
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            title = { Text(stringResource(R.string.lists_remove_title, t.name)) },
            text = { Text(stringResource(R.string.lists_remove_text)) },
            confirmButton = { TextButton(onClick = { confirmRemove = null; vm.removeList(t.id) }) { Text(stringResource(R.string.lists_remove)) } },
            dismissButton = { TextButton(onClick = { confirmRemove = null }) { Text(stringResource(android.R.string.cancel)) } },
        )
    }
    if (pickCategory) AlertDialog(
        onDismissRequest = { pickCategory = false },
        title = { Text(stringResource(R.string.lists_pick_category)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                types.forEach { t ->
                    TextButton(onClick = { pickCategory = false; export(t) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(t.name, Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { pickCategory = false }) { Text(stringResource(android.R.string.cancel)) } },
    )
}

/** Rows shown in the import result; the rest are counted. */
private const val SHOWN_ROWS = 30

@Composable
private fun problemText(p: PlaceList.Problem): String = stringResource(
    when (p) {
        PlaceList.Problem.NO_LIST -> R.string.lists_problem_no_list
        PlaceList.Problem.NO_NAME -> R.string.lists_problem_no_name
        PlaceList.Problem.BAD_POSITION -> R.string.lists_problem_position
        PlaceList.Problem.REPEATED -> R.string.lists_problem_repeated
    },
)
