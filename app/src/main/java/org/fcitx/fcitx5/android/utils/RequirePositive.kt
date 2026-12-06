/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */

package org.fcitx.fcitx5.android.utils

import timber.log.Timber

fun requirePositive(n: Int, label: String = "value"): Int {
    if (n > 0) return n
    Timber.w("%s must be positive, got %d", label, n)
    throw IllegalArgumentException("$label must be positive, got $n")
}
