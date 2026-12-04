package org.scanwhirl.app.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.TextView;

/** Outlined secondary action, same size as the primary button. */
public class SecondaryButton extends TextView {

    public SecondaryButton(Context context, CharSequence label, Runnable onClick) {
        super(context);
        setText(label);
        setTextColor(Tokens.COLOR_INK);
        setTypeface(Text.typeface(Text.Weight.MEDIUM));
        Tokens.applyTextSize(this, Tokens.SP_BODY);
        setGravity(Gravity.CENTER);
        setMinHeight(Tokens.dpPx(context, Tokens.DP_TOUCH));
        int padH = Tokens.dpPx(context, Tokens.DP_S3);
        int padV = Tokens.dpPx(context, Tokens.DP_S2);
        setPadding(padH, padV, padH, padV);

        GradientDrawable background = new GradientDrawable();
        background.setColor(Tokens.COLOR_TRANSPARENT);
        background.setCornerRadius(Tokens.dpPx(context, Tokens.DP_R3));
        background.setStroke(Tokens.dpPx(context, Tokens.DP_STROKE), Tokens.COLOR_OUTLINE);
        setBackground(background);

        setClickable(true);
        setFocusable(true);
        setOnClickListener(v -> onClick.run());
    }
}
