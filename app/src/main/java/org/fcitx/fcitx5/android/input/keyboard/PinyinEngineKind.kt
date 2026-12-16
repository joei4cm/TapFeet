/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.prefs.ManagedPreferenceEnum
import org.fcitx.fcitx5.android.data.rime.RimeSchemaSwitcher

enum class PinyinEngineKind(
    override val stringRes: Int,
    /** 空格键上的短标签。 */
    val shortRes: Int,
    val uniqueName: String,
    /** 非空时表示走内置 fcitx5-rime，并切换到该 schema。 */
    val rimeSchemaId: String? = null,
    /** 需先联网下载方案包（雾凇 / 白霜 / 薄荷）。 */
    val needsDownload: Boolean = false,
) : ManagedPreferenceEnum {
    Fcitx(R.string.pinyin_engine_fcitx, R.string.pinyin_engine_short_fcitx, "pinyin"),
    Shuangpin(R.string.pinyin_engine_shuangpin, R.string.pinyin_engine_short_shuangpin, "shuangpin"),
    Rime(
        R.string.pinyin_engine_rime,
        R.string.pinyin_engine_short_rime,
        "rime",
        rimeSchemaId = RimeSchemaSwitcher.LUNA_SIMP,
    ),
    RimeIce(
        R.string.pinyin_engine_rime_ice,
        R.string.pinyin_engine_short_rime_ice,
        "rime",
        rimeSchemaId = RimeSchemaSwitcher.RIME_ICE,
        needsDownload = true,
    ),
    RimeFrost(
        R.string.pinyin_engine_rime_frost,
        R.string.pinyin_engine_short_rime_frost,
        "rime",
        rimeSchemaId = RimeSchemaSwitcher.RIME_FROST,
        needsDownload = true,
    ),
    RimeMint(
        R.string.pinyin_engine_rime_mint,
        R.string.pinyin_engine_short_rime_mint,
        "rime",
        rimeSchemaId = RimeSchemaSwitcher.RIME_MINT,
        needsDownload = true,
    ),
    Wubi(R.string.pinyin_engine_wubi, R.string.pinyin_engine_short_wubi, "wbx");

    companion object {
        /**
         * 当前 fcitx IM 对应哪种引擎。雾凇 / 白霜 / 薄荷与朙月共用 `rime`，
         * 以设置里选定的为准；选定的不是该 IM 时取该 IM 的第一个（朙月 / 小企鹅 / 双拼 / 五笔）。
         */
        fun forIme(uniqueName: String, selected: PinyinEngineKind): PinyinEngineKind? =
            if (selected.uniqueName == uniqueName) selected
            else entries.firstOrNull { it.uniqueName == uniqueName }
    }
}
