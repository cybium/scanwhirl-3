package org.scanwhirl.app.ui;

import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.scanwhirl.app.R;

/** A real modal dialog: two text buttons, no close glyph. */
public class ConfirmDialog extends android.app.Dialog {

    public ConfirmDialog(Context context, CharSequence title, CharSequence body, final Runnable onDiscard) {
        super(context);
        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Tokens.COLOR_TRANSPARENT));
            window.setGravity(Gravity.CENTER);
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        }

        int inset = Tokens.dpPx(context, Tokens.DP_S4);
        FrameLayout frame = new FrameLayout(context);
        frame.setPadding(inset, inset, inset, inset);

        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        int pad = Tokens.dpPx(context, Tokens.DP_S4);
        panel.setPadding(pad, pad, pad, pad);
        GradientDrawable background = new GradientDrawable();
        background.setColor(Tokens.COLOR_PANEL);
        background.setCornerRadius(Tokens.dpPx(context, Tokens.DP_R3));
        panel.setBackground(background);

        Text heading = new Text(context, title, Tokens.SP_SHEET_TITLE, Tokens.COLOR_INK, Text.Weight.SEMIBOLD);
        panel.addView(heading, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Text message = new Text(context, body, Tokens.SP_BODY, Tokens.COLOR_MUTED, Text.Weight.REGULAR);
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        messageParams.topMargin = Tokens.dpPx(context, Tokens.DP_S2);
        panel.addView(message, messageParams);

        LinearLayout buttons = new LinearLayout(context);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END);
        LinearLayout.LayoutParams buttonsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonsParams.topMargin = Tokens.dpPx(context, Tokens.DP_S3);
        panel.addView(buttons, buttonsParams);

        TextView keep = textButton(context, context.getString(R.string.gallery_keep_editing), Tokens.COLOR_INK);
        keep.setOnClickListener(v -> dismiss());
        buttons.addView(keep, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView discard = textButton(context, context.getString(R.string.gallery_discard), Tokens.COLOR_ERROR);
        discard.setOnClickListener(v -> {
            dismiss();
            if (onDiscard != null) {
                onDiscard.run();
            }
        });
        LinearLayout.LayoutParams discardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        discardParams.setMarginStart(Tokens.dpPx(context, Tokens.DP_S2));
        buttons.addView(discard, discardParams);

        frame.addView(panel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        setContentView(frame);
    }

    private TextView textButton(Context context, CharSequence label, int color) {
        Text button = new Text(context, label, Tokens.SP_BODY, color, Text.Weight.MEDIUM);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(Tokens.dpPx(context, Tokens.DP_TOUCH));
        int padH = Tokens.dpPx(context, Tokens.DP_S2);
        int padV = Tokens.dpPx(context, Tokens.DP_S2);
        button.setPadding(padH, padV, padH, padV);
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }
}
