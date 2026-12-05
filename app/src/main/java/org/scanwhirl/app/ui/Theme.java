package org.scanwhirl.app.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import org.scanwhirl.app.R;
import org.scanwhirl.app.ui.theme.CyanDarkTokens;
import org.scanwhirl.app.ui.theme.CyanLightTokens;
import org.scanwhirl.app.ui.theme.Palette;

import java.util.HashMap;
import java.util.Map;

/**
 * Resolves the palette for the running Activity. Every Activity calls {@link #init(Context)} first.
 * The saved mode lives in the SharedPreferences file "scanwhirl_ui" under the key "mode":
 * "system" (follow the phone), "light" or "dark". Any other saved value is the name of a look
 * added through {@link #register(String, Palette)}; an unknown name behaves as "system".
 */
public final class Theme {
    public enum Mode { SYSTEM, LIGHT, DARK }

    private static final String FILE = "scanwhirl_ui";
    private static final String KEY = "mode";
    private static final String VALUE_SYSTEM = "system";
    private static final String VALUE_LIGHT = "light";
    private static final String VALUE_DARK = "dark";

    /** Looks by the name their palette carries. The built-in looks are added below. */
    private static final Map<String, Palette> REGISTRY = new HashMap<>();

    static {
        register(CyanDarkTokens.PALETTE.id, CyanDarkTokens.PALETTE);
        register(CyanLightTokens.PALETTE.id, CyanLightTokens.PALETTE);
    }

    private static Palette palette;
    private static Mode mode = Mode.SYSTEM;
    private static boolean dark;
    private static String saved = VALUE_SYSTEM;

    private Theme() {}

    /** Adds a look under the given name, so a saved mode string can select it. */
    public static void register(String id, Palette look) {
        if (id != null && look != null) REGISTRY.put(id, look);
    }

    /** Reads the saved mode, resolves the palette. Call first in every Activity.onCreate. */
    public static void init(Context c) {
        saved = stored(c);
        mode = modeOf(saved);
        resolve(c);
    }

    private static String stored(Context c) {
        SharedPreferences p = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        String value = p.getString(KEY, VALUE_SYSTEM);
        return value == null ? VALUE_SYSTEM : value;
    }

    private static Mode modeOf(String value) {
        if (VALUE_LIGHT.equals(value)) return Mode.LIGHT;
        if (VALUE_DARK.equals(value)) return Mode.DARK;
        return Mode.SYSTEM;
    }

    private static void resolve(Context c) {
        if (VALUE_LIGHT.equals(saved)) {
            palette = CyanLightTokens.PALETTE;
            dark = false;
            return;
        }
        if (VALUE_DARK.equals(saved)) {
            palette = CyanDarkTokens.PALETTE;
            dark = true;
            return;
        }
        if (!VALUE_SYSTEM.equals(saved)) {
            Palette named = REGISTRY.get(saved);
            if (named != null) {
                palette = named;
                dark = named.dark;
                return;
            }
        }
        boolean night = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        palette = night ? CyanDarkTokens.PALETTE : CyanLightTokens.PALETTE;
        dark = night;
    }

    /** The resolved palette. Not null after {@link #init(Context)}. */
    public static Palette palette() {
        if (palette == null) {
            palette = CyanLightTokens.PALETTE;
            dark = false;
        }
        return palette;
    }

    public static Mode mode() {
        return mode;
    }

    public static boolean isDark() {
        return dark;
    }

    /** The in-app logo drawable for the current look (a later milestone swaps it per look). */
    public static int logoRes() {
        return R.drawable.ic_scan;
    }

    /** Saves the chosen mode and re-resolves the palette. The caller then recreates its Activity. */
    public static void setMode(Context c, Mode m) {
        mode = m;
        String value = m == Mode.LIGHT ? VALUE_LIGHT : m == Mode.DARK ? VALUE_DARK : VALUE_SYSTEM;
        saved = value;
        SharedPreferences p = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        p.edit().putString(KEY, value).apply();
        resolve(c);
    }
}
