/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.lockwidgets

import android.content.Context
import android.database.ContentObserver
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.TypefaceSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import com.android.internal.logging.nano.MetricsProto.MetricsEvent
import com.android.internal.util.catalyxx.GlassSettings
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settingslib.widget.LayoutPreference
import com.android.systemui.rr.lockwidgets.render.LockWidgetIcons
import com.android.systemui.rr.lockwidgets.render.LockWidgetsGeometry
import com.android.systemui.rr.lockwidgets.render.LockWidgetsThumbnailView

class LockWidgetsSettings : SettingsPreferenceFragment() {

    private lateinit var ui: LockWidgetsUi
    private var selectedSlot = 0
    private var currentState: LockWidgetsStore.State? = null
    private var lastSlotStripLayout = -1

    private var stagePhone: LockWidgetsStageView? = null
    private var legendLayoutValue: TextView? = null
    private var legendSlotsValue: TextView? = null
    private var legendPosValue: TextView? = null
    private var stageMaterialChip: TextView? = null

    private var masterPill: LinearLayout? = null
    private var masterSwitch: LockWidgetsSwitchView? = null

    private val disableableCards = ArrayList<View>(5)

    private val layoutColumns = ArrayList<View>(4)
    private val layoutThumbs = ArrayList<LockWidgetsThumbnailView>(4)
    private val layoutLabels = ArrayList<TextView>(4)

    private var slotStrip: LinearLayout? = null
    private var slotPickHead: TextView? = null
    private val slotHolders = ArrayList<SlotHolder>(6)
    private val pickerHolders = LinkedHashMap<String, PickerHolder>()

    private val positionSegments = ArrayList<TextView>(2)
    private var positionNote: TextView? = null

    private val tintSegments = ArrayList<TextView>(2)
    private var opacityValue: TextView? = null
    private var opacityHint: TextView? = null
    private var opacitySlider: LockWidgetsOpacitySlider? = null
    private val sizeSegments = ArrayList<TextView>(3)
    private var materialSwatch: LockWidgetsMaterialSwatchView? = null
    private var materialTitle: TextView? = null

    private var hideAodRow: View? = null
    private var hideAodSwitch: LockWidgetsSwitchView? = null
    private var secureRow: View? = null
    private var secureSwitch: LockWidgetsSwitchView? = null
    private var hapticsRow: View? = null
    private var hapticsSwitch: LockWidgetsSwitchView? = null

