package org.scanwhirl.gatecontrol;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Same layout as the off-screen case but inside a ScrollView: scrolling content is legitimate and must NOT be reported. */
public class ControlScrollActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = Ui.column(this);
        col.addView(Ui.text(this, "CTL-SCROLL-TOP visible label", 14), Ui.wrap());
        col.addView(Ui.spacer(this, 3000));
        col.addView(Ui.text(this, "CTL-SCROLL-BOTTOM reachable by scrolling", 14), Ui.wrap());
        ScrollView sv = new ScrollView(this);
        sv.addView(col);
        setContentView(sv);
    }
}