/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.resurrection.settings.transitions;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.PathInterpolator;

import androidx.core.graphics.ColorUtils;

public class TransitionsSwitchView extends View {
    private static final PathInterpolator EASE = new PathInterpolator(0.2f, 0f, 0f, 1f);

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float mEdge;
    private ValueAnimator mAnimator;
    private boolean mChecked;
    private float mProgress;
    private int mTrackOn;
    private int mTrackOff;
    private int mKnobOn;
    private int mKnobOff;

    public TransitionsSwitchView(Context context, AttributeSet attrs) {
        super(context, attrs);
        mEdge = 4 * getResources().getDisplayMetrics().density;
    }

    void setColors(int trackOn, int trackOff, int knobOn, int knobOff) {
        mTrackOn = trackOn;
        mTrackOff = trackOff;
        mKnobOn = knobOn;
        mKnobOff = knobOff;
        invalidate();
    }

    void setChecked(boolean checked, boolean animate) {
        if (mChecked == checked) {
            return;
        }
        mChecked = checked;
        if (mAnimator != null) {
            mAnimator.cancel();
            mAnimator = null;
        }
        final float target = checked ? 1f : 0f;
        if (!animate || !isLaidOut() || !ValueAnimator.areAnimatorsEnabled()) {
            mProgress = target;
            invalidate();
            return;
        }
        mAnimator = ValueAnimator.ofFloat(mProgress, target);
        mAnimator.setDuration(160);
        mAnimator.setInterpolator(EASE);
        mAnimator.addUpdateListener(animation -> {
            mProgress = (float) animation.getAnimatedValue();
            invalidate();
        });
        mAnimator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (mAnimator != null) {
            mAnimator.cancel();
            mAnimator = null;
            mProgress = mChecked ? 1f : 0f;
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final float w = getWidth();
        final float h = getHeight();
        final float half = h / 2f;
        mPaint.setColor(ColorUtils.blendARGB(mTrackOff, mTrackOn, mProgress));
        canvas.drawRoundRect(0, 0, w, h, half, half, mPaint);
        final float along = half + (w - h) * mProgress;
        mPaint.setColor(ColorUtils.blendARGB(mKnobOff, mKnobOn, mProgress));
        canvas.drawCircle(isLayoutRtl() ? w - along : along, half, half - mEdge, mPaint);
    }
}
