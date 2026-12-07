package io.github.thisisartman.collectibles.ui

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.thisisartman.collectibles.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource

/**
 * The + card (owner, 2026-11-09): square buttons, Scan and Add (#223: Search went, the search bar does it), in a small card that rises from just
 * above the + button. It lives in the page area, so the bottom bar stays visible and usable (owner: it must not cover
 * the navigation); the buttons are a quarter smaller than the first try. Tapping outside, + again or Back closes it.
 */
@Composable
fun BoxScope.LogSheet(
    open: Boolean, onDismiss: () -> Unit, onScan: () -> Unit, onAdd: () -> Unit, onTrip: () -> Unit,
    /** A tablet (#302): the card rises from just above the + on the bottom-left island. */
    wide: Wide? = null,
) {
    if (open) BackHandler(onBack = onDismiss)
    AnimatedVisibility(open, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.matchParentSize()) {
        // No dim (owner, 2026-12-01): the card carries its own shadow; a tap anywhere else still closes it
        Box(
            Modifier.fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                // Hidden from TalkBack, which closes the card with Back: an unnamed full-screen button was its first stop
                .clearAndSetSemantics {},
        )
    }
    // Phones: above the bar's + in the middle. Tablets: just above the left island, its left edge on the island's,
    // growing up out of it (the island's measured height includes the gap around it)
    // One-handed mode (#306): the one island may be on the right, with + at its top; the card grows up out of it there
    val onRight = wide?.oneHanded == true && wide.hand == Hand.RIGHT
    val islandBottom = with(LocalDensity.current) { WideLayout.plusCardBottomDp((if (onRight) Islands.rightPx else Islands.leftPx).intValue.toDp().value).dp }
    // Grows out of the +: from below it, or one-handed from its side, level with it
    val grow = TransformOrigin(if (onRight) 1f else 0f, if (wide?.oneHanded == true) 0.5f else 1f)
    AnimatedVisibility(
        open,
        enter = if (wide == null) fadeIn() + slideInVertically { it / 2 } else fadeIn() + scaleIn(initialScale = 0.6f, transformOrigin = grow),
        exit = if (wide == null) fadeOut() + slideOutVertically { it / 2 } else fadeOut() + scaleOut(targetScale = 0.6f, transformOrigin = grow),
        modifier = when {
            wide == null -> Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
            // One-handed (owner, 2026-12-01): beside the island, the column's middle (Add) level with the + at its top
            wide.oneHanded -> {
                val plusMid = islandBottom - PLUS_BELOW_ISLAND_TOP
                val half = ONE_HAND_COLUMN_H / 2
                val side = CORNER_W + 4.dp
                Modifier.align(if (onRight) Alignment.BottomEnd else Alignment.BottomStart)
                    .padding(start = if (onRight) 0.dp else side, end = if (onRight) side else 0.dp, bottom = (plusMid - half).coerceAtLeast(8.dp))
            }
            onRight -> Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = islandBottom)
            else -> Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = islandBottom)
        },
    ) {
        // The first time the card opens: what Scan and Add do, and that a hold on + scans (#224)
        val tip = listOf(
            TipLine(ImageVector.vectorResource(R.drawable.ic_scan), stringResource(R.string.add_scan), stringResource(R.string.tip_plus_scan)),
            TipLine(ImageVector.vectorResource(R.drawable.ic_collect), stringResource(R.string.add_new), stringResource(R.string.tip_plus_add)),
            TipLine(ImageVector.vectorResource(R.drawable.ic_route), stringResource(R.string.menu_trip), stringResource(R.string.tip_trip)),
            TipLine(Icons.Filled.TouchApp, null, stringResource(R.string.tip_plus_hold)),
        )
        FirstTip(TipId.PLUS, tip, above = true, enabled = open) {
            // TalkBack announces the card as the Add menu when it opens (owner, 2026-12-07, trial board 12)
            val pane = stringResource(R.string.tour_plus_title)
            Surface(
                shape = RoundedCornerShape(if (wide != null) 28.dp else 24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 16.dp,
                modifier = Modifier.semantics { paneTitle = pane },
            ) {
                if (wide?.oneHanded == true) {
                    // One-handed (owner, 2026-12-01): a column beside the +, Add level with it, Trip above and Scan below
                    // As wide as the island beside it (owner, 2026-12-01): 6 dp edge and 76 dp buttons make its 88 dp
                    Column(Modifier.width(CORNER_W - 16.dp).padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SquareAction(R.drawable.ic_route, stringResource(R.string.menu_trip), onTrip, ONE_HAND_ACTION)
                        SquareAction(R.drawable.ic_collect, stringResource(R.string.add_new), onAdd, ONE_HAND_ACTION)
                        SquareAction(R.drawable.ic_scan, stringResource(R.string.add_scan), onScan, ONE_HAND_ACTION)
                    }
                } else if (wide != null) {
                    // Tablet (owner, 2026-12-01): a list rising straight up out of the +, Scan nearest it, Trip at the top
                    // As wide as the island under it (owner, 2026-12-01)
                    Column(Modifier.width(CORNER_W - 16.dp).padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SquareAction(R.drawable.ic_route, stringResource(R.string.menu_trip), onTrip, ONE_HAND_ACTION)
                        SquareAction(R.drawable.ic_collect, stringResource(R.string.add_new), onAdd, ONE_HAND_ACTION)
                        SquareAction(R.drawable.ic_scan, stringResource(R.string.add_scan), onScan, ONE_HAND_ACTION)
                    }
                } else Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SquareAction(R.drawable.ic_scan, stringResource(R.string.add_scan), onScan)
                    SquareAction(R.drawable.ic_collect, stringResource(R.string.add_new), onAdd)
                    // Trip from anywhere in two taps (#239); My book's menu keeps its entry
                    SquareAction(R.drawable.ic_route, stringResource(R.string.menu_trip), onTrip)
                }
            }
        }
    }
}

/** How far the + button's middle sits below the top of the one-handed island (its top padding and half the +). */
private val PLUS_BELOW_ISLAND_TOP = 44.dp
/** One-handed: each action as wide as the island allows. */
private val ONE_HAND_ACTION = CORNER_W - 16.dp - 12.dp
/** The one-handed column's height: three actions, two 6 dp gaps, 6 dp padding top and bottom. */
private val ONE_HAND_COLUMN_H = ONE_HAND_ACTION * 3 + 6.dp * 2 + 6.dp * 2

@Composable
private fun SquareAction(icon: Int, label: String, onClick: () -> Unit, side: androidx.compose.ui.unit.Dp = 84.dp) {
    val tick = rememberTick()
    Surface(
        onClick = { tick(); onClick() },
        modifier = if (side < 84.dp) Modifier.size(side) else Modifier.widthIn(min = side).heightIn(min = side),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 1)
        }
    }
}
