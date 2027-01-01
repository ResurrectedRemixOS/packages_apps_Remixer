/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.resurrection.settings.transitions;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import com.android.internal.policy.RrAnimationStyle;

public class TransitionsStageView extends View {
    private final Paint mScrim = new Paint();
    private final float mDp;
    private TransitionsFx mFx;
    private TransitionsScene mScene;
    private TransitionsFx.Page mHome;
    private TransitionsFx.Page mApp;
    private TransitionsFx.Page mShort;
    private TransitionsFx.Page mToast;
    private TransitionsFx.Page mPower;
    private int mDrawn = -1;

    public TransitionsStageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mDp = getResources().getDisplayMetrics().density;
        mScrim.setColor(Color.BLACK);
    }

    void bind(TransitionsFx fx, TransitionsScene scene) {
        mFx = fx;
        mScene = scene;
    }

    void resetHome() {
        mHome = null;
        invalidate();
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
    protected void onDraw(Canvas canvas) {
        if (mScene == null) {
            return;
        }
        mScene.advance(SystemClock.uptimeMillis());
        mDrawn = mScene.phase;

        final int w = getWidth();
        final int h = getHeight();
        final float corner = 14 * mDp;
        final TransitionsScene scene = mScene;
        final int phase = scene.phase;
        final float p = scene.progress;
        final boolean appearing = phase == TransitionsScene.APPEARING;
        final int in = scene.on ? scene.styleIn : RrAnimationStyle.DEFAULT;
        final int out = scene.on ? scene.styleOut : RrAnimationStyle.DEFAULT;
        final TransitionsArt art = mFx.art();
        if (scene.surface != TransitionsFx.TOASTS && stale(mHome, w, h)) {
            mHome = mFx.page(w, h, (c, lw, lh) -> art.home(c, lw, lh, corner));
        }
        if (scene.surface == TransitionsFx.WINDOWS) {
            mShort = mToast = mPower = null;
            if (stale(mApp, w, h)) {
                mApp = mFx.page(w, h, (c, lw, lh) -> art.app(c, lw, lh, corner, 5));
            }
            if (phase == TransitionsScene.HIDDEN) {
                canvas.drawBitmap(mHome.bitmap, 0, 0, null);
            } else if (phase == TransitionsScene.SHOWN) {
                canvas.drawBitmap(mApp.bitmap, 0, 0, null);
            } else if (appearing && RrAnimationStyle.destroysOutgoingWindow(in)) {
                canvas.drawBitmap(mApp.bitmap, 0, 0, null);
                mFx.draw(canvas, in, mHome, 0, 0, false, p, TransitionsFx.WINDOWS);
            } else {
                canvas.drawBitmap(mHome.bitmap, 0, 0, null);
                mFx.draw(canvas, appearing ? in : out, mApp, 0, 0, appearing, p,
                        TransitionsFx.WINDOWS);
            }
            return;
        }
        final TransitionsFx.Page layer;
        final int x;
        final int y;
        if (scene.surface == TransitionsFx.TOASTS) {
            mHome = mApp = mPower = null;
            if (stale(mShort, w, h)) {
                mShort = mFx.page(w, h, (c, lw, lh) -> art.app(c, lw, lh, corner, 4));
            }
            canvas.drawBitmap(mShort.bitmap, 0, 0, null);
            final int tw = Math.round(w * 0.9f);
            final int th = Math.round(tw * 46f / 222f);
            if (stale(mToast, tw, th)) {
                mToast = mFx.page(tw, th, art::toast);
            }
            layer = mToast;
            x = (w - tw) / 2;
            y = h - th - Math.round(26 * mDp);
        } else {
            mApp = mShort = mToast = null;
            final float shown = phase == TransitionsScene.HIDDEN ? 0f
                    : phase == TransitionsScene.SHOWN ? 1f : TransitionsFx.ease(appearing, p);
            canvas.drawBitmap(mHome.bitmap, 0, 0, null);
            mScrim.setAlpha(Math.round(255 * 0.55f * shown));
            canvas.drawRect(0, 0, w, h, mScrim);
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
            canvas.drawBitmap(layer.bitmap, x, y, null);
        } else if (phase != TransitionsScene.HIDDEN) {
            mFx.draw(canvas, appearing ? in : out, layer, x, y, appearing, p, scene.surface);
        }
    }

    private static boolean stale(TransitionsFx.Page page, int w, int h) {
        return page == null || page.bitmap.getWidth() != w || page.bitmap.getHeight() != h;
    }
}
