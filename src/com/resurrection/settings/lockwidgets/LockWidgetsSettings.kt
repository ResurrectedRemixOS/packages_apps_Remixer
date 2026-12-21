/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.lockwidgets

import android.content.res.ColorStateList
import android.database.ContentObserver
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import com.android.internal.logging.nano.MetricsProto.MetricsEvent
import com.android.internal.util.catalyxx.GlassSettings
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settingslib.widget.LayoutPreference
import com.android.systemui.rr.lockwidgets.render.LockBoardItem
import com.android.systemui.rr.lockwidgets.render.LockWidgetBoard
import com.android.systemui.rr.lockwidgets.render.LockWidgetIcons
import com.android.systemui.rr.lockwidgets.render.LockWidgetsGeometry
import com.resurrection.settings.lockwidgets.LockWidgetsCatalog.Group
import com.resurrection.settings.nowbar.NowBarFlowLayout
import java.text.NumberFormat

class LockWidgetsSettings : SettingsPreferenceFragment() {

    private lateinit var ui: LockWidgetsUi
    private lateinit var catalog: LockWidgetsCatalog
    private var pickers: LockWidgetsPickers? = null
    private var state: LockWidgetsStore.State? = null
    private var page = 0
    private var selected = 0
    private var group = Group.INFO
    private var stagePages = listOf(0)

    private var stage: LockWidgetsStageView? = null
    private var legendBoard: TextView? = null
    private var legendCount: TextView? = null
    private var legendShape: TextView? = null
    private var legendPosition: TextView? = null

    private lateinit var masterPill: LinearLayout
    private lateinit var masterSwitch: LockWidgetsSwitchView
    private val sections = ArrayList<View>()
    private val controls = ArrayList<View>()

    private lateinit var boardChips: List<Pair<Int, TextView>>
    private lateinit var pageChips: List<TextView>
    private lateinit var pageRow: LinearLayout
    private lateinit var board: LockWidgetsBoardView
    private lateinit var selection: LockWidgetsSelectionRow
    private lateinit var options: LinearLayout
    private lateinit var groupChips: List<TextView>
    private lateinit var deck: LinearLayout
    private var deckKey = ""
    private val deckCards = HashMap<String, View>()
    private val moreCards = ArrayList<View>()
    private lateinit var shapeChips: List<TextView>

    private lateinit var positionSegments: List<TextView>
    private lateinit var positionNote: TextView
    private lateinit var tintSegments: List<TextView>
    private lateinit var sizeSegments: List<TextView>
    private lateinit var opacityValue: TextView
    private lateinit var opacityHint: TextView
    private lateinit var opacitySlider: LockWidgetsOpacitySlider
    private lateinit var materialSwatch: LockWidgetsMaterialSwatchView
    private lateinit var materialTitle: TextView
    private val switches = ArrayList<SwitchRow>()

    private class SwitchRow(
        val row: View,
        val switch: LockWidgetsSwitchView,
        val isOn: (LockWidgetsStore.State) -> Boolean,
    )

