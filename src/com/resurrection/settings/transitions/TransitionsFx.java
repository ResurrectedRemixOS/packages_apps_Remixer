/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.resurrection.settings.transitions;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.util.Log;

import com.android.internal.policy.RrAnimationStyle;
import com.android.internal.policy.RrFracture;
import com.android.settingslib.utils.ThreadUtils;

import com.resurrection.settings.lockwidgets.LockWidgetsUi;

import java.util.ArrayList;
import java.util.Arrays;

public final class TransitionsFx {
    public static final int WINDOWS = 0;
    public static final int TOASTS = 1;
    public static final int POWER = 2;

    private static final String TAG = "TransitionsFx";
    private static final RuntimeShader[] sMasks = new RuntimeShader[RrAnimationStyle.TIME_ECHO + 1];
    private static final ArrayList<TransitionsFx> sUsers = new ArrayList<>();
    private static int sLoad;
    private static int sAccent;
    private static boolean sReady;

    interface Painter {
        void paint(Canvas canvas, float width, float height);
    }

    public static final class Page {
        final Bitmap bitmap;
        final BitmapShader shader;
        private RrFracture mShards;

        Page(Bitmap bitmap) {
            this.bitmap = bitmap;
            shader = new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            shader.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
        }

        public Bitmap bitmap() {
            return bitmap;
        }

        RrFracture shards(int accent) {
            if (mShards == null) {
                mShards = new RrFracture(bitmap, accent);
            }
            return mShards;
        }
    }

    private static final class Empty {
        static final Shader PAGE = new BitmapShader(
                Bitmap.createBitmap(1, 1, Bitmap.Config.ALPHA_8),
                Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
    }

    private final Paint mMask = new Paint();
    private final Paint mLayer = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final LockWidgetsUi mUi;
    private final TransitionsArt mArt;
    private final int mAccent;
    private Runnable mReady;

    public TransitionsFx(Context context) {
        mAccent = RrAnimationStyle.accent(context);
        mUi = new LockWidgetsUi(context, mAccent, context.getColor(
                com.android.internal.R.color.materialColorSurfaceContainerHigh));
        mArt = new TransitionsArt(context, mUi);
    }

    LockWidgetsUi ui() {
        return mUi;
    }

    TransitionsArt art() {
        return mArt;
    }

    public void acquire(Runnable ready) {
        if (sUsers.contains(this)) {
            return;
        }
        mReady = ready;
        sUsers.add(this);
        if (sReady) {
            tint(mAccent);
            return;
        }
        sAccent = mAccent;
        if (sUsers.size() > 1) {
            return;
        }
        final int load = ++sLoad;
        final int accent = mAccent;
        ThreadUtils.postOnBackgroundThread(() -> {
            final RuntimeShader[] masks = new RuntimeShader[sMasks.length];
            for (int style = RrAnimationStyle.PIXEL_DISSOLVE; style < masks.length; style++) {
                try {
                    masks[style] = RrAnimationStyle.obtainMask(style, accent);
                } catch (RuntimeException e) {
                    Log.w(TAG, "No shader for style " + style, e);
                }
            }
            ThreadUtils.postOnMainThread(() -> loaded(load, accent, masks));
        });
    }

    private static void loaded(int load, int accent, RuntimeShader[] masks) {
        if (load != sLoad) {
            recycle(masks);
            return;
        }
        System.arraycopy(masks, 0, sMasks, 0, masks.length);
        sReady = true;
        final int wanted = sAccent;
        sAccent = accent;
        tint(wanted);
        for (TransitionsFx user : new ArrayList<>(sUsers)) {
            user.mReady.run();
        }
    }

    public void release() {
        if (!sUsers.remove(this)) {
            return;
        }
        mReady = null;
        if (!sUsers.isEmpty()) {
            for (RuntimeShader mask : sMasks) {
                if (mask != null) {
                    mask.setInputShader("page", Empty.PAGE);
                }
            }
            return;
        }
        sLoad++;
        sReady = false;
        recycle(sMasks);
        Arrays.fill(sMasks, null);
    }

    private static void tint(int accent) {
        if (accent == sAccent) {
            return;
        }
        sAccent = accent;
        for (int style = 0; style < sMasks.length; style++) {
            if (sMasks[style] != null && RrAnimationStyle.usesAccent(style)) {
                sMasks[style].setColorUniform("accent", accent);
            }
        }
    }

