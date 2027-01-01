/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.lockwidgets

import android.content.Context
import android.os.UserHandle
import android.provider.Settings
import com.android.internal.util.catalyxx.GlassSettings
import com.android.settings.R
import com.android.systemui.rr.lockwidgets.render.LockBoardItem
import com.android.systemui.rr.lockwidgets.render.LockWidgetBoard
import com.android.systemui.rr.lockwidgets.render.LockWidgetStyleConfig
import com.android.systemui.rr.lockwidgets.render.LockWidgetsGeometry
import com.resurrection.settings.QuickLaunchActivity

internal object LockWidgetsStore {

    const val KEY_ENABLED = "lockscreen_widgets_enabled"
    const val KEY_BOARD = "lockscreen_widgets_board"
    const val KEY_PAGES = "lockscreen_widgets_pages"
    const val KEY_SHAPE = "lockscreen_widgets_shape"
    const val KEY_SMART = "lockscreen_widgets_smart"
    const val KEY_WORLD = "lockscreen_widgets_world"
    const val KEY_COUNT_DATE = "lockscreen_widgets_count_date"
    const val KEY_COUNT_LABEL = "lockscreen_widgets_count_label"
    const val KEY_STEP_GOAL = "lockscreen_widgets_step_goal"
    const val KEY_POSITION = "lockscreen_widgets_position"
    const val KEY_TINT = "lockscreen_widgets_tint"
    const val KEY_TRANSPARENCY = "lockscreen_widgets_transparency"
    const val KEY_SIZE = "lockscreen_widgets_size"
    const val KEY_HIDE_AOD = "lockscreen_widgets_hide_aod"
    const val KEY_SECURE = "lockscreen_widgets_secure"
    const val KEY_HAPTICS = "lockscreen_widgets_haptics"

    private const val KEY_MAIN = "lockscreen_widgets"
    private const val KEY_EXTRAS = "lockscreen_widgets_extras"
    private const val KEY_LAYOUT = "lockscreen_widgets_layout"
    private const val KEY_NOW_BAR = "now_bar"
    private const val KEY_NOW_BAR_MUSIC = "now_bar_music"
    private const val KEY_NOW_BAR_ABOVE_FP = "now_bar_above_fingerprint"

    const val DEFAULT_TRANSPARENCY = 60
    const val DEFAULT_WORLD = "Asia/Tokyo"
    const val DEFAULT_STEP_GOAL = 10_000

    const val MIN_OPACITY = 20
    const val MAX_OPACITY = 100
    const val OPACITY_STEP = 5

    private val INT_DEFAULTS =
        mapOf(
            KEY_ENABLED to 0,
            KEY_PAGES to 1,
            KEY_SHAPE to LockWidgetsGeometry.SHAPE_PILL,
            KEY_SMART to 1,
            KEY_STEP_GOAL to DEFAULT_STEP_GOAL,
            KEY_POSITION to LockWidgetsGeometry.POSITION_UNDER_CLOCK,
            KEY_TINT to LockWidgetsGeometry.TINT_MONET,
            KEY_TRANSPARENCY to DEFAULT_TRANSPARENCY,
            KEY_SIZE to LockWidgetsGeometry.SIZE_M,
            KEY_HIDE_AOD to 0,
            KEY_SECURE to 0,
            KEY_HAPTICS to 1,
        )
    private val TEXT_KEYS = listOf(KEY_WORLD, KEY_COUNT_DATE, KEY_COUNT_LABEL)

    val OBSERVED_KEYS =
        INT_DEFAULTS.keys +
            TEXT_KEYS +
            listOf(
                KEY_BOARD,
                KEY_MAIN,
                KEY_EXTRAS,
                KEY_LAYOUT,
                GlassSettings.MATERIAL,
                KEY_NOW_BAR,
                KEY_NOW_BAR_MUSIC,
                KEY_NOW_BAR_ABOVE_FP,
            )

    private var udfps = false

    data class State(
        val enabled: Boolean,
        val pages: List<List<LockBoardItem>>,
        val twoPages: Boolean,
        val shape: Int,
        val smart: Boolean,
        val world: String,
        val countDate: String?,
        val countLabel: String?,
        val stepGoal: Int,
        val position: Int,
        val tint: Int,
        val opacity: Int,
        val size: Int,
        val infoOnAod: Boolean,
        val secure: Boolean,
        val haptics: Boolean,
        val material: Int,
        val nowBarEnabled: Boolean,
        val nowBarShowsMusic: Boolean,
        val nowBarAboveFingerprint: Boolean,
        val hasUdfps: Boolean,
    ) {
        val placedUnderClock: Boolean
            get() = position == LockWidgetsGeometry.POSITION_UNDER_CLOCK

        val shownPages: List<List<LockBoardItem>>
            get() =
                (if (twoPages) pages else pages.take(1))
                    .map { page -> page.filterNot { isHidden(it.id) } }
                    .filter { it.isNotEmpty() }

        val smallClock: Boolean
            get() =
                placedUnderClock ||
                    shownPages.any {
                        LockWidgetBoard.pack(it).rows.size >= LockWidgetBoard.MAX_ROWS
                    }

        fun page(index: Int): List<LockBoardItem> = pages.getOrElse(index) { emptyList() }

        fun isHidden(id: String): Boolean = id == "media" && nowBarShowsMusic

        fun style() =
            LockWidgetStyleConfig(
                size = size,
                shape = shape,
                tint = tint,
                opacity = opacity,
                material = material,
                previewGlassFallback = true,
            )
    }

