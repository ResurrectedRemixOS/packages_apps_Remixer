/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.resurrection.settings.transitions;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewOutlineProvider;

import com.android.internal.policy.RrAnimationStyle;

public class TransitionsTileView extends View {
    private static final int LEAD = 0;
    private static final int EFFECT = 1;
    private static final int REST = 2;
    private static final int RESET = 3;
    private static final int STILL = 4;
    private static final double RESET_MS = 200;

    private TransitionsFx mFx;
    private TransitionsScene mScene;
    private TransitionsFx.Page mPage;
    private TransitionsFx.Page mHome;
    private int mStyle;
    private int mIndex;
    private int mDrawn = -1;
    private float mProgress;

    public TransitionsTileView(Context context, AttributeSet attrs) {
        super(context, attrs);
        final float radius = 9 * getResources().getDisplayMetrics().density;
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        setClipToOutline(true);
    }

    void bind(TransitionsFx fx, TransitionsScene scene, TransitionsFx.Page page,
            TransitionsFx.Page home, int style, int index) {
        mFx = fx;
        mScene = scene;
        mPage = page;
        mHome = home;
        mStyle = style;
        mIndex = index;
    }

    void setHome(TransitionsFx.Page home) {
        mHome = home;
        invalidate();
    }

    void tick(long now) {
        final int segment = segment(now);
        if (segment == mDrawn && segment != EFFECT && segment != RESET) {
            return;
        }
        invalidate();
    }

    private int segment(long now) {
        if (mScene.still(now)) {
            return STILL;
        }
        final boolean enter = mScene.direction == 0;
        final double effect = 110000d / mScene.speed;
        final double lead = enter ? 200 : 350;
        final double rest = enter ? 350 : 200;
        final double total = lead + effect + rest + RESET_MS;
        double t = (Math.max(0L, now - mScene.start) + total - ((mIndex * 7) % 15) * total / 15)
                % total;
        if (t < lead) {
            return LEAD;
        }
        if ((t -= lead) < effect) {
            mProgress = (float) (t / effect);
            return EFFECT;
        }
        if ((t -= effect) < rest) {
            return REST;
        }
        mProgress = (float) ((t - rest) / RESET_MS);
        return RESET;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mScene == null) {
            return;
        }
        final boolean enter = mScene.direction == 0;
        final int segment = segment(SystemClock.uptimeMillis());
        mDrawn = segment;
        canvas.drawBitmap(mHome.bitmap, 0, 0, null);
        if (segment == STILL) {
            mFx.draw(canvas, mStyle, mPage, 0, 0, enter, 0.5f, mScene.surface);
        } else if (segment == EFFECT) {
            mFx.draw(canvas, mStyle, mPage, 0, 0, enter, mProgress, mScene.surface);
        } else if (segment == RESET) {
            mFx.draw(canvas, RrAnimationStyle.FADE, mPage, 0, 0, !enter, mProgress,
                    TransitionsFx.WINDOWS);
        } else if (enter == (segment == REST)) {
            canvas.drawBitmap(mPage.bitmap, 0, 0, null);
        }
    }
}
