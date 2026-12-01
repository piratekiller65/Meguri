package io.github.thisisartman.collectibles.ui

import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.thisisartman.collectibles.BuildConfig

/**
 * "What's new" on the first open after an update (#77), in the owner's changelog format (2026-11-07): short sections,
 * one item per line, each starting with the feature's name. Never shown on a fresh install.
 */
object WhatsNew {
    private const val PREFS = "whats_new"
    private const val KEY_SEEN = "seen_version_code"

    class Section(val en: String, val ja: String, val items: List<Pair<String, String>>)

    /** Notes for this version; empty means nothing to show. */
    val current: List<Section> = listOf(
        Section(
            "Fixed in 0.7.4", "0.7.4の修正",
            listOf(
                "An extra tap on My book while it's open no longer crashes Meguri" to "「コレクション」を開いているときにもう一度タップしても、アプリが落ちなくなりました",
            ),
        ),
    )

    /** A release's notes, for the version chips (owner, 2026-12-01: chips at the bottom, where the thumb is). */
    class Release(val version: String, val sections: List<Section>)

    /**
     * This version first, then the last releases' notes as they shipped (taken from this file's history). Keep about
     * five: add the new version at the top when [current] changes, drop the oldest.
     */
    val releases: List<Release> = listOf(
        Release(BuildConfig.VERSION_NAME.substringBefore('-'), current),
        Release(
            "0.7.3",
            listOf(
            Section(
                "New in 0.7.3", "0.7.3の新機能",
                listOf(
                    "Shortcuts: tap Nearby again to search, hold + to scan, hold My book for Settings" to "ショートカット：「近く」をもう一度タップで検索、＋の長押しでスキャン、「コレクション」の長押しで設定",
                    "Hold a tile, then slide to Stamp, Ekitag or Card to collect" to "タイルを長押しして、スタンプ・エキタグ・カードまで指をずらして集める",
                    "Tips the first time you open a page. Show tips again is in Help and about" to "ページを初めて開いたときにヒントを表示。「ヘルプと情報」でもう一度表示できます",
                    "A short tour after setup, with Skip tour. Take the tour again is in Help and about" to "設定のあとに使い方ガイド（スキップできます）。「ヘルプと情報」からもう一度見られます",
                    "Photo suggestion after you collect" to "集めたあとに写真を提案",
                    "Settings, Notifications: a switch each for Alerts, Suggestions, Backups and Updates" to "設定 › 通知の種類：近くの通知・提案・バックアップ・アップデートをそれぞれオン・オフ",
                ),
            ),
            Section(
                "Fixed", "修正",
                listOf(
                    "Nearby shows the nearest few in each section, the rest fold away" to "近くは各セクションで近い順に表示、残りは折りたためます",
                    "Stamps and Cards are tabs; tile size is − and + in the sort menu" to "スタンプとカードはタブに。タイルの大きさは並べ替えメニューの−と＋で",
                    "The Alerts page says when notifications are off, with Turn on" to "「通知の種類」で近くの通知がオフのときはお知らせ、「オンにする」で戻せます",
                    "Get off alerts ring" to "降りる駅のお知らせが鳴るように",
                    "Asks before throwing away what you typed" to "入力した内容を消す前に確認します",
                    "Clearing a trip plan can be undone" to "トリップの予定を消しても元に戻せます",
                ),
            )
            ),
        ),
        Release(
            "0.7.2",
            listOf(
            Section(
                "New in 0.7.2", "0.7.2の新機能",
                listOf(
                    "Roadside stations, manhole and dam cards alert from 1 km" to "道の駅・マンホールカード・ダムカードは1km手前から通知",
                    "Location updates: Low power or High priority (Settings, Alerts)" to "位置の更新：省電力または高精度（設定 › 通知）",
                    "Stamp photos crop to their shape: circle or square" to "スタンプの写真は形に合わせて切り抜き：円または四角",
                    "Photo editor: Circle, Square or Free, and an Edit button on the photo" to "写真の編集：円・四角・自由、写真の上に編集ボタン",
                    "Update from inside the app (Help and about)" to "アプリ内でアップデート（ヘルプと情報）",
                    "Add from a backup: merge another phone's collection, pick what to keep" to "バックアップから追加：別のスマホのコレクションを統合、残す方を選べます",
                    "Shared photos get a suggested place from the text on them" to "共有した写真は、写っている文字から行き先を提案",
                ),
            ),
            Section(
                "Fixed", "修正",
                listOf(
                    "Travelling alerts no longer crash without location access" to "位置情報の許可がなくても移動中の通知が落ちなくなりました",
                    "Your best backup is never replaced by a much smaller one" to "いちばん良いバックアップが小さなものに置き換わりません",
                    "Place search sends only a rounded position" to "場所の検索はおおよその位置だけを送ります",
                ),
            )
            ),
        ),
        Release(
            "0.7.1",
            listOf(
            Section(
                "New in 0.7.1", "0.7.1の新機能",
                listOf(
                    "Places on Nearby: one page per station or shrine, with a ring that fills as you collect" to "近くに「場所」：駅や神社ごとに1ページ、集めるほど埋まるリング",
                    "Edit a photo: crop, rotate, straighten" to "写真の編集：切り抜き、回転、傾き補正",
                    "Add photos from a file, without replacing anything" to "ファイルから写真を追加（何も置き換えません）",
                    "Cover directions, read off the manhole card" to "マンホールカードから蓋の場所へ道案内",
                    "Long-press the icon for Add, My book and Trip" to "アイコンの長押しで追加・コレクション・トリップ",
                ),
            ),
            Section(
                "Fixed", "修正",
                listOf(
                    "Every find has the date it was added" to "すべての記録に追加した日付が入ります",
                    "Photos sort themselves: cards to the card, screenshots to the Ekitag" to "写真は自動で振り分け：カードはカードへ、スクリーンショットはエキタグへ",
                    "Alert distances: each category's distance in one list" to "通知の距離：カテゴリーごとの距離を1つの一覧に",
                    "Backups show their progress and when they finished" to "バックアップの進み具合と完了がわかります",
                ),
            )
            ),
        ),
        Release(
            "0.7.0",
            listOf(
            Section(
                "New in 0.7.0", "0.7.0の新機能",
                listOf(
                    "Ibaraki: download it in Settings, Catalogue, Regions" to "茨城県：設定 › カタログ › 地域からダウンロード",
                    "Ekitags can alert, at stations you get off at" to "エキタグも通知：降りる駅で",
                    "Check for updates, off unless you switch it on (Help and about)" to "アップデートの確認（オンにしたときだけ、ヘルプと情報）",
                ),
            ),
            Section(
                "Fixed", "修正",
                listOf(
                    "The first region you load comes in whole, with its offline map" to "最初に読み込む地域がすべて、オフライン地図と一緒に入ります",
                    "Maps open on your finds, not the whole world" to "地図は世界全体ではなく、記録の場所から開きます",
                    "Times follow your phone's 12 or 24-hour setting" to "時刻はスマホの12時間・24時間の設定に合わせます",
                    "Clearer words and counts on many screens" to "多くの画面で言葉と数をわかりやすく",
                ),
            )
            ),
        ),
    )

