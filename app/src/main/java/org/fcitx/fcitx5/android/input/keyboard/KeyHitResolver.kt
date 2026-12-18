/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import kotlin.math.abs
import kotlin.math.hypot

/**
 * QWERTY hit testing.
 *
 * Equal-width keys split on the midpoint, so a thumb that lands a little to the right of G
 * (the usual miss on a full keyboard) is scored as H and pinyin goes the wrong way.
 * Letter keys therefore treat a touch to their right as closer than the same distance to
 * their left: the G/H boundary sits inside H, and a tap on G's right side stays G.
 *
 * Continuous pinyin (e.g. 总是字符输入出错 → zongshizifushuruchucuo) also hits vertical
 * neighbors (g/t/b, h/y/n, f/r/v). [pick2D] scores across adjacent rows so a touch between
 * rows goes to the nearer key, not a hard row band.
 */
object KeyHitResolver {

    /**
     * Distance to the right of a letter center is weighted by this (< 1 = claim more of the next key).
     * 0.5 is a mild Gboard-like bias (boundary slightly into H). 0.3 claimed too deep into H and
     * made intentional H/J taps read as G/H after layout was already equal-width.
     */
    const val RIGHT_SIDE_WEIGHT = 0.5f

    /**
     * Vertical distance scale in [score2D]. 1 = plain Euclidean; keep mild so near-boundary
     * vertical misses still prefer the nearer key without freely stealing across rows.
     */
    const val VERTICAL_WEIGHT = 0.95f

    /** Don't flip to a neighbor until it wins by this fraction of the current key width. */
    const val SWITCH_MARGIN_FRACTION = 0.12f

    /**
     * Thumb taps land below the keycap center (the pad, not the tip, touches the glass), so
     * every touch is nudged up by this fraction of the key height before scoring — the same
     * idea as AOSP LatinIME / Gboard touch-position correction. Without it the lower neighbor
     * (e.g. B instead of G/H) is hit more often than the upper one.
     */
    /**
     * Default vertical touch correction (fraction of key height). Thumbs land below the
     * keycap center; AOSP LatinIME is often ~0.10–0.15. Prefer [touchYBiasFraction] per row.
     */
    const val TOUCH_Y_BIAS_FRACTION = 0.12f

    fun compensateY(
        touchY: Float,
        keyHeight: Float,
        biasFraction: Float = TOUCH_Y_BIAS_FRACTION,
    ): Float = touchY - keyHeight * biasFraction

    /**
     * Stronger upward bias on home / ZXCV rows where thumbs sag most; milder on the top
     * letter row so QWERTY doesn't steal from ASDF.
     */
    fun touchYBiasFraction(rowIndex: Int, rowCount: Int): Float {
        if (rowCount <= 0) return TOUCH_Y_BIAS_FRACTION
        return when (rowIndex.coerceIn(0, rowCount - 1)) {
            0 -> 0.08f
            1 -> 0.11f
            2 -> 0.15f
            else -> 0.10f
        }
    }

    /** How far into the next row (fraction of row height) before a slide leaves the current row. */
    const val ROW_SWITCH_FRACTION = 0.25f

    /**
     * Extra distance (fraction of key width) added when a soft prior marks a key unlikely.
     * At 0.30 with [RIGHT_SIDE_WEIGHT]=0.5: continuous pinyin near-boundary misses lean harder
     * toward syllable-legal letters without flipping clear center taps.
     */
    const val PRIOR_PENALTY_FRACTION = 0.30f

    fun score(touchX: Float, centerX: Float, forgiveRight: Boolean): Float {
        val dx = touchX - centerX
        if (forgiveRight && dx > 0f) return dx * RIGHT_SIDE_WEIGHT
        return abs(dx)
    }

    fun score2D(
        touchX: Float,
        touchY: Float,
        centerX: Float,
        centerY: Float,
        forgiveRight: Boolean,
    ): Float {
        val sx = score(touchX, centerX, forgiveRight)
        val sy = abs(touchY - centerY) * VERTICAL_WEIGHT
        return hypot(sx, sy)
    }

    /**
     * @param stickyIndex index to keep until [SWITCH_MARGIN_FRACTION] of its width says otherwise; -1 on press-down
     * @param priors optional per-key soft prior in `[0, 1]` (0 = likely / allowed, 1 = unlikely); scaled by
     *   [PRIOR_PENALTY_FRACTION] * key width and added to the geometric score
     */
    fun pick(
        touchX: Float,
        centers: FloatArray,
        widths: FloatArray,
        forgiveRight: BooleanArray,
        stickyIndex: Int = -1,
        priors: FloatArray? = null,
    ): Int {
        if (centers.isEmpty()) return -1
        var best = 0
        var bestScore = Float.POSITIVE_INFINITY
        val scores = FloatArray(centers.size)
        for (i in centers.indices) {
            val prior = priors?.getOrElse(i) { 0f }?.coerceIn(0f, 1f) ?: 0f
            val s = score(touchX, centers[i], forgiveRight.getOrElse(i) { false }) +
                prior * widths.getOrElse(i) { 0f } * PRIOR_PENALTY_FRACTION
            scores[i] = s
            if (s < bestScore) {
                bestScore = s
                best = i
            }
        }
        if (stickyIndex in centers.indices && stickyIndex != best) {
            val margin = widths[stickyIndex] * SWITCH_MARGIN_FRACTION
            if (bestScore + margin >= scores[stickyIndex]) return stickyIndex
        }
        return best
    }

    /**
     * Nearest key in 2D among [centersX]/[centersY], with the same right-forgive on X as [pick].
     */
    fun pick2D(
        touchX: Float,
        touchY: Float,
        centersX: FloatArray,
        centersY: FloatArray,
        widths: FloatArray,
        forgiveRight: BooleanArray,
        stickyIndex: Int = -1,
        priors: FloatArray? = null,
    ): Int {
        if (centersX.isEmpty() || centersX.size != centersY.size) return -1
        var best = 0
        var bestScore = Float.POSITIVE_INFINITY
        val scores = FloatArray(centersX.size)
        for (i in centersX.indices) {
            val prior = priors?.getOrElse(i) { 0f }?.coerceIn(0f, 1f) ?: 0f
            val s = score2D(
                touchX,
                touchY,
                centersX[i],
                centersY[i],
                forgiveRight.getOrElse(i) { false },
            ) + prior * widths.getOrElse(i) { 0f } * PRIOR_PENALTY_FRACTION
            scores[i] = s
            if (s < bestScore) {
                bestScore = s
                best = i
            }
        }
        if (stickyIndex in centersX.indices && stickyIndex != best) {
            val margin = widths[stickyIndex] * SWITCH_MARGIN_FRACTION
            if (bestScore + margin >= scores[stickyIndex]) return stickyIndex
        }
        return best
    }

    fun rowIndex(y: Float, height: Int, rowCount: Int, stickyRow: Int?): Int {
        if (height <= 0 || rowCount <= 0) return 0
        val raw = ((y / height) * rowCount).toInt().coerceIn(0, rowCount - 1)
        if (stickyRow == null || stickyRow !in 0 until rowCount || raw == stickyRow) return raw
        val rowH = height.toFloat() / rowCount
        val crossed = if (raw > stickyRow) {
            y - (stickyRow + 1) * rowH
        } else {
            stickyRow * rowH - y
        }
        return if (crossed > rowH * ROW_SWITCH_FRACTION) raw else stickyRow
    }
}
