/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2023 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.annotation.FloatRange
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.updateLayoutParams
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.theme.CandidateFont
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.data.theme.ThemePrefs.PunctuationPosition
import org.fcitx.fcitx5.android.input.AutoScaleTextView
import org.fcitx.fcitx5.android.input.keyboard.KeyDef.Appearance.Border
import org.fcitx.fcitx5.android.input.keyboard.KeyDef.Appearance.Variant
import org.fcitx.fcitx5.android.utils.styledFloat
import org.fcitx.fcitx5.android.utils.unset
import splitties.dimensions.dp
import splitties.views.dsl.constraintlayout.centerHorizontally
import splitties.views.dsl.constraintlayout.centerInParent
import splitties.views.dsl.constraintlayout.constraintLayout
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.constraintlayout.parentId
import splitties.views.dsl.core.add
import splitties.views.dsl.core.imageView
import splitties.views.dsl.core.lParams
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.view
import splitties.views.dsl.core.wrapContent
import splitties.views.existingOrNewId
import splitties.views.imageResource
import splitties.views.padding
import kotlin.math.min
import kotlin.math.roundToInt

abstract class KeyView(ctx: Context, val theme: Theme, val def: KeyDef.Appearance) :
    CustomGestureView(ctx) {

    val bordered: Boolean
    val borderStroke: Boolean
    val rippled: Boolean
    val radius: Float
    val hMargin: Int
    val vMargin: Int

    init {
        val prefs = ThemeManager.prefs
        bordered = prefs.keyBorder.getValue()
        borderStroke = prefs.keyBorderStroke.getValue()
        rippled = prefs.keyRippleEffect.getValue()
        radius = dp(prefs.keyRadius.getValue().toFloat())
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val hMarginPref =
            if (landscape) prefs.keyHorizontalMarginLandscape else prefs.keyHorizontalMargin
        val vMarginPref =
            if (landscape) prefs.keyVerticalMarginLandscape else prefs.keyVerticalMargin
        hMargin = if (def.margin) dp(hMarginPref.getValue()) else 0
        vMargin = if (def.margin) dp(vMarginPref.getValue()) else 0
    }

    private val cachedLocation = intArrayOf(0, 0)
    private val cachedBounds = Rect()
    private var boundsValid = false
    val bounds: Rect
        get() = cachedBounds.also {
            if (!boundsValid) updateBounds()
        }

    /**
     * KeyView content left margin, in percentage of parent width
     */
    @FloatRange(0.0, 1.0)
    var layoutMarginLeft = 0f

    /**
     * KeyView content right margin, in percentage of parent width
     */
    @FloatRange(0.0, 1.0)
    var layoutMarginRight = 0f

    /**
     * [KeyView] contains 2 parts: `TouchEventView` and `AppearanceView`.
     *
     * `TouchEventView` is the outer [CustomGestureView] that handles touch events.
     *
     * `AppearanceView` in the inner [ConstraintLayout], it can be smaller than its parent,
     * and holds the [bounds] for popup.
     */
    protected val appearanceView = constraintLayout {
        // sync any state from parent
        isDuplicateParentStateEnabled = true
    }

    init {
        // trigger setEnabled(true)
        isEnabled = true
        isClickable = true
        isHapticFeedbackEnabled = false
        if (def.viewId > 0) {
            id = def.viewId
        }
        // key border
        if ((bordered && def.border != Border.Off) || def.border == Border.On) {
            val bkgColor = when (def.variant) {
                Variant.Normal, Variant.AltForeground -> theme.keyBackgroundColor
                Variant.Alternative -> theme.altKeyBackgroundColor
                Variant.Accent -> theme.accentKeyBackgroundColor
            }
            val borderOrShadowWidth = dp(1)
            // background: key border
            appearanceView.background = if (borderStroke) borderedKeyBackgroundDrawable(
                bkgColor, theme.keyShadowColor,
                radius, borderOrShadowWidth, hMargin, vMargin
            ) else shadowedKeyBackgroundDrawable(
                bkgColor, theme.keyShadowColor,
                radius, borderOrShadowWidth, hMargin, vMargin
            )
            // foreground: press highlight or ripple
            setupPressHighlight()
        } else {
            // normal press highlight for keys without special background
            // special background is handled in `onSizeChanged()`
            if (def.border != Border.Special) {
                setupPressHighlight()
            }
        }
        add(appearanceView, lParams(matchParent, matchParent))
    }

    private fun setupPressHighlight(mask: Drawable? = null) {
        appearanceView.foreground = if (rippled) {
            RippleDrawable(
                ColorStateList.valueOf(theme.keyPressHighlightColor), null,
                // ripple should be masked with an opaque color
                mask ?: highlightMaskDrawable(Color.WHITE)
            )
        } else if (bordered && borderStroke) {
            StateListDrawable().apply {
                addState(
                    intArrayOf(android.R.attr.state_pressed),
                    borderedKeyBackgroundDrawable(
                        Color.TRANSPARENT, theme.keyShadowColor,
                        radius, dp(2), hMargin, vMargin
                    )
                )
            }
        } else {
            StateListDrawable().apply {
                addState(
                    intArrayOf(android.R.attr.state_pressed),
                    // use mask drawable as highlight directly
                    mask ?: highlightMaskDrawable(theme.keyPressHighlightColor)
                )
            }
        }
    }

    private fun highlightMaskDrawable(@ColorInt color: Int): Drawable {
        return if (bordered) insetRadiusDrawable(hMargin, vMargin, radius, color)
        else InsetDrawable(ColorDrawable(color), hMargin, vMargin, hMargin, vMargin)
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        appearanceView.alpha = if (enabled) 1f else styledFloat(android.R.attr.disabledAlpha)
    }

    fun updateBounds() {
        val (x, y) = cachedLocation.also { appearanceView.getLocationInWindow(it) }
        cachedBounds.set(x, y, x + appearanceView.width, y + appearanceView.height)
        boundsValid = true
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        boundsValid = false
        if (layoutMarginLeft != 0f || layoutMarginRight != 0f) {
            val w = right - left
            val h = bottom - top
            val layoutWidth = (w * (1f - layoutMarginLeft - layoutMarginRight)).roundToInt()
            appearanceView.updateLayoutParams<LayoutParams> {
                leftMargin = (w * layoutMarginLeft).roundToInt()
                rightMargin = (w * layoutMarginRight).roundToInt()
            }
            // sets `measuredWidth` and `measuredHeight` of `AppearanceView`
            // https://developer.android.com/guide/topics/ui/how-android-draws#measure
            appearanceView.measure(
                MeasureSpec.makeMeasureSpec(layoutWidth, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)
            )
        }
        super.onLayout(changed, left, top, right, bottom)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (bordered) return
        when (def.viewId) {
            R.id.button_space -> {
                // Match letter-key radius (Gboard-like bar, not a stubby 3dp chip).
                val bkgRadius = radius
                val minHeight = dp(26)
                val hInset = dp(6)
                val vInset = if (h < minHeight) 0 else min((h - minHeight) / 2, dp(12))
                appearanceView.background = insetRadiusDrawable(
                    hInset, vInset, bkgRadius, theme.spaceBarColor
                )
                // InsetDrawable sets padding to container view; remove padding to prevent text from bing clipped
                appearanceView.padding = 0
                // apply press highlight for background area
                setupPressHighlight(
                    insetRadiusDrawable(
                        hInset, vInset, bkgRadius,
                        if (rippled) Color.WHITE else theme.keyPressHighlightColor
                    )
                )
            }
            R.id.button_return -> {
                // Rounded rect like other accent keys — not a floating circle.
                val maxH = dp(40)
                val vInset = if (h <= maxH) dp(4) else (h - maxH) / 2
                val hInset = dp(4)
                appearanceView.background = insetRadiusDrawable(
                    hInset, vInset, radius, theme.accentKeyBackgroundColor
                )
                appearanceView.padding = 0
                setupPressHighlight(
                    insetRadiusDrawable(
                        hInset, vInset, radius,
                        if (rippled) Color.WHITE else theme.keyPressHighlightColor
                    )
                )
            }
        }
    }
}

