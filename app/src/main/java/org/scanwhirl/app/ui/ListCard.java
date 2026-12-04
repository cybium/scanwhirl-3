package org.scanwhirl.app.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.scanwhirl.app.R;
import org.scanwhirl.app.ui.theme.Palette;
import org.scanwhirl.app.ui.theme.Tokens;

/**
 * One document row. The card (thumbnail plus text) is a single clickable region and the
 * overflow icon button is its sibling, so no clickable sits inside another one.
 */
public final class ListCard extends LinearLayout {

    private final Palette palette;
    private final FrameLayout thumb;
    private final ImageView bitmapView;
    private final ImageView placeholder;
    private final ImageView check;
    private final TextView title;
    private final TextView meta;
    private final LinearLayout body;
    private Runnable onOpen;
    private Runnable onMore;
    private boolean selected;
    private boolean hasBitmap;

    public ListCard(Context c) {
        super(c);
        palette = Theme.palette();
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(Ui.px(c, Tokens.DP_CARD_MIN));
        int pad = Ui.px(c, Tokens.DP_SPACE_1_5);
        setPaddingRelative(pad, pad, pad, pad);
        setBackground(cardShape(false));

        body = new LinearLayout(c);
        body.setOrientation(HORIZONTAL);
        body.setGravity(Gravity.CENTER_VERTICAL);
        body.setMinimumHeight(Ui.px(c, Tokens.DP_TARGET));
        body.setBackground(Ui.ripple(c, Ui.rounded(c, 0, 0, 0, Tokens.DP_R2), Tokens.DP_R2));
        body.setClickable(true);
        body.setFocusable(true);
        body.setOnClickListener(v -> {
            Runnable r = onOpen;
            if (r != null) r.run();
        });
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        bodyLp.gravity = Gravity.CENTER_VERTICAL;
        addView(body, bodyLp);

        thumb = new FrameLayout(c);
        thumb.setBackground(Ui.rounded(c, palette.paper, palette.cardBorder, Tokens.DP_HAIRLINE, Tokens.DP_R1));
        thumb.setClipToOutline(true);
        LinearLayout.LayoutParams thumbLp = new LinearLayout.LayoutParams(
                Ui.px(c, Tokens.DP_THUMB_W), Ui.px(c, Tokens.DP_THUMB_H));
        thumbLp.gravity = Gravity.CENTER_VERTICAL;
        body.addView(thumb, thumbLp);

        bitmapView = new ImageView(c);
        bitmapView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        thumb.addView(bitmapView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        bitmapView.setVisibility(GONE);

        placeholder = Ui.icon(c, R.drawable.ic_file, palette.onPaper);
        placeholder.setVisibility(GONE);
        thumb.addView(placeholder, centredIcon(c));

        check = Ui.icon(c, R.drawable.ic_check, palette.accent);
        check.setVisibility(GONE);
        thumb.addView(check, centredIcon(c));

        LinearLayout column = new LinearLayout(c);
        column.setOrientation(VERTICAL);
        column.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams columnLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        columnLp.setMarginStart(Ui.px(c, Tokens.DP_SPACE_1_5));
        body.addView(column, columnLp);

        title = Ui.text(c, Ui.Role.BODY_STRONG, "");
        column.addView(title, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        meta = Ui.text(c, Ui.Role.CAPTION, "");
        LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        metaLp.topMargin = Ui.px(c, Tokens.DP_SPACE_HALF);
        column.addView(meta, metaLp);

        IconButton overflow = IconButton.plain(c, R.drawable.ic_more, "More actions", () -> {
            Runnable r = onMore;
            if (r != null) r.run();
        });
        LinearLayout.LayoutParams overflowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        overflowLp.gravity = Gravity.CENTER_VERTICAL;
        overflowLp.setMarginStart(Ui.px(c, Tokens.DP_SPACE_1));
        addView(overflow, overflowLp);
    }

    public void bind(CharSequence titleText, CharSequence metaText, Bitmap thumbOrNull,
                     Runnable open, Runnable more) {
        onOpen = open;
        onMore = more;
        title.setText(titleText);
        meta.setText(metaText);
        body.setContentDescription(titleText + ", " + metaText);
        hasBitmap = thumbOrNull != null;
        bitmapView.setImageBitmap(thumbOrNull);
        updateThumb();
    }

    public void setCardSelected(boolean on) {
        selected = on;
        setBackground(cardShape(on));
        updateThumb();
    }

    private void updateThumb() {
        bitmapView.setVisibility(hasBitmap && !selected ? VISIBLE : GONE);
        placeholder.setVisibility(!hasBitmap && !selected ? VISIBLE : GONE);
        check.setVisibility(selected ? VISIBLE : GONE);
    }

    private Drawable cardShape(boolean on) {
        return Ui.rounded(getContext(),
                on ? palette.selected : palette.card,
                on ? palette.accent : palette.cardBorder,
                on ? Tokens.DP_FOCUS : Tokens.DP_HAIRLINE,
                Tokens.DP_R2);
    }

    private static FrameLayout.LayoutParams centredIcon(Context c) {
        int size = Ui.px(c, Tokens.DP_ICON);
        return new FrameLayout.LayoutParams(size, size, Gravity.CENTER);
    }
}
