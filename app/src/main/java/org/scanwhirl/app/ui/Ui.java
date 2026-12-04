package org.scanwhirl.app.ui;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import org.scanwhirl.app.ui.theme.Palette;
import org.scanwhirl.app.ui.theme.Tokens;

/**
 * The base building blocks: text roles, shapes, pressed feedback, icons and the screen frame.
 * Every colour comes from {@link Theme#palette()} and every size from {@link Tokens}.
 */
public final class Ui {
    public enum Role { DISPLAY, TITLE, SHEET_TITLE, BODY_STRONG, BODY, CAPTION, MICRO }

    private Ui() {}

    public static int px(Context c, float dp) {
        return Tokens.px(c, dp);
    }

    public static TextView text(Context c, Role role, CharSequence s) {
        Palette p = Theme.palette();
        float size;
        String family;
        int colour;
        switch (role) {
            case DISPLAY:
                size = Tokens.SP_DISPLAY;
                family = Tokens.FONT_MEDIUM;
                colour = p.ink;
                break;
            case TITLE:
                size = Tokens.SP_TITLE;
                family = Tokens.FONT_MEDIUM;
                colour = p.ink;
                break;
            case SHEET_TITLE:
                size = Tokens.SP_SHEET_TITLE;
                family = Tokens.FONT_MEDIUM;
                colour = p.ink;
                break;
            case BODY_STRONG:
                size = Tokens.SP_BODY_STRONG;
                family = Tokens.FONT_MEDIUM;
                colour = p.ink;
                break;
            case CAPTION:
                size = Tokens.SP_CAPTION;
                family = Tokens.FONT_REGULAR;
                colour = p.muted;
                break;
            case MICRO:
                size = Tokens.SP_MICRO;
                family = Tokens.FONT_MEDIUM;
                colour = p.muted;
                break;
            case BODY:
            default:
                size = Tokens.SP_BODY;
                family = Tokens.FONT_REGULAR;
                colour = p.ink;
                break;
        }
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        t.setTypeface(Typeface.create(family, Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        t.setTextColor(colour);
        return t;
    }

    public static void setMuted(TextView t) {
        t.setTextColor(Theme.palette().muted);
    }

    public static void setAccent(TextView t) {
        t.setTextColor(Theme.palette().accent);
    }

    public static void setError(TextView t) {
        t.setTextColor(Theme.palette().error);
    }

    /** Solid fill, optional stroke (strokeDp 0 = none) and a corner radius. */
    public static GradientDrawable rounded(Context c, int fill, int stroke, float strokeDp, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        if (strokeDp > 0) d.setStroke(px(c, strokeDp), stroke);
        d.setCornerRadius(px(c, radiusDp));
        return d;
    }

    /** The screen background: a vertical gradient from bgTop to bgBottom. */
    public static GradientDrawable screenBackground() {
        Palette p = Theme.palette();
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{p.bgTop, p.bgBottom});
    }

    /** A pressed-state ripple over the given shape, masked to the same rounded rectangle. */
    public static Drawable ripple(Context c, Drawable shape, float radiusDp) {
        Palette p = Theme.palette();
        int pressed = ColorUtils.setAlphaComponent(p.ink, Math.round(Tokens.ALPHA_PRESSED * 255f));
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(p.ink);
        mask.setCornerRadius(px(c, radiusDp));
        return new RippleDrawable(ColorStateList.valueOf(pressed), shape, mask);
    }

    /** An icon square of Tokens.DP_ICON, tinted. */
    public static ImageView icon(Context c, int drawableRes, int tint) {
        ImageView view = new ImageView(c);
        int size = px(c, Tokens.DP_ICON);
        view.setLayoutParams(new ViewGroup.LayoutParams(size, size));
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Drawable d = c.getDrawable(drawableRes);
        if (d != null) {
            d = d.mutate();
            d.setColorFilter(tint, PorterDuff.Mode.SRC_IN);
            view.setImageDrawable(d);
        }
        return view;
    }

    /**
     * Edge-to-edge screen frame: gradient background, window insets as padding (status bar,
     * navigation bar, display cutout and keyboard) and system bar icons to match the theme.
     */
    public static void screenRoot(Activity a, View content) {
        Window window = a.getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, false);
        FrameLayout root = new FrameLayout(a);
        root.setBackground(screenBackground());
        root.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        a.setContentView(root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            int bottom = Math.max(bars.bottom, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom);
            v.setPadding(bars.left, bars.top, bars.right, bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(root);
        WindowCompat.getInsetsController(window, root).setAppearanceLightStatusBars(!Theme.isDark());
        WindowCompat.getInsetsController(window, root).setAppearanceLightNavigationBars(!Theme.isDark());
    }
}
