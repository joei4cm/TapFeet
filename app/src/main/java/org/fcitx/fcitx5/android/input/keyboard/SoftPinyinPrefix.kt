/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 TapFeet Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

/**
 * Read-only pinyin syllable-prefix soft prior for virtual 26-key hit testing.
 *
 * Observes fcitx's own preedit text without intercepting keystrokes or calling `reset()`:
 * continuous input, partial selection, abbreviations (简拼), and engine prediction all stay
 * on the native fcitx path.
 */
object SoftPinyinPrefix {

    private val FULL_PINYIN_IMES = setOf("pinyin", "rime")

    private const val SYLLABLE_TEXT =
        "a ai an ang ao ba bai ban bang bao bei ben beng bi bian biang biao bie bin bing bo bong bu " +
            "ca cai can cang cao ce cen ceng cha chai chan chang chao che chen cheng chi chong chou chu " +
            "chua chuai chuan chuang chui chun chuo ci cong cou cu cuan cui cun cuo da dai dan dang dao " +
            "de dei den deng di dia dian diao die din ding diu dong dou du duan dui dun duo e ei en eng " +
            "er fa fan fang fei fen feng fiao fo fou fu ga gai gan gang gao ge gei gen geng gong gou gu " +
            "gua guai guan guang gui gun guo ha hai han hang hao he hei hen heng hong hou hu hua huai " +
            "huan huang hui hun huo ji jia jian jiang jiao jie jin jing jiong jiu ju juan jue jun ka " +
            "kai kan kang kao ke kei ken keng kong kou ku kua kuai kuan kuang kui kun kuo la lai lan " +
            "lang lao le lei leng li lia lian liang liao lie lin ling liu lo long lou lu luan lun luo " +
            "lv lve m ma mai man mang mao me mei men meng mi mian miao mie min ming miu mo mou mu n na " +
            "nai nan nang nao ne nei nen neng ng ni nia nian niang niao nie nin ning niu nong nou nu " +
            "nuan nun nuo nv nve o ou pa pai pan pang pao pei pen peng pi pian piao pie pin ping po pou " +
            "pu qi qia qian qiang qiao qie qin qing qiong qiu qu quan que qun r ran rang rao re ren " +
            "reng ri rong rou ru rua ruan rui run ruo sa sai san sang sao se sen seng sha shai shan " +
            "shang shao she shei shen sheng shi shou shu shua shuai shuan shuang shui shun shuo si song " +
            "sou su suan sui sun suo ta tai tan tang tao te tei teng ti tian tiao tie ting tong tou tu " +
            "tuan tui tun tuo wa wai wan wang wei wen weng wo wong wu xi xia xian xiang xiao xie xin " +
            "xing xiong xiu xu xuan xue xun ya yan yang yao ye yi yin ying yo yong you yu yuan yue yun " +
            "za zai zan zang zao ze zei zen zeng zha zhai zhan zhang zhao zhe zhei zhen zheng zhi zhong " +
            "zhou zhu zhua zhuai zhuan zhuang zhui zhun zhuo zi zong zou zu zuan zui zun zuo"

    private val syllables: Set<String> by lazy {
        SYLLABLE_TEXT.split(' ').filter { it.isNotEmpty() }.toSet()
    }

    /** Prefix -> 26-bit mask of letters that can immediately follow it in some syllable. */
    private val nextMaskByStem: Map<String, Int> by lazy {
        val map = HashMap<String, Int>(512)
        for (s in syllables) {
            for (i in s.indices) {
                val stem = s.substring(0, i)
                val bit = 1 shl (s[i] - 'a')
                map[stem] = (map[stem] ?: 0) or bit
            }
        }
        map
    }

    @Volatile
    private var active = false

    @Volatile
    private var imeName = ""

    @Volatile
    private var fullPinyinIme = false

    @Volatile
    private var tail = ""

    fun setActive(value: Boolean) {
        active = value
        if (!value) tail = ""
    }

    fun onImeUpdate(uniqueName: String) {
        val enabled = uniqueName in FULL_PINYIN_IMES
        if (uniqueName != imeName || !enabled) {
            imeName = uniqueName
            fullPinyinIme = enabled
            tail = ""
        }
    }

    fun onPreeditEmpty(empty: Boolean) {
        if (empty) tail = ""
    }

    fun onPreedit(preedit: String) {
        if (!active || !fullPinyinIme) {
            tail = ""
            return
        }
        tail = extractTail(preedit)
    }

    fun clear() {
        tail = ""
    }

    /** Current active ASCII pinyin tail, or empty when inactive / non-full-pinyin / no preedit. */
    fun currentPrefix(): String = if (active && fullPinyinIme) tail else ""

    /**
     * Extract the trailing contiguous ASCII latin segment from fcitx preedit.
     * Drops committed Hanzi and syllable separators (`'`, space) so continuous multi-syllable
     * input (e.g. `"我是zh"`, `"wo'shi'zh"`) focuses on the unfinished tail.
     */
    fun extractTail(preedit: String): String {
        if (preedit.isEmpty()) return ""
        val last = preedit[preedit.lastIndex]
        if (last !in 'a'..'z' && last !in 'A'..'Z') return ""
        var start = preedit.length - 1
        while (start > 0) {
            val c = preedit[start - 1]
            if (c in 'a'..'z' || c in 'A'..'Z') start-- else break
        }
        return preedit.substring(start).lowercase()
    }

    /**
     * Bitmask of allowed next letters (`bit 0 = 'a'` .. `bit 25 = 'z'`) after [prefix].
     * Returns `0` when [prefix] is empty or already off a valid full-pinyin syllable path
     * (e.g. 简拼 `"zg"`), signaling callers to apply no prior bias.
     */
    fun allowedNextMask(prefix: String): Int {
        val clean = extractTail(prefix)
        if (clean.isEmpty()) return 0
        val n = clean.length
        val reachable = BooleanArray(n + 1)
        reachable[0] = true
        for (i in 0 until n) {
            if (!reachable[i]) continue
            val maxLen = minOf(6, n - i)
            for (len in 1..maxLen) {
                if (clean.substring(i, i + len) in syllables) {
                    reachable[i + len] = true
                }
            }
        }
        var mask = 0
        for (i in 0..n) {
            if (!reachable[i]) continue
            val stem = clean.substring(i)
            mask = mask or (nextMaskByStem[stem] ?: 0)
        }
        return mask
    }

    fun isNextLetterAllowed(prefix: String, letter: Char): Boolean {
        val c = letter.lowercaseChar()
        if (c !in 'a'..'z') return true
        val mask = allowedNextMask(prefix)
        if (mask == 0) return true
        return (mask and (1 shl (c - 'a'))) != 0
    }

    /**
     * Soft prior for [KeyHitResolver]: `0f` = allowed / neutral, `1f` = unlikely continuation.
     */
    fun nextLetterPrior(prefix: String, letter: Char): Float {
        val c = letter.lowercaseChar()
        if (c !in 'a'..'z') return 0f
        val mask = allowedNextMask(prefix)
        if (mask == 0) return 0f
        return if ((mask and (1 shl (c - 'a'))) != 0) 0f else 1f
    }
}
