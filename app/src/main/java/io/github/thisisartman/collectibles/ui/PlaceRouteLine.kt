package io.github.thisisartman.collectibles.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.thisisartman.collectibles.R
import io.github.thisisartman.collectibles.data.PhotoKind
import io.github.thisisartman.collectibles.data.StampRoute

/**
 * One line of an import review for a Place's stamp or goshuin photos (#296, owner 2026-12-01): "Stamp → Hakkaisan
 * Ropeway stamp" when a thing at the place collects it; otherwise the line names the Place, with "Add as your own
 * stamp here" to tick, and once ticked it names your own stamp to be made there.
 */
@Composable
fun PlaceRouteLine(r: StampRoute.PlaceRoute, ja: Boolean, accepted: Boolean, onAccept: (Boolean) -> Unit) {
    val goshuin = r.kind == PhotoKind.GOSHUIN
    val what = stringResource(if (goshuin) R.string.kind_goshuin else R.string.photo_kind_stamp)
    val to = when {
        r.to != null -> r.to.displayName(ja)
        r.offer != null && accepted -> StampRoute.ownName(r.kind, if (ja || r.place.nameRomaji == null) r.place.nameJa else r.place.nameRomaji, ja)
        else -> r.place.displayName(ja)
    }
    Column {
        Text(stringResource(R.string.import_route_line, what, to), style = MaterialTheme.typography.bodyMedium)
        if (r.to == null && r.offer != null) Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(accepted, role = Role.Checkbox, onValueChange = onAccept),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = accepted, onCheckedChange = null)
            Text(
                stringResource(if (goshuin) R.string.import_own_goshuin else R.string.import_own_stamp),
                Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
