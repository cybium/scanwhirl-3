package org.scanwhirl.app.ui;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

/**
 * Enables one of the two launcher aliases and disables the other, so the home screen entry can
 * switch between the Cyan and Gold icons without restarting the app.
 */
public final class IconSwitcher {

    private static final String CYAN_ALIAS = "org.scanwhirl.app.LauncherCyan";
    private static final String GOLD_ALIAS = "org.scanwhirl.app.LauncherGold";

    private IconSwitcher() {}

    /** Enables the requested alias first, then disables the other, so one is always active. */
    public static void apply(Context c, boolean gold) {
        PackageManager pm = c.getPackageManager();
        ComponentName cyan = new ComponentName(c, CYAN_ALIAS);
        ComponentName goldAlias = new ComponentName(c, GOLD_ALIAS);
        ComponentName enable = gold ? goldAlias : cyan;
        ComponentName disable = gold ? cyan : goldAlias;
        pm.setComponentEnabledSetting(enable,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(disable,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
    }

    /** Reads the enabled setting of the Gold alias. */
    public static boolean isGold(Context c) {
        int state = c.getPackageManager().getComponentEnabledSetting(
                new ComponentName(c, GOLD_ALIAS));
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }
}