    fun shouldShow(context: Context): Boolean {
        if (current.isEmpty()) return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val seen = prefs.getLong(KEY_SEEN, -1L)
        if (seen >= BuildConfig.VERSION_CODE) return false
        val info = runCatching {
            if (Build.VERSION.SDK_INT >= 33) context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
            else @Suppress("DEPRECATION") context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        // A fresh install has nothing "new" to tell: remember this version quietly
        if (info != null && info.firstInstallTime == info.lastUpdateTime) { markSeen(context); return false }
        return true
    }

    fun markSeen(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY_SEEN, BuildConfig.VERSION_CODE.toLong()).apply()
    }
}

@Composable
fun WhatsNewDialog(onDismiss: () -> Unit) {
    val ja = isJapanese()
    // Laid out like AFinity's changelog (owner, 2026-11-10: "difficult to tell whether the changelog is scrollable"):
    // an icon, the title and the version in a pill, then the notes in an inset box whose rounded edge cuts them off,
    // so it reads as a box that scrolls; Close at the bottom
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        androidx.compose.material3.Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                androidx.compose.material3.Icon(
                    androidx.compose.ui.res.painterResource(io.github.thisisartman.collectibles.R.drawable.ic_new_releases),
                    contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(whatsNewTitle(), style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(10.dp))
                WhatsNewVersion()
                Spacer(Modifier.height(16.dp))
                androidx.compose.material3.Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                    // A visibly different tone from the dialog (the lowest container was the same white in light mode)
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                ) { WhatsNewNotes(Modifier.heightIn(max = 440.dp)) }
                androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = androidx.compose.ui.Alignment.CenterEnd) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(if (ja) "閉じる" else "Close") }
                }
            }
        }
    }
}

/** The title of What's new, in the dialog and in the tablet's sheet. */
@Composable
fun whatsNewTitle(): String = if (isJapanese()) "新しくなったこと" else "What's new"

/** This version's notes, section by section; scrolls inside [modifier]'s height (the dialog and the tablet's sheet). */
@Composable
fun WhatsNewNotes(modifier: Modifier = Modifier) {
    val ja = isJapanese()
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        WhatsNew.current.forEach { s ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (ja) s.ja else s.en, style = MaterialTheme.typography.titleMedium)
                // Bullets hang: a wrapped line starts under the text, not under the dot
                s.items.forEach { (en, jp) ->
                    androidx.compose.foundation.layout.Row {
                        Text("•", Modifier.width(16.dp), style = MaterialTheme.typography.bodyMedium)
                        Text(if (ja) jp else en, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

/**
 * The tablet sheet's notes: release [picked] of [WhatsNew.releases], then each earlier one under a line, so the
 * sheet's height is used; scrolls back to the top when another release is picked.
 */
@Composable
fun WhatsNewReleases(picked: Int, modifier: Modifier = Modifier) {
    val ja = isJapanese()
    val scroll = rememberScrollState()
    androidx.compose.runtime.LaunchedEffect(picked) { scroll.scrollTo(0) }
    Column(
        modifier.verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        WhatsNew.releases.drop(picked).forEachIndexed { k, r ->
            if (k > 0) androidx.compose.material3.HorizontalDivider()
            r.sections.forEach { s ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (ja) s.ja else s.en, style = MaterialTheme.typography.titleMedium)
                    s.items.forEach { (en, jp) ->
                        androidx.compose.foundation.layout.Row {
                            Text("•", Modifier.width(16.dp), style = MaterialTheme.typography.bodyMedium)
                            Text(if (ja) jp else en, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

/** The version as a pill under the title, in the dialog and in the tablet's sheet. */
@Composable
fun WhatsNewVersion(modifier: Modifier = Modifier) {
    androidx.compose.material3.Surface(
        modifier, shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            BuildConfig.VERSION_NAME, Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}
