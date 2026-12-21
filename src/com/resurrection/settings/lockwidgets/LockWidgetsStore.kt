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
import com.android.systemui.rr.lockwidgets.render.LockWidgetIcons
import com.android.systemui.rr.lockwidgets.render.LockWidgetSpec
import com.android.systemui.rr.lockwidgets.render.LockWidgetsGeometry
import com.resurrection.settings.QuickLaunchActivity

internal object LockWidgetsStore {

    const val KEY_ENABLED = "lockscreen_widgets_enabled"
    const val KEY_MAIN = "lockscreen_widgets"
    const val KEY_EXTRAS = "lockscreen_widgets_extras"
    const val KEY_LAYOUT = "lockscreen_widgets_layout"
    const val KEY_POSITION = "lockscreen_widgets_position"
    const val KEY_TINT = "lockscreen_widgets_tint"
    const val KEY_TRANSPARENCY = "lockscreen_widgets_transparency"
    const val KEY_SIZE = "lockscreen_widgets_size"
    const val KEY_HIDE_AOD = "lockscreen_widgets_hide_aod"
    const val KEY_SECURE = "lockscreen_widgets_secure"
    const val KEY_HAPTICS = "lockscreen_widgets_haptics"

    const val KEY_NOW_BAR = "now_bar"
    const val KEY_NOW_BAR_MUSIC = "now_bar_music"
    const val KEY_NOW_BAR_ABOVE_FP = "now_bar_above_fingerprint"

    const val DEFAULT_ENABLED = 0
    const val DEFAULT_MAIN = "wifi,bt"
    const val DEFAULT_EXTRAS = "torch,data,ringer,hotspot"
    const val DEFAULT_LAYOUT = LockWidgetsGeometry.LAYOUT_PILLS_CIRCLES
    const val DEFAULT_POSITION = LockWidgetsGeometry.POSITION_UNDER_CLOCK
    const val DEFAULT_TINT = LockWidgetsGeometry.TINT_MONET
    const val DEFAULT_TRANSPARENCY = 60
    const val DEFAULT_SIZE = LockWidgetsGeometry.SIZE_M
    const val DEFAULT_HIDE_AOD = 1
    const val DEFAULT_SECURE = 0
    const val DEFAULT_HAPTICS = 1

    const val MIN_OPACITY = 20
    const val MAX_OPACITY = 100
    const val OPACITY_STEP = 5

    val OBSERVED_KEYS =
        arrayOf(
            KEY_ENABLED,
            KEY_MAIN,
            KEY_EXTRAS,
            KEY_LAYOUT,
            KEY_POSITION,
            KEY_TINT,
            KEY_TRANSPARENCY,
            KEY_SIZE,
            KEY_HIDE_AOD,
            KEY_SECURE,
            KEY_HAPTICS,
            GlassSettings.MATERIAL,
            KEY_NOW_BAR,
            KEY_NOW_BAR_MUSIC,
            KEY_NOW_BAR_ABOVE_FP,
        )

    data class WidgetEntry(
        val id: String,
        val labelRes: Int,
        val iconKey: String,
    )

    val TOGGLES =
        listOf(
            WidgetEntry("torch", R.string.lockscreen_widgets_widget_torch, "torch"),
            WidgetEntry("wifi", R.string.lockscreen_widgets_widget_wifi, "wifi"),
            WidgetEntry("data", R.string.lockscreen_widgets_widget_data, "data"),
            WidgetEntry("bt", R.string.lockscreen_widgets_widget_bt, "bt"),
            WidgetEntry("ringer", R.string.lockscreen_widgets_widget_ringer, "bell"),
            WidgetEntry("hotspot", R.string.lockscreen_widgets_widget_hotspot, "hotspot"),
            WidgetEntry("dnd", R.string.lockscreen_widgets_widget_dnd, "dnd"),
            WidgetEntry("media", R.string.lockscreen_widgets_widget_media, "music"),
        )

    val LAUNCHERS =
        listOf(
            WidgetEntry("calculator", R.string.lockscreen_widgets_widget_calculator, "calc"),
            WidgetEntry("timer", R.string.lockscreen_widgets_widget_timer, "timer"),
            WidgetEntry("weather", R.string.lockscreen_widgets_widget_weather, "weather"),
            WidgetEntry("wallet", R.string.lockscreen_widgets_widget_wallet, "wallet"),
            WidgetEntry("qrscanner", R.string.lockscreen_widgets_widget_qrscanner, "qr"),
            WidgetEntry("none", R.string.lockscreen_widgets_widget_none, "none"),
        )

    private val ENTRY_BY_ID: Map<String, WidgetEntry> =
        (TOGGLES + LAUNCHERS).associateBy { it.id }

    private var udfps = false

    data class State(
        val enabled: Boolean,
        val slots: List<String>,
        val layout: Int,
        val position: Int,
        val tint: Int,
        val opacity: Int,
        val size: Int,
        val hideAod: Boolean,
        val secure: Boolean,
        val haptics: Boolean,
        val material: Int,
        val nowBarEnabled: Boolean,
        val nowBarShowsMusic: Boolean,
        val nowBarAboveFingerprint: Boolean,
        val hasUdfps: Boolean,
    ) {
        val slotCount: Int
            get() = LockWidgetsGeometry.slotCountForLayout(layout)

        val placedUnderClock: Boolean
            get() = position == LockWidgetsGeometry.POSITION_UNDER_CLOCK

        fun activeSlotCount(): Int {
            var count = 0
            for (i in 0 until slotCount) {
                val id = slots[i]
                if (id.isNotEmpty() && id != "none" && !(id == "media" && nowBarShowsMusic)) {
                    count++
                }
            }
            return count
        }
    }

    fun read(context: Context): State {
        val resolver = context.contentResolver
        val enabled = getInt(context, KEY_ENABLED, DEFAULT_ENABLED) != 0
        val mainRaw =
            Settings.System.getStringForUser(resolver, KEY_MAIN, UserHandle.USER_CURRENT)
        val extrasRaw =
            Settings.System.getStringForUser(resolver, KEY_EXTRAS, UserHandle.USER_CURRENT)
        val slots = parseSlots(mainRaw ?: DEFAULT_MAIN, 2) + parseSlots(extrasRaw ?: DEFAULT_EXTRAS, 4)
        val layout =
            getInt(context, KEY_LAYOUT, DEFAULT_LAYOUT)
                .coerceIn(LockWidgetsGeometry.LAYOUT_CIRCLES, LockWidgetsGeometry.LAYOUT_GRID)
        val position =
            getInt(context, KEY_POSITION, DEFAULT_POSITION)
                .coerceIn(
                    LockWidgetsGeometry.POSITION_UNDER_CLOCK,
                    LockWidgetsGeometry.POSITION_ABOVE_FINGERPRINT,
                )
        val tint =
            getInt(context, KEY_TINT, DEFAULT_TINT)
                .coerceIn(LockWidgetsGeometry.TINT_MONET, LockWidgetsGeometry.TINT_NEUTRAL)
        val opacity =
            snapOpacity(getInt(context, KEY_TRANSPARENCY, DEFAULT_TRANSPARENCY))
        val size =
            getInt(context, KEY_SIZE, DEFAULT_SIZE)
                .coerceIn(LockWidgetsGeometry.SIZE_S, LockWidgetsGeometry.SIZE_L)
        val hideAod = getInt(context, KEY_HIDE_AOD, DEFAULT_HIDE_AOD) != 0
        val secure = getInt(context, KEY_SECURE, DEFAULT_SECURE) != 0
        val haptics = getInt(context, KEY_HAPTICS, DEFAULT_HAPTICS) != 0
        val material =
            getInt(context, GlassSettings.MATERIAL, GlassSettings.DEFAULT_MATERIAL)
                .coerceIn(GlassSettings.MATERIAL_SOLID, GlassSettings.MATERIAL_LIQUID)
        val nowBarEnabled = getInt(context, KEY_NOW_BAR, 1) != 0
        val nowBarMusic = getInt(context, KEY_NOW_BAR_MUSIC, 1) != 0
        val nowBarAboveFp = getInt(context, KEY_NOW_BAR_ABOVE_FP, 0) != 0
        if (!udfps) udfps = QuickLaunchActivity.isSupported(context)
        val hasUdfps = udfps
        return State(
            enabled = enabled,
            slots = slots,
            layout = layout,
            position = position,
            tint = tint,
            opacity = opacity,
            size = size,
            hideAod = hideAod,
            secure = secure,
            haptics = haptics,
            material = material,
            nowBarEnabled = nowBarEnabled,
            nowBarShowsMusic = nowBarEnabled && nowBarMusic,
            nowBarAboveFingerprint = nowBarEnabled && nowBarAboveFp && hasUdfps,
            hasUdfps = hasUdfps,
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

    fun putSlots(context: Context, slots: List<String>) {
        val padded = List(6) { i -> slots.getOrElse(i) { "none" }.ifBlank { "none" } }
        val resolver = context.contentResolver
        Settings.System.putStringForUser(
            resolver,
            KEY_MAIN,
            padded.subList(0, 2).joinToString(","),
            UserHandle.USER_CURRENT,
        )
        Settings.System.putStringForUser(
            resolver,
            KEY_EXTRAS,
            padded.subList(2, 6).joinToString(","),
            UserHandle.USER_CURRENT,
        )
    }

    fun pickWidgetForSlot(context: Context, currentSlots: List<String>, slotIndex: Int, id: String) {
        if (slotIndex !in 0 until 6) return
        val next = currentSlots.toMutableList()
        if (id != "none") {
            val existing = next.indexOf(id)
            if (existing >= 0 && existing != slotIndex) {
                next[existing] = next[slotIndex]
            }
        }
        next[slotIndex] = id
        putSlots(context, next)
    }

    fun resetAll(context: Context) {
        val resolver = context.contentResolver
        putInt(context, KEY_ENABLED, DEFAULT_ENABLED)
        Settings.System.putStringForUser(resolver, KEY_MAIN, DEFAULT_MAIN, UserHandle.USER_CURRENT)
        Settings.System.putStringForUser(
            resolver,
            KEY_EXTRAS,
            DEFAULT_EXTRAS,
            UserHandle.USER_CURRENT,
        )
        putInt(context, KEY_LAYOUT, DEFAULT_LAYOUT)
        putInt(context, KEY_POSITION, DEFAULT_POSITION)
        putInt(context, KEY_TINT, DEFAULT_TINT)
        putInt(context, KEY_TRANSPARENCY, DEFAULT_TRANSPARENCY)
        putInt(context, KEY_SIZE, DEFAULT_SIZE)
        putInt(context, KEY_HIDE_AOD, DEFAULT_HIDE_AOD)
        putInt(context, KEY_SECURE, DEFAULT_SECURE)
        putInt(context, KEY_HAPTICS, DEFAULT_HAPTICS)
    }

    fun snapOpacity(raw: Int): Int {
        val clamped = raw.coerceIn(MIN_OPACITY, MAX_OPACITY)
        val steps = ((clamped - MIN_OPACITY) + OPACITY_STEP / 2) / OPACITY_STEP
        return (MIN_OPACITY + steps * OPACITY_STEP).coerceIn(MIN_OPACITY, MAX_OPACITY)
    }

    fun labelFor(context: Context, id: String): String {
        val entry = ENTRY_BY_ID[id]
        return if (entry != null) {
            context.getString(entry.labelRes)
        } else {
            LockWidgetIcons.defaultLabel(id)
        }
    }

    fun iconKeyFor(id: String): String = ENTRY_BY_ID[id]?.iconKey ?: "none"

    fun layoutName(context: Context, layout: Int): String =
        context.getString(
            when (layout) {
                LockWidgetsGeometry.LAYOUT_CIRCLES -> R.string.lockscreen_widgets_layout_circles
                LockWidgetsGeometry.LAYOUT_PILLS -> R.string.lockscreen_widgets_layout_pills
                LockWidgetsGeometry.LAYOUT_GRID -> R.string.lockscreen_widgets_layout_grid
                else -> R.string.lockscreen_widgets_layout_pills_circles
            }
        )

    fun materialName(context: Context, material: Int): String =
        context.getString(
            when (material) {
                GlassSettings.MATERIAL_SOLID -> R.string.lockscreen_widgets_material_solid
                GlassSettings.MATERIAL_LIQUID -> R.string.lockscreen_widgets_material_liquid
                else -> R.string.lockscreen_widgets_material_frosted
            }
        )

    fun previewSpecs(context: Context, state: State): List<LockWidgetSpec> =
        List(6) { index ->
            val id = state.slots.getOrElse(index) { "none" }
            val hidden = id.isEmpty() || id == "none" || (id == "media" && state.nowBarShowsMusic)
            val label = labelFor(context, id)
            val (active, stateText, iconKey) =
                when (id) {
                    "wifi" -> Triple(true, "RR-5G", "wifi")
                    "bt" -> Triple(false, "Off", "bt")
                    "torch" -> Triple(false, "Off", "torch")
                    "data" -> Triple(true, "5G", "data")
                    "ringer" -> Triple(true, "Ring", "bell")
                    "hotspot" -> Triple(false, "Off", "hotspot")
                    "dnd" -> Triple(false, "Off", "dnd")
                    "media" -> Triple(true, "Afterglow", "pause")
                    "weather" -> Triple(false, "18° Clear", "weather")
                    "qrscanner" -> Triple(false, "Scan", "qr")
                    "calculator" -> Triple(false, "Open", "calc")
                    "timer" -> Triple(false, "Open", "timer")
                    "wallet" -> Triple(false, "Open", "wallet")
                    else -> Triple(false, "", "none")
                }
            LockWidgetSpec(
                slotIndex = index,
                type = id,
                label = label,
                stateText = stateText,
                active = active,
                icon = null,
                iconKey = iconKey,
                preserveIconColor = false,
                longClickable = false,
                visible = !hidden,
            )
        }

    private fun getInt(context: Context, key: String, def: Int): Int =
        Settings.System.getIntForUser(context.contentResolver, key, def, UserHandle.USER_CURRENT)

    private fun parseSlots(raw: String, expected: Int): List<String> {
        val parts =
            if (raw.isBlank()) {
                emptyList()
            } else {
                raw.split(',').map { it.trim().ifEmpty { "none" } }
            }
        return List(expected) { index -> parts.getOrElse(index) { "none" } }
    }
}
