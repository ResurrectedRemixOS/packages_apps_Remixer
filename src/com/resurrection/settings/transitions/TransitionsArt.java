/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.resurrection.settings.transitions;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.format.DateFormat;

import androidx.core.graphics.ColorUtils;

import com.android.internal.policy.RrAnimationStyle;
import com.android.settings.R;

import java.util.Locale;

final class TransitionsArt {
    private static final int PAGE = 0xFF191113;
    private static final int CARD = 0xFF2A2224;
    private static final int CHIP = 0xFF3A2F32;
    private static final int TEXT = 0xFFF0DEE0;
    private static final int MUTED = 0xFFD6C1C4;
    private static final int FAINT = 0xFF9C8A8E;
    private static final int INK = 0xFF2B0710;
    private static final int BAR = 0xBFFFFFFF;
    private static final int[] WALLPAPER = {0xFF5A4452, 0xFF2A1D27, 0xFF0D0A0E};
    private static final float[] WALLPAPER_STOPS = {0f, 0.5f, 1f};
    private static final int[] APPS = {0xFFC2556A, 0xFF5A78C2, 0xFF4FAE86, 0xFFC2A04F, 0xFF8A63C2,
            0xFFC25A9E, 0xFF4FA6AE, 0xFF9BB04F, 0xFFD8D0D2, 0xFFC2556A, 0xFF5A78C2, 0xFF4FAE86};
    private static final int[] ROWS = {0xFFE0738A, 0xFF6F8FE0, 0xFF5CCF9F, 0xFFE0BD63, 0xFFA57FE0};

    private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint mText = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mRect = new RectF();
    private final Path mPath = new Path();
    private final float[] mRadii = new float[8];
    private final float mHue;
    private final float mSat;
    private final String mTime;
    private final int mAccent;
    private final int mInk;
    private final String mDate;
    private final String mSettings;
    private final String mToast;
    private final String[] mActions;

    TransitionsArt(Context context) {
        float[] hsl = new float[3];
        ColorUtils.colorToHSL(context.getColor(android.R.color.system_accent1_500), hsl);
        mHue = hsl[0];
        mAccent = RrAnimationStyle.accent(context);
        mInk = ink(mAccent);
        mSat = hsl[1] < 0.12f ? 0 : 1;
        mLine.setStyle(Paint.Style.STROKE);
        mLine.setStrokeCap(Paint.Cap.ROUND);
        mLine.setStrokeJoin(Paint.Join.ROUND);
        long now = System.currentTimeMillis();
        mTime = DateFormat.format(DateFormat.is24HourFormat(context) ? "H:mm" : "h:mm", now)
                .toString();
        mDate = DateFormat.format(DateFormat.getBestDateTimePattern(Locale.getDefault(),
                "EEEMMMd"), now).toString();
        mSettings = context.getString(R.string.settings_label);
        mToast = context.getString(R.string.transitions_preview_toast);
        mActions = new String[] {
                context.getString(com.android.internal.R.string.global_action_emergency),
                context.getString(com.android.internal.R.string.global_action_power_off),
                context.getString(com.android.internal.R.string.global_action_restart),
                context.getString(com.android.internal.R.string.global_action_screenshot)};
    }

    static int ink(int fill) {
        return ColorUtils.calculateContrast(Color.WHITE, fill) >= 3 ? Color.WHITE : INK;
    }

    int tone(float saturation, float lightness) {
        return ColorUtils.HSLToColor(new float[] {mHue, saturation * mSat, lightness});
    }

    private int tone(float saturation, float lightness, float alpha) {
        return ColorUtils.setAlphaComponent(tone(saturation, lightness), Math.round(255 * alpha));
    }

    void home(Canvas c, float w, float h, float rad) {
        float s = w / 142f;
        clip(c, w, h, rad, rad);
        wallpaper(c, w, h);
        mText.setTextAlign(Paint.Align.CENTER);
        text(c, mTime, w / 2, 62 * s, 30 * s, 300, 0xF0FFFFFF, w - 16 * s);
        text(c, mDate, w / 2, 76 * s, 7.5f * s, 500, 0xC7FFFFFF, w - 16 * s);
        round(c, 9 * s, h - 56 * s, w - 18 * s, 34 * s, 17 * s, 0x21FFFFFF);
        for (int i = 0; i < APPS.length; i++) {
            dot(c, (23 + (i % 4) * 32) * s, h - (107 - (i / 4) * 34) * s, 10.5f * s, APPS[i]);
        }
        round(c, w / 2 - 20 * s, h - 9 * s, 40 * s, 3 * s, 1.5f * s, BAR);
        c.restore();
    }

