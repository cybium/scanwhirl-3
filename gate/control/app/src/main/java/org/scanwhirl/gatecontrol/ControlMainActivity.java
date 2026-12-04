package org.scanwhirl.gatecontrol;

import android.app.Activity;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One good label and every kind of bad one the gates must be able to catch. See gate/control/expected.json. */
public class ControlMainActivity extends Activity {
    private static final String LONG = " this sentence is long enough to need three lines on a phone, and every word of it must stay visible";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = Ui.column(this);

        // GOOD: wraps and grows. Must produce no clip finding at any font scale.
        col.addView(Ui.text(this, "CTL-OK" + LONG, 14), Ui.wrap());

        // BAD 1: text taller than its own fixed-height box.
        TextView fixed = Ui.text(this, "CTL-FIXED" + LONG, 14);
        col.addView(fixed, Ui.fixed(this, 0, 20));

        // BAD 2: ellipsized label (this is the thing the grep gate bans; the probe must also see it at run time).
        TextView dots = Ui.text(this, "CTL-ELLIPSIS this label has been told to end in dots inside a narrow box", 14);
        dots.setSingleLine(true);
        dots.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(dots, Ui.fixed(this, 120, 24));

        // BAD 3: a wrap_content label inside a parent that is too short and cuts it.
        FrameLayout box = new FrameLayout(this);
        // the child has its own tall box; the short parent cuts it (a wrap_content child would be squeezed instead, which the other check sees)
        box.addView(Ui.text(this, "CTL-PARENT-CUT" + LONG, 14), new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 150)));
        col.addView(box, Ui.fixed(this, 0, 24));

        // BAD 4: a text size that is not on the scale (13 sp).
        col.addView(Ui.text(this, "CTL-SCALE13 off-scale text size", 13), Ui.wrap());

        // BAD 5: a clickable 40 dp x 40 dp target. GOOD 5b: a clickable 56 dp x 56 dp target.
        TextView small = Ui.text(this, "40", 11);
        small.setClickable(true);
        small.setContentDescription("CTL-TARGET40");
        small.setBackgroundColor(0xFFCCCCCC);
        col.addView(small, Ui.fixed(this, 40, 40));
        TextView big = Ui.text(this, "56", 11);
        big.setClickable(true);
        big.setContentDescription("CTL-TARGET56");
        big.setBackgroundColor(0xFFCCCCCC);
        col.addView(big, Ui.fixed(this, 56, 56));

        // BAD 6: one long word in a box that is too narrow for it: the word is broken in the middle.
        // GOOD 6b: ordinary words in a box that is wide enough for its longest piece: wraps at spaces and hyphens only.
        TextView split = Ui.text(this, "CTL-SPLIT-BAD Supercalifragilisticexpialidocious", 14);
        col.addView(split, new LinearLayout.LayoutParams(Ui.dp(this, 90), ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView fine = Ui.text(this, "CTL-SPLIT-OK short words wrap at spaces", 14);
        col.addView(fine, new LinearLayout.LayoutParams(Ui.dp(this, 170), ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(col);
    }
}