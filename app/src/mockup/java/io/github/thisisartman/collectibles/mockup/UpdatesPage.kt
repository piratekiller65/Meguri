package io.github.thisisartman.collectibles.mockup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Owner, 2026-12-05: Check for updates fleshed out, in Help and About, after NewPipe, Seal, Mihon, Breezy Weather,
 * Kotatsu, Read You and Obtainium. A: one Updates page opened from a row in Help and in About. B: the same rows right
 * inside Help and About, the version row doing the check (Kotatsu). The result to show is picked at the top. Nothing
 * is saved and nothing is fetched.
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page updates
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesPage() {
    var variant by remember { mutableStateOf(0) }
    var result by remember { mutableStateOf(1) }
    var auto by remember { mutableStateOf(true) }
    var preview by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var lastChecked by remember { mutableStateOf("Today, 18:42 | You had the latest version") }
    var sheet by remember { mutableStateOf(false) }
    var skipAsk by remember { mutableStateOf(false) }
    var openPage by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val found = if (preview) "0.8.2 beta" else "0.8.2"

    fun checkNow() {
        if (checking) return
        checking = true
        scope.launch {
            delay(1200)
            checking = false
            when (result) {
                0 -> { lastChecked = "Just now | You have the latest version"; snackbar.showSnackbar("You have the latest version") }
                1 -> { lastChecked = "Just now | Meguri $found is out"; sheet = true }
                2 -> { lastChecked = "Just now | No internet"; snackbar.showSnackbar("No internet. Try again when you're online.") }
                else -> { lastChecked = "Just now | Couldn't reach GitHub"; snackbar.showSnackbar("Couldn't reach GitHub. Try again later.") }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("A: own page", "B: in the list").forEachIndexed { i, label ->
                    SegmentedButton(selected = variant == i, onClick = { variant = i; openPage = false }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("What Check for updates finds (for this mockup)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Latest", "Update", "Offline", "Error").forEachIndexed { i, label ->
                    SegmentedButton(selected = result == i, onClick = { result = i }, shape = SegmentedButtonDefaults.itemShape(i, 4)) { Text(label, maxLines = 1) }
                }
            }
            Spacer(Modifier.height(20.dp))

            val rows: @Composable () -> Unit = {
                CheckRow(checking, onClick = ::checkNow)
                InfoRow("Last checked", lastChecked)
                SwitchRow("Check automatically", "Once a day, from GitHub", auto) { auto = it }
                ChannelRow(preview) { preview = it }
                LinkRow("Installing updates", "What to do if Android or Play Protect warns you")
            }

            if (variant == 0) {
                if (!openPage) {
                    Section("Help") {
                        LinkRow("Keyboard and shortcuts", "")
                        LinkRow("Updates", "Meguri 0.8.1 | Last checked today, 18:42") { openPage = true }
                        LinkRow("Logs", "")
                    }
                    Spacer(Modifier.height(16.dp))
                    Section("About") {
                        LinkRow("Credits", "")
                        LinkRow("Updates", "Meguri 0.8.1 | Last checked today, 18:42") { openPage = true }
                        LinkRow("Licences", "")
                    }
                    Text("Both Updates rows open the same page. Tap one.", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { openPage = false }) { Text("< Back") }
                        Text("Updates", style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.height(8.dp))
                    rows()
                }
            } else {
                Section("Help") {
                    LinkRow("Keyboard and shortcuts", "")
                    rows()
                    LinkRow("Logs", "")
                }
                Spacer(Modifier.height(16.dp))
                Section("About") {
                    LinkRow("Credits", "")
                    rows()
                }
                Text("The same rows sit in both lists.", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(80.dp))
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }

    if (sheet) ModalBottomSheet(onDismissRequest = { sheet = false }) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.NewReleases, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Meguri $found is out", style = MaterialTheme.typography.headlineSmall)
            }
            Text("You have 0.8.1 | 30.4 MB download", Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Text("What's new", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            listOf(
                "Your own places can be a station, shrine, roadside station, dam, or city or town",
                "Check for updates: check now, last checked, Preview builds",
                "Sample text for this mockup",
            ).forEach { Text("• $it", Modifier.padding(vertical = 2.dp), style = MaterialTheme.typography.bodyMedium) }
            TextButton(onClick = {}, Modifier.padding(top = 4.dp)) { Text("Full release notes on GitHub") }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { sheet = false }, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Not now") }
                Button(onClick = { sheet = false }, Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.SystemUpdate, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Update")
                }
            }
            TextButton(onClick = { skipAsk = true }, Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp)) { Text("Skip this version") }
        }
    }

    if (skipAsk) AlertDialog(
        onDismissRequest = { skipAsk = false },
        title = { Text("Skip $found?") },
        text = { Text("Meguri won't remind you about $found again. You'll still hear when a newer version comes out.") },
        confirmButton = { TextButton(onClick = { skipAsk = false; sheet = false; scope.launch { snackbar.showSnackbar("Skipped $found") } }) { Text("Skip") } },
        dismissButton = { TextButton(onClick = { skipAsk = false }) { Text("Cancel") } },
    )
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = 4.dp))
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column { content() }
    }
}

@Composable
private fun CheckRow(checking: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(enabled = !checking, onClick = onClick).heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Check for updates", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(if (checking) "Checking GitHub…" else "Meguri 0.8.1 alpha", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (checking) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
    }
    HorizontalDivider()
}

@Composable
private fun InfoRow(title: String, sub: String) {
    Column(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider()
}

@Composable
private fun SwitchRow(title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!on) }.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = on, onCheckedChange = null)
    }
    HorizontalDivider()
}

@Composable
private fun ChannelRow(preview: Boolean, onChange: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text("Which versions", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(6.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("Stable", "Preview").forEachIndexed { i, label ->
                SegmentedButton(selected = preview == (i == 1), onClick = { onChange(i == 1) }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
            }
        }
        Text(
            if (preview) "Also offers test builds marked pre-release on GitHub. They can have rough edges." else "Only releases ready for everyone.",
            Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    HorizontalDivider()
}

@Composable
private fun LinkRow(title: String, sub: String, onClick: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
