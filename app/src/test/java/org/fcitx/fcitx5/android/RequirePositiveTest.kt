/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */

package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.utils.requirePositive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class RequirePositiveTest {

    @Test
    fun returnsPositiveValue() {
        assertEquals(1, requirePositive(1))
        assertEquals(42, requirePositive(42, "width"))
    }

    @Test
    fun rejectsZero() {
        try {
            requirePositive(0, "width")
            fail("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("width"))
            assertTrue(e.message!!.contains("0"))
        }
    }

    @Test
    fun rejectsNegative() {
        try {
            requirePositive(-3, "height")
            fail("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("height"))
            assertTrue(e.message!!.contains("-3"))
        }
    }
}
