package com.android.launcher3.dock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction;

import com.android.launcher3.R;
import com.android.launcher3.Utilities;
import com.android.launcher3.util.Themes;

import java.util.function.IntConsumer;

/** Small dots that show which page of the dock is open. */
class DockPageIndicator extends View {

    private static final int INACTIVE_ALPHA = 110;

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float mRadius;
    private final IntConsumer mOnChangePage;

    private int mPageCount = 1;
    private float mPosition;

    /** @param onChangePage gets how many pages to move, for screen readers */
    DockPageIndicator(Context context, IntConsumer onChangePage) {
        super(context);
        mOnChangePage = onChangePage;
        mRadius = getResources().getDimension(R.dimen.dock_page_indicator_dot_size) / 2;
        mPaint.setColor(Themes.getAttrColor(context, R.attr.workspaceTextColor));
        // The dots are on the wallpaper, like the labels of the icons
        mPaint.setShadowLayer(mRadius, 0, 0, 0x66000000);
        setVisibility(GONE);
    }

    int getDesiredWidth() {
        return Math.round(mRadius * 2 * (mPageCount * 2 + 1));
    }

    int getDesiredHeight() {
        return Math.round(mRadius * 6);
    }

    /** @param position the open page, with fractions while it moves */
    void setPages(int count, float position) {
        mPageCount = count;
        mPosition = position;
        setVisibility(count > 1 ? VISIBLE : GONE);
        setContentDescription(getResources().getString(
                R.string.dock_page_description, Math.round(position) + 1, count));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float step = mRadius * 4;
        float first = getWidth() / 2f - step * (mPageCount - 1) / 2;
        boolean rtl = Utilities.isRtl(getResources());
        for (int i = 0; i < mPageCount; i++) {
            float active = Math.max(0, 1 - Math.abs(mPosition - i));
            mPaint.setAlpha(Math.round(INACTIVE_ALPHA + (255 - INACTIVE_ALPHA) * active));
            int column = rtl ? mPageCount - 1 - i : i;
            canvas.drawCircle(first + step * column, getHeight() / 2f, mRadius, mPaint);
        }
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        int page = Math.round(mPosition);
        info.setScrollable(true);
        if (page < mPageCount - 1) info.addAction(AccessibilityAction.ACTION_SCROLL_FORWARD);
        if (page > 0) info.addAction(AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle arguments) {
        if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) {
            mOnChangePage.accept(1);
            return true;
        } else if (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) {
            mOnChangePage.accept(-1);
            return true;
        }
        return super.performAccessibilityAction(action, arguments);
    }
}
