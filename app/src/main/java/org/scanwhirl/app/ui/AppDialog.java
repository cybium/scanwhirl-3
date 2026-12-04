package org.scanwhirl.app.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import org.scanwhirl.app.ui.theme.Palette;
import org.scanwhirl.app.ui.theme.Tokens;

/**
 * A confirmation dialog: a centred card on a scrim. The labels come from the caller; the
 * component itself contains no dismiss glyph and no fixed dismiss wording.
 */
public final class AppDialog {

    private AppDialog() {}

    /**
     * Shows the dialog. Tapping the scrim or pressing system back does the keep action: the dialog
     * closes and nothing else happens. The confirm button closes the dialog and then runs onConfirm.
     */
    public static Dialog show(Activity a, CharSequence title, CharSequence message,
                              CharSequence keepLabel, CharSequence confirmLabel,
                              boolean confirmIsDestructive, Runnable onConfirm) {
        final Dialog dialog = newDialog(a);

        Palette p = Theme.palette();
        final FrameLayout root = new FrameLayout(a);
        root.setBackground(new ColorDrawable(p.scrim));

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.rounded(a, p.card, p.cardBorder, Tokens.DP_HAIRLINE, Tokens.DP_R4));
        int pad = Ui.px(a, Tokens.DP_SPACE_3);
        card.setPaddingRelative(pad, pad, pad, Ui.px(a, Tokens.DP_SPACE_1));
        card.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        TextView titleView = Ui.text(a, Ui.Role.SHEET_TITLE, title);
        card.addView(titleView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView messageView = Ui.text(a, Ui.Role.BODY, message);
        Ui.setMuted(messageView);
        LinearLayout.LayoutParams messageLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        messageLp.topMargin = Ui.px(a, Tokens.DP_SPACE_1);
        card.addView(messageView, messageLp);

        final Runnable confirmAction = () -> {
            dialog.dismiss();
            if (onConfirm != null) onConfirm.run();
        };
        TextView confirm = confirmIsDestructive
                ? Buttons.danger(a, confirmLabel, 0, confirmAction)
                : Buttons.text(a, confirmLabel, 0, confirmAction);

        LinearLayout buttons = new LinearLayout(a);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        TextView keep = Buttons.text(a, keepLabel, 0, () -> dialog.dismiss());
        buttons.addView(keep, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1));
        LinearLayout.LayoutParams confirmLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
        confirmLp.setMarginStart(Ui.px(a, Tokens.DP_SPACE_1));
        buttons.addView(confirm, confirmLp);
        LinearLayout.LayoutParams buttonsLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        buttonsLp.topMargin = Ui.px(a, Tokens.DP_SPACE_3);
        card.addView(buttons, buttonsLp);

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        cardLp.setMarginStart(Ui.px(a, Tokens.DP_INSET));
        cardLp.setMarginEnd(Ui.px(a, Tokens.DP_INSET));
        root.addView(card, cardLp);
        root.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                Rect bounds = new Rect();
                boolean inside = card.getGlobalVisibleRect(bounds)
                        && bounds.contains((int) event.getRawX(), (int) event.getRawY());
                if (!inside) dialog.dismiss();
            }
            return true;
        });

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            int bottom = Math.max(bars.bottom,
                    insets.getInsets(WindowInsetsCompat.Type.ime()).bottom);
            v.setPadding(bars.left, bars.top, bars.right, bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        dialog.setContentView(root);
        dialog.show();
        ViewCompat.requestApplyInsets(root);
        return dialog;
    }

    /**
     * A message dialog with one text button at the end. Tapping the scrim or pressing system back
     * closes it. It is built on exactly the same dialog site as {@link #show}.
     */
    public static Dialog showMessage(Activity a, CharSequence title, CharSequence message,
                                     CharSequence buttonLabel) {
        final Dialog dialog = newDialog(a);

        Palette p = Theme.palette();
        final FrameLayout root = new FrameLayout(a);
        root.setBackground(new ColorDrawable(p.scrim));

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.rounded(a, p.card, p.cardBorder, Tokens.DP_HAIRLINE, Tokens.DP_R4));
        int pad = Ui.px(a, Tokens.DP_SPACE_3);
        card.setPaddingRelative(pad, pad, pad, Ui.px(a, Tokens.DP_SPACE_1));
        card.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        TextView titleView = Ui.text(a, Ui.Role.SHEET_TITLE, title);
        card.addView(titleView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView messageView = Ui.text(a, Ui.Role.BODY, message);
        Ui.setMuted(messageView);
        LinearLayout.LayoutParams messageLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        messageLp.topMargin = Ui.px(a, Tokens.DP_SPACE_1);
        card.addView(messageView, messageLp);

        TextView button = Buttons.text(a, buttonLabel, 0, () -> dialog.dismiss());
        LinearLayout.LayoutParams buttonLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        buttonLp.gravity = Gravity.END;
        buttonLp.topMargin = Ui.px(a, Tokens.DP_SPACE_3);
        card.addView(button, buttonLp);

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        cardLp.setMarginStart(Ui.px(a, Tokens.DP_INSET));
        cardLp.setMarginEnd(Ui.px(a, Tokens.DP_INSET));
        root.addView(card, cardLp);
        root.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                Rect bounds = new Rect();
                boolean inside = card.getGlobalVisibleRect(bounds)
                        && bounds.contains((int) event.getRawX(), (int) event.getRawY());
                if (!inside) dialog.dismiss();
            }
            return true;
        });

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            int bottom = Math.max(bars.bottom,
                    insets.getInsets(WindowInsetsCompat.Type.ime()).bottom);
            v.setPadding(bars.left, bars.top, bars.right, bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        dialog.setContentView(root);
        dialog.show();
        ViewCompat.requestApplyInsets(root);
        return dialog;
    }

    /** The one place a dialog window is created, so both factories share a single dialog site. */
    private static Dialog newDialog(Activity a) {
        Dialog dialog = new Dialog(a, android.R.style.Theme_Translucent_NoTitleBar);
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
        View decor = window.getDecorView();
        WindowCompat.getInsetsController(window, decor).setAppearanceLightNavigationBars(!Theme.isDark());
        WindowCompat.getInsetsController(window, decor).setAppearanceLightStatusBars(!Theme.isDark());
        return dialog;
    }
}
