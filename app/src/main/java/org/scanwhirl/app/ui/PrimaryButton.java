package org.scanwhirl.app.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;

/**
 * Full width primary action. When disabled it loses its fill and shows a reason line
 * underneath, so the disabled state is never carried by colour alone.
 */
public class PrimaryButton extends LinearLayout {

    private final Text label;
    private final Text reason;
    private final Runnable action;
    private boolean buttonEnabled = true;

    public PrimaryButton(Context context, CharSequence text, Runnable onClick) {
        super(context);
        action = onClick;
        setOrientation(VERTICAL);

        label = new Text(context, text, Tokens.SP_BODY, Tokens.COLOR_ON_ACCENT, Text.Weight.MEDIUM);
        label.setGravity(Gravity.CENTER);
        label.setMinHeight(Tokens.dpPx(context, Tokens.DP_TOUCH));
        int padH = Tokens.dpPx(context, Tokens.DP_S3);
        int padV = Tokens.dpPx(context, Tokens.DP_S2);
        label.setPadding(padH, padV, padH, padV);
        label.setClickable(true);
        label.setFocusable(true);
        label.setOnClickListener(v -> {
            if (buttonEnabled && action != null) {
                action.run();
            }
        });
        addView(label, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        reason = new Text(context, "", Tokens.SP_CAPTION, Tokens.COLOR_MUTED, Text.Weight.REGULAR);
        reason.setVisibility(GONE);
        LinearLayout.LayoutParams reasonParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        reasonParams.topMargin = Tokens.dpPx(context, Tokens.DP_S1);
        addView(reason, reasonParams);

        applyState();
    }

    public void setReason(CharSequence text) {
        reason.setText(text);
        applyState();
    }

    public void setButtonEnabled(boolean enabled) {
        buttonEnabled = enabled;
        applyState();
    }

    private void applyState() {
        label.setEnabled(buttonEnabled);
        label.setClickable(buttonEnabled);
        label.setTextColor(buttonEnabled ? Tokens.COLOR_ON_ACCENT : Tokens.COLOR_MUTED);
        GradientDrawable background = new GradientDrawable();
        background.setColor(buttonEnabled ? Tokens.COLOR_ACCENT : Tokens.COLOR_SURFACE);
        background.setCornerRadius(Tokens.dpPx(getContext(), Tokens.DP_R3));
        label.setBackground(background);
        boolean showReason = !buttonEnabled && reason.getText().length() > 0;
        reason.setVisibility(showReason ? VISIBLE : GONE);
    }
}
