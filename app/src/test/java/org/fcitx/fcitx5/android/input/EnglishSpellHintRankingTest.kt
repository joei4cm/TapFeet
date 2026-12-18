/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */
package org.fcitx.fcitx5.android.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Documents expected English soft-keyboard word-hint ranking for short prefixes.
 *
 * Runtime ranking lives in the TapFeet overlay of fcitx spell-custom-dict
 * (`lib/fcitx5/.../overlays/spell-custom-dict.cpp`): score = -freq + editDistance
 * so .fscd frequency dominates. Without that, hintForDisplay("en","u") returns
 * obscure stubs (ud/ug/uh…) and never surfaces user/under within SpellCandidateSize.
 *
 * This test locks the expected top-of-list shape using the same formula against a
 * tiny fixture (not the full 1.4MB dict).
 */
class EnglishSpellHintRankingTest {

    private data class Entry(val freq: Int, val word: String)

    /** Mirror of TapFeet overlay score; lower is better. */
    private fun score(freq: Int, prefix: String, word: String): Int {
        require(word.startsWith(prefix))
        val dist = word.length - prefix.length
        return -freq + dist
    }

    private fun top(prefix: String, dict: List<Entry>, limit: Int = 5): List<String> =
        dict.filter { it.word.startsWith(prefix) }
            .map { it to score(it.freq, prefix, it.word) }
            .sortedBy { it.second }
            .take(limit)
            .map { it.first.word }

    @Test
    fun shortPrefixPrefersHighFrequencyWords() {
        val dict = listOf(
            Entry(2_334, "ud"),
            Entry(12_731, "ur"),
            Entry(65_510, "up"),
            Entry(65_478, "us"),
            Entry(65_431, "use"),
            Entry(65_411, "under"),
            Entry(61_931, "user"),
            Entry(58_549, "u"),
        )
        val ranked = top("u", dict, limit = 6)
        assertEquals(listOf("up", "us", "use", "under", "user", "u"), ranked)
        assertFalse(ranked.contains("ud"))
        assertFalse(ranked.take(4).contains("ur"))
        assertTrue(ranked.contains("under"))
        assertTrue(ranked.contains("user"))
    }

    @Test
    fun ulIsNotADictWordSoNeverAppearsForPrefixU() {
        val dict = listOf(
            Entry(65_510, "up"),
            Entry(1_000, "ula"),
            Entry(900, "ule"),
        )
        val ranked = top("u", dict, limit = 10)
        assertFalse(ranked.contains("ul"))
        assertTrue(ranked.contains("ula"))
    }
}
