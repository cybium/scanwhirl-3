package org.scanwhirl.app.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.scanwhirl.app.ui.theme.Palette;
import org.scanwhirl.app.ui.theme.Tokens;

/** A pill filter chip. The whole pill is one clickable; an optional count follows the label. */
public final class Chip extends LinearLayout {

    private final TextView label;
    private final TextView count;
    private boolean selected;

    public Chip(Context c, CharSequence text, int countOrMinusOne, Runnable onClick) {
        super(c);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);
        setMinimumHeight(Ui.px(c, Tokens.DP_TARGET));
        setMinimumWidth(Ui.px(c, Tokens.DP_TARGET));
        int padX = Ui.px(c, Tokens.DP_SPACE_2);
        setPaddingRelative(padX, 0, padX, 0);
        setContentDescription(text);

        label = Ui.text(c, Ui.Role.BODY, text);
        label.setTypeface(Typeface.create(Tokens.FONT_MEDIUM, Typeface.NORMAL));
        addView(label);

        if (countOrMinusOne >= 0) {
            count = Ui.text(c, Ui.Role.BODY, Integer.toString(countOrMinusOne));
            count.setTypeface(Typeface.create(Tokens.FONT_MEDIUM, Typeface.NORMAL));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginStart(Ui.px(c, Tokens.DP_SPACE_HALF));
            addView(count, lp);
        } else {
            count = null;
        }

        setClickable(true);
        setFocusable(true);
        if (onClick != null) setOnClickListener(v -> onClick.run());
        paint();
    }

    public void setChipSelected(boolean on) {
        selected = on;
        paint();
    }

    private void paint() {
        Palette p = Theme.palette();
        int fill;
        int border;
        int textColor;
        if (selected) {
            fill = p.chipOn;
            border = p.chipOnBorder;
            textColor = p.accent;
        } else {
            fill = p.chip;
            border = p.chipBorder;
            textColor = p.ink;
        }
        setBackground(Ui.ripple(getContext(),
                Ui.rounded(getContext(), fill, border, Tokens.DP_HAIRLINE, Tokens.DP_R_FULL),
                Tokens.DP_R_FULL));
        label.setTextColor(textColor);
        if (count != null) count.setTextColor(textColor);
    }
}
