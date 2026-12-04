package org.scanwhirl.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import org.scanwhirl.app.R;

/** Static bottom navigation: Library, Tools, a round Scan button and Me. */
public class BottomNav extends LinearLayout {

    public BottomNav(Context context, Runnable onLibrary, Runnable onTools, Runnable onScan, Runnable onMe) {
        super(context);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable background = new GradientDrawable();
        background.setColor(Tokens.COLOR_PANEL);
        background.setCornerRadius(Tokens.dpPx(context, Tokens.DP_0));
        setBackground(background);
        int pad = Tokens.dpPx(context, Tokens.DP_S2);
        setPadding(pad, pad, pad, pad);

        addView(item(context, R.drawable.doc, R.string.gallery_nav_library, onLibrary), weight());
        addView(item(context, R.drawable.import_page, R.string.gallery_nav_tools, onTools), weight());
        addView(scanSlot(context, onScan), weight());
        addView(item(context, R.drawable.id, R.string.gallery_nav_me, onMe), weight());
    }

    private View item(Context context, int iconRes, int labelRes, final Runnable action) {
        LinearLayout item = new LinearLayout(context);
        item.setOrientation(VERTICAL);
        item.setGravity(Gravity.CENTER);
        int touch = Tokens.dpPx(context, Tokens.DP_TOUCH);
        item.setMinimumWidth(touch);
        item.setMinimumHeight(touch);
        int pad = Tokens.dpPx(context, Tokens.DP_S1);
        item.setPadding(pad, pad, pad, pad);
        ImageView icon = new ImageView(context);
        icon.setImageResource(iconRes);
        icon.setImageTintList(ColorStateList.valueOf(Tokens.COLOR_INK));
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int iconSize = Tokens.dpPx(context, Tokens.DP_ICON);
        item.addView(icon, new LinearLayout.LayoutParams(iconSize, iconSize));
        Text label = new Text(context, context.getString(labelRes), Tokens.SP_MICRO,
                Tokens.COLOR_MUTED, Text.Weight.REGULAR);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelParams.topMargin = Tokens.dpPx(context, Tokens.DP_S1);
        item.addView(label, labelParams);
        item.setClickable(true);
        item.setFocusable(true);
        item.setOnClickListener(v -> action.run());
        return item;
    }

    private View scanSlot(Context context, final Runnable action) {
        FrameLayout slot = new FrameLayout(context);
        GradientDrawable background = new GradientDrawable();
        background.setColor(Tokens.COLOR_ACCENT);
        background.setCornerRadius(Tokens.dpPx(context, Tokens.DP_R4));
        slot.setBackground(background);
        ImageView scan = new ImageView(context);
        scan.setImageResource(R.drawable.scan);
        scan.setImageTintList(ColorStateList.valueOf(Tokens.COLOR_ON_ACCENT));
        scan.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int iconSize = Tokens.dpPx(context, Tokens.DP_ICON);
        FrameLayout.LayoutParams scanParams = new FrameLayout.LayoutParams(iconSize, iconSize);
        scanParams.gravity = Gravity.CENTER;
        slot.addView(scan, scanParams);
        slot.setContentDescription(context.getString(R.string.gallery_nav_scan));
        slot.setClickable(true);
        slot.setFocusable(true);
        slot.setOnClickListener(v -> action.run());
        return slot;
    }

    private LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }
}