    void app(Canvas c, float w, float h, float rad, int rows) {
        float s = w / 142f;
        clip(c, w, h, rad, rad);
        c.drawColor(PAGE);
        mText.setTextAlign(Paint.Align.LEFT);
        text(c, mTime, 13 * s, 15 * s, 7 * s, 600, TEXT, 60 * s);
        dot(c, w - 16 * s, 12.5f * s, 2.6f * s, TEXT);
        dot(c, w - 25 * s, 12.5f * s, 2.6f * s, TEXT);
        text(c, mSettings, 12 * s, 44 * s, 18 * s, 600, TEXT, w - 24 * s);
        round(c, 10 * s, 54 * s, w - 20 * s, 22 * s, 11 * s, CARD);
        mLine.setColor(MUTED);
        mLine.setStrokeWidth(1.3f * s);
        c.drawCircle(22 * s, 65 * s, 3.4f * s, mLine);
        round(c, 32 * s, 63 * s, 46 * s, 4 * s, 2 * s, FAINT);
        hero(c, 10 * s, 84 * s, w - 20 * s, 56 * s, 14 * s);
        round(c, 20 * s, 97 * s, 50 * s, 6 * s, 3 * s, 0xF2FFFFFF);
        round(c, 20 * s, 109 * s, 70 * s, 4 * s, 2 * s, 0xB3FFFFFF);
        round(c, 20 * s, 122 * s, 34 * s, 10 * s, 5 * s, INK);
        dot(c, w - 28 * s, 112 * s, 11 * s, 0x38FFFFFF);
        for (int i = 0; i < rows; i++) {
            float y = (150 + i * 28) * s;
            round(c, 10 * s, y, w - 20 * s, 24 * s, 9 * s, CARD);
            dot(c, 23 * s, y + 12 * s, 6.5f * s, ROWS[i]);
            round(c, 36 * s, y + 7 * s, (58 - (i % 3) * 9) * s, 4 * s, 2 * s, TEXT);
            round(c, 36 * s, y + 14.5f * s, (76 - (i % 2) * 14) * s, 3 * s, 1.5f * s, FAINT);
        }
        round(c, w / 2 - 20 * s, h - 9 * s, 40 * s, 3 * s, 1.5f * s, BAR);
        c.restore();
    }

    void appBottom(Canvas c, float w, float h, float rad) {
        float full = Math.round(w * 310f / 142f);
        clip(c, w, h, 0, rad);
        c.translate(0, h - full);
        app(c, w, full, 0, 4);
        c.restore();
    }

    void toast(Canvas c, float w, float h) {
        round(c, 0, 0, w, h, h / 2, 0xFF43363A);
        mLine.setColor(0x29FFFFFF);
        mLine.setStrokeWidth(Math.max(1f, h / 46f));
        c.drawRoundRect(1, 1, w - 1, h - 1, h / 2, h / 2, mLine);
        dot(c, h * 0.5f, h * 0.5f, h * 0.28f, mAccent);
        mText.setTextAlign(Paint.Align.LEFT);
        mText.setTextSize(h * 0.34f);
        mText.setTypeface(Typeface.create(Typeface.DEFAULT, 500, false));
        Paint.FontMetrics metrics = mText.getFontMetrics();
        text(c, mToast, h * 0.98f, h * 0.53f - (metrics.ascent + metrics.descent) / 2,
                h * 0.34f, 500, TEXT, w - h * 1.3f);
    }

    void power(Canvas c, float w, float h) {
        float s = w / 122f;
        round(c, 0, 0, w, h, 22 * s, CARD);
        int[] fills = {0xFF8C1D18, mAccent, CHIP, CHIP};
        int[] inks = {Color.WHITE, mInk, TEXT, TEXT};
        mText.setTextAlign(Paint.Align.CENTER);
        mLine.setStrokeWidth(1.9f * s);
        for (int i = 0; i < 4; i++) {
            float cx = (i % 2 == 0 ? 0.27f : 0.73f) * w;
            float cy = (i < 2 ? 38 : 106) * s;
            dot(c, cx, cy, 20 * s, fills[i]);
            mLine.setColor(inks[i]);
            if (i == 0) {
                for (int a = 0; a < 3; a++) {
                    double angle = a * Math.PI / 3 + Math.PI / 2;
                    float dx = (float) Math.cos(angle) * 7 * s;
                    float dy = (float) Math.sin(angle) * 7 * s;
                    c.drawLine(cx - dx, cy - dy, cx + dx, cy + dy, mLine);
                }
            } else if (i == 1) {
                mRect.set(cx - 7 * s, cy - 6.5f * s, cx + 7 * s, cy + 7.5f * s);
                c.drawArc(mRect, -60, 300, false, mLine);
                c.drawLine(cx, cy - 9 * s, cx, cy - s, mLine);
            } else if (i == 2) {
                mRect.set(cx - 7 * s, cy - 7 * s, cx + 7 * s, cy + 7 * s);
                c.drawArc(mRect, -34.4f, 286.5f, false, mLine);
                mPath.rewind();
                mPath.moveTo(cx + 6.6f * s, cy - 8.6f * s);
                mPath.lineTo(cx + 6 * s, cy - 3.6f * s);
                mPath.lineTo(cx + 1.2f * s, cy - 5.2f * s);
                c.drawPath(mPath, mLine);
            } else {
                c.drawRoundRect(cx - 5.5f * s, cy - 8.5f * s, cx + 5.5f * s, cy + 8.5f * s,
                        2.5f * s, 2.5f * s, mLine);
                c.drawLine(cx - 2 * s, cy + 5 * s, cx + 2 * s, cy + 5 * s, mLine);
            }
            text(c, mActions[i], cx, cy + 32 * s, 8 * s, 500, MUTED, 52 * s);
        }
    }

