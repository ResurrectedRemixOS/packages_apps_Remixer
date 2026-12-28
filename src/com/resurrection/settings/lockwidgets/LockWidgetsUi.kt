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
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.PathInterpolator
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.android.internal.R as InternalR
import com.android.internal.util.catalyxx.GlassSettings
import com.android.settings.R
import com.android.systemui.rr.lockwidgets.render.LockWidgetBoard
import com.android.systemui.rr.lockwidgets.render.LockWidgetIcons
import com.resurrection.settings.iconcolor.IconColors
import kotlin.math.roundToInt

class LockWidgetsUi(
    context: Context,
    val accent: Int = IconColors.accent(context),
    val cardBg: Int = context.getColor(InternalR.color.materialColorSurfaceContainer),
) {

    val density: Float = context.resources.displayMetrics.density
    val onAccent: Int
    val text: Int = context.getColor(InternalR.color.materialColorOnSurface)
    val muted: Int = context.getColor(InternalR.color.materialColorOnSurfaceVariant)
    val cardStroke: Int = context.getColor(InternalR.color.materialColorOutlineVariant)
    val trackBg: Int
    val ripple: Int
    val accentRipple: Int
    val switchOffTrack: Int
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
        ripple = ColorUtils.setAlphaComponent(text, 0x20)
        accentRipple = ColorUtils.setAlphaComponent(accent, 0x24)
        switchOffTrack = ColorUtils.compositeColors(ColorUtils.setAlphaComponent(text, 0x29), cardBg)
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

    fun chip(context: Context, label: CharSequence): TextView =
        TextView(context).apply {
            text = label
            gravity = Gravity.CENTER
            isSingleLine = true
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = typeface(650)
            setTextColor(selectedList(onAccent, this@LockWidgetsUi.text))
            minimumHeight = dp(44f)
            setPadding(dp(15f), 0, dp(15f), 0)
            background = chipBackground()
            accessibilityDelegate = RADIO
        }

    @JvmOverloads
    fun chipBackground(ink: Int = text, line: Int = cardStroke): Drawable =
        RippleDrawable(
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(ink, 0x20)),
            GradientDrawable().apply {
                cornerRadius = dpF(22f)
                color = selectedList(accent, Color.TRANSPARENT)
                setStroke(dp(1f), selectedList(accent, line))
            },
            shape(Color.WHITE, 22f),
        )

    fun shape(color: Int, radiusDp: Float): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dpF(radiusDp)
        }

    fun rowBackground(): Drawable =
        RippleDrawable(ColorStateList.valueOf(ripple), shape(cardBg, 20f), null)

    fun roundButtonBackground(fill: Int = cardBg, ink: Int = text): Drawable =
        RippleDrawable(
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(ink, 0x20)),
            shape(fill, 22f),
            null,
        )

    fun accentButtonBackground(): Drawable =
        RippleDrawable(
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(onAccent, 0x33)),
            shape(accent, 26f),
            null,
        )

    @JvmOverloads
    fun deckBackground(on: Int = cardBg, off: Int = cardBg, ink: Int = text): Drawable {
        val states =
            StateListDrawable().apply {
                addState(
                    intArrayOf(android.R.attr.state_selected),
                    shape(on, 20f).apply { setStroke(dp(2f), accent) },
                )
                addState(intArrayOf(), shape(off, 20f))
            }
        return RippleDrawable(
            ColorStateList.valueOf(ColorUtils.setAlphaComponent(ink, 0x20)),
            states,
            shape(Color.WHITE, 20f),
        )
    }

    fun deckCircleBackground(): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            color = selectedList(accent, ColorUtils.setAlphaComponent(this@LockWidgetsUi.text, 0x17))
        }

    fun boardBackground(): GradientDrawable =
        GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF1A0F30.toInt(), 0xFF4B2045.toInt()),
            )
            .apply { cornerRadius = dpF(26f) }

    fun textButtonBackground(): Drawable {
        val mask =
            GradientDrawable().apply {
                cornerRadius = dpF(20f)
                setColor(Color.WHITE)
            }
        return RippleDrawable(ColorStateList.valueOf(accentRipple), null, mask)
    }

    companion object {
        @JvmField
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

        @JvmField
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

        @JvmField
        val BUTTON: View.AccessibilityDelegate =
            object : View.AccessibilityDelegate() {
                override fun onInitializeAccessibilityNodeInfo(
                    host: View,
                    info: AccessibilityNodeInfo,
                ) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.className = Button::class.java.name
                }
            }

        @JvmStatic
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
    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var inverted = false
    private var checked = false
    private var progress = 0f
    private var animator: ValueAnimator? = null

    private var accentColor = 0xFFFF003F.toInt()
    private var onAccentColor = 0xFF2B0710.toInt()
    private var offTrackColor = 0xFF3A3033.toInt()
    private var offThumbColor = 0xFFD6C1C4.toInt()

    fun applyTheme(ui: LockWidgetsUi, invertedMaster: Boolean) {
        inverted = invertedMaster
        accentColor = ui.accent
        onAccentColor = ui.onAccent
        offTrackColor = ui.switchOffTrack
        offThumbColor = ui.muted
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
        val onThumb = if (inverted) accentColor else onAccentColor

        trackPaint.color = ColorUtils.blendARGB(offTrackColor, onTrack, t)
        canvas.drawRoundRect(0f, 0f, w, h, r, r, trackPaint)

        val edge = 4f * density
        val radius = r - edge
        val from = edge + radius
        val along = from + (w - 2f * from) * t
        thumbPaint.color = ColorUtils.blendARGB(offThumbColor, onThumb, t)
        canvas.drawCircle(if (isLayoutRtl) w - along else along, r, radius, thumbPaint)
    }

    companion object {
        private val INTERPOLATOR = PathInterpolator(0.2f, 0f, 0f, 1f)
    }
}

