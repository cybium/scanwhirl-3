package org.scanwhirl.app.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import org.scanwhirl.app.R;

/**
 * One document row: square thumbnail placeholder, name that wraps to as many lines
 * as it needs, a meta line and an overflow button.
 */
public class ListCard extends LinearLayout {

    public ListCard(Context context, CharSequence name, CharSequence meta, Runnable onOverflow) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.TOP);
        int padH = Tokens.dpPx(context, Tokens.DP_S3);
        int padV = Tokens.dpPx(context, Tokens.DP_S3);
        setPadding(padH, padV, padH, padV);

        GradientDrawable background = new GradientDrawable();
        background.setColor(Tokens.COLOR_PANEL);
        background.setCornerRadius(Tokens.dpPx(context, Tokens.DP_R2));
        setBackground(background);

        int thumbnailSize = Tokens.dpPx(context, Tokens.DP_S6);
        View thumbnail = new View(context);
        GradientDrawable thumbnailBackground = new GradientDrawable();
        thumbnailBackground.setColor(Tokens.COLOR_SURFACE);
        thumbnail.setBackground(thumbnailBackground);
        LinearLayout.LayoutParams thumbnailParams =
                new LinearLayout.LayoutParams(thumbnailSize, thumbnailSize);
        thumbnailParams.topMargin = Tokens.dpPx(context, Tokens.DP_S1);
        addView(thumbnail, thumbnailParams);

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(VERTICAL);
        LinearLayout.LayoutParams textsParams =
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textsParams.setMarginStart(padH);
        addView(texts, textsParams);

        Text title = new Text(context, name, Tokens.SP_ROW, Tokens.COLOR_INK, Text.Weight.SEMIBOLD);
        texts.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Text metaLine = new Text(context, meta, Tokens.SP_CAPTION, Tokens.COLOR_MUTED, Text.Weight.REGULAR);
        LinearLayout.LayoutParams metaParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        metaParams.topMargin = Tokens.dpPx(context, Tokens.DP_S1);
        texts.addView(metaLine, metaParams);

        int touch = Tokens.dpPx(context, Tokens.DP_TOUCH);
        View overflow = TopBar.iconSlot(context, R.drawable.more_vert,
                context.getString(R.string.gallery_more), Tokens.COLOR_INK, v -> onOverflow.run());
        addView(overflow, new LinearLayout.LayoutParams(touch, touch));
    }
}
