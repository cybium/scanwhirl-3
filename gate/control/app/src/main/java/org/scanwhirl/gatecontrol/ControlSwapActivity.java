package org.scanwhirl.gatecontrol;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

/** Two big solid blocks: one in an OLD look's exact colour (Cyan Dark card), one in a LOUD look's exact colour. The theme-swap gate must count both. */
public class ControlSwapActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = Ui.column(this);
        View old = new View(this);
        old.setBackgroundColor(0xFF171E22);
        col.addView(old, new LinearLayout.LayoutParams(Ui.dp(this, 200), Ui.dp(this, 200)));
        View loud = new View(this);
        loud.setBackgroundColor(0xFFB5F000);
        col.addView(loud, new LinearLayout.LayoutParams(Ui.dp(this, 200), Ui.dp(this, 200)));
        setContentView(col);
    }
}