    private val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val ctx = context ?: return
                if (LockWidgetsStore.read(ctx) != currentState) {
                    refresh(animateSwitches = false)
                }
            }
        }

    private val menuProvider =
        object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                val ctx = context ?: return
                val btn =
                    TextView(ctx).apply {
                        setText(R.string.lockscreen_widgets_reset)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                        typeface = ui.typeface(700)
                        setTextColor(ui.accent)
                        gravity = Gravity.CENTER
                        minHeight = ui.dp(40f)
                        val pad = ui.dp(12f)
                        setPadding(pad, 0, pad, 0)
                        background = ui.textButtonBackground()
                        isClickable = true
                        isFocusable = true
                        setOnClickListener {
                            selectedSlot = 0
                            LockWidgetsStore.resetAll(ctx)
                            refresh(animateSwitches = true)
                        }
                    }
                val item = menu.add(Menu.NONE, MENU_RESET, Menu.NONE, R.string.lockscreen_widgets_reset)
                item.actionView = btn
                item.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                if (menuItem.itemId == MENU_RESET) {
                    val ctx = context ?: return false
                    selectedSlot = 0
                    LockWidgetsStore.resetAll(ctx)
                    refresh(animateSwitches = true)
                    return true
                }
                return false
            }
        }

    override fun getMetricsCategory(): Int = MetricsEvent.VIEW_UNKNOWN

    override fun onCreate(icicle: Bundle?) {
        super.onCreate(icicle)
        selectedSlot = icicle?.getInt(STATE_SELECTED_SLOT, 0) ?: 0
        ui = LockWidgetsUi(requireContext())
        addPreferencesFromResource(R.xml.remixer_lock_widgets)
        bindCards()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_SELECTED_SLOT, selectedSlot)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setDivider(null)
        setDividerHeight(0)
        activity?.addMenuProvider(menuProvider, viewLifecycleOwner, Lifecycle.State.RESUMED)

        val header = setPinnedHeaderView(R.layout.remixer_lock_widgets_stage)
        view.findViewById<ViewGroup>(android.R.id.list_container)?.clipChildren = true
        bindStageHeader(header)
        refresh(animateSwitches = false)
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
        refresh(animateSwitches = false)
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
        stagePhone?.setOnSlotSelected(null)
        stagePhone = null
        legendLayoutValue = null
        legendSlotsValue = null
        legendPosValue = null
        stageMaterialChip = null
        super.onDestroyView()
    }

    private fun bindStageHeader(header: View) {
        val stageCard = header.findViewById<View>(R.id.lw_stage_card)
        stageCard.background = ui.stageBackground()
        stageCard.clipToOutline = true

        stagePhone =
            header.findViewById<LockWidgetsStageView>(R.id.lw_stage_phone).apply {
                setOnSlotSelected { slot ->
                    val st = currentState ?: return@setOnSlotSelected
                    if (slot in 0 until st.slotCount && slot != selectedSlot) {
                        selectedSlot = slot
                        refresh(animateSwitches = false)
                    }
                }
            }

        for (id in intArrayOf(
            R.id.lw_legend_layout_label,
            R.id.lw_legend_slots_label,
            R.id.lw_legend_pos_label,
        )) {
            header.findViewById<TextView>(id).typeface = ui.typeface(800)
        }
        legendLayoutValue =
            header.findViewById<TextView>(R.id.lw_legend_layout_value).apply {
                typeface = ui.typeface(700)
            }
        legendSlotsValue =
            header.findViewById<TextView>(R.id.lw_legend_slots_value).apply {
                typeface = ui.typeface(700)
            }
        legendPosValue =
            header.findViewById<TextView>(R.id.lw_legend_pos_value).apply {
                typeface = ui.typeface(700)
            }
        stageMaterialChip =
            header.findViewById<TextView>(R.id.lw_stage_material_chip).apply {
                typeface = ui.typeface(700)
                background = ui.stageChipBackground()
                setCompoundDrawablesRelativeWithIntrinsicBounds(ui.stageDot(), null, null, null)
            }
    }

    private fun bindCards() {
        disableableCards.clear()
        bindMasterCard()
        bindLayoutCard()
        bindSlotsCard()
        bindPositionCard()
        bindLookCard()
        bindBehaviourCard()
        bindFooter()
    }

    private fun bindMasterCard() {
        val pref = findPreference<LayoutPreference>(LockWidgetsStore.KEY_ENABLED) ?: return
        val pill = pref.findViewById<LinearLayout>(R.id.lw_master_pill)
        val label = pref.findViewById<TextView>(R.id.lw_master_label)
        val sw = pref.findViewById<LockWidgetsSwitchView>(R.id.lw_master_switch)

        pill.background = ui.masterPillBackground()
        pill.accessibilityDelegate = LockWidgetsUi.SWITCH
        label.typeface = ui.typeface(750)
        label.setTextColor(LockWidgetsUi.selectedList(ui.onAccent, ui.text))
        sw.applyTheme(ui, invertedMaster = true)
        pill.setOnClickListener {
            val st = currentState ?: LockWidgetsStore.read(requireContext())
            LockWidgetsStore.putInt(
                requireContext(),
                LockWidgetsStore.KEY_ENABLED,
                if (st.enabled) 0 else 1,
            )
            refresh(animateSwitches = true)
        }

        masterPill = pill
        masterSwitch = sw
    }

    private fun bindLayoutCard() {
        val pref = findPreference<LayoutPreference>(LockWidgetsStore.KEY_LAYOUT) ?: return
        val ctx = requireContext()
        val card = pref.findViewById<LinearLayout>(R.id.lw_layout_card)
        styleCardHeader(card, R.id.lw_layout_title, R.id.lw_layout_subtitle)
        disableableCards.add(card)

        val deck = pref.findViewById<LinearLayout>(R.id.lw_layout_deck)
        deck.removeAllViews()
        layoutColumns.clear()
        layoutThumbs.clear()
        layoutLabels.clear()

        val layouts =
            intArrayOf(
                LockWidgetsGeometry.LAYOUT_CIRCLES,
                LockWidgetsGeometry.LAYOUT_PILLS,
                LockWidgetsGeometry.LAYOUT_PILLS_CIRCLES,
                LockWidgetsGeometry.LAYOUT_GRID,
            )

        for (i in layouts.indices) {
            val layoutId = layouts[i]
            val column =
                LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    clipChildren = false
                    clipToPadding = false
                    isClickable = true
                    isFocusable = true
                    accessibilityDelegate = LockWidgetsUi.RADIO
                    setOnClickListener {
                        if (currentState?.enabled != true) return@setOnClickListener
                        LockWidgetsStore.putInt(ctx, LockWidgetsStore.KEY_LAYOUT, layoutId)
                        val maxSlots = LockWidgetsGeometry.slotCountForLayout(layoutId)
                        if (selectedSlot >= maxSlots) {
                            selectedSlot = maxSlots - 1
                        }
                        refresh(animateSwitches = false)
                    }
                }
            val colLp =
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (i > 0) marginStart = ui.dp(8f)
                }

            val ringWrap =
                FrameLayout(ctx).apply {
                    background = ui.thumbnailRingBackground()
                    val pad = ui.dp(5f)
                    setPadding(pad, pad, pad, pad)
                }
            val thumb =
                LockWidgetsThumbnailView(ctx).apply {
                    layoutMode = layoutId
                }
            ringWrap.addView(
                thumb,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
            column.addView(
                ringWrap,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )

            val nameView =
                TextView(ctx).apply {
                    text = LockWidgetsStore.layoutName(ctx, layoutId)
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    typeface = ui.typeface(650)
                    setTextColor(LockWidgetsUi.selectedList(ui.text, ui.muted))
                    maxLines = 2
                }
            val labelLp =
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    topMargin = ui.dp(6f)
                }
            column.addView(nameView, labelLp)
            deck.addView(column, colLp)

            layoutColumns.add(column)
            layoutThumbs.add(thumb)
            layoutLabels.add(nameView)
        }
    }

    private fun bindSlotsCard() {
        val pref = findPreference<LayoutPreference>(LockWidgetsStore.KEY_MAIN) ?: return
        val card = pref.findViewById<LinearLayout>(R.id.lw_slots_card)
        styleCardHeader(card, R.id.lw_slots_title, R.id.lw_slots_subtitle)
        disableableCards.add(card)

        slotStrip = pref.findViewById(R.id.lw_slot_strip)
        slotPickHead =
            pref.findViewById<TextView>(R.id.lw_slot_pick_head).apply {
                typeface = ui.typeface(700)
                setTextColor(ui.text)
            }

        for (id in intArrayOf(R.id.lw_group_toggles, R.id.lw_group_launchers)) {
            pref.findViewById<TextView>(id).apply {
                typeface = ui.typeface(800)
                setTextColor(ui.muted)
                alpha = 0.85f
            }
        }

        pickerHolders.clear()
        buildPickerGrid(pref.findViewById(R.id.lw_deck_toggles), LockWidgetsStore.TOGGLES)
        buildPickerGrid(pref.findViewById(R.id.lw_deck_launchers), LockWidgetsStore.LAUNCHERS)
    }

    private fun buildPickerGrid(
        container: LinearLayout,
        entries: List<LockWidgetsStore.WidgetEntry>,
    ) {
        val ctx = requireContext()
        container.removeAllViews()
        var row: LinearLayout? = null
        val columns = 4
        for (i in entries.indices) {
            if (i % columns == 0) {
                row =
                    LinearLayout(ctx).apply {
                        orientation = LinearLayout.HORIZONTAL
                        clipChildren = false
                        clipToPadding = false
                    }
                val rowLp =
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    ).apply {
                        if (i > 0) topMargin = ui.dp(14f)
                    }
                container.addView(row, rowLp)
            }
            val entry = entries[i]
            val item =
                LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    clipChildren = false
                    clipToPadding = false
                    isClickable = true
                    isFocusable = true
                    accessibilityDelegate = LockWidgetsUi.RADIO
                    setOnClickListener {
                        val st = currentState ?: return@setOnClickListener
                        if (!st.enabled) return@setOnClickListener
                        if (entry.id == "media" && st.nowBarShowsMusic) return@setOnClickListener
                        LockWidgetsStore.pickWidgetForSlot(ctx, st.slots, selectedSlot, entry.id)
                        refresh(animateSwitches = false)
                    }
                }
            val itemLp =
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (i % columns > 0) marginStart = ui.dp(4f)
                }

            val circleSize = ui.dp(54f)
            val iconFrame =
                FrameLayout(ctx).apply {
                    clipChildren = false
                    clipToPadding = false
                    background = ui.pickerCircleBackground()
                }
            val iconDrawable = LockWidgetIcons.createDrawable(entry.iconKey, ui.dp(22f))
            val iconView =
                ImageView(ctx).apply {
                    setImageDrawable(iconDrawable)
                    scaleType = ImageView.ScaleType.CENTER
                }
            iconFrame.addView(
                iconView,
                FrameLayout.LayoutParams(ui.dp(22f), ui.dp(22f), Gravity.CENTER),
            )

            val badgeSize = ui.dp(17f)
            val badgeView =
                TextView(ctx).apply {
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                    typeface = ui.typeface(800)
                    fontFeatureSettings = "tnum"
                    setTextColor(ui.text)
                    background = ui.badgeBackground(selected = false)
                    visibility = View.GONE
                }
            val badgeLp =
                FrameLayout.LayoutParams(badgeSize, badgeSize, Gravity.TOP or Gravity.END).apply {
                    topMargin = ui.dp(1f)
                    marginEnd = ui.dp(1f)
                }
            iconFrame.addView(badgeView, badgeLp)
            item.addView(iconFrame, LinearLayout.LayoutParams(circleSize, circleSize))

            val labelView =
                TextView(ctx).apply {
                    setText(entry.labelRes)
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    typeface = ui.typeface(650)
                    setTextColor(LockWidgetsUi.selectedList(ui.text, ui.muted))
                    maxLines = 2
                }
            item.addView(
                labelView,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    topMargin = ui.dp(4f)
                },
            )

            var captionView: TextView? = null
            if (entry.id == "media") {
                captionView =
                    TextView(ctx).apply {
                        setText(R.string.lockscreen_widgets_media_disabled)
                        gravity = Gravity.CENTER
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                        typeface = ui.typeface(500)
                        setTextColor(ui.muted)
                        visibility = View.GONE
                    }
                item.addView(
                    captionView,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    ).apply {
                        topMargin = ui.dp(2f)
                    },
                )
            }

            row?.addView(item, itemLp)
            pickerHolders[entry.id] =
                PickerHolder(item, iconFrame, iconView, badgeView, labelView, captionView)
        }
        val rem = entries.size % columns
        if (rem != 0 && row != null) {
            for (s in rem until columns) {
                val spacer = View(ctx)
                val lp =
                    LinearLayout.LayoutParams(0, 1, 1f).apply {
                        marginStart = ui.dp(4f)
                    }
                row.addView(spacer, lp)
            }
        }
    }

    private fun bindPositionCard() {
        val pref = findPreference<LayoutPreference>(LockWidgetsStore.KEY_POSITION) ?: return
        val ctx = requireContext()
        val card = pref.findViewById<LinearLayout>(R.id.lw_position_card)
        styleCardHeader(card, R.id.lw_position_title, R.id.lw_position_subtitle)
        disableableCards.add(card)

        val track = pref.findViewById<LinearLayout>(R.id.lw_position_segments)
        track.background = ui.trackBackground(99f)
        track.removeAllViews()
        positionSegments.clear()

        val hasUdfps = LockWidgetsStore.read(ctx).hasUdfps
        val secondLabel =
            ctx.getString(
                if (hasUdfps) {
                    R.string.lockscreen_widgets_position_fingerprint
                } else {
                    R.string.lockscreen_widgets_position_lock_icon
                }
            )
        val labels =
            arrayOf(ctx.getString(R.string.lockscreen_widgets_position_clock), secondLabel)
        for (i in labels.indices) {
            val posVal = i
            val btn =
                ui.segmentPill(ctx, labels[i]).apply {
                    setOnClickListener {
                        if (currentState?.enabled != true) return@setOnClickListener
                        LockWidgetsStore.putInt(ctx, LockWidgetsStore.KEY_POSITION, posVal)
                        refresh(animateSwitches = false)
                    }
                }
            val lp =
                LinearLayout.LayoutParams(0, ui.dp(38f), 1f).apply {
                    if (i > 0) marginStart = ui.dp(4f)
                }
            track.addView(btn, lp)
            positionSegments.add(btn)
        }

        positionNote =
            pref.findViewById<TextView>(R.id.lw_position_note).apply {
                setTextColor(ui.muted)
            }
    }

    private fun bindLookCard() {
        val pref = findPreference<LayoutPreference>("lockscreen_widgets_look") ?: return
        val ctx = requireContext()
        val card = pref.findViewById<LinearLayout>(R.id.lw_look_card)
        styleCardHeader(card, R.id.lw_look_title, R.id.lw_look_subtitle)
        disableableCards.add(card)

        for (id in intArrayOf(R.id.lw_tint_label, R.id.lw_opacity_label, R.id.lw_size_label)) {
            pref.findViewById<TextView>(id).apply {
                typeface = ui.typeface(650)
                setTextColor(ui.text)
            }
        }

        val tintTrack = pref.findViewById<LinearLayout>(R.id.lw_tint_segments)
        tintTrack.background = ui.trackBackground(99f)
        tintTrack.removeAllViews()
        tintSegments.clear()
        val tintLabels =
            arrayOf(
                ctx.getString(R.string.lockscreen_widgets_tint_monet),
                ctx.getString(R.string.lockscreen_widgets_tint_neutral),
            )
        for (i in tintLabels.indices) {
            val tintVal = i
            val btn =
                ui.segmentPill(ctx, tintLabels[i]).apply {
                    setOnClickListener {
                        if (currentState?.enabled != true) return@setOnClickListener
                        LockWidgetsStore.putInt(ctx, LockWidgetsStore.KEY_TINT, tintVal)
                        refresh(animateSwitches = false)
                    }
                }
            val lp =
                LinearLayout.LayoutParams(0, ui.dp(38f), 1f).apply {
                    if (i > 0) marginStart = ui.dp(4f)
                }
            tintTrack.addView(btn, lp)
            tintSegments.add(btn)
        }

        opacityValue =
            pref.findViewById<TextView>(R.id.lw_opacity_value).apply {
                typeface = ui.typeface(550)
                setTextColor(ui.muted)
            }
        opacityHint =
            pref.findViewById<TextView>(R.id.lw_opacity_hint).apply {
                setTextColor(ui.muted)
            }
        opacitySlider =
            pref.findViewById<LockWidgetsOpacitySlider>(R.id.lw_opacity_slider).apply {
                applyTheme(ui)
                setOnValueChanged { value ->
                    if (currentState?.enabled != true) return@setOnValueChanged
                    LockWidgetsStore.putInt(ctx, LockWidgetsStore.KEY_TRANSPARENCY, value)
                    refresh(animateSwitches = false)
                }
            }

        val sizeTrack = pref.findViewById<LinearLayout>(R.id.lw_size_segments)
        sizeTrack.background = ui.trackBackground(99f)
        sizeTrack.removeAllViews()
        sizeSegments.clear()
        val sizeLabels =
            arrayOf(
                ctx.getString(R.string.lockscreen_widgets_size_s),
                ctx.getString(R.string.lockscreen_widgets_size_m),
                ctx.getString(R.string.lockscreen_widgets_size_l),
            )
        for (i in sizeLabels.indices) {
            val sizeVal = i
            val btn =
                ui.segmentPill(ctx, sizeLabels[i]).apply {
                    setOnClickListener {
                        if (currentState?.enabled != true) return@setOnClickListener
                        LockWidgetsStore.putInt(ctx, LockWidgetsStore.KEY_SIZE, sizeVal)
                        refresh(animateSwitches = false)
                    }
                }
            val lp =
                LinearLayout.LayoutParams(0, ui.dp(38f), 1f).apply {
                    if (i > 0) marginStart = ui.dp(4f)
                }
            sizeTrack.addView(btn, lp)
            sizeSegments.add(btn)
        }

        val materialRow = pref.findViewById<View>(R.id.lw_material_row)
        materialRow.background = ui.trackBackground(18f)
        materialSwatch = pref.findViewById(R.id.lw_material_swatch)
        materialTitle =
            pref.findViewById<TextView>(R.id.lw_material_title).apply {
                typeface = ui.typeface(650)
                setTextColor(ui.text)
            }
        pref.findViewById<TextView>(R.id.lw_material_summary).setTextColor(ui.muted)
    }

    private fun bindBehaviourCard() {
        val pref = findPreference<LayoutPreference>("lockscreen_widgets_behaviour") ?: return
        val ctx = requireContext()
        val card = pref.findViewById<LinearLayout>(R.id.lw_behaviour_card)
        styleCardHeader(card, R.id.lw_behaviour_title, R.id.lw_behaviour_subtitle)
        disableableCards.add(card)

        pref.findViewById<View>(R.id.lw_divider_1).setBackgroundColor(ui.divider)
        pref.findViewById<View>(R.id.lw_divider_2).setBackgroundColor(ui.divider)

        hideAodRow =
            bindSwitchRow(
                pref,
                R.id.lw_row_hide_aod,
                R.id.lw_hide_aod_title,
                R.id.lw_hide_aod_summary,
                R.id.lw_switch_hide_aod,
            ) {
                val st = currentState ?: return@bindSwitchRow
                if (!st.enabled) return@bindSwitchRow
                LockWidgetsStore.putInt(ctx, LockWidgetsStore.KEY_HIDE_AOD, if (st.hideAod) 0 else 1)
                refresh(animateSwitches = true)
            }
        hideAodSwitch = pref.findViewById(R.id.lw_switch_hide_aod)

        secureRow =
            bindSwitchRow(
                pref,
                R.id.lw_row_secure,
                R.id.lw_secure_title,
                R.id.lw_secure_summary,
                R.id.lw_switch_secure,
            ) {
                val st = currentState ?: return@bindSwitchRow
                if (!st.enabled) return@bindSwitchRow
                LockWidgetsStore.putInt(ctx, LockWidgetsStore.KEY_SECURE, if (st.secure) 0 else 1)
                refresh(animateSwitches = true)
            }
        secureSwitch = pref.findViewById(R.id.lw_switch_secure)

        hapticsRow =
            bindSwitchRow(
                pref,
                R.id.lw_row_haptics,
                R.id.lw_haptics_title,
                R.id.lw_haptics_summary,
                R.id.lw_switch_haptics,
            ) {
                val st = currentState ?: return@bindSwitchRow
                if (!st.enabled) return@bindSwitchRow
                LockWidgetsStore.putInt(ctx, LockWidgetsStore.KEY_HAPTICS, if (st.haptics) 0 else 1)
                refresh(animateSwitches = true)
            }
        hapticsSwitch = pref.findViewById(R.id.lw_switch_haptics)
    }

    private fun bindSwitchRow(
        pref: LayoutPreference,
        rowId: Int,
        titleId: Int,
        summaryId: Int,
        switchId: Int,
        onToggle: () -> Unit,
    ): View {
        val row = pref.findViewById<View>(rowId)
        row.background = ui.rowRipple()
        row.accessibilityDelegate = LockWidgetsUi.SWITCH
        row.setOnClickListener { onToggle() }
        pref.findViewById<TextView>(titleId).apply {
            typeface = ui.typeface(650)
            setTextColor(ui.text)
        }
        pref.findViewById<TextView>(summaryId).setTextColor(ui.muted)
        pref.findViewById<LockWidgetsSwitchView>(switchId).applyTheme(ui, invertedMaster = false)
        return row
    }

    private fun bindFooter() {
        val pref = findPreference<LayoutPreference>("lockscreen_widgets_footer") ?: return
        pref.findViewById<TextView>(R.id.lw_footer_text).setTextColor(ui.muted)
    }

    private fun styleCardHeader(card: View, titleId: Int, subtitleId: Int) {
        card.background = ui.cardBackground()
        card.findViewById<TextView>(titleId).apply {
            typeface = ui.typeface(750)
            setTextColor(ui.text)
        }
        card.findViewById<TextView>(subtitleId).setTextColor(ui.muted)
    }

    private fun refresh(animateSwitches: Boolean) {
        val ctx = context ?: return
        val st = LockWidgetsStore.read(ctx)
        currentState = st
        if (selectedSlot >= st.slotCount) {
            selectedSlot = (st.slotCount - 1).coerceAtLeast(0)
        }

        val specs = LockWidgetsStore.previewSpecs(ctx, st)
        val activeCount = st.activeSlotCount()
        val hasVisibleRow = st.enabled && activeCount > 0

        stagePhone?.bind(st, selectedSlot)
        legendLayoutValue?.text = LockWidgetsStore.layoutName(ctx, st.layout)
        legendSlotsValue?.text =
            if (st.enabled) {
                ctx.getString(R.string.lockscreen_widgets_slots_count, activeCount, st.slotCount)
            } else {
                ctx.getString(R.string.lockscreen_widgets_off)
            }
        legendPosValue?.text =
            when {
                !hasVisibleRow -> ctx.getString(R.string.lockscreen_widgets_row_hidden)
                st.placedUnderClock -> ctx.getString(R.string.lockscreen_widgets_row_under_clock)
                st.hasUdfps -> ctx.getString(R.string.lockscreen_widgets_row_above_fingerprint)
                else -> ctx.getString(R.string.lockscreen_widgets_row_above_lock_icon)
            }
        val matName = LockWidgetsStore.materialName(ctx, st.material)
        stageMaterialChip?.text = matName

        masterPill?.isSelected = st.enabled
        masterSwitch?.setChecked(st.enabled, animateSwitches)

        val cardAlpha = if (st.enabled) 1f else 0.42f
        for (card in disableableCards) {
            card.alpha = cardAlpha
        }

        for (i in layoutColumns.indices) {
            val selected = i == st.layout
            layoutColumns[i].isSelected = selected
            layoutColumns[i].isEnabled = st.enabled
            layoutThumbs[i].specs = specs
            layoutThumbs[i].tintMode = st.tint
            layoutThumbs[i].placedUnderClock = st.placedUnderClock
            layoutThumbs[i].smallClock = st.placedUnderClock
            layoutLabels[i].isSelected = selected
        }

        renderSlotStrip(ctx, st)
        renderSlotPicker(ctx, st)

        for (i in positionSegments.indices) {
            positionSegments[i].isSelected = i == st.position
            positionSegments[i].isEnabled = st.enabled
        }
        positionNote?.setText(
            when {
                st.placedUnderClock && st.hasUdfps -> R.string.lockscreen_widgets_position_note_clock_fp
                st.placedUnderClock -> R.string.lockscreen_widgets_position_note_clock_lock
                st.hasUdfps -> R.string.lockscreen_widgets_position_note_fp
                else -> R.string.lockscreen_widgets_position_note_lock
            }
        )

        for (i in tintSegments.indices) {
            tintSegments[i].isSelected = i == st.tint
            tintSegments[i].isEnabled = st.enabled
        }
        val isSolid = st.material == GlassSettings.MATERIAL_SOLID
        opacityValue?.text =
            if (isSolid) {
                ctx.getString(R.string.lockscreen_widgets_opacity_opaque)
            } else {
                ctx.getString(R.string.lockscreen_widgets_opacity_percent, st.opacity)
            }
        opacityHint?.setText(
            if (isSolid) {
                R.string.lockscreen_widgets_opacity_solid_summary
            } else {
                R.string.lockscreen_widgets_opacity_summary
            }
        )
        opacitySlider?.setValue(st.opacity)
        opacitySlider?.isEnabled = st.enabled && !isSolid

        for (i in sizeSegments.indices) {
            sizeSegments[i].isSelected = i == st.size
            sizeSegments[i].isEnabled = st.enabled
        }
        materialSwatch?.setMaterial(st.material)
        materialTitle?.text = ctx.getString(R.string.lockscreen_widgets_material_title, matName)

        hideAodRow?.isSelected = st.hideAod
        hideAodRow?.isEnabled = st.enabled
        hideAodSwitch?.setChecked(st.hideAod, animateSwitches)

        secureRow?.isSelected = st.secure
        secureRow?.isEnabled = st.enabled
        secureSwitch?.setChecked(st.secure, animateSwitches)

        hapticsRow?.isSelected = st.haptics
        hapticsRow?.isEnabled = st.enabled
        hapticsSwitch?.setChecked(st.haptics, animateSwitches)
    }

    private fun renderSlotStrip(ctx: Context, st: LockWidgetsStore.State) {
        if (slotStrip == null) return
        if (lastSlotStripLayout != st.layout || slotHolders.size != st.slotCount) {
            rebuildSlotStrip(ctx, st.layout)
        }
        for (i in 0 until st.slotCount) {
            val holder = slotHolders.getOrNull(i) ?: continue
            val id = st.slots[i]
            val empty = id.isEmpty() || id == "none"
            val selected = i == selectedSlot
            val label =
                if (empty) {
                    ctx.getString(R.string.lockscreen_widgets_slot_empty)
                } else {
                    LockWidgetsStore.labelFor(ctx, id)
                }
            holder.root.isEnabled = st.enabled
            holder.root.isClickable = st.enabled
            holder.root.isFocusable = st.enabled
            holder.root.isSelected = selected
            holder.root.isActivated = empty && !selected
            holder.root.contentDescription =
                ctx.getString(R.string.lockscreen_widgets_slot_a11y, i + 1, label)

            holder.badge.isSelected = selected

            val iconKey = if (empty) "plus" else LockWidgetsStore.iconKeyFor(id)
            if (holder.lastIconKey != iconKey) {
                holder.lastIconKey = iconKey
                holder.icon.setImageDrawable(LockWidgetIcons.createDrawable(iconKey, ui.dp(19f)))
            }
            holder.icon.drawable?.setTint(if (empty && !selected) ui.muted else ui.text)

            holder.label?.let { tv ->
                tv.text = label
                tv.setTextColor(if (empty && !selected) ui.muted else ui.text)
            }
        }
    }

    private fun rebuildSlotStrip(ctx: Context, layout: Int) {
        val strip = slotStrip ?: return
        strip.removeAllViews()
        slotHolders.clear()
        lastSlotStripLayout = layout

        val slotCount = LockWidgetsGeometry.slotCountForLayout(layout)
        val pillSlots = ArrayList<Int>(4)
        val circleSlots = ArrayList<Int>(6)
        for (i in 0 until slotCount) {
            if (LockWidgetsGeometry.isPillSlot(layout, i)) {
                pillSlots.add(i)
            } else {
                circleSlots.add(i)
            }
        }

        val holdersBySlot = arrayOfNulls<SlotHolder>(slotCount)
        val pillRows = pillSlots.chunked(2)
        for (rowIdx in pillRows.indices) {
            val row =
                LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    clipChildren = false
                    clipToPadding = false
                }
            val rowLp =
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    if (rowIdx > 0) topMargin = ui.dp(8f)
                }
            val rowItems = pillRows[rowIdx]
            for (c in rowItems.indices) {
                val slotIndex = rowItems[c]
                val holder = createPillSlotHolder(ctx, slotIndex)
                holdersBySlot[slotIndex] = holder
                val lp =
                    LinearLayout.LayoutParams(0, ui.dp(48f), 1f).apply {
                        if (c > 0) marginStart = ui.dp(8f)
                    }
                row.addView(holder.root, lp)
            }
            strip.addView(row, rowLp)
        }

        if (circleSlots.isNotEmpty()) {
            val row =
                LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    clipChildren = false
                    clipToPadding = false
                }
            val rowLp =
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    if (pillRows.isNotEmpty()) topMargin = ui.dp(8f)
                }
            val gapDp = if (circleSlots.size >= 6) 6f else 8f
            val sizeDp = if (circleSlots.size >= 6) 44f else 48f
            for (c in circleSlots.indices) {
                val slotIndex = circleSlots[c]
                val holder = createCircleSlotHolder(ctx, slotIndex)
                holdersBySlot[slotIndex] = holder
                val lp =
                    LinearLayout.LayoutParams(ui.dp(sizeDp), ui.dp(sizeDp)).apply {
                        if (c > 0) marginStart = ui.dp(gapDp)
                    }
                row.addView(holder.root, lp)
            }
            strip.addView(row, rowLp)
        }

        for (holder in holdersBySlot) {
            if (holder != null) {
                slotHolders.add(holder)
            }
        }
    }

    private fun createPillSlotHolder(ctx: Context, slotIndex: Int): SlotHolder {
        val num =
            TextView(ctx).apply {
                text = (slotIndex + 1).toString()
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                typeface = ui.typeface(800)
                fontFeatureSettings = "tnum"
                setTextColor(LockWidgetsUi.selectedList(ui.onAccent, ui.text))
                background = ui.slotBadgeBackground()
            }
        val iconView =
            ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.CENTER
            }
        val textView =
            TextView(ctx).apply {
                isSingleLine = true
                ellipsize = TextUtils.TruncateAt.END
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                typeface = ui.typeface(650)
            }
        val root =
            LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                accessibilityDelegate = LockWidgetsUi.RADIO
                background = ui.slotBackground()
                setPadding(ui.dp(10f), 0, ui.dp(12f), 0)
                setOnClickListener {
                    if (currentState?.enabled != true) return@setOnClickListener
                    selectedSlot = slotIndex
                    refresh(animateSwitches = false)
                }
                addView(num, LinearLayout.LayoutParams(ui.dp(22f), ui.dp(22f)))
                addView(
                    iconView,
                    LinearLayout.LayoutParams(ui.dp(19f), ui.dp(19f)).apply {
                        marginStart = ui.dp(8f)
                    },
                )
                addView(
                    textView,
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = ui.dp(8f)
                    },
                )
            }
        return SlotHolder(root, num, iconView, textView)
    }

    private fun createCircleSlotHolder(ctx: Context, slotIndex: Int): SlotHolder {
        val iconView =
            ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.CENTER
            }
        val num =
            TextView(ctx).apply {
                text = (slotIndex + 1).toString()
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                typeface = ui.typeface(800)
                fontFeatureSettings = "tnum"
                setTextColor(LockWidgetsUi.selectedList(ui.onAccent, ui.text))
                background = ui.slotBadgeBackground()
            }
        val badgeSize = ui.dp(17f)
        val badgeLp =
            FrameLayout.LayoutParams(badgeSize, badgeSize, Gravity.TOP or Gravity.END).apply {
                topMargin = -ui.dp(3f)
                marginEnd = -ui.dp(3f)
            }
        val root =
            FrameLayout(ctx).apply {
                clipChildren = false
                clipToPadding = false
                accessibilityDelegate = LockWidgetsUi.RADIO
                background = ui.slotBackground()
                setOnClickListener {
                    if (currentState?.enabled != true) return@setOnClickListener
                    selectedSlot = slotIndex
                    refresh(animateSwitches = false)
                }
                addView(iconView, FrameLayout.LayoutParams(ui.dp(19f), ui.dp(19f), Gravity.CENTER))
                addView(num, badgeLp)
            }
        return SlotHolder(root, num, iconView, null)
    }

    private fun renderSlotPicker(ctx: Context, st: LockWidgetsStore.State) {
        val currentId = st.slots[selectedSlot]
        val currentEmpty = currentId.isEmpty() || currentId == "none"
        val nameForHead =
            if (currentEmpty) {
                ctx.getString(R.string.lockscreen_widgets_slot_empty_lower)
            } else {
                LockWidgetsStore.labelFor(ctx, currentId)
            }
        val prefix = ctx.getString(R.string.lockscreen_widgets_slot_prefix, selectedSlot + 1)
        val suffix = ctx.getString(R.string.lockscreen_widgets_slot_pick_suffix, nameForHead)
        val ssb = SpannableStringBuilder(prefix).append(suffix)
        ssb.setSpan(
            ForegroundColorSpan(ui.muted),
            prefix.length,
            ssb.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        ssb.setSpan(
            TypefaceSpan(ui.typeface(550)),
            prefix.length,
            ssb.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        slotPickHead?.text = ssb

        val slotCount = st.slotCount
        for ((id, holder) in pickerHolders) {
            val isMediaDisabled = id == "media" && st.nowBarShowsMusic
            val isSelected = if (id == "none") currentEmpty else id == currentId
            val assignedAt = if (id == "none") -1 else st.slots.indexOf(id)
            val showBadge =
                !isMediaDisabled && assignedAt in 0 until slotCount && assignedAt != selectedSlot

            holder.root.isSelected = isSelected && !isMediaDisabled
            holder.root.isEnabled = st.enabled && !isMediaDisabled
            holder.root.alpha = if (isMediaDisabled) 0.42f else 1f
            holder.circle.isSelected = isSelected && !isMediaDisabled
            holder.label.isSelected = isSelected && !isMediaDisabled
            holder.icon.drawable?.setTint(
                if (isSelected && !isMediaDisabled) ui.onAccent else ui.text
            )
            if (showBadge) {
                holder.badge.text = (assignedAt + 1).toString()
                holder.badge.visibility = View.VISIBLE
            } else {
                holder.badge.visibility = View.GONE
            }
            holder.caption?.visibility = if (isMediaDisabled) View.VISIBLE else View.GONE
        }
    }

    private data class SlotHolder(
        val root: View,
        val badge: TextView,
        val icon: ImageView,
        val label: TextView?,
        var lastIconKey: String? = null,
    )

    private data class PickerHolder(
        val root: View,
        val circle: View,
        val icon: ImageView,
        val badge: TextView,
        val label: TextView,
        val caption: TextView?,
    )

    companion object {
        private const val MENU_RESET = 1001
        private const val STATE_SELECTED_SLOT = "selected_slot"
    }
}
