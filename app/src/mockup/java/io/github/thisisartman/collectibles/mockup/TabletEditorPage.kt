package io.github.thisisartman.collectibles.mockup

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.PanoramaFishEye
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlin.math.min

/**
 * #151, round 6 (owner, 2026-11-30): the photo editor on a tablet, before any real build. The phone editor's controls
 * (Circle, Square, Free; Rotate, Straighten, Reset; Cancel, Save; drag and pinch under a fixed frame), laid out four ways:
 *  A  Google Photos: the photo large, tools in a strip along the bottom, Cancel and Save at the top
 *  B  side panel (Snapseed, Lightroom): tools in a panel on the right, Save pinned at its bottom
 *  C  controller: shapes on the left island, Rotate, Reset and Save on the right, Straighten along the bottom between
 *  D  the phone layout, bigger
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page tablet-editor
 */
private enum class Frame { CIRCLE, SQUARE, FREE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabletEditorPage() {
    var opt by rememberSaveable { mutableIntStateOf(0) }
    var frame by rememberSaveable { mutableStateOf(Frame.CIRCLE) }
    var turns by rememberSaveable { mutableIntStateOf(0) }
    var straighten by rememberSaveable { mutableFloatStateOf(0f) }
    fun reset() { frame = Frame.CIRCLE; turns = 0; straighten = 0f }
    Surface(Modifier.fillMaxSize(), color = Color(0xFF111111), contentColor = Color.White) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val portrait = maxWidth < maxHeight
            val photo = @Composable { m: Modifier -> PhotoCanvas(m, frame, turns, straighten) }
            val shapes = @Composable { vertical: Boolean ->
                val items = listOf(Triple(Frame.CIRCLE, Icons.Filled.PanoramaFishEye, "Circle"), Triple(Frame.SQUARE, Icons.Filled.CropSquare, "Square"), Triple(Frame.FREE, Icons.Filled.CropFree, "Free"))
                if (vertical) Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { items.forEach { (f, i, l) -> ToolToggle(i, l, frame == f) { frame = f } } }
                else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items.forEach { (f, i, l) -> ToolToggle(i, l, frame == f) { frame = f } } }
            }
            val straightenRow = @Composable { m: Modifier ->
                Row(m, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Straighten, null); Text("Straighten", Modifier.padding(horizontal = 8.dp))
                    Slider(straighten, { straighten = it }, valueRange = -45f..45f, modifier = Modifier.weight(1f))
                    Text("${straighten.toInt()}°", Modifier.width(44.dp))
                }
            }
            val save = @Composable { m: Modifier -> Button(onClick = {}, m.heightIn(min = 48.dp)) { Text("Save") } }
            val cancel = @Composable { TextButton(onClick = {}) { Text("Cancel") } }

            when (opt) {
                // A: Google Photos: Cancel and Save on top, the photo large, tools along the bottom
                0 -> Column(Modifier.fillMaxSize().padding(top = 56.dp)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        cancel(); Spacer(Modifier.weight(1f)); save(Modifier)
                    }
                    photo(Modifier.weight(1f).fillMaxWidth().padding(24.dp))
                    straightenRow(Modifier.fillMaxWidth().padding(horizontal = 48.dp))
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        shapes(false); Spacer(Modifier.width(32.dp))
                        ToolButton(Icons.AutoMirrored.Filled.RotateRight, "Rotate") { turns = (turns + 1) % 4 }
                        ToolButton(Icons.Filled.Restore, "Reset") { reset() }
                    }
                }
                // B: side panel: the photo on the left, tools on the right, Save pinned at the panel's bottom (portrait: under)
                1 -> if (!portrait) Row(Modifier.fillMaxSize().padding(top = 56.dp)) {
                    photo(Modifier.weight(1f).fillMaxHeight().padding(24.dp))
                    Surface(Modifier.width(360.dp).fillMaxHeight(), color = Color(0xFF1E1E1E), contentColor = Color.White) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text("Crop frame", style = MaterialTheme.typography.titleMedium); shapes(false)
                            Text("Adjust", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                ToolButton(Icons.AutoMirrored.Filled.RotateRight, "Rotate") { turns = (turns + 1) % 4 }
                                ToolButton(Icons.Filled.Restore, "Reset") { reset() }
                            }
                            straightenRow(Modifier.fillMaxWidth())
                            Spacer(Modifier.weight(1f))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { OutlinedButton(onClick = {}, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }; save(Modifier.weight(1f)) }
                        }
                    }
                } else Column(Modifier.fillMaxSize().padding(top = 56.dp)) {
                    photo(Modifier.weight(1f).fillMaxWidth().padding(24.dp))
                    Surface(color = Color(0xFF1E1E1E), contentColor = Color.White) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) { shapes(false); Spacer(Modifier.weight(1f)); ToolButton(Icons.AutoMirrored.Filled.RotateRight, "Rotate") { turns = (turns + 1) % 4 }; ToolButton(Icons.Filled.Restore, "Reset") { reset() } }
                            straightenRow(Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { OutlinedButton(onClick = {}, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }; save(Modifier.weight(1f)) }
                        }
                    }
                }
                // C: controller: shapes under the left thumb, Rotate, Reset and Save under the right, Straighten between
                2 -> Box(Modifier.fillMaxSize()) {
                    Row(Modifier.align(Alignment.TopStart).padding(top = 56.dp, start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {}) { Icon(Icons.Filled.Close, "Cancel") }; Text("Edit photo", style = MaterialTheme.typography.titleLarge)
                    }
                    photo(Modifier.align(Alignment.Center).fillMaxSize().padding(start = 120.dp, end = 120.dp, top = 110.dp, bottom = 120.dp))
                    Island(Modifier.align(Alignment.BottomStart)) { shapes(true) }
                    Island(Modifier.align(Alignment.BottomEnd)) {
                        ToolButton(Icons.AutoMirrored.Filled.RotateRight, "Rotate") { turns = (turns + 1) % 4 }
                        ToolButton(Icons.Filled.Restore, "Reset") { reset() }
                        save(Modifier.padding(top = 8.dp))
                    }
                    straightenRow(Modifier.align(Alignment.BottomCenter).padding(start = 130.dp, end = 130.dp, bottom = 28.dp).fillMaxWidth())
                }
                // D: the phone layout, bigger
                else -> Column(Modifier.fillMaxSize().padding(top = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {}) { Icon(Icons.Filled.Close, "Cancel") }; Text("Edit photo", style = MaterialTheme.typography.titleLarge)
                    }
                    photo(Modifier.weight(1f).fillMaxWidth().padding(16.dp))
                    shapes(false)
                    Row(Modifier.padding(8.dp)) {
                        ToolButton(Icons.AutoMirrored.Filled.RotateRight, "Rotate") { turns = (turns + 1) % 4 }
                        ToolButton(Icons.Filled.Restore, "Reset") { reset() }
                    }
                    straightenRow(Modifier.width(520.dp))
                    Row(Modifier.width(520.dp).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = {}, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }; save(Modifier.weight(1f))
                    }
                }
            }

            // Mockup switch only
            Surface(Modifier.align(Alignment.TopCenter).padding(top = 8.dp), color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface) {
                SingleChoiceSegmentedButtonRow {
                    listOf("A", "B", "C", "D").forEachIndexed { i, l -> SegmentedButton(selected = opt == i, onClick = { opt = i }, shape = SegmentedButtonDefaults.itemShape(i, 4)) { Text(l) } }
                }
            }
        }
    }
}

