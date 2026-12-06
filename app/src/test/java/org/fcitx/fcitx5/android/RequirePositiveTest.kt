/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */

package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.utils.requirePositive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RequirePositiveTest {

    @Test
    fun returnsPositiveValue() {
        assertEquals(1, requirePositive(1))
        assertEquals(42, requirePositive(42, "width"))
    }

    @Test
    fun rejectsNonPositive() {
        val ex = assertThrows(IllegalArgumentException::class.java) {
            requirePositive(0, "width")
        }
        assertTrue(ex.message!!.contains("width"))
        assertTrue(ex.message!!.contains("0"))

        val exNeg = assertThrows(IllegalArgumentException::class.java) {
            requirePositive(-3, "height")
        }
        assertTrue(exNeg.message!!.contains("height"))
        assertTrue(exNeg.message!!.contains("-3"))
    }
}