    private static void recycle(RuntimeShader[] masks) {
        for (int style = 0; style < masks.length; style++) {
            if (masks[style] != null) {
                RrAnimationStyle.recycleMask(style, masks[style]);
            }
        }
    }

    Page page(int width, int height, Painter painter) {
        Bitmap bitmap = Bitmap.createBitmap(Math.max(1, width), Math.max(1, height),
                Bitmap.Config.ARGB_8888);
        bitmap.setDensity(Bitmap.DENSITY_NONE);
        painter.paint(new Canvas(bitmap), width, height);
        return new Page(bitmap);
    }

    public Page wide(int width, int height, float radius) {
        return page(width, height, (canvas, w, h) -> mArt.wide(canvas, w, h, radius));
    }

    static float ease(boolean enter, float p) {
        return enter ? 1f - (1f - p) * (1f - p) : 1f - p * p;
    }

    public void draw(Canvas canvas, int style, Page page, float x, float y, boolean enter,
            float progress, int surface) {
        final float p = Math.max(0f, Math.min(1f, progress));
        final int save = canvas.save();
        if (!RrAnimationStyle.isSurfaceStyle(style)) {
            classic(canvas, style, page, x, y, enter, p, surface);
            canvas.restoreToCount(save);
            return;
        }
        final float visibility = enter ? p : 1f - p;
        final RuntimeShader mask = sReady ? sMasks[style] : null;
        canvas.translate(x, y);
        if (style == RrAnimationStyle.FRACTURE && surface == WINDOWS) {
            page.shards(mAccent).draw(canvas, visibility);
        } else if (mask == null || !canvas.isHardwareAccelerated()) {
            mLayer.setAlpha(Math.round(255 * visibility));
            canvas.drawBitmap(page.bitmap, 0, 0, mLayer);
        } else {
            final float w = page.bitmap.getWidth();
            final float h = page.bitmap.getHeight();
            mask.setInputShader("page", page.shader);
            mask.setFloatUniform("size", w, h);
            mask.setFloatUniform("visibility", visibility);
            mMask.setShader(mask);
            canvas.clipRect(0, 0, w, h);
            canvas.drawRect(0, 0, w, h, mMask);
            mMask.setShader(null);
        }
        canvas.restoreToCount(save);
    }

    private void classic(Canvas canvas, int style, Page page, float x, float y, boolean enter,
            float p, int surface) {
        final float shown = ease(enter, p);
        final float hidden = 1f - shown;
        final float w = page.bitmap.getWidth();
        final float h = page.bitmap.getHeight();
        float sx = 1f;
        float sy = 1f;
        float turn = 0f;
        float drop = 0f;
        float alpha = shown;
        float pivot = 0.5f;
        switch (style) {
            case RrAnimationStyle.ROTATION:
                turn = (enter ? -28f : 28f) * hidden;
                break;
            case RrAnimationStyle.FLIP:
                sx = 1f - 0.88f * hidden;
                break;
            case RrAnimationStyle.ZOOM:
                sx = sy = 1f - 0.16f * hidden;
                break;
            case RrAnimationStyle.SLIDE:
                drop = (surface == TOASTS ? 0.7f : 0.2f) * hidden;
                break;
            case RrAnimationStyle.BOUNCE:
                if (enter) {
                    final float t = p - 1f;
                    sx = sy = 0.78f + 0.22f * (t * t * (2.2f * t + 1.2f) + 1f);
                } else {
                    sx = sy = 1f - 0.22f * hidden;
                }
                break;
            case RrAnimationStyle.DEFAULT:
                if (surface == WINDOWS) {
                    sx = sy = 1f - 0.74f * hidden;
                    pivot = 0.8f;
                    alpha = Math.min(1f, shown * 2.4f);
                } else if (surface == TOASTS) {
                    drop = 0.5f * hidden;
                } else {
                    sx = sy = 1f - 0.08f * hidden;
                }
                break;
            default:
                break;
        }
        canvas.translate(x + w * 0.5f, y + h * (pivot + drop));
        canvas.rotate(turn);
        canvas.scale(sx, sy);
        canvas.translate(-w * 0.5f, -h * pivot);
        mLayer.setAlpha(Math.round(255 * alpha));
        canvas.drawBitmap(page.bitmap, 0, 0, mLayer);
    }
}
