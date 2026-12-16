/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */

package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.core.ChinesePinyinEngine
import org.fcitx.fcitx5.android.input.keyboard.PinyinEngineKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChinesePinyinEngineTest {

    @Test
    fun bundledKindsMatchFcitxNames() {
        assertEquals("pinyin", PinyinEngineKind.Fcitx.uniqueName)
        assertEquals("shuangpin", PinyinEngineKind.Shuangpin.uniqueName)
        assertEquals("rime", PinyinEngineKind.Rime.uniqueName)
        assertEquals("rime", PinyinEngineKind.RimeIce.uniqueName)
        assertEquals("rime", PinyinEngineKind.RimeFrost.uniqueName)
        assertEquals("rime", PinyinEngineKind.RimeMint.uniqueName)
        assertEquals("wbx", PinyinEngineKind.Wubi.uniqueName)
        assertTrue(PinyinEngineKind.RimeIce.needsDownload)
        assertTrue(PinyinEngineKind.RimeFrost.needsDownload)
        assertTrue(PinyinEngineKind.RimeMint.needsDownload)
        assertEquals("rime_ice", PinyinEngineKind.RimeIce.rimeSchemaId)
        assertEquals("rime_frost", PinyinEngineKind.RimeFrost.rimeSchemaId)
        assertEquals("rime_mint", PinyinEngineKind.RimeMint.rimeSchemaId)
        assertEquals("luna_pinyin_simp", PinyinEngineKind.Rime.rimeSchemaId)
        assertTrue(ChinesePinyinEngine.bundledNames.containsAll(listOf("pinyin", "shuangpin", "rime", "wbx")))
    }

    @Test
    fun addsSelectedEngineWithoutRemovingOthers() {
        assertEquals(
            listOf("rime", "pinyin", "keyboard-us"),
            ChinesePinyinEngine.applyEnabled(listOf("rime", "keyboard-us"), "pinyin"),
        )
    }

    @Test
    fun keepsAlreadyEnabledEngine() {
        assertEquals(
            listOf("pinyin", "keyboard-us"),
            ChinesePinyinEngine.applyEnabled(listOf("pinyin", "keyboard-us"), "pinyin"),
        )
    }

    @Test
    fun insertsAfterExistingChineseEngine() {
        assertEquals(
            listOf("keyboard-us", "pinyin", "shuangpin"),
            ChinesePinyinEngine.applyEnabled(listOf("keyboard-us", "pinyin"), "shuangpin"),
        )
    }

    @Test
    fun insertsChineseWhenMissing() {
        assertEquals(
            listOf("wbx", "keyboard-us"),
            ChinesePinyinEngine.applyEnabled(listOf("keyboard-us"), "wbx"),
        )
    }

    @Test
    fun activateWhenOnAnotherBundledEngine() {
        assertEquals("pinyin", ChinesePinyinEngine.shouldActivate("rime", "pinyin"))
        assertEquals("shuangpin", ChinesePinyinEngine.shouldActivate("pinyin", "shuangpin"))
        assertNull(ChinesePinyinEngine.shouldActivate("keyboard-us", "rime"))
        assertNull(ChinesePinyinEngine.shouldActivate("rime", "rime"))
        assertEquals("wbx", ChinesePinyinEngine.shouldActivate("keyboard-us", "wbx", force = true))
    }

    @Test
    fun langSwitchCycleSkipsUnselectedChineseEngines() {
        assertEquals(
            listOf("rime", "keyboard-us"),
            ChinesePinyinEngine.langSwitchCycle(listOf("pinyin", "rime", "shuangpin", "keyboard-us"), "rime"),
        )
    }

    @Test
    fun langSwitchCycleKeepsThirdPartyImes() {
        assertEquals(
            listOf("pinyin", "keyboard-us", "anthy"),
            ChinesePinyinEngine.langSwitchCycle(listOf("pinyin", "rime", "keyboard-us", "anthy"), "pinyin"),
        )
    }

    @Test
    fun nextInCycleWrapsAndRecoversFromOutsider() {
        val cycle = listOf("pinyin", "keyboard-us")
        assertEquals("keyboard-us", ChinesePinyinEngine.nextInCycle(cycle, "pinyin"))
        assertEquals("pinyin", ChinesePinyinEngine.nextInCycle(cycle, "keyboard-us"))
        assertEquals("pinyin", ChinesePinyinEngine.nextInCycle(cycle, "shuangpin"))
        assertNull(ChinesePinyinEngine.nextInCycle(emptyList(), "pinyin"))
    }

    @Test
    fun spaceBarEngineFollowsSelectionForRimeFamily() {
        assertEquals(PinyinEngineKind.RimeIce, PinyinEngineKind.forIme("rime", PinyinEngineKind.RimeIce))
        assertEquals(PinyinEngineKind.Rime, PinyinEngineKind.forIme("rime", PinyinEngineKind.Fcitx))
        assertEquals(PinyinEngineKind.Shuangpin, PinyinEngineKind.forIme("shuangpin", PinyinEngineKind.Rime))
        assertNull(PinyinEngineKind.forIme("keyboard-us", PinyinEngineKind.Fcitx))
    }
}
