package org.scanwhirl.app.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import org.scanwhirl.app.ui.theme.Tokens;

/**
 * Places children left to right and wraps to the next line when the width runs out.
 * It never scrolls: its height grows with its rows. Both gaps are Tokens.DP_SPACE_1.
 */
public final class FlowLayout extends ViewGroup {
    private final int gap;

    public FlowLayout(Context c) {
        super(c);
        gap = Ui.px(c, Tokens.DP_SPACE_1);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int available = widthMode == MeasureSpec.UNSPECIFIED
                ? Integer.MAX_VALUE
                : widthSize - getPaddingLeft() - getPaddingRight();

        int x = 0;
        int y = 0;
        int rowHeight = 0;
        int widest = 0;
        boolean any = false;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            measureChild(child, widthMeasureSpec, heightMeasureSpec);
            int childWidth = child.getMeasuredWidth();
            int childHeight = child.getMeasuredHeight();
            any = true;
            if (x > 0 && x + childWidth > available) {
                widest = Math.max(widest, x - gap);
                x = 0;
                y += rowHeight + gap;
                rowHeight = 0;
            }
            x += childWidth + gap;
            rowHeight = Math.max(rowHeight, childHeight);
        }
        if (any) widest = Math.max(widest, x - gap);

        int desiredWidth = widest + getPaddingLeft() + getPaddingRight();
        int desiredHeight = (any ? y + rowHeight : 0) + getPaddingTop() + getPaddingBottom();
        setMeasuredDimension(resolveSize(desiredWidth, widthMeasureSpec),
                resolveSize(desiredHeight, heightMeasureSpec));
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int available = getWidth() - getPaddingLeft() - getPaddingRight();
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        int x = 0;
        int y = getPaddingTop();
        int rowHeight = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            int childWidth = child.getMeasuredWidth();
            int childHeight = child.getMeasuredHeight();
            if (x > 0 && x + childWidth > available) {
                x = 0;
                y += rowHeight + gap;
                rowHeight = 0;
            }
            int childLeft = getPaddingLeft() + x;
            if (rtl) childLeft = getWidth() - getPaddingRight() - x - childWidth;
            child.layout(childLeft, y, childLeft + childWidth, y + childHeight);
            x += childWidth + gap;
            rowHeight = Math.max(rowHeight, childHeight);
        }
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
    }
}
