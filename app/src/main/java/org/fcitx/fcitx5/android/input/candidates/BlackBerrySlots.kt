/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */

package org.fcitx.fcitx5.android.input.candidates

/**
 * BlackBerry Classic bottom-row candidate slot indices.
 * Pure JVM constants — no Android types — so unit tests can load them safely.
 */
object BlackBerrySlots {
    const val BlackBerryLeftSlot = 0
    const val BlackBerryInnerLeftSlot = 1
    const val BlackBerryCenterSlot = 2
    const val BlackBerryInnerRightSlot = 3
    const val BlackBerryRightSlot = 4
    const val BlackBerryBottomRowKeyCount = 5
}
