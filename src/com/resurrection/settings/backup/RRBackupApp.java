/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.backup;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;

/** RR Backup, the snapshot app official builds ship. */
public final class RRBackupApp {
    public static final String PACKAGE = "com.resurrection.backup";
    public static final String ACTION_OPEN = "com.resurrection.backup.action.OPEN";

    private RRBackupApp() {
    }

    /** True when RR Backup is installed and enabled for this user. */
    public static boolean available(Context context) {
        try {
            return context.getPackageManager().getApplicationInfo(PACKAGE, 0).enabled;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static Intent intent() {
        return new Intent(ACTION_OPEN).setPackage(PACKAGE);
    }
}
