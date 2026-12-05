package org.scanwhirl.gatecontrol;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Overlap controls. BAD: two buttons on the same pixels; two labels on the same pixels; a button lying over a label that is not its parent.
 * GOOD: neighbours that only touch; a card with a button inside it (parent and child share space on purpose).
 * Labels start with CTL-OV-; see gate/control/expected.json ("overlap").
 */
public class ControlOverlapActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = Ui.column(this);

        // BAD 1: two clickable buttons, the second starts 40 dp into the first.
        FrameLayout pair = new FrameLayout(this);
        pair.addView(button("CTL-OV-BTN-A", 160, 56, 0), new FrameLayout.LayoutParams(Ui.dp(this, 160), Ui.dp(this, 56)));
        FrameLayout.LayoutParams second = new FrameLayout.LayoutParams(Ui.dp(this, 160), Ui.dp(this, 56));
        second.leftMargin = Ui.dp(this, 120);
        pair.addView(button("CTL-OV-BTN-B", 160, 56, 0), second);
        col.addView(pair, Ui.fixed(this, 0, 56));

        // BAD 2: two labels written over each other (second one 6 dp lower).
        FrameLayout words = new FrameLayout(this);
        words.addView(Ui.text(this, "CTL-OV-TEXT-A first label of the pair", 14), new FrameLayout.LayoutParams(-1, -2));
        FrameLayout.LayoutParams low = new FrameLayout.LayoutParams(-1, -2);
        low.topMargin = Ui.dp(this, 6);
        words.addView(Ui.text(this, "CTL-OV-TEXT-B second label of the pair", 14), low);
        col.addView(words, Ui.fixed(this, 0, 60));

        // BAD 3: a button lying over a label; the button is not the label's parent.
        FrameLayout over = new FrameLayout(this);
        over.addView(Ui.text(this, "CTL-OV-UNDER the button lies over this label", 14), new FrameLayout.LayoutParams(-1, -2));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Ui.dp(this, 120), Ui.dp(this, 48));
        lp.gravity = Gravity.START;
        over.addView(button("CTL-OV-OVER", 120, 48, 0), lp);
        col.addView(over, Ui.fixed(this, 0, 60));

        // GOOD 1: two buttons that only touch (the first ends exactly where the second starts).
        LinearLayout touch = new LinearLayout(this);
        touch.setOrientation(LinearLayout.HORIZONTAL);
        touch.addView(button("CTL-OV-GOOD-A", 140, 56, 0), new LinearLayout.LayoutParams(Ui.dp(this, 140), Ui.dp(this, 56)));
        touch.addView(button("CTL-OV-GOOD-B", 140, 56, 0), new LinearLayout.LayoutParams(Ui.dp(this, 140), Ui.dp(this, 56)));
        col.addView(touch, Ui.fixed(this, 0, 56));

        // GOOD 2: two labels stacked one under the other with no gap.
        col.addView(Ui.text(this, "CTL-OV-GOOD-LINE1 label one", 14), Ui.wrap());
        col.addView(Ui.text(this, "CTL-OV-GOOD-LINE2 label two", 14), Ui.wrap());

        // GOOD 3: a card (clickable) with a label and a button inside it: parent and children share space on purpose.
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        card.addView(Ui.text(this, "CTL-OV-GOOD-CARD title inside a card", 14), Ui.wrap());
        card.addView(button("CTL-OV-GOOD-INNER", 160, 48, 0), new LinearLayout.LayoutParams(Ui.dp(this, 160), Ui.dp(this, 48)));
        col.addView(card, Ui.wrap());

        // GOOD 4: a floating overlay (tagged "overlay", like a snackbar) lying over a button that is not part of it: allowed by design.
        FrameLayout stage = new FrameLayout(this);
        stage.addView(button("CTL-OV-GOOD-BEHIND", 160, 56, 0), new FrameLayout.LayoutParams(Ui.dp(this, 160), Ui.dp(this, 56)));
        LinearLayout floating = new LinearLayout(this);
        floating.setTag("overlay");
        floating.setBackgroundColor(0xFFDDEEFF);
        floating.addView(Ui.text(this, "CTL-OV-GOOD-FLOAT floating message", 14), new LinearLayout.LayoutParams(0, -2, 1));
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(-1, Ui.dp(this, 56));
        fl.leftMargin = Ui.dp(this, 40);
        stage.addView(floating, fl);
        col.addView(stage, Ui.fixed(this, 0, 56));

        // BAD 4: inside one floating overlay, two buttons on the same pixels: still reported (the exemption is only between overlay and page).
        FrameLayout tray = new FrameLayout(this);
        tray.setTag("overlay");
        tray.addView(button("CTL-OV-FBTN-A", 160, 56, 0), new FrameLayout.LayoutParams(Ui.dp(this, 160), Ui.dp(this, 56)));
        FrameLayout.LayoutParams t2 = new FrameLayout.LayoutParams(Ui.dp(this, 160), Ui.dp(this, 56));
        t2.leftMargin = Ui.dp(this, 100);
        tray.addView(button("CTL-OV-FBTN-B", 160, 56, 0), t2);
        col.addView(tray, Ui.fixed(this, 0, 56));

        setContentView(col);
    }

    private View button(String label, int wDp, int hDp, int unused) {
        TextView t = Ui.text(this, label, 11);
        t.setClickable(true);
        t.setContentDescription(label);
        t.setGravity(Gravity.CENTER);
        t.setBackgroundColor(0xFFCCCCCC);
        return t;
    }
}