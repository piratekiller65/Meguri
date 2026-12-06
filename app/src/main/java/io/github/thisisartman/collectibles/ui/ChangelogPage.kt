package io.github.thisisartman.collectibles.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.util.Locale

/** Where every release, its downloads and its full notes are. */
const val RELEASES_URL = "https://github.com/thisisartman/Meguri/releases"

/** The changelog page's title, in Help and about and on its own page. */
@Composable
fun changelogTitle(): String = if (isJapanese()) "変更履歴" else "Changelog"

/**
 * Every release Meguri carries, newest first (owner, 2026-12-01: What's new shows the recent three, More leads here,
 * with a reminder that GitHub has them all). Each release is a card: its version, when it came out and its notes by
 * section; the newest three start open, the older ones fold to their header and open on a tap.
 */
@Composable
fun ChangelogPage() {
    val ja = isJapanese()
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // GitHub: every release, its download and its full notes
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (ja) "すべてのリリースはGitHubにあります" else "Every release is on GitHub",
                    style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    if (ja) "各バージョンのダウンロードと、もっと詳しい変更点が見られます。" else "Each version's download and its full release notes.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                FilledTonalButton(onClick = { runCatching { uri.openUri(RELEASES_URL) } }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (ja) "GitHubで見る" else "Open GitHub")
                }
            }
        }
        WhatsNew.releases.forEachIndexed { i, r -> ReleaseCard(r, latest = i == 0, startOpen = i < 3) }
        Spacer(Modifier.size(8.dp))
    }
}

@Composable
private fun ReleaseCard(r: WhatsNew.Release, latest: Boolean, startOpen: Boolean) {
    val ja = isJapanese()
    var open by rememberSaveable(r.version) { mutableStateOf(startOpen) }
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
    val count = r.sections.sumOf { it.items.size }
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .clickable(role = Role.Button, onClickLabel = if (open) (if (ja) "閉じる" else "Fold") else (if (ja) "開く" else "Open")) { open = !open }
                    .heightIn(min = 64.dp).padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (latest) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        r.version, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelLarge,
                        color = if (latest) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        if (latest) (if (ja) "最新" else "Latest") else releaseDate(r.date) ?: "",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        listOfNotNull(if (latest) releaseDate(r.date) else null, if (ja) "${count}件の変更" else if (count == 1) "1 change" else "$count changes").joinToString(" | "),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(Icons.Filled.ExpandMore, contentDescription = null, modifier = Modifier.rotate(turn))
            }
            AnimatedVisibility(open) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    r.sections.forEach { ReleaseSection(it) }
                }
            }
        }
    }
}

/** One section of a release's notes: an icon for its kind, its title, then one line per change with a hanging bullet. */
@Composable
fun ReleaseSection(s: WhatsNew.Section) {
    val ja = isJapanese()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(sectionIcon(s.en), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (ja) s.ja else s.en, style = MaterialTheme.typography.titleSmall)
        }
        s.items.forEach { (en, jp) ->
            Row(Modifier.padding(start = 4.dp)) {
                Text("•", Modifier.width(18.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (ja) jp else en, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private fun sectionIcon(title: String): ImageVector = when {
    title.startsWith("Fixed") -> Icons.Outlined.Build
    title.startsWith("New") || title.startsWith("Also new") -> Icons.Outlined.AutoAwesome
    title.startsWith("Better") || title.startsWith("Faster") || title.startsWith("Settings") -> Icons.Outlined.Tune
    else -> Icons.Outlined.NewReleases
}

/** "29 Nov 2026" / "2026/11/29" in the phone's own style; null when the date is unknown. */
private fun releaseDate(iso: String?): String? = iso?.let {
    // Through Dates, so an English (US) phone reads "29 Nov 2026" too (trial 0.8.2)
    runCatching {
        val day = LocalDate.parse(it)
        Dates.day(java.util.Calendar.getInstance().apply { clear(); set(day.year, day.monthValue - 1, day.dayOfMonth, 12, 0) }.timeInMillis, Locale.getDefault())
    }.getOrNull()
}
