/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.lockwidgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import com.android.settingslib.utils.ThreadUtils
import com.android.systemui.rr.lockwidgets.render.LockWidgetIcons
import com.android.systemui.rr.lockwidgets.render.LockWidgetStyleConfig
import com.android.systemui.rr.lockwidgets.render.LockWidgetsGeometry
import com.android.systemui.rr.lockwidgets.render.LockWidgetsRowView
import com.android.systemui.rr.lockwidgets.render.TileInteractionListener
import com.resurrection.settings.glass.GlassPreviewView
import com.resurrection.settings.iconcolor.IconColors
import kotlin.math.roundToInt

class LockWidgetsStageView
@JvmOverloads
constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private val bezelPx = (3.5f * density).roundToInt()
    private val outerRadiusPx = 17f * density
    private val innerRadiusPx = 14f * density

    private val bezelPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0B0708.toInt()
        }
    private val bezelStrokePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = 0x24FFFFFF
            strokeWidth = 1f * density
        }
    private val bezelRect = RectF()

    private val screenContainer: FrameLayout
    private val lockCanvas: LockScreenBackdropView
    private val rowView: LockWidgetsRowView

    private var state: LockWidgetsStore.State? = null
    private var onSlotSelected: ((Int) -> Unit)? = null

    init {
        setWillNotDraw(false)
        clipChildren = false
        clipToPadding = false

        screenContainer =
            FrameLayout(context).apply {
                clipChildren = true
                clipToOutline = true
                outlineProvider =
                    object : ViewOutlineProvider() {
                        override fun getOutline(view: View, outline: Outline) {
                            if (view.width > 0 && view.height > 0) {
                                outline.setRoundRect(0, 0, view.width, view.height, innerRadiusPx)
                            }
                        }
                    }
            }

        lockCanvas = LockScreenBackdropView(context)
        rowView =
            LockWidgetsRowView(context).apply {
                setTileInteractionListener(
                    object : TileInteractionListener {
                        override fun onTileClick(slotIndex: Int, type: String, view: View) {
                            onSlotSelected?.invoke(slotIndex)
                        }
                    }
                )
            }

        val fullViewport =
            object : FrameLayout(context) {
                override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                    val fullW = (LOGICAL_W_DP * density).roundToInt()
                    val fullH = (LOGICAL_H_DP * density).roundToInt()
                    lockCanvas.measure(
                        MeasureSpec.makeMeasureSpec(fullW, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(fullH, MeasureSpec.EXACTLY),
                    )
                    val rowW = (LockWidgetsGeometry.ROW_WIDTH_DP * density).roundToInt()
                    rowView.measure(
                        MeasureSpec.makeMeasureSpec(rowW, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(fullH, MeasureSpec.AT_MOST),
                    )
                    setMeasuredDimension(fullW, fullH)
                }

                override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
                    val fullW = right - left
                    val fullH = bottom - top
                    lockCanvas.layout(0, 0, fullW, fullH)
                    val st = state
                    if (st == null || !st.enabled || rowView.visibility != VISIBLE) {
                        rowView.layout(0, 0, 0, 0)
                        return
                    }
                    val rowW = rowView.measuredWidth
                    val rowH = rowView.measuredHeight
                    val rowLeft = (fullW - rowW) / 2
                    val rowTopPx = computeRowTopDp(st, rowH / density) * density
                    val t = rowTopPx.roundToInt()
                    rowView.layout(rowLeft, t, rowLeft + rowW, t + rowH)
                    lockCanvas.setWidgetsBoundsDp(rowTopPx / density, rowH / density)
                }
            }

        fullViewport.addView(lockCanvas, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        fullViewport.addView(rowView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        screenContainer.addView(fullViewport)
        addView(screenContainer)
    }

    fun setOnSlotSelected(listener: ((Int) -> Unit)?) {
        onSlotSelected = listener
    }

    internal fun bind(nextState: LockWidgetsStore.State, nextSelectedSlot: Int) {
        state = nextState
        val specs = LockWidgetsStore.previewSpecs(context, nextState)
        val hasVisible = nextState.enabled && nextState.activeSlotCount() > 0
        rowView.visibility = if (hasVisible) VISIBLE else GONE
        if (hasVisible) {
            rowView.update(
                specs,
                LockWidgetStyleConfig(
                    layout = nextState.layout,
                    size = nextState.size,
                    tint = nextState.tint,
                    opacity = nextState.opacity,
                    material = nextState.material,
                    isAodOutline = false,
                    surfaceBlurEnabled = false,
                    blurRadiusPx = 0,
                    glassLook = null,
                    previewGlassFallback = true,
                    selectedSlotIndex = nextSelectedSlot,
                ),
            )
        }
        lockCanvas.setState(nextState, hasVisible)
        screenContainer.getChildAt(0)?.requestLayout()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        lockCanvas.loadWallpaper()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        val innerW = (w - 2 * bezelPx).coerceAtLeast(1)
        val innerH = (h - 2 * bezelPx).coerceAtLeast(1)
        screenContainer.measure(
            MeasureSpec.makeMeasureSpec(innerW, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(innerH, MeasureSpec.EXACTLY),
        )
        setMeasuredDimension(w, h)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val w = right - left
        val h = bottom - top
        val innerW = (w - 2 * bezelPx).coerceAtLeast(1)
        val innerH = (h - 2 * bezelPx).coerceAtLeast(1)
        screenContainer.layout(bezelPx, bezelPx, bezelPx + innerW, bezelPx + innerH)

        val viewport = screenContainer.getChildAt(0) as? ViewGroup ?: return
        val fullW = (LOGICAL_W_DP * density).roundToInt()
        val fullH = (LOGICAL_H_DP * density).roundToInt()
        viewport.measure(
            MeasureSpec.makeMeasureSpec(fullW, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(fullH, MeasureSpec.EXACTLY),
        )
        viewport.layout(0, 0, fullW, fullH)
        viewport.pivotX = 0f
        viewport.pivotY = 0f
        viewport.scaleX = innerW.toFloat() / fullW.toFloat()
        viewport.scaleY = innerH.toFloat() / fullH.toFloat()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        bezelRect.set(0f, 0f, w, h)
        canvas.drawRoundRect(bezelRect, outerRadiusPx, outerRadiusPx, bezelPaint)
        val half = bezelStrokePaint.strokeWidth / 2f
        bezelRect.set(half, half, w - half, h - half)
        canvas.drawRoundRect(bezelRect, outerRadiusPx - half, outerRadiusPx - half, bezelStrokePaint)
    }

    private fun computeRowTopDp(st: LockWidgetsStore.State, rowHeightDp: Float): Float {
        if (st.placedUnderClock) {
            return SMALL_CLOCK_BLOCK_BOTTOM_DP + LockWidgetsGeometry.ROW_CLOCK_GAP_DP
        }
        val anchorBottom =
            when {
                st.nowBarAboveFingerprint -> NOW_BAR_ABOVE_FP_TOP_DP - LockWidgetsGeometry.ROW_NOWBAR_GAP_DP
                st.hasUdfps -> UDFPS_TOP_DP - LockWidgetsGeometry.ROW_SENSOR_GAP_DP
                else -> LOCK_ICON_TOP_DP - LockWidgetsGeometry.ROW_SENSOR_GAP_DP
            }
        return (anchorBottom - rowHeightDp).coerceAtLeast(SMALL_CLOCK_BLOCK_BOTTOM_DP)
    }

    private class LockScreenBackdropView(context: Context) : View(context) {

        private val density = resources.displayMetrics.density
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
            }
        private val textPaint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
            }
        private val wallMatrix = Matrix()
        private val mountainPath = Path()
        private val rect = RectF()
        private val accentColor = IconColors.accent(context)

        private var wallpaper: Bitmap? = null
        private var state: LockWidgetsStore.State? = null
        private var widgetsVisible = false
        private var widgetsTopDp = 0f
        private var widgetsHeightDp = 0f

        fun setState(next: LockWidgetsStore.State, visible: Boolean) {
            state = next
            widgetsVisible = visible
            if (!visible) {
                widgetsHeightDp = 0f
            }
            invalidate()
        }

        fun setWidgetsBoundsDp(topDp: Float, heightDp: Float) {
            if (widgetsTopDp != topDp || widgetsHeightDp != heightDp) {
                widgetsTopDp = topDp
                widgetsHeightDp = heightDp
                invalidate()
            }
        }

        fun loadWallpaper() {
            val app = context.applicationContext
            ThreadUtils.postOnBackgroundThread {
                val bmp = GlassPreviewView.wallpaper(app)
                ThreadUtils.postOnMainThread {
                    if (!isAttachedToWindow) return@postOnMainThread
                    wallpaper = bmp
                    placeWallpaper(width, height)
                    invalidate()
                }
            }
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            placeWallpaper(w, h)
        }

        private fun placeWallpaper(w: Int, h: Int) {
            wallMatrix.reset()
            val bmp = wallpaper ?: return
            if (w <= 0 || h <= 0) return
            val scale = maxOf(w.toFloat() / bmp.width, h.toFloat() / bmp.height)
            wallMatrix.setScale(scale, scale)
            wallMatrix.postTranslate((w - bmp.width * scale) / 2f, (h - bmp.height * scale) / 2f)
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            val d = density
            val st = state

            drawBackdrop(canvas, w, h, d)
            drawStatusBar(canvas, w, d)

            val smallClock = st?.placedUnderClock == true
            if (smallClock) {
                drawSmallClock(canvas, d)
                drawSampleNotification(canvas, w, d)
            } else {
                drawLargeClock(canvas, w, d)
            }

            drawDeviceEntry(canvas, w, d, st?.hasUdfps ?: true)
            drawBottomRow(canvas, w, d, st)
        }

        private fun drawBackdrop(canvas: Canvas, w: Float, h: Float, d: Float) {
            val bmp = wallpaper
            if (bmp != null) {
                canvas.drawBitmap(bmp, wallMatrix, null)
                fillPaint.shader = null
                fillPaint.color = 0x38000000
                canvas.drawRect(0f, 0f, w, h, fillPaint)
                return
            }

            fillPaint.shader =
                LinearGradient(
                    0f,
                    0f,
                    0f,
                    h,
                    intArrayOf(
                        0xFF140B28.toInt(),
                        0xFF38194C.toInt(),
                        0xFF7B2B5D.toInt(),
                        0xFFCC5863.toInt(),
                        0xFF281326.toInt(),
                    ),
                    floatArrayOf(0f, 0.34f, 0.56f, 0.76f, 1f),
                    Shader.TileMode.CLAMP,
                )
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            fillPaint.shader = null

            fillPaint.color = 0xE6FFE9D6.toInt()
            canvas.drawCircle(w * 0.84f, 108f * d, 16f * d, fillPaint)
            fillPaint.color = 0xFF231138.toInt()
            canvas.drawCircle(w * 0.84f + 7f * d, 104f * d, 14f * d, fillPaint)

            mountainPath.rewind()
            mountainPath.moveTo(0f, h * 0.72f)
            mountainPath.lineTo(w * 0.24f, h * 0.54f)
            mountainPath.lineTo(w * 0.62f, h * 0.30f)
            mountainPath.lineTo(w, h * 0.68f)
            mountainPath.lineTo(w, h)
            mountainPath.lineTo(0f, h)
            mountainPath.close()
            fillPaint.shader =
                LinearGradient(
                    w * 0.6f,
                    h * 0.30f,
                    w * 0.2f,
                    h,
                    0xFFD27589.toInt(),
                    0xFF22112B.toInt(),
                    Shader.TileMode.CLAMP,
                )
            canvas.drawPath(mountainPath, fillPaint)
            fillPaint.shader = null

            mountainPath.rewind()
            mountainPath.moveTo(w * 0.62f, h * 0.30f)
            mountainPath.lineTo(w, h * 0.68f)
            mountainPath.lineTo(w, h)
            mountainPath.lineTo(w * 0.56f, h)
            mountainPath.close()
            fillPaint.color = 0x9935183F.toInt()
            canvas.drawPath(mountainPath, fillPaint)

            fillPaint.color = 0xFF150B1A.toInt()
            canvas.drawRect(0f, h * 0.88f, w, h, fillPaint)
        }

        private fun drawStatusBar(canvas: Canvas, w: Float, d: Float) {
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, 650, false)
            textPaint.textSize = 13f * d
            textPaint.color = 0xEBFFFFFF.toInt()
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("Remix Mobile", 22f * d, 30f * d, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("5G  82%", w - 22f * d, 30f * d, textPaint)
            fillPaint.color = 0xFF0A0708.toInt()
            canvas.drawCircle(w / 2f, 24f * d, 9f * d, fillPaint)
        }

        private fun drawSmallClock(canvas: Canvas, d: Float) {
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, 750, false)
            textPaint.textSize = 68f * d
            textPaint.fontFeatureSettings = "tnum"
            textPaint.color = Color.WHITE
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("10:48", 28f * d, 140f * d, textPaint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, 550, false)
            textPaint.textSize = 16f * d
            textPaint.color = 0xE6FFFFFF.toInt()
            canvas.drawText("Sun, Dec 20  ·  18° Clear", 28f * d, 180f * d, textPaint)
        }

        private fun drawSampleNotification(canvas: Canvas, w: Float, d: Float) {
            val topDp =
                if (widgetsVisible && widgetsHeightDp > 0f) {
                    widgetsTopDp + widgetsHeightDp + 16f
                } else {
                    SMALL_CLOCK_BLOCK_BOTTOM_DP + 16f
                }
            if (topDp + 64f > UDFPS_TOP_DP - 16f) return
            rect.set(20f * d, topDp * d, w - 20f * d, (topDp + 64f) * d)
            fillPaint.color = 0x521E1619
            canvas.drawRoundRect(rect, 22f * d, 22f * d, fillPaint)
            strokePaint.color = 0x26FFFFFF
            strokePaint.strokeWidth = 1f * d
            canvas.drawRoundRect(rect, 22f * d, 22f * d, strokePaint)

            fillPaint.color = 0x33FFFFFF
            canvas.drawCircle(50f * d, (topDp + 32f) * d, 16f * d, fillPaint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, 650, false)
            textPaint.textSize = 14f * d
            textPaint.color = Color.WHITE
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText("Messages  ·  2m", 78f * d, (topDp + 27f) * d, textPaint)
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, 450, false)
            textPaint.textSize = 13f * d
            textPaint.color = 0xCCFFFFFF.toInt()
            canvas.drawText("Coffee at 11?", 78f * d, (topDp + 46f) * d, textPaint)
        }

        private fun drawLargeClock(canvas: Canvas, w: Float, d: Float) {
            val bandBottomDp =
                if (widgetsVisible && widgetsHeightDp > 0f) {
                    widgetsTopDp - 16f
                } else {
                    UDFPS_TOP_DP - 16f
                }
            val centerY = ((134f + bandBottomDp) / 2f).coerceIn(210f, 310f)
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, 800, false)
            textPaint.textSize = 96f * d
            textPaint.fontFeatureSettings = "tnum"
            textPaint.textAlign = Paint.Align.CENTER
            val leftW = textPaint.measureText("10")
            val colonW = textPaint.measureText(":")
            val rightW = textPaint.measureText("48")
            val totalW = leftW + colonW + rightW
            val startX = (w - totalW) / 2f
            val baseline = centerY * d
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.color = Color.WHITE
            canvas.drawText("10", startX, baseline, textPaint)
            textPaint.color = accentColor
            canvas.drawText(":", startX + leftW, baseline, textPaint)
            textPaint.color = Color.WHITE
            canvas.drawText("48", startX + leftW + colonW, baseline, textPaint)

            textPaint.typeface = Typeface.create(Typeface.DEFAULT, 550, false)
            textPaint.textSize = 16f * d
            textPaint.color = 0xEBFFFFFF.toInt()
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("Sun, Dec 20  ·  18° Clear", w / 2f, baseline + 30f * d, textPaint)
        }

        private fun drawDeviceEntry(canvas: Canvas, w: Float, d: Float, hasUdfps: Boolean) {
            val cx = w / 2f
            val cy = if (hasUdfps) 585f * d else 672f * d
            val r = 27.5f * d
            fillPaint.color = 0x55181214
            canvas.drawCircle(cx, cy, r, fillPaint)
            strokePaint.color = 0x4DFFFFFF
            strokePaint.strokeWidth = 1.5f * d
            canvas.drawCircle(cx, cy, r, strokePaint)
            if (hasUdfps) {
                LockWidgetIcons.draw(canvas, "finger", cx, cy, 28f * d, 0xE6FFFFFF.toInt())
            } else {
                strokePaint.color = 0xE6FFFFFF.toInt()
                strokePaint.strokeWidth = 2.2f * d
                rect.set(cx - 8f * d, cy - 1f * d, cx + 8f * d, cy + 11f * d)
                canvas.drawRoundRect(rect, 3f * d, 3f * d, strokePaint)
                rect.set(cx - 5f * d, cy - 10f * d, cx + 5f * d, cy)
                canvas.drawArc(rect, 180f, 180f, false, strokePaint)
            }
        }

        private fun drawBottomRow(canvas: Canvas, w: Float, d: Float, st: LockWidgetsStore.State?) {
            val shortcutCy = 736f * d
            val shortcutR = 24f * d
            fillPaint.color = 0x66161114
            canvas.drawCircle(40f * d, shortcutCy, shortcutR, fillPaint)
            canvas.drawCircle(w - 40f * d, shortcutCy, shortcutR, fillPaint)
            strokePaint.color = 0x33FFFFFF
            strokePaint.strokeWidth = 1.2f * d
            canvas.drawCircle(40f * d, shortcutCy, shortcutR, strokePaint)
            canvas.drawCircle(w - 40f * d, shortcutCy, shortcutR, strokePaint)

            if (st?.nowBarEnabled != false) {
                val barTop = if (st?.nowBarAboveFingerprint == true) NOW_BAR_ABOVE_FP_TOP_DP else 704f
                val barH = 64f
                rect.set(76f * d, barTop * d, w - 76f * d, (barTop + barH) * d)
                fillPaint.color = 0xCC181114.toInt()
                canvas.drawRoundRect(rect, 32f * d, 32f * d, fillPaint)
                strokePaint.color = 0x38FFFFFF
                strokePaint.strokeWidth = 1.2f * d
                canvas.drawRoundRect(rect, 32f * d, 32f * d, strokePaint)

                fillPaint.color = accentColor
                canvas.drawCircle(106f * d, (barTop + 32f) * d, 19f * d, fillPaint)
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, 700, false)
                textPaint.textSize = 13f * d
                textPaint.color = Color.WHITE
                textPaint.textAlign = Paint.Align.LEFT
                canvas.drawText("Afterglow", 134f * d, (barTop + 29f) * d, textPaint)
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, 500, false)
                textPaint.textSize = 11f * d
                textPaint.color = 0xB8FFFFFF.toInt()
                canvas.drawText("Remix Radio", 134f * d, (barTop + 45f) * d, textPaint)

                fillPaint.color = Color.WHITE
                canvas.drawCircle(w - 102f * d, (barTop + 32f) * d, 16f * d, fillPaint)
                LockWidgetIcons.draw(
                    canvas,
                    "pause",
                    w - 102f * d,
                    (barTop + 32f) * d,
                    15f * d,
                    0xFF181114.toInt(),
                )
            }

            fillPaint.color = 0x99F0DEE0.toInt()
            rect.set(w / 2f - 54f * d, 778f * d, w / 2f + 54f * d, 782f * d)
            canvas.drawRoundRect(rect, 2f * d, 2f * d, fillPaint)
        }
    }

    companion object {
        private const val LOGICAL_W_DP = 363.4f
        private const val LOGICAL_H_DP = 792f
        private const val SMALL_CLOCK_BLOCK_BOTTOM_DP = 196f
        private const val UDFPS_TOP_DP = 557.4f
        private const val LOCK_ICON_TOP_DP = 644f
        private const val NOW_BAR_ABOVE_FP_TOP_DP = 477.4f
    }
}