@SuppressLint("ViewConstructor")
open class TextKeyView(ctx: Context, theme: Theme, def: KeyDef.Appearance.Text) :
    KeyView(ctx, theme, def) {
    /** Constructor [def] is typed; parent [KeyView.def] is only [KeyDef.Appearance]. */
    protected val textAppearance: KeyDef.Appearance.Text = def

    val mainText = view(::AutoScaleTextView) {
        isClickable = false
        isFocusable = false
        background = null
        text = def.displayText
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, def.textSize)
        textDirection = View.TEXT_DIRECTION_FIRST_STRONG_LTR
        gravity = Gravity.CENTER
        // Fit key bounds (incl. short keyboard heights) and center by glyph, not CJK em-box.
        scaleMode = AutoScaleTextView.Mode.Proportional
        // Do not use setTypeface(typeface, style): Typeface.create drops fallbacks.
        setTypeface(CandidateFont.uiTypeface(ctx, def.textStyle))
        setTextColor(
            when (def.variant) {
                Variant.Normal -> theme.keyTextColor
                Variant.AltForeground, Variant.Alternative -> theme.altKeyTextColor
                Variant.Accent -> theme.accentKeyTextColor
            }
        )
    }

    init {
        appearanceView.apply {
            // Fill the key face so Proportional can scale against real bounds.
            add(mainText, lParams(0, 0) {
                topToTop = parentId
                bottomToBottom = parentId
                leftToLeft = parentId
                rightToRight = parentId
                topMargin = vMargin
                bottomMargin = vMargin
                leftMargin = hMargin
                rightMargin = hMargin
            })
        }
    }
}

