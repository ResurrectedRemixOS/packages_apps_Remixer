/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.animations;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.HardwareRenderer;
import android.graphics.RenderNode;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import androidx.core.graphics.ColorUtils;

import com.android.internal.policy.RrAnimationStyle;
import com.android.internal.policy.RrFracture;
import com.android.settings.R;
import com.resurrection.settings.HubPreviewView;

import java.util.Locale;

/** RR's device-independent animation preferences, hosted inside Settings. */
public final class AnimationStudioActivity extends Activity {
    private static final int HOME = -1;
    private static final int WINDOW = 0;
    private static final int TOAST = 1;
    private static final int POWER = 2;
    private static final int[] TITLES = {R.string.rr_anim_window, R.string.rr_anim_toast,
            R.string.rr_anim_power};
    private static final int[] SUMMARIES = {R.string.rr_anim_window_summary,
            R.string.rr_anim_toast_summary, R.string.rr_anim_power_summary};
    private static final int[] NAMES = {R.string.rr_anim_default, R.string.rr_anim_rotation,
            R.string.rr_anim_flip, R.string.rr_anim_zoom, R.string.rr_anim_slide,
            R.string.rr_anim_fade, R.string.rr_anim_bounce, R.string.rr_anim_pixel_dissolve,
            R.string.rr_anim_fracture, R.string.rr_anim_liquid_peel,
            R.string.rr_anim_gravity_well, R.string.rr_anim_prism_shift, R.string.rr_anim_domino,
            R.string.rr_anim_ink_bleed, R.string.rr_anim_time_echo};
    private static final int[] DESCRIPTIONS = {R.string.rr_anim_default_desc,
            R.string.rr_anim_rotation_desc, R.string.rr_anim_flip_desc,
            R.string.rr_anim_zoom_desc, R.string.rr_anim_slide_desc, R.string.rr_anim_fade_desc,
            R.string.rr_anim_bounce_desc, R.string.rr_anim_pixel_dissolve_desc,
            R.string.rr_anim_fracture_desc, R.string.rr_anim_liquid_peel_desc,
            R.string.rr_anim_gravity_well_desc, R.string.rr_anim_prism_shift_desc,
            R.string.rr_anim_domino_desc, R.string.rr_anim_ink_bleed_desc,
            R.string.rr_anim_time_echo_desc};
    private static final String[] IN_KEYS = {RrAnimationStyle.WINDOW, RrAnimationStyle.TOAST_IN,
            RrAnimationStyle.POWER_IN};
    private static final String[] OUT_KEYS = {RrAnimationStyle.WINDOW_EXIT, RrAnimationStyle.TOAST_OUT,
            RrAnimationStyle.POWER_OUT};
    private static final String[] SPEED_KEYS = {RrAnimationStyle.WINDOW_SPEED,
            RrAnimationStyle.TOAST_SPEED, RrAnimationStyle.POWER_SPEED};
    private static final int[] WINDOW_STYLES = {0, 1, 2, 3, 4, 5, 6,
            RrAnimationStyle.PIXEL_DISSOLVE, RrAnimationStyle.FRACTURE,
            RrAnimationStyle.LIQUID_PEEL, RrAnimationStyle.GRAVITY_WELL, RrAnimationStyle.PRISM_SHIFT,
            RrAnimationStyle.DOMINO, RrAnimationStyle.INK_BLEED,
            RrAnimationStyle.TIME_ECHO};
    private static final int[] TOAST_STYLES = {0, 5, 4, 3, 6,
            RrAnimationStyle.PIXEL_DISSOLVE, RrAnimationStyle.FRACTURE,
            RrAnimationStyle.LIQUID_PEEL, RrAnimationStyle.GRAVITY_WELL,
            RrAnimationStyle.PRISM_SHIFT, RrAnimationStyle.DOMINO, RrAnimationStyle.INK_BLEED,
            RrAnimationStyle.TIME_ECHO};
    private static final int[] POWER_STYLES = {0, 5, 3, 4, 1, 6,
            RrAnimationStyle.PIXEL_DISSOLVE, RrAnimationStyle.FRACTURE,
            RrAnimationStyle.LIQUID_PEEL, RrAnimationStyle.GRAVITY_WELL,
            RrAnimationStyle.PRISM_SHIFT, RrAnimationStyle.DOMINO, RrAnimationStyle.INK_BLEED,
            RrAnimationStyle.TIME_ECHO};

