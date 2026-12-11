package com.dannycom888.shieldkaraoke.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * v1.1.8 structural pin for the missing-final-character fix
 * (the user's device report: the current line lost 样/向 on
 * 《流星雨》). The fit that sizes the lyric lines must measure
 * with the SAME effective style the Text renders with — the
 * ambient Material3 style merged in — because a bare style
 * misses the ambient letter spacing and the measurement
 * understates the real layout width (see LyricsView). And
 * the current line's size must come from
 * [LyricFit.fittedFontSize], which carries the safety
 * margin. LyricsView is Compose UI, so the invariants are
 * pinned on the source, the same file-reading style as
 * SweepLineStructureTest.
 */
class LyricsFitStructureTest {

    private fun lyricsViewSource(): String {
        val candidates = listOf(
            File("src/main/java/com/dannycom888/shieldkaraoke/ui/LyricsView.kt"),
            File("app/src/main/java/com/dannycom888/shieldkaraoke/ui/LyricsView.kt"),
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: throw AssertionError("LyricsView.kt not found; tried ${candidates.map { it.absolutePath }}")
        return file.readText()
    }

    @Test
    fun bothFitMeasuresMergeTheAmbientTextStyle() {
        val src = lyricsViewSource()
        // SideLine's measure and CurrentLine's measure — the
        // two places a line's natural width is taken. Each
        // reads the ambient style and merges it into the
        // measured style.
        assertEquals(
            "both lyric fit measures must read the ambient text style " +
                "(a bare style understates the real layout and the fit " +
                "eats the last glyph)",
            2,
            Regex("""val ambient = LocalTextStyle\.current""").findAll(src).count(),
        )
        assertEquals(
            "both lyric fit measures must merge the ambient style in",
            2,
            Regex("""ambient\.merge\(""").findAll(src).count(),
        )
    }

    @Test
    fun theCurrentLineSizeComesFromTheSafetyFit() {
        val src = lyricsViewSource()
        assertEquals(
            "the current line must be sized by LyricFit.fittedFontSize",
            1,
            Regex("""LyricFit\.fittedFontSize\(""").findAll(src).count(),
        )
    }
}
