/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */

package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.candidates.BlackBerrySlots
import org.junit.Assert.assertEquals
import org.junit.Test

class BlackBerrySlotsTest {

    @Test
    fun slotIndicesMatchBlackBerryLayout() {
        assertEquals(0, BlackBerrySlots.BlackBerryLeftSlot)
        assertEquals(1, BlackBerrySlots.BlackBerryInnerLeftSlot)
        assertEquals(2, BlackBerrySlots.BlackBerryCenterSlot)
        assertEquals(3, BlackBerrySlots.BlackBerryInnerRightSlot)
        assertEquals(4, BlackBerrySlots.BlackBerryRightSlot)
        assertEquals(5, BlackBerrySlots.BlackBerryBottomRowKeyCount)
    }
}
