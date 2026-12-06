/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2023 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.bar.ui

import android.content.Context
import android.view.View
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.candidates.BlackBerrySlots
import splitties.dimensions.dp
import splitties.views.dsl.constraintlayout.after
import splitties.views.dsl.constraintlayout.before
import splitties.views.dsl.constraintlayout.centerVertically
import splitties.views.dsl.constraintlayout.constraintLayout
import splitties.views.dsl.constraintlayout.endOfParent
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.constraintlayout.startOfParent
import splitties.views.dsl.core.Ui
import splitties.views.dsl.core.add
import splitties.views.dsl.core.lParams as linearLParams
import splitties.views.dsl.core.verticalLayout
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.wrapContent

class CandidateUi(override val ctx: Context, theme: Theme, private val horizontalView: View) : Ui {

    companion object {
        const val BlackBerryLeftSlot = BlackBerrySlots.BlackBerryLeftSlot
        const val BlackBerryInnerLeftSlot = BlackBerrySlots.BlackBerryInnerLeftSlot
        const val BlackBerryCenterSlot = BlackBerrySlots.BlackBerryCenterSlot
        const val BlackBerryInnerRightSlot = BlackBerrySlots.BlackBerryInnerRightSlot
        const val BlackBerryRightSlot = BlackBerrySlots.BlackBerryRightSlot
        const val BlackBerryBottomRowKeyCount = BlackBerrySlots.BlackBerryBottomRowKeyCount
    }

    val prevPageButton = ToolButton(ctx, R.drawable.ic_baseline_arrow_prev_24, theme).apply {
        id = R.id.prev_candidate_btn
        visibility = View.INVISIBLE
    }

    val nextPageButton = ToolButton(ctx, R.drawable.ic_baseline_arrow_next_24, theme).apply {
        id = R.id.next_candidate_btn
        visibility = View.INVISIBLE
    }

    val keyboardToggleButton = ToolButton(ctx, R.drawable.ic_baseline_keyboard_24, theme).apply {
        id = R.id.toggle_keyboard_btn
        visibility = View.GONE
    }

    val expandButton = ToolButton(ctx, R.drawable.ic_baseline_expand_more_24, theme).apply {
        id = R.id.expand_candidate_btn
        visibility = View.INVISIBLE
    }

    val chipStrip = ChipStripUi(ctx, theme)

    private val candidateRow = ctx.constraintLayout {
        add(prevPageButton, lParams(dp(40)) {
            centerVertically()
            startOfParent()
        })
        add(nextPageButton, lParams(dp(40)) {
            centerVertically()
            endOfParent()
        })
        add(expandButton, lParams(dp(40)) {
            centerVertically()
            before(nextPageButton)
        })
        add(keyboardToggleButton, lParams(dp(40)) {
            centerVertically()
            before(expandButton)
        })
        add(horizontalView, lParams {
            centerVertically()
            after(prevPageButton)
            before(keyboardToggleButton)
        })
    }

    override val root = ctx.verticalLayout {
        add(chipStrip.root, linearLParams(matchParent, wrapContent))
        add(candidateRow, linearLParams(matchParent, dp(40)))
    }
}
