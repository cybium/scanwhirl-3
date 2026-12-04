package org.scanwhirl.gatecontrol;

import android.app.Activity;
import android.os.Bundle;

/** A screen that is deliberately NOT in gate/screens.json. The screen-list check must report it; if it ever stops doing so, the control fails. */
public class ControlUnlistedActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(Ui.text(this, "CTL-UNLISTED", 14));
    }
}