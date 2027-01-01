/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.callicon

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.telephony.TelephonyManager
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.Switch
import android.widget.TextView
import com.android.settings.R
import com.android.settingslib.collapsingtoolbar.CollapsingToolbarBaseActivity
import com.google.android.material.materialswitch.MaterialSwitch
import com.resurrection.settings.charging.ChargingUi
import com.resurrection.settings.lockwidgets.LockWidgetsUi

class CallIconsActivity : CollapsingToolbarBaseActivity() {

    private lateinit var ui: LockWidgetsUi
    private lateinit var shapes: ChargingUi
    private lateinit var call: ImageView
    private val apps = ArrayList<ImageView>()
    private val tiles = ArrayList<View>()
    private var style = 0
    private var colored = false
    private var sims = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.remixer_call_icons)
        findViewById<View>(R.id.call_icons_scroll).isNestedScrollingEnabled = false
        setTitle(R.string.call_icons_title)
        ui = LockWidgetsUi(this)
        shapes = ChargingUi(this)
        style = CallIcons.get(this, CallIcons.STYLE)
        colored = CallIcons.get(this, CallIcons.APPS) == 1
        val modems = getSystemService(TelephonyManager::class.java)?.activeModemCount ?: 1
        sims = if (modems > 1) "12" else ""

        findViewById<View>(R.id.call_icons_stage).background = shapes.stage()
        findViewById<TextView>(R.id.call_icons_heading).setTextColor(ui.text)
        call = findViewById(R.id.call_icons_call)
        val strip = findViewById<LinearLayout>(R.id.call_icons_apps)
        repeat(APPS.size) {
            val icon = ImageView(this)
            strip.addView(
                icon,
                LinearLayout.LayoutParams(ui.dp(24f), ui.dp(24f)).apply { marginEnd = ui.dp(7f) },
            )
            apps.add(icon)
        }
        appsRow(findViewById(R.id.call_icons_apps_row))

        val holder = findViewById<LinearLayout>(R.id.call_icons_sets)
        holder.addView(tile(0, null, R.string.call_icons_off, 46f), row(0f))
        CallIcons.SETS.chunked(COLUMNS).forEachIndexed { line, sets ->
            val row = LinearLayout(this)
            sets.forEachIndexed { i, set ->
                row.addView(
                    tile(line * COLUMNS + i + 1, set.art + "12", set.label, 76f),
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                        if (i > 0) marginStart = ui.dp(8f)
                    },
                )
            }
            holder.addView(row, row(8f))
        }
        update()
    }

    private fun row(top: Float) =
        LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            .apply { topMargin = ui.dp(top) }

    private fun appsRow(row: View) {
        val title = row.findViewById<TextView>(R.id.clock_row_title)
        val summary = row.findViewById<TextView>(R.id.clock_row_summary)
        val toggle = row.findViewById<MaterialSwitch>(R.id.clock_row_switch)
        title.setText(R.string.call_icons_apps)
        title.setTextColor(ui.text)
        summary.setText(R.string.call_icons_apps_summary)
        summary.setTextColor(ui.muted)
        shapes.tint(toggle)
        row.background = card(false)
        row.setPadding(ui.dp(16f), ui.dp(12f), ui.dp(16f), ui.dp(12f))
        toggle.isChecked = colored
        toggle.setOnCheckedChangeListener { _, checked ->
            colored = checked
            CallIcons.put(this, CallIcons.APPS, if (checked) 1 else 0)
            update()
        }
        row.setOnClickListener { toggle.toggle() }
        row.accessibilityDelegate = checkable(Switch::class.java) { toggle.isChecked }
    }

    private fun tile(value: Int, art: String?, label: Int, height: Float): View {
        val tile = LinearLayout(this)
        tile.orientation = LinearLayout.VERTICAL
        tile.gravity = Gravity.CENTER
        tile.minimumHeight = ui.dp(height)
        tile.setPadding(ui.dp(4f), ui.dp(6f), ui.dp(4f), ui.dp(6f))
        if (art != null) {
            val icon = ImageView(this)
            icon.setImageDrawable(CallIcons.art(this, art))
            icon.imageTintList = ColorStateList.valueOf(ui.text)
            tile.addView(
                icon,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.dp(24f)).apply {
                    bottomMargin = ui.dp(8f)
                },
            )
        }
        val name = TextView(this)
        name.setText(label)
        name.textSize = 13f
        name.gravity = Gravity.CENTER
        name.setTextColor(ui.text)
        tile.addView(name)
        tile.tag = value
        tile.setOnClickListener {
            if (style != value) {
                style = value
                CallIcons.put(this, CallIcons.STYLE, value)
                update()
            }
        }
        tile.accessibilityDelegate = checkable(RadioButton::class.java) { style == value }
        tiles.add(tile)
        return tile
    }

    private fun checkable(role: Class<*>, checked: () -> Boolean) =
        object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(
                host: View,
                info: AccessibilityNodeInfo,
            ) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = role.name
                info.isCheckable = true
                info.isChecked = checked()
            }
        }

    private fun card(selected: Boolean) =
        RippleDrawable(
            ColorStateList.valueOf(ui.ripple),
            shapes.shape(ui.cardBg, if (selected) ui.accent else 0, 20f, 2f),
            shapes.shape(Color.WHITE, 0, 20f, 0f),
        )

    private fun update() {
        val set = CallIcons.SETS.getOrNull(style - 1)
        call.visibility = if (set == null) View.GONE else View.VISIBLE
        if (set != null) {
            call.setImageDrawable(CallIcons.art(this, set.art + sims))
            call.imageTintList = ColorStateList.valueOf(Color.WHITE)
        }
        apps.forEachIndexed { i, icon ->
            icon.setImageResource(if (colored) COLOR_APPS[i] else APPS[i])
        }
        for (tile in tiles) {
            val selected = tile.tag == style
            tile.isSelected = selected
            tile.background = card(selected)
        }
    }

    companion object {
        private const val COLUMNS = 3
        private val APPS =
            intArrayOf(
                R.drawable.remixer_app_message,
                R.drawable.remixer_app_phone,
                R.drawable.remixer_app_calendar,
                R.drawable.remixer_app_music,
            )
        private val COLOR_APPS =
            intArrayOf(
                R.drawable.remixer_app_message_color,
                R.drawable.remixer_app_phone_color,
                R.drawable.remixer_app_calendar_color,
                R.drawable.remixer_app_music_color,
            )
    }
}
