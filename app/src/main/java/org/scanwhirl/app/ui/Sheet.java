package org.scanwhirl.app.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import org.scanwhirl.app.R;
import org.scanwhirl.app.ui.theme.Palette;
import org.scanwhirl.app.ui.theme.Tokens;

/**
 * A modal bottom sheet built on a full-screen transparent Dialog: a scrim layer, the sheet panel
 * at the bottom with its top corners rounded, and the content scrolling inside the panel.
 */
public final class Sheet {

    /** The tallest share of the screen a sheet may take before its content scrolls. */
    private static final float MAX_HEIGHT_SHARE = 0.9f;
    /** The grab handle is the muted colour at half alpha. */
    private static final float HANDLE_ALPHA = 0.5f;

    private static Dialog current;

    private Sheet() {}

    /** Shows the sheet, replacing any sheet that is already open, and returns its Dialog. */
    public static Dialog show(Activity a, CharSequence title, View content) {
        dismiss();

        final Dialog dialog = new Dialog(a, android.R.style.Theme_Translucent_NoTitleBar);
        Window window = dialog.getWindow();
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowCompat.setDecorFitsSystemWindows(window, false);
        window.setStatusBarColor(a.getResources().getColor(android.R.color.transparent, null));
        window.setNavigationBarColor(a.getResources().getColor(android.R.color.transparent, null));
        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                | WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams attrs = window.getAttributes();
            attrs.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            window.setAttributes(attrs);
        }
        if (Build.VERSION.SDK_INT >= 29) {
            window.setNavigationBarContrastEnforced(false);
        }

        Palette p = Theme.palette();
        final FrameLayout root = new FrameLayout(a);
        root.setBackground(new ColorDrawable(p.scrim));

        final int side = Ui.px(a, Tokens.DP_INSET);
        final int topPad = Ui.px(a, Tokens.DP_SPACE_1);
        final int bottomPad = Ui.px(a, Tokens.DP_SPACE_3);

        final MaxHeightPanel panel = new MaxHeightPanel(a);
        GradientDrawable panelShape = new GradientDrawable();
        panelShape.setShape(GradientDrawable.RECTANGLE);
        panelShape.setColor(p.card);
        panelShape.setStroke(Ui.px(a, Tokens.DP_HAIRLINE), p.cardBorder);
        float corner = Ui.px(a, Tokens.DP_R4);
        panelShape.setCornerRadii(new float[]{corner, corner, corner, corner, 0f, 0f, 0f, 0f});
        panel.setBackground(panelShape);
        panel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        panel.setPaddingRelative(side, topPad, side, bottomPad);

        LinearLayout column = new LinearLayout(a);
        column.setOrientation(LinearLayout.VERTICAL);
        panel.addView(column, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

        View handle = new View(a);
        handle.setBackground(Ui.rounded(a,
                ColorUtils.setAlphaComponent(p.muted, Math.round(HANDLE_ALPHA * 255f)),
                0, 0, Tokens.DP_R_FULL));
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(
                Ui.px(a, Tokens.DP_HANDLE_W), Ui.px(a, Tokens.DP_HANDLE_H));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        column.addView(handle, handleLp);

        TextView titleView = Ui.text(a, Ui.Role.SHEET_TITLE, title);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = Ui.px(a, Tokens.DP_SPACE_1);
        column.addView(titleView, titleLp);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(false);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        scrollLp.topMargin = Ui.px(a, Tokens.DP_SPACE_1);
        column.addView(scroll, scrollLp);
        if (content != null) {
            scroll.addView(content, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        }

        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        root.addView(panel, panelLp);
        root.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                Rect bounds = new Rect();
                boolean inside = panel.getGlobalVisibleRect(bounds)
                        && bounds.contains((int) event.getRawX(), (int) event.getRawY());
                if (!inside) dismiss();
            }
            return true;
        });

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            int navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            v.setPadding(bars.left, bars.top, bars.right, 0);
            panel.setPaddingRelative(side, topPad, side, bottomPad + navBottom);
            return WindowInsetsCompat.CONSUMED;
        });

        dialog.setContentView(root);
        WindowCompat.getInsetsController(window, root).setAppearanceLightNavigationBars(!Theme.isDark());
        WindowCompat.getInsetsController(window, root).setAppearanceLightStatusBars(!Theme.isDark());
        current = dialog;
        dialog.setOnDismissListener(di -> {
            if (current == di) current = null;
        });
        dialog.show();
        ViewCompat.requestApplyInsets(root);
        return dialog;
    }

    /** Closes the sheet that is currently shown, if any. */
    public static void dismiss() {
        Dialog dialog = current;
        current = null;
        if (dialog != null) dialog.dismiss();
    }

    /**
     * A sheet or menu row: an optional leading icon, the label and a check mark when selected.
     * The whole row is one clickable; clicking it first dismisses the sheet, then runs the action.
     */
    public static View row(Context c, int iconRes, CharSequence label, boolean selected, Runnable onClick) {
        Palette p = Theme.palette();
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Ui.px(c, Tokens.DP_TARGET));
        row.setMinimumWidth(Ui.px(c, Tokens.DP_TARGET));
        row.setBackground(Ui.ripple(c, Ui.rounded(c, 0, 0, 0, Tokens.DP_R2), Tokens.DP_R2));
        row.setContentDescription(label);
        row.setSelected(selected);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> {
            dismiss();
            if (onClick != null) onClick.run();
        });

        if (iconRes != 0) {
            ImageView icon = Ui.icon(c, iconRes, p.accent);
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(
                    Ui.px(c, Tokens.DP_ICON), Ui.px(c, Tokens.DP_ICON));
            iconLp.gravity = Gravity.CENTER_VERTICAL;
            row.addView(icon, iconLp);
        }

        TextView text = Ui.text(c, Ui.Role.BODY, label);
        LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        textLp.gravity = Gravity.CENTER_VERTICAL;
        if (iconRes != 0) textLp.setMarginStart(Ui.px(c, Tokens.DP_SPACE_1_5));
        row.addView(text, textLp);

        if (selected) {
            ImageView check = Ui.icon(c, R.drawable.ic_check, p.accent);
            LinearLayout.LayoutParams checkLp = new LinearLayout.LayoutParams(
                    Ui.px(c, Tokens.DP_ICON), Ui.px(c, Tokens.DP_ICON));
            checkLp.gravity = Gravity.CENTER_VERTICAL;
            checkLp.setMarginStart(Ui.px(c, Tokens.DP_SPACE_1));
            row.addView(check, checkLp);
        }
        return row;
    }

    /** The sheet panel: it measures to its content but never taller than MAX_HEIGHT_SHARE. */
    private static final class MaxHeightPanel extends FrameLayout {
        MaxHeightPanel(Context c) {
            super(c);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int screen = getResources().getDisplayMetrics().heightPixels;
            int cap = Math.round(screen * MAX_HEIGHT_SHARE);
            int size = MeasureSpec.getSize(heightMeasureSpec);
            int mode = MeasureSpec.getMode(heightMeasureSpec);
            int limit = mode == MeasureSpec.UNSPECIFIED ? cap : Math.min(size, cap);
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST));
        }
    }
}