    private val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val ctx = context ?: return
                if (LockWidgetsStore.read(ctx) != state) refresh()
            }
        }

    private val menuProvider =
        object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                val ctx = context ?: return
                val item =
                    menu.add(Menu.NONE, MENU_RESET, Menu.NONE, R.string.lockscreen_widgets_reset)
                item.actionView =
                    TextView(ctx).apply {
                        setText(R.string.lockscreen_widgets_reset)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                        typeface = ui.typeface(700)
                        setTextColor(ui.accent)
                        gravity = Gravity.CENTER
                        minHeight = ui.dp(40f)
                        setPadding(ui.dp(12f), 0, ui.dp(12f), 0)
                        background = ui.textButtonBackground()
                        isClickable = true
                        isFocusable = true
                        setOnClickListener { reset() }
                    }
                item.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                if (menuItem.itemId != MENU_RESET) return false
                reset()
                return true
            }
        }

    override fun getMetricsCategory(): Int = MetricsEvent.VIEW_UNKNOWN

    override fun onCreate(icicle: Bundle?) {
        super.onCreate(icicle)
        page = icicle?.getInt(STATE_PAGE) ?: 0
        selected = icicle?.getInt(STATE_SELECTED) ?: 0
        group = Group.entries[icicle?.getInt(STATE_GROUP) ?: 0]
        ui = LockWidgetsUi(requireContext())
        catalog = LockWidgetsCatalog(requireContext())
        addPreferencesFromResource(R.xml.remixer_lock_widgets)
        bindMaster()
        bindBoards()
        bindBoard()
        bindDeck()
        bindShape()
        bindPosition()
        bindLook()
        bindBehaviour()
        findPreference<LayoutPreference>("lockscreen_widgets_footer")
            ?.findViewById<TextView>(R.id.lw_footer_text)
            ?.setTextColor(ui.muted)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_PAGE, page)
        outState.putInt(STATE_SELECTED, selected)
        outState.putInt(STATE_GROUP, group.ordinal)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setDivider(null)
        setDividerHeight(0)
        activity?.addMenuProvider(menuProvider, viewLifecycleOwner, Lifecycle.State.RESUMED)
        pickers = LockWidgetsPickers(this, ui, catalog)
        val header = setPinnedHeaderView(R.layout.remixer_lock_widgets_stage)
        view.findViewById<ViewGroup>(android.R.id.list_container)?.clipChildren = true
        bindStage(header)
        refresh()
    }

    override fun onStart() {
        super.onStart()
        val resolver = requireContext().contentResolver
        for (key in LockWidgetsStore.OBSERVED_KEYS) {
            resolver.registerContentObserver(
                Settings.System.getUriFor(key),
                false,
                observer,
                UserHandle.USER_CURRENT,
            )
        }
        refresh()
    }

    override fun onResume() {
        super.onResume()
        activity?.setTitle(R.string.lockscreen_widgets_title)
    }

    override fun onStop() {
        requireContext().contentResolver.unregisterContentObserver(observer)
        super.onStop()
    }

    override fun onDestroyView() {
        pickers?.dismiss()
        pickers = null
        stage?.onSelect = null
        stage?.onPage = null
        stage = null
        legendBoard = null
        legendCount = null
        legendShape = null
        legendPosition = null
        super.onDestroyView()
    }

    private fun bindStage(header: View) {
        val card = header.findViewById<View>(R.id.lw_stage_card)
        card.background = ui.stageBackground()
        card.clipToOutline = true
        stage =
            header.findViewById<LockWidgetsStageView>(R.id.lw_stage_phone).apply {
                onSelect = { spec ->
                    page = stagePages.getOrElse(spec.page) { 0 }
                    selected = spec.slotIndex
                    refresh()
                }
                onPage = { shown ->
                    val next = stagePages.getOrElse(shown) { 0 }
                    if (next != page) {
                        page = next
                        selected = 0
                        refresh()
                    }
                }
            }
        for (id in
            intArrayOf(
                R.id.lw_legend_board_label,
                R.id.lw_legend_count_label,
                R.id.lw_legend_shape_label,
                R.id.lw_legend_pos_label,
            )) {
            header.findViewById<TextView>(id).typeface = ui.typeface(600)
        }
        fun value(id: Int) =
            header.findViewById<TextView>(id).apply { typeface = ui.typeface(700) }
        legendBoard = value(R.id.lw_legend_board_value)
        legendCount = value(R.id.lw_legend_count_value)
        legendShape = value(R.id.lw_legend_shape_value)
        legendPosition = value(R.id.lw_legend_pos_value)

        header.findViewById<View>(R.id.lw_stage_remix).apply {
            background = ui.accentButtonBackground()
            accessibilityDelegate = LockWidgetsUi.BUTTON
            setOnClickListener { remix() }
        }
        header.findViewById<ImageView>(R.id.lw_stage_remix_icon).imageTintList =
            ColorStateList.valueOf(ui.onAccent)
        header.findViewById<TextView>(R.id.lw_stage_remix_label).apply {
            typeface = ui.typeface(750)
            setTextColor(ui.onAccent)
        }
    }

    private fun icon(key: String, sizeDp: Float, color: Int) =
        LockWidgetIcons.createDrawable(key, ui.dp(sizeDp)).apply { setTint(color) }

    private fun bindMaster() {
        val pref = pref(LockWidgetsStore.KEY_ENABLED)
        masterPill = pref.findViewById(R.id.lw_master_pill)
        masterSwitch = pref.findViewById(R.id.lw_master_switch)
        masterPill.background = ui.masterPillBackground()
        masterPill.accessibilityDelegate = LockWidgetsUi.SWITCH
        pref.findViewById<TextView>(R.id.lw_master_label).apply {
            typeface = ui.typeface(750)
            setTextColor(LockWidgetsUi.selectedList(ui.onAccent, ui.text))
        }
        masterSwitch.applyTheme(ui, invertedMaster = true)
        masterPill.setOnClickListener {
            put(LockWidgetsStore.KEY_ENABLED, if (state?.enabled == true) 0 else 1)
        }
    }

    private fun pref(key: String): LayoutPreference = findPreference(key)!!

    private fun section(key: String): LinearLayout {
        val pref = pref(key)
        pref.findViewById<TextView>(R.id.lw_section_title).apply {
            text = pref.title
            typeface = ui.typeface(750)
            setTextColor(ui.text)
        }
        pref.findViewById<TextView>(R.id.lw_section_summary).apply {
            text = pref.summary
            setTextColor(ui.muted)
        }
        val body = pref.findViewById<LinearLayout>(R.id.lw_section_body)
        sections.add(body)
        return body
    }

    private fun chips(body: ViewGroup, labels: List<Int>, pick: (Int) -> Unit): List<TextView> {
        val flow = NowBarFlowLayout(requireContext(), null)
        body.addView(flow, LinearLayout.LayoutParams(MATCH, WRAP))
        return labels.mapIndexed { index, label ->
            ui.chip(requireContext(), getString(label)).also { chip ->
                chip.setOnClickListener { pick(index) }
                controls.add(chip)
                flow.addView(chip, ViewGroup.LayoutParams(WRAP, WRAP))
            }
        }
    }

    private fun bindBoards() {
        val names =
            listOf(
                R.string.lockscreen_widgets_board_glance,
                R.string.lockscreen_widgets_board_toggles,
                R.string.lockscreen_widgets_board_sliders,
                R.string.lockscreen_widgets_board_travel,
                R.string.lockscreen_widgets_board_quiet,
            )
        val chips =
            chips(section("lockscreen_widgets_boards"), names) { index ->
                val st = state ?: return@chips
                val items = catalog.boards(st).first { it.name == names[index] }.items
                putItems(items, 0)
            }
        boardChips = names.zip(chips)
    }

    private fun bindBoard() {
        val ctx = requireContext()
        val body = section(LockWidgetsStore.KEY_BOARD)
        pageRow = pref(LockWidgetsStore.KEY_BOARD).findViewById(R.id.lw_section_end)
        pageChips =
            List(LockWidgetBoard.MAX_PAGES) { index ->
                ui.chip(ctx, NumberFormat.getIntegerInstance().format(index + 1)).also { chip ->
                    chip.minimumWidth = ui.dp(44f)
                    chip.contentDescription = getString(R.string.lockscreen_widgets_page, index + 1)
                    chip.setOnClickListener {
                        page = index
                        selected = 0
                        refresh()
                    }
                    controls.add(chip)
                    pageRow.addView(
                        chip,
                        LinearLayout.LayoutParams(WRAP, WRAP).apply {
                            if (index > 0) marginStart = ui.dp(8f)
                        },
                    )
                }
            }
        board =
            LockWidgetsBoardView(ctx).apply {
                background = ui.boardBackground()
                emptyText = getString(R.string.lockscreen_widgets_board_empty)
                moveBackText = getString(R.string.lockscreen_widgets_move_back)
                moveOnText = getString(R.string.lockscreen_widgets_move_on)
                onSelect = { index ->
                    selected = index
                    refresh()
                }
                onChange = { items, index -> putItems(items, index) }
                onPreview = ::renderSelection
            }
        body.addView(board, LinearLayout.LayoutParams(MATCH, WRAP))
        selection =
            LockWidgetsSelectionRow(ctx).apply {
                applyTheme(ui)
                onSize = ::resize
                onRemove = ::remove
            }
        body.addView(
            selection,
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = ui.dp(12f) },
        )
        options = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        body.addView(options, LinearLayout.LayoutParams(MATCH, WRAP))
    }

    private fun bindDeck() {
        val body = section("lockscreen_widgets_deck")
        groupChips =
            chips(body, Group.entries.map { it.label }) { index ->
                group = Group.entries[index]
                refresh()
            }
        deck = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        body.addView(deck, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = ui.dp(4f) })
    }

    private fun bindShape() {
        shapeChips =
            chips(section(LockWidgetsStore.KEY_SHAPE), SHAPES) {
                put(LockWidgetsStore.KEY_SHAPE, it)
            }
    }

    private fun card(key: String, layout: Int): View {
        val body = section(key)
        return LayoutInflater.from(body.context).inflate(layout, body, false).also {
            it.background = ui.cardBackground()
            body.addView(it)
        }
    }

    private fun segments(track: LinearLayout, labels: List<Int>, key: String): List<TextView> {
        track.background = ui.trackBackground(99f)
        return labels.mapIndexed { index, label ->
            ui.segmentPill(track.context, getString(label)).also { pill ->
                pill.setOnClickListener { put(key, index) }
                controls.add(pill)
                track.addView(
                    pill,
                    LinearLayout.LayoutParams(0, ui.dp(38f), 1f).apply {
                        if (index > 0) marginStart = ui.dp(4f)
                    },
                )
            }
        }
    }

    private fun bindPosition() {
        val card = card(LockWidgetsStore.KEY_POSITION, R.layout.remixer_lock_widgets_position)
        val sensor =
            if (LockWidgetsStore.read(requireContext()).hasUdfps) {
                R.string.lockscreen_widgets_position_fingerprint
            } else {
                R.string.lockscreen_widgets_position_lock_icon
            }
        positionSegments =
            segments(
                card.findViewById(R.id.lw_position_segments),
                listOf(R.string.lockscreen_widgets_position_clock, sensor),
                LockWidgetsStore.KEY_POSITION,
            )
        positionNote = card.findViewById(R.id.lw_position_note)
        positionNote.setTextColor(ui.muted)
    }

    private fun bindLook() {
        val card = card("lockscreen_widgets_look", R.layout.remixer_lock_widgets_look)
        for (id in
            intArrayOf(
                R.id.lw_tint_label,
                R.id.lw_opacity_label,
                R.id.lw_size_label,
                R.id.lw_material_title,
            )) {
            card.findViewById<TextView>(id).apply {
                typeface = ui.typeface(650)
                setTextColor(ui.text)
            }
        }
        tintSegments =
            segments(
                card.findViewById(R.id.lw_tint_segments),
                listOf(
                    R.string.lockscreen_widgets_tint_monet,
                    R.string.lockscreen_widgets_tint_neutral,
                ),
                LockWidgetsStore.KEY_TINT,
            )
        sizeSegments =
            segments(
                card.findViewById(R.id.lw_size_segments),
                listOf(
                    R.string.lockscreen_widgets_size_s,
                    R.string.lockscreen_widgets_size_m,
                    R.string.lockscreen_widgets_size_l,
                ),
                LockWidgetsStore.KEY_SIZE,
            )
        opacityValue = card.findViewById(R.id.lw_opacity_value)
        opacityValue.typeface = ui.typeface(550)
        opacityValue.setTextColor(ui.muted)
        opacityHint = card.findViewById(R.id.lw_opacity_hint)
        opacityHint.setTextColor(ui.muted)
        opacitySlider = card.findViewById(R.id.lw_opacity_slider)
        opacitySlider.applyTheme(ui)
        opacitySlider.setOnValueChanged { put(LockWidgetsStore.KEY_TRANSPARENCY, it) }
        card.findViewById<View>(R.id.lw_material_row).background = ui.trackBackground(18f)
        materialSwatch = card.findViewById(R.id.lw_material_swatch)
        materialTitle = card.findViewById(R.id.lw_material_title)
        card.findViewById<TextView>(R.id.lw_material_summary).setTextColor(ui.muted)
    }

    private fun bindBehaviour() {
        val body = section("lockscreen_widgets_behaviour")
        switchRow(
            body,
            R.string.lockscreen_widgets_smart_title,
            R.string.lockscreen_widgets_smart_summary,
            LockWidgetsStore.KEY_SMART,
        ) {
            it.smart
        }
        switchRow(
            body,
            R.string.lockscreen_widgets_pages_title,
            R.string.lockscreen_widgets_pages_summary,
            LockWidgetsStore.KEY_PAGES,
        ) {
            it.twoPages
        }
        switchRow(
            body,
            R.string.lockscreen_widgets_aod_title,
            R.string.lockscreen_widgets_aod_summary,
            LockWidgetsStore.KEY_HIDE_AOD,
            inverted = true,
        ) {
            it.infoOnAod
        }
        switchRow(
            body,
            R.string.lockscreen_widgets_secure_title,
            R.string.lockscreen_widgets_secure_summary,
            LockWidgetsStore.KEY_SECURE,
        ) {
            it.secure
        }
        switchRow(
            body,
            R.string.lockscreen_widgets_haptics_title,
            R.string.lockscreen_widgets_haptics_summary,
            LockWidgetsStore.KEY_HAPTICS,
        ) {
            it.haptics
        }
    }

    private fun switchRow(
        body: LinearLayout,
        title: Int,
        summary: Int,
        key: String,
        inverted: Boolean = false,
        isOn: (LockWidgetsStore.State) -> Boolean,
    ) {
        val row =
            LayoutInflater.from(body.context)
                .inflate(R.layout.remixer_lock_widgets_switch_row, body, false)
        row.background = ui.rowBackground()
        row.accessibilityDelegate = LockWidgetsUi.SWITCH
        row.findViewById<TextView>(R.id.lw_switch_title).apply {
            setText(title)
            typeface = ui.typeface(650)
            setTextColor(ui.text)
        }
        row.findViewById<TextView>(R.id.lw_switch_summary).apply {
            setText(summary)
            setTextColor(ui.muted)
        }
        val switch = row.findViewById<LockWidgetsSwitchView>(R.id.lw_switch)
        switch.applyTheme(ui, invertedMaster = false)
        row.setOnClickListener {
            val on = !isOn(state ?: return@setOnClickListener)
            put(key, if (on != inverted) 1 else 0)
        }
        (row.layoutParams as LinearLayout.LayoutParams).topMargin =
            if (switches.isEmpty()) 0 else ui.dp(8f)
        body.addView(row)
        controls.add(row)
        switches.add(SwitchRow(row, switch, isOn))
    }

    private fun put(key: String, value: Int) {
        LockWidgetsStore.putInt(requireContext(), key, value)
        refresh()
    }

    private fun put(key: String, value: String?) {
        LockWidgetsStore.putString(requireContext(), key, value)
        refresh()
    }

    private fun putItems(items: List<LockBoardItem>, select: Int) {
        val st = state ?: return
        selected = select
        LockWidgetsStore.putPage(requireContext(), st, page, items)
        refresh()
    }

    private fun reset() {
        page = 0
        selected = 0
        LockWidgetsStore.resetAll(requireContext())
        refresh()
    }

    private fun remix() {
        val st = state ?: return
        val name = catalog.boardName(st, page)
        val next = catalog.boards(st).filter { it.name != name && it.items.isNotEmpty() }.random()
        val shape = SHAPES.indices.filter { it != st.shape }.random()
        LockWidgetsStore.putInt(requireContext(), LockWidgetsStore.KEY_SHAPE, shape)
        if (!st.enabled) LockWidgetsStore.putInt(requireContext(), LockWidgetsStore.KEY_ENABLED, 1)
        putItems(next.items, 0)
    }

    private fun resize(size: Int) {
        val items = state?.page(page) ?: return
        val item = items.getOrNull(selected) ?: return
        val next = items.toMutableList().also { it[selected] = item.copy(size = size) }
        if (LockWidgetBoard.fits(next)) putItems(next, selected) else full()
    }

    private fun remove() {
        val items = state?.page(page) ?: return
        if (selected !in items.indices) return
        putItems(items.filterIndexed { at, _ -> at != selected }, maxOf(0, selected - 1))
    }

    private fun add(id: String) {
        val items = state?.page(page) ?: return
        val at = items.indexOfFirst { it.id == id }
        if (at >= 0) {
            selected = at
            refresh()
            return
        }
        val more = items + LockBoardItem(id, LockWidgetsCatalog.startSize(id))
        if (LockWidgetBoard.fits(more)) {
            putItems(more, more.lastIndex)
            return
        }
        val old = items.getOrNull(selected) ?: return full()
        val sizes = LockWidgetBoard.sizesFor(id)
        val size = if (old.size in sizes) old.size else sizes[0]
        val swapped = items.toMutableList().also { it[selected] = LockBoardItem(id, size) }
        if (LockWidgetBoard.fits(swapped)) putItems(swapped, selected) else full()
    }

    private fun full() {
        Toast.makeText(context, R.string.lockscreen_widgets_board_full, Toast.LENGTH_SHORT).show()
    }

    private fun refresh() {
        val ctx = context ?: return
        val st = LockWidgetsStore.read(ctx)
        val before = state
        state = st
        if (!st.twoPages) page = 0
        val items = st.page(page)
        selected = selected.coerceIn(0, maxOf(0, items.lastIndex))
        catalog.load(st.pages.flatten().map { it.id }) { refresh() }

        val animate = before != null
        masterPill.isSelected = st.enabled
        masterSwitch.setChecked(st.enabled, animate)
        for (section in sections) section.alpha = if (st.enabled) 1f else 0.42f
        for (control in controls) control.isEnabled = st.enabled

        renderStage(st)
        renderBoard(st, items)
        renderDeck(st, items)
        renderLook(st)
        for (row in switches) {
            val on = row.isOn(st)
            row.row.isSelected = on
            row.switch.setChecked(on, animate)
        }
    }

    private fun renderStage(st: LockWidgetsStore.State) {
        val shown =
            (0 until if (st.twoPages) LockWidgetBoard.MAX_PAGES else 1).filter { index ->
                st.page(index).any { !st.isHidden(it.id) }
            }
        stagePages = shown
        val specs =
            shown.flatMapIndexed { at, index ->
                catalog.specs(st, st.page(index), at).filterNot { st.isHidden(it.type) }
            }
        val stagePage = shown.indexOf(page)
        stage?.bind(st, specs, maxOf(0, stagePage))
        legendBoard?.setText(catalog.boardName(st, page))
        legendCount?.text =
            if (st.enabled) {
                NumberFormat.getIntegerInstance().format(specs.count { it.page == stagePage })
            } else {
                getString(R.string.lockscreen_widgets_off)
            }
        legendShape?.setText(SHAPES[st.shape])
        legendPosition?.setText(
            when {
                !st.enabled || specs.isEmpty() -> R.string.lockscreen_widgets_row_hidden
                st.placedUnderClock -> R.string.lockscreen_widgets_row_under_clock
                st.hasUdfps -> R.string.lockscreen_widgets_row_above_fingerprint
                else -> R.string.lockscreen_widgets_row_above_lock_icon
            }
        )
        for ((index, chip) in shapeChips.withIndex()) chip.isSelected = index == st.shape
        val name = catalog.boardName(st, page)
        for ((id, chip) in boardChips) chip.isSelected = id == name
    }

    private fun renderBoard(st: LockWidgetsStore.State, items: List<LockBoardItem>) {
        pageRow.visibility = if (st.twoPages) View.VISIBLE else View.GONE
        for ((index, chip) in pageChips.withIndex()) chip.isSelected = index == page
        board.isEnabled = st.enabled
        board.specOf = { catalog.spec(st, it) }
        board.isDimmed = st::isHidden
        board.bind(items, selected, st.style())

        val item = items.getOrNull(selected)
        renderSelection(item)
        options.removeAllViews()
        when (item?.id) {
            "world" ->
                option(R.string.lockscreen_widgets_option_city, catalog.cityName(st.world)) {
                    pickers?.city(st.world) { put(LockWidgetsStore.KEY_WORLD, it) }
                }
            "steps" ->
                option(
                    R.string.lockscreen_widgets_option_goal,
                    NumberFormat.getIntegerInstance().format(st.stepGoal),
                ) {
                    pickers?.goal(st.stepGoal) { put(LockWidgetsStore.KEY_STEP_GOAL, it) }
                }
            "countdown" -> {
                val date = catalog.countDate(st)
                option(
                    R.string.lockscreen_widgets_option_date,
                    if (date == null) getString(R.string.lockscreen_widgets_new_year)
                    else catalog.dateText(date),
                ) {
                    pickers?.date(date) {
                        put(LockWidgetsStore.KEY_COUNT_DATE, it?.toString())
                    }
                }
                option(R.string.lockscreen_widgets_option_name, catalog.countLabel(st)) {
                    pickers?.label(st.countLabel.orEmpty()) {
                        put(LockWidgetsStore.KEY_COUNT_LABEL, it)
                    }
                }
            }
        }
    }

    private fun renderSelection(item: LockBoardItem?) {
        selection.isEnabled = state?.enabled == true
        selection.bind(
            if (item == null) getString(R.string.lockscreen_widgets_none_picked)
            else catalog.entry(item.id).label,
            if (item == null) null else LockWidgetBoard.sizesFor(item.id),
            item?.size ?: 0,
        )
    }

    private fun option(title: Int, value: String, pick: () -> Unit) {
        val row =
            LayoutInflater.from(options.context)
                .inflate(R.layout.remixer_lock_widgets_option_row, options, false)
        row.background = ui.rowBackground()
        row.isEnabled = state?.enabled == true
        row.setOnClickListener { pick() }
        row.findViewById<TextView>(R.id.lw_option_title).apply {
            setText(title)
            typeface = ui.typeface(650)
            setTextColor(ui.text)
        }
        row.findViewById<TextView>(R.id.lw_option_value).apply {
            text = value
            typeface = ui.typeface(600)
            setTextColor(ui.accent)
        }
        options.addView(row)
    }

    private fun renderDeck(st: LockWidgetsStore.State, items: List<LockBoardItem>) {
        for ((index, chip) in groupChips.withIndex()) chip.isSelected = index == group.ordinal
        val entries = catalog.deck(group, items)
        val key = entries.joinToString("|", prefix = "${group.name}|") { "${it.id}/${it.label}" }
        if (key != deckKey) {
            deckKey = key
            buildDeck(entries)
        }
        for (card in moreCards) card.isEnabled = st.enabled
        val used = items.mapTo(HashSet()) { it.id }
        for ((id, card) in deckCards) {
            val has = id in used
            val blocked = st.isHidden(id) && !has
            card.isSelected = has
            card.isEnabled = st.enabled && !blocked
            card.alpha = if (blocked) 0.42f else 1f
            card.findViewById<View>(R.id.lw_deck_note).visibility =
                if (st.isHidden(id)) View.VISIBLE else View.GONE
            card
                .findViewById<ImageView>(R.id.lw_deck_icon)
                .drawable
                ?.takeUnless { card.tag == COLORED }
                ?.setTint(if (has) ui.onAccent else ui.text)
        }
    }

    private fun buildDeck(entries: List<LockWidgetsCatalog.Entry>) {
        deck.removeAllViews()
        deckCards.clear()
        moreCards.clear()
        val cards = ArrayList<View>()
        for (entry in entries) {
            val card = deckCard(entry.label, entry.icon ?: icon(entry.iconKey, 22f, ui.text)) {
                add(entry.id)
            }
            card.accessibilityDelegate = LockWidgetsUi.RADIO
            if (entry.colored) {
                card.tag = COLORED
                val inset = ui.dp(7f)
                card.findViewById<View>(R.id.lw_deck_icon).setPadding(inset, inset, inset, inset)
            }
            deckCards[entry.id] = card
            cards.add(card)
        }
        if (group == Group.TOGGLES) {
            cards.add(
                more(R.string.lockscreen_widgets_more_tiles) {
                    val used = state?.page(page).orEmpty().mapTo(HashSet()) { it.id }
                    pickers?.tiles(used, ::addPicked)
                }
            )
        } else if (group == Group.APPS) {
            cards.add(
                more(R.string.lockscreen_widgets_any_app) { pickers?.apps(::addPicked) }
            )
            cards.add(
                more(R.string.lockscreen_widgets_app_shortcut) {
                    pickers?.shortcuts(::addPicked)
                }
            )
        }
        for (row in cards.chunked(DECK_COLUMNS)) {
            val line = LinearLayout(deck.context)
            for (at in 0 until DECK_COLUMNS) {
                val card = row.getOrNull(at) ?: Space(deck.context)
                val params =
                    if (card is Space) LinearLayout.LayoutParams(0, MATCH, 1f)
                    else card.layoutParams as LinearLayout.LayoutParams
                if (at > 0) params.marginStart = ui.dp(8f)
                line.addView(card, params)
            }
            deck.addView(
                line,
                LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = ui.dp(8f) },
            )
        }
    }

    private fun more(label: Int, pick: () -> Unit): View =
        deckCard(getString(label), icon("plus", 22f, ui.accent), pick).also {
            it.accessibilityDelegate = LockWidgetsUi.BUTTON
            moreCards.add(it)
        }

    private fun deckCard(
        label: String,
        icon: Drawable,
        pick: () -> Unit,
    ): View {
        val card =
            LayoutInflater.from(deck.context)
                .inflate(R.layout.remixer_lock_widgets_deck_card, deck, false)
        card.background = ui.deckBackground()
        card.setOnClickListener { pick() }
        card.findViewById<ImageView>(R.id.lw_deck_icon).apply {
            background = ui.deckCircleBackground()
            setImageDrawable(icon)
        }
        card.findViewById<TextView>(R.id.lw_deck_label).apply {
            text = label
            typeface = ui.typeface(600)
            setTextColor(ui.text)
        }
        card.findViewById<TextView>(R.id.lw_deck_note).apply {
            setText(R.string.lockscreen_widgets_media_disabled)
            setTextColor(ui.muted)
        }
        return card
    }

    private fun addPicked(entry: LockWidgetsCatalog.Entry) {
        catalog.remember(entry)
        add(entry.id)
    }

    private fun renderLook(st: LockWidgetsStore.State) {
        for ((index, pill) in positionSegments.withIndex()) pill.isSelected = index == st.position
        positionNote.setText(
            when {
                st.placedUnderClock && st.hasUdfps ->
                    R.string.lockscreen_widgets_position_note_clock_fp
                st.placedUnderClock -> R.string.lockscreen_widgets_position_note_clock_lock
                st.hasUdfps -> R.string.lockscreen_widgets_position_note_fp
                else -> R.string.lockscreen_widgets_position_note_lock
            }
        )
        for ((index, pill) in tintSegments.withIndex()) pill.isSelected = index == st.tint
        for ((index, pill) in sizeSegments.withIndex()) pill.isSelected = index == st.size
        val solid = st.material == GlassSettings.MATERIAL_SOLID
        opacityValue.text =
            if (solid) getString(R.string.lockscreen_widgets_opacity_opaque)
            else getString(R.string.lockscreen_widgets_opacity_percent, st.opacity)
        opacityHint.setText(
            if (solid) R.string.lockscreen_widgets_opacity_solid_summary
            else R.string.lockscreen_widgets_opacity_summary
        )
        opacitySlider.setValue(st.opacity)
        opacitySlider.isEnabled = st.enabled && !solid
        materialSwatch.setMaterial(st.material)
        materialTitle.text =
            getString(
                R.string.lockscreen_widgets_material_title,
                LockWidgetsStore.materialName(requireContext(), st.material),
            )
    }

    private companion object {
        const val MENU_RESET = 1001
        const val STATE_PAGE = "page"
        const val STATE_SELECTED = "selected"
        const val STATE_GROUP = "group"
        const val DECK_COLUMNS = 3
        const val COLORED = "colored"
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        val SHAPES =
            listOf(
                R.string.lockscreen_widgets_shape_pill,
                R.string.lockscreen_widgets_shape_squircle,
                R.string.lockscreen_widgets_shape_cut,
            )
    }
}
