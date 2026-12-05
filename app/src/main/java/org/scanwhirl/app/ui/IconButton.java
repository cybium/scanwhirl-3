package org.scanwhirl.app.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.scanwhirl.app.ui.theme.Palette;
import org.scanwhirl.app.ui.theme.Tokens;

/**
 * A square tap target of exactly DP_TARGET x DP_TARGET. The whole square is the clickable:
 * plain has no fill, soft holds a soft circle, softText holds a short text instead of an icon.
 */
public final class IconButton extends FrameLayout {

    private IconButton(Context c) {
        super(c);
    }

    public static IconButton plain(Context c, int iconRes, CharSequence description, Runnable onClick) {
        Palette p = Theme.palette();
        IconButton b = new IconButton(c);
        b.setBackground(Ui.ripple(c, Ui.rounded(c, 0, 0, 0, Tokens.DP_R_FULL), Tokens.DP_R_FULL));
        b.addView(Ui.icon(c, iconRes, p.ink), centredIcon(c));
        return b.attach(description, onClick);
    }

    public static IconButton soft(Context c, int iconRes, CharSequence description, Runnable onClick) {
        Palette p = Theme.palette();
        IconButton b = new IconButton(c);
        b.setBackground(Ui.ripple(c,
                Ui.rounded(c, p.chip, p.chipBorder, Tokens.DP_HAIRLINE, Tokens.DP_R_FULL),
                Tokens.DP_R_FULL));
        b.addView(Ui.icon(c, iconRes, p.ink), centredIcon(c));
        return b.attach(description, onClick);
    }

    public static IconButton softText(Context c, CharSequence text, CharSequence description, Runnable onClick) {
        Palette p = Theme.palette();
        IconButton b = new IconButton(c);
        b.setBackground(Ui.ripple(c,
                Ui.rounded(c, p.chip, p.chipBorder, Tokens.DP_HAIRLINE, Tokens.DP_R_FULL),
                Tokens.DP_R_FULL));
        TextView label = Ui.text(c, Ui.Role.BODY, text);
        label.setTypeface(Typeface.create(Tokens.FONT_MEDIUM, Typeface.NORMAL));
        label.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        b.addView(label, lp);
        return b.attach(description, onClick);
    }

    private IconButton attach(CharSequence description, Runnable onClick) {
        setContentDescription(description);
        setClickable(true);
        setFocusable(true);
        if (onClick != null) setOnClickListener(v -> onClick.run());
        return this;
    }

    private static FrameLayout.LayoutParams centredIcon(Context c) {
        int size = Ui.px(c, Tokens.DP_ICON);
        return new FrameLayout.LayoutParams(size, size, Gravity.CENTER);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int size = Ui.px(getContext(), Tokens.DP_TARGET);
        int exact = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY);
        super.onMeasure(exact, exact);
    }
}
