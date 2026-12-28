/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.resurrection.settings.transitions;

import android.animation.ValueAnimator;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.icu.text.NumberFormat;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;
import androidx.core.widget.NestedScrollView;

import com.android.internal.policy.RrAnimationStyle;
import com.android.settings.R;
import com.android.settingslib.collapsingtoolbar.CollapsingToolbarBaseActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.slider.Slider;

import com.resurrection.settings.charging.ChargingUi;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.IntConsumer;

public class TransitionsActivity extends CollapsingToolbarBaseActivity {
    private static final int COLUMNS = 3;
    private static final int APPEAR = 0;
    private static final int SPEED_STEP = 5;
    private static final String[] IN = {RrAnimationStyle.WINDOW, RrAnimationStyle.TOAST_IN,
            RrAnimationStyle.POWER_IN};
    private static final String[] OUT = {RrAnimationStyle.WINDOW_EXIT, RrAnimationStyle.TOAST_OUT,
            RrAnimationStyle.POWER_OUT};
    private static final String[] SPEED = {RrAnimationStyle.WINDOW_SPEED,
            RrAnimationStyle.TOAST_SPEED, RrAnimationStyle.POWER_SPEED};
    private static final int[][] ORDER = {
            {RrAnimationStyle.DEFAULT, RrAnimationStyle.PIXEL_DISSOLVE, RrAnimationStyle.FRACTURE,
                    RrAnimationStyle.LIQUID_PEEL, RrAnimationStyle.GRAVITY_WELL,
                    RrAnimationStyle.PRISM_SHIFT, RrAnimationStyle.DOMINO,
                    RrAnimationStyle.INK_BLEED, RrAnimationStyle.TIME_ECHO, RrAnimationStyle.FADE,
                    RrAnimationStyle.ZOOM, RrAnimationStyle.SLIDE, RrAnimationStyle.ROTATION,
                    RrAnimationStyle.FLIP, RrAnimationStyle.BOUNCE},
            {RrAnimationStyle.DEFAULT, RrAnimationStyle.PIXEL_DISSOLVE, RrAnimationStyle.FRACTURE,
                    RrAnimationStyle.LIQUID_PEEL, RrAnimationStyle.GRAVITY_WELL,
                    RrAnimationStyle.PRISM_SHIFT, RrAnimationStyle.DOMINO,
                    RrAnimationStyle.INK_BLEED, RrAnimationStyle.TIME_ECHO, RrAnimationStyle.FADE,
                    RrAnimationStyle.SLIDE, RrAnimationStyle.ZOOM, RrAnimationStyle.BOUNCE},
            {RrAnimationStyle.DEFAULT, RrAnimationStyle.PIXEL_DISSOLVE, RrAnimationStyle.FRACTURE,
                    RrAnimationStyle.LIQUID_PEEL, RrAnimationStyle.GRAVITY_WELL,
                    RrAnimationStyle.PRISM_SHIFT, RrAnimationStyle.DOMINO,
                    RrAnimationStyle.INK_BLEED, RrAnimationStyle.TIME_ECHO, RrAnimationStyle.FADE,
                    RrAnimationStyle.ZOOM, RrAnimationStyle.SLIDE, RrAnimationStyle.ROTATION,
                    RrAnimationStyle.BOUNCE}};
    private static final int[] NAMES = {R.string.transitions_style_default,
            R.string.transitions_style_rotation, R.string.transitions_style_flip,
            R.string.transitions_style_zoom, R.string.transitions_style_slide,
            R.string.transitions_style_fade, R.string.transitions_style_bounce,
            R.string.transitions_style_pixel_dissolve, R.string.transitions_style_fracture,
            R.string.transitions_style_liquid_peel, R.string.transitions_style_gravity_well,
            R.string.transitions_style_prism_shift, R.string.transitions_style_domino,
            R.string.transitions_style_ink_bleed, R.string.transitions_style_time_echo};
    private static final int[] SUMMARIES = {R.string.transitions_style_default_summary,
            R.string.transitions_style_rotation_summary, R.string.transitions_style_flip_summary,
            R.string.transitions_style_zoom_summary, R.string.transitions_style_slide_summary,
            R.string.transitions_style_fade_summary, R.string.transitions_style_bounce_summary,
            R.string.transitions_style_pixel_dissolve_summary,
            R.string.transitions_style_fracture_summary,
            R.string.transitions_style_liquid_peel_summary,
            R.string.transitions_style_gravity_well_summary,
            R.string.transitions_style_prism_shift_summary,
            R.string.transitions_style_domino_summary,
            R.string.transitions_style_ink_bleed_summary,
            R.string.transitions_style_time_echo_summary};
    private static final int[] TABS = {R.string.transitions_tab_windows,
            R.string.transitions_tab_toasts, R.string.transitions_tab_power};
    private static final int[] PREVIEWS = {R.string.transitions_preview_windows,
            R.string.transitions_preview_toasts, R.string.transitions_preview_power};
    private static final int[] NOTES = {R.string.transitions_windows_note,
            R.string.transitions_toasts_note};
    private static final int[] ACTIONS = {RrAnimationStyle.DEFAULT, RrAnimationStyle.ZOOM,
            RrAnimationStyle.FADE};
    private static final int[] ACTION_LABELS = {R.string.transitions_style_default,
            R.string.transitions_action_scale, R.string.transitions_style_fade};
    private static final int[] ACTION_VALUES = {R.string.transitions_action_default_value,
            R.string.transitions_action_scale_value, R.string.transitions_action_fade_value};

