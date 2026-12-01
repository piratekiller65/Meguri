package io.github.thisisartman.collectibles.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * Every pressed highlight is a rounded square (#316), like the bottom bar's pill behind My book: never a hard rectangle
 * past a rounded control, never a circle spilling out of it.
 */
object TapShapes {
    /** Rows, tiles and cards: the bar pill's 16 dp. */
    val Default = RoundedCornerShape(16.dp)
}

/**
 * Clips what follows to [shape], so the clickable, toggleable or selectable put right after it shows its ripple in
 * that shape. Give a control with its own corners (a card, a pill, a round swatch) that same shape.
 */
fun Modifier.tapShape(shape: Shape = TapShapes.Default): Modifier = clip(shape)

/** [tapShape] and a plain click in one: the usual case. */
fun Modifier.tapShape(
    shape: Shape = TapShapes.Default,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = clip(shape).clickable(enabled = enabled, onClickLabel = onClickLabel, role = role, onClick = onClick)
