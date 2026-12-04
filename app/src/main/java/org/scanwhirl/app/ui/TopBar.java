package org.scanwhirl.app.ui;

import android.content.Context;
import android.graphics.PorterDuff;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.view.ViewCompat;

import org.scanwhirl.app.R;
import org.scanwhirl.app.ui.theme.Tokens;

/**
 * The bar at the top of a screen: either a screen bar with an optional back arrow and a title,
 * or the Library bar with the logo, the brand name and its toggles. It grows when the text wraps.
 */
public final class TopBar extends LinearLayout {

    private static final int MAX_TRAILING = 2;

    private TopBar(Context c) {
        super(c);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(Ui.px(c, Tokens.DP_TARGET) + Ui.px(c, Tokens.DP_SPACE_1));
    }

    /**
     * A screen bar. A null back action means a level-1 destination: no arrow is drawn and the
     * title starts at the screen inset. At most the first two trailing buttons are placed.
     */
    public static TopBar screen(Context c, CharSequence title, Runnable onBackOrNull, IconButton... trailing) {
        TopBar bar = new TopBar(c);
        int trailingCount = trailing == null ? 0 : Math.min(trailing.length, MAX_TRAILING);
        int start = Ui.px(c, onBackOrNull == null ? Tokens.DP_INSET : Tokens.DP_SPACE_HALF);
        int end = Ui.px(c, trailingCount > 0 ? Tokens.DP_SPACE_HALF : Tokens.DP_INSET);
        bar.setPaddingRelative(start, 0, end, 0);

        if (onBackOrNull != null) {
            bar.addView(IconButton.plain(c, R.drawable.ic_back, "Back", onBackOrNull));
        }

        TextView titleView = Ui.text(c, Ui.Role.TITLE, title);
        ViewCompat.setAccessibilityHeading(titleView, true);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        if (onBackOrNull != null) {
            titleLp.setMarginStart(Ui.px(c, Tokens.DP_SPACE_1));
        }
        bar.addView(titleView, titleLp);

        for (int i = 0; i < trailingCount; i++) {
            if (trailing[i] != null) bar.addView(trailing[i]);
        }
        return bar;
    }

    /**
     * The Library bar: logo, brand name (DISPLAY, wraps) and the trailing toggles.
     * At most the first two trailing buttons are placed.
     */
    public static TopBar library(Context c, int logoRes, CharSequence brand, IconButton... trailing) {
        TopBar bar = new TopBar(c);
        bar.setPaddingRelative(Ui.px(c, Tokens.DP_INSET), 0, Ui.px(c, Tokens.DP_SPACE_HALF), 0);

        LinearLayout brandRow = new LinearLayout(c);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);

        ImageView logo = new ImageView(c);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setImageResource(logoRes);
        logo.setColorFilter(Theme.palette().accent, PorterDuff.Mode.SRC_IN);
        int logoSize = Ui.px(c, Tokens.DP_LOGO);
        brandRow.addView(logo, new LinearLayout.LayoutParams(logoSize, logoSize));

        TextView brandView = Ui.text(c, Ui.Role.DISPLAY, brand);
        ViewCompat.setAccessibilityHeading(brandView, true);
        LinearLayout.LayoutParams brandLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        brandLp.setMarginStart(Ui.px(c, Tokens.DP_SPACE_1));
        brandLp.gravity = Gravity.CENTER_VERTICAL;
        brandRow.addView(brandView, brandLp);

        LinearLayout trailingRow = new LinearLayout(c);
        trailingRow.setOrientation(LinearLayout.HORIZONTAL);
        trailingRow.setGravity(Gravity.CENTER_VERTICAL);
        if (trailing != null) {
            int count = Math.min(trailing.length, MAX_TRAILING);
            boolean firstTrailing = true;
            for (int i = 0; i < count; i++) {
                if (trailing[i] == null) continue;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.setMarginStart(Ui.px(c, firstTrailing ? Tokens.DP_SPACE_1 : Tokens.DP_SPACE_HALF));
                trailingRow.addView(trailing[i], lp);
                firstTrailing = false;
            }
        }

        WrapRow row = new WrapRow(c);
        row.addView(brandRow);
        row.addView(trailingRow);
        bar.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return bar;
    }
}