    fun read(context: Context): State {
        fun int(key: String, default: Int = INT_DEFAULTS[key] ?: 0) =
            Settings.System.getIntForUser(
                context.contentResolver,
                key,
                default,
                UserHandle.USER_CURRENT,
            )
        fun flag(key: String) = int(key) != 0
        fun string(key: String) =
            Settings.System.getStringForUser(
                context.contentResolver,
                key,
                UserHandle.USER_CURRENT,
            )
        val board =
            string(KEY_BOARD)
                ?: LockWidgetBoard.fromSlots(
                    string(KEY_MAIN),
                    string(KEY_EXTRAS),
                    int(KEY_LAYOUT, LockWidgetsGeometry.LAYOUT_PILLS_CIRCLES),
                )
        val nowBar = int(KEY_NOW_BAR, 1) != 0
        if (!udfps) udfps = QuickLaunchActivity.isSupported(context)
        return State(
            enabled = flag(KEY_ENABLED),
            pages = LockWidgetBoard.parse(board),
            twoPages = flag(KEY_PAGES),
            shape =
                int(KEY_SHAPE)
                    .coerceIn(LockWidgetsGeometry.SHAPE_PILL, LockWidgetsGeometry.SHAPE_CUT),
            smart = flag(KEY_SMART),
            world = string(KEY_WORLD)?.takeIf { it.isNotBlank() } ?: DEFAULT_WORLD,
            countDate = string(KEY_COUNT_DATE)?.takeIf { it.isNotBlank() },
            countLabel = string(KEY_COUNT_LABEL)?.takeIf { it.isNotBlank() },
            stepGoal = int(KEY_STEP_GOAL).coerceAtLeast(1),
            position =
                int(KEY_POSITION)
                    .coerceIn(
                        LockWidgetsGeometry.POSITION_UNDER_CLOCK,
                        LockWidgetsGeometry.POSITION_ABOVE_FINGERPRINT,
                    ),
            tint =
                int(KEY_TINT)
                    .coerceIn(LockWidgetsGeometry.TINT_MONET, LockWidgetsGeometry.TINT_NEUTRAL),
            opacity = snapOpacity(int(KEY_TRANSPARENCY)),
            size =
                int(KEY_SIZE).coerceIn(LockWidgetsGeometry.SIZE_S, LockWidgetsGeometry.SIZE_L),
            infoOnAod = !flag(KEY_HIDE_AOD),
            secure = flag(KEY_SECURE),
            haptics = flag(KEY_HAPTICS),
            material =
                int(GlassSettings.MATERIAL, GlassSettings.DEFAULT_MATERIAL)
                    .coerceIn(GlassSettings.MATERIAL_SOLID, GlassSettings.MATERIAL_LIQUID),
            nowBarEnabled = nowBar,
            nowBarShowsMusic = nowBar && int(KEY_NOW_BAR_MUSIC, 1) != 0,
            nowBarAboveFingerprint = nowBar && udfps && int(KEY_NOW_BAR_ABOVE_FP, 0) != 0,
            hasUdfps = udfps,
        )
    }

    fun putInt(context: Context, key: String, value: Int) {
        Settings.System.putIntForUser(
            context.contentResolver,
            key,
            value,
            UserHandle.USER_CURRENT,
        )
    }

    fun putString(context: Context, key: String, value: String?) {
        Settings.System.putStringForUser(
            context.contentResolver,
            key,
            value,
            UserHandle.USER_CURRENT,
        )
    }

    fun putPage(context: Context, state: State, page: Int, items: List<LockBoardItem>) {
        val pages = MutableList(LockWidgetBoard.MAX_PAGES) { state.page(it) }
        pages[page] = items
        putString(context, KEY_BOARD, LockWidgetBoard.format(pages))
    }

    fun resetAll(context: Context) {
        for ((key, value) in INT_DEFAULTS) putInt(context, key, value)
        for (key in TEXT_KEYS) putString(context, key, null)
        putString(context, KEY_BOARD, LockWidgetBoard.DEFAULT)
    }

    fun snapOpacity(raw: Int): Int {
        val clamped = raw.coerceIn(MIN_OPACITY, MAX_OPACITY)
        val steps = ((clamped - MIN_OPACITY) + OPACITY_STEP / 2) / OPACITY_STEP
        return (MIN_OPACITY + steps * OPACITY_STEP).coerceIn(MIN_OPACITY, MAX_OPACITY)
    }

    fun materialName(context: Context, material: Int): String =
        context.getString(
            when (material) {
                GlassSettings.MATERIAL_SOLID -> R.string.lockscreen_widgets_material_solid
                GlassSettings.MATERIAL_LIQUID -> R.string.lockscreen_widgets_material_liquid
                else -> R.string.lockscreen_widgets_material_frosted
            }
        )
}
