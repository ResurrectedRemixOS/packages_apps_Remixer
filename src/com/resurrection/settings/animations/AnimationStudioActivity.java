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
    private static final int DIALOG = 3;
    private AlertDialog mTestDialog;
    private static final int[] TITLES = {R.string.rr_anim_window, R.string.rr_anim_toast,
            R.string.rr_anim_power, R.string.rr_anim_dialog};
    private static final int[] SUMMARIES = {R.string.rr_anim_window_summary,
            R.string.rr_anim_toast_summary, R.string.rr_anim_power_summary,
            R.string.rr_anim_dialog_summary};
    private static final int[] NAMES = {R.string.rr_anim_default, R.string.rr_anim_rotation,
            R.string.rr_anim_flip, R.string.rr_anim_zoom, R.string.rr_anim_slide,
            R.string.rr_anim_fade, R.string.rr_anim_bounce, R.string.rr_anim_pixel_dissolve,
            R.string.rr_anim_fracture, R.string.rr_anim_liquid_peel,
            R.string.rr_anim_gravity_well, R.string.rr_anim_prism_shift, R.string.rr_anim_domino,
            R.string.rr_anim_ink_bleed, R.string.rr_anim_time_echo,
            R.string.rr_anim_pulse_collapse, R.string.rr_anim_rift, R.string.rr_anim_shockwave,
            R.string.rr_anim_phoenix, R.string.rr_anim_resurrection, R.string.rr_anim_eclipse,
            R.string.rr_anim_neural_surge,
            R.string.rr_anim_flatline,
            R.string.rr_anim_quantum_stitch,
            R.string.rr_anim_rr_overdrive,
            R.string.rr_anim_singularity,
            R.string.rr_anim_unicorn_rush,
            R.string.rr_anim_horn_split,
            R.string.rr_anim_kangbow,
            R.string.rr_anim_unicorn_dust,
            R.string.rr_anim_unicorn_gate,
            R.string.rr_anim_mane_wave,
            R.string.rr_anim_stardust_spiral,
            R.string.rr_anim_kang_crown,
            R.string.rr_anim_slim_pie,
            R.string.rr_anim_sidebar_stack,
            R.string.rr_anim_real_dark,
            R.string.rr_anim_slim_ribbon};
    private static final int[] DESCRIPTIONS = {R.string.rr_anim_default_desc,
            R.string.rr_anim_rotation_desc, R.string.rr_anim_flip_desc,
            R.string.rr_anim_zoom_desc, R.string.rr_anim_slide_desc, R.string.rr_anim_fade_desc,
            R.string.rr_anim_bounce_desc, R.string.rr_anim_pixel_dissolve_desc,
            R.string.rr_anim_fracture_desc, R.string.rr_anim_liquid_peel_desc,
            R.string.rr_anim_gravity_well_desc, R.string.rr_anim_prism_shift_desc,
            R.string.rr_anim_domino_desc, R.string.rr_anim_ink_bleed_desc,
            R.string.rr_anim_time_echo_desc, R.string.rr_anim_pulse_collapse_desc,
            R.string.rr_anim_rift_desc, R.string.rr_anim_shockwave_desc,
            R.string.rr_anim_phoenix_desc, R.string.rr_anim_resurrection_desc,
            R.string.rr_anim_eclipse_desc, R.string.rr_anim_neural_surge_desc,
            R.string.rr_anim_flatline_desc,
            R.string.rr_anim_quantum_stitch_desc,
            R.string.rr_anim_rr_overdrive_desc,
            R.string.rr_anim_singularity_desc,
            R.string.rr_anim_unicorn_rush_desc,
            R.string.rr_anim_horn_split_desc,
            R.string.rr_anim_kangbow_desc,
            R.string.rr_anim_unicorn_dust_desc,
            R.string.rr_anim_unicorn_gate_desc,
            R.string.rr_anim_mane_wave_desc,
            R.string.rr_anim_stardust_spiral_desc,
            R.string.rr_anim_kang_crown_desc,
            R.string.rr_anim_slim_pie_desc,
            R.string.rr_anim_sidebar_stack_desc,
            R.string.rr_anim_real_dark_desc,
            R.string.rr_anim_slim_ribbon_desc};
    private static final String[] TOGGLES = {RrAnimationStyle.WINDOW_ENABLED,
            RrAnimationStyle.TOAST_ENABLED, RrAnimationStyle.POWER_ENABLED,
            RrAnimationStyle.DIALOG_ENABLED};
    private static final String[] IN_KEYS = {RrAnimationStyle.WINDOW, RrAnimationStyle.TOAST_IN,
            RrAnimationStyle.POWER_IN, RrAnimationStyle.DIALOG_IN};
    private static final String[] OUT_KEYS = {RrAnimationStyle.WINDOW_EXIT, RrAnimationStyle.TOAST_OUT,
            RrAnimationStyle.POWER_OUT, RrAnimationStyle.DIALOG_OUT};
    private static final String[] SPEED_KEYS = {RrAnimationStyle.WINDOW_SPEED,
            RrAnimationStyle.TOAST_SPEED, RrAnimationStyle.POWER_SPEED, RrAnimationStyle.DIALOG_SPEED};
    private static final int[] GALLERY_STYLES = {0, 1, 2, 3, 4, 5, 6,
            RrAnimationStyle.PIXEL_DISSOLVE, RrAnimationStyle.FRACTURE,
            RrAnimationStyle.LIQUID_PEEL, RrAnimationStyle.GRAVITY_WELL, RrAnimationStyle.PRISM_SHIFT,
            RrAnimationStyle.DOMINO, RrAnimationStyle.INK_BLEED,
            RrAnimationStyle.TIME_ECHO, RrAnimationStyle.PULSE_COLLAPSE,
            RrAnimationStyle.RESURRECTION_RIFT, RrAnimationStyle.HEARTBEAT_SHOCKWAVE,
            RrAnimationStyle.PHOENIX, RrAnimationStyle.RESURRECTION,
            RrAnimationStyle.RR_ECLIPSE, RrAnimationStyle.NEURAL_SURGE,
            RrAnimationStyle.FLATLINE, RrAnimationStyle.QUANTUM_STITCH,
            RrAnimationStyle.RR_OVERDRIVE, RrAnimationStyle.SINGULARITY,
            RrAnimationStyle.UNICORN_RUSH, RrAnimationStyle.HORN_SPLIT,
            RrAnimationStyle.KANGBOW, RrAnimationStyle.UNICORN_DUST,
            RrAnimationStyle.UNICORN_GATE,
            RrAnimationStyle.MANE_WAVE,
            RrAnimationStyle.STARDUST_SPIRAL,
            RrAnimationStyle.KANG_CROWN,
            RrAnimationStyle.SLIM_PIE,
            RrAnimationStyle.SIDEBAR_STACK,
            RrAnimationStyle.REAL_DARK,
            RrAnimationStyle.SLIM_RIBBON};
    private static final int SPEED_STEP = 5;

    private int mPage = HOME;
    private boolean mExit;
    private int mIn, mOut, mSpeed = 100, mAction;
    private int mSurface, mText, mSubtext, mAccent, mOnAccent;
    private float mAccentHue, mAccentSaturation;
    private boolean mNight;
    private LinearLayout mBody;
    private View mPreview;
    private Toast mTestToast;
    private LinearLayout mBanner;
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
        updateAccent();
        if (state != null) {
            mPage = state.getInt("page", HOME);
            mExit = state.getBoolean("exit");
            mIn = state.getInt("in");
            mOut = state.getInt("out");
            mSpeed = state.getInt("speed", 100);
            mAction = state.getInt("action");
            mSheet = state.getInt("sheet", 0);
            mGalleryAnchor = state.getInt("anchor", selected());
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
        state.putInt("sheet", mSheet);
        state.putInt("anchor", mGalleryAnchor);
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
        if (mTestDialog != null) {
            mTestDialog.dismiss();
            mTestDialog = null;
        }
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
        cancelTestToast();
        stopPreview();
        finishPageTransition();
        super.onStop();
    }

    private int mSeed;

    private void updateAccent() {
        mNight = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        mSeed = RrAnimationStyle.signatureAccent(this);
        float[] hsl = new float[3];
        ColorUtils.colorToHSL(mSeed, hsl);
        mAccentHue = hsl[0];
        mAccentSaturation = hsl[1];
        // Preserve the preset hue, lifting near-black controls off the dark preview.
        mAccent = mSeed;
        while (ColorUtils.calculateContrast(mAccent, Color.BLACK) < 3.0) {
            mAccent = ColorUtils.blendARGB(mAccent, Color.WHITE, .12f);
        }
        mOnAccent = ColorUtils.calculateContrast(Color.WHITE, mAccent) >= 4.5
                ? Color.WHITE : Color.BLACK;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mSeed != RrAnimationStyle.signatureAccent(this)) {
            updateAccent();
            render();
        }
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

    /** Derive surfaces and artwork from the same preset as the signature effects. */
    private int sectionColor(int page, float saturation, float lightness) {
        float hue = mAccentHue;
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

    private int accentOn(int surface) {
        int ink = mAccent;
        for (int i = 0; i < 16 && ColorUtils.calculateContrast(ink, surface) < 3.0; i++) {
            ink = ColorUtils.blendARGB(ink, ColorUtils.calculateLuminance(surface) > .18
                    ? Color.BLACK : Color.WHITE, .15f);
        }
        return ink;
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
        button.setTextColor(filled ? mOnAccent : accentOn(editorSurface()));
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
        if (mPage != TOAST) cancelTestToast();
        finishPageTransition();
        stopPreview();
        updatePageBackCallback();
        mPreview = null;
        mGrid = mCategories = mPages = mBanner = null;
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
        toolbar.addView(mark(accentOn(mSurface)), markParams);
        TextView title = label(mPage == HOME ? R.string.rr_anim_title : TITLES[mPage],
                21, mText, true);
        title.setPaddingRelative(dp(10), 0, 0, 0);
        toolbar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        if (mPage != HOME) {
            ImageButton menu = iconButton(android.R.drawable.ic_menu_more,
                    R.string.rr_anim_options, Color.TRANSPARENT, mText);
            menu.setOnClickListener(this::showOptions);
            toolbar.addView(menu, new LinearLayout.LayoutParams(dp(48), dp(48)));
        }
        root.addView(toolbar);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        FrameLayout container = new FrameLayout(this);
        mBody = vertical();
        mBody.setPadding(dp(16), dp(8), dp(16), mPage == HOME ? dp(24) : dp(8));
        int width = getResources().getConfiguration().screenWidthDp;
        FrameLayout.LayoutParams bodyParams = new FrameLayout.LayoutParams(
                width > 660 && mPage == HOME ? dp(660) : -1, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        container.addView(mBody, bodyParams);
        scroll.addView(container, new ScrollView.LayoutParams(-1, -2));
        if (mPage == HOME) {
            root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
            renderHome();
        } else {
            mBanner = vertical();
            mBanner.setPadding(dp(16), dp(4), dp(16), 0);
            createPreview();
            Configuration config = getResources().getConfiguration();
            // Pin the banner in portrait. Give short windows an independently scrollable
            // preview alongside the gallery, or one accessible scroll area in split screen.
            if (width >= 620 && config.screenHeightDp < 680) {
                LinearLayout panes = new LinearLayout(this);
                ScrollView left = new ScrollView(this);
                left.addView(mBanner);
                panes.addView(left, new LinearLayout.LayoutParams(0, -1, 1));
                panes.addView(scroll, new LinearLayout.LayoutParams(0, -1, 1));
                root.addView(panes, new LinearLayout.LayoutParams(-1, 0, 1));
            } else {
                if (config.screenHeightDp < 520 || config.fontScale > 1.5f) {
                    mBanner.setPadding(0, 0, 0, dp(8));
                    mBody.addView(mBanner);
                } else {
                    LinearLayout.LayoutParams banner = new LinearLayout.LayoutParams(
                            width > 660 ? dp(660) : -1, -2);
                    banner.gravity = Gravity.CENTER_HORIZONTAL;
                    root.addView(mBanner, banner);
                }
                root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
            }
            renderEditor();
            LinearLayout grid = mGrid;
            Runnable fit = () -> fitGallery(scroll, grid);
            View.OnLayoutChangeListener resize = (v, l, t, r, b, ol, ot, or, ob) -> {
                grid.removeCallbacks(fit);
                grid.post(fit);
            };
            scroll.addOnLayoutChangeListener(resize);
            mBody.addOnLayoutChangeListener(resize);
            grid.addOnLayoutChangeListener(resize);
        }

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
        hero.setBackground(sectionGradient(HOME, .28f, .09f, 26));
        hero.addView(mark(sectionColor(HOME, .94f, .76f)),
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

            Switch toggle = new Switch(this);
            tintSwitch(toggle);
            toggle.setContentDescription(getString(TITLES[page]));
            toggle.setMinHeight(dp(48));
            toggle.setChecked(RrAnimationStyle.categoryEnabled(this, IN_KEYS[page],
                    UserHandle.myUserId()));
            toggle.setOnClickListener(v -> {
                if (!put(TOGGLES[page], toggle.isChecked() ? 1 : 0)) {
                    toggle.setChecked(RrAnimationStyle.categoryEnabled(this, IN_KEYS[page],
                            UserHandle.myUserId()));
                    showSaveError();
                }
            });
            card.addView(toggle, new LinearLayout.LayoutParams(-2, -2));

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

    private void tintSwitch(Switch master) {
        master.setTrackTintList(new ColorStateList(
                new int[][] {new int[] {android.R.attr.state_checked}, new int[0]},
                new int[] {mAccent, mSubtext}));
        master.setThumbTintList(new ColorStateList(
                new int[][] {new int[] {android.R.attr.state_checked}, new int[0]},
                new int[] {mOnAccent, mSurface}));
    }

    private void addMasterSwitch() {
        LinearLayout enableCard = card();
        Switch master = new Switch(this);
        master.setText(R.string.rr_anim_enable);
        master.setTextColor(mText);
        master.setTextSize(16);
        master.setMinHeight(dp(48));
        tintSwitch(master);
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
        mGalleryAnchor = selected();
        mSheet = sheetFor(selected());
        renderNavigation(true);
    }

    private int selected() {
        return mExit ? mOut : mIn;
    }

    private int mSheet;
    private LinearLayout mGrid, mPages, mCategories;

    // All editors share artwork and pagination. Each editor owns its setting keys.
    private static final int[] GALLERY_ART = {
            R.drawable.rr_anim_default_art,
            R.drawable.rr_anim_rotation_art,
            R.drawable.rr_anim_flip_art,
            R.drawable.rr_anim_zoom_art,
            R.drawable.rr_anim_slide_art,
            R.drawable.rr_anim_fade_art,
            R.drawable.rr_anim_bounce_art,
            R.drawable.rr_anim_pixel_dissolve_art,
            R.drawable.rr_anim_fracture_art,
            R.drawable.rr_anim_liquid_peel_art,
            R.drawable.rr_anim_gravity_well_art,
            R.drawable.rr_anim_prism_shift_art,
            R.drawable.rr_anim_domino_art,
            R.drawable.rr_anim_ink_bleed_art,
            R.drawable.rr_anim_time_echo_art,
            R.drawable.rr_anim_pulse_collapse_art,
            R.drawable.rr_anim_rift_art,
            R.drawable.rr_anim_shockwave_art,
            R.drawable.rr_anim_phoenix_art,
            R.drawable.rr_anim_resurrection_art,
            R.drawable.rr_anim_eclipse_art,
            R.drawable.rr_anim_neural_surge_art,
            R.drawable.rr_anim_flatline_art,
            R.drawable.rr_anim_quantum_stitch_art,
            R.drawable.rr_anim_rr_overdrive_art,
            R.drawable.rr_anim_singularity_art,
            R.drawable.rr_anim_unicorn_rush_art,
            R.drawable.rr_anim_horn_split_art,
            R.drawable.rr_anim_kangbow_art,
            R.drawable.rr_anim_unicorn_dust_art,
            R.drawable.rr_anim_unicorn_gate_art,
            R.drawable.rr_anim_mane_wave_art,
            R.drawable.rr_anim_stardust_spiral_art,
            R.drawable.rr_anim_kang_crown_art,
            R.drawable.rr_anim_slim_pie_art,
            R.drawable.rr_anim_sidebar_stack_art,
            R.drawable.rr_anim_real_dark_art,
            R.drawable.rr_anim_slim_ribbon_art,
    };
    private final android.util.LruCache<Integer, Bitmap> mGalleryBitmaps =
            new android.util.LruCache<Integer, Bitmap>(6 * 1024 * 1024) {
                @Override protected int sizeOf(Integer id, Bitmap bitmap) {
                    return bitmap.getAllocationByteCount();
                }
            };

    private Bitmap galleryBitmap(int style) {
        int id = GALLERY_ART[style];
        Bitmap bitmap = mGalleryBitmaps.get(id);
        if (bitmap == null) {
            bitmap = android.graphics.BitmapFactory.decodeResource(getResources(), id);
            if (bitmap != null) mGalleryBitmaps.put(id, bitmap);
        }
        return bitmap;
    }

    private int mGalleryColumns = 2, mGalleryRows = 3, mGalleryHeight;
    private int mGalleryAnchor;
    private android.graphics.ColorMatrixColorFilter mArtFilter;

    private int pageSize() {
        return mGalleryColumns * mGalleryRows;
    }

    // The violet masters encode deep shadows in green, luminous detail in blue.
    // Remap the difference into the preset hue, keeping white highlights neutral.
    private void prepareArtwork() {
        int tint = Color.HSVToColor(new float[] {mAccentHue, mAccentSaturation, 1f});
        float[] matrix = new float[20];
        for (int channel = 0; channel < 3; channel++) {
            float weight = ((tint >> (16 - channel * 8)) & 255) / 255f;
            matrix[channel * 5 + 1] = 1f - weight;
            matrix[channel * 5 + 2] = weight;
        }
        matrix[18] = 1f;
        mArtFilter = new android.graphics.ColorMatrixColorFilter(matrix);
    }

    // Also handle a preset change in another visible pane without polling.
    private void observePreviewAccent(View window) {
        android.database.ContentObserver observer = new android.database.ContentObserver(
                new android.os.Handler(getMainLooper())) {
            @Override public void onChange(boolean selfChange) {
                if (mPreview == window
                        && mSeed != RrAnimationStyle.signatureAccent(AnimationStudioActivity.this)) {
                    updateAccent();
                    render();
                }
            }
        };
        window.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {
                getContentResolver().registerContentObserver(Settings.Secure.getUriFor(
                        Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES), false, observer);
            }
            @Override public void onViewDetachedFromWindow(View v) {
                getContentResolver().unregisterContentObserver(observer);
            }
        });
    }

    private ImageView artwork(int style) {
        ImageView image = new ImageView(this);
        image.setImageBitmap(galleryBitmap(style));
        image.setColorFilter(mArtFilter);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private View galleryTile(int style) {
        boolean current = style == selected();
        FrameLayout tile = new FrameLayout(this);
        int base = sectionColor(mPage, .68f, .042f);
        int ink = accentOn(base);
        tile.setBackground(round(base, 16));
        tile.setClipToOutline(true);
        GradientDrawable edge = round(Color.TRANSPARENT, 16);
        edge.setStroke(dp(current ? 2 : 1), current ? ink : ColorUtils.setAlphaComponent(ink, 72));
        tile.setForeground(new RippleDrawable(ColorStateList.valueOf(0x30FFFFFF),
                edge, round(Color.WHITE, 16)));
        tile.setFocusable(true);
        tile.setSelected(current);
        tile.setContentDescription(getString(NAMES[style]) + ". " + getString(DESCRIPTIONS[style]));
        tile.setTooltipText(getString(DESCRIPTIONS[style]));
        tile.setOnClickListener(v -> choose(style));

        ImageView art = artwork(style);
        FrameLayout.LayoutParams bounds = new FrameLayout.LayoutParams(-1, -1);
        bounds.bottomMargin = dp(17);
        tile.addView(art, bounds);
        TextView name = label(NAMES[style], 13, Color.WHITE, true);
        name.setPaddingRelative(dp(10), dp(9), dp(8), dp(6));
        name.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {Color.TRANSPARENT, ColorUtils.setAlphaComponent(base, 240), base}));
        tile.addView(name, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        if (current) {
            ImageView check = new ImageView(this);
            check.setImageResource(R.drawable.rr_about_ic_check);
            check.setBackground(round(ink, 12));
            check.setColorFilter(ColorUtils.calculateContrast(Color.BLACK, ink) >= 3
                    ? Color.BLACK : Color.WHITE);
            check.setPadding(dp(3), dp(3), dp(3), dp(3));
            FrameLayout.LayoutParams badge = new FrameLayout.LayoutParams(dp(20), dp(20),
                    Gravity.TOP | Gravity.END);
            badge.setMarginEnd(dp(6));
            badge.topMargin = dp(6);
            tile.addView(check, badge);
        }
        return tile;
    }

    private View galleryTab(int title, boolean active, boolean banner, View.OnClickListener click) {
        int ink = banner ? accentOn(sectionColor(mPage, .68f, .15f)) : accentOn(mSurface);
        FrameLayout tab = new FrameLayout(this);
        tab.setBackground(ripple(Color.TRANSPARENT, 12));
        tab.setFocusable(true);
        tab.setSelected(active);
        tab.setOnClickListener(click);
        tab.setMinimumHeight(dp(48));
        TextView text = label(title, 14, active ? ink : (banner ? Color.WHITE : mText), active);
        text.setGravity(Gravity.CENTER);
        if (!banner) text.setSingleLine(true);
        text.setPadding(0, dp(6), 0, dp(6));
        tab.addView(text, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        if (active) {
            View line = new View(this);
            line.setBackground(round(ink, 2));
            tab.addView(line, new FrameLayout.LayoutParams(dp(42), dp(3),
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        }
        return tab;
    }

    private void addDirections(LinearLayout card) {
        LinearLayout tabs = new LinearLayout(this);
        for (boolean exit : new boolean[] {false, true}) {
            tabs.addView(galleryTab(exit ? R.string.rr_anim_exit : R.string.rr_anim_enter,
                    exit == mExit, true, v -> {
                        if (mExit == exit) return;
                        mExit = exit;
                        mGalleryAnchor = selected();
                        mSheet = sheetFor(selected());
                        render();
                    }), new LinearLayout.LayoutParams(0, -2, 1));
        }
        card.addView(tabs);
    }

    private void fitGallery(ScrollView viewport, LinearLayout grid) {
        if (grid != mGrid || grid.getWidth() <= 0
                || viewport.getHeight() <= 0) return;
        // Exclude measured controls, hint and any inline banner. A pinned banner
        // has already been subtracted from the scroll viewport by its parent.
        int available = viewport.getHeight() - (mBody.getHeight() - grid.getHeight());
        int gap = dp(8);
        float font = Math.max(1f, getResources().getConfiguration().fontScale);
        int cols = Math.max(1, (grid.getWidth() + gap) / (dp(140 * font) + gap));
        int width = (grid.getWidth() + gap) / cols - gap;
        int minHeight = Math.max(dp(74 + 16 * font), Math.round(width * .46f));
        int rows = Math.max(1, (available + gap) / (minHeight + gap));
        rows = Math.min(rows, (GALLERY_STYLES.length + cols - 1) / cols);
        int height = Math.max(minHeight, available);
        if (cols == mGalleryColumns && rows == mGalleryRows && height == mGalleryHeight) return;
        mGalleryColumns = cols;
        mGalleryRows = rows;
        mGalleryHeight = height;
        showSheet(sheetFor(mGalleryAnchor));
    }

    private int sheetFor(int style) {
        return (style - GALLERY_SECTIONS[sectionFor(style)]) / pageSize();
    }

    private void renderEditor() {
        mCategories = new LinearLayout(this);
        mBody.addView(mCategories);
        space(mBody, 6);
        mGrid = new LinearLayout(this) {
            private float x, y;
            private final int slop = android.view.ViewConfiguration.get(getContext())
                    .getScaledTouchSlop();

            @Override
            public boolean onInterceptTouchEvent(MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        x = event.getX();
                        y = event.getY();
                        break;
                    case MotionEvent.ACTION_MOVE:
                        float dx = Math.abs(event.getX() - x);
                        if (dx > slop && dx > Math.abs(event.getY() - y)) {
                            getParent().requestDisallowInterceptTouchEvent(true);
                            return true;
                        }
                        break;
                }
                return false;
            }

            @Override
            public boolean onTouchEvent(MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                    float delta = event.getX() - x;
                    if (Math.abs(delta) > Math.max(2 * slop, dp(32))
                            && Math.abs(delta) > Math.abs(event.getY() - y)) {
                        boolean next = (delta < 0) != (getLayoutDirection() == LAYOUT_DIRECTION_RTL);
                        showSheet(mSheet + (next ? 1 : -1));
                    }
                }
                return true;
            }
        };
        mGrid.setOrientation(LinearLayout.VERTICAL);
        mBody.addView(mGrid);
        mPages = new LinearLayout(this);
        mPages.setGravity(Gravity.CENTER);
        mBody.addView(mPages);
        showSheet(sheetFor(mGalleryAnchor));

        space(mBody, 6);
        TextView hint = label(RrAnimationStyle.active(this, IN_KEYS[mPage], UserHandle.myUserId())
                ? R.string.rr_anim_gallery_hint : R.string.rr_anim_auto_save_disabled,
                13, mSubtext, false);
        hint.setGravity(Gravity.CENTER);
        mBody.addView(hint);
    }

    // Style IDs are contiguous. Filter only the gallery, keeping global
    // search and both persisted direction selections independent of browsing.
    private static final int[] GALLERY_SECTIONS = {RrAnimationStyle.DEFAULT,
            RrAnimationStyle.PIXEL_DISSOLVE, RrAnimationStyle.PULSE_COLLAPSE,
            RrAnimationStyle.UNICORN_RUSH, RrAnimationStyle.SLIM_PIE};
    private static final int[] SECTION_LABELS = {R.string.rr_anim_classic,
            R.string.rr_anim_motion, R.string.rr_anim_rr, R.string.rr_anim_aokp,
            R.string.rr_anim_slim};

    private static int sectionFor(int style) {
        for (int i = GALLERY_SECTIONS.length - 1; i > 0; --i) {
            if (style >= GALLERY_SECTIONS[i]) return i;
        }
        return 0;
    }

    private void addSections(int active) {
        android.widget.HorizontalScrollView strip = new android.widget.HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        strip.setFillViewport(true);
        LinearLayout tabs = new LinearLayout(this);
        strip.addView(tabs, new FrameLayout.LayoutParams(-2, -2));
        mCategories.addView(strip, new LinearLayout.LayoutParams(0, -2, 1));
        for (int i = 0; i < GALLERY_SECTIONS.length; i++) {
            int start = GALLERY_SECTIONS[i];
            View tab = galleryTab(SECTION_LABELS[i], active == i, false, v -> {
                mGalleryAnchor = start;
                showSheet(0);
            });
            tab.setMinimumWidth(dp(48));
            tab.setPaddingRelative(dp(6), 0, dp(6), 0);
            tabs.addView(tab, new LinearLayout.LayoutParams(-2, -2, 1));
            if (active == i) {
                tab.post(() -> strip.scrollTo(tab.getLeft()
                        + (tab.getWidth() - strip.getWidth()) / 2, 0));
            }
        }
    }

    private void showSheet(int index) {
        int[] list = GALLERY_STYLES;
        int size = pageSize();
        int section = sectionFor(mGalleryAnchor);
        int start = GALLERY_SECTIONS[section];
        int end = section + 1 < GALLERY_SECTIONS.length
                ? GALLERY_SECTIONS[section + 1] : list.length;
        int count = (end - start + size - 1) / size;
        mSheet = Math.max(0, Math.min(count - 1, index));
        int first = start + mSheet * size;
        if (sheetFor(mGalleryAnchor) != mSheet) mGalleryAnchor = first;
        int columns = Math.min(mGalleryColumns, end - start);
        int rows = Math.min(mGalleryRows, (end - start + columns - 1) / columns);
        mCategories.removeAllViews();
        addSections(section);
        ImageButton search = iconButton(android.R.drawable.ic_menu_search,
                R.string.rr_anim_search, Color.TRANSPARENT, mText);
        search.setOnClickListener(v -> searchStyles());
        mCategories.addView(search, new LinearLayout.LayoutParams(dp(48), dp(48)));

        mGrid.removeAllViews();
        for (int offset = 0; offset < rows * columns; offset += columns) {
            LinearLayout row = new LinearLayout(this);
            row.setBaselineAligned(false);
            for (int col = 0; col < columns; col++) {
                int pos = first + offset + col;
                View cell = pos < end ? galleryTile(list[pos]) : new View(this);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
                if (col > 0) lp.setMarginStart(dp(8));
                row.addView(cell, lp);
            }
            row.setMinimumHeight(dp(compact() ? 70 : 82));
            if (offset != 0) space(mGrid, 8);
            int h = -2;
            if (mGalleryHeight > 0) {
                int usable = mGalleryHeight - dp(8) * (rows - 1);
                int n = offset / columns;
                h = usable * (n + 1) / rows - usable * n / rows;
            }
            mGrid.addView(row, new LinearLayout.LayoutParams(-1, h));
        }
        mPages.removeAllViews();
        for (int i = 0; i < count; i++) {
            final int target = i;
            FrameLayout slot = new FrameLayout(this);
            slot.setContentDescription(getString(R.string.rr_anim_page, i + 1, count));
            slot.setSelected(i == mSheet);
            slot.setFocusable(true);
            slot.setOnClickListener(v -> showSheet(target));
            View dot = new View(this);
            int d = dp(i == mSheet ? 10 : 7);
            dot.setBackground(round(i == mSheet ? accentOn(mSurface) : ColorUtils.setAlphaComponent(
                    mSubtext, 125), 6));
            slot.addView(dot, new FrameLayout.LayoutParams(d, d, Gravity.CENTER));
            if (count > 7 && Math.abs(i - mSheet) > 2
                    && i != 0 && i != count - 1) continue;
            mPages.addView(slot, new LinearLayout.LayoutParams(Math.min(dp(48), Math.max(dp(24),
                    mGrid.getWidth() / Math.min(7, count))), dp(48)));
        }
    }

    private boolean compact() {
        return getResources().getConfiguration().screenHeightDp < 790;
    }

    private void choose(int style) {
        stopPreview();
        if (mExit) mOut = style;
        else mIn = style;
        // Also freeze the legacy exit value before replacing the shared entry setting.
        if (!saveDirectionStyles()) {
            showSaveError();
            reloadEditorSettings();
        }
        mSelectedStyleLabel.setText(NAMES[selected()]);
        mSelectedStyleLabel.setTooltipText(getString(DESCRIPTIONS[selected()]));
        mGalleryAnchor = selected();
        if (mPage == WINDOW) {
            ((ImageView) mPreview).setImageBitmap(galleryBitmap(selected()));
        }
        showSheet(sheetFor(selected()));
    }

    private void searchStyles() {
        android.widget.EditText query = new android.widget.EditText(this);
        query.setSingleLine();
        query.setHint(R.string.rr_anim_search);
        query.setTextColor(mText);
        query.setBackgroundTintList(ColorStateList.valueOf(mAccent));
        LinearLayout results = vertical();
        ScrollView scroll = new ScrollView(this);
        scroll.addView(results);
        LinearLayout box = vertical();
        box.setPadding(dp(16), dp(12), dp(16), 0);
        box.addView(query);
        box.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        AlertDialog dialog = new AlertDialog.Builder(this).setView(box)
                .setNegativeButton(android.R.string.cancel, null).create();
        Runnable filter = () -> {
            results.removeAllViews();
            String term = query.getText().toString().trim().toLowerCase(Locale.ROOT);
            for (int style : GALLERY_STYLES) {
                if (!getString(NAMES[style]).toLowerCase(Locale.ROOT).contains(term)) continue;
                Button hit = button(NAMES[style], style == selected());
                if (style != selected()) hit.setTextColor(mText);
                hit.setOnClickListener(v -> {
                    dialog.dismiss();
                    choose(style);
                });
                results.addView(hit);
            }
            if (results.getChildCount() == 0) {
                results.addView(label(R.string.rr_anim_no_results, 15, mSubtext, false));
            }
            scroll.scrollTo(0, 0);
        };
        query.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            public void afterTextChanged(android.text.Editable s) { filter.run(); }
        });
        filter.run();
        dialog.show();
    }

    private void showOptions(View anchor) {
        android.widget.PopupMenu menu = new android.widget.PopupMenu(this, anchor);
        if (mPage == POWER) menu.getMenu().add(R.string.rr_anim_action_style)
                .setOnMenuItemClickListener(item -> {
                    int[] values = {RrAnimationStyle.DEFAULT, RrAnimationStyle.ZOOM,
                            RrAnimationStyle.FADE};
                    String[] labels = {getString(R.string.rr_anim_default),
                            getString(R.string.rr_anim_scale), getString(R.string.rr_anim_fade)};
                    int checked = mAction == values[1] ? 1 : mAction == values[2] ? 2 : 0;
                    new AlertDialog.Builder(this).setTitle(R.string.rr_anim_action_style)
                            .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                                if (!put(RrAnimationStyle.POWER_ACTION, values[which])) showSaveError();
                                mAction = readStyle(RrAnimationStyle.POWER_ACTION);
                                dialog.dismiss();
                                render();
                            }).setNegativeButton(android.R.string.cancel, null).show();
                    return true;
                });
        menu.getMenu().add(R.string.rr_anim_reset).setOnMenuItemClickListener(item -> {
            boolean ok = put(IN_KEYS[mPage], RrAnimationStyle.DEFAULT);
            ok &= put(OUT_KEYS[mPage], RrAnimationStyle.DEFAULT);
            ok &= put(SPEED_KEYS[mPage], RrAnimationStyle.DEFAULT_SPEED);
            if (mPage == POWER) ok &= put(RrAnimationStyle.POWER_ACTION, RrAnimationStyle.DEFAULT);
            if (!ok) showSaveError();
            reloadEditorSettings();
            mGalleryAnchor = selected();
            mSheet = sheetFor(selected());
            render();
            return true;
        });
        menu.show();
    }

    private int minimumSpeed() {
        return RrAnimationStyle.minimumSpeed(SPEED_KEYS[mPage]);
    }

    private void updateSpeed(TextView text) {
        text.setText(getString(R.string.rr_anim_speed_value,
                String.format(Locale.getDefault(), mSpeed % 10 == 0 ? "%.1f" : "%.2f",
                        mSpeed / 100f)));
    }

    private void createPreview() {
        LinearLayout previewCard = vertical();
        previewCard.setBackground(sectionGradient(mPage, 0.19f, 0.08f, 26));
        previewCard.setPadding(dp(10), dp(10), dp(10), dp(8));
        mBanner.addView(previewCard, new LinearLayout.LayoutParams(-1, -2));

        FrameLayout stage = new FrameLayout(this);
        stage.setBackground(round(sectionColor(mPage, 0.62f, 0.11f), 19));
        stage.setClipToOutline(true);
        stage.setMinimumHeight(dp(compact() ? 88 : 122));
        previewCard.addView(stage, new LinearLayout.LayoutParams(-1, -2));
        prepareArtwork();
        if (mPage == WINDOW) {
            ImageView window = artwork(selected());
            window.setScaleType(ImageView.ScaleType.CENTER_CROP);
            int height = getResources().getConfiguration().screenHeightDp;
            int previewHeight = Math.max(116, Math.min(220, Math.round(height * .20f)));
            // On narrow panes crop only the outer glow, keeping the panel visible.
            int width = getResources().getConfiguration().screenWidthDp;
            int pane = width >= 620 && height < 680 ? width / 2 : width;
            previewHeight = Math.min(previewHeight, Math.max(110, (pane - 52) * 3 / 5));
            stage.addView(window, new FrameLayout.LayoutParams(-1, dp(previewHeight), Gravity.CENTER));
            mPreview = window;
        } else if (mPage == TOAST) {
            TextView toast = label(R.string.rr_anim_preview_toast, 14, Color.WHITE, true);
            toast.setGravity(Gravity.CENTER);
            toast.setMaxLines(2);
            toast.setPaddingRelative(dp(16), dp(12), dp(16), dp(12));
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
        } else if (mPage == DIALOG) {
            LinearLayout sample = vertical();
            sample.setPadding(dp(16), dp(10), dp(16), dp(10));
            int surface = sectionColor(DIALOG, .45f, .20f);
            sample.setBackground(round(surface, 18));
            sample.addView(label(R.string.rr_anim_test_dialog, 15, Color.WHITE, true));
            space(sample, 6);
            View line = new View(this);
            line.setBackground(round(0x66FFFFFF, 2));
            sample.addView(line, new LinearLayout.LayoutParams(dp(128), dp(4)));
            space(sample, 6);
            TextView ok = label(android.R.string.ok, 13, accentOn(surface), true);
            ok.setGravity(Gravity.END);
            sample.addView(ok);
            stage.addView(sample, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
            mPreview = sample;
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

        observePreviewAccent(mPreview);
        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setPaddingRelative(dp(6), dp(4), 0, 0);
        mSelectedStyleLabel = label(NAMES[selected()], 15, Color.WHITE, true);
        footer.addView(mSelectedStyleLabel, new LinearLayout.LayoutParams(0, -2, 1));
        if (mPage == TOAST || mPage == DIALOG) {
            Button test = button(mPage == DIALOG ? R.string.rr_anim_test_dialog
                    : R.string.rr_anim_test_toast, false);
            test.setTextSize(14);
            test.setTextColor(Color.WHITE);
            test.setBackground(ripple(0x20FFFFFF, 24));
            test.setPaddingRelative(dp(12), 0, dp(12), 0);
            test.setOnClickListener(v -> {
                if (mPage == DIALOG) showTestDialog();
                else showTestToast();
            });
            Configuration config = getResources().getConfiguration();
            int pane = config.screenWidthDp;
            if (pane >= 620 && config.screenHeightDp < 680) pane /= 2;
            if (pane < 360 || config.fontScale > 1.15f) {
                // Keep the style name and Play readable on narrow panes.
                previewCard.addView(test, new LinearLayout.LayoutParams(-1, -2));
            } else {
                LinearLayout.LayoutParams testParams = new LinearLayout.LayoutParams(-2, -2);
                testParams.setMarginEnd(dp(8));
                footer.addView(test, testParams);
            }
        }
        ImageButton play = iconButton(R.drawable.rr_anim_ic_play, R.string.rr_anim_play,
                mAccent, mOnAccent);
        footer.addView(play, new LinearLayout.LayoutParams(dp(48), dp(48)));
        play.setOnClickListener(v -> playPreview());
        mSelectedStyleLabel.setTooltipText(getString(DESCRIPTIONS[selected()]));
        previewCard.addView(footer);
        LinearLayout speedCard = new LinearLayout(this);
        speedCard.setGravity(Gravity.CENTER_VERTICAL);
        speedCard.setPaddingRelative(dp(6), 0, 0, 0);
        mSpeed = Math.max(minimumSpeed(), mSpeed);
        TextView speed = label(R.string.rr_anim_speed, 14, Color.WHITE, true);
        updateSpeed(speed);
        speedCard.addView(speed, new LinearLayout.LayoutParams(-2, -2));
        SeekBar slider = new SeekBar(this);
        slider.setMax((RrAnimationStyle.MAX_SPEED - minimumSpeed()) / SPEED_STEP);
        slider.setProgress((mSpeed - minimumSpeed()) / SPEED_STEP);
        slider.setContentDescription(getString(R.string.rr_anim_speed));
        int sliderColor = accentOn(sectionColor(mPage, .68f, .19f));
        slider.setProgressTintList(ColorStateList.valueOf(sliderColor));
        slider.setThumbTintList(ColorStateList.valueOf(sliderColor));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            private boolean mDragging;
            @Override public void onStartTrackingTouch(SeekBar s) { stopPreview(); mDragging = true; }
            @Override public void onStopTrackingTouch(SeekBar s) {
                mDragging = false;
                saveSpeed(speed, s);
            }
            @Override public void onProgressChanged(SeekBar s, int value, boolean user) {
                if (!user) return;
                if (!mDragging) stopPreview();
                mSpeed = minimumSpeed() + value * SPEED_STEP;
                updateSpeed(speed);
                // Keyboard/accessibility changes have no touch tracking callbacks.
                if (!mDragging) saveSpeed(speed, s);
            }
        });
        slider.setProgressBackgroundTintList(ColorStateList.valueOf(0x66FFFFFF));
        speedCard.addView(slider, new LinearLayout.LayoutParams(0, dp(48), 1));
        previewCard.addView(speedCard);
        addDirections(previewCard);
    }

    private void showTestDialog() {
        if (mTestDialog != null || isFinishing() || isDestroyed()) return;
        final AlertDialog dialog = new AlertDialog.Builder(this,
                android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(R.string.rr_anim_test_dialog)
                .setMessage(RrAnimationStyle.active(this, IN_KEYS[mPage], UserHandle.myUserId())
                        ? R.string.rr_anim_dialog_message : R.string.rr_anim_dialog_disabled)
                .setPositiveButton(android.R.string.ok, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        dialog.setOnDismissListener(d -> {
            if (mTestDialog == dialog) mTestDialog = null;
        });
        mTestDialog = dialog;
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(mAccent);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(mAccent);
    }

    private void showTestToast() {
        stopPreview();
        cancelTestToast();
        // Send an ordinary text toast through SystemUI. Its own settings control
        // both directions, including the default behavior when Studio is off.
        mTestToast = Toast.makeText(this, RrAnimationStyle.active(this, IN_KEYS[mPage], UserHandle.myUserId())
                ? R.string.rr_anim_test_message : R.string.rr_anim_test_disabled,
                Toast.LENGTH_SHORT);
        mTestToast.show();
    }

    private void cancelTestToast() {
        if (mTestToast != null) {
            mTestToast.cancel();
            mTestToast = null;
        }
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
        // The still illustrates the effect. Animate a clean panel to avoid
        // applying the same distortion twice during playback.
        if (mPage == WINDOW) ((ImageView) preview).setImageBitmap(galleryBitmap(0));
        long base = mPage == WINDOW ? RrAnimationStyle.WINDOW_DURATION_MS
                : mPage == DIALOG ? (mExit ? RrAnimationStyle.DIALOG_EXIT_MS
                        : RrAnimationStyle.DIALOG_ENTER_MS)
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
        } else if (mPage == TOAST) {
            anim = RrAnimationStyle.toastAnimator(preview, style, enter,
                    RrAnimationStyle.duration(base, mSpeed));
        } else {
            anim = RrAnimationStyle.viewAnimator(preview, style, enter,
                    RrAnimationStyle.duration(base, mSpeed), dp(64));
        }
        mRunningPreview = anim;
        anim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator a) {
                if (mRunningPreview == a) {
                    mRunningPreview = null;
                    if (preview instanceof ImageView && preview == mPreview && mPage == WINDOW) {
                        ((ImageView) preview).setImageBitmap(galleryBitmap(selected()));
                    }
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
        return put(OUT_KEYS[mPage], mOut) && put(IN_KEYS[mPage], mIn);
    }

    private void saveSpeed(TextView label, SeekBar slider) {
        if (!put(SPEED_KEYS[mPage], mSpeed)) {
            showSaveError();
            mSpeed = RrAnimationStyle.speed(this, SPEED_KEYS[mPage], UserHandle.myUserId());
            updateSpeed(label);
            slider.setProgress((mSpeed - minimumSpeed()) / SPEED_STEP);
        }
    }

    private void showSaveError() {
        Toast.makeText(this, R.string.rr_anim_error, Toast.LENGTH_SHORT).show();
    }

    private void resetAll() {
        boolean ok = put(RrAnimationStyle.ENABLED, 0);
        for (int i = 0; i < IN_KEYS.length; i++) {
            ok &= put(TOGGLES[i], 1);
            ok &= put(IN_KEYS[i], RrAnimationStyle.DEFAULT);
            ok &= put(OUT_KEYS[i], RrAnimationStyle.DEFAULT);
            ok &= put(SPEED_KEYS[i], RrAnimationStyle.DEFAULT_SPEED);
        }
        ok &= put(RrAnimationStyle.POWER_ACTION, RrAnimationStyle.DEFAULT);
        if (!ok) showSaveError();
        render();
    }
}
