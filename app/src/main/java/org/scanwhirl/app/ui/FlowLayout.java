package org.scanwhirl.app.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** A row that carries its children onto extra lines instead of cutting them off. */
public class FlowLayout extends ViewGroup {

    private final int gap;

    public FlowLayout(Context context, int gapPx) {
        super(context);
        this.gap = gapPx;
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int horizontalPadding = getPaddingLeft() + getPaddingRight();
        int available = MeasureSpec.getSize(widthMeasureSpec) - horizontalPadding;
        int limit = widthMode == MeasureSpec.UNSPECIFIED ? 0 : available;
        int pen = 0;
        int usedHeight = 0;
        int rowHeight = 0;
        int widest = 0;
        for (int index = 0; index < getChildCount(); index++) {
            View child = getChildAt(index);
            if (child.getVisibility() == GONE) {
                continue;
            }
            int childWidthSpec = limit > 0
                    ? MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST)
                    : MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
            child.measure(childWidthSpec, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            int childWidth = child.getMeasuredWidth();
            int childHeight = child.getMeasuredHeight();
            if (pen > 0 && pen + gap + childWidth > limit) {
                widest = Math.max(widest, pen);
                usedHeight += rowHeight + gap;
                pen = childWidth;
                rowHeight = childHeight;
            } else {
                pen = (pen > 0 ? pen + gap : 0) + childWidth;
                rowHeight = Math.max(rowHeight, childHeight);
            }
        }
        widest = Math.max(widest, pen);
        int preferredWidth = widest + horizontalPadding;
        int preferredHeight = usedHeight + rowHeight + getPaddingTop() + getPaddingBottom();
        int width = widthMode == MeasureSpec.EXACTLY
                ? MeasureSpec.getSize(widthMeasureSpec)
                : resolveSize(preferredWidth, widthMeasureSpec);
        setMeasuredDimension(width, resolveSize(preferredHeight, heightMeasureSpec));
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int limit = getWidth() - getPaddingLeft() - getPaddingRight();
        int pen = 0;
        int y = getPaddingTop();
        int rowHeight = 0;
        for (int index = 0; index < getChildCount(); index++) {
            View child = getChildAt(index);
            if (child.getVisibility() == GONE) {
                continue;
            }
            int childWidth = child.getMeasuredWidth();
            int childHeight = child.getMeasuredHeight();
            if (pen > 0 && pen + gap + childWidth > limit) {
                pen = 0;
                y += rowHeight + gap;
                rowHeight = 0;
            }
            int childLeft = getPaddingLeft() + (pen > 0 ? pen + gap : 0);
            child.layout(childLeft, y, childLeft + childWidth, y + childHeight);
            pen = (childLeft - getPaddingLeft()) + childWidth;
            rowHeight = Math.max(rowHeight, childHeight);
        }
    }
}
