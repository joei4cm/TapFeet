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
    fun rejectsNonPositive() {
        for (n in listOf(0, -1, -99)) {
            try {
                requirePositive(n, "height")
                fail("expected IllegalArgumentException for n=$n")
            } catch (e: IllegalArgumentException) {
                assertTrue(e.message!!.contains("height"))
                assertTrue(e.message!!.contains(n.toString()))
            }
        }
    }
}
