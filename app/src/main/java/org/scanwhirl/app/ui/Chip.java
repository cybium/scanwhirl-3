package org.scanwhirl.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;

import org.scanwhirl.app.R;

/**
 * A filter chip. Selected carries three signals: fill, a thick accent outline and a
 * check icon, so selection is never colour alone.
 */
public class Chip extends LinearLayout {

    private final ImageView check;
    private boolean chipSelected;

    public Chip(Context context, CharSequence label) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);
        int touch = Tokens.dpPx(context, Tokens.DP_TOUCH);
        setMinimumWidth(touch);
        setMinimumHeight(touch);
        int padH = Tokens.dpPx(context, Tokens.DP_S3);
        int padV = Tokens.dpPx(context, Tokens.DP_S1);
        setPadding(padH, padV, padH, padV);

        check = new ImageView(context);
        check.setImageResource(R.drawable.check);
        check.setImageTintList(ColorStateList.valueOf(Tokens.COLOR_ACCENT));
        check.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int icon = Tokens.dpPx(context, Tokens.DP_ICON);
        LinearLayout.LayoutParams checkParams = new LinearLayout.LayoutParams(icon, icon);
        checkParams.setMarginEnd(Tokens.dpPx(context, Tokens.DP_S2));
        addView(check, checkParams);

        Text text = new Text(context, label, Tokens.SP_CAPTION, Tokens.COLOR_INK, Text.Weight.MEDIUM);
        addView(text, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setClickable(true);
        setFocusable(true);
        applyState();
    }

    public void setChipSelected(boolean selected) {
        chipSelected = selected;
        applyState();
    }

    public boolean isChipSelected() {
        return chipSelected;
    }

    private void applyState() {
        setSelected(chipSelected);
        check.setVisibility(chipSelected ? VISIBLE : GONE);
        GradientDrawable background = new GradientDrawable();
        background.setColor(chipSelected ? Tokens.COLOR_SELECTED : Tokens.COLOR_TRANSPARENT);
        background.setCornerRadius(Tokens.dpPx(getContext(), Tokens.DP_R1));
        background.setStroke(Tokens.dpPx(getContext(), Tokens.DP_STROKE),
                chipSelected ? Tokens.COLOR_ACCENT : Tokens.COLOR_OUTLINE);
        setBackground(background);
    }
}
