/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */
package org.fcitx.fcitx5.android.input.candidates

import org.fcitx.fcitx5.android.core.CandidateWord
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class CandidatePageWindowTest {

    private fun word(text: String) = CandidateWord("", text, "")

    @Test
    fun twoCandidatesStayTwo() {
        assertEquals(2, CandidatePageWindow.pageSize(2, 5))
        assertEquals(4, CandidatePageWindow.pageSize(4, 5))
        assertEquals(5, CandidatePageWindow.pageSize(9, 5))
        assertEquals(1, CandidatePageWindow.pageSize(1, 5))
    }

    @Test
    fun fillSkipsEnglishAndKeepsFiveChinese() {
        val pool = arrayOf(
            word("的"), word("the"), word("de"), word("地"), word("得"),
            word("a"), word("底"), word("弟"), word("第"),
        )
        val page = CandidatePageWindow.fill(pool, 0, 5, hideEnglish = true)
        assertEquals(listOf("的", "地", "得", "底", "弟"), page.words.map { it.text })
        assertArrayEquals(intArrayOf(0, 3, 4, 6, 7), page.engineIndices)
        assertEquals(8, page.endExclusive)
    }

    @Test
    fun fillWithoutHidingTakesAFixedSlice() {
        val pool = arrayOf(word("up"), word("us"), word("use"))
        val page = CandidatePageWindow.fill(pool, 0, 2, hideEnglish = false)
        assertEquals(listOf("up", "us"), page.words.map { it.text })
        assertEquals(2, page.endExclusive)
    }
}
