/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.animations;

import com.android.internal.policy.RrAnimationStyle;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import androidx.core.graphics.ColorUtils;

/** A fixed vector in a 128 x 48 viewport. No shader, animator or frame callback. */
final class AnimationThumbnail extends View {
    private final Path mPath = new Path();
    private final Paint mPen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int mTint;
    private final boolean mStyleIsOrbit;

    AnimationThumbnail(Context context, int style, int tint) {
        super(context);
        mTint = tint;
        mStyleIsOrbit = style == RrAnimationStyle.SINGULARITY;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        mPen.setStyle(Paint.Style.STROKE);
        mPen.setStrokeCap(Paint.Cap.ROUND);
        mPen.setStrokeJoin(Paint.Join.ROUND);
        drawSymbol(style);
    }

    private void line(float... points) {
        mPath.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) mPath.lineTo(points[i], points[i + 1]);
    }

    private void ring(float x, float y, float r) {
        mPath.addCircle(x, y, r, Path.Direction.CW);
    }

    private void box(float x, float y, float w, float h) {
        mPath.addRoundRect(x, y, x + w, y + h, 3, 3, Path.Direction.CW);
    }

    private void drawSymbol(int style) {
        switch (style) {
            case RrAnimationStyle.DEFAULT:
                box(42, 8, 44, 32);
                line(43, 16, 85, 16);
                line(51, 24, 69, 24);
                line(51, 31, 61, 31);
                break;
            case RrAnimationStyle.ROTATION:
                mPath.addArc(45, 6, 83, 42, 12, 299);
                line(68, 12, 77, 11, 76, 3);
                line(54, 23, 65, 14, 74, 25, 63, 34, 54, 23);
                break;
            case RrAnimationStyle.FLIP:
                line(36, 9, 62, 15, 62, 33, 36, 39, 36, 9);
                line(66, 15, 92, 9, 92, 39, 66, 33, 66, 15);
                break;
            case RrAnimationStyle.ZOOM:
                box(54, 17, 20, 14);
                line(36, 17, 36, 6, 48, 6);
                line(80, 42, 92, 42, 92, 31);
                line(36, 6, 49, 16);
                line(92, 42, 79, 32);
                break;
            case RrAnimationStyle.SLIDE:
                box(24, 10, 36, 28);
                line(44, 24, 104, 24);
                line(92, 14, 104, 24, 92, 34);
                break;
            case RrAnimationStyle.FADE:
                for (int i = 0; i < 10; i++) line(28 + 8*i, 8 + i, 28 + 8*i, 40 - i);
                break;
            case RrAnimationStyle.BOUNCE:
                mPath.moveTo(14, 8);
                mPath.quadTo(26, 8, 36, 39);
                mPath.quadTo(56, -9, 75, 39);
                mPath.quadTo(88, 14, 102, 39);
                ring(109, 36, 4);
                break;
            case RrAnimationStyle.PIXEL_DISSOLVE:
                for (int i = 0; i < 7; i++) {
                    for (int j = 0; j < 3; j++) {
                        if (i < 3 || (i + j) % 2 == 0) {
                            box(24 + 12*i, 9 + 12*j, 8 - i, 8 - i);
                        }
                    }
                }
                break;
            case RrAnimationStyle.FRACTURE:
                box(32, 6, 64, 36);
                line(57, 6, 67, 19, 53, 27, 72, 42);
                line(32, 16, 53, 27, 46, 42);
                line(83, 6, 67, 19, 96, 31);
                break;
            case RrAnimationStyle.LIQUID_PEEL:
                mPath.moveTo(32, 10);
                mPath.cubicTo(52, 42, 61, -12, 96, 16);
                mPath.lineTo(96, 25);
                mPath.quadTo(70, 49, 32, 36);
                mPath.close();
                break;
            case RrAnimationStyle.GRAVITY_WELL:
                for (int i = 0; i < 3; i++) {
                    mPath.moveTo(10, 9 + 6*i);
                    mPath.cubicTo(60, 9 + 6*i, 48, 41, 64, 41);
                    mPath.cubicTo(80, 41, 68, 9 + 6*i, 118, 9 + 6*i);
                }
                ring(64, 12, 6);
                break;
            case RrAnimationStyle.PRISM_SHIFT:
                line(46, 39, 64, 6, 82, 39, 46, 39);
                line(15, 24, 64, 24, 110, 10);
                line(64, 24, 110, 24);
                line(64, 24, 110, 38);
                break;
            case RrAnimationStyle.DOMINO:
                box(24, 8, 12, 32);
                line(42, 40, 50, 9, 61, 12, 53, 40, 42, 40);
                line(60, 40, 82, 18, 90, 26, 76, 40, 60, 40);
                box(84, 32, 26, 8);
                break;
            case RrAnimationStyle.INK_BLEED:
                mPath.moveTo(38, 27);
                mPath.cubicTo(25, 5, 53, 16, 65, 7);
                mPath.cubicTo(91, -3, 76, 21, 92, 22);
                mPath.cubicTo(106, 41, 73, 31, 63, 40);
                mPath.cubicTo(49, 49, 53, 22, 38, 27);
                ring(26, 30, 3);
                ring(96, 11, 2);
                break;
            case RrAnimationStyle.TIME_ECHO:
                for (int i = 0; i < 4; i++) box(18 + 18*i, 15 - 3*i, 24 + 4*i, 18 + 6*i);
                break;
            case RrAnimationStyle.PULSE_COLLAPSE:
                line(6, 24, 37, 24, 43, 18, 51, 29, 59, 4, 68, 43, 77, 16, 84, 24, 122, 24);
                break;
            case RrAnimationStyle.RESURRECTION_RIFT:
                line(44, 4, 62, 16, 44, 28, 76, 44, 64, 28, 83, 16, 44, 4);
                line(17, 24, 38, 24);
                line(81, 24, 111, 24);
                break;
            case RrAnimationStyle.HEARTBEAT_SHOCKWAVE:
                ring(64, 24, 19);
                line(15, 24, 51, 24, 59, 12, 67, 36, 74, 24, 113, 24);
                break;
            case RrAnimationStyle.PHOENIX:
                line(64, 42, 31, 27, 15, 6, 53, 17, 64, 31, 75, 17, 113, 6, 97, 27, 64, 42);
                line(33, 17, 64, 38, 95, 17);
                break;
            case RrAnimationStyle.RESURRECTION:
                line(23, 40, 105, 40);
                line(49, 23, 64, 8, 79, 23);
                line(64, 9, 64, 33);
                ring(39, 27, 3);
                ring(85, 13, 2);
                ring(95, 31, 3);
                break;
            case RrAnimationStyle.RR_ECLIPSE:
                ring(64, 24, 19);
                mPath.addArc(53, 7, 85, 41, 90, 180);
                line(25, 24, 42, 24);
                line(86, 24, 103, 24);
                break;
            case RrAnimationStyle.NEURAL_SURGE:
                line(13, 28, 40, 10, 67, 23, 92, 8, 115, 26, 79, 39, 67, 23, 46, 37, 13, 28);
                line(40, 10, 46, 37);
                ring(67, 23, 4);
                ring(40, 10, 3);
                ring(92, 8, 3);
                break;
            case RrAnimationStyle.FLATLINE:
                line(7, 24, 121, 24);
                break;
            case RrAnimationStyle.QUANTUM_STITCH:
                for (int i = -1; i <= 1; i++) {
                    mPath.moveTo(7, 24 + 12*i);
                    mPath.cubicTo(39, -24*i + 24, 83, 24 + 36*i, 121, 24 - 12*i);
                }
                break;
            case RrAnimationStyle.RR_OVERDRIVE:
                line(7, 10, 87, 10);
                line(40, 19, 119, 19);
                line(16, 28, 97, 28);
                line(29, 37, 70, 37);
                break;
            case RrAnimationStyle.SINGULARITY:
                ring(64, 24, 17);
                mPath.addOval(10, 16, 118, 32, Path.Direction.CW);
                mPath.addOval(18, 19, 110, 29, Path.Direction.CW);
                break;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float scale = Math.min(getWidth() / 128f, getHeight() / 48f);
        canvas.save();
        canvas.translate(getWidth() / 2f, getHeight() / 2f);
        canvas.scale(scale, scale);
        if (mStyleIsOrbit) canvas.rotate(-12);
        canvas.translate(-64, -24);
        stroke(canvas, 7, ColorUtils.setAlphaComponent(mTint, 32));
        stroke(canvas, 3, ColorUtils.setAlphaComponent(mTint, 150));
        stroke(canvas, 1.5f, ColorUtils.blendARGB(mTint, Color.WHITE, .35f));
        canvas.restore();
    }

    private void stroke(Canvas canvas, float width, int color) {
        mPen.setColor(color);
        mPen.setStrokeWidth(width);
        canvas.drawPath(mPath, mPen);
    }
}
