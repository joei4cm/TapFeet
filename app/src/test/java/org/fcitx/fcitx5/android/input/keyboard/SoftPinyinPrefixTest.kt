/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */

package org.fcitx.fcitx5.android.input.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoftPinyinPrefixTest {

    @Test
    fun extractTailStripsHanziAndSeparators() {
        assertEquals("", SoftPinyinPrefix.extractTail(""))
        assertEquals("wo", SoftPinyinPrefix.extractTail("wo"))
        assertEquals("zh", SoftPinyinPrefix.extractTail("wo'shi'zh"))
        assertEquals("zh", SoftPinyinPrefix.extractTail("我是zh"))
        assertEquals("shi", SoftPinyinPrefix.extractTail("wo shi"))
        assertEquals("", SoftPinyinPrefix.extractTail("wo'"))
        assertEquals("", SoftPinyinPrefix.extractTail("我是"))
        assertEquals("", SoftPinyinPrefix.extractTail("我是 "))
    }

    @Test
    fun nextLetterAfterShAllowsBothUAndI() {
        // Regression: "shu" must never be biased away from 'u' toward 'i'.
        assertEquals(0f, SoftPinyinPrefix.nextLetterPrior("sh", 'u'), 0f)
        assertEquals(0f, SoftPinyinPrefix.nextLetterPrior("sh", 'i'), 0f)
        assertEquals(0f, SoftPinyinPrefix.nextLetterPrior("sh", 'a'), 0f)
        assertEquals(1f, SoftPinyinPrefix.nextLetterPrior("sh", 'p'), 0f)
    }

    @Test
    fun nextLetterAfterWoAllowsContinuousMultiWordTyping() {
        // Regression: "wo" followed by any initial ("woshi", "women", "woxiang") must be allowed.
        for (c in listOf('s', 'm', 'x', 'd', 'q', 'n', 'h', 'z', 'c', 'b')) {
            assertEquals("wo+$c should be allowed", 0f, SoftPinyinPrefix.nextLetterPrior("wo", c), 0f)
        }
    }

    @Test
    fun nextLetterAfterZhAllowsONotP() {
        assertTrue(SoftPinyinPrefix.isNextLetterAllowed("zh", 'o'))
        assertTrue(SoftPinyinPrefix.isNextLetterAllowed("zh", 'u'))
        assertTrue(SoftPinyinPrefix.isNextLetterAllowed("zh", 'a'))
        assertFalse(SoftPinyinPrefix.isNextLetterAllowed("zh", 'p'))
        assertFalse(SoftPinyinPrefix.isNextLetterAllowed("zh", 'b'))
        assertEquals(1f, SoftPinyinPrefix.nextLetterPrior("zh", 'p'), 0f)
        assertEquals(0f, SoftPinyinPrefix.nextLetterPrior("zh", 'o'), 0f)
    }

    @Test
    fun emptyOrAbbreviationPrefixIsNeutral() {
        assertEquals(0, SoftPinyinPrefix.allowedNextMask(""))
        assertEquals(0f, SoftPinyinPrefix.nextLetterPrior("", 'p'), 0f)
        // Abbreviation (简拼) "zg" is not on a full-pinyin syllable path → stays neutral.
        assertEquals(0, SoftPinyinPrefix.allowedNextMask("zg"))
        assertEquals(0f, SoftPinyinPrefix.nextLetterPrior("zg", 'r'), 0f)
    }

    @Test
    fun stateOnlyActiveForFullPinyinOnTextKeyboard() {
        SoftPinyinPrefix.setActive(true)
        SoftPinyinPrefix.onImeUpdate("pinyin")
        SoftPinyinPrefix.onPreedit("我是zh")
        assertEquals("zh", SoftPinyinPrefix.currentPrefix())

        // Preedit cleared (commit / prediction state) → prefix resets immediately.
        SoftPinyinPrefix.onPreeditEmpty(true)
        assertEquals("", SoftPinyinPrefix.currentPrefix())

        // Rime full pinyin is supported.
        SoftPinyinPrefix.onImeUpdate("rime")
        SoftPinyinPrefix.onPreedit("wo'sh")
        assertEquals("sh", SoftPinyinPrefix.currentPrefix())

        // Shuangpin / Wubi / English disable the full-pinyin prior.
        for (ime in listOf("shuangpin", "wbx", "keyboard-us")) {
            SoftPinyinPrefix.onImeUpdate(ime)
            SoftPinyinPrefix.onPreedit("zh")
            assertEquals("ime=$ime should not enable full-pinyin prior", "", SoftPinyinPrefix.currentPrefix())
        }

        SoftPinyinPrefix.setActive(false)
        assertEquals("", SoftPinyinPrefix.currentPrefix())
    }
}
