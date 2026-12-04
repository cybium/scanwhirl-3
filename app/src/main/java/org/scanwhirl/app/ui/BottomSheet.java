package org.scanwhirl.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.scanwhirl.app.R;

/**
 * Modal bottom sheet with its own scrim. Dismiss by tapping the scrim or system Back;
 * there is no close glyph and no Cancel button.
 */
public class BottomSheet extends android.app.Dialog {

    public BottomSheet(Context context, final CharSequence title,
                       final Runnable onScan, final Runnable onImport, final Runnable onIdCard) {
        super(context);
        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Tokens.COLOR_TRANSPARENT));
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setGravity(Gravity.BOTTOM);
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        }

        final LinearLayout scrim = new LinearLayout(context);
        scrim.setOrientation(LinearLayout.VERTICAL);
        scrim.setGravity(Gravity.BOTTOM);
        scrim.setBackgroundColor(Tokens.COLOR_SCRIM);
        scrim.setClickable(true);
        scrim.setOnClickListener(v -> dismiss());

        final LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setClickable(true);
        GradientDrawable background = new GradientDrawable();
        final float radius = Tokens.dpPx(context, Tokens.DP_R4);
        final float none = Tokens.dpPx(context, Tokens.DP_0);
        background.setCornerRadii(new float[]{radius, radius, radius, radius, none, none, none, none});
        background.setColor(Tokens.COLOR_PANEL);
        panel.setBackground(background);
        final int padH = Tokens.dpPx(context, Tokens.DP_S3);
        final int padTop = Tokens.dpPx(context, Tokens.DP_S3);
        final int padBottom = Tokens.dpPx(context, Tokens.DP_S4);
        panel.setPadding(padH, padTop, padH, padBottom);
        ViewCompat.setOnApplyWindowInsetsListener(panel, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(padH + bars.left, padTop, padH + bars.right, padBottom + bars.bottom);
            return insets;
        });

        LinearLayout handleRow = new LinearLayout(context);
        handleRow.setOrientation(LinearLayout.HORIZONTAL);
        handleRow.setGravity(Gravity.CENTER_HORIZONTAL);
        View handle = new View(context);
        GradientDrawable handleBackground = new GradientDrawable();
        handleBackground.setColor(Tokens.COLOR_OUTLINE);
        handleBackground.setCornerRadius(Tokens.dpPx(context, Tokens.DP_S1));
        handle.setBackground(handleBackground);
        handleRow.addView(handle, new LinearLayout.LayoutParams(
                Tokens.dpPx(context, Tokens.DP_S6), Tokens.dpPx(context, Tokens.DP_S1)));
        panel.addView(handleRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Text heading = new Text(context, title, Tokens.SP_SHEET_TITLE, Tokens.COLOR_INK, Text.Weight.SEMIBOLD);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headingParams.topMargin = Tokens.dpPx(context, Tokens.DP_S3);
        panel.addView(heading, headingParams);

        panel.addView(row(context, R.drawable.scan, context.getString(R.string.gallery_sheet_scan), onScan),
                rowParams(context));
        panel.addView(row(context, R.drawable.import_page, context.getString(R.string.gallery_sheet_import), onImport),
                rowParams(context));
        panel.addView(row(context, R.drawable.id, context.getString(R.string.gallery_sheet_id), onIdCard),
                rowParams(context));

        scrim.addView(panel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scrim);
        setCanceledOnTouchOutside(false);
    }

    private LinearLayout row(Context context, int iconRes, CharSequence label, final Runnable action) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Tokens.dpPx(context, Tokens.DP_TOUCH));
        int padV = Tokens.dpPx(context, Tokens.DP_S2);
        int none = Tokens.dpPx(context, Tokens.DP_0);
        row.setPadding(none, padV, none, padV);
        ImageView icon = new ImageView(context);
        icon.setImageResource(iconRes);
        icon.setImageTintList(ColorStateList.valueOf(Tokens.COLOR_ACCENT));
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int iconSize = Tokens.dpPx(context, Tokens.DP_ICON);
        row.addView(icon, new LinearLayout.LayoutParams(iconSize, iconSize));
        Text text = new Text(context, label, Tokens.SP_BODY, Tokens.COLOR_INK, Text.Weight.REGULAR);
        LinearLayout.LayoutParams textParams =
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textParams.setMarginStart(Tokens.dpPx(context, Tokens.DP_S3));
        row.addView(text, textParams);
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> {
            dismiss();
            action.run();
        });
        return row;
    }

    private LinearLayout.LayoutParams rowParams(Context context) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Tokens.dpPx(context, Tokens.DP_S1);
        return params;
    }

    @Override
    protected void onStart() {
        super.onStart();
        Window window = getWindow();
        if (window != null) {
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        }
    }
}
