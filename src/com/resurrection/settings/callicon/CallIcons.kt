/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.callicon

import android.content.Context
import android.graphics.drawable.Drawable
import android.os.UserHandle
import android.provider.Settings
import com.android.settings.R

object CallIcons {
    const val STYLE = "status_bar_call_icon"
    const val APPS = Settings.System.STATUSBAR_COLORED_ICONS

    private const val SYSTEM_UI = "com.android.systemui"

    class Set(val label: Int, val art: String)

    val SETS =
        listOf(
            Set(R.string.call_icons_coloros_hd, "ic_nk_volte"),
            Set(R.string.call_icons_hyperos, "ic_call_hyperos_volte"),
            Set(R.string.call_icons_hyperos_text, "ic_call_hyperos_text_volte"),
            Set(R.string.call_icons_originos_hd, "ic_call_originos_hd_volte"),
            Set(R.string.call_icons_originos_text, "ic_call_originos_text_volte"),
            Set(R.string.call_icons_google, "ic_call_google_volte"),
            Set(R.string.call_icons_handset, "ic_call_handset_volte"),
            Set(R.string.call_icons_sim_card, "ic_call_sim_card_volte"),
            Set(R.string.call_icons_twin_bar, "ic_call_twin_bar_volte"),
        )

    fun get(context: Context, key: String) =
        Settings.System.getIntForUser(context.contentResolver, key, 0, UserHandle.USER_CURRENT)

    fun put(context: Context, key: String, value: Int) {
        Settings.System.putIntForUser(context.contentResolver, key, value, UserHandle.USER_CURRENT)
    }

    fun art(context: Context, name: String): Drawable? =
        runCatching {
                val systemUi = context.createPackageContext(SYSTEM_UI, 0)
                systemUi.getDrawable(
                    systemUi.resources.getIdentifier(name, "drawable", SYSTEM_UI)
                )
            }
            .getOrNull()

    @JvmStatic
    fun summary(context: Context): String {
        val set = SETS.getOrNull(get(context, STYLE) - 1)
        val apps = get(context, APPS) == 1
        return when {
            set == null && apps -> context.getString(R.string.call_icons_apps)
            set == null -> context.getString(R.string.call_icons_off)
            apps ->
                context.getString(R.string.call_icons_summary_apps, context.getString(set.label))
            else -> context.getString(set.label)
        }
    }
}
