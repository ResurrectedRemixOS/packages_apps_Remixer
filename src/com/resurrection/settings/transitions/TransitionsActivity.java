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
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.icu.text.NumberFormat;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.UserHandle;
import android.provider.Settings;
import android.view.Choreographer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;
import androidx.core.widget.NestedScrollView;

import com.android.internal.policy.RrAnimationStyle;
import com.android.settings.R;
import com.android.settingslib.collapsingtoolbar.CollapsingToolbarBaseActivity;
import com.android.settingslib.utils.ThreadUtils;

import com.google.android.material.slider.Slider;

import com.resurrection.settings.glass.GlassPreviewView;
import com.resurrection.settings.lockwidgets.LockWidgetsSwitchView;
import com.resurrection.settings.lockwidgets.LockWidgetsUi;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntConsumer;

public class TransitionsActivity extends CollapsingToolbarBaseActivity {
    private static final int COLUMNS = 3;
    private static final int APPEAR = 0;
    private static final int DISAPPEAR = 1;
    private static final int SPEED_STEP = 5;
    private static final int PINNED_STAGE_MIN_HEIGHT_DP = 700;
    private static final int STAGE_SIDE_DP = 198;
    private static final float OFF_ALPHA = 0.42f;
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
    private static final int[] SIDES = {R.id.transitions_appear, R.id.transitions_disappear};
    private static final int[] SIDE_LABELS = {R.string.transitions_appear,
            R.string.transitions_disappear};
    private static final int[] DECK_TITLES = {R.string.transitions_appear_effect,
            R.string.transitions_disappear_effect};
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

