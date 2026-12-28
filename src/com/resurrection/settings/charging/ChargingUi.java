package com.resurrection.settings.charging;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;

import com.resurrection.settings.lockwidgets.LockWidgetsUi;

public final class ChargingUi {
    public final float density;
    public final int accent;
    public final int onAccent;
    public final int text;
    public final int glow;
    public final int deep;

    public ChargingUi(Context context) {
        LockWidgetsUi ui = new LockWidgetsUi(context);
        density = ui.getDensity();
        accent = ui.getAccent();
        onAccent = ui.getOnAccent();
        text = ui.getText();
        float[] hsl = new float[3];
        ColorUtils.colorToHSL(context.getColor(android.R.color.system_accent1_500), hsl);
        float sat = hsl[1] < 0.12f ? 0 : 1;
        glow = hsl(hsl[0], 0.75f * sat, 0.38f);
        deep = hsl(hsl[0], 0.4f * sat, 0.09f);
    }

    private static int hsl(float hue, float saturation, float lightness) {
        return ColorUtils.HSLToColor(new float[] {hue, saturation, lightness});
    }

    public void tint(View view) {
        if (view instanceof MaterialSwitch) {
            MaterialSwitch toggle = (MaterialSwitch) view;
            int checked = android.R.attr.state_checked;
            toggle.setTrackTintList(tinted(toggle.getTrackTintList(), checked, accent));
            toggle.setThumbTintList(tinted(toggle.getThumbTintList(), checked, onAccent));
        } else if (view instanceof Slider) {
            Slider slider = (Slider) view;
            int enabled = android.R.attr.state_enabled;
            slider.setTrackActiveTintList(tinted(slider.getTrackActiveTintList(), enabled, accent));
            slider.setTickActiveTintList(tinted(slider.getTickActiveTintList(), enabled, onAccent));
            slider.setThumbTintList(tinted(slider.getThumbTintList(), enabled, accent));
        } else if (view instanceof MaterialButton) {
            MaterialButton button = (MaterialButton) view;
            int enabled = android.R.attr.state_enabled;
            boolean outlined = button.getStrokeWidth() > 0;
            if (outlined) {
                button.setStrokeColor(tinted(button.getStrokeColor(), enabled, accent));
            } else {
                button.setBackgroundTintList(
                        tinted(button.getBackgroundTintList(), enabled, accent));
            }
            ColorStateList ink =
                    tinted(button.getTextColors(), enabled, outlined ? text : onAccent);
            button.setTextColor(ink);
            button.setIconTint(ink);
        } else if (view instanceof ViewGroup && !(view instanceof MaterialButtonToggleGroup)) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                tint(group.getChildAt(i));
            }
        }
    }

    private static ColorStateList tinted(ColorStateList from, int state, int color) {
        int[][] states = {{android.R.attr.state_enabled, state}, {android.R.attr.state_enabled},
                {state}, {}};
        int[] colors = new int[states.length];
        colors[0] = color;
        for (int i = 1; i < states.length; i++) {
            colors[i] = from.getColorForState(states[i], color);
        }
        return new ColorStateList(states, colors);
    }

    public GradientDrawable stage() {
        GradientDrawable bg = new GradientDrawable();
        bg.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        bg.setGradientCenter(0.5f, 1.12f);
        bg.setGradientRadius(320 * density);
        bg.setColors(new int[] {glow, deep}, new float[] {0f, 0.72f});
        bg.setCornerRadius(26 * density);
        return bg;
    }

    public GradientDrawable shape(int fill, int stroke, float radiusDp, float strokeDp) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        if (stroke != 0) {
            shape.setStroke(Math.round(strokeDp * density), stroke);
        }
        shape.setCornerRadius(radiusDp * density);
        return shape;
    }

    public TextView chip(Context context, CharSequence text, boolean onStage) {
        TextView chip = new TextView(context);
        chip.setText(text);
        chip.setGravity(Gravity.CENTER);
        chip.setSingleLine(true);
        chip.setTextColor(Color.WHITE);
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, onStage ? 12 : 13);
        chip.setTypeface(android.graphics.Typeface.create("sans-serif-medium",
                android.graphics.Typeface.NORMAL));
        int pad = Math.round((onStage ? 12 : 14) * density);
        chip.setPadding(pad, 0, pad, 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                Math.round((onStage ? 28 : 36) * density));
        lp.setMarginEnd(Math.round(6 * density));
        chip.setLayoutParams(lp);
        chip.setClickable(true);
        chip.setFocusable(true);
        return chip;
    }

    public void setStageChip(TextView chip, boolean on) {
        chip.setSelected(on);
        chip.setTextColor(on ? onAccent : Color.WHITE);
        chip.setBackground(on ? shape(accent, 0, 14, 0) : shape(0x4D000000, 0x40FFFFFF, 14, 1));
    }

    void setChip(TextView chip, boolean on, int surface) {
        chip.setSelected(on);
        chip.setBackground(on ? shape(ColorUtils.setAlphaComponent(glow, 0x52), accent, 18, 2)
                : shape(surface, 0, 18, 0));
    }

    static int batteryLevel(Context context) {
        BatteryManager bm = context.getSystemService(BatteryManager.class);
        int level = bm != null ? bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) : -1;
        return level >= 0 && level <= 100 ? level : 47;
    }
}
