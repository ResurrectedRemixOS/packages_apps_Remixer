/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.lockwidgets

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.icu.text.TimeZoneNames
import android.net.Uri
import android.os.Process
import android.service.quicksettings.TileService
import android.text.format.DateFormat
import com.android.settings.R
import com.android.settingslib.utils.ThreadUtils
import com.android.systemui.rr.lockwidgets.render.LockBoardItem
import com.android.systemui.rr.lockwidgets.render.LockWidgetAppIcon
import com.android.systemui.rr.lockwidgets.render.LockWidgetBoard
import com.android.systemui.rr.lockwidgets.render.LockWidgetContent
import com.android.systemui.rr.lockwidgets.render.LockWidgetSpec
import java.text.Collator
import java.text.NumberFormat
import java.time.DateTimeException
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

internal class LockWidgetsCatalog(context: Context) {

    enum class Group(val label: Int) {
        INFO(R.string.lockscreen_widgets_group_info),
        CONTROLS(R.string.lockscreen_widgets_group_controls),
        TOGGLES(R.string.lockscreen_widgets_group_toggles),
        APPS(R.string.lockscreen_widgets_group_apps),
    }

    class Entry(
        val id: String,
        val label: String,
        val iconKey: String = id,
        val icon: Drawable? = null,
        val colored: Boolean = false,
    )

    class App(val label: String, val icon: Drawable, val component: ComponentName)

    class Board(val name: Int, val items: List<LockBoardItem>)

    private class Stock(val group: Group, val label: Int, val iconKey: String? = null)

    private val context = context.applicationContext
    private val packages = this.context.packageManager
    private val loaded = HashMap<String, Entry>()
    private val asked = HashSet<String>()
    private var unsupported: Set<String>? = null
    private var probed = false
    private var maps: String? = null

    fun entry(id: String): Entry {
        val stock = STOCK[id]
        if (stock != null) return Entry(id, context.getString(stock.label), stock.iconKey ?: id)
        return loaded[id] ?: Entry(id, "", if (id.startsWith("qs/")) id else "app")
    }

    fun deck(group: Group, onBoard: List<LockBoardItem>): List<Entry> {
        val hidden = unsupported.orEmpty()
        val stock = STOCK.filter { it.value.group == group && it.key !in hidden }.keys
        val added = onBoard.map { it.id }.filter { it !in STOCK && groupOf(it) == group }
        return (stock + added).map(::entry)
    }

    fun boards(state: LockWidgetsStore.State): List<Board> =
        BOARDS.map { (name, raw) ->
            Board(
                name,
                LockWidgetBoard.parse(raw)[0].mapNotNull { item ->
                    when {
                        item.id == MAPS -> maps?.let { LockBoardItem(it, item.size) }
                        item.id in unsupported.orEmpty() || state.isHidden(item.id) -> null
                        else -> item
                    }
                },
            )
        }

    fun boardName(state: LockWidgetsStore.State, page: Int): Int {
        val items = state.page(page)
        return boards(state).firstOrNull { it.items == items }?.name
            ?: if (items == LockWidgetBoard.parse(LockWidgetBoard.DEFAULT)[0]) {
                R.string.lockscreen_widgets_board_default
            } else {
                R.string.lockscreen_widgets_board_own
            }
    }

    fun load(ids: Collection<String>, then: () -> Unit) {
        val wanted = ids.filter { it !in STOCK && asked.add(it) }
        val first = !probed
        if (wanted.isEmpty() && !first) return
        probed = true
        ThreadUtils.postOnBackgroundThread {
            val found = wanted.map { resolve(it) ?: Entry(it, it.substringAfter('/'), "none") }
            val missing = if (first) findUnsupported() else null
            val home =
                if (first) {
                    packages.getLaunchIntentForPackage(MAPS_PACKAGE)?.component?.let {
                        LockWidgetBoard.APP_PREFIX + it.flattenToShortString()
                    }
                } else {
                    null
                }
            ThreadUtils.postOnMainThread {
                for (entry in found) loaded[entry.id] = entry
                if (missing != null) unsupported = missing
                if (home != null) maps = home
                then()
            }
        }
    }