@SuppressLint("ViewConstructor")
class AltTextKeyView(ctx: Context, theme: Theme, def: KeyDef.Appearance.AltText) :
    TextKeyView(ctx, theme, def) {
    val altText = view(::AutoScaleTextView) {
        isClickable = false
        isFocusable = false
        // Quieter than letter size — closer to Gboard's secondary symbols.
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 9.5f)
        setTypeface(CandidateFont.uiTypeface(ctx, Typeface.NORMAL))
        text = def.altText
        textDirection = View.TEXT_DIRECTION_FIRST_STRONG_LTR
        gravity = Gravity.CENTER
        scaleMode = AutoScaleTextView.Mode.Proportional
        setTextColor(
            when (def.variant) {
                Variant.Normal, Variant.AltForeground, Variant.Alternative -> theme.altKeyTextColor
                Variant.Accent -> theme.accentKeyTextColor
            }
        )
        alpha = 0.72f
    }

    init {
        appearanceView.apply {
            add(altText, lParams(0, 0))
        }
        applyLayout()
    }

    /**
     * Gboard-style: letter centered, secondary digit/symbol in the top-left of the
     * *rounded key face*. [hMargin]/[vMargin] alone land on the square inset corner,
     * which sits outside the rounded fill — badges look glued to the corner and clipped.
     * Extra inset tracks [radius] so the glyph stays inside the visible button.
     */
    private fun applyTopLeftAltTextPosition() {
        val cornerPad = maxOf(dp(5), (radius * 0.42f).roundToInt())
        mainText.updateLayoutParams<ConstraintLayout.LayoutParams> {
            width = 0
            height = 0
            topToTop = parentId
            bottomToBottom = parentId
            leftToLeft = parentId
            rightToRight = parentId
            bottomToTop = unset
            verticalWeight = 0f
            topMargin = vMargin
            bottomMargin = vMargin
            leftMargin = hMargin
            rightMargin = hMargin
        }
        altText.visibility = View.VISIBLE
        altText.gravity = Gravity.TOP or Gravity.START
        altText.updateLayoutParams<ConstraintLayout.LayoutParams> {
            width = wrapContent
            height = wrapContent
            topToTop = parentId
            bottomToBottom = unset
            topToBottom = unset
            leftToLeft = parentId
            rightToRight = unset
            verticalWeight = 0f
            topMargin = vMargin + cornerPad
            bottomMargin = 0
            leftMargin = hMargin + cornerPad
            rightMargin = 0
        }
    }

    /**
     * Function keys with a multi-char label (?123) + hint (9键): hint centered above the
     * main label, not a cramped corner badge.
     */
    private fun applyStackedAltTextPosition() {
        mainText.updateLayoutParams<ConstraintLayout.LayoutParams> {
            width = 0
            height = 0
            topToBottom = altText.existingOrNewId
            bottomToBottom = parentId
            leftToLeft = parentId
            rightToRight = parentId
            topToTop = unset
            bottomToTop = unset
            verticalWeight = 0f
            topMargin = 0
            bottomMargin = vMargin + dp(2)
            leftMargin = hMargin
            rightMargin = hMargin
        }
        altText.visibility = View.VISIBLE
        altText.gravity = Gravity.CENTER
        altText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10f)
        altText.updateLayoutParams<ConstraintLayout.LayoutParams> {
            width = 0
            height = wrapContent
            topToTop = parentId
            bottomToTop = mainText.existingOrNewId
            bottomToBottom = unset
            topToBottom = unset
            leftToLeft = parentId
            rightToRight = parentId
            verticalWeight = 0f
            topMargin = vMargin + dp(2)
            bottomMargin = 0
            leftMargin = hMargin
            rightMargin = hMargin
        }
    }

    private fun applyNoAltTextPosition() {
        mainText.updateLayoutParams<ConstraintLayout.LayoutParams> {
            width = 0
            height = 0
            topToTop = parentId
            bottomToBottom = parentId
            leftToLeft = parentId
            rightToRight = parentId
            bottomToTop = unset
            verticalWeight = 0f
            topMargin = vMargin
            bottomMargin = vMargin
            leftMargin = hMargin
            rightMargin = hMargin
        }
        altText.visibility = View.GONE
    }

    private fun applyLayout() {
        when (ThemeManager.prefs.punctuationPosition.getValue()) {
            PunctuationPosition.TopLeft -> {
                // Single-letter keys: corner badge. Multi-char (?123): stacked hint.
                if (textAppearance.displayText.length == 1) applyTopLeftAltTextPosition()
                else applyStackedAltTextPosition()
            }
            PunctuationPosition.None -> applyNoAltTextPosition()
        }
    }
}

