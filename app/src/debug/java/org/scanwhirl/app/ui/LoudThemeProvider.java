package org.scanwhirl.app.ui;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;

import org.scanwhirl.app.ui.theme.LoudTokens;

/**
 * Debug builds only: registers the loud look before any Activity starts, so a saved mode of
 * "loud" resolves to it when {@link Theme#init(android.content.Context)} runs.
 */
public final class LoudThemeProvider extends ContentProvider {

    @Override
    public boolean onCreate() {
        Theme.register("loud", LoudTokens.PALETTE);
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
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
