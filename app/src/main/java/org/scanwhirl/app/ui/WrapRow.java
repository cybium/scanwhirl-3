package org.scanwhirl.app.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import org.scanwhirl.app.ui.theme.Tokens;

/**
 * Holds exactly two children: a growing first view and a trailing second view. If the first view's
 * natural width plus the second's fits the available width, both sit on one row with the second at
 * the end; otherwise the first takes a row of its own and the second moves to the next row, aligned
 * to the end. The class is RTL aware and its height is the sum of the used rows.
 */
public final class WrapRow extends ViewGroup {

    private final int rowGap;
    private boolean singleRow = true;

    public WrapRow(Context c) {
        super(c);
        rowGap = Ui.px(c, Tokens.DP_SPACE_HALF);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        View first = getChildAt(0);
        View second = getChildAt(1);
        if (first == null || second == null) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            return;
        }

        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int paddingX = getPaddingLeft() + getPaddingRight();
        int available = widthMode == MeasureSpec.UNSPECIFIED
                ? 0 : Math.max(0, widthSize - paddingX);

        int loose = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        second.measure(loose, loose);
        int secondWidth = second.getMeasuredWidth();
        int secondHeight = second.getMeasuredHeight();

        first.measure(loose, loose);
        int firstNaturalWidth = first.getMeasuredWidth();

        singleRow = widthMode == MeasureSpec.UNSPECIFIED
                || firstNaturalWidth + secondWidth <= available;

        int contentWidth;
        int contentHeight;
        if (singleRow) {
            int firstSlot = widthMode == MeasureSpec.UNSPECIFIED
                    ? firstNaturalWidth : Math.max(0, available - secondWidth);
            if (widthMode != MeasureSpec.UNSPECIFIED) {
                first.measure(MeasureSpec.makeMeasureSpec(firstSlot, MeasureSpec.EXACTLY), loose);
            }
            contentWidth = firstSlot + secondWidth;
            contentHeight = Math.max(first.getMeasuredHeight(), secondHeight);
        } else {
            first.measure(MeasureSpec.makeMeasureSpec(available, MeasureSpec.EXACTLY), loose);
            contentWidth = available;
            contentHeight = first.getMeasuredHeight() + rowGap + secondHeight;
        }

        setMeasuredDimension(
                resolveSize(contentWidth + paddingX, widthMeasureSpec),
                resolveSize(contentHeight + getPaddingTop() + getPaddingBottom(), heightMeasureSpec));
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        View first = getChildAt(0);
        View second = getChildAt(1);
        if (first == null || second == null) return;

        int start = getPaddingLeft();
        int end = right - left - getPaddingRight();
        int contentTop = getPaddingTop();
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;

        int firstWidth = first.getMeasuredWidth();
        int firstHeight = first.getMeasuredHeight();
        int secondWidth = second.getMeasuredWidth();
        int secondHeight = second.getMeasuredHeight();

        if (singleRow) {
            int rowHeight = Math.max(firstHeight, secondHeight);
            int firstTop = contentTop + (rowHeight - firstHeight) / 2;
            int secondTop = contentTop + (rowHeight - secondHeight) / 2;
            if (rtl) {
                first.layout(end - firstWidth, firstTop, end, firstTop + firstHeight);
                second.layout(start, secondTop, start + secondWidth, secondTop + secondHeight);
            } else {
                first.layout(start, firstTop, start + firstWidth, firstTop + firstHeight);
                second.layout(end - secondWidth, secondTop, end, secondTop + secondHeight);
            }
        } else {
            int secondTop = contentTop + firstHeight + rowGap;
            if (rtl) {
                first.layout(end - firstWidth, contentTop, end, contentTop + firstHeight);
                second.layout(start, secondTop, start + secondWidth, secondTop + secondHeight);
            } else {
                first.layout(start, contentTop, start + firstWidth, contentTop + firstHeight);
                second.layout(end - secondWidth, secondTop, end, secondTop + secondHeight);
            }
        }
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
    }
}
