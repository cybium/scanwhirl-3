package org.scanwhirl.app.ui;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.scanwhirl.app.ui.theme.Palette;
import org.scanwhirl.app.ui.theme.Tokens;

/**
 * A snackbar card floating over the screen. Only one is shown at a time; it removes itself after
 * five seconds or when its action is tapped.
 */
public final class Snack {

    private static final int SNACK_MILLIS = 5000;

    private static View current;

    private Snack() {}

    public static void show(Activity a, CharSequence message, CharSequence actionLabelOrNull,
                            Runnable onAction, float bottomOffsetDp) {
        show(a, message, actionLabelOrNull, onAction, bottomOffsetDp, SNACK_MILLIS);
    }

    public static void show(Activity a, CharSequence message, CharSequence actionLabelOrNull,
                            Runnable onAction, float bottomOffsetDp, int durationMillis) {
        ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
        if (current != null) {
            remove(current);
            current = null;
        }

        Palette p = Theme.palette();
        final LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setMinimumHeight(Ui.px(a, Tokens.DP_TARGET));
        card.setPaddingRelative(Ui.px(a, Tokens.DP_SPACE_1_5), 0, Ui.px(a, Tokens.DP_SPACE_1_5), 0);
        card.setBackground(Ui.rounded(a, p.inverse, 0, 0, Tokens.DP_R2));
        card.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        card.setTag("overlay");

        TextView messageView = Ui.text(a, Ui.Role.BODY, message);
        messageView.setTextColor(p.onInverse);
        card.addView(messageView, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        if (actionLabelOrNull != null) {
            TextView action = Ui.text(a, Ui.Role.BODY, actionLabelOrNull);
            action.setTypeface(Typeface.create(Tokens.FONT_MEDIUM, Typeface.NORMAL));
            action.setTextColor(p.onInverse);
            action.setGravity(Gravity.CENTER);
            action.setMinWidth(Ui.px(a, Tokens.DP_TARGET));
            action.setMinHeight(Ui.px(a, Tokens.DP_TARGET));
            action.setPaddingRelative(Ui.px(a, Tokens.DP_SPACE_1), 0, Ui.px(a, Tokens.DP_SPACE_1), 0);
            GradientDrawable shape = Ui.rounded(a, 0, p.onInverse, Tokens.DP_HAIRLINE, Tokens.DP_R_FULL);
            action.setBackground(Ui.ripple(a, shape, Tokens.DP_R_FULL));
            action.setClickable(true);
            action.setFocusable(true);
            action.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override
                public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.setClassName(android.widget.Button.class.getName());
                }
            });
            LinearLayout.LayoutParams actionLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            actionLp.setMarginStart(Ui.px(a, Tokens.DP_SPACE_1));
            card.addView(action, actionLp);
            action.setOnClickListener(v -> {
                remove(card);
                if (onAction != null) onAction.run();
            });
        }

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.setMarginStart(Ui.px(a, Tokens.DP_INSET));
        lp.setMarginEnd(Ui.px(a, Tokens.DP_INSET));
        lp.bottomMargin = Ui.px(a, bottomOffsetDp) + navigationBarBottom(decor);
        decor.addView(card, lp);
        current = card;

        card.postDelayed(() -> {
            if (current == card) remove(card);
        }, durationMillis);
    }

    private static int navigationBarBottom(View decor) {
        WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(decor);
        if (insets == null) return 0;
        return insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
    }

    private static void remove(View view) {
        ViewParent parent = view.getParent();
        if (parent instanceof ViewGroup) ((ViewGroup) parent).removeView(view);
        if (current == view) current = null;
    }
}
