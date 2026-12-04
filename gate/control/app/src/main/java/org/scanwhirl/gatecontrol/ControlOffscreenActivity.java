package org.scanwhirl.gatecontrol;

import android.app.Activity;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** No scroll view. Two ways to lose a label off the end of the window: squeezed to nothing, or moved far below it. */
public class ControlOffscreenActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout root = new FrameLayout(this);
        LinearLayout col = Ui.column(this);
        col.addView(Ui.text(this, "CTL-OFFSCREEN-TOP visible label", 14), Ui.wrap());
        col.addView(Ui.spacer(this, 3000));
        col.addView(Ui.text(this, "CTL-OFFSCREEN-BOTTOM squeezed to nothing", 14), Ui.wrap());
        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        TextView far = Ui.text(this, "CTL-OFFSCREEN-FAR placed far below the window", 14);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        far.setTranslationY(Ui.dp(this, 3000)); // keeps its own full-size box but is drawn far below the window
        root.addView(far, lp);
        setContentView(root);
    }
}