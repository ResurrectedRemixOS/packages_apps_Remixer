/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.lockwidgets

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Bundle
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import com.android.systemui.rr.lockwidgets.render.LockBoardItem
import com.android.systemui.rr.lockwidgets.render.LockWidgetBoard
import com.android.systemui.rr.lockwidgets.render.LockWidgetIcons
import com.android.systemui.rr.lockwidgets.render.LockWidgetShapes
import com.android.systemui.rr.lockwidgets.render.LockWidgetSpec
import com.android.systemui.rr.lockwidgets.render.LockWidgetStyleConfig
import com.android.systemui.rr.lockwidgets.render.LockWidgetTileView
import com.android.systemui.rr.lockwidgets.render.LockWidgetsGeometry
import com.android.systemui.rr.lockwidgets.render.LockWidgetsRowView
import com.android.systemui.rr.lockwidgets.render.TileInteractionListener
import kotlin.math.abs
import kotlin.math.hypot

class LockWidgetsBoardView
@JvmOverloads
constructor(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {

    internal var onSelect: ((Int) -> Unit)? = null
    internal var onChange: ((List<LockBoardItem>, Int) -> Unit)? = null
    internal var onPreview: ((LockBoardItem) -> Unit)? = null
    internal var specOf: (LockBoardItem) -> LockWidgetSpec = { LockWidgetSpec(0, it.id) }
    internal var isDimmed: (String) -> Boolean = { false }
    internal var emptyText = ""
    internal var moveBackText = ""
    internal var moveOnText = ""

    private enum class Mode {
        IDLE,
        PRESSED,
        DRAG,
        RESIZE,
    }

    private val density = resources.displayMetrics.density
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val row = LockWidgetsRowView(context)
    private var items = emptyList<LockBoardItem>()
    private var style = LockWidgetStyleConfig()
    private var selected = -1

    private var mode = Mode.IDLE
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var grabX = 0f
    private var grabY = 0f
    private var pressed = -1
    private var movedAt = 0L
    private var movedX = 0f
    private var movedY = 0f
    private val start = RectF()
    private var changed = false

    private val ring = RectF()
    private val ringFrom = RectF()
    private val ringTo = RectF()
    private var ringSize = LockWidgetBoard.PILL
    private var ringSizeFrom = LockWidgetBoard.PILL
    private var ringTime = 1f
    private var ringMove: ValueAnimator? = null
    private var lift = 0f
    private var lifting: ValueAnimator? = null

    private val ringPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = RING_DP * density
            color = 0xFFFFFFFF.toInt()
        }
    private val handlePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            setShadowLayer(4f * density, 0f, 1.5f * density, 0x66000000)
        }
    private val shadowPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF241021.toInt()
            setShadowLayer(14f * density, 0f, 6f * density, 0x80000000.toInt())
        }
    private val textPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCFFFFFF.toInt()
            textSize = 14f * resources.displayMetrics.scaledDensity
            textAlign = Paint.Align.CENTER
        }
    private val path = Path()
    private val rect = RectF()
    private val hold = Runnable { if (mode == Mode.PRESSED) startDrag() }

    private val tileDelegate =
        object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(
                host: View,
                info: AccessibilityNodeInfo,
            ) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                val index = (host as? LockWidgetTileView)?.spec?.slotIndex ?: return
                info.isSelected = index == selected
                if (index > 0) info.addAction(moveAction(ACTION_BACK, moveBackText))
                if (index < items.lastIndex) info.addAction(moveAction(ACTION_ON, moveOnText))
            }

            override fun performAccessibilityAction(
                host: View,
                action: Int,
                args: Bundle?,
            ): Boolean {
                val index = (host as? LockWidgetTileView)?.spec?.slotIndex
                val step =
                    when (action) {
                        ACTION_BACK -> -1
                        ACTION_ON -> 1
                        else -> 0
                    }
                if (index == null || step == 0 || index + step !in items.indices) {
                    return super.performAccessibilityAction(host, action, args)
                }
                val next = moved(index, index + step)
                if (!LockWidgetBoard.fits(next)) return false
                items = next
                selected = index + step
                render()
                onChange?.invoke(items, selected)
                return true
            }
        }

    init {
        setWillNotDraw(false)
        clipChildren = false
        clipToPadding = false
        val pad = (PADDING_DP * density).toInt()
        setPadding(pad, pad, pad, pad)
        row.animateMoves = true
        row.setTileInteractionListener(
            object : TileInteractionListener {
                override fun onTileClick(spec: LockWidgetSpec, part: Int, view: View) {
                    onSelect?.invoke(spec.slotIndex)
                }
            }
        )
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    private val isRtl: Boolean
        get() = layoutDirection == LAYOUT_DIRECTION_RTL

    private fun moveAction(id: Int, label: String) =
        AccessibilityNodeInfo.AccessibilityAction(id, label)

    internal fun bind(next: List<LockBoardItem>, pick: Int, nextStyle: LockWidgetStyleConfig) {
        if (mode == Mode.DRAG || mode == Mode.RESIZE) return
        items = next
        selected = pick
        style = nextStyle
        render()
    }

    private fun render() {
        row.update(
            items.mapIndexed { index, item ->
                specOf(item).copy(slotIndex = index, key = item.id, page = 0, size = item.size)
            },
            style,
        )
        for (item in items) {
            val tile = row.tile(item.id) ?: continue
            if (tile.accessibilityDelegate !== tileDelegate) {
                tile.accessibilityDelegate = tileDelegate
            }
        }
        dim()
        requestLayout()
        invalidate()
    }

    private fun dim() {
        for ((index, item) in items.withIndex()) {
            row.tile(item.id)?.transitionAlpha =
                when {
                    mode == Mode.DRAG && index == selected -> 0.28f
                    isDimmed(item.id) -> 0.42f
                    else -> 1f
                }
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        if (items.isEmpty()) {
            val pill = LockWidgetsGeometry.pillHeightDp(style.size)
            setMeasuredDimension(measuredWidth, ((pill + 2f * PADDING_DP) * density).toInt())
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (mode != Mode.RESIZE) aimRing()
    }

    private fun slot(index: Int, out: RectF): Boolean {
        val tile = items.getOrNull(index)?.let { row.tile(it.id) } ?: return false
        out.set(
            tile.left.toFloat(),
            tile.top.toFloat(),
            tile.right.toFloat(),
            tile.bottom.toFloat(),
        )
        out.offset(row.left.toFloat(), row.top.toFloat())
        return true
    }

    private fun aimRing() {
        val size = items.getOrNull(selected)?.size
        if (size == null || !slot(selected, rect)) {
            ringMove?.cancel()
            ring.setEmpty()
            ringTo.setEmpty()
            invalidate()
            return
        }
        if (ringTo == rect && ringSize == size && (ringMove != null || ring == rect)) return
        ringMove?.cancel()
        ringFrom.set(ring)
        ringSizeFrom = ringSize
        ringTo.set(rect)
        ringSize = size
        if (ring.isEmpty || !isShown || !ValueAnimator.areAnimatorsEnabled()) {
            ring.set(ringTo)
            ringTime = 1f
            invalidate()
            return
        }
        ringMove =
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = MOVE_MS
                interpolator = MOVE
                addUpdateListener {
                    ringTime = it.animatedValue as Float
                    ring.set(
                        lerp(ringFrom.left, ringTo.left, ringTime),
                        lerp(ringFrom.top, ringTo.top, ringTime),
                        lerp(ringFrom.right, ringTo.right, ringTime),
                        lerp(ringFrom.bottom, ringTo.bottom, ringTime),
                    )
                    if (ringTime >= 1f) ringMove = null
                    invalidate()
                }
                start()
            }
    }

    private fun lerp(from: Float, to: Float, at: Float): Float = from + (to - from) * at

    private fun radius(size: Int, box: RectF): Float =
        LockWidgetShapes.radiusDp(
            style.shape,
            size,
            box.width() / density,
            box.height() / density,
        ) * density

    private fun ringRadius(): Float =
        if (ringTime >= 1f) radius(ringSize, ring)
        else lerp(radius(ringSizeFrom, ring), radius(ringSize, ring), ringTime)

    private fun ringCut(): Float {
        if (style.shape != LockWidgetsGeometry.SHAPE_CUT) return 0f
        val to = LockWidgetShapes.cutDp(ringSize)
        return lerp(LockWidgetShapes.cutDp(ringSizeFrom), to, ringTime) * density
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (items.isEmpty()) {
            val middle = height / 2f - (textPaint.ascent() + textPaint.descent()) / 2f
            canvas.drawText(emptyText, width / 2f, middle, textPaint)
            return
        }
        if (ring.isEmpty) return
        val out = (RING_GAP_DP + RING_DP / 2f) * density
        val cut = ringCut()
        if (cut > 0f) {
            LockWidgetShapes.cutPath(
                path,
                ring.left,
                ring.top,
                ring.right,
                ring.bottom,
                cut,
                -out,
            )
            canvas.drawPath(path, ringPaint)
        } else {
            val r = ringRadius() + out
            canvas.drawRoundRect(
                ring.left - out,
                ring.top - out,
                ring.right + out,
                ring.bottom + out,
                r,
                r,
                ringPaint,
            )
        }
        if (mode == Mode.DRAG) {
            drawFloating(canvas)
        } else if (canResize()) {
            val x = handleX()
            val y = handleY()
            canvas.drawCircle(x, y, HANDLE_DP / 2f * density, handlePaint)
            LockWidgetIcons.draw(canvas, "resize", x, y, 14f * density, 0xFF241021.toInt(), 2.2f)
        }
    }

    private fun drawFloating(canvas: Canvas) {
        val tile = items.getOrNull(selected)?.let { row.tile(it.id) } ?: return
        val scale = 1f + 0.05f * lift
        val x = lastX - grabX
        val y = lastY - grabY
        val save = canvas.save()
        canvas.translate(
            x.coerceIn(0f, (width - tile.width).coerceAtLeast(0).toFloat()),
            y.coerceIn(0f, (height - tile.height).coerceAtLeast(0).toFloat()),
        )
        canvas.scale(scale, scale, tile.width / 2f, tile.height / 2f)
        val w = tile.width.toFloat()
        val h = tile.height.toFloat()
        rect.set(0f, 0f, w, h)
        val size = items[selected].size
        val cut =
            if (style.shape == LockWidgetsGeometry.SHAPE_CUT) {
                LockWidgetShapes.cutDp(size) * density
            } else {
                0f
            }
        LockWidgetShapes.draw(canvas, w, h, radius(size, rect), cut, 0f, shadowPaint, path)
        tile.draw(canvas)
        canvas.restoreToCount(save)
    }

    private fun canResize(): Boolean {
        val item = items.getOrNull(selected) ?: return false
        return isEnabled && LockWidgetBoard.sizesFor(item.id).size > 1
    }

    private fun handleInset(): Float {
        val corner =
            when {
                style.shape != LockWidgetsGeometry.SHAPE_CUT -> ringRadius() * 0.293f
                isRtl -> 0f
                else -> ringCut() / 2f
            }
        return corner - 2f * density
    }

    private fun handleX(): Float =
        if (isRtl) ring.left + handleInset() else ring.right - handleInset()

    private fun handleY(): Float = ring.bottom - handleInset()

    private fun onHandle(x: Float, y: Float): Boolean {
        if (!canResize() || ring.isEmpty) return false
        val away = hypot(x - handleX(), y - handleY())
        return away <= HANDLE_TOUCH_DP * density &&
            away < hypot(x - ring.centerX(), y - ring.centerY())
    }

    private fun tileAt(x: Float, y: Float): Int {
        for (index in items.indices) {
            if (slot(index, rect) && rect.contains(x, y)) return index
        }
        return -1
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = true

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return false
        val x = event.x
        val y = event.y
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = x
                downY = y
                lastX = x
                lastY = y
                if (onHandle(x, y)) {
                    startResize()
                    return true
                }
                pressed = tileAt(x, y)
                if (pressed < 0) return false
                mode = Mode.PRESSED
                postDelayed(hold, HOLD_MS)
            }
            MotionEvent.ACTION_MOVE -> {
                lastX = x
                lastY = y
                when (mode) {
                    Mode.PRESSED -> {
                        val dx = abs(x - downX)
                        val dy = abs(y - downY)
                        if (dx > slop && dx > dy) startDrag()
                        else if (dy > slop) removeCallbacks(hold)
                    }
                    Mode.DRAG -> dragTo(event.eventTime)
                    Mode.RESIZE -> resizeTo()
                    Mode.IDLE -> {}
                }
            }
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> finish(event.actionMasked)
        }
        return true
    }

    private fun startDrag() {
        removeCallbacks(hold)
        if (pressed !in items.indices || !slot(pressed, rect)) return
        mode = Mode.DRAG
        changed = false
        selected = pressed
        grabX = downX - rect.left
        grabY = downY - rect.top
        movedAt = 0L
        parent?.requestDisallowInterceptTouchEvent(true)
        performHapticFeedback(HapticFeedbackConstants.GESTURE_START)
        dim()
        aimRing()
        onPreview?.invoke(items[selected])
        lifting?.cancel()
        lifting =
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 140L
                addUpdateListener {
                    lift = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        invalidate()
    }

    private fun dragTo(now: Long) {
        invalidate()
        if (now - movedAt < REORDER_MS) return
        if (movedAt != 0L && hypot(lastX - movedX, lastY - movedY) < 16f * density) return
        val target = dropTarget()
        if (target < 0 || target == selected) return
        val next = moved(selected, target)
        if (!LockWidgetBoard.fits(next)) return
        movedAt = now
        movedX = lastX
        movedY = lastY
        items = next
        selected = target
        changed = true
        performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK)
        render()
    }

    private fun dropTarget(): Int {
        val over = tileAt(lastX, lastY)
        if (over >= 0 || items.isEmpty()) return over
        if (!slot(items.lastIndex, rect)) return -1
        val past = if (isRtl) lastX < rect.left else lastX > rect.right
        return if (lastY > rect.bottom || (past && lastY > rect.top)) items.lastIndex else -1
    }

    private fun moved(from: Int, to: Int): List<LockBoardItem> =
        items.toMutableList().apply { add(to, removeAt(from)) }

    private fun startResize() {
        mode = Mode.RESIZE
        changed = false
        ringMove?.cancel()
        ringMove = null
        ringTime = 1f
        ringSizeFrom = ringSize
        slot(selected, start)
        parent?.requestDisallowInterceptTouchEvent(true)
        performHapticFeedback(HapticFeedbackConstants.GESTURE_START)
        invalidate()
    }

    private fun resizeTo() {
        val item = items.getOrNull(selected) ?: return
        val across = if (isRtl) downX - lastX else lastX - downX
        val least = LockWidgetsGeometry.circleBaseDiameterDp(style.size) * density
        val most = (width - paddingLeft - paddingRight).toFloat()
        val tall = sizeOf(LockWidgetBoard.CARD, false)
        val w = (start.width() + across).coerceIn(least, most)
        val h = (start.height() + lastY - downY).coerceIn(least, tall)
        val size =
            LockWidgetBoard.sizesFor(item.id).minBy {
                val dw = (w - sizeOf(it, true)) / most
                val dh = (h - sizeOf(it, false)) / tall
                dw * dw + dh * dh * 0.5f
            }
        if (size != item.size) {
            val next = items.toMutableList().also { it[selected] = item.copy(size = size) }
            if (LockWidgetBoard.fits(next)) {
                items = next
                changed = true
                ringSize = size
                ringSizeFrom = size
                onPreview?.invoke(next[selected])
                performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK)
                render()
            }
        }
        if (slot(selected, rect)) {
            if (isRtl) ring.set(rect.right - w, rect.top, rect.right, rect.top + h)
            else ring.set(rect.left, rect.top, rect.left + w, rect.top + h)
        }
        invalidate()
    }

    private fun sizeOf(size: Int, across: Boolean): Float {
        val whole = (width - paddingLeft - paddingRight).toFloat()
        val gap = LockWidgetsGeometry.PILL_GAP_DP * density
        val pill = LockWidgetsGeometry.pillHeightDp(style.size) * density
        val circle = LockWidgetsGeometry.circleBaseDiameterDp(style.size) * density
        return when (size) {
            LockWidgetBoard.CIRCLE -> circle
            LockWidgetBoard.WIDE -> if (across) whole else pill
            LockWidgetBoard.CARD -> if (across) (whole - gap) / 2f else 2f * pill + gap
            else -> if (across) (whole - gap) / 2f else pill
        }
    }

    private fun finish(action: Int) {
        removeCallbacks(hold)
        val was = mode
        mode = Mode.IDLE
        when (was) {
            Mode.PRESSED -> if (action == MotionEvent.ACTION_UP) tap()
            Mode.DRAG -> {
                lifting?.cancel()
                lift = 0f
                dim()
                flyHome()
                settled()
            }
            Mode.RESIZE -> {
                aimRing()
                settled()
            }
            Mode.IDLE -> {}
        }
        invalidate()
    }

    private fun tap() {
        if (pressed !in items.indices) return
        performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK)
        onSelect?.invoke(pressed)
    }

    private fun flyHome() {
        val tile = items.getOrNull(selected)?.let { row.tile(it.id) } ?: return
        if (!ValueAnimator.areAnimatorsEnabled()) return
        val x = (lastX - grabX).coerceIn(0f, (width - tile.width).coerceAtLeast(0).toFloat())
        val y = (lastY - grabY).coerceIn(0f, (height - tile.height).coerceAtLeast(0).toFloat())
        tile.animate().cancel()
        tile.translationX = x - row.left - tile.left
        tile.translationY = y - row.top - tile.top
        tile
            .animate()
            .translationX(0f)
            .translationY(0f)
            .setDuration(MOVE_MS)
            .setInterpolator(MOVE)
            .start()
    }

    private fun settled() {
        if (changed) onChange?.invoke(items, selected) else onSelect?.invoke(selected)
        changed = false
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(hold)
        ringMove?.end()
        lifting?.end()
        lift = 0f
        mode = Mode.IDLE
        super.onDetachedFromWindow()
    }

    private companion object {
        const val PADDING_DP = 12f
        const val RING_DP = 2.5f
        const val RING_GAP_DP = 3f
        const val HANDLE_DP = 22f
        const val HANDLE_TOUCH_DP = 24f
        const val HOLD_MS = 180L
        const val REORDER_MS = 260L
        const val MOVE_MS = 260L
        const val ACTION_BACK = 0x72000001
        const val ACTION_ON = 0x72000002
        val MOVE = PathInterpolator(0.3f, 0.7f, 0.2f, 1f)
    }
}
