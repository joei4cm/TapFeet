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
        val zero = assertThrows(IllegalArgumentException::class.java) {
            requirePositive(0, "height")
        }
        assertTrue(zero.message!!.contains("height"))
        assertTrue(zero.message!!.contains("0"))

        val negative = assertThrows(IllegalArgumentException::class.java) {
            requirePositive(-3, "count")
        }
        assertTrue(negative.message!!.contains("count"))
        assertTrue(negative.message!!.contains("-3"))
    }
}
