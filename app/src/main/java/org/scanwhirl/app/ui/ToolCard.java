package org.scanwhirl.app.ui;

import android.content.Context;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.scanwhirl.app.R;
import org.scanwhirl.app.ui.theme.Palette;
import org.scanwhirl.app.ui.theme.Tokens;

/**
 * A whole-row action card on the Tools screen: one clickable card holding an accent icon,
 * a title and subtitle that wrap, and a trailing chevron. Nothing inside is clickable.
 */
public final class ToolCard extends LinearLayout {

    public ToolCard(Context c, int iconRes, CharSequence title, CharSequence subtitle, Runnable onClick) {
        super(c);
        Palette p = Theme.palette();
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(Ui.px(c, Tokens.DP_CARD_MIN));
        int pad = Ui.px(c, Tokens.DP_SPACE_1_5);
        setPaddingRelative(pad, pad, pad, pad);
        setBackground(Ui.ripple(c,
                Ui.rounded(c, p.card, p.cardBorder, Tokens.DP_HAIRLINE, Tokens.DP_R2),
                Tokens.DP_R2));
        setClickable(true);
        setFocusable(true);
        if (onClick != null) setOnClickListener(v -> onClick.run());

        ImageView icon = Ui.icon(c, iconRes, p.accent);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(
                Ui.px(c, Tokens.DP_ICON), Ui.px(c, Tokens.DP_ICON));
        iconLp.gravity = Gravity.CENTER_VERTICAL;
        addView(icon, iconLp);

        LinearLayout column = new LinearLayout(c);
        column.setOrientation(VERTICAL);
        TextView titleView = Ui.text(c, Ui.Role.BODY_STRONG, title);
        column.addView(titleView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView subtitleView = Ui.text(c, Ui.Role.CAPTION, subtitle);
        LinearLayout.LayoutParams subtitleLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subtitleLp.topMargin = Ui.px(c, Tokens.DP_SPACE_HALF);
        column.addView(subtitleView, subtitleLp);
        LinearLayout.LayoutParams columnLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        columnLp.setMarginStart(Ui.px(c, Tokens.DP_SPACE_1_5));
        columnLp.gravity = Gravity.CENTER_VERTICAL;
        addView(column, columnLp);

        ImageView chevron = Ui.icon(c, R.drawable.ic_chevron_right, p.muted);
        LinearLayout.LayoutParams chevronLp = new LinearLayout.LayoutParams(
                Ui.px(c, Tokens.DP_ICON), Ui.px(c, Tokens.DP_ICON));
        chevronLp.gravity = Gravity.CENTER_VERTICAL;
        chevronLp.setMarginStart(Ui.px(c, Tokens.DP_SPACE_1));
        addView(chevron, chevronLp);
    }
}
