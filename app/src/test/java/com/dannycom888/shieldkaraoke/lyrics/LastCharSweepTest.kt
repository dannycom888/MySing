package com.dannycom888.shieldkaraoke.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.1.8 regression for the user's device report "正在唱的那行
 * 歌词高亮的地方会缺一两个字": on 《流星雨》 (F4) the current
 * line rendered without its final character — 样 on
 * 「牵你手 跟着我走 风再大又怎样」 and 向 on
 * 「你有了我 再也不会迷路方向」, in the base layer as well as
 * the sweep. The root cause was the current line's fit (see
 * LyricsView / LyricFit.fittedFontSize); these tests pin the
 * OTHER half of the finding — the parser and the per-char
 * timings were never the problem — using the two lines
 * verbatim from the real enhanced LRC
 * (karaoke-convert/output/music chinese boy/F4 - 流星雨.lrc),
 * trailing end-marker fragments and all.
 */
class LastCharSweepTest {

    private val lineYang =
        "[00:52.25]<00:52.25>牵<00:52.69>你<00:53.14>手<00:53.58> <00:54.03>跟" +
            "<00:54.48>着<00:54.92>我<00:55.37>走<00:55.81> <00:56.26>风<00:56.71>再" +
            "<00:57.15>大<00:57.60>又<00:58.04>怎<00:58.49>样<00:58.94>"

    private val lineXiang =
        "[00:58.94]<00:58.94>你<00:59.53>有<01:00.12>了<01:00.71>我<01:01.31> " +
            "<01:01.90>再<01:02.49>也<01:03.09>不<01:03.68>会<01:04.27>迷<01:04.87>路" +
            "<01:05.46>方<01:06.05>向<01:06.65>"

    private fun parsed(): List<LyricLine> = LrcParser.parse(lineYang + "\n" + lineXiang)

    @Test
    fun theFinalCharactersAreInTheParsedText() {
        val lines = parsed()
        assertEquals(2, lines.size)
        assertEquals("牵你手 跟着我走 风再大又怎样", lines[0].text)
        assertEquals("你有了我 再也不会迷路方向", lines[1].text)
        assertTrue(lines[0].text.endsWith("样"))
        assertTrue(lines[1].text.endsWith("向"))
    }

    @Test
    fun everyCharacterHasAWindowAndTheLastIsBoundedByTheEndMarker() {
        val lines = parsed()
        val yang = SweepProgress.charWindows(lines[0].words)
        val xiang = SweepProgress.charWindows(lines[1].words)
        // One window per character of the rendered text — the
        // trailing empty fragment contributes none but bounds
        // the final character's window.
        assertEquals(lines[0].text.length, yang.size)
        assertEquals(lines[1].text.length, xiang.size)
        assertEquals(SweepProgress.CharWindow(58_490L, 58_940L), yang.last())
        assertEquals(SweepProgress.CharWindow(66_050L, 66_650L), xiang.last())
    }

    @Test
    fun theFinalCharacterSweepsAndCompletesLikeAnyOther() {
        val lines = parsed()
        val yang = SweepProgress.charWindows(lines[0].words)
        val last = yang.last()
        assertEquals(0f, SweepProgress.progress(last.startMs - 1, last.startMs, last.endMs), 0f)
        val mid = SweepProgress.progress(
            (last.startMs + last.endMs) / 2, last.startMs, last.endMs,
        )
        assertTrue("mid-window progress $mid", mid > 0f && mid < 1f)
        assertEquals(1f, SweepProgress.progress(last.endMs, last.startMs, last.endMs), 0f)
        // And the whole-character sweep counts the full line —
        // final character included — once the line is done.
        assertEquals(
            lines[0].text.length,
            WordSweep.sungCharCount(lines[0].words, 58_940L),
        )
        assertEquals(
            lines[1].text.length,
            WordSweep.sungCharCount(lines[1].words, 66_650L),
        )
    }
}
