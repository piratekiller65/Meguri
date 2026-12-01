package io.github.thisisartman.collectibles.ui

import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.res.stringResource
import io.github.thisisartman.collectibles.R

/**
 * Typed work is never dropped without asking (ergonomics review 2026-11-29, finding 5): Back, a tap outside or a
 * swipe on a form with changes asks this first. Discard is in the error colour; Keep editing goes back to the form.
 */
@Composable
fun DiscardChangesDialog(onDiscard: () -> Unit, onKeep: () -> Unit, body: String? = null) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(R.string.discard_title)) },
        text = body?.let { { Text(it) } },
        confirmButton = {
            TextButton(onClick = onDiscard, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                Text(stringResource(R.string.discard))
            }
        },
        dismissButton = { TextButton(onClick = onKeep) { Text(stringResource(R.string.keep_editing)) } },
    )
}

/**
 * A bottom sheet's state that won't hide on a swipe, a tap outside or Back while [changed] says there is something
 * to lose: [onAsk] is called instead, so the sheet can ask [DiscardChangesDialog].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberGuardedSheetState(changed: () -> Boolean, onAsk: () -> Unit): SheetState {
    val isChanged by rememberUpdatedState(changed)
    val ask by rememberUpdatedState(onAsk)
    return rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { v ->
        if (v == SheetValue.Hidden && isChanged()) { ask(); false } else true
    })
}

/** Picked pictures that survive the phone turning. */
@Composable
fun rememberSaveableUris(): SnapshotStateList<Uri> = rememberSaveable(
    saver = listSaver(save = { it.map(Uri::toString) }, restore = { mutableStateListOf<Uri>().apply { addAll(it.map(Uri::parse)) } }),
) { mutableStateListOf() }

/**
 * Pages with unsaved work, which a tablet's corner islands ask before leaving (#302): a tap on Nearby, My book,
 * Settings or + while New item, Share or notebook stamps has changes asks the page's own "Discard changes?" first.
 * The newest page with changes asks; with none, the island goes straight on.
 */
class LeaveGuards {
    private val asks = ArrayList<Pair<Any, (go: () -> Unit) -> Unit>>()

    fun register(owner: Any, ask: (go: () -> Unit) -> Unit) {
        unregister(owner)
        asks += owner to ask
    }

    fun unregister(owner: Any) {
        asks.removeAll { it.first === owner }
    }

    /** Runs [go] now, or hands it to the page with changes, which runs it only once the person discards them. */
    fun leave(go: () -> Unit): Boolean {
        val ask = asks.lastOrNull()?.second
        if (ask == null) go() else ask(go)
        return ask != null
    }
}

/** The app's one set of leave guards. */
val LeaveGuard = LeaveGuards()

/**
 * While [changed], an island tap calls [onAsk] with where it was going, so the page can ask its discard question and
 * go there on Discard; Keep editing stays on the page.
 */
@Composable
fun GuardLeaving(changed: Boolean, onAsk: (go: () -> Unit) -> Unit) {
    val ask by rememberUpdatedState(onAsk)
    val owner = androidx.compose.runtime.remember { Any() }
    androidx.compose.runtime.DisposableEffect(changed) {
        if (changed) LeaveGuard.register(owner) { go -> ask(go) }
        onDispose { LeaveGuard.unregister(owner) }
    }
}