/** A stand-in photo (a round stamp on paper) under the fixed crop frame: the frame stays, the photo turns. */
@Composable
private fun PhotoCanvas(modifier: Modifier, frame: Frame, turns: Int, straighten: Float) {
    Canvas(modifier.clipToBounds()) {
        val side = min(size.width, size.height) * 0.86f
        val c = Offset(size.width / 2, size.height / 2)
        rotate(turns * 90f + straighten, c) {
            drawRect(Color(0xFFEDE3CF), topLeft = Offset(c.x - side * 0.75f, c.y - side * 0.6f), size = Size(side * 1.5f, side * 1.2f))
            drawCircle(Color(0xFFB3261E), radius = side * 0.36f, center = c, style = Stroke(width = side * 0.04f))
            drawRect(Color(0xFFB3261E), topLeft = Offset(c.x - side * 0.16f, c.y - side * 0.05f), size = Size(side * 0.32f, side * 0.1f))
            drawRect(Color(0xFFB3261E), topLeft = Offset(c.x - side * 0.05f, c.y - side * 0.22f), size = Size(side * 0.1f, side * 0.14f))
        }
        // Dim outside the frame, then the frame line
        val frameColor = Color.White
        when (frame) {
            Frame.CIRCLE -> drawCircle(frameColor, radius = side / 2, center = c, style = Stroke(width = 3.dp.toPx()))
            Frame.SQUARE -> drawRect(frameColor, topLeft = Offset(c.x - side / 2, c.y - side / 2), size = Size(side, side), style = Stroke(width = 3.dp.toPx()))
            Frame.FREE -> drawRect(frameColor, topLeft = Offset(c.x - side * 0.6f, c.y - side * 0.42f), size = Size(side * 1.2f, side * 0.84f), style = Stroke(width = 3.dp.toPx()))
        }
    }
}

@Composable
private fun ToolToggle(icon: ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconToggleButton(checked = on, onCheckedChange = { onClick() }, modifier = Modifier.size(52.dp)) { Icon(icon, label) }
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ToolButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick, modifier = Modifier.size(52.dp)) { Icon(icon, label) }
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun Island(modifier: Modifier, content: @Composable () -> Unit) {
    Surface(modifier.padding(12.dp), shape = RoundedCornerShape(28.dp), color = Color(0xFF242424), contentColor = Color.White, shadowElevation = 6.dp) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
}
