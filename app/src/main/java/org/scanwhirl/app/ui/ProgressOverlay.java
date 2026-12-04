package org.scanwhirl.app.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import org.scanwhirl.app.ui.theme.Palette;
import org.scanwhirl.app.ui.theme.Tokens;

/**
 * A blocking progress card on a scrim: an indeterminate spinner, a message and an optional stop
 * button. It cannot be dismissed by tapping outside or by system back.
 */
public final class ProgressOverlay {

    private final Dialog dialog;
    private final TextView messageView;
    private TextView stopView;

    private ProgressOverlay(Activity a, CharSequence message, CharSequence stopLabelOrNull, Runnable onStop) {
        dialog = new Dialog(a, android.R.style.Theme_Translucent_NoTitleBar);
        Window window = dialog.getWindow();
        window.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT);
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
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);

        Palette p = Theme.palette();
        final FrameLayout root = new FrameLayout(a);
        root.setBackground(new ColorDrawable(p.scrim));
        root.setOnTouchListener((v, event) -> true);

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(Ui.rounded(a, p.card, p.cardBorder, Tokens.DP_HAIRLINE, Tokens.DP_R4));
        int pad = Ui.px(a, Tokens.DP_SPACE_3);
        card.setPaddingRelative(pad, pad, pad, pad);
        card.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        ProgressBar spinner = new ProgressBar(a);
        spinner.setIndeterminate(true);
        spinner.setIndeterminateTintList(ColorStateList.valueOf(p.accent));
        int spinnerSize = Ui.px(a, Tokens.DP_SPACE_4);
        card.addView(spinner, new LinearLayout.LayoutParams(spinnerSize, spinnerSize));

        messageView = Ui.text(a, Ui.Role.BODY, message);
        messageView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams messageLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        messageLp.topMargin = Ui.px(a, Tokens.DP_SPACE_2);
        card.addView(messageView, messageLp);

        if (stopLabelOrNull != null) {
            stopView = Buttons.text(a, stopLabelOrNull, 0, onStop);
            LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            stopLp.gravity = Gravity.CENTER_HORIZONTAL;
            stopLp.topMargin = Ui.px(a, Tokens.DP_SPACE_1);
            card.addView(stopView, stopLp);
        }

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        cardLp.setMarginStart(Ui.px(a, Tokens.DP_INSET));
        cardLp.setMarginEnd(Ui.px(a, Tokens.DP_INSET));
        root.addView(card, cardLp);

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            int bottom = Math.max(bars.bottom,
                    insets.getInsets(WindowInsetsCompat.Type.ime()).bottom);
            v.setPadding(bars.left, bars.top, bars.right, bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        dialog.setContentView(root);
        WindowCompat.getInsetsController(window, root).setAppearanceLightNavigationBars(!Theme.isDark());
        WindowCompat.getInsetsController(window, root).setAppearanceLightStatusBars(!Theme.isDark());
    }

    public static ProgressOverlay show(Activity a, CharSequence message,
                                       CharSequence stopLabelOrNull, Runnable onStop) {
        ProgressOverlay overlay = new ProgressOverlay(a, message, stopLabelOrNull, onStop);
        overlay.dialog.show();
        ViewCompat.requestApplyInsets(overlay.dialog.getWindow().getDecorView());
        return overlay;
    }

    public void setMessage(CharSequence message) {
        messageView.setText(message);
    }

    public void setStopEnabled(boolean enabled) {
        if (stopView != null) stopView.setEnabled(enabled);
    }

    public void dismiss() {
        dialog.dismiss();
    }
}