    private int mPage = HOME;
    private boolean mExit;
    private int mIn, mOut, mSpeed = 100, mAction;
    private int mSurface, mText, mSubtext, mAccent, mOnAccent;
    private float mAccentHue, mAccentSaturation;
    private boolean mNight;
    private LinearLayout mBody;
    private View mPreview;
    private TextView mSelectedDescription;
    private TextView mSelectedStyleLabel;
    private Animator mRunningPreview;
    private FrameLayout mPageContainer;
    private View mPageRoot;
    private Animator mRunningPage;
    private boolean mPageTransitionPending;
    private boolean mPageBackRegistered;
    private final OnBackInvokedCallback mPageBack = this::onBackPressed;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        mSurface = getColor(com.android.internal.R.color.materialColorSurfaceBright);
        mText = getColor(com.android.internal.R.color.materialColorOnSurface);
        mSubtext = getColor(com.android.internal.R.color.materialColorOnSurfaceVariant);
        android.util.TypedValue accent = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.colorAccent, accent, true);
        mAccent = accent.resourceId != 0 ? getColor(accent.resourceId) : accent.data;
        mOnAccent = ColorUtils.calculateLuminance(mAccent) > 0.45 ? Color.BLACK : Color.WHITE;
        float[] hsl = new float[3];
        ColorUtils.colorToHSL(getColor(android.R.color.system_accent1_500), hsl);
        mAccentHue = hsl[0];
        mAccentSaturation = hsl[1] < 0.12f ? 0f : 1f;
        mNight = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        if (state != null) {
            mPage = state.getInt("page", HOME);
            mExit = state.getBoolean("exit");
            mIn = state.getInt("in");
            mOut = state.getInt("out");
            mSpeed = state.getInt("speed", 100);
            mAction = state.getInt("action");
        }
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("page", mPage);
        state.putBoolean("exit", mExit);
        state.putInt("in", mIn);
        state.putInt("out", mOut);
        state.putInt("speed", mSpeed);
        state.putInt("action", mAction);
    }

    @Override
    public void onBackPressed() {
        if (mPage != HOME) {
            mPage = HOME;
            renderNavigation(false);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (mPageBackRegistered) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(mPageBack);
            mPageBackRegistered = false;
        }
        finishPageTransition();
        super.onDestroy();
    }

    private void updatePageBackCallback() {
        if (mPage != HOME && !mPageBackRegistered) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, mPageBack);
            mPageBackRegistered = true;
        } else if (mPage == HOME && mPageBackRegistered) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(mPageBack);
            mPageBackRegistered = false;
        }
    }

    @Override
    protected void onStop() {
        stopPreview();
        finishPageTransition();
        super.onStop();
    }

    private int dp(float n) {
        return Math.round(n * getResources().getDisplayMetrics().density);
    }

    private LinearLayout vertical() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private RippleDrawable ripple(int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(
                ColorUtils.setAlphaComponent(mText, 38)),
                round(color, radius), round(Color.WHITE, radius));
    }

    /** Same hue-offset palette as Remixer's Everything cards. */
    private int sectionColor(int page, float saturation, float lightness) {
        float offset = page == TOAST ? -38f : page == POWER ? 54f : 8f;
        float hue = (mAccentHue + offset + 360f) % 360f;
        return ColorUtils.HSLToColor(new float[] {
                hue, saturation * mAccentSaturation, lightness});
    }

    private GradientDrawable sectionGradient(int page, float bright, float dark, int radius) {
        GradientDrawable drawable = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {readableCardColor(sectionColor(page, 0.68f, bright)),
                        readableCardColor(sectionColor(page, 0.72f, dark))});
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), ColorUtils.setAlphaComponent(
                sectionColor(page, 0.80f, 0.72f), 30));
        return drawable;
    }

    private int readableCardColor(int color) {
        // Keep light text readable even with vivid yellow/green accent presets.
        while (ColorUtils.calculateContrast(Color.WHITE, color) < 4.5) {
            color = ColorUtils.blendARGB(color, Color.BLACK, 0.12f);
        }
        return color;
    }

    private RippleDrawable sectionRipple(int page) {
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF),
                sectionGradient(page, 0.36f, 0.17f, 26), round(Color.WHITE, 26));
    }

    private int editorSurface() {
        if (mPage == HOME) return mSurface;
        return ColorUtils.blendARGB(mSurface, sectionColor(mPage, 0.70f, 0.48f),
                mNight ? 0.12f : 0.07f);
    }

    private ImageView mark(int color) {
        ImageView image = new ImageView(this);
        image.setImageResource(R.drawable.remixer_rr_mark);
        image.setColorFilter(color);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private ImageButton iconButton(int icon, int description, int fill, int color) {
        ImageButton button = new ImageButton(this);
        button.setImageResource(icon);
        button.setColorFilter(color);
        button.setContentDescription(getString(description));
        button.setBackgroundTintList(null);
        button.setBackground(ripple(fill, 24));
        button.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        button.setPadding(dp(10), dp(10), dp(10), dp(10));
        button.setMinimumWidth(0);
        button.setMinimumHeight(0);
        return button;
    }

    private TextView label(int res, int sp, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(res);
        text.setTextColor(color);
        text.setTextSize(sp);
        if (bold) text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return text;
    }

    private void space(LinearLayout parent, int height) {
        parent.addView(new View(this), new LinearLayout.LayoutParams(1, dp(height)));
    }

    private LinearLayout card() {
        LinearLayout card = vertical();
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        GradientDrawable background = round(editorSurface(), 24);
        background.setStroke(dp(1), ColorUtils.setAlphaComponent(mSubtext, 25));
        card.setBackground(background);
        return card;
    }

    private Button button(int text, boolean filled) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextColor(filled ? mOnAccent : mAccent);
        button.setBackgroundTintList(null);
        button.setBackground(ripple(filled ? mAccent : editorSurface(), 24));
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        return button;
    }

    private void render() {
        renderPage(false, false);
    }

    private void renderNavigation(boolean opening) {
        renderPage(true, opening);
    }

    private void finishPageTransition() {
        mPageTransitionPending = false;
        if (mRunningPage != null) {
            Animator running = mRunningPage;
            mRunningPage = null;
            running.cancel();
        }
        if (mPageContainer != null) {
            for (int i = mPageContainer.getChildCount() - 1; i >= 0; i--) {
                View child = mPageContainer.getChildAt(i);
                if (child != mPageRoot) mPageContainer.removeViewAt(i);
            }
        }
        if (mPageRoot != null) {
            mPageRoot.setRenderEffect(null);
            RrAnimationStyle.applyViewProgress(mPageRoot, RrAnimationStyle.FADE, 1f, true, 0);
        }
    }

    private void renderPage(boolean navigate, boolean opening) {
        finishPageTransition();
        stopPreview();
        updatePageBackCallback();
        mPreview = null;
        mSelectedDescription = null;
        mSelectedStyleLabel = null;
        getWindow().setDecorFitsSystemWindows(false);
        final View previous = mPageRoot;
        LinearLayout root = vertical();
        android.util.TypedValue background = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.colorBackground, background, true);
        root.setBackgroundColor(background.type >= android.util.TypedValue.TYPE_FIRST_COLOR_INT
                && background.type <= android.util.TypedValue.TYPE_LAST_COLOR_INT
                ? background.data : mSurface);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(12), dp(4), dp(16), dp(4));
        ImageButton back = iconButton(R.drawable.rr_anim_ic_back, R.string.rr_anim_back,
                mSurface, mText);
        back.setOnClickListener(v -> onBackPressed());
        toolbar.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(dp(32), dp(25));
        markParams.setMarginStart(dp(12));
        toolbar.addView(mark(mAccent), markParams);
        TextView title = label(mPage == HOME ? R.string.rr_anim_title : TITLES[mPage],
                21, mText, true);
        title.setPaddingRelative(dp(10), 0, 0, 0);
        toolbar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(toolbar);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        FrameLayout container = new FrameLayout(this);
        mBody = vertical();
        mBody.setPadding(dp(16), dp(8), dp(16), dp(24));
        int width = getResources().getConfiguration().screenWidthDp;
        FrameLayout.LayoutParams bodyParams = new FrameLayout.LayoutParams(
                width > 660 ? dp(660) : -1, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        container.addView(mBody, bodyParams);
        scroll.addView(container, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        if (mPage == HOME) renderHome(); else renderEditor();

        if (mPageContainer == null) {
            mPageContainer = new FrameLayout(this) {
                @Override
                public boolean onInterceptTouchEvent(MotionEvent event) {
                    // Do not deliver clicks to the old page while it breaks apart.
                    return mPageTransitionPending || mRunningPage != null
                            || super.onInterceptTouchEvent(event);
                }
            };
            setContentView(mPageContainer);
        }
        mPageRoot = root;
        final int style = navigate ? RrAnimationStyle.style(this,
                RrAnimationStyle.windowKey(opening), UserHandle.myUserId())
                : RrAnimationStyle.DEFAULT;
        final boolean animate = previous != null && previous.getWidth() > 0
                && previous.getHeight() > 0 && style != RrAnimationStyle.DEFAULT
                && ValueAnimator.areAnimatorsEnabled();
        if (!animate) {
            mPageContainer.removeAllViews();
            mPageContainer.addView(root, new FrameLayout.LayoutParams(-1, -1));
            root.requestApplyInsets();
            return;
        }

        final boolean outgoing = !opening || RrAnimationStyle.destroysOutgoingWindow(style);
        final View animated = outgoing ? previous : root;
        final long duration = RrAnimationStyle.duration(RrAnimationStyle.WINDOW_DURATION_MS,
                RrAnimationStyle.speed(this, RrAnimationStyle.WINDOW_SPEED, UserHandle.myUserId()));
        previous.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        mPageTransitionPending = true;
        if (!outgoing) root.setAlpha(0f);
        mPageContainer.addView(root, outgoing ? 0 : mPageContainer.getChildCount(),
                new FrameLayout.LayoutParams(-1, -1));
        root.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                    int oldLeft, int oldTop, int oldRight, int oldBottom) {
                root.removeOnLayoutChangeListener(this);
                if (mPageRoot != root || !mPageTransitionPending) return;
                mPageTransitionPending = false;
                Animator anim;
                if (style == RrAnimationStyle.FRACTURE) {
                    try {
                        anim = fracturePreview(animated, !outgoing, duration);
                    } catch (RuntimeException e) {
                        anim = RrAnimationStyle.viewAnimator(animated, style, !outgoing,
                                duration, dp(64));
                    }
                } else {
                    anim = RrAnimationStyle.viewAnimator(animated, style, !outgoing,
                            duration, dp(64));
                }
                final Animator pageAnimation = anim;
                mRunningPage = pageAnimation;
                pageAnimation.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (mRunningPage == pageAnimation) {
                            mRunningPage = null;
                            finishPageTransition();
                        }
                    }
                });
                pageAnimation.start();
            }
        });
        root.requestApplyInsets();
    }

    private void renderHome() {
        // Reuse the same accent-driven hero surface and actual RR mark as Remixer.
        LinearLayout hero = vertical();
        hero.setPadding(dp(18), dp(18), dp(18), dp(18));
        hero.setBackgroundResource(R.drawable.remixer_hero_bg);
        hero.addView(mark(getColor(android.R.color.system_accent1_300)),
                new LinearLayout.LayoutParams(dp(56), dp(41)));
        space(hero, 6);
        TextView version = label(R.string.remixer_version, 10, 0xB3FFFFFF, true);
        version.setText(getString(R.string.remixer_version, Build.VERSION.RELEASE));
        version.setAllCaps(true);
        version.setLetterSpacing(0.12f);
        hero.addView(version);
        space(hero, 12);
        hero.addView(label(R.string.remixer_tagline, 21, Color.WHITE, true));
        mBody.addView(hero);
        space(mBody, 18);

        addMasterSwitch();
        space(mBody, 12);

        for (int i = 0; i < TITLES.length; i++) {
            final int page = i;
            LinearLayout card = new LinearLayout(this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBaselineAligned(false);
            card.setPaddingRelative(dp(12), dp(12), dp(12), dp(12));
            card.setBackground(sectionRipple(page));
            card.setMinimumHeight(dp(132));

            HubPreviewView art = previewArt(page);
            art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            card.addView(art, new LinearLayout.LayoutParams(0, dp(106), 0.40f));

            LinearLayout details = vertical();
            details.setPaddingRelative(dp(14), dp(2), dp(6), dp(2));
            details.addView(label(TITLES[i], 18, Color.WHITE, true));
            space(details, 4);
            details.addView(label(SUMMARIES[i], 13, 0xD9FFFFFF, false));
            space(details, 8);
            int selected = readStyle(IN_KEYS[i]);
            TextView state = label(NAMES[selected], 12, 0xEEFFFFFF, true);
            state.setText(getString(R.string.rr_anim_current_pair,
                    getString(NAMES[selected]), getString(NAMES[readStyle(OUT_KEYS[i])])));
            details.addView(state);
            card.addView(details, new LinearLayout.LayoutParams(0, -2, 0.60f));

            ImageView chevron = new ImageView(this);
            chevron.setImageResource(R.drawable.remixer_ic_chevron);
            chevron.setColorFilter(Color.WHITE);
            chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            card.addView(chevron, new LinearLayout.LayoutParams(dp(20), dp(24)));

            card.setFocusable(true);
            card.setOnClickListener(v -> open(page));
            mBody.addView(card);
            space(mBody, 12);
        }
        Button reset = button(R.string.rr_anim_reset_all, false);
        reset.setBackground(ripple(Color.TRANSPARENT, 24));
        reset.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.rr_anim_reset_all)
                .setMessage(R.string.rr_anim_reset_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.rr_anim_reset, (dialog, which) -> resetAll())
                .show());
        mBody.addView(reset);
    }

    private void addMasterSwitch() {
        LinearLayout enableCard = card();
        Switch master = new Switch(this);
        master.setText(R.string.rr_anim_enable);
        master.setTextColor(mText);
        master.setTextSize(16);
        master.setMinHeight(dp(48));
        master.setChecked(RrAnimationStyle.isEnabled(this, UserHandle.myUserId()));
        enableCard.addView(master, new LinearLayout.LayoutParams(-1, -2));
        enableCard.addView(label(master.isChecked() ? R.string.rr_anim_enabled_summary
                : R.string.rr_anim_disabled_summary, 13, mSubtext, false));
        master.setOnClickListener(v -> {
            if (!master.isChecked()) {
                if (!put(RrAnimationStyle.ENABLED, 0)) showSaveError();
                render();
                return;
            }

            // Do not activate any system effect until the user accepts the warning.
            master.setChecked(false);
            new AlertDialog.Builder(this)
                    .setTitle(R.string.rr_anim_enable_warning_title)
                    .setMessage(R.string.rr_anim_enable_warning)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.rr_anim_enable_confirm, (dialog, which) -> {
                        if (!put(RrAnimationStyle.ENABLED, 1)) showSaveError();
                        render();
                    })
                    .show();
        });
        mBody.addView(enableCard);
    }

    private HubPreviewView previewArt(int page) {
        HubPreviewView art = new HubPreviewView(this, null);
        art.setKind(page == TOAST ? HubPreviewView.ANIMATION_TOAST
                : page == POWER ? HubPreviewView.ANIMATION_POWER : HubPreviewView.ANIMATIONS);
        art.setColors(sectionColor(page, 0.95f, 0.74f), sectionColor(page, 0.8f, 0.52f),
                sectionColor(page, 0.7f, 0.14f));
        return art;
    }

    private int readStyle(String key) {
        return RrAnimationStyle.configuredStyle(this, key, UserHandle.myUserId());
    }

    private void open(int page) {
        mPage = page;
        mExit = false;
        mIn = readStyle(IN_KEYS[page]);
        mOut = readStyle(OUT_KEYS[page]);
        mSpeed = RrAnimationStyle.speed(this, SPEED_KEYS[page], UserHandle.myUserId());
        mAction = readStyle(RrAnimationStyle.POWER_ACTION);
        renderNavigation(true);
    }

    private int selected() {
        return mExit ? mOut : mIn;
    }

    private int[] styles() {
        return mPage == WINDOW ? WINDOW_STYLES : mPage == TOAST ? TOAST_STYLES : POWER_STYLES;
    }

    private void renderEditor() {
        mBody.addView(label(SUMMARIES[mPage], 15, mSubtext, false));
        space(mBody, 6);
        mBody.addView(label(RrAnimationStyle.isEnabled(this, UserHandle.myUserId())
                ? R.string.rr_anim_auto_save : R.string.rr_anim_auto_save_disabled,
                13, mSubtext, false));
        space(mBody, 14);
        createPreview();
        space(mBody, 12);
        mSelectedDescription = label(DESCRIPTIONS[selected()], 14, mSubtext, false);
        mBody.addView(mSelectedDescription);
        space(mBody, 12);

        {
            mBody.addView(label(R.string.rr_anim_preview_direction, 14, mSubtext, true));
            space(mBody, 6);
            LinearLayout directions = new LinearLayout(this);
            directions.setBackground(round(editorSurface(), 28));
            directions.setPadding(dp(3), dp(3), dp(3), dp(3));
            Button in = button(R.string.rr_anim_enter, !mExit);
            Button out = button(R.string.rr_anim_exit, mExit);
            Button inactive = mExit ? in : out;
            inactive.setBackground(ripple(Color.TRANSPARENT, 24));
            inactive.setTextColor(mText);
            in.setOnClickListener(v -> { if (mExit) { mExit = false; render(); } });
            out.setOnClickListener(v -> { if (!mExit) { mExit = true; render(); } });
            directions.addView(in, new LinearLayout.LayoutParams(0, -2, 1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMarginStart(dp(2));
            directions.addView(out, lp);
            mBody.addView(directions);
            space(mBody, 12);
        }

        LinearLayout selection = card();
        selection.addView(label(R.string.rr_anim_style, 16, mText, true));
        RadioGroup group = new RadioGroup(this);
        group.setOrientation(RadioGroup.VERTICAL);
        for (int style : styles()) {
            int id = View.generateViewId();
            RadioButton choice = radio(NAMES[style], id);
            group.addView(choice, new RadioGroup.LayoutParams(-1, -2));
            if (style == selected()) group.check(id);
            choice.setOnClickListener(v -> {
                if (mExit) {
                    mOut = style;
                } else {
                    mIn = style;
                }
                // Persist both directions so changing Appear cannot accidentally change an
                // unset legacy Disappear value.
                if (!saveDirectionStyles()) {
                    showSaveError();
                    reloadEditorSettings();
                    render();
                    return;
                }
                mSelectedDescription.setText(DESCRIPTIONS[style]);
                if (mSelectedStyleLabel != null) mSelectedStyleLabel.setText(NAMES[style]);
                playPreview();
            });
        }
        selection.addView(group);
        mBody.addView(selection);
        space(mBody, 12);

        if (mPage == POWER) {
            LinearLayout actions = card();
            actions.addView(label(R.string.rr_anim_action_style, 16, mText, true));
            RadioGroup actionGroup = new RadioGroup(this);
            actionGroup.setOrientation(RadioGroup.VERTICAL);
            for (int style : new int[] {RrAnimationStyle.DEFAULT, RrAnimationStyle.ZOOM,
                    RrAnimationStyle.FADE}) {
                int id = View.generateViewId();
                RadioButton radio = radio(style == RrAnimationStyle.ZOOM
                        ? R.string.rr_anim_scale : NAMES[style], id);
                actionGroup.addView(radio, new RadioGroup.LayoutParams(-1, -2));
                if (mAction == style) actionGroup.check(id);
                radio.setOnClickListener(v -> {
                    mAction = style;
                    if (!put(RrAnimationStyle.POWER_ACTION, mAction)) {
                        showSaveError();
                        mAction = readStyle(RrAnimationStyle.POWER_ACTION);
                    }
                    // Rebuild the sample buttons with the new press feedback.
                    render();
                });
            }
            actions.addView(actionGroup);
            mBody.addView(actions);
            space(mBody, 12);
        }

        LinearLayout speedCard = mPage == POWER ? card() : selection;
        if (mPage != POWER) {
            space(speedCard, 8);
            View divider = new View(this);
            divider.setBackgroundColor(ColorUtils.setAlphaComponent(mSubtext, 45));
            speedCard.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
            space(speedCard, 14);
        }
        TextView speed = label(R.string.rr_anim_speed, 16, mText, true);
        updateSpeed(speed);
        speedCard.addView(speed);
        SeekBar slider = new SeekBar(this);
        slider.setMax(10);
        slider.setProgress((mSpeed - RrAnimationStyle.MIN_SPEED) / 10);
        slider.setContentDescription(getString(R.string.rr_anim_speed));
        slider.setProgressTintList(ColorStateList.valueOf(mAccent));
        slider.setThumbTintList(ColorStateList.valueOf(mAccent));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            private boolean mDragging;
            @Override public void onStartTrackingTouch(SeekBar s) { mDragging = true; }
            @Override public void onStopTrackingTouch(SeekBar s) {
                mDragging = false;
                saveSpeed(speed, s);
                playPreview();
            }
            @Override public void onProgressChanged(SeekBar s, int value, boolean user) {
                if (!user) return;
                mSpeed = RrAnimationStyle.MIN_SPEED + value * 10;
                updateSpeed(speed);
                // Keyboard/accessibility changes have no touch tracking callbacks.
                if (!mDragging) saveSpeed(speed, s);
            }
        });
        speedCard.addView(slider);
        speedCard.addView(label(R.string.rr_anim_speed_info, 12, mSubtext, false));
        if (mPage == POWER) {
            mBody.addView(speedCard);
            space(mBody, 12);
        }
        space(mBody, 4);
        Button reset = button(R.string.rr_anim_reset, false);
        reset.setOnClickListener(v -> {
            boolean ok = put(IN_KEYS[mPage], RrAnimationStyle.DEFAULT);
            ok &= put(OUT_KEYS[mPage], RrAnimationStyle.DEFAULT);
            ok &= put(SPEED_KEYS[mPage], RrAnimationStyle.DEFAULT_SPEED);
            if (mPage == POWER) {
                ok &= put(RrAnimationStyle.POWER_ACTION, RrAnimationStyle.DEFAULT);
            }
            if (!ok) showSaveError();
            reloadEditorSettings();
            render();
        });
        mBody.addView(reset);
    }

    private RadioButton radio(int title, int id) {
        RadioButton radio = new RadioButton(this);
        radio.setId(id);
        radio.setText(title);
        radio.setTextColor(mText);
        radio.setTextSize(16);
        radio.setButtonTintList(new ColorStateList(
                new int[][] {new int[] {android.R.attr.state_checked}, new int[0]},
                new int[] {mAccent, mSubtext}));
        radio.setMinHeight(dp(48));
        radio.setPaddingRelative(dp(4), dp(2), dp(4), dp(2));
        return radio;
    }

    private void updateSpeed(TextView text) {
        text.setText(getString(R.string.rr_anim_speed_value,
                String.format(Locale.getDefault(), "%.1f", mSpeed / 100f)));
    }

    private void createPreview() {
        LinearLayout previewCard = vertical();
        previewCard.setBackground(sectionGradient(mPage, 0.19f, 0.08f, 26));
        previewCard.setPadding(dp(10), dp(10), dp(10), dp(8));
        mBody.addView(previewCard, new LinearLayout.LayoutParams(-1, -2));

        FrameLayout stage = new FrameLayout(this);
        stage.setBackground(round(sectionColor(mPage, 0.62f, 0.11f), 19));
        stage.setClipToOutline(true);
        stage.setMinimumHeight(dp(184));
        previewCard.addView(stage, new LinearLayout.LayoutParams(-1, -2));
        if (mPage == WINDOW) {
            // Use the same layered window illustration as the hub. The established
            // preview animator still transforms mPreview, just with new artwork.
            HubPreviewView window = previewArt(WINDOW);
            window.setBackdrop(false);
            window.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            stage.addView(window, new FrameLayout.LayoutParams(-1, dp(166), Gravity.CENTER));
            mPreview = window;
        } else if (mPage == TOAST) {
            TextView toast = label(R.string.rr_anim_preview_toast, 14, Color.WHITE, true);
            toast.setGravity(Gravity.CENTER);
            toast.setPaddingRelative(dp(16), dp(14), dp(16), dp(14));
            GradientDrawable toastBackground = round(sectionColor(TOAST, 0.42f, 0.25f), 28);
            toastBackground.setStroke(dp(1), 0x30FFFFFF);
            toast.setBackground(toastBackground);
            android.graphics.drawable.Drawable check = getDrawable(R.drawable.rr_about_ic_check);
            if (check != null) {
                check = check.mutate();
                check.setTint(sectionColor(TOAST, 0.95f, 0.76f));
                toast.setCompoundDrawablesRelativeWithIntrinsicBounds(check, null, null, null);
                toast.setCompoundDrawablePadding(dp(8));
            }
            FrameLayout.LayoutParams toastParams = new FrameLayout.LayoutParams(-2, -2,
                    Gravity.CENTER);
            toastParams.setMargins(dp(12), 0, dp(12), 0);
            stage.addView(toast, toastParams);
            mPreview = toast;
        } else {
            LinearLayout panel = vertical();
            panel.setPadding(dp(12), dp(12), dp(12), dp(12));
            GradientDrawable panelBackground = round(sectionColor(POWER, 0.44f, 0.18f), 20);
            panelBackground.setStroke(dp(1), 0x26FFFFFF);
            panel.setBackground(panelBackground);
            int[] labels = {R.string.rr_anim_preview_emergency, R.string.rr_anim_preview_power,
                    R.string.rr_anim_preview_restart, R.string.rr_anim_preview_screenshot};
            int[] icons = {R.drawable.rr_anim_ic_emergency, R.drawable.rr_anim_ic_power,
                    R.drawable.depth_ic_replay, R.drawable.rr_anim_ic_screenshot};
            for (int row = 0; row < 2; row++) {
                LinearLayout items = new LinearLayout(this);
                for (int col = 0; col < 2; col++) {
                    int index = row * 2 + col;
                    Button item = button(labels[index], false);
                    item.setTextColor(Color.WHITE);
                    item.setBackground(ripple(sectionColor(POWER, 0.46f,
                            index == 0 ? 0.42f : 0.28f), 16));
                    item.setTextSize(11);
                    item.setPadding(dp(3), dp(4), dp(3), dp(4));
                    android.graphics.drawable.Drawable icon = getDrawable(icons[index]);
                    if (icon != null) {
                        icon = icon.mutate();
                        icon.setTint(Color.WHITE);
                        item.setCompoundDrawablesRelativeWithIntrinsicBounds(
                                null, icon, null, null);
                    }
                    // This is only a sample; actual power actions must never be invoked.
                    item.setOnClickListener(v -> {});
                    RrAnimationStyle.configureAction(item, mAction);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                    if (col == 1) lp.setMarginStart(dp(6));
                    items.addView(item, lp);
                }
                panel.addView(items);
                if (row == 0) space(panel, 6);
            }
            int panelWidth = Math.min(244, Math.max(120,
                    getResources().getConfiguration().screenWidthDp - 64));
            stage.addView(panel, new FrameLayout.LayoutParams(dp(panelWidth), -2, Gravity.CENTER));
            mPreview = panel;
        }

        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setPaddingRelative(dp(6), dp(4), 0, 0);
        mSelectedStyleLabel = label(NAMES[selected()], 15, Color.WHITE, true);
        footer.addView(mSelectedStyleLabel, new LinearLayout.LayoutParams(0, -2, 1));
        ImageButton play = iconButton(R.drawable.rr_anim_ic_play, R.string.rr_anim_play,
                sectionColor(mPage, 0.70f, 0.30f), Color.WHITE);
        footer.addView(play, new LinearLayout.LayoutParams(dp(48), dp(48)));
        play.setOnClickListener(v -> playPreview());
        previewCard.addView(footer);
    }

    private void stopPreview() {
        if (mRunningPreview != null) {
            mRunningPreview.cancel();
            mRunningPreview = null;
        }
        if (mPreview != null) {
            RrAnimationStyle.applyViewProgress(mPreview, RrAnimationStyle.FADE, 1f, true, 0);
        }
    }

    private void playPreview() {
        if (mPreview == null) return;
        stopPreview();
        final View preview = mPreview;
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        final int style = selected();
        long base = mPage == WINDOW ? RrAnimationStyle.WINDOW_DURATION_MS
                : mPage == TOAST ? (mExit ? 120 : 160) : (mExit ? 220 : 300);
        final boolean enter = !mExit && !(mPage == WINDOW
                && RrAnimationStyle.destroysOutgoingWindow(style));
        final Animator anim;
        if (mPage == WINDOW && style == RrAnimationStyle.FRACTURE && preview.getWidth() > 0
                && preview.getHeight() > 0) {
            Animator fracture;
            try {
                fracture = fracturePreview(preview, enter, RrAnimationStyle.duration(RrAnimationStyle.WINDOW_DURATION_MS, mSpeed));
            } catch (RuntimeException e) {
                fracture = RrAnimationStyle.viewAnimator(preview, style, enter,
                        RrAnimationStyle.duration(RrAnimationStyle.WINDOW_DURATION_MS, mSpeed), dp(64));
            }
            anim = fracture;
        } else {
            anim = RrAnimationStyle.viewAnimator(preview, style, enter,
                    RrAnimationStyle.duration(base, mSpeed), dp(mPage == TOAST ? 28 : 64));
        }
        mRunningPreview = anim;
        anim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator a) {
                if (mRunningPreview == a) {
                    mRunningPreview = null;
                    // Restore the sample so an exit effect never leaves an empty preview.
                    RrAnimationStyle.applyViewProgress(preview, RrAnimationStyle.FADE,
                            1f, true, 0);
                }
            }
        });
        anim.start();
    }

    private Animator fracturePreview(View preview, boolean enter, long duration) {
        FrameLayout stage = (FrameLayout) preview.getParent();
        int width = preview.getWidth();
        int height = preview.getHeight();
        if (width <= 0 || height <= 0 || (long) width * height > 5000000L) {
            throw new IllegalArgumentException("Invalid fracture bounds");
        }
        final Bitmap sample;
        if (preview.isHardwareAccelerated()) {
            RenderNode page = new RenderNode("RR fracture page");
            page.setPosition(0, 0, width, height);
            Canvas recording = page.beginRecording(width, height);
            try {
                preview.draw(recording);
            } finally {
                page.endRecording();
            }
            sample = HardwareRenderer.createHardwareBitmap(page, width, height);
        } else {
            sample = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            preview.draw(new Canvas(sample));
        }
        if (sample == null) throw new IllegalStateException("Page capture failed");
        RrFracture shards = new RrFracture(sample);
        ValueAnimator animator = ValueAnimator.ofFloat(enter ? 0f : 1f, enter ? 1f : 0f);
        animator.setDuration(duration);
        animator.setInterpolator(new android.view.animation.LinearInterpolator());
        View layer = new View(this) {
            @Override protected void onDraw(Canvas canvas) {
                shards.draw(canvas, (float) animator.getAnimatedValue());
            }
        };
        layer.layout(preview.getLeft(), preview.getTop(), preview.getRight(), preview.getBottom());
        animator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationStart(Animator animation) {
                preview.setAlpha(0f);
                stage.getOverlay().add(layer);
            }

            @Override public void onAnimationEnd(Animator animation) {
                stage.getOverlay().remove(layer);
                preview.setAlpha(1f);
            }
        });
        animator.addUpdateListener(a -> layer.invalidate());
        return animator;
    }

    private boolean put(String key, int value) {
        return Settings.Secure.putInt(getContentResolver(), key, value);
    }

    private void reloadEditorSettings() {
        if (mPage == HOME) return;
        mIn = readStyle(IN_KEYS[mPage]);
        mOut = readStyle(OUT_KEYS[mPage]);
        mSpeed = RrAnimationStyle.speed(this, SPEED_KEYS[mPage], UserHandle.myUserId());
        mAction = readStyle(RrAnimationStyle.POWER_ACTION);
    }

    private boolean saveDirectionStyles() {
        boolean ok = put(OUT_KEYS[mPage], mOut);
        ok &= put(IN_KEYS[mPage], mIn);
        return ok;
    }

    private void saveSpeed(TextView label, SeekBar slider) {
        if (!put(SPEED_KEYS[mPage], mSpeed)) {
            showSaveError();
            mSpeed = RrAnimationStyle.speed(this, SPEED_KEYS[mPage], UserHandle.myUserId());
            updateSpeed(label);
            slider.setProgress((mSpeed - RrAnimationStyle.MIN_SPEED) / 10);
        }
    }

    private void showSaveError() {
        Toast.makeText(this, R.string.rr_anim_error, Toast.LENGTH_SHORT).show();
    }

    private void resetAll() {
        boolean ok = put(RrAnimationStyle.ENABLED, 0);
        for (int i = 0; i < IN_KEYS.length; i++) {
            ok &= put(IN_KEYS[i], RrAnimationStyle.DEFAULT);
            ok &= put(OUT_KEYS[i], RrAnimationStyle.DEFAULT);
            ok &= put(SPEED_KEYS[i], RrAnimationStyle.DEFAULT_SPEED);
        }
        ok &= put(RrAnimationStyle.POWER_ACTION, RrAnimationStyle.DEFAULT);
        if (!ok) showSaveError();
        render();
    }
}
