package io.github.thisisartman.collectibles.mockup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.thisisartman.collectibles.data.CollectiblesDb
import io.github.thisisartman.collectibles.ui.BookScreen
import io.github.thisisartman.collectibles.ui.LocalBookNotice
import io.github.thisisartman.collectibles.ui.MainViewModel

/**
 * Owner, 2026-12-02: the place-names notice at the top of My book. The real My book, with the notice in its slot above
 * the summary; Review opens the review. Other taps land on a stand-in page (they are not part of this mockup).
 *   adb shell am start -n io.github.thisisartman.collectibles.dev/io.github.thisisartman.collectibles.mockup.MockupActivity --es page book-notice
 */
@Composable
fun BookNoticePage(db: CollectiblesDb) {
    val vm: MainViewModel = hiltViewModel()
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val places by produceState(emptyList<OneName>()) { value = oneNamePlaces(db) }
    var review by remember { mutableStateOf(false) }
    if (review) {
        BackHandler { review = false }
        NameReview(places, back = { review = false })
        return
    }
    val notice: (@Composable () -> Unit)? = if (places.isEmpty()) null else { { NameNotice(places) { review = true } } }
    CompositionLocalProvider(LocalBookNotice provides notice) {
        // Four parts, so none of the stand-ins below (one to three parts) can match My book itself
        NavHost(nav, startDestination = "mockup/book/with/notice") {
            composable("mockup/book/with/notice") { BookScreen(vm, nav, snackbar) }
            composable("{a}") { NotHere(nav) }
            composable("{a}/{b}") { NotHere(nav) }
            composable("{a}/{b}/{c}") { NotHere(nav) }
        }
    }
}

@Composable
private fun NotHere(nav: NavHostController) = Column(Modifier.padding(24.dp)) {
    Text("Not part of this mockup: only the place-names notice is.")
    TextButton(onClick = { nav.popBackStack() }) { Text("Back to My book") }
}