@SuppressLint("ViewConstructor")
class ImageKeyView(ctx: Context, theme: Theme, def: KeyDef.Appearance.Image) :
    KeyView(ctx, theme, def) {
    val img = imageView { configure(theme, def.src, def.variant) }

    init {
        appearanceView.apply {
            add(img, lParams(wrapContent, wrapContent) {
                centerInParent()
            })
        }
    }
}

private fun ImageView.configure(theme: Theme, @DrawableRes src: Int, variant: Variant) = apply {
    isClickable = false
    isFocusable = false
    imageTintList = ColorStateList.valueOf(
        when (variant) {
            Variant.Normal -> theme.keyTextColor
            Variant.AltForeground, Variant.Alternative -> theme.altKeyTextColor
            Variant.Accent -> theme.accentKeyTextColor
        }
    )
    imageResource = src
}

@SuppressLint("ViewConstructor")
class ImageTextKeyView(ctx: Context, theme: Theme, def: KeyDef.Appearance.ImageText) :
    TextKeyView(ctx, theme, def) {
    val img = imageView {
        configure(theme, def.src, def.variant)
    }

    init {
        appearanceView.apply {
            add(img, lParams(dp(13), dp(13)))
        }
        mainText.updateLayoutParams<ConstraintLayout.LayoutParams> {
            width = 0
            height = 0
            topToBottom = img.existingOrNewId
            bottomToBottom = parentId
            leftToLeft = parentId
            rightToRight = parentId
            topToTop = unset
            bottomMargin = vMargin + dp(4)
            topMargin = 0
            leftMargin = hMargin
            rightMargin = hMargin
        }
        img.updateLayoutParams<ConstraintLayout.LayoutParams> {
            centerHorizontally()
            topToTop = parentId
            bottomToBottom = unset
            bottomToTop = mainText.existingOrNewId
        }
        updateMargins(resources.configuration.orientation)
    }

    private fun updateMargins(orientation: Int) {
        when (orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> {
                mainText.updateLayoutParams<ConstraintLayout.LayoutParams> {
                    bottomMargin = vMargin + dp(2)
                }
                img.updateLayoutParams<ConstraintLayout.LayoutParams> {
                    topMargin = vMargin + dp(4)
                }
            }
            else -> {
                mainText.updateLayoutParams<ConstraintLayout.LayoutParams> {
                    bottomMargin = vMargin + dp(4)
                }
                img.updateLayoutParams<ConstraintLayout.LayoutParams> {
                    topMargin = vMargin + dp(8)
                }
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        updateMargins(newConfig.orientation)
    }
}

/**
 * 九键：数字大、字母在下，不跟 QWERTY 标点角标抢位置。
 * 两段竖向 chain + Proportional，矮键盘时缩进键框内并保持居中。
 */
@SuppressLint("ViewConstructor")
class T9KeyView(ctx: Context, theme: Theme, def: KeyDef.Appearance.T9) :
    TextKeyView(ctx, theme, def) {
    private val letters = view(::AutoScaleTextView) {
        isClickable = false
        isFocusable = false
        background = null
        text = def.altText
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
        setTypeface(CandidateFont.uiTypeface(ctx, Typeface.BOLD))
        textDirection = View.TEXT_DIRECTION_FIRST_STRONG_LTR
        gravity = Gravity.CENTER
        scaleMode = AutoScaleTextView.Mode.Proportional
        setTextColor(theme.altKeyTextColor)
        letterSpacing = 0.08f
    }

    init {
        mainText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, def.textSize)
        appearanceView.apply {
            add(letters, lParams(0, 0))
        }
        mainText.updateLayoutParams<ConstraintLayout.LayoutParams> {
            width = 0
            height = 0
            topToTop = parentId
            bottomToTop = letters.existingOrNewId
            leftToLeft = parentId
            rightToRight = parentId
            bottomToBottom = unset
            verticalChainStyle = ConstraintLayout.LayoutParams.CHAIN_SPREAD
            verticalWeight = 1.8f
            topMargin = vMargin + dp(4)
            bottomMargin = 0
            leftMargin = hMargin
            rightMargin = hMargin
        }
        letters.updateLayoutParams<ConstraintLayout.LayoutParams> {
            width = 0
            height = 0
            topToBottom = mainText.existingOrNewId
            bottomToBottom = parentId
            leftToLeft = parentId
            rightToRight = parentId
            verticalWeight = 1f
            bottomMargin = vMargin + dp(6)
            topMargin = 0
            leftMargin = hMargin
            rightMargin = hMargin
        }
    }
}
