package org.scanwhirl.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import org.scanwhirl.app.R;

/** Back arrow (full touch target) plus a screen title. */
public class TopBar extends LinearLayout {

    public TopBar(Context context, CharSequence title, View.OnClickListener onBack) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        int padH = Tokens.dpPx(context, Tokens.DP_S3);
        int padV = Tokens.dpPx(context, Tokens.DP_S2);
        setPadding(padH, padV, padH, padV);

        int touch = Tokens.dpPx(context, Tokens.DP_TOUCH);
        View back = iconSlot(context, R.drawable.arrow_back,
                context.getString(R.string.gallery_back), Tokens.COLOR_INK, onBack);
        addView(back, new LinearLayout.LayoutParams(touch, touch));

        Text label = new Text(context, title, Tokens.SP_TITLE, Tokens.COLOR_INK, Text.Weight.SEMIBOLD);
        LinearLayout.LayoutParams labelParams =
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        labelParams.setMarginStart(Tokens.dpPx(context, Tokens.DP_S2));
        addView(label, labelParams);
    }

    static View iconSlot(Context context, int iconRes, CharSequence description, int tint,
                         View.OnClickListener onClick) {
        FrameLayout slot = new FrameLayout(context);
        ImageView icon = new ImageView(context);
        icon.setImageResource(iconRes);
        icon.setImageTintList(ColorStateList.valueOf(tint));
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int iconSize = Tokens.dpPx(context, Tokens.DP_ICON);
        FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(iconSize, iconSize);
        iconParams.gravity = Gravity.CENTER;
        slot.addView(icon, iconParams);
        slot.setContentDescription(description);
        slot.setClickable(true);
        slot.setFocusable(true);
        slot.setOnClickListener(onClick);
        int touch = Tokens.dpPx(context, Tokens.DP_TOUCH);
        slot.setMinimumWidth(touch);
        slot.setMinimumHeight(touch);
        return slot;
    }
}
