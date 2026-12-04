package org.scanwhirl.gatecontrol;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;

/** No scroll view: the second label is pushed past the end of the window and cannot be seen or reached. */
public class ControlOffscreenActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = Ui.column(this);
        col.addView(Ui.text(this, "CTL-OFFSCREEN-TOP visible label", 14), Ui.wrap());
        col.addView(Ui.spacer(this, 3000));
        col.addView(Ui.text(this, "CTL-OFFSCREEN-BOTTOM unreachable label", 14), Ui.wrap());
        setContentView(col);
    }
}