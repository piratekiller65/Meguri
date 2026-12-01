package io.github.thisisartman.collectibles.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * The side setting as pictures (owner, 2026-12-01): a tablet held sideways, the map, and on the picked side the panel.
 * One-handed off: the two corner islands, the panel opening on that side. One-handed on: the one tall island on that
 * side with the sheet beside it. Tap a picture to pick it.
 */
@Composable
fun HandPicker(hand: Hand, oneHanded: Boolean, leftLabel: String, rightLabel: String, onPick: (Hand) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (h in listOf(Hand.LEFT, Hand.RIGHT)) {
            val picked = h == hand
            Surface(
                onClick = { onPick(h) },
                modifier = Modifier.weight(1f).semantics { selected = picked; role = Role.RadioButton },
                shape = RoundedCornerShape(16.dp),
                color = if (picked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(if (picked) 2.dp else 1.dp, if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(10.dp)) {
                    val map = MaterialTheme.colorScheme.surfaceVariant
                    val roads = MaterialTheme.colorScheme.outlineVariant
                    // The sheet is what the setting moves, so it carries the highlight; the islands stay neutral
                    val panel = if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest
                    val rows = if (picked) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.45f) else roads
                    val island = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    val frame = MaterialTheme.colorScheme.outline
                    Canvas(Modifier.fillMaxWidth().aspectRatio(1.6f)) {
                        drawTablet(h == Hand.LEFT, oneHanded, map, roads, panel, rows, island, frame)
                    }
                    Spacer(Modifier.size(8.dp))
                    Row(Modifier.heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (picked) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (h == Hand.LEFT) leftLabel else rightLabel, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/** A sideways tablet: its frame, the map with a few roads, the panel on [left] or right, and the islands. */
private fun DrawScope.drawTablet(left: Boolean, oneHanded: Boolean, map: Color, roads: Color, panel: Color, rows: Color, island: Color, frame: Color) {
    val w = size.width; val h = size.height
    val r = CornerRadius(w * 0.05f)
    drawRoundRect(map, size = size, cornerRadius = r)
    // A few roads, so it reads as a map
    val road = Stroke(width = w * 0.012f)
    drawLine(roads, Offset(0f, h * 0.35f), Offset(w, h * 0.55f), strokeWidth = road.width)
    drawLine(roads, Offset(w * 0.55f, 0f), Offset(w * 0.4f, h), strokeWidth = road.width)
    drawLine(roads, Offset(0f, h * 0.8f), Offset(w * 0.6f, h * 0.15f), strokeWidth = road.width)
    val pad = w * 0.025f
    val islandW = w * 0.09f
    val panelW = w * 0.32f
    // The panel: beside the island on the picked side, most of the height
    val panelTop = h * 0.12f
    val panelX = if (left) pad + islandW + pad else w - pad - islandW - pad - panelW
    drawRoundRect(panel, Offset(panelX, panelTop), Size(panelW, h - panelTop), CornerRadius(w * 0.03f))
    // Rows on the panel
    for (i in 0 until 4) {
        val y = panelTop + h * 0.1f + i * h * 0.16f
        drawRoundRect(rows, Offset(panelX + panelW * 0.1f, y), Size(panelW * 0.8f, h * 0.07f), CornerRadius(h * 0.02f))
    }
    val ir = CornerRadius(islandW * 0.45f)
    if (oneHanded) {
        // One tall island on the picked side
        val ih = h * 0.72f
        drawRoundRect(island, Offset(if (left) pad else w - pad - islandW, h - pad - ih), Size(islandW, ih), ir)
    } else {
        // The two corner islands
        val ih = h * 0.3f
        drawRoundRect(island, Offset(pad, h - pad - ih), Size(islandW, ih), ir)
        drawRoundRect(island, Offset(w - pad - islandW, h - pad - ih), Size(islandW, ih), ir)
    }
    drawRoundRect(frame, size = size, cornerRadius = r, style = Stroke(width = w * 0.012f))
}
