package io.github.thisisartman.collectibles.mockup

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import io.github.thisisartman.collectibles.data.CollectionRepository
import io.github.thisisartman.collectibles.ui.CollectiblesTheme
import javax.inject.Inject

/**
 * Page-by-page mockups and checks (dev builds only, like eSaifu's): opens straight onto one page, no bottom bar, no
 * alerts.
 *
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page bulk-suggest --es dir /sdcard/Pictures/MeguriTest
 */
@AndroidEntryPoint
class MockupActivity : ComponentActivity() {
    @Inject lateinit var repo: CollectionRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val page = intent.getStringExtra("page").orEmpty()
        val dir = intent.getStringExtra("dir")
        setContent {
            CollectiblesTheme {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding()) { MockupPage(page, dir, repo) }
            }
        }
    }
}

/** Each page by its name; a new one adds its own line here. */
val MOCKUP_PAGES = listOf(
    "bulk-suggest" to "Reads every picture in --es dir and shows what #206 suggests; writes files/bulk-suggest.csv",
    "tablet-nearby" to "#151: Nearby on a wide window, three arrangements (A, B, C) beside the navigation rail",
    "tablet-nearby-2" to "#151 round 2: bottom-corner controls, list left or right, sheet or pinned, My book and Settings",
    "tablet-place" to "#151 round 3: what opens when a place is tapped, A to E",
    "tablet-book" to "#151 round 4: My book (A to D) and Settings (A to C) on the tablet",
    "tablet-trip" to "#151 round 5: Trip, Trip report and Collection check on the tablet",
    "tablet-editor" to "#151 round 6: the photo editor on the tablet, A to D",
    "tablet-whatsnew" to "#151 round 7: What's new on the tablet, A to C",
    "tablet-sheet-height" to "#309: upright sheet height on the tablet: 90%, sized to content, or half with a handle; short or long form",
    "one-handed" to "#306: one-handed mode on a tall phone, foldable or tablet: bottom taskbar, hand-side rail, or pull-down",
    "one-handed-2" to "#306 round 2: everything on the hand side: one corner cluster (stack, L, 2x2, arc), sheet beside it or half height, map always shown",
    "tall-phone" to "#306/#287: tall phone: search bar at the bottom (sheet header or above the sheet), sheet opens at 50%, stows to its handle",
    "editor-filter-place" to "#308: where Filter goes in the tablet editor: right island, left island, or a chip by the title",
    "whatsnew-landscape" to "#298 item 5: What's new in landscape: full height, sized to content on the hand's side, or with older releases",
)

@Composable
fun MockupPage(page: String, dir: String?, repo: CollectionRepository) {
    when (page) {
        "bulk-suggest" -> BulkSuggestPage(dir, repo)
        "tablet-nearby" -> TabletNearbyPage()
        "tablet-nearby-2" -> TabletNearby2Page()
        "tablet-place" -> TabletPlacePage()
        "tablet-book" -> TabletBookPage()
        "tablet-trip" -> TabletTripPage()
        "tablet-editor" -> TabletEditorPage()
        "tablet-whatsnew" -> TabletWhatsNewPage()
        "tablet-sheet-height" -> TabletSheetHeightPage()
        "one-handed" -> OneHandedPage()
        "one-handed-2" -> OneHanded2Page()
        "tall-phone" -> TallPhonePage()
        "editor-filter-place" -> EditorFilterPage()
        "whatsnew-landscape" -> WhatsNewLandscapePage()
        else -> Column(Modifier.padding(24.dp)) {
            Text(if (page.isEmpty()) "No page given" else "Unknown page: $page", style = MaterialTheme.typography.titleLarge)
            Text("Open one with --es page <name>. Pages:", Modifier.padding(top = 12.dp, bottom = 8.dp))
            MOCKUP_PAGES.forEach { (name, what) -> Text("$name: $what", Modifier.padding(vertical = 4.dp)) }
        }
    }
}