        int[] side(int direction) {
            return direction == APPEAR ? in : out;
        }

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
    private final View[] mSides = new View[SIDES.length];
    private final TextView[] mSideNames = new TextView[SIDES.length];
    private LockWidgetsUi mUi;
    private TransitionsFx mFx;
    private TransitionsFx.Page mMini;
    private TransitionsFx.Page mMiniHome;
    private PowerManager mPower;
    private NestedScrollView mScroll;
    private View mStage;
    private View mStageSides;
    private View mPlayback;
    private View mMaster;
    private View mRows;
    private View mReplay;
    private View mAction;
    private View mSaver;
    private TransitionsStageView mPreview;
    private LockWidgetsSwitchView mSwitch;
    private GridLayout mDeck;
    private Slider mSpeed;
    private TextView mSlow;
    private TextView mPaused;
    private TextView mStageSpeed;
    private TextView mDeckTitle;
    private TextView mBoth;
    private TextView mSummary;
    private TextView mSpeedName;
    private TextView mSpeedValue;
    private TextView mActionValue;
    private TextView mApply;
    private TextView mNote;
    private TextView[] mTabOptions;
    private TextView[] mActionOptions;
    private int mTab;
    private int mDirection;
    private int mDeckTab = -1;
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
        mFx = new TransitionsFx(this);
        mUi = mFx.ui();
        mPower = getSystemService(PowerManager.class);
        mNumbers.setMinimumFractionDigits(1);
        mNumbers.setMaximumFractionDigits(2);
        mApplied = read();
        mState = mApplied.copy();
        if (savedInstanceState != null) {
            restore(savedInstanceState);
        }
        bindStage();
        bindRows();
        mScene.reset(SystemClock.uptimeMillis());
        mFx.acquire(this::redraw);
        loadWallpaper();
    }

    private void bindStage() {
        final Configuration config = getResources().getConfiguration();
        mStage = findViewById(R.id.transitions_stage);
        mStage.setBackground(mUi.stageBackground());
        if (config.screenHeightDp < PINNED_STAGE_MIN_HEIGHT_DP) {
            ((ViewGroup) mStage.getParent()).removeView(mStage);
            this.<ViewGroup>findViewById(R.id.transitions_content).addView(mStage, 0);
        }
        final int phoneWidth = Math.max(90, config.screenWidthDp - STAGE_SIDE_DP);
        if (phoneWidth < 162) {
            final ViewGroup.LayoutParams phone =
                    mStage.findViewById(R.id.transitions_phone).getLayoutParams();
            phone.width = mUi.dp(phoneWidth);
            phone.height = mUi.dp(phoneWidth * 344f / 162f);
        }
        mPreview = mStage.findViewById(R.id.transitions_preview);
        mPreview.bind(mFx, mScene);
        mPaused = mStage.findViewById(R.id.transitions_paused);

        mStageSides = mStage.findViewById(R.id.transitions_sides);
        for (int i = 0; i < SIDES.length; i++) {
            final int direction = i;
            final View side = mStage.findViewById(SIDES[i]);
            side.setBackground(mUi.deckBackground(0x57000000, 0x12FFFFFF, Color.WHITE));
            side.setAccessibilityDelegate(LockWidgetsUi.RADIO);
            side.setOnClickListener(v -> {
                mDirection = direction;
                play(direction);
            });
            side.<TextView>findViewById(R.id.transitions_direction_label).setText(SIDE_LABELS[i]);
            mSides[i] = side;
            mSideNames[i] = side.findViewById(R.id.transitions_direction_name);
        }
        mStageSpeed = mStage.findViewById(R.id.transitions_stage_speed);

        mPlayback = mStage.findViewById(R.id.transitions_playback);
        mReplay = mStage.findViewById(R.id.transitions_replay);
        mReplay.setBackground(mUi.roundButtonBackground(0xFF171717, Color.WHITE));
        mReplay.setAccessibilityDelegate(LockWidgetsUi.BUTTON);
        mReplay.setOnClickListener(v -> play(mDirection));
        mSlow = mStage.findViewById(R.id.transitions_slow);
        mSlow.setBackground(mUi.chipBackground(Color.WHITE, 0x4DFFFFFF));
        mSlow.setTextColor(LockWidgetsUi.selectedList(mUi.getOnAccent(), Color.WHITE));
        mSlow.setAccessibilityDelegate(LockWidgetsUi.SWITCH);
        mSlow.setOnClickListener(v -> {
            mScene.slow = !mScene.slow;
            play(mDirection);
        });

        final View remix = mStage.findViewById(R.id.transitions_remix);
        remix.setBackground(mUi.accentButtonBackground());
        remix.setAccessibilityDelegate(LockWidgetsUi.BUTTON);
        remix.setOnClickListener(v -> remix());
        remix.<ImageView>findViewById(R.id.transitions_remix_icon).setImageTintList(
                ColorStateList.valueOf(mUi.getOnAccent()));
        remix.<TextView>findViewById(R.id.transitions_remix_label).setTextColor(
                mUi.getOnAccent());
    }

    private void bindRows() {
        final ColorStateList accent = ColorStateList.valueOf(mUi.getAccent());
        mMaster = findViewById(R.id.transitions_master);
        mMaster.setBackground(mUi.masterPillBackground());
        mMaster.setAccessibilityDelegate(LockWidgetsUi.SWITCH);
        mMaster.setOnClickListener(v -> {
            mState.on = !mState.on;
            update();
        });
        this.<TextView>findViewById(R.id.transitions_master_label).setTextColor(
                LockWidgetsUi.selectedList(mUi.getOnAccent(), mUi.getText()));
        mSwitch = findViewById(R.id.transitions_master_switch);
        mSwitch.applyTheme(mUi, true);

        mRows = findViewById(R.id.transitions_rows);
        mTabOptions = options(R.id.transitions_tabs, TABS, false, i -> {
            mTab = i;
            play(mDirection);
        });

        mDeckTitle = findViewById(R.id.transitions_deck_title);
        mBoth = findViewById(R.id.transitions_both);
        mBoth.setBackground(mUi.chipBackground());
        mBoth.setAccessibilityDelegate(LockWidgetsUi.BUTTON);
        mBoth.setOnClickListener(v -> {
            mState.side(1 - mDirection)[mTab] = mState.side(mDirection)[mTab];
            update();
        });
        mSummary = findViewById(R.id.transitions_effect_summary);
        mDeck = findViewById(R.id.transitions_deck);
        mMini = mFx.page(mUi.dp(62), mUi.dp(96),
                (c, w, h) -> mFx.art().mini(c, w, h, mUi.dpF(9)));
        mMiniHome = miniHome();

        findViewById(R.id.transitions_speed_card).setBackground(mUi.cardBackground());
        mSpeedName = findViewById(R.id.transitions_speed_name);
        mSpeedValue = findViewById(R.id.transitions_speed_value);
        mSpeed = findViewById(R.id.transitions_speed);
        mSpeed.setTrackActiveTintList(accent);
        mSpeed.setThumbTintList(accent);
        mSpeed.setTrackInactiveTintList(ColorStateList.valueOf(
                ColorUtils.setAlphaComponent(mUi.getText(), 0x1A)));
        mSpeed.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser) {
                mState.speed[mTab] = Math.round(value);
                update();
            }
        });

        mAction = findViewById(R.id.transitions_action);
        findViewById(R.id.transitions_action_card).setBackground(mUi.cardBackground());
        findViewById(R.id.transitions_action_group).setBackground(mUi.trackBackground(23));
        mActionOptions = options(R.id.transitions_action_group, ACTION_LABELS, true, i -> {
            mState.action = ACTIONS[i];
            update();
        });
        mActionValue = findViewById(R.id.transitions_action_value);

        mSaver = findViewById(R.id.transitions_saver);
        mSaver.setBackground(mUi.shape(mUi.getCardBg(), 20));
        this.<ImageView>findViewById(R.id.transitions_saver_icon).setImageTintList(accent);
        mNote = findViewById(R.id.transitions_note);

        final int[] enabled = {android.R.attr.state_enabled};
        final StateListDrawable apply = new StateListDrawable();
        apply.addState(enabled, mUi.shape(mUi.getAccent(), 28));
        apply.addState(new int[0], mUi.shape(mUi.getCardBg(), 28));
        mApply = findViewById(R.id.transitions_apply);
        mApply.setBackground(new RippleDrawable(ColorStateList.valueOf(
                ColorUtils.setAlphaComponent(mUi.getOnAccent(), 0x33)), apply, null));
        mApply.setTextColor(new ColorStateList(new int[][] {enabled, {}},
                new int[] {mUi.getOnAccent(), mUi.getMuted()}));
        mApply.setAccessibilityDelegate(LockWidgetsUi.BUTTON);
        mApply.setOnClickListener(v -> apply());
    }

    private void loadWallpaper() {
        final Context app = getApplicationContext();
        ThreadUtils.postOnBackgroundThread(() -> {
            final Bitmap wallpaper = GlassPreviewView.wallpaper(app);
            ThreadUtils.postOnMainThread(() -> {
                if (wallpaper == null || isDestroyed()) {
                    return;
                }
                mFx.art().setWallpaper(wallpaper);
                mPreview.resetHome();
                mMiniHome = miniHome();
                for (Tile tile : mTiles) {
                    tile.preview.setHome(mMiniHome);
                }
            });
        });
    }

    private TransitionsFx.Page miniHome() {
        return mFx.page(mUi.dp(62), mUi.dp(96),
                (c, w, h) -> mFx.art().miniHome(c, w, h, mUi.dpF(9)));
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

    private TextView[] options(int id, int[] labels, boolean segments, IntConsumer pick) {
        final ViewGroup row = findViewById(id);
        final TextView[] options = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            final CharSequence label = getText(labels[i]);
            final LinearLayout.LayoutParams params;
            if (segments) {
                options[i] = mUi.segmentPill(this, label);
                params = new LinearLayout.LayoutParams(0, mUi.dp(38), 1f);
                params.setMarginStart(i > 0 ? mUi.dp(4) : 0);
            } else {
                options[i] = mUi.chip(this, label);
                params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            options[i].setOnClickListener(v -> pick.accept(index));
            row.addView(options[i], params);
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
        final LayoutInflater inflater = LayoutInflater.from(this);
        final int gap = mUi.dp(5);
        final int[] order = ORDER[mTab];
        for (int i = 0; i < order.length; i++) {
            final int style = order[i];
            final View view = inflater.inflate(R.layout.remixer_transitions_tile, mDeck, false);
            final GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(i / COLUMNS), GridLayout.spec(i % COLUMNS, 1f));
            params.width = 0;
            params.height = mUi.dp(140);
            params.setMargins(gap, gap, gap, gap);
            view.setBackground(mUi.deckBackground());
            view.setAccessibilityDelegate(LockWidgetsUi.RADIO);
            view.setOnClickListener(v -> {
                mState.side(mDirection)[mTab] = style;
                play(mDirection);
            });
            view.<TextView>findViewById(R.id.transitions_tile_name).setText(NAMES[style]);
            final Tile tile = new Tile(view, style);
            tile.preview.bind(mFx, mScene, mMini, mMiniHome, style, i);
            mDeck.addView(view, params);
            mTiles.add(tile);
        }
    }

    private void play(int from) {
        update();
        mScene.kick(SystemClock.uptimeMillis(), from);
    }

    private void remix() {
        for (int side : new int[] {APPEAR, DISAPPEAR}) {
            final int current = mState.side(side)[mTab];
            int next;
            do {
                next = ORDER[mTab][ThreadLocalRandom.current().nextInt(1, ORDER[mTab].length)];
            } while (next == current || (side == DISAPPEAR && next == mState.in[mTab]));
            mState.side(side)[mTab] = next;
        }
        mState.on = true;
        play(APPEAR);
    }

    private void update() {
        final boolean on = mState.on;
        final boolean saver = mPower.isPowerSaveMode();
        final int in = mState.in[mTab];
        final int out = mState.out[mTab];
        final int current = mState.side(mDirection)[mTab];
        final int speed = mState.speed[mTab];
        final String times = getString(R.string.transitions_speed_value,
                mNumbers.format(speed / 100.0));
        final float alpha = on ? 1f : OFF_ALPHA;

        if (mMaster.isSelected() != on) {
            mMaster.setSelected(on);
            mSwitch.setChecked(on, true);
        }
        mStageSides.setAlpha(alpha);
        mPlayback.setAlpha(alpha);
        mRows.setAlpha(alpha);
        for (int i = 0; i < mSides.length; i++) {
            mSides[i].setSelected(i == mDirection);
            mSides[i].setEnabled(on);
            mSideNames[i].setText(NAMES[mState.side(i)[mTab]]);
        }
        mStageSpeed.setText(times);
        mReplay.setEnabled(on);
        mSlow.setSelected(mScene.slow);
        mSlow.setEnabled(on);
        mPaused.setVisibility(saver && on ? View.VISIBLE : View.GONE);
        mPreview.setContentDescription(getString(PREVIEWS[mTab], getString(NAMES[in]),
                getString(NAMES[out])));

        select(mTabOptions, mTab, on);
        if (mDeckTab != mTab) {
            mDeckTab = mTab;
            deck();
        }
        for (Tile tile : mTiles) {
            tile.view.setSelected(tile.style == current);
            tile.view.setEnabled(on);
        }
        mDeckTitle.setText(DECK_TITLES[mDirection]);
        mSummary.setText(SUMMARIES[current]);
        mBoth.setEnabled(on && in != out);
        mBoth.setAlpha(on && in == out ? OFF_ALPHA : 1f);
        mSpeedName.setText(TABS[mTab]);
        mSpeedValue.setText(times);
        mSpeed.setEnabled(on);
        if (mSpeed.getValue() != speed) {
            mSpeed.setValue(speed);
        }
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
        mNote.setVisibility(mTab < NOTES.length ? View.VISIBLE : View.GONE);
        if (mTab < NOTES.length) {
            mNote.setText(NOTES[mTab]);
        }
        final boolean pending = !mState.equals(mApplied);
        mApply.setEnabled(pending);
        mApply.setText(pending ? R.string.charging_apply : R.string.charging_applied);

        mScene.on = on;
        mScene.saver = saver;
        mScene.surface = mTab;
        mScene.direction = mDirection;
        mScene.styleIn = in;
        mScene.styleOut = out;
        mScene.speed = speed;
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
        final int first = mScroll.getScrollY();
        final int last = first + mScroll.getHeight();
        final int origin = mRows.getTop() + mDeck.getTop();
        if (mStage.getParent() != mRows.getParent() || mStage.getBottom() > first) {
            mPreview.tick(now);
        }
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
