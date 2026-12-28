/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.resurrection.settings.transitions;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.PathInterpolator;

import com.android.internal.policy.RrAnimationStyle;

public class TransitionsStageView extends View {
    private static final int FRAME = 0xFF0B0809;
    private static final float CENTER_DP = 230;
    private static final PathInterpolator EASE = new PathInterpolator(0.25f, 0.1f, 0.25f, 1f);

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBitmap = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint mFade = new Paint();
    private final Path mOuter = new Path();
    private final Path mInner = new Path();
    private final float[] mRadii = new float[8];
    private final float mDp;
    private TransitionsFx mFx;
    private TransitionsScene mScene;
    private TransitionsFx.Page mHome;
    private TransitionsFx.Page mApp;
    private TransitionsFx.Page mBottom;
    private TransitionsFx.Page mToast;
    private TransitionsFx.Page mPower;
    private ValueAnimator mAnimator;
    private boolean mSlice;
    private float mMorph;
    private float mFadeTop = -1;
    private float mFadeBottom = -1;
    private int mDrawn = -1;

    public TransitionsStageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mDp = getResources().getDisplayMetrics().density;
        mShadow.setColor(FRAME);
        mShadow.setShadowLayer(34 * mDp, 0, 18 * mDp, 0x8C000000);
        mFade.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
    }

    void bind(TransitionsFx fx, TransitionsScene scene) {
        mFx = fx;
        mScene = scene;
    }

    void setSlice(boolean slice, boolean animate) {
        if (mSlice == slice) {
            return;
        }
        mSlice = slice;
        if (mAnimator != null) {
            mAnimator.cancel();
            mAnimator = null;
        }
        final float target = slice ? 1f : 0f;
        if (!animate || !isLaidOut() || !ValueAnimator.areAnimatorsEnabled()) {
            mMorph = target;
            invalidate();
            return;
        }
        mAnimator = ValueAnimator.ofFloat(mMorph, target);
        mAnimator.setDuration(300);
        mAnimator.setInterpolator(EASE);
        mAnimator.addUpdateListener(animation -> {
            mMorph = (float) animation.getAnimatedValue();
            invalidate();
        });
        mAnimator.start();
    }

    void tick(long now) {
        mScene.advance(now);
        final int phase = mScene.phase;
        if (phase == mDrawn
                && (phase == TransitionsScene.HIDDEN || phase == TransitionsScene.SHOWN)) {
            return;
        }
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (mAnimator != null) {
            mAnimator.cancel();
            mAnimator = null;
            mMorph = mSlice ? 1f : 0f;
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mScene == null) {
            return;
        }
        mScene.advance(SystemClock.uptimeMillis());
        mDrawn = mScene.phase;

        final float t = mMorph;
        final int border = Math.round(5 * mDp);
        final int phoneW = Math.round(142 * mDp);
        final int phoneH = Math.round(310 * mDp);
        final float fit = Math.min(1f, (getWidth() - 28 * mDp) / (300 * mDp));
        final int sliceW = Math.round(290 * mDp * fit);
        final int sliceH = Math.round(225 * mDp * fit);
        final int sceneW = mSlice ? sliceW : phoneW;
        final int sceneH = mSlice ? sliceH : phoneH;
        final float innerW = phoneW + (sliceW - phoneW) * t;
        final float innerH = phoneH + (sliceH - phoneH) * t;
        final float topBorder = border * (1f - t);
        final float frameW = innerW + 2 * border;
        final float frameH = innerH + topBorder + border;
        float left = (getWidth() - frameW) / 2f;
        float top = CENTER_DP * mDp - frameH / 2f;
        if (t == 0f || t == 1f) {
            left = Math.round(left);
            top = Math.round(top);
        }
        final float outerBottom = (30 + 4 * t) * mDp;
        shape(mOuter, left, top, frameW, frameH, 30 * (1f - t) * mDp, outerBottom);
        shape(mInner, left + border, top + topBorder, innerW, innerH, 25 * (1f - t) * mDp,
                outerBottom - border);

        int layer = 0;
        if (mSlice) {
            layer = canvas.saveLayer(left, top, left + frameW, top + frameH, null);
        } else {
            canvas.drawRoundRect(left, top, left + frameW, top + frameH, outerBottom, outerBottom,
                    mShadow);
        }
        mPaint.setColor(FRAME);
        canvas.drawPath(mOuter, mPaint);
        mPaint.setColor(Color.BLACK);
        canvas.drawPath(mInner, mPaint);

        final int save = canvas.save();
        canvas.clipPath(mInner);
        canvas.translate(left + border, top + topBorder);
        if (innerW != sceneW || innerH != sceneH) {
            canvas.scale(innerW / sceneW, innerH / sceneH);
        }
        scene(canvas, sceneW, sceneH, fit);
        canvas.restoreToCount(save);

        if (mSlice) {
            final float bottom = top + frameH * 0.26f;
            if (mFadeTop != top || mFadeBottom != bottom) {
                mFadeTop = top;
                mFadeBottom = bottom;
                mFade.setShader(new LinearGradient(0, top, 0, bottom, Color.BLACK,
                        Color.TRANSPARENT, Shader.TileMode.CLAMP));
            }
            canvas.drawRect(left, top, left + frameW, bottom, mFade);
            canvas.restoreToCount(layer);
        }
    }

    private void shape(Path path, float x, float y, float w, float h, float top, float bottom) {
        mRadii[0] = mRadii[1] = mRadii[2] = mRadii[3] = top;
        mRadii[4] = mRadii[5] = mRadii[6] = mRadii[7] = bottom;
        path.rewind();
        path.addRoundRect(x, y, x + w, y + h, mRadii, Path.Direction.CW);
    }

    private void scene(Canvas canvas, int w, int h, float fit) {
        final TransitionsScene scene = mScene;
        final int phase = scene.phase;
        final float p = scene.progress;
        final boolean appearing = phase == TransitionsScene.APPEARING;
        final int in = scene.on ? scene.styleIn : RrAnimationStyle.DEFAULT;
        final int out = scene.on ? scene.styleOut : RrAnimationStyle.DEFAULT;
        final TransitionsArt art = mFx.art();
        if (scene.surface == TransitionsFx.WINDOWS) {
            mBottom = mToast = mPower = null;
            if (stale(mHome, w, h)) {
                mHome = mFx.page(w, h, (c, lw, lh) -> art.home(c, lw, lh, 25 * mDp));
            }
            if (stale(mApp, w, h)) {
                mApp = mFx.page(w, h, (c, lw, lh) -> art.app(c, lw, lh, 25 * mDp, 5));
            }
            if (phase == TransitionsScene.HIDDEN) {
                canvas.drawBitmap(mHome.bitmap, 0, 0, mBitmap);
            } else if (phase == TransitionsScene.SHOWN) {
                canvas.drawBitmap(mApp.bitmap, 0, 0, mBitmap);
            } else if (appearing && RrAnimationStyle.destroysOutgoingWindow(in)) {
                canvas.drawBitmap(mApp.bitmap, 0, 0, mBitmap);
                mFx.draw(canvas, in, mHome, 0, 0, false, p, TransitionsFx.WINDOWS);
            } else {
                canvas.drawBitmap(mHome.bitmap, 0, 0, mBitmap);
                mFx.draw(canvas, appearing ? in : out, mApp, 0, 0, appearing, p,
                        TransitionsFx.WINDOWS);
            }
            return;
        }
        final float shown = phase == TransitionsScene.HIDDEN ? 0f
                : phase == TransitionsScene.SHOWN ? 1f : TransitionsFx.ease(appearing, p);
        final TransitionsFx.Page layer;
        final int x;
        final int y;
        if (scene.surface == TransitionsFx.TOASTS) {
            mHome = mApp = mPower = null;
            if (stale(mBottom, w, h)) {
                mBottom = mFx.page(w, h, (c, lw, lh) -> art.appBottom(c, lw, lh, 29 * mDp));
            }
            canvas.drawBitmap(mBottom.bitmap, 0, 0, mBitmap);
            final int tw = Math.round(w * 0.77f);
            final int th = Math.round(tw * 46f / 222f);
            if (stale(mToast, tw, th)) {
                mToast = mFx.page(tw, th, art::toast);
            }
            layer = mToast;
            x = (w - tw) / 2;
            y = h - th - Math.round(52 * mDp * fit);
        } else {
            mApp = mBottom = mToast = null;
            if (stale(mHome, w, h)) {
                mHome = mFx.page(w, h, (c, lw, lh) -> art.home(c, lw, lh, 25 * mDp));
            }
            canvas.drawBitmap(mHome.bitmap, 0, 0, mBitmap);
            mPaint.setColor(Color.BLACK);
            mPaint.setAlpha(Math.round(255 * 0.55f * shown));
            canvas.drawRect(0, 0, w, h, mPaint);
            final int pw = Math.round(w * 0.86f);
            final int ph = Math.round(pw * 150f / 122f);
            if (stale(mPower, pw, ph)) {
                mPower = mFx.page(pw, ph, art::power);
            }
            layer = mPower;
            x = (w - pw) / 2;
            y = Math.round((h - ph) * 0.46f);
        }
        if (phase == TransitionsScene.SHOWN) {
            canvas.drawBitmap(layer.bitmap, x, y, mBitmap);
        } else if (phase != TransitionsScene.HIDDEN) {
            mFx.draw(canvas, appearing ? in : out, layer, x, y, appearing, p, scene.surface);
        }
    }

    private static boolean stale(TransitionsFx.Page page, int w, int h) {
        return page == null || page.bitmap.getWidth() != w || page.bitmap.getHeight() != h;
    }
}
