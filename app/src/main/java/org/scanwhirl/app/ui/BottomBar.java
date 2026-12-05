package org.scanwhirl.app.ui;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;

import org.scanwhirl.app.R;
import org.scanwhirl.app.ui.theme.Palette;
import org.scanwhirl.app.ui.theme.Tokens;

import java.util.ArrayList;
import java.util.List;

/**
 * The floating bottom bar: a pill with two groups of items and the Scan disc rising out of it.
 * Every item and the disc are their own clickable view; no clickable sits inside another one.
 */
public class BottomBar extends FrameLayout {

    /** One item of the bar: an icon, a label and the action it runs. */
    public static final class Item {
        final int iconRes;
        final CharSequence label;
        final Runnable onClick;

        public Item(int iconRes, CharSequence label, Runnable onClick) {
            this.iconRes = iconRes;
            this.label = label;
            this.onClick = onClick;
        }
    }

    private final LinearLayout leftGroup;
    private final LinearLayout rightGroup;
    private final List<NavItem> items = new ArrayList<>();
    private final FrameLayout disc;
    private Runnable onScan;

    public BottomBar(Context c) {
        super(c);
        setClipChildren(false);
        setClipToPadding(false);
        setMinimumHeight(Ui.px(c, Tokens.DP_NAV) + Ui.px(c, Tokens.DP_DISC_LIFT));

        Palette p = Theme.palette();

        LinearLayout pill = new LinearLayout(c);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setMinimumHeight(Ui.px(c, Tokens.DP_NAV));
        pill.setBackground(Ui.rounded(c, p.navFill, p.navBorder, Tokens.DP_HAIRLINE, Tokens.DP_R_FULL));
        FrameLayout.LayoutParams pillLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        pillLp.gravity = Gravity.TOP;
        pillLp.topMargin = Ui.px(c, Tokens.DP_DISC_LIFT);
        addView(pill, pillLp);

        leftGroup = new LinearLayout(c);
        leftGroup.setOrientation(LinearLayout.HORIZONTAL);
        leftGroup.setGravity(Gravity.CENTER_VERTICAL);
        pill.addView(leftGroup, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        Space spacer = new Space(c);
        pill.addView(spacer, new LinearLayout.LayoutParams(
                Ui.px(c, Tokens.DP_DISC) + 2 * Ui.px(c, Tokens.DP_SPACE_1),
                LinearLayout.LayoutParams.WRAP_CONTENT));

        rightGroup = new LinearLayout(c);
        rightGroup.setOrientation(LinearLayout.HORIZONTAL);
        rightGroup.setGravity(Gravity.CENTER_VERTICAL);
        pill.addView(rightGroup, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        View ring = new View(c);
        GradientDrawable ringShape = new GradientDrawable();
        ringShape.setShape(GradientDrawable.OVAL);
        ringShape.setColor(p.bgBottom);
        ring.setBackground(ringShape);
        int ringSize = Ui.px(c, Tokens.DP_DISC) + 2 * Ui.px(c, Tokens.DP_SPACE_HALF);
        FrameLayout.LayoutParams ringLp = new FrameLayout.LayoutParams(
                ringSize, ringSize, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        ringLp.topMargin = -Ui.px(c, Tokens.DP_SPACE_HALF);
        addView(ring, ringLp);

        disc = new FrameLayout(c);
        GradientDrawable discShape = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, new int[]{p.discTop, p.discBottom});
        discShape.setShape(GradientDrawable.OVAL);
        disc.setBackground(Ui.ripple(c, discShape, Tokens.DP_R_FULL));
        disc.setContentDescription("Scan");
        disc.setClickable(true);
        disc.setFocusable(true);
        disc.setOnClickListener(v -> {
            Runnable scan = onScan;
            if (scan != null) scan.run();
        });

        ImageView scanIcon = new ImageView(c);
        scanIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Drawable glyph = c.getDrawable(R.drawable.ic_scan);
        if (glyph != null) {
            glyph = glyph.mutate();
            glyph.setColorFilter(p.onPrimary, PorterDuff.Mode.SRC_IN);
            scanIcon.setImageDrawable(glyph);
        }
        int glyphSize = Ui.px(c, Tokens.DP_SPACE_4);
        disc.addView(scanIcon, new FrameLayout.LayoutParams(glyphSize, glyphSize, Gravity.CENTER));

        int discSize = Ui.px(c, Tokens.DP_DISC);
        FrameLayout.LayoutParams discLp = new FrameLayout.LayoutParams(
                discSize, discSize, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        addView(disc, discLp);
    }

    /** Replaces both item groups and the Scan action. */
    public void setItems(Item[] left, Item[] right, Runnable onScanAction) {
        onScan = onScanAction;
        items.clear();
        leftGroup.removeAllViews();
        rightGroup.removeAllViews();
        fillGroup(leftGroup, left);
        fillGroup(rightGroup, right);
    }

    /** Selects one item; the index counts the left items first, then the right items. */
    public void select(int index) {
        for (int i = 0; i < items.size(); i++) {
            items.get(i).setItemSelected(i == index);
        }
    }

    /** Sets the Scan disc's content description. */
    public void setScanDescription(CharSequence description) {
        disc.setContentDescription(description);
    }

    private void fillGroup(LinearLayout group, Item[] source) {
        if (source == null) return;
        for (Item item : source) {
            if (item == null) continue;
            NavItem view = new NavItem(getContext(), item);
            group.addView(view, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            items.add(view);
        }
    }

    private final class NavItem extends LinearLayout {
        private final ImageView icon;
        private final TextView label;
        private final FrameLayout selectionPill;

        NavItem(Context c, Item item) {
            super(c);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            setMinimumWidth(Ui.px(c, Tokens.DP_TARGET));
            setMinimumHeight(Ui.px(c, Tokens.DP_NAV));
            setPaddingRelative(0, Ui.px(c, Tokens.DP_SPACE_HALF), 0, Ui.px(c, Tokens.DP_SPACE_HALF));
            setContentDescription(item.label);
            setBackground(Ui.ripple(c, Ui.rounded(c, 0, 0, 0, Tokens.DP_R_FULL), Tokens.DP_R_FULL));
            setClickable(true);
            setFocusable(true);
            setOnClickListener(v -> {
                if (item.onClick != null) item.onClick.run();
            });

            selectionPill = new FrameLayout(c);
            addView(selectionPill, new LinearLayout.LayoutParams(
                    Ui.px(c, Tokens.DP_SPACE_5), Ui.px(c, Tokens.DP_SPACE_4)));

            icon = Ui.icon(c, item.iconRes, Theme.palette().muted);
            selectionPill.addView(icon, new FrameLayout.LayoutParams(
                    Ui.px(c, Tokens.DP_ICON), Ui.px(c, Tokens.DP_ICON), Gravity.CENTER));

            label = Ui.text(c, Ui.Role.MICRO, item.label);
            label.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            labelLp.topMargin = Ui.px(c, Tokens.DP_SPACE_HALF);
            addView(label, labelLp);
            paint(false);
        }

        void setItemSelected(boolean on) {
            setSelected(on);
            paint(on);
        }

        private void paint(boolean on) {
            Palette p = Theme.palette();
            int tint = on ? p.accent : p.muted;
            icon.setColorFilter(tint, PorterDuff.Mode.SRC_IN);
            label.setTextColor(tint);
            selectionPill.setBackground(Ui.rounded(getContext(), on ? p.selected : 0, 0, 0, Tokens.DP_R_FULL));
        }
    }
}
