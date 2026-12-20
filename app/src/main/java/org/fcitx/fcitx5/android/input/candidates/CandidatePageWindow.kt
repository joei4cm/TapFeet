/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */
package org.fcitx.fcitx5.android.input.candidates

import org.fcitx.fcitx5.android.core.CandidateWord

/**
 * 从引擎候选池里取出一页「看得见」的词。
 *
 * 拼音栏会藏起纯英文词。若仍按固定条数切片再过滤，一页 5 个里混进英文后，
 * 栏上可能只剩 1 个很短的汉字。这里一直往后取，直到凑满 [want] 个可见词，
 * 或池子用完。[endExclusive] 是本页消耗到的引擎下标（含被藏起的英文），
 * 下一页从这里接着取。
 */
object CandidatePageWindow {

    data class Page(
        val words: Array<CandidateWord>,
        val engineIndices: IntArray,
        val endExclusive: Int,
    )

    fun fill(
        pool: Array<CandidateWord>,
        start: Int,
        want: Int,
        hideEnglish: Boolean,
    ): Page {
        if (pool.isEmpty() || want <= 0 || start >= pool.size) {
            return Page(emptyArray(), IntArray(0), pool.size.coerceAtLeast(start))
        }
        val from = start.coerceAtLeast(0)
        val kept = ArrayList<CandidateWord>(want)
        val indices = ArrayList<Int>(want)
        var i = from
        while (i < pool.size && kept.size < want) {
            val word = pool[i]
            if (!hideEnglish || !LatinCandidate.isEnglishWord(word.text)) {
                kept += word
                indices += i
            }
            i++
        }
        return Page(kept.toTypedArray(), indices.toIntArray(), i)
    }

    /** 一页目标条数：有几个显示几个，最多 [maxSpan]，不再把 2 个收成 1 个。 */
    fun pageSize(remainingVisible: Int, maxSpan: Int): Int {
        if (remainingVisible <= 0) return 0
        return minOf(maxSpan.coerceAtLeast(1), remainingVisible)
    }
}
