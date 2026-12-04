package org.scanwhirl.app.ui;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

/**
 * Resolves a Hindi string from res/values-hi without changing the app locale.
 * Every lookup builds a context whose only difference from the given one is the Hindi
 * locale, so this helper can be reused for any later Hindi string.
 */
public final class HindiStrings {

    private static final Locale HINDI = new Locale("hi", "IN");

    private HindiStrings() {
    }

    public static String getString(Context context, int stringRes) {
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(HINDI);
        Context hindi = context.createConfigurationContext(config);
        return hindi.getString(stringRes);
    }
}
