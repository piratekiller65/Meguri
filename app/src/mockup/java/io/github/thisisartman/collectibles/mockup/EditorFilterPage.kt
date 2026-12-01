package io.github.thisisartman.collectibles.mockup

import androidx.compose.foundation.background

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Rotate90DegreesCw
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * #308 (owner, 2026-12-01): where Filter (#295) goes in the tablet editor; it wasn't in round 6's mockup. The
 * controller layout as built (frames on the left island; Rotate, Reset and Save on the right; Straighten along the
 * bottom) with Filter in three places:
 *  A  the right island, above Rotate (the build today)
 *  B  the left island, under the frames
 *  C  a chip at the top right, in line with the title
 * Filter works: on, the stamp shows cleaned (white paper, crisp ink).
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page editor-filter-place
 */
private enum class FilterFrame { CIRCLE, SQUARE, FREE, CORNERS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorFilterPage() {
    var opt by rememberSaveable { mutableIntStateOf(0) }
    var frame by rememberSaveable { mutableStateOf(FilterFrame.CIRCLE) }
    var turns by rememberSaveable { mutableIntStateOf(0) }
    var straighten by rememberSaveable { mutableFloatStateOf(0f) }
    var filter by rememberSaveable { mutableStateOf(true) }
    fun reset() { frame = FilterFrame.FREE; turns = 0; straighten = 0f }
    Surface(Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val filterSwitch = @Composable {
                Switch(checked = filter, onCheckedChange = { filter = it })
                Text("Filter", style = MaterialTheme.typography.labelMedium)
            }
            // Title row; C puts the Filter chip at its right end
            Row(Modifier.align(Alignment.TopStart).fillMaxWidth().padding(top = 56.dp, start = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {}) { Icon(Icons.Outlined.Close, "Cancel", tint = Color.White) }
                Text("Edit photo", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.weight(1f))
                if (opt == 2) FilterChip(
                    selected = filter, onClick = { filter = !filter }, label = { Text("Filter") },
                    leadingIcon = if (filter) { { Icon(Icons.Filled.Check, null, Modifier.size(FilterChipDefaults.IconSize)) } } else null,
                    colors = FilterChipDefaults.filterChipColors(labelColor = Color.White),
                )
            }
            FilterPhoto(
                Modifier.align(Alignment.Center).fillMaxSize().padding(start = CORNER_W + 16.dp, end = CORNER_W + 16.dp, top = 120.dp, bottom = 88.dp),
                frame, turns, straighten, filter,
            )
            FilterIsland(Modifier.align(Alignment.BottomStart)) {
                listOf(
                    Triple(FilterFrame.CIRCLE, Icons.Outlined.Circle, "Circle"), Triple(FilterFrame.SQUARE, Icons.Outlined.CropSquare, "Square"),
                    Triple(FilterFrame.FREE, Icons.Outlined.CropFree, "Free"), Triple(FilterFrame.CORNERS, Icons.Outlined.DocumentScanner, "Corners"),
                ).forEach { (f, i, l) -> FrameToggle(i, l, frame == f) { frame = f } }
                if (opt == 1) {
                    HorizontalDivider(Modifier.width(56.dp).padding(vertical = 4.dp), color = Color.DarkGray)
                    filterSwitch()
                }
            }
            FilterIsland(Modifier.align(Alignment.BottomEnd)) {
                if (opt == 0) filterSwitch()
                EditButton(Icons.Outlined.Rotate90DegreesCw, "Rotate") { turns = (turns + 1) % 4 }
                EditButton(Icons.Outlined.RestartAlt, "Reset") { reset() }
                Button(onClick = {}, contentPadding = PaddingValues(horizontal = 8.dp), modifier = Modifier.width(80.dp).heightIn(min = 48.dp).padding(vertical = 4.dp)) { Text("Save", maxLines = 1) }
            }
            Row(
                Modifier.align(Alignment.BottomCenter).padding(start = CORNER_W + 16.dp, end = CORNER_W + 16.dp, bottom = 20.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Straighten, "Straighten", tint = Color.White)
                Spacer(Modifier.width(12.dp))
                Slider(
                    straighten, { straighten = it }, Modifier.weight(1f), valueRange = -15f..15f, enabled = frame != FilterFrame.CORNERS,
                    colors = SliderDefaults.colors(inactiveTrackColor = Color.DarkGray),
                )
                Text("%+.1f°".format(straighten), style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(56.dp).padding(start = 8.dp))
            }

            // Mockup switch only
            Column(Modifier.align(Alignment.TopCenter).padding(top = 8.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface) {
                    SingleChoiceSegmentedButtonRow {
                        listOf("A", "B", "C").forEachIndexed { i, l -> SegmentedButton(selected = opt == i, onClick = { opt = i }, shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(l) } }
                    }
                }
                Text("Mockup only", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
            }
        }
    }
}

/** A stand-in stamp on paper under the frame. Filter on: white paper and crisp red ink; off: the paper as shot. */
@Composable
private fun FilterPhoto(modifier: Modifier, frame: FilterFrame, turns: Int, straighten: Float, filter: Boolean) {
    Canvas(modifier.clipToBounds()) {
        val side = min(size.width, size.height) * 0.86f
        val c = Offset(size.width / 2, size.height / 2)
        val paper = if (filter) Color(0xFFFBFAF6) else Color(0xFFD9CCB0)
        val ink = if (filter) Color(0xFFC8102E) else Color(0xFF9C4A45)
        rotate(turns * 90f + straighten, c) {
            drawRect(paper, topLeft = Offset(c.x - side * 0.75f, c.y - side * 0.6f), size = Size(side * 1.5f, side * 1.2f))
            if (!filter) drawCircle(Color(0x22604020), radius = side * 0.5f, center = Offset(c.x + side * 0.3f, c.y + side * 0.25f))
            drawCircle(ink, radius = side * 0.36f, center = c, style = Stroke(width = side * 0.04f))
            drawRect(ink, topLeft = Offset(c.x - side * 0.16f, c.y - side * 0.05f), size = Size(side * 0.32f, side * 0.1f))
            drawRect(ink, topLeft = Offset(c.x - side * 0.05f, c.y - side * 0.22f), size = Size(side * 0.1f, side * 0.14f))
        }
        val line = Stroke(width = 3.dp.toPx())
        when (frame) {
            FilterFrame.CIRCLE -> drawCircle(Color.White, radius = side / 2, center = c, style = line)
            FilterFrame.SQUARE -> drawRect(Color.White, topLeft = Offset(c.x - side / 2, c.y - side / 2), size = Size(side, side), style = line)
            FilterFrame.FREE -> drawRect(Color.White, topLeft = Offset(c.x - side * 0.6f, c.y - side * 0.42f), size = Size(side * 1.2f, side * 0.84f), style = line)
            FilterFrame.CORNERS -> {
                val pts = listOf(Offset(c.x - side * 0.62f, c.y - side * 0.45f), Offset(c.x + side * 0.6f, c.y - side * 0.4f), Offset(c.x + side * 0.64f, c.y + side * 0.44f), Offset(c.x - side * 0.58f, c.y + side * 0.42f))
                val p = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) }; close() }
                drawPath(p, Color.White, style = line)
                pts.forEach { drawCircle(Color.White, radius = 10.dp.toPx(), center = it) }
            }
        }
    }
}

@Composable
private fun FrameToggle(icon: ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconToggleButton(checked = on, onCheckedChange = { onClick() }, modifier = Modifier.size(52.dp)) { Icon(icon, label) }
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun EditButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick, modifier = Modifier.size(52.dp)) { Icon(icon, label, tint = Color.White) }
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun FilterIsland(modifier: Modifier, content: @Composable () -> Unit) {
    Surface(modifier.padding(8.dp).width(CORNER_W - 16.dp), shape = RoundedCornerShape(28.dp), color = Color(0xFF242424), contentColor = Color.White, shadowElevation = 6.dp) {
        Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
}
