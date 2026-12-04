package io.github.thisisartman.collectibles.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.thisisartman.collectibles.R

/**
 * "What is this place?" for one of your own places, a Spot (owner, 2026-12-05: option A, icon chips). One tap picks a
 * kind; Spot, or tapping the picked one again, leaves it a plain Spot ([selected] null).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpotKindChips(selected: PlaceKind?, onPick: (PlaceKind?) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.spot_kind_question), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PlaceKind.entries.forEach { k ->
                val on = if (k == PlaceKind.OTHER) selected == null else selected == k
                InkFilterChip(
                    selected = on,
                    onClick = { onPick(if (k == PlaceKind.OTHER || on) null else k) },
                    label = { Text(stringResource(k.one()), maxLines = 1) },
                    leadingIcon = { Icon(k.icon(), contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
            }
        }
    }
}