    void mini(Canvas c, float w, float h, float rad) {
        float s = w / 62f;
        clip(c, w, h, rad, rad);
        c.drawColor(PAGE);
        round(c, 6 * s, 8 * s, 24 * s, 5 * s, 2.5f * s, TEXT);
        hero(c, 6 * s, 19 * s, w - 12 * s, 24 * s, 6 * s);
        round(c, 11 * s, 26 * s, 20 * s, 3.5f * s, 1.7f * s, 0xF2FFFFFF);
        round(c, 11 * s, 33 * s, 30 * s, 2.5f * s, 1.2f * s, 0xB3FFFFFF);
        for (int i = 0; i < 4; i++) {
            float y = (49 + i * 11) * s;
            round(c, 6 * s, y, w - 12 * s, 8.5f * s, 3.5f * s, CARD);
            dot(c, 11.5f * s, y + 4.25f * s, 2.3f * s, ROWS[i]);
            round(c, 17 * s, y + 3 * s, (26 - i * 3) * s, 2.5f * s, 1.2f * s, MUTED);
        }
        c.restore();
    }

    void miniHome(Canvas c, float w, float h, float rad) {
        float s = w / 62f;
        clip(c, w, h, rad, rad);
        wallpaper(c, w, h);
        for (int i = 0; i < 8; i++) {
            dot(c, (10.5f + (i % 4) * 13.7f) * s, h - (26 - (i / 4) * 14) * s, 4.3f * s,
                    APPS[(i + (i > 3 ? 2 : 0)) % 4]);
        }
        c.restore();
    }

    void wide(Canvas c, float w, float h, float rad) {
        float s = w / 136f;
        clip(c, w, h, rad, rad);
        c.drawColor(PAGE);
        hero(c, 8 * s, 8 * s, 52 * s, h - 16 * s, 10 * s);
        round(c, 15 * s, 17 * s, 26 * s, 5 * s, 2.5f * s, 0xF2FFFFFF);
        round(c, 15 * s, 27 * s, 36 * s, 3.5f * s, 1.7f * s, 0xB3FFFFFF);
        round(c, 15 * s, h - 25 * s, 22 * s, 9 * s, 4.5f * s, INK);
        for (int i = 0; i < 3; i++) {
            float y = (8 + i * 19.5f) * s;
            round(c, 66 * s, y, 62 * s, 17 * s, 6 * s, CARD);
            dot(c, 75 * s, y + 8.5f * s, 4 * s, ROWS[i]);
            round(c, 84 * s, y + 6.5f * s, (34 - i * 6) * s, 4 * s, 2 * s, MUTED);
        }
        c.restore();
    }

    private void clip(Canvas c, float w, float h, float top, float bottom) {
        c.save();
        mRadii[0] = mRadii[1] = mRadii[2] = mRadii[3] = top;
        mRadii[4] = mRadii[5] = mRadii[6] = mRadii[7] = bottom;
        mPath.rewind();
        mPath.addRoundRect(0, 0, w, h, mRadii, Path.Direction.CW);
        c.clipPath(mPath);
    }

    private void wallpaper(Canvas c, float w, float h) {
        mFill.setColor(Color.WHITE);
        mFill.setShader(new LinearGradient(0, 0, w * 0.4f, h, WALLPAPER, WALLPAPER_STOPS,
                Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, mFill);
        mFill.setShader(new RadialGradient(w * 0.82f, h * 0.14f, w * 0.95f,
                tone(0.9f, 0.5f, 0.55f), tone(0.9f, 0.5f, 0f), Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, mFill);
        mFill.setShader(null);
    }

    private void hero(Canvas c, float x, float y, float w, float h, float radius) {
        mFill.setColor(Color.WHITE);
        mFill.setShader(new LinearGradient(x, y, x + w, y + h, tone(0.95f, 0.5f),
                tone(0.85f, 0.24f), Shader.TileMode.CLAMP));
        c.drawRoundRect(x, y, x + w, y + h, radius, radius, mFill);
        mFill.setShader(null);
    }

    private void round(Canvas c, float x, float y, float w, float h, float radius, int color) {
        mFill.setColor(color);
        c.drawRoundRect(x, y, x + w, y + h, radius, radius, mFill);
    }

    private void dot(Canvas c, float x, float y, float radius, int color) {
        mFill.setColor(color);
        c.drawCircle(x, y, radius, mFill);
    }

    private void text(Canvas c, String value, float x, float y, float size, int weight, int color,
            float max) {
        mText.setTypeface(Typeface.create(Typeface.DEFAULT, weight, false));
        mText.setTextSize(size);
        mText.setColor(color);
        CharSequence fit = TextUtils.ellipsize(value, mText, max, TextUtils.TruncateAt.END);
        c.drawText(fit, 0, fit.length(), x, y, mText);
    }
}
