package org.scanwhirl.gatecontrol;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.LinearLayout;

/** A clipped label inside a dialog window. Only seen if the probe can enumerate windows other than the activity's. */
public class ControlDialogActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(Ui.text(this, "CTL-BEHIND-DIALOG", 14));
        LinearLayout col = Ui.column(this);
        col.addView(Ui.text(this, "CTL-DIALOG-OK short", 14), Ui.wrap());
        col.addView(Ui.text(this, "CTL-DIALOG-FIXED this dialog label is forced into a box that is too short for all of its words", 14),
                Ui.fixed(this, 0, 20));
        new AlertDialog.Builder(this).setView(col).setPositiveButton("Keep editing", null).show();
    }
}