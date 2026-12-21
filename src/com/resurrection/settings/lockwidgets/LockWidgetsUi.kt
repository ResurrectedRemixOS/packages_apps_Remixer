/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.lockwidgets

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.PathInterpolator
import android.widget.RadioButton
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.android.internal.R as InternalR
import com.android.internal.util.catalyxx.GlassSettings
import com.resurrection.settings.iconcolor.IconColors
import kotlin.math.roundToInt

internal class LockWidgetsUi(context: Context) {

    val density: Float = context.resources.displayMetrics.density
    val accent: Int = IconColors.accent(context)
    val onAccent: Int
    val text: Int = context.getColor(InternalR.color.materialColorOnSurface)
    val muted: Int = context.getColor(InternalR.color.materialColorOnSurfaceVariant)
    val cardBg: Int = context.getColor(InternalR.color.materialColorSurfaceContainer)
    val cardStroke: Int = context.getColor(InternalR.color.materialColorOutlineVariant)
    val trackBg: Int
    val divider: Int
    val ripple: Int
    val accentRipple: Int
    val accentTint: Int
    val switchOffTrack: Int
    val switchOffThumb: Int
    private val hue: Float
    private val sat: Float

    init {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(accent, hsl)
        hue = hsl[0]
        sat = if (hsl[1] < 0.12f) 0f else 1f
        val darkInk = ColorUtils.HSLToColor(floatArrayOf(hue, 0.72f * sat, 0.10f))
        val darkContrast = ColorUtils.calculateContrast(darkInk, accent)
        val whiteContrast = ColorUtils.calculateContrast(Color.WHITE, accent)
        onAccent = if (darkContrast >= whiteContrast) darkInk else Color.WHITE
        trackBg = ColorUtils.compositeColors(ColorUtils.setAlphaComponent(text, 0x10), cardBg)
        divider = ColorUtils.setAlphaComponent(text, 0x10)
        ripple = ColorUtils.setAlphaComponent(text, 0x20)
        accentRipple = ColorUtils.setAlphaComponent(accent, 0x24)
        accentTint = ColorUtils.setAlphaComponent(accent, 0x33)
        switchOffTrack = ColorUtils.compositeColors(ColorUtils.setAlphaComponent(text, 0x16), cardBg)
        switchOffThumb = ColorUtils.setAlphaComponent(muted, 0xC8)
    }

    fun dp(value: Float): Int = (value * density).roundToInt()

    fun dpF(value: Float): Float = value * density

    fun hsl(saturation: Float, lightness: Float): Int =
        ColorUtils.HSLToColor(floatArrayOf(hue, saturation * sat, lightness))

    fun typeface(weight: Int): Typeface = Typeface.create(Typeface.DEFAULT, weight, false)

    fun stageBackground(): GradientDrawable {
        val base = hsl(0.16f, 0.11f)
        val glowStrong = ColorUtils.compositeColors(ColorUtils.setAlphaComponent(accent, 0xA8), base)
        val glowMid = ColorUtils.compositeColors(ColorUtils.setAlphaComponent(accent, 0x2B), base)
        return GradientDrawable().apply {
            gradientType = GradientDrawable.RADIAL_GRADIENT
            setGradientCenter(0.5f, 1.18f)
            gradientRadius = dpF(255f)
            setColors(intArrayOf(glowStrong, glowMid, base), floatArrayOf(0f, 0.50f, 0.78f))
            cornerRadius = dpF(26f)
            setStroke(dp(1f), hsl(0.14f, 0.22f))
        }
    }

    fun cardBackground(): GradientDrawable =
        GradientDrawable().apply {
            setColor(cardBg)
            cornerRadius = dpF(26f)
            setStroke(dp(1f), cardStroke)
        }

    fun trackBackground(radiusDp: Float): GradientDrawable =
        GradientDrawable().apply {
            setColor(trackBg)
            cornerRadius = dpF(radiusDp)
        }

    fun masterPillBackground(): Drawable {
        val fill =
            ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_selected), intArrayOf()),
                intArrayOf(accent, cardBg),
            )
        val stroke =
            ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_selected), intArrayOf()),
                intArrayOf(Color.TRANSPARENT, cardStroke),
            )
        val shape =
            GradientDrawable().apply {
                cornerRadius = dpF(32f)
                color = fill
                setStroke(dp(1f), stroke)
            }
        return RippleDrawable(ColorStateList.valueOf(ripple), shape, null)
    }

    fun segmentPill(context: Context, label: CharSequence): TextView {
        val fill = selectedList(accent, Color.TRANSPARENT)
        val textColor = selectedList(onAccent, muted)
        val shape =
            GradientDrawable().apply {
                cornerRadius = dpF(99f)
                color = fill
            }
        return TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.END
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            typeface = typeface(650)
            setTextColor(textColor)
            minHeight = dp(38f)
            val pad = dp(6f)
            setPadding(pad, 0, pad, 0)
            background = RippleDrawable(ColorStateList.valueOf(ripple), shape, null)
            accessibilityDelegate = RADIO
        }
    }

    fun thumbnailRingBackground(): Drawable {
        val outer =
            GradientDrawable().apply {
                cornerRadius = dpF(19f)
                setColor(Color.TRANSPARENT)
                setStroke(dp(2.5f), accent)
            }
        val inner =
            GradientDrawable().apply {
                cornerRadius = dpF(16.5f)
                setColor(Color.TRANSPARENT)
                setStroke(dp(2.5f), cardBg)
            }
        val selectedLayer =
            LayerDrawable(arrayOf(outer, inner)).apply {
                val inset = dp(2.5f)
                setLayerInset(1, inset, inset, inset, inset)
            }
        val unselectedStroke =
            GradientDrawable().apply {
                cornerRadius = dpF(15f)
                setColor(Color.TRANSPARENT)
                setStroke(dp(1f), cardStroke)
            }
        val unselectedLayer = InsetDrawable(unselectedStroke, dp(4f))
        val states =
            StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_selected), selectedLayer)
                addState(intArrayOf(), unselectedLayer)
            }
        val mask =
            GradientDrawable().apply {
                cornerRadius = dpF(19f)
                setColor(Color.WHITE)
            }
        return RippleDrawable(ColorStateList.valueOf(ripple), states, mask)
    }

    fun pickerCircleBackground(): Drawable {
        val fill = selectedList(accent, trackBg)
        val outerRing = selectedList(accent, Color.TRANSPARENT)
        val innerGap = selectedList(cardBg, Color.TRANSPARENT)
        val outer =
            GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.TRANSPARENT)
                setStroke(dp(2f), outerRing)
            }
        val mid =
            GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.TRANSPARENT)
                setStroke(dp(2f), innerGap)
            }
        val core =
            GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                color = fill
            }
        val layers =
            LayerDrawable(arrayOf(outer, mid, core)).apply {
                val i1 = dp(2f)
                val i2 = dp(4f)
                setLayerInset(1, i1, i1, i1, i1)
                setLayerInset(2, i2, i2, i2, i2)
            }
        val mask =
            GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.WHITE)
            }
        return RippleDrawable(ColorStateList.valueOf(ripple), layers, mask)
    }

    fun badgeBackground(selected: Boolean): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (selected) accent else cardStroke)
        }

    fun slotBackground(): Drawable {
        val outer =
            GradientDrawable().apply {
                cornerRadius = dpF(26f)
                setColor(Color.TRANSPARENT)
                setStroke(dp(2f), accent)
            }
        val mid =
            GradientDrawable().apply {
                cornerRadius = dpF(24f)
                setColor(Color.TRANSPARENT)
                setStroke(dp(2f), cardBg)
            }
        val core =
            GradientDrawable().apply {
                cornerRadius = dpF(22f)
                setColor(accentTint)
            }
        val selectedLayer =
            LayerDrawable(arrayOf(outer, mid, core)).apply {
                val i1 = dp(2f)
                val i2 = dp(4f)
                setLayerInset(1, i1, i1, i1, i1)
                setLayerInset(2, i2, i2, i2, i2)
            }
        val emptyLayer =
            InsetDrawable(
                GradientDrawable().apply {
                    cornerRadius = dpF(22f)
                    setColor(Color.TRANSPARENT)
                    setStroke(dp(1.5f), cardStroke, dpF(5f), dpF(4f))
                },
                dp(2f),
            )
        val filledLayer =
            InsetDrawable(
                GradientDrawable().apply {
                    cornerRadius = dpF(22f)
                    setColor(trackBg)
                    setStroke(dp(1f), cardStroke)
                },
                dp(2f),
            )
        val states =
            StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_selected), selectedLayer)
                addState(intArrayOf(android.R.attr.state_activated), emptyLayer)
                addState(intArrayOf(), filledLayer)
            }
        val mask =
            GradientDrawable().apply {
                cornerRadius = dpF(24f)
                setColor(Color.WHITE)
            }
        return RippleDrawable(ColorStateList.valueOf(ripple), states, mask)
    }

    fun slotBadgeBackground(): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            color = selectedList(accent, cardStroke)
        }

    fun rowRipple(): Drawable {
        val mask =
            GradientDrawable().apply {
                cornerRadius = dpF(14f)
                setColor(Color.WHITE)
            }
        return RippleDrawable(ColorStateList.valueOf(ripple), null, mask)
    }

    fun stageChipBackground(): GradientDrawable =
        GradientDrawable().apply {
            setColor(0x59000000)
            cornerRadius = dpF(12f)
        }

    fun stageDot(): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(accent)
            setSize(dp(7f), dp(7f))
        }

    fun textButtonBackground(): Drawable {
        val mask =
            GradientDrawable().apply {
                cornerRadius = dpF(20f)
                setColor(Color.WHITE)
            }
        return RippleDrawable(ColorStateList.valueOf(accentRipple), null, mask)
    }

    companion object {
        val RADIO: View.AccessibilityDelegate =
            object : View.AccessibilityDelegate() {
                override fun onInitializeAccessibilityNodeInfo(
                    host: View,
                    info: AccessibilityNodeInfo,
                ) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.className = RadioButton::class.java.name
                    info.isCheckable = true
                    info.isChecked = host.isSelected
                }
            }

        val SWITCH: View.AccessibilityDelegate =
            object : View.AccessibilityDelegate() {
                override fun onInitializeAccessibilityNodeInfo(
                    host: View,
                    info: AccessibilityNodeInfo,
                ) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.className = Switch::class.java.name
                    info.isCheckable = true
                    info.isChecked = host.isSelected
                }
            }

        fun selectedList(on: Int, off: Int): ColorStateList =
            ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_selected), intArrayOf()),
                intArrayOf(on, off),
            )
    }
}

class LockWidgetsSwitchView
@JvmOverloads
constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    private var inverted = false
    private var checked = false
    private var progress = 0f
    private var animator: ValueAnimator? = null

    private var accentColor = 0xFFFF003F.toInt()
    private var onAccentColor = 0xFF2B0710.toInt()
    private var offTrackColor = 0xFF3A3033.toInt()
    private var offOutlineColor = 0xFF5A4A4E.toInt()
    private var offThumbColor = 0xFF8F7C80.toInt()

    internal fun applyTheme(ui: LockWidgetsUi, invertedMaster: Boolean) {
        inverted = invertedMaster
        accentColor = ui.accent
        onAccentColor = ui.onAccent
        offTrackColor = ui.switchOffTrack
        offOutlineColor = ui.cardStroke
        offThumbColor = ui.switchOffThumb
        invalidate()
    }

    fun setChecked(next: Boolean, animate: Boolean) {
        if (checked == next && animator == null) {
            progress = if (next) 1f else 0f
            invalidate()
            return
        }
        checked = next
        animator?.cancel()
        animator = null
        val target = if (next) 1f else 0f
        if (!animate || !isAttachedToWindow || !ValueAnimator.areAnimatorsEnabled()) {
            progress = target
            invalidate()
            return
        }
        animator =
            ValueAnimator.ofFloat(progress, target).apply {
                duration = 160L
                interpolator = INTERPOLATOR
                addUpdateListener {
                    progress = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val r = h / 2f
        val t = progress.coerceIn(0f, 1f)

        val onTrack = if (inverted) onAccentColor else accentColor
        val onThumb = if (inverted) accentColor else Color.WHITE

        trackPaint.color = ColorUtils.blendARGB(offTrackColor, onTrack, t)
        rect.set(0f, 0f, w, h)
        canvas.drawRoundRect(rect, r, r, trackPaint)

        if (t < 0.99f) {
            val strokeW = 2f * density
            val half = strokeW / 2f
            strokePaint.strokeWidth = strokeW
            strokePaint.color =
                ColorUtils.setAlphaComponent(
                    offOutlineColor,
                    ((1f - t) * Color.alpha(offOutlineColor)).roundToInt(),
                )
            rect.set(half, half, w - half, h - half)
            canvas.drawRoundRect(rect, r - half, r - half, strokePaint)
        }

        val offRadius = 8f * density
        val onRadius = 12f * density
        val thumbRadius = offRadius + (onRadius - offRadius) * t
        val startCx = 16f * density
        val endCx = w - 16f * density
        val cx = startCx + (endCx - startCx) * t
        thumbPaint.color = ColorUtils.blendARGB(offThumbColor, onThumb, t)
        canvas.drawCircle(cx, h / 2f, thumbRadius, thumbPaint)
    }

    companion object {
        private val INTERPOLATOR = PathInterpolator(0.2f, 0f, 0f, 1f)
    }
}

class LockWidgetsOpacitySlider
@JvmOverloads
constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private val trackBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trackFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val thumbHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trackRect = RectF()
    private val fillRect = RectF()
    private val thumbRect = RectF()

    private var value = LockWidgetsStore.DEFAULT_TRANSPARENCY
    private var onValueChanged: ((Int) -> Unit)? = null

    private var accentColor = 0xFFFF003F.toInt()
    private var trackColor = 0x1AFFFFFF
    private var haloColor = 0xFF2A2224.toInt()

    init {
        isFocusable = true
        isClickable = true
    }

    internal fun applyTheme(ui: LockWidgetsUi) {
        accentColor = ui.accent
        trackColor = ColorUtils.setAlphaComponent(ui.text, 0x1A)
        haloColor = ui.cardBg
        invalidate()
    }

    fun setOnValueChanged(listener: ((Int) -> Unit)?) {
        onValueChanged = listener
    }

    fun setValue(next: Int) {
        val snapped = LockWidgetsStore.snapOpacity(next)
        if (value != snapped) {
            value = snapped
            invalidate()
        }
    }

    fun getValue(): Int = value

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        alpha = if (enabled) 1f else 0.4f
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                updateFromX(event.x)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                updateFromX(event.x)
                return true
            }
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                updateFromX(event.x)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun updateFromX(x: Float) {
        val pad = 6f * density
        val usable = (width - 2f * pad).coerceAtLeast(1f)
        val fraction = ((x - pad) / usable).coerceIn(0f, 1f)
        val raw =
            LockWidgetsStore.MIN_OPACITY +
                (fraction * (LockWidgetsStore.MAX_OPACITY - LockWidgetsStore.MIN_OPACITY)).roundToInt()
        val snapped = LockWidgetsStore.snapOpacity(raw)
        if (snapped != value) {
            value = snapped
            invalidate()
            sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_SELECTED)
            onValueChanged?.invoke(snapped)
        }
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = SeekBar::class.java.name
        info.rangeInfo =
            AccessibilityNodeInfo.RangeInfo.obtain(
                AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT,
                LockWidgetsStore.MIN_OPACITY.toFloat(),
                LockWidgetsStore.MAX_OPACITY.toFloat(),
                value.toFloat(),
            )
        if (isEnabled) {
            if (value > LockWidgetsStore.MIN_OPACITY) {
                info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
            }
            if (value < LockWidgetsStore.MAX_OPACITY) {
                info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
            }
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS)
        }
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        if (super.performAccessibilityAction(action, arguments)) return true
        if (!isEnabled) return false
        val next =
            when (action) {
                AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> value + LockWidgetsStore.OPACITY_STEP
                AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> value - LockWidgetsStore.OPACITY_STEP
                android.R.id.accessibilityActionSetProgress -> {
                    val v =
                        arguments?.getFloat(
                            AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,
                            value.toFloat(),
                        ) ?: value.toFloat()
                    v.roundToInt()
                }
                else -> return false
            }
        val snapped = LockWidgetsStore.snapOpacity(next)
        if (snapped != value) {
            value = snapped
            invalidate()
            onValueChanged?.invoke(snapped)
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val cy = h / 2f
        val pad = 6f * density
        val trackH = 16f * density
        val trackR = trackH / 2f
        val left = pad
        val right = w - pad
        val fraction =
            ((value - LockWidgetsStore.MIN_OPACITY).toFloat() /
                    (LockWidgetsStore.MAX_OPACITY - LockWidgetsStore.MIN_OPACITY))
                .coerceIn(0f, 1f)
        val thumbX = left + (right - left) * fraction

        trackBgPaint.color = trackColor
        trackRect.set(left, cy - trackH / 2f, right, cy + trackH / 2f)
        canvas.drawRoundRect(trackRect, trackR, trackR, trackBgPaint)

        trackFillPaint.color = accentColor
        val fillRight = thumbX.coerceAtLeast(left + trackH)
        fillRect.set(left, cy - trackH / 2f, fillRight.coerceAtMost(right), cy + trackH / 2f)
        canvas.drawRoundRect(fillRect, trackR, trackR, trackFillPaint)

        val thumbW = 6f * density
        val thumbH = 28f * density
        val halo = 3f * density
        thumbHaloPaint.color = haloColor
        thumbRect.set(
            thumbX - thumbW / 2f - halo,
            cy - thumbH / 2f - halo,
            thumbX + thumbW / 2f + halo,
            cy + thumbH / 2f + halo,
        )
        canvas.drawRoundRect(thumbRect, (thumbW / 2f) + halo, (thumbW / 2f) + halo, thumbHaloPaint)

        thumbPaint.color = accentColor
        thumbRect.set(
            thumbX - thumbW / 2f,
            cy - thumbH / 2f,
            thumbX + thumbW / 2f,
            cy + thumbH / 2f,
        )
        canvas.drawRoundRect(thumbRect, thumbW / 2f, thumbW / 2f, thumbPaint)
    }
}

class LockWidgetsMaterialSwatchView
@JvmOverloads
constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val discPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var material = GlassSettings.MATERIAL_FROSTED

    init {
        outlineProvider =
            object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    if (view.width > 0 && view.height > 0) {
                        outline.setRoundRect(0, 0, view.width, view.height, 14f * density)
                    }
                }
            }
        clipToOutline = true
    }

    fun setMaterial(next: Int) {
        if (material != next) {
            material = next
            invalidate()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            bgPaint.shader =
                LinearGradient(
                    0f,
                    0f,
                    w.toFloat(),
                    h.toFloat(),
                    0xFF8E2F5C.toInt(),
                    0xFFF39B74.toInt(),
                    Shader.TileMode.CLAMP,
                )
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val cx = w / 2f
        val cy = h / 2f
        val r = (minOf(w, h) / 2f - 8f * density).coerceAtLeast(4f)
        strokePaint.strokeWidth = 1.1f * density

        when (material) {
            GlassSettings.MATERIAL_SOLID -> {
                discPaint.color = 0xFF2A2224.toInt()
                canvas.drawCircle(cx, cy, r, discPaint)
                strokePaint.shader = null
                strokePaint.color = 0x1AFFFFFF
                canvas.drawCircle(cx, cy, r - strokePaint.strokeWidth / 2f, strokePaint)
            }
            GlassSettings.MATERIAL_LIQUID -> {
                discPaint.color = 0x22FFFFFF
                canvas.drawCircle(cx, cy, r, discPaint)
                sheenPaint.shader =
                    LinearGradient(
                        cx - r,
                        cy - r,
                        cx + r * 0.4f,
                        cy + r,
                        intArrayOf(0x66FFFFFF, 0x12FFFFFF, 0x00FFFFFF, 0x29FFFFFF),
                        floatArrayOf(0f, 0.35f, 0.72f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                canvas.drawCircle(cx, cy, r, sheenPaint)
                sheenPaint.shader = null
                strokePaint.shader =
                    LinearGradient(
                        cx - r,
                        cy - r,
                        cx + r,
                        cy + r,
                        intArrayOf(0xCCFFFFFF.toInt(), 0x44FFFFFF, 0x80FFFFFF.toInt()),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                canvas.drawCircle(cx, cy, r - strokePaint.strokeWidth / 2f, strokePaint)
                strokePaint.shader = null
            }
            else -> {
                discPaint.color = 0x80281A1E.toInt()
                canvas.drawCircle(cx, cy, r, discPaint)
                strokePaint.shader = null
                strokePaint.color = 0x33FFFFFF
                canvas.drawCircle(cx, cy, r - strokePaint.strokeWidth / 2f, strokePaint)
            }
        }
    }
}