    private static final class State {
        boolean on;
        int[] in = new int[IN.length];
        int[] out = new int[IN.length];
        int[] speed = new int[IN.length];
        int action;

        State copy() {
            State state = new State();
            state.on = on;
            state.in = in.clone();
            state.out = out.clone();
            state.speed = speed.clone();
            state.action = action;
            return state;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof State)) {
                return false;
            }
            State s = (State) o;
            return on == s.on && action == s.action && Arrays.equals(in, s.in)
                    && Arrays.equals(out, s.out) && Arrays.equals(speed, s.speed);
        }

        @Override
        public int hashCode() {
            return Objects.hash(on, action, Arrays.hashCode(in), Arrays.hashCode(out),
                    Arrays.hashCode(speed));
        }
    }

    private static final class Tile {
        final View view;
        final TransitionsTileView preview;
        final int style;

        Tile(View view, int style) {
            this.view = view;
            this.style = style;
            preview = view.findViewById(R.id.transitions_tile_preview);
        }
    }

    private final ArrayList<Tile> mTiles = new ArrayList<>();
    private final TransitionsScene mScene = new TransitionsScene();
    private final NumberFormat mNumbers = NumberFormat.getInstance();
    private final Choreographer.FrameCallback mFrame = this::frame;
    private final BroadcastReceiver mSaverReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            update();
        }
    };
    private final View[] mDirections = new View[2];
    private final TextView[] mDirectionNames = new TextView[2];
    private ChargingUi mUi;
    private TransitionsFx mFx;
    private TransitionsFx.Page mMini;
    private TransitionsFx.Page mMiniHome;
    private PowerManager mPower;
    private NestedScrollView mScroll;
    private View mSlot;
    private View mPin;
    private View mPinBlock;
    private View mStage;
    private View mMaster;
    private View mTabs;
    private View mRows;
    private View mReplay;
    private View mAction;
    private View mSaver;
    private View mNoteRow;
    private TransitionsStageView mPreview;
    private TransitionsSwitchView mSwitch;
    private GridLayout mDeck;
    private Slider mSpeed;
    private MaterialButton mApply;
    private TextView mSlow;
    private TextView mPaused;
    private TextView mDeckTitle;
    private TextView mBoth;
    private TextView mSummary;
    private TextView mSpeedValue;
    private TextView mActionValue;
    private TextView mNote;
    private TextView[] mTabOptions;
    private TextView[] mActionOptions;
    private int mAccent;
    private int mInk;
    private int mSurface;
    private int mMuted;
    private int mRipple;
    private int mTab;
    private int mDirection;
    private int mDeckTab = -1;
    private boolean mKick;
    private boolean mResumed;
    private boolean mPosted;
    private State mState;
    private State mApplied;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.remixer_transitions);
        mScroll = findViewById(R.id.transitions_scroll);
        mScroll.setNestedScrollingEnabled(false);
        setTitle(R.string.transitions_title);
        mUi = new ChargingUi(this);
        mAccent = RrAnimationStyle.accent(this);
        mInk = TransitionsArt.ink(mAccent);
        mFx = new TransitionsFx(this);
        mPower = getSystemService(PowerManager.class);
        mNumbers.setMinimumFractionDigits(1);
        mNumbers.setMaximumFractionDigits(2);
        mApplied = read();
        mState = mApplied.copy();
        if (savedInstanceState != null) {
            restore(savedInstanceState);
        }

        mStage = findViewById(R.id.transitions_stage);
        mStage.setBackground(mUi.stage());
        mStage.setClipToOutline(true);
        mSurface = MaterialColors.getColor(mStage,
                com.google.android.material.R.attr.colorSurfaceContainerHigh);
        mMuted = MaterialColors.getColor(mStage,
                com.google.android.material.R.attr.colorOnSurfaceVariant);
        mRipple = MaterialColors.getColor(mStage, androidx.appcompat.R.attr.colorControlHighlight);
        final int text = MaterialColors.getColor(mStage,
                com.google.android.material.R.attr.colorOnSurface);
        final int outline = MaterialColors.getColor(mStage,
                com.google.android.material.R.attr.colorOutline);
        final int track = MaterialColors.getColor(mStage,
                com.google.android.material.R.attr.colorSurfaceContainerHighest);
        final int page = MaterialColors.getColor(this, android.R.attr.colorBackground,
                Color.BLACK);
        final ColorStateList accent = ColorStateList.valueOf(mAccent);
        final ColorStateList ripple = ColorStateList.valueOf(mRipple);

        mSlot = findViewById(R.id.transitions_slot);
        mPin = findViewById(R.id.transitions_pin);
        mPinBlock = findViewById(R.id.transitions_pin_block);
        mPinBlock.setBackgroundColor(page);
        findViewById(R.id.transitions_pin_fade).setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {page, ColorUtils.setAlphaComponent(page, 0)}));
        mScroll.setOnScrollChangeListener(
                (NestedScrollView.OnScrollChangeListener) (v, x, y, oldX, oldY) -> pin());
        findViewById(R.id.transitions_content).addOnLayoutChangeListener(
                (v, l, t, r, b, oldL, oldT, oldR, oldB) -> pin());

        mMaster = findViewById(R.id.transitions_master);
        mMaster.setBackground(pill(mAccent, mSurface, 32));
        ((TextView) findViewById(R.id.transitions_master_label)).setTextColor(
                selected(mInk, text));
        mMaster.setOnClickListener(v -> {
            mState.on = !mState.on;
            update();
        });
        mMaster.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(Switch.class.getName());
                info.setCheckable(true);
                info.setChecked(mState.on);
            }
        });
        mSwitch = findViewById(R.id.transitions_master_switch);
        mSwitch.setColors(mInk, track, mAccent, outline);

        mTabs = findViewById(R.id.transitions_tabs);
        mTabOptions = segment(R.id.transitions_tabs, TABS, 22, 44, 18, 14, i -> {
            mTab = i;
            mKick = true;
        });

        mPreview = findViewById(R.id.transitions_preview);
        mPreview.bind(mFx, mScene);
        LinearLayout directions = findViewById(R.id.transitions_directions);
        directions.setBackground(mUi.shape(0x5C000000, 0x29FFFFFF, 25, 1));
        LayoutInflater inflater = LayoutInflater.from(directions.getContext());
        final ColorStateList onStage = selected(mInk, Color.WHITE);
        for (int i = 0; i < mDirections.length; i++) {
            View option = inflater.inflate(R.layout.remixer_transitions_direction, directions,
                    false);
            if (i > 0) {
                ((LinearLayout.LayoutParams) option.getLayoutParams()).setMarginStart(dp(4));
            }
            option.setBackground(pill(mAccent, Color.TRANSPARENT, 22));
            TextView label = option.findViewById(R.id.transitions_direction_label);
            label.setText(i == APPEAR ? R.string.transitions_appear
                    : R.string.transitions_disappear);
            label.setTextColor(onStage);
            mDirectionNames[i] = option.findViewById(R.id.transitions_direction_name);
            mDirectionNames[i].setTextColor(onStage);
            final int direction = i;
            option.setOnClickListener(v -> {
                mDirection = direction;
                mKick = true;
                update();
            });
            directions.addView(option);
            mDirections[i] = option;
        }
        mReplay = findViewById(R.id.transitions_replay);
        mReplay.setBackground(new RippleDrawable(ripple,
                mUi.shape(0x4D000000, 0x40FFFFFF, 22, 1), null));
        mReplay.setOnClickListener(v -> {
            mKick = true;
            update();
        });
        mSlow = findViewById(R.id.transitions_slow);
        StateListDrawable slow = new StateListDrawable();
        slow.addState(new int[] {android.R.attr.state_selected},
                mUi.shape(ColorUtils.setAlphaComponent(mUi.glow, 0x99), mAccent, 18, 1));
        slow.addState(new int[0], mUi.shape(0x4D000000, 0x40FFFFFF, 18, 1));
        mSlow.setBackground(new RippleDrawable(ripple, slow, mUi.shape(Color.BLACK, 0, 18, 0)));
        mSlow.setOnClickListener(v -> {
            mScene.slow = !mScene.slow;
            mKick = true;
            update();
        });
        mPaused = findViewById(R.id.transitions_paused);
        mPaused.setBackground(mUi.shape(0x80000000, 0x40FFFFFF, 18, 1));
        Drawable pause = getDrawable(R.drawable.transitions_ic_pause);
        pause.setBounds(0, 0, dp(18), dp(18));
        mPaused.setCompoundDrawablesRelative(pause, null, null, null);

        mRows = findViewById(R.id.transitions_rows);
        mDeckTitle = findViewById(R.id.transitions_deck_title);
        mDeckTitle.setTextColor(readable(mAccent, page));
        mBoth = findViewById(R.id.transitions_both);
        mBoth.setBackground(new RippleDrawable(ripple, mUi.shape(mSurface, 0, 18, 0), null));
        mBoth.setTextColor(new ColorStateList(
                new int[][] {{android.R.attr.state_enabled}, {}},
                new int[] {readable(mAccent, mSurface), outline}));
        mBoth.setOnClickListener(v -> {
            final int style = mDirection == APPEAR ? mState.in[mTab] : mState.out[mTab];
            mState.in[mTab] = style;
            mState.out[mTab] = style;
            update();
        });
        mSummary = findViewById(R.id.transitions_effect_summary);
        mDeck = findViewById(R.id.transitions_deck);
        final float density = mUi.density;
        final int miniW = Math.round(62 * density);
        final int miniH = Math.round(96 * density);
        final TransitionsArt art = mFx.art();
        mMini = mFx.page(miniW, miniH, (c, w, h) -> art.mini(c, w, h, 9 * density));
        mMiniHome = mFx.page(miniW, miniH, (c, w, h) -> art.miniHome(c, w, h, 9 * density));

        mSpeedValue = findViewById(R.id.transitions_speed_value);
        mSpeed = findViewById(R.id.transitions_speed);
        mSpeed.setTrackActiveTintList(accent);
        mSpeed.setThumbTintList(accent);
        mSpeed.setTrackInactiveTintList(ColorStateList.valueOf(track));
        mSpeed.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) {
                mState.speed[mTab] = Math.round(value);
                update();
            }
        });

        mAction = findViewById(R.id.transitions_action);
        mActionValue = findViewById(R.id.transitions_action_value);
        mActionOptions = segment(R.id.transitions_action_group, ACTION_LABELS, 18, 40, 14, 13,
                i -> mState.action = ACTIONS[i]);

        mSaver = findViewById(R.id.transitions_saver);
        mSaver.setBackground(mUi.shape(mSurface, 0, 20, 0));
        ((ImageView) findViewById(R.id.transitions_saver_icon)).setImageTintList(accent);
        mNoteRow = findViewById(R.id.transitions_note_row);
        mNote = findViewById(R.id.transitions_note);

        mApply = findViewById(R.id.transitions_apply);
        mApply.setOnClickListener(v -> apply());

        mScene.reset(SystemClock.uptimeMillis());
        mFx.acquire(this::redraw);
    }

    @Override
    protected void onResume() {
        super.onResume();
        mResumed = true;
        mScene.reduce = !ValueAnimator.areAnimatorsEnabled();
        registerReceiver(mSaverReceiver,
                new IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                Context.RECEIVER_NOT_EXPORTED);
        update();
    }

    @Override
    protected void onPause() {
        mResumed = false;
        mPosted = false;
        Choreographer.getInstance().removeFrameCallback(mFrame);
        unregisterReceiver(mSaverReceiver);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        mFx.release();
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("on", mState.on);
        outState.putIntArray("in", mState.in);
        outState.putIntArray("out", mState.out);
        outState.putIntArray("speed", mState.speed);
        outState.putInt("action", mState.action);
        outState.putInt("tab", mTab);
        outState.putInt("direction", mDirection);
        outState.putBoolean("slow", mScene.slow);
    }

    private void restore(Bundle state) {
        mState.on = state.getBoolean("on");
        mState.in = state.getIntArray("in");
        mState.out = state.getIntArray("out");
        mState.speed = state.getIntArray("speed");
        mState.action = state.getInt("action");
        mTab = state.getInt("tab");
        mDirection = state.getInt("direction");
        mScene.slow = state.getBoolean("slow");
    }

    private int dp(float value) {
        return Math.round(value * mUi.density);
    }

    private void pin() {
        mPin.setTranslationY(Math.max(0, mSlot.getTop() - mScroll.getScrollY()));
    }

    private static int readable(int color, int background) {
        int end = ColorUtils.calculateLuminance(background) < 0.4 ? Color.WHITE : Color.BLACK;
        int result = color;
        for (float mix = 0.1f; mix < 1
                && ColorUtils.calculateContrast(result, background) < 3.5; mix += 0.1f) {
            result = ColorUtils.blendARGB(color, end, mix);
        }
        return result;
    }

    private Drawable pill(int on, int off, float radius) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_selected}, mUi.shape(on, 0, radius, 0));
        states.addState(new int[0], mUi.shape(off, 0, radius, 0));
        return new RippleDrawable(ColorStateList.valueOf(mRipple), states,
                mUi.shape(Color.BLACK, 0, radius, 0));
    }

    private static ColorStateList selected(int on, int off) {
        return new ColorStateList(new int[][] {{android.R.attr.state_selected}, {}},
                new int[] {on, off});
    }

    private TextView[] segment(int id, int[] labels, float radius, int height, float optionRadius,
            int textSize, IntConsumer pick) {
        LinearLayout row = findViewById(id);
        int gap = dp(4);
        row.setPadding(gap, gap, gap, gap);
        row.setBackground(mUi.shape(mSurface, 0, radius, 0));
        Typeface face = Typeface.create(Typeface.DEFAULT, 600, false);
        ColorStateList ink = selected(mInk, mMuted);
        TextView[] options = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            TextView option = new TextView(row.getContext());
            option.setText(labels[i]);
            option.setGravity(Gravity.CENTER);
            option.setSingleLine(true);
            option.setEllipsize(TextUtils.TruncateAt.END);
            option.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSize);
            option.setTypeface(face);
            option.setTextColor(ink);
            option.setPadding(gap, 0, gap, 0);
            option.setBackground(pill(mAccent, Color.TRANSPARENT, optionRadius));
            option.setClickable(true);
            option.setFocusable(true);
            int index = i;
            option.setOnClickListener(v -> {
                pick.accept(index);
                update();
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(height), 1f);
            if (i > 0) {
                params.setMarginStart(gap);
            }
            row.addView(option, params);
            options[i] = option;
        }
        return options;
    }

    private static void select(TextView[] options, int value, boolean enabled) {
        for (int i = 0; i < options.length; i++) {
            options[i].setSelected(i == value);
            options[i].setEnabled(enabled);
        }
    }

    private void deck() {
        mDeck.removeAllViews();
        mTiles.clear();
        LayoutInflater inflater = LayoutInflater.from(mDeck.getContext());
        ColorStateList ink = selected(Color.WHITE, mMuted);
        int picked = mFx.art().tone(0.5f, 0.15f);
        int gap = dp(5);
        int[] order = ORDER[mTab];
        for (int i = 0; i < order.length; i++) {
            final int style = order[i];
            View view = inflater.inflate(R.layout.remixer_transitions_tile, mDeck, false);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(i / COLUMNS), GridLayout.spec(i % COLUMNS, 1f));
            params.width = 0;
            params.height = dp(140);
            params.setMargins(gap, gap, gap, gap);
            view.setLayoutParams(params);
            StateListDrawable states = new StateListDrawable();
            states.addState(new int[] {android.R.attr.state_selected},
                    mUi.shape(picked, mAccent, 20, 2));
            states.addState(new int[0], mUi.shape(mSurface, 0, 20, 0));
            view.setBackground(new RippleDrawable(ColorStateList.valueOf(mRipple), states,
                    mUi.shape(Color.BLACK, 0, 20, 0)));
            TextView name = view.findViewById(R.id.transitions_tile_name);
            name.setText(NAMES[style]);
            name.setTextColor(ink);
            Tile tile = new Tile(view, style);
            tile.preview.getLayoutParams().width = mMini.bitmap.getWidth();
            tile.preview.getLayoutParams().height = mMini.bitmap.getHeight();
            tile.preview.bind(mFx, mScene, mMini, mMiniHome, style, i);
            view.setOnClickListener(v -> {
                if (mDirection == APPEAR) {
                    mState.in[mTab] = style;
                } else {
                    mState.out[mTab] = style;
                }
                mKick = true;
                update();
            });
            mDeck.addView(view);
            mTiles.add(tile);
        }
    }

    private void update() {
        final boolean on = mState.on;
        final boolean saver = mPower.isPowerSaveMode();
        final int in = mState.in[mTab];
        final int out = mState.out[mTab];
        final int current = mDirection == APPEAR ? in : out;
        final int speed = mState.speed[mTab];
        final float alpha = on ? 1f : 0.45f;

        mMaster.setSelected(on);
        mSwitch.setChecked(on, true);
        mStage.setAlpha(alpha);
        mTabs.setAlpha(alpha);
        mRows.setAlpha(alpha);
        select(mTabOptions, mTab, on);
        for (int i = 0; i < mDirections.length; i++) {
            mDirections[i].setSelected(i == mDirection);
            mDirections[i].setEnabled(on);
            mDirectionNames[i].setText(NAMES[i == APPEAR ? in : out]);
        }
        mReplay.setEnabled(on);
        mSlow.setSelected(mScene.slow);
        mSlow.setEnabled(on);
        mPaused.setVisibility(saver && on ? View.VISIBLE : View.GONE);
        mPreview.setContentDescription(getString(PREVIEWS[mTab], getString(NAMES[in]),
                getString(NAMES[out])));

        if (mDeckTab != mTab) {
            mDeckTab = mTab;
            deck();
        }
        for (Tile tile : mTiles) {
            tile.view.setSelected(tile.style == current);
            tile.view.setEnabled(on);
        }
        mDeckTitle.setText(mDirection == APPEAR ? R.string.transitions_appear_effect
                : R.string.transitions_disappear_effect);
        mSummary.setText(SUMMARIES[current]);
        mBoth.setEnabled(on && in != out);
        mSpeed.setEnabled(on);
        if (mSpeed.getValue() != speed) {
            mSpeed.setValue(speed);
        }
        mSpeedValue.setText(getString(R.string.transitions_speed_value,
                mNumbers.format(speed / 100.0)));
        int action = 0;
        for (int i = 0; i < ACTIONS.length; i++) {
            if (ACTIONS[i] == mState.action) {
                action = i;
            }
        }
        mAction.setVisibility(mTab == TransitionsFx.POWER ? View.VISIBLE : View.GONE);
        select(mActionOptions, action, on);
        mActionValue.setText(ACTION_VALUES[action]);
        mSaver.setVisibility(saver ? View.VISIBLE : View.GONE);
        mNoteRow.setVisibility(mTab < NOTES.length ? View.VISIBLE : View.GONE);
        if (mTab < NOTES.length) {
            mNote.setText(NOTES[mTab]);
        }
        boolean pending = !mState.equals(mApplied);
        mApply.setEnabled(pending);
        mApply.setText(pending ? R.string.charging_apply : R.string.charging_applied);
        mApply.setBackgroundTintList(ColorStateList.valueOf(pending ? mAccent : mSurface));
        mApply.setTextColor(pending ? mInk : mMuted);

        mScene.on = on;
        mScene.saver = saver;
        mScene.surface = mTab;
        mScene.direction = mDirection;
        mScene.styleIn = in;
        mScene.styleOut = out;
        mScene.speed = speed;
        mPreview.setSlice(mTab == TransitionsFx.TOASTS, true);
        if (mKick) {
            mKick = false;
            mScene.kick(SystemClock.uptimeMillis());
        }
        redraw();
    }

    private void redraw() {
        mPreview.invalidate();
        for (Tile tile : mTiles) {
            tile.preview.invalidate();
        }
        schedule();
    }

    private void schedule() {
        if (mPosted || !mResumed) {
            return;
        }
        mPosted = true;
        Choreographer.getInstance().postFrameCallback(mFrame);
    }

    private void frame(long frameTimeNanos) {
        mPosted = false;
        final long now = SystemClock.uptimeMillis();
        mPreview.tick(now);
        final float first = mScroll.getScrollY() + mPin.getTranslationY() + mPinBlock.getHeight();
        final int last = mScroll.getScrollY() + mScroll.getHeight();
        final int origin = mRows.getTop() + mDeck.getTop();
        for (Tile tile : mTiles) {
            final int top = origin + tile.view.getTop();
            if (top + tile.view.getHeight() > first && top < last) {
                tile.preview.tick(now);
            }
        }
        if (!mScene.still(now)) {
            schedule();
        }
    }

    private State read() {
        State state = new State();
        state.on = Settings.Secure.getIntForUser(getContentResolver(), RrAnimationStyle.ENABLED, 0,
                UserHandle.USER_CURRENT) == 1;
        for (int i = 0; i < IN.length; i++) {
            state.in[i] = RrAnimationStyle.configuredStyle(this, IN[i]);
            state.out[i] = RrAnimationStyle.configuredStyle(this, OUT[i]);
            state.speed[i] = RrAnimationStyle.MIN_SPEED + Math.round(
                    (RrAnimationStyle.configuredSpeed(this, SPEED[i]) - RrAnimationStyle.MIN_SPEED)
                            / (float) SPEED_STEP) * SPEED_STEP;
        }
        state.action = RrAnimationStyle.configuredStyle(this, RrAnimationStyle.POWER_ACTION);
        return state;
    }

    private void apply() {
        ContentResolver cr = getContentResolver();
        int user = UserHandle.USER_CURRENT;
        for (int i = 0; i < IN.length; i++) {
            boolean in = mState.in[i] != mApplied.in[i];
            if (in) {
                Settings.Secure.putIntForUser(cr, IN[i], mState.in[i], user);
            }
            if (mState.out[i] != mApplied.out[i] || (in && i == TransitionsFx.WINDOWS)) {
                Settings.Secure.putIntForUser(cr, OUT[i], mState.out[i], user);
            }
            if (mState.speed[i] != mApplied.speed[i]) {
                Settings.Secure.putIntForUser(cr, SPEED[i], mState.speed[i], user);
            }
        }
        if (mState.action != mApplied.action) {
            Settings.Secure.putIntForUser(cr, RrAnimationStyle.POWER_ACTION, mState.action, user);
        }
        if (mState.on != mApplied.on) {
            Settings.Secure.putIntForUser(cr, RrAnimationStyle.ENABLED, mState.on ? 1 : 0, user);
        }
        mApplied = mState.copy();
        update();
    }
}