    fun remember(entry: Entry) {
        asked.add(entry.id)
        loaded[entry.id] = entry
    }

    private fun groupOf(id: String): Group =
        if (id.startsWith(LockWidgetBoard.QS_PREFIX)) Group.TOGGLES else Group.APPS

    private fun findUnsupported(): Set<String> {
        val out = HashSet<String>()
        if (!packages.hasSystemFeature(PackageManager.FEATURE_NFC)) out += "qs/nfc"
        if (!packages.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) out += "data"
        if (!packages.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
            out += "torch"
            out += "torchlevel"
        } else if (!dimmableTorch()) {
            out += "torchlevel"
        }
        val sensors = context.getSystemService(SensorManager::class.java)
        if (sensors?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) == null) out += "steps"
        return out
    }

    private fun dimmableTorch(): Boolean {
        val cameras = context.getSystemService(CameraManager::class.java) ?: return false
        return try {
            cameras.cameraIdList.any {
                val level =
                    cameras
                        .getCameraCharacteristics(it)
                        .get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL)
                level != null && level > 1
            }
        } catch (_: CameraAccessException) {
            false
        }
    }

    private fun resolve(id: String): Entry? =
        when {
            id.startsWith(LockWidgetBoard.QS_PREFIX) -> tile(id.removePrefix("qs/"))
            id.startsWith(LockWidgetBoard.APP_PREFIX) ->
                ComponentName.unflattenFromString(id.removePrefix("app/"))?.let { component ->
                    try {
                        val info = packages.getActivityInfo(component, 0)
                        entry(id, info.loadLabel(packages), info.loadIcon(packages), "app")
                    } catch (_: PackageManager.NameNotFoundException) {
                        null
                    }
                }
            id.startsWith(LockWidgetBoard.SHORTCUT_PREFIX) -> {
                val path = id.removePrefix("sc/")
                shortcuts(path.substringBefore('/'), Uri.decode(path.substringAfter('/')))
                    .firstOrNull()
            }
            else -> null
        }

    fun app(id: String, app: App): Entry = entry(id, app.label, app.icon, "app")

    private fun entry(id: String, label: CharSequence, icon: Drawable?, key: String): Entry {
        val shape = icon?.let(LockWidgetAppIcon::of)
        return Entry(id, label.toString(), key, shape?.drawable, shape?.colored == true)
    }

    private fun tile(name: String): Entry? {
        val id = LockWidgetBoard.QS_PREFIX + name
        TILES[name]?.let { return Entry(id, systemUiText(it) ?: name) }
        val component =
            ComponentName.unflattenFromString(name.removePrefix("custom(").removeSuffix(")"))
        return try {
            component
                ?.let { packages.getServiceInfo(it, 0) }
                ?.let { Entry(id, it.loadLabel(packages).toString(), id, it.loadIcon(packages)) }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    private fun systemUiText(name: String): String? =
        try {
            val res = packages.getResourcesForApplication(SYSTEM_UI)
            val id =
                res.getIdentifier(name, "string", SYSTEM_UI).takeIf { it != 0 }
                    ?: res.getIdentifier(name, "string", "android")
            if (id != 0) res.getString(id) else null
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: Resources.NotFoundException) {
            null
        }

    fun tiles(): List<Entry> {
        val custom =
            packages
                .queryIntentServices(Intent(TileService.ACTION_QS_TILE), 0)
                .map { it.serviceInfo }
                .filter {
                    it.permission == android.Manifest.permission.BIND_QUICK_SETTINGS_TILE
                }
                .map {
                    val component = ComponentName(it.packageName, it.name)
                    "custom(${component.flattenToShortString()})"
                }
        return (TILES.keys.filter { systemUiText(TILES.getValue(it)) != null } + custom)
            .mapNotNull(::tile)
            .sortedByLabel { it.label }
    }

    fun apps(): List<App> =
        packages
            .queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
                0,
            )
            .map {
                App(
                    it.loadLabel(packages).toString(),
                    it.loadIcon(packages),
                    ComponentName(it.activityInfo.packageName, it.activityInfo.name),
                )
            }
            .sortedByLabel { it.label }

    fun shortcutApps(): List<App> {
        val owners = query(null, null).mapTo(HashSet()) { it.`package` }
        return apps().filter { it.component.packageName in owners }.distinctBy {
            it.component.packageName
        }
    }

    fun shortcuts(app: String, only: String? = null): List<Entry> {
        val launcher = context.getSystemService(LauncherApps::class.java)
        return query(app, only).map {
            entry(
                "${LockWidgetBoard.SHORTCUT_PREFIX}$app/${Uri.encode(it.id)}",
                it.shortLabel ?: it.id,
                launcher?.getShortcutIconDrawable(it, context.resources.displayMetrics.densityDpi),
                "link",
            )
        }
    }

    private fun query(app: String?, only: String?): List<ShortcutInfo> {
        val query =
            LauncherApps.ShortcutQuery()
                .setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
        if (app != null) query.setPackage(app)
        if (only != null) query.setShortcutIds(listOf(only))
        return try {
            context
                .getSystemService(LauncherApps::class.java)
                ?.getShortcuts(query, Process.myUserHandle())
                ?.filter { it.isEnabled }
                .orEmpty()
        } catch (_: RuntimeException) {
            emptyList()
        }
    }

    fun cities(): List<Pair<String, String>> =
        CITIES.map { it to cityName(it) }.sortedByLabel { it.second }

    fun cityName(zone: String): String =
        TimeZoneNames.getInstance(Locale.getDefault()).getExemplarLocationName(zone)
            ?: zone.substringAfterLast('/').replace('_', ' ')

    fun time(zone: String): ZonedDateTime =
        try {
            ZonedDateTime.now(ZoneId.of(zone))
        } catch (_: DateTimeException) {
            ZonedDateTime.now(ZoneId.of(LockWidgetsStore.DEFAULT_WORLD))
        }

    fun clock(time: ZonedDateTime): String =
        time.format(pattern(if (DateFormat.is24HourFormat(context)) "Hm" else "hm"))

    fun countDate(state: LockWidgetsStore.State): LocalDate? =
        try {
            state.countDate?.let(LocalDate::parse)
        } catch (_: DateTimeException) {
            null
        }

    fun dateText(date: LocalDate): String = date.format(pattern("dMMMy"))

    fun countLabel(state: LockWidgetsStore.State): String =
        state.countLabel
            ?: countDate(state)?.format(pattern("dMMMM"))
            ?: context.getString(R.string.lockscreen_widgets_new_year)

    private fun pattern(skeleton: String): DateTimeFormatter {
        val locale = Locale.getDefault()
        return DateTimeFormatter.ofPattern(
            DateFormat.getBestDateTimePattern(locale, skeleton),
            locale,
        )
    }

    fun specs(
        state: LockWidgetsStore.State,
        items: List<LockBoardItem>,
        page: Int,
    ): List<LockWidgetSpec> =
        items.mapIndexed { index, item ->
            spec(state, item)
                .copy(slotIndex = index, key = "$page/${item.id}", page = page, size = item.size)
        }

    fun spec(state: LockWidgetsStore.State, item: LockBoardItem): LockWidgetSpec {
        val id = item.id
        val size = item.size
        val card = size == LockWidgetBoard.CARD
        val wide = size == LockWidgetBoard.WIDE
        fun tile(
            label: String,
            state: String = "",
            content: LockWidgetContent = LockWidgetContent.Plain,
            on: Boolean = false,
            trailing: String = "",
            iconKey: String = id,
        ) =
            LockWidgetSpec(
                slotIndex = 0,
                type = id,
                size = size,
                label = label,
                stateText = state,
                trailing = trailing,
                active = on,
                iconKey = iconKey,
                info = LockWidgetBoard.isInfo(id),
                content = content,
            )
        return when (id) {
            "battery" ->
                when {
                    card ->
                        tile(
                            "82 %",
                            text(R.string.lockscreen_widgets_sample_full),
                            LockWidgetContent.Ring(
                                0.82f,
                                value = "82",
                                unit = " %",
                                side = listOf("74 W", "31 °C"),
                            ),
                            iconKey = "bolt",
                        )
                    size == LockWidgetBoard.CIRCLE ->
                        tile("82 %", content = LockWidgetContent.Ring(0.82f, center = "82"))
                    else ->
                        tile(
                            "82 %",
                            text(R.string.lockscreen_widgets_sample_full),
                            LockWidgetContent.Ring(0.82f),
                            iconKey = "bolt",
                        )
                }
            "devices" -> tile("", content = LockWidgetContent.Devices(DEVICES.map(::device)))
            "alarm" -> tile("06:30", text(R.string.lockscreen_widgets_sample_alarm))
            "weather" -> {
                val sky = text(R.string.lockscreen_widgets_sample_clear)
                when (size) {
                    LockWidgetBoard.CIRCLE -> tile("18°", sky, iconKey = "")
                    LockWidgetBoard.CARD ->
                        tile(
                            sky,
                            text(R.string.lockscreen_widgets_sample_high_low),
                            LockWidgetContent.Headline("18°"),
                        )
                    LockWidgetBoard.WIDE ->
                        tile("18° $sky", content = LockWidgetContent.Forecast(HOURS))
                    else -> tile("18° $sky", "12° – 21°")
                }
            }
            "sunset" ->
                tile("17:42", entry(id).label, LockWidgetContent.Arc(0.33f))
            "event" ->
                tile(
                    text(R.string.lockscreen_widgets_sample_event),
                    if (wide) "11:30 – 13:00, City Park" else "11:30",
                    if (wide) LockWidgetContent.Agenda else LockWidgetContent.Plain,
                    trailing = if (wide) text(R.string.lockscreen_widgets_sample_soon) else "",
                )
            "steps" -> {
                val numbers = NumberFormat.getIntegerInstance()
                val value = numbers.format(6482)
                tile(
                    value,
                    context.getString(
                        if (card) R.string.lockscreen_widgets_sample_of_steps
                        else R.string.lockscreen_widgets_sample_of,
                        numbers.format(state.stepGoal),
                    ),
                    LockWidgetContent.Ring(
                        6482f / state.stepGoal,
                        value = if (card) value else "",
                    ),
                )
            }
            "datause" -> tile("1.2 GB", entry(id).label)
            "screentime" -> tile("2 h 14 min", text(R.string.lockscreen_widgets_sample_unlocks))
            "world" -> {
                val now = time(state.world)
                val day = now.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
                tile(clock(now), "${cityName(state.world)}, $day")
            }
            "countdown" -> {
                val today = LocalDate.now()
                val date = countDate(state) ?: LocalDate.of(today.year + 1, 1, 1)
                val days = ChronoUnit.DAYS.between(today, date).toInt()
                if (days <= 0) {
                    tile(text(R.string.lockscreen_widgets_today), countLabel(state))
                } else {
                    val value =
                        context.resources.getQuantityString(
                            R.plurals.lockscreen_widgets_days,
                            days,
                            days,
                        )
                    val number = days.toString()
                    tile(
                        value,
                        countLabel(state),
                        if (card) {
                            LockWidgetContent.Stat(number, value.removePrefix(number))
                        } else {
                            LockWidgetContent.Plain
                        },
                    )
                }
            }
            "media" ->
                if (card || wide) {
                    tile(
                        "Afterglow",
                        "Remix Radio",
                        LockWidgetContent.Music(null, true, listOf("", "", "")),
                    )
                } else {
                    tile("Afterglow", "Remix Radio", on = true, iconKey = "pause")
                }
            "brightness" -> tile(entry(id).label, "62 %", LockWidgetContent.Slider(0.62f))
            "volume" -> tile(entry(id).label, "38 %", LockWidgetContent.Slider(0.38f))
            "torchlevel" ->
                tile(
                    text(R.string.lockscreen_widgets_widget_torch),
                    "60 %",
                    LockWidgetContent.Slider(0.6f),
                    on = true,
                )
            "sound" ->
                tile(
                    entry(id).label,
                    text(R.string.lockscreen_widgets_sample_vibrate),
                    LockWidgetContent.Segments(
                        listOf("bell", "vib", "mute"),
                        listOf("", "", ""),
                        1,
                    ),
                )
            "wifi" -> tile(entry(id).label, "RR-5G", on = true)
            "bt" -> tile(entry(id).label, "Buds Pro", on = true)
            "data" -> tile(entry(id).label, "5G", on = true)
            "ringer" -> tile(entry(id).label, text(R.string.lockscreen_widgets_sample_ring))
            else -> {
                val entry = entry(id)
                val on = id == "qs/rotation"
                val switches = STOCK[id]?.group == Group.TOGGLES || id.startsWith("qs/")
                val note =
                    when {
                        !switches -> ""
                        on -> text(R.string.lockscreen_widgets_on)
                        else -> text(R.string.lockscreen_widgets_off)
                    }
                tile(entry.label, note, on = on, iconKey = entry.iconKey)
                    .copy(icon = entry.icon, preserveIconColor = entry.colored)
            }
        }
    }

    private fun device(it: Triple<String, Int, Int>) =
        LockWidgetContent.Device(
            it.first,
            it.second / 100f,
            "${it.second} %",
            text(it.third),
        )

    private fun text(id: Int): String = context.getString(id)

    private fun <T> List<T>.sortedByLabel(label: (T) -> String): List<T> {
        val collator = Collator.getInstance()
        return sortedWith { a, b -> collator.compare(label(a), label(b)) }
    }

    companion object {
        private const val SYSTEM_UI = "com.android.systemui"
        private const val MAPS_PACKAGE = "com.google.android.apps.maps"
        private const val MAPS = "maps"

        fun startSize(id: String): Int =
            when (id) {
                "weather" -> LockWidgetBoard.PILL
                "media" -> LockWidgetBoard.WIDE
                else -> LockWidgetBoard.sizesFor(id)[0]
            }

        private val STOCK =
            linkedMapOf(
                "battery" to
                    Stock(Group.INFO, R.string.lockscreen_widgets_widget_battery, "bolt"),
                "weather" to Stock(Group.INFO, R.string.lockscreen_widgets_widget_weather),
                "devices" to Stock(Group.INFO, R.string.lockscreen_widgets_widget_devices),
                "alarm" to Stock(Group.INFO, R.string.lockscreen_widgets_widget_alarm),
                "event" to Stock(Group.INFO, R.string.lockscreen_widgets_widget_event),
                "steps" to Stock(Group.INFO, R.string.lockscreen_widgets_widget_steps),
                "sunset" to Stock(Group.INFO, R.string.lockscreen_widgets_widget_sunset),
                "datause" to Stock(Group.INFO, R.string.lockscreen_widgets_widget_datause),
                "screentime" to Stock(Group.INFO, R.string.lockscreen_widgets_widget_screentime),
                "world" to Stock(Group.INFO, R.string.lockscreen_widgets_widget_world),
                "countdown" to Stock(Group.INFO, R.string.lockscreen_widgets_widget_countdown),
                "media" to Stock(Group.CONTROLS, R.string.lockscreen_widgets_widget_media),
                "brightness" to
                    Stock(Group.CONTROLS, R.string.lockscreen_widgets_widget_brightness),
                "volume" to Stock(Group.CONTROLS, R.string.lockscreen_widgets_widget_volume),
                "torchlevel" to
                    Stock(Group.CONTROLS, R.string.lockscreen_widgets_widget_torchlevel),
                "sound" to Stock(Group.CONTROLS, R.string.lockscreen_widgets_widget_sound),
                "wifi" to Stock(Group.TOGGLES, R.string.lockscreen_widgets_widget_wifi),
                "bt" to Stock(Group.TOGGLES, R.string.lockscreen_widgets_widget_bt),
                "torch" to Stock(Group.TOGGLES, R.string.lockscreen_widgets_widget_torch),
                "silent" to Stock(Group.TOGGLES, R.string.lockscreen_widgets_widget_silent),
                "qs/airplane" to
                    Stock(Group.TOGGLES, R.string.lockscreen_widgets_widget_airplane),
                "qs/rotation" to
                    Stock(Group.TOGGLES, R.string.lockscreen_widgets_widget_rotation),
                "qs/battery" to Stock(Group.TOGGLES, R.string.lockscreen_widgets_widget_saver),
                "qs/nfc" to Stock(Group.TOGGLES, R.string.lockscreen_widgets_widget_nfc),
                "qs/caffeine" to
                    Stock(Group.TOGGLES, R.string.lockscreen_widgets_widget_caffeine),
                "qs/vpn" to Stock(Group.TOGGLES, R.string.lockscreen_widgets_widget_vpn),
                "data" to Stock(Group.TOGGLES, R.string.lockscreen_widgets_widget_data),
                "hotspot" to Stock(Group.TOGGLES, R.string.lockscreen_widgets_widget_hotspot),
                "ringer" to Stock(Group.TOGGLES, R.string.lockscreen_widgets_widget_ringer),
                "dnd" to Stock(Group.TOGGLES, R.string.lockscreen_widgets_widget_dnd),
                "tool/home" to Stock(Group.APPS, R.string.lockscreen_widgets_widget_home),
                "tool/video" to Stock(Group.APPS, R.string.lockscreen_widgets_widget_video),
                "tool/recorder" to
                    Stock(Group.APPS, R.string.lockscreen_widgets_widget_recorder),
                "tool/notes" to Stock(Group.APPS, R.string.lockscreen_widgets_widget_notes),
                "tool/songs" to Stock(Group.APPS, R.string.lockscreen_widgets_widget_songs),
                "timer" to Stock(Group.APPS, R.string.lockscreen_widgets_widget_timer),
                "calculator" to
                    Stock(Group.APPS, R.string.lockscreen_widgets_widget_calculator),
                "wallet" to Stock(Group.APPS, R.string.lockscreen_widgets_widget_wallet),
                "qrscanner" to Stock(Group.APPS, R.string.lockscreen_widgets_widget_qrscanner),
            )

        private val BOARDS =
            listOf(
                R.string.lockscreen_widgets_board_glance to
                    "battery:4;weather:2;alarm:2;wifi:1;bt:1;torch:1;silent:1",
                R.string.lockscreen_widgets_board_toggles to
                    "wifi:2;bt:2;qs/battery:2;qs/rotation:2;" +
                        "qs/airplane:1;qs/nfc:1;qs/caffeine:1;qs/vpn:1",
                R.string.lockscreen_widgets_board_sliders to
                    "media:3;brightness:3;volume:3;torchlevel:2;sound:2",
                R.string.lockscreen_widgets_board_travel to
                    "world:2;datause:2;event:3;qs/airplane:1;qs/vpn:1;maps:2",
                R.string.lockscreen_widgets_board_quiet to "weather:3;alarm:2;sunset:2",
            )

        private val TILES =
            linkedMapOf(
                "cast" to "quick_settings_cast_title",
                "screenrecord" to "quick_settings_screen_record_label",
                "mictoggle" to "quick_settings_mic_label",
                "cameratoggle" to "quick_settings_camera_label",
                "location" to "quick_settings_location_label",
                "inversion" to "quick_settings_inversion_label",
                "saver" to "data_saver",
                "dark" to "quick_settings_ui_mode_night_label",
                "work" to "quick_settings_work_mode_label",
                "night" to "quick_settings_night_display_label",
                "reduce_brightness" to "reduce_bright_colors_feature_name",
                "onehanded" to "quick_settings_onehanded_label",
                "color_correction" to "quick_settings_color_correction_label",
                "font_scaling" to "quick_settings_font_scaling_label",
                "record_issue" to "qs_record_issue_label",
                "hearing_devices" to "quick_settings_hearing_devices_label",
                "ambient_display" to "quick_settings_ambient_display_label",
                "aod" to "quick_settings_aod_label",
                "bypass_charge" to "qs_bypass_charge_label",
                "circadian" to "qs_circadian_label",
                "heads_up" to "quick_settings_heads_up_label",
                "powershare" to "quick_settings_powershare_label",
                "profiles" to "quick_settings_profiles_label",
                "reading_mode" to "quick_settings_reading_mode",
                "sync" to "quick_settings_sync_label",
                "usb_tether" to "quick_settings_usb_tether_label",
                "clear_voice" to "quick_settings_clear_voice_label",
                "rrnetwork" to "qs_network_tile_label",
                "rrfocus" to "qs_focus_tile_label",
                "rrworkbench" to "qs_workbench_tile_label",
                "rrusb" to "qs_usb_tile_label",
                "dns" to "select_private_dns_configuration_title",
                "rrlook" to "qs_look_label",
                "preferred_network" to "quick_settings_preferred_network_label",
            )

        private val DEVICES =
            listOf(
                Triple("phone", 82, R.string.lockscreen_widgets_sample_phone),
                Triple("buds", 64, R.string.lockscreen_widgets_sample_buds),
                Triple("watch", 47, R.string.lockscreen_widgets_sample_watch),
            )

        private val HOURS =
            listOf(
                LockWidgetContent.Hour("10", "weather", "18°"),
                LockWidgetContent.Hour("12", "sun", "20°"),
                LockWidgetContent.Hour("14", "sun", "21°"),
                LockWidgetContent.Hour("16", "cloud", "19°"),
                LockWidgetContent.Hour("18", "moon", "16°"),
                LockWidgetContent.Hour("20", "rain", "14°"),
            )

        private val CITIES =
            listOf(
                "Pacific/Honolulu",
                "America/Anchorage",
                "America/Vancouver",
                "America/Los_Angeles",
                "America/Phoenix",
                "America/Denver",
                "America/Mexico_City",
                "America/Chicago",
                "America/New_York",
                "America/Toronto",
                "America/Halifax",
                "America/Bogota",
                "America/Lima",
                "America/Caracas",
                "America/Santiago",
                "America/Argentina/Buenos_Aires",
                "America/Sao_Paulo",
                "Atlantic/Reykjavik",
                "Europe/Lisbon",
                "Europe/London",
                "Europe/Madrid",
                "Europe/Paris",
                "Europe/Amsterdam",
                "Europe/Berlin",
                "Europe/Rome",
                "Europe/Stockholm",
                "Europe/Warsaw",
                "Europe/Athens",
                "Europe/Kyiv",
                "Europe/Istanbul",
                "Europe/Moscow",
                "Africa/Casablanca",
                "Africa/Lagos",
                "Africa/Cairo",
                "Africa/Johannesburg",
                "Africa/Nairobi",
                "Asia/Riyadh",
                "Asia/Dubai",
                "Asia/Tehran",
                "Asia/Karachi",
                "Asia/Kolkata",
                "Asia/Dhaka",
                "Asia/Bangkok",
                "Asia/Ho_Chi_Minh",
                "Asia/Jakarta",
                "Asia/Singapore",
                "Asia/Manila",
                "Asia/Hong_Kong",
                "Asia/Shanghai",
                "Asia/Taipei",
                "Asia/Seoul",
                "Asia/Tokyo",
                "Australia/Perth",
                "Australia/Adelaide",
                "Australia/Sydney",
                "Pacific/Auckland",
            )
    }
}
