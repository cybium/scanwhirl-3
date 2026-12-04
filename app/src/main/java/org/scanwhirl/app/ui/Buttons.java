package org.scanwhirl.app.ui;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;

import org.scanwhirl.app.ui.theme.Palette;
import org.scanwhirl.app.ui.theme.Tokens;

/** The four button kinds. Each is one clickable TextView, at least DP_TARGET tall and wide. */
public final class Buttons {
    private Buttons() {}

    public static TextView primary(Context c, CharSequence label, int iconRes, Runnable onClick) {
        Palette p = Theme.palette();
        return build(c, label, iconRes, p.primary, 0, 0, p.onPrimary, p.onPrimary, onClick);
    }

    public static TextView secondary(Context c, CharSequence label, int iconRes, Runnable onClick) {
        Palette p = Theme.palette();
        return build(c, label, iconRes, p.card, p.cardBorder, Tokens.DP_HAIRLINE, p.ink, p.accent, onClick);
    }

    public static TextView text(Context c, CharSequence label, int iconRes, Runnable onClick) {
        Palette p = Theme.palette();
        return build(c, label, iconRes, 0, 0, 0, p.accent, p.accent, onClick);
    }

    public static TextView danger(Context c, CharSequence label, int iconRes, Runnable onClick) {
        Palette p = Theme.palette();
        return build(c, label, iconRes, 0, 0, 0, p.error, p.error, onClick);
    }

    private static TextView build(Context c, CharSequence label, int iconRes,
                                  int fill, int strokeColor, float strokeDp,
                                  int labelColor, int iconColor, Runnable onClick) {
        DimmedTextView b = new DimmedTextView(c);
        b.setText(label);
        b.setTextColor(labelColor);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, Tokens.SP_BODY);
        b.setTypeface(Typeface.create(Tokens.FONT_MEDIUM, Typeface.NORMAL));
        b.setIncludeFontPadding(false);
        b.setGravity(Gravity.CENTER);
        int padX = Ui.px(c, Tokens.DP_SPACE_2);
        int padY = Ui.px(c, Tokens.DP_SPACE_1);
        b.setPaddingRelative(padX, padY, padX, padY);
        b.setMinHeight(Ui.px(c, Tokens.DP_TARGET));
        b.setMinimumWidth(Ui.px(c, Tokens.DP_TARGET));
        if (iconRes != 0) {
            Drawable icon = c.getDrawable(iconRes);
            if (icon != null) {
                icon = icon.mutate();
                icon.setColorFilter(iconColor, PorterDuff.Mode.SRC_IN);
                int size = Ui.px(c, Tokens.DP_ICON);
                icon.setBounds(0, 0, size, size);
                b.setCompoundDrawablesRelative(icon, null, null, null);
                b.setCompoundDrawablePadding(Ui.px(c, Tokens.DP_SPACE_1));
            }
        }
        GradientDrawable shape = Ui.rounded(c, fill, strokeColor, strokeDp, Tokens.DP_R3);
        b.setBackground(Ui.ripple(c, shape, Tokens.DP_R3));
        b.setClickable(true);
        b.setFocusable(true);
        if (onClick != null) b.setOnClickListener(v -> {
            if (v.isEnabled()) onClick.run();
        });
        b.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(android.widget.Button.class.getName());
            }
        });
        return b;
    }

    /** A TextView that dims to ALPHA_DISABLED when disabled; a disabled view fires no clicks. */
    private static final class DimmedTextView extends TextView {
        DimmedTextView(Context c) {
            super(c);
        }

        @Override
        public void setEnabled(boolean enabled) {
            super.setEnabled(enabled);
            setAlpha(enabled ? 1f : Tokens.ALPHA_DISABLED);
        }
    }
}
