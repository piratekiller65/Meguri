package io.github.thisisartman.collectibles.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** #242: tips and tour steps put each sentence on its own line. */
class SentenceLinesTest {
    @Test fun englishBreaksAfterEachSentence() = assertEquals(
        "Hold a tile, then slide and let go.\nYou can undo it.",
        "Hold a tile, then slide and let go. You can undo it.".oneSentencePerLine(),
    )

    @Test fun japaneseBreaksAfterEachSentence() = assertEquals(
        "タイルを長押しします。\nあとで取り消せます。",
        "タイルを長押しします。あとで取り消せます。".oneSentencePerLine(),
    )

    @Test fun oneSentenceStaysAsItIs() = assertEquals(
        "Tap Edit to crop or rotate this photo.",
        "Tap Edit to crop or rotate this photo.".oneSentencePerLine(),
    )

    @Test fun closingBracketStaysOnTheLine() = assertEquals("「設定」です。」", "「設定」です。」".oneSentencePerLine())
}
