/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.lockwidgets

import android.app.DatePickerDialog
import android.app.Dialog
import android.content.DialogInterface
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import android.text.InputFilter
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.android.settings.R
import com.android.settingslib.utils.ThreadUtils
import com.android.systemui.rr.lockwidgets.render.LockWidgetBoard
import com.android.systemui.rr.lockwidgets.render.LockWidgetIcons
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.NumberFormat
import java.time.LocalDate

internal class LockWidgetsPickers(
    private val host: Fragment,
    private val ui: LockWidgetsUi,
    private val catalog: LockWidgetsCatalog,
) {

    private class Row(val label: String, val icon: Drawable)

    private val themed =
        ContextThemeWrapper(
            host.requireContext(),
            com.google.android.material.R.style.Theme_Material3_DynamicColors_DayNight,
        )
    private var open: Dialog? = null

    fun dismiss() {
        open?.dismiss()
        open = null
    }

    fun tiles(onBoard: Set<String>, pick: (LockWidgetsCatalog.Entry) -> Unit) =
        load({ catalog.tiles().filter { it.id !in onBoard } }) { entries ->
            list(R.string.lockscreen_widgets_more_tiles, entries.map(::row)) { pick(entries[it]) }
        }

    fun apps(pick: (LockWidgetsCatalog.Entry) -> Unit) =
        load({ catalog.apps() }) { apps ->
            list(R.string.lockscreen_widgets_any_app, apps.map { Row(it.label, it.icon) }) {
                val app = apps[it]
                val id = LockWidgetBoard.APP_PREFIX + app.component.flattenToShortString()
                pick(catalog.app(id, app))
            }
        }

    fun shortcuts(pick: (LockWidgetsCatalog.Entry) -> Unit) =
        load({ catalog.shortcutApps() }) { apps ->
            list(R.string.lockscreen_widgets_app_shortcut, apps.map { Row(it.label, it.icon) }) {
                val app = apps[it]
                load({ catalog.shortcuts(app.component.packageName) }) { entries ->
                    list(app.label, entries.map(::row)) { at -> pick(entries[at]) }
                }
            }
        }

    fun city(current: String, pick: (String) -> Unit) =
        load({ catalog.cities() }) { cities ->
            val names = cities.map { "${it.second}  ${catalog.clock(catalog.time(it.first))}" }
            choose(
                R.string.lockscreen_widgets_option_city,
                names,
                cities.indexOfFirst { it.first == current },
            ) {
                pick(cities[it].first)
            }
        }

    fun goal(current: Int, pick: (Int) -> Unit) {
        val numbers = NumberFormat.getIntegerInstance()
        choose(
            R.string.lockscreen_widgets_option_goal,
            GOALS.map { numbers.format(it) },
            GOALS.indexOf(current),
        ) {
            pick(GOALS[it])
        }
    }

    fun date(current: LocalDate?, pick: (LocalDate?) -> Unit) {
        val shown = current ?: LocalDate.of(LocalDate.now().year + 1, 1, 1)
        show(
            DatePickerDialog(
                    host.requireContext(),
                    { _, year, month, day -> pick(LocalDate.of(year, month + 1, day)) },
                    shown.year,
                    shown.monthValue - 1,
                    shown.dayOfMonth,
                )
                .apply {
                    datePicker.minDate = System.currentTimeMillis()
                    setButton(
                        DialogInterface.BUTTON_NEUTRAL,
                        context.getString(R.string.lockscreen_widgets_new_year),
                    ) { _, _ ->
                        pick(null)
                    }
                }
        )
    }

    fun label(current: String, pick: (String?) -> Unit) {
        val field =
            EditText(themed).apply {
                isSingleLine = true
                filters = arrayOf(InputFilter.LengthFilter(LABEL_LENGTH))
                setText(current)
                setSelection(length())
            }
        val box =
            FrameLayout(themed).apply {
                setPadding(ui.dp(24f), ui.dp(8f), ui.dp(24f), 0)
                addView(field)
            }
        show(
            builder()
                .setTitle(R.string.lockscreen_widgets_option_name)
                .setView(box)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    pick(field.text.toString().trim().ifEmpty { null })
                }
                .create()
        )
    }

    private fun row(entry: LockWidgetsCatalog.Entry): Row {
        val icon = entry.icon
        return when {
            icon != null && entry.colored -> Row(entry.label, icon)
            icon != null -> Row(entry.label, icon.mutate().apply { setTint(ui.text) })
            else ->
                Row(
                    entry.label,
                    InsetDrawable(
                        LockWidgetIcons.createDrawable(entry.iconKey, ui.dp(24f)).apply {
                            setTint(ui.text)
                        },
                        ui.dp(6f),
                    ),
                )
        }
    }

    private fun builder() =
        MaterialAlertDialogBuilder(themed, R.style.ThemeOverlay_Remixer_AlertDialog)

    private fun show(dialog: Dialog) {
        dismiss()
        open = dialog
        dialog.show()
    }

    private fun list(title: Int, rows: List<Row>, pick: (Int) -> Unit) =
        list(themed.getString(title), rows, pick)

    private fun list(title: String, rows: List<Row>, pick: (Int) -> Unit) {
        val adapter =
            object : ArrayAdapter<Row>(themed, R.layout.remixer_quick_launch_app_row, rows) {
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val view =
                        convertView
                            ?: LayoutInflater.from(context)
                                .inflate(R.layout.remixer_quick_launch_app_row, parent, false)
                    val row = rows[position]
                    view.findViewById<ImageView>(R.id.ql_app_icon).setImageDrawable(row.icon)
                    view.findViewById<TextView>(R.id.ql_app_label).text = row.label
                    return view
                }
            }
        show(builder().setTitle(title).setAdapter(adapter) { _, at -> pick(at) }.create())
    }

    private fun choose(title: Int, names: List<String>, current: Int, pick: (Int) -> Unit) {
        show(
            builder()
                .setTitle(title)
                .setSingleChoiceItems(names.toTypedArray(), current) { dialog, at ->
                    pick(at)
                    dialog.dismiss()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .create()
        )
    }

    private fun <T> load(work: () -> T, then: (T) -> Unit) {
        ThreadUtils.postOnBackgroundThread {
            val result = work()
            ThreadUtils.postOnMainThread { if (host.view != null) then(result) }
        }
    }

    private companion object {
        const val LABEL_LENGTH = 24
        val GOALS =
            listOf(3_000, 4_000, 5_000, 6_000, 7_500, 8_000, 10_000, 12_000, 15_000, 20_000)
    }
}
