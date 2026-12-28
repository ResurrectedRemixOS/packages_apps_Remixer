/*
 * Copyright (C) 2026 Resurrection Remix
 * SPDX-License-Identifier: Apache-2.0
 */

package com.resurrection.settings;

import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.Preference;

import com.android.settings.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Picks the tiles that ask for the credential on a locked phone, from SystemUI's stock tiles. */
final class SensitiveTiles {

    static final String KEY = "rr_qs_sensitive_tiles";
    private static final String CATALOG_KEY = "rr_qs_tile_catalog";
    private static final String SYSTEMUI = "com.android.systemui";
    private static final List<String> DEFAULTS = Arrays.asList(
            "internet", "wifi", "cell", "bt", "airplane", "hotspot", "location", "nfc",
            "rrnetwork");

    private SensitiveTiles() {}

    static void bind(Preference preference) {
        final Context context = preference.getContext();
        preference.setSummary(summary(context));
        preference.setOnPreferenceClickListener(p -> {
            show(context, p);
            return true;
        });
    }

    private static Set<String> selected(Context context) {
        final String list = Settings.Secure.getString(context.getContentResolver(), KEY);
        if (list == null) return new LinkedHashSet<>(DEFAULTS);
        final Set<String> specs = new LinkedHashSet<>();
        for (String spec : list.split(",")) {
            if (!spec.isEmpty()) specs.add(spec);
        }
        return specs;
    }

    private static List<String[]> catalog(Context context) {
        final List<String[]> tiles = new ArrayList<>();
        final String catalog = Settings.Secure.getStringForUser(context.getContentResolver(),
                CATALOG_KEY, UserHandle.USER_SYSTEM);
        Resources res = null;
        try {
            res = context.getPackageManager().getResourcesForApplication(SYSTEMUI);
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        if (TextUtils.isEmpty(catalog)) {
            for (String spec : DEFAULTS) tiles.add(new String[] {spec, spec});
            return tiles;
        }
        for (String entry : catalog.split(",")) {
            final int colon = entry.indexOf(':');
            final String spec = colon < 0 ? entry : entry.substring(0, colon);
            final String name = colon < 0 ? "" : entry.substring(colon + 1);
            String label = spec;
            if (res != null && !name.isEmpty()) {
                final int id = res.getIdentifier(name, "string", SYSTEMUI);
                if (id != 0) label = res.getString(id);
            }
            if (!spec.isEmpty()) tiles.add(new String[] {spec, label});
        }
        return tiles;
    }

    private static CharSequence summary(Context context) {
        final Set<String> specs = selected(context);
        if (specs.isEmpty()) return context.getString(R.string.sensitive_tiles_none);
        final List<String> labels = new ArrayList<>();
        for (String[] tile : catalog(context)) {
            if (specs.contains(tile[0])) labels.add(tile[1]);
        }
        return labels.isEmpty() ? TextUtils.join(", ", specs) : TextUtils.join(", ", labels);
    }

    private static void show(Context context, Preference preference) {
        final List<String[]> tiles = catalog(context);
        final Set<String> specs = selected(context);
        final CharSequence[] labels = new CharSequence[tiles.size()];
        final boolean[] checked = new boolean[tiles.size()];
        for (int i = 0; i < tiles.size(); i++) {
            labels[i] = tiles.get(i)[1];
            checked[i] = specs.contains(tiles.get(i)[0]);
        }
        new AlertDialog.Builder(context)
                .setTitle(R.string.sensitive_tiles_title)
                .setMultiChoiceItems(labels, checked, (d, which, isChecked) ->
                        checked[which] = isChecked)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    final List<String> picked = new ArrayList<>();
                    for (int i = 0; i < tiles.size(); i++) {
                        if (checked[i]) picked.add(tiles.get(i)[0]);
                    }
                    for (String spec : specs) {
                        boolean known = false;
                        for (String[] tile : tiles) known |= tile[0].equals(spec);
                        if (!known) picked.add(spec);
                    }
                    Settings.Secure.putString(context.getContentResolver(), KEY,
                            TextUtils.join(",", picked));
                    preference.setSummary(summary(context));
                })
                .show();
    }
}
