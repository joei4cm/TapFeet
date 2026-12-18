/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */
package org.fcitx.fcitx5.android

import org.fcitx.fcitx5.android.input.keyboard.KeyHitResolver
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyHitResolverTest {

    // Home row slice: G centered at 360, H at 440, each 80 wide. Geometric boundary is 400.
    private val centers = floatArrayOf(360f, 440f, 520f)
    private val widths = floatArrayOf(80f, 80f, 80f)
    private val forgive = booleanArrayOf(true, true, true)

    @Test
    fun centerOfGStaysG() {
        assertEquals(0, KeyHitResolver.pick(360f, centers, widths, forgive))
    }

    @Test
    fun centerOfHStaysH() {
        assertEquals(1, KeyHitResolver.pick(440f, centers, widths, forgive))
    }

    @Test
    fun mildRightBiasFlipsBetweenGeometricMidAndHCenter() {
        // Geometric mid is 400; with RIGHT_SIDE_WEIGHT=0.5 the G/H flip is ~413.
        assertEquals(0, KeyHitResolver.pick(410f, centers, widths, forgive))
        assertEquals(1, KeyHitResolver.pick(420f, centers, widths, forgive))
    }

    @Test
    fun tapDeepInsideHIsH() {
        assertEquals(1, KeyHitResolver.pick(430f, centers, widths, forgive))
    }

    @Test
    fun wideKeyDoesNotStealLetterCenter() {
        // Shift (wide, no right-forgive) then Z.
        val c = floatArrayOf(60f, 160f)
        val w = floatArrayOf(120f, 80f)
        val f = booleanArrayOf(false, true)
        assertEquals(1, KeyHitResolver.pick(160f, c, w, f))
        assertEquals(1, KeyHitResolver.pick(130f, c, w, f))
    }

    @Test
    fun touchIsNudgedUpByFractionOfKeyHeight() {
        assertEquals(88f, KeyHitResolver.compensateY(100f, 100f), 0.001f)
        assertEquals(85f, KeyHitResolver.compensateY(100f, 100f, 0.15f), 0.001f)
    }

    @Test
    fun lowerLetterRowsGetStrongerYBias() {
        assertEquals(0.08f, KeyHitResolver.touchYBiasFraction(0, 4), 0.001f)
        assertEquals(0.11f, KeyHitResolver.touchYBiasFraction(1, 4), 0.001f)
        assertEquals(0.15f, KeyHitResolver.touchYBiasFraction(2, 4), 0.001f)
        assertEquals(0.10f, KeyHitResolver.touchYBiasFraction(3, 4), 0.001f)
    }

    @Test
    fun lowThumbTapNearRowBoundaryStaysOnUpperRow() {
        // Rows centered at y=50 (G) and y=150 (B), height 100. A tap at y=108 is nearer B
        // geometrically; after the -12 compensation it belongs to G.
        val cx = floatArrayOf(440f, 440f)
        val cy = floatArrayOf(50f, 150f)
        val w = floatArrayOf(80f, 80f)
        val f = booleanArrayOf(true, true)
        val raw = 108f
        assertEquals(1, KeyHitResolver.pick2D(440f, raw, cx, cy, w, f))
        val fixed = KeyHitResolver.compensateY(raw, 100f)
        assertEquals(0, KeyHitResolver.pick2D(440f, fixed, cx, cy, w, f))
    }

    @Test
    fun rowStaysPutUntilWellIntoNextRow() {
        val height = 400
        val rows = 4
        assertEquals(1, KeyHitResolver.rowIndex(150f, height, rows, stickyRow = 1))
        // Just across the boundary into row 2 (row height 100, 10px in).
        assertEquals(1, KeyHitResolver.rowIndex(210f, height, rows, stickyRow = 1))
        // 30px into the next row clears the 25% margin.
        assertEquals(2, KeyHitResolver.rowIndex(230f, height, rows, stickyRow = 1))
    }

    // T above G above B (same column); H to the right of G — 总/是 等连续拼音的典型上下误触。
    private val centersX2d = floatArrayOf(360f, 360f, 360f, 440f) // T, G, B, H
    private val centersY2d = floatArrayOf(100f, 200f, 300f, 200f)
    private val widths2d = floatArrayOf(80f, 80f, 80f, 80f)
    private val forgive2d = booleanArrayOf(true, true, true, true)

    @Test
    fun verticalNearMissPrefersNearerRow() {
        // Closer to T than G.
        assertEquals(0, KeyHitResolver.pick2D(360f, 130f, centersX2d, centersY2d, widths2d, forgive2d))
        // Closer to G than T.
        assertEquals(1, KeyHitResolver.pick2D(360f, 170f, centersX2d, centersY2d, widths2d, forgive2d))
        // Closer to G than B.
        assertEquals(1, KeyHitResolver.pick2D(360f, 230f, centersX2d, centersY2d, widths2d, forgive2d))
    }

    @Test
    fun twoDStillForgivesRightThumbOnG() {
        // Slightly right of G and a bit toward T — still G, not H.
        assertEquals(1, KeyHitResolver.pick2D(410f, 190f, centersX2d, centersY2d, widths2d, forgive2d))
    }

    @Test
    fun syllablePriorTipsNearBoundaryTowardAllowedKey() {
        // G at 360, H at 440 (width 80). No prior flips at ~413.3; with H unlikely (P=0.30)
        // a boundary tap at 420 leans back to G.
        val priors = floatArrayOf(0f, 1f, 0f)
        assertEquals(1, KeyHitResolver.pick(420f, centers, widths, forgive))
        assertEquals(0, KeyHitResolver.pick(420f, centers, widths, forgive, priors = priors))
    }

    @Test
    fun syllablePriorDoesNotStealClearCenterTap() {
        // Center of H (440) stays H even when prior says H is unlikely.
        val priors = floatArrayOf(0f, 1f, 0f)
        assertEquals(1, KeyHitResolver.pick(440f, centers, widths, forgive, priors = priors))
        // Tapping inside G's own keycap (< 400) stays G even when prior says G is unlikely.
        val leftPenalized = floatArrayOf(1f, 0f, 0f)
        assertEquals(0, KeyHitResolver.pick(395f, centers, widths, forgive, priors = leftPenalized))
    }
}
