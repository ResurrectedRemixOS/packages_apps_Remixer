/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.resurrection.settings.transitions;

import com.android.internal.policy.RrAnimationStyle;

final class TransitionsScene {
    static final int HIDDEN = 0;
    static final int APPEARING = 1;
    static final int SHOWN = 2;
    static final int DISAPPEARING = 3;

    private static final float[][] BASE = {
            {RrAnimationStyle.WINDOW_DURATION_MS, RrAnimationStyle.WINDOW_DURATION_MS},
            {160, 120}, {300, 220}};
    private static final float REST = 450;
    private static final float HOLD = 1100;

    boolean on;
    boolean saver;
    boolean reduce;
    boolean slow;
    int surface;
    int direction;
    int styleIn;
    int styleOut;
    int speed = RrAnimationStyle.DEFAULT_SPEED;
    long start;
    int phase = SHOWN;
    float progress = 1f;

    private long mKickAt;
    private int mKickDirection;
    private long mOnce;

    boolean still(long now) {
        return !on || saver || (reduce && mOnce <= now);
    }

    private float in() {
        return BASE[surface][0] * (slow ? 4 : 1) * 100f / speed;
    }

    private float out() {
        return BASE[surface][1] * (slow ? 4 : 1) * 100f / speed;
    }

    void reset(long now) {
        start = now;
        mKickAt = now;
        mKickDirection = 0;
    }

    void kick(long now, int from) {
        mKickAt = now;
        mKickDirection = from;
        if (reduce) {
            mOnce = now + (long) (REST + in() + HOLD + out() + REST);
        }
    }

    void advance(long now) {
        phase = SHOWN;
        progress = 1f;
        if (still(now)) {
            return;
        }
        final double in = in();
        final double out = out();
        final double total = REST + in + HOLD + out + REST;
        double t = (Math.max(0L, now - mKickAt)
                + (mKickDirection != 0 ? REST + in + HOLD - 260 : REST - 140)) % total;
        if (t < REST) {
            phase = HIDDEN;
        } else if ((t -= REST) < in) {
            phase = APPEARING;
            progress = (float) (t / in);
        } else if ((t -= in) < HOLD) {
            phase = SHOWN;
        } else if ((t -= HOLD) < out) {
            phase = DISAPPEARING;
            progress = (float) (t / out);
        } else {
            phase = HIDDEN;
        }
    }
}
