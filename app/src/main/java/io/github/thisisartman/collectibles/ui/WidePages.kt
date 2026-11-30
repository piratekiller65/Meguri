package io.github.thisisartman.collectibles.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import io.github.thisisartman.collectibles.R

/** The gap above My book's and Settings' sheet when it goes nearly to the top (landscape, from the mockup). */
private val PAGE_TOP = 64.dp

/** Room at the left and right inside a tablet sheet, before each pane's own padding. */
private val SHEET_SIDE = 16.dp

/**
 * The space at the top of a sheet that stays where it is. No grip: these sheets can't be dragged, and a grip that does
 * nothing reads as broken (layout pass, 2026-12-01).
 */
@Composable
private fun SheetGrip() {
    Spacer(Modifier.fillMaxWidth().height(12.dp))
}

/**
 * My book and Settings on a tablet (#151, owner 2026-11-30): a sheet between the corner islands, over [backdrop].
 * Sideways it goes nearly to the top, the list on the left and the chosen page on the right, whichever hand holds the
 * tablet (only Nearby follows the hand). Upright it is only as tall as what is in it (up to 90 %), and a chosen page
 * ([pageOpen]) shows in place of the list, with its own back arrow. In the sheet a page's scrolling part takes
 * `weight(1f, fill = false)`, so an upright sheet stays as short as its content.
 */
@Composable
fun WidePanes(
    wide: Wide, pageOpen: Boolean,
    backdrop: @Composable () -> Unit,
    list: @Composable ColumnScope.() -> Unit,
    page: @Composable ColumnScope.() -> Unit,
    /** The sheet's height as drawn, in px (Trip frames its route above an upright sheet). */
    onSheetHeight: (Int) -> Unit = {},
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        backdrop()
        val place = if (wide.portrait) {
            Modifier.align(Alignment.BottomCenter).padding(horizontal = CORNER_W).fillMaxWidth()
                .heightIn(max = maxHeight * 0.9f).wrapContentHeight(Alignment.Bottom)
        } else {
            Modifier.align(Alignment.BottomCenter).padding(start = CORNER_W, end = CORNER_W, top = PAGE_TOP).fillMaxSize()
        }
        Surface(
            place.onSizeChanged { onSheetHeight(it.height) }, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), shadowElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column {
                SheetGrip()
                // A little room at the sides inside the sheet (owner, 2026-12-01), on both panes
                if (wide.portrait) {
                    Column(Modifier.padding(horizontal = SHEET_SIDE)) { if (pageOpen) page() else list() }
                } else Row(Modifier.fillMaxSize()) {
                    Column(Modifier.width(PANEL_W).fillMaxHeight().padding(start = SHEET_SIDE, end = SHEET_SIDE / 2)) { list() }
                    VerticalDivider()
                    Column(Modifier.weight(1f).fillMaxHeight().padding(start = SHEET_SIDE / 2, end = SHEET_SIDE)) { page() }
                }
            }
        }
    }
}

/**
 * The map behind My book's and Settings' sheets on a tablet: where you collected (#151, My book upright = layout A).
 * A tap on a pin opens its place when [interactive].
 */
@Composable
fun WideBackdropMap(vm: MainViewModel, nav: NavHostController, interactive: Boolean) {
    val rows by vm.rows.collectAsStateWithLifecycle()
    val pins = remember(rows) { rows.filter { it.collected }.mapNotNull { it.toPin() } }
    MeguriMap(
        pins, null, Modifier.fillMaxSize(), interactive = interactive,
        onPinTap = { if (interactive) nav.openItem(it) }, memoryKey = null, fitAllPins = true,
    )
}

/** A title row in a tablet sheet: an optional back arrow, then the title (as the place page's row in Nearby's sheet). */
@Composable
fun WideSheetTitle(title: String, onBack: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = if (onBack != null) 4.dp else 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
        Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * What's new on a tablet (#151, option B): in a sheet where Nearby's sheet sits, like a place, with a back arrow and the
 * map still in view; sideways on the hand's side at full height, upright between the islands and only as tall as the
 * notes. Back and the arrow close it. Only this version's notes are in the app, so there are no version chips yet.
 */
@Composable
fun WideWhatsNewSheet(wide: Wide, onClose: () -> Unit) {
    val hand = Handedness.hand(LocalContext.current)
    BackHandler(onBack = onClose)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val place = if (wide.portrait) {
            Modifier.align(Alignment.BottomCenter).padding(horizontal = CORNER_W).fillMaxWidth()
                .heightIn(max = maxHeight * 0.9f).wrapContentHeight(Alignment.Bottom)
        } else {
            val left = WideLayout.sheetOnLeft(hand)
            // Nearby's sheet at full height: 72 dp below the top
            Modifier.align(if (left) Alignment.BottomStart else Alignment.BottomEnd)
                .padding(start = if (left) CORNER_W else 0.dp, end = if (left) 0.dp else CORNER_W, top = 72.dp)
                .width(PANEL_W).fillMaxHeight()
        }
        Surface(
            place, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), shadowElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column {
                SheetGrip()
                WideSheetTitle(whatsNewTitle(), onBack = onClose)
                WhatsNewVersion(Modifier.padding(start = 16.dp, top = 4.dp))
                WhatsNewNotes(Modifier.weight(1f, fill = false).padding(bottom = 8.dp))
            }
        }
    }
}