class LockWidgetsSelectionRow
@JvmOverloads
constructor(context: Context, attrs: AttributeSet? = null) : ViewGroup(context, attrs) {

    internal var onSize: ((Int) -> Unit)? = null
    internal var onRemove: (() -> Unit)? = null

    private val name =
        TextView(context).apply {
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.END
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        }
    private val chips = LinearLayout(context)
    private val remove =
        ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER
            contentDescription = context.getString(R.string.lockscreen_widgets_remove)
            accessibilityDelegate = LockWidgetsUi.BUTTON
            setOnClickListener { onRemove?.invoke() }
        }
    private var ui: LockWidgetsUi? = null
    private var sizes: IntArray? = null
    private val gap = (8f * resources.displayMetrics.density).roundToInt()
    private val line = (44f * resources.displayMetrics.density).roundToInt()
    private var stacked = false

    init {
        addView(name)
        addView(chips)
        addView(remove)
    }

    internal fun applyTheme(next: LockWidgetsUi) {
        ui = next
        name.typeface = next.typeface(650)
        name.setTextColor(next.text)
        remove.background = next.roundButtonBackground()
        remove.setImageDrawable(
            LockWidgetIcons.createDrawable("x", next.dp(20f)).apply { setTint(next.text) }
        )
    }

    internal fun bind(label: String, allowed: IntArray?, current: Int) {
        val theme = ui ?: return
        name.text = label
        remove.visibility = if (allowed == null) GONE else VISIBLE
        if (allowed.contentEquals(sizes).not()) {
            sizes = allowed
            chips.removeAllViews()
            for (size in allowed ?: IntArray(0)) {
                val chip = theme.chip(context, context.getString(sizeName(size)))
                chip.tag = size
                chip.setOnClickListener { if (!it.isSelected) onSize?.invoke(size) }
                chips.addView(
                    chip,
                    LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                        )
                        .apply { if (chips.childCount > 0) marginStart = gap },
                )
            }
        }
        for (i in 0 until chips.childCount) {
            val chip = chips.getChildAt(i)
            chip.isSelected = chip.tag == current
            chip.isEnabled = isEnabled
        }
        remove.isEnabled = isEnabled
    }

    private fun sizeName(size: Int): Int =
        when (size) {
            LockWidgetBoard.CIRCLE -> R.string.lockscreen_widgets_size_circle
            LockWidgetBoard.WIDE -> R.string.lockscreen_widgets_size_wide
            LockWidgetBoard.CARD -> R.string.lockscreen_widgets_size_card
            else -> R.string.lockscreen_widgets_size_pill
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val any = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        name.measure(any, any)
        chips.measure(any, any)
        val square = MeasureSpec.makeMeasureSpec(line, MeasureSpec.EXACTLY)
        remove.measure(square, square)
        val button = if (remove.visibility == GONE) 0 else line + gap
        val buttons = button + if (chips.childCount == 0) 0 else chips.measuredWidth + gap
        stacked = chips.childCount > 0 && name.measuredWidth + buttons > width
        val room = (width - if (stacked) button else buttons).coerceAtLeast(0)
        name.measure(MeasureSpec.makeMeasureSpec(room, MeasureSpec.AT_MOST), any)
        if (stacked) {
            chips.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST), any)
        }
        setMeasuredDimension(width, if (stacked) line * 2 + gap else line)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val width = r - l
        fun place(view: View, start: Int, top: Int) {
            val left = if (isLayoutRtl) width - start - view.measuredWidth else start
            view.layout(left, top, left + view.measuredWidth, top + view.measuredHeight)
        }
        place(name, 0, (line - name.measuredHeight) / 2)
        if (remove.visibility != GONE) place(remove, width - line, 0)
        if (stacked) {
            place(chips, 0, line + gap)
        } else {
            val end = if (remove.visibility == GONE) width else width - line - gap
            place(chips, end - chips.measuredWidth, 0)
        }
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
