/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */

package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.utils.requirePositive
import org.junit.Assert.assertEquals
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
        try {
            requirePositive(0, "height")
            throw AssertionError("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("height"))
            assertTrue(e.message!!.contains("0"))
        }

        try {
            requirePositive(-3, "count")
            throw AssertionError("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("count"))
            assertTrue(e.message!!.contains("-3"))
        }
    }
}
