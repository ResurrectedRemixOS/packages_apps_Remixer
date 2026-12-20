/*
 * SPDX-FileCopyrightText: The Resurrected Remix Project
 * SPDX-License-Identifier: Apache-2.0
 */
package com.resurrection.settings.backup;

import android.Manifest;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.util.Log;

import org.json.JSONObject;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Lets RR Backup carry RR customizations in its snapshots: the "rr-backup" document the Backup &
 * restore page saves, over a pipe.
 *
 * <ul>
 * <li>{@code call("export")} returns {@code "fd"}, the read side of a pipe the document is
 * written to off the main thread.
 * <li>{@code call("import", extras{"fd"})} reads a document from that fd and applies it, returning
 * {@code "ok"}, {@code "applied"} (settings written) and {@code "error"}.
 * </ul>
 */
public class RemixBackupProvider extends ContentProvider {
    private static final String TAG = "RemixBackupProvider";
    private static final String METHOD_EXPORT = "export";
    private static final String METHOD_IMPORT = "import";
    private static final String KEY_FD = "fd";
    private static final String KEY_OK = "ok";
    private static final String KEY_APPLIED = "applied";
    private static final String KEY_ERROR = "error";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        // The manifest permission guards opening the provider; call() is not covered by it.
        getContext().enforceCallingOrSelfPermission(Manifest.permission.BACKUP, TAG);
        if (METHOD_EXPORT.equals(method)) {
            return export();
        }
        if (METHOD_IMPORT.equals(method)) {
            return restore(extras);
        }
        return null;
    }

    private Bundle export() {
        ParcelFileDescriptor[] pipe;
        try {
            pipe = ParcelFileDescriptor.createReliablePipe();
        } catch (IOException e) {
            throw new IllegalStateException("No pipe", e);
        }
        Context context = getContext();
        new Thread(() -> {
            try {
                JSONObject root = RemixBackup.build(context, true);
                // Building takes far longer than sending the reply that holds the read side.
                // Drop this copy so a reader that goes away breaks the pipe instead of
                // blocking this thread.
                close(pipe[0]);
                RemixBackup.write(new FileOutputStream(pipe[1].getFileDescriptor()), root);
                pipe[1].close();
                RemixBackup.saved(context);
            } catch (Exception e) {
                Log.w(TAG, "Export failed", e);
                try {
                    pipe[1].closeWithError(String.valueOf(e));
                } catch (IOException ignored) {
                    // Closed below.
                }
            } finally {
                close(pipe[0]);
                close(pipe[1]);
            }
        }, "RemixBackupExport").start();
        Bundle result = new Bundle();
        result.putParcelable(KEY_FD, pipe[0]);
        return result;
    }

    private Bundle restore(Bundle extras) {
        Bundle result = new Bundle();
        ParcelFileDescriptor fd = extras != null
                ? extras.getParcelable(KEY_FD, ParcelFileDescriptor.class) : null;
        if (fd == null) {
            return result(result, false, 0, "No fd");
        }
        // Settings are written as Settings itself, not as the caller.
        long token = Binder.clearCallingIdentity();
        try (InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(fd)) {
            JSONObject root = RemixBackup.read(in);
            return result(result, true, RemixBackup.restore(getContext(), root, true), null);
        } catch (Exception e) {
            Log.w(TAG, "Import failed", e);
            return result(result, false, 0, String.valueOf(e));
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private static Bundle result(Bundle result, boolean ok, int applied, String error) {
        result.putBoolean(KEY_OK, ok);
        result.putInt(KEY_APPLIED, applied);
        result.putString(KEY_ERROR, error);
        return result;
    }

    private static void close(ParcelFileDescriptor pfd) {
        try {
            pfd.close();
        } catch (IOException ignored) {
            // Nothing left to do.
        }
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs,
            String sortOrder) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
