package com.android.launcher3.dock;

import static com.android.app.animation.Interpolators.DECELERATE_1_5;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Rect;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.MeasureSpec;

import com.android.launcher3.CellLayout;
import com.android.launcher3.CellLayoutContainer;
import com.android.launcher3.DeviceProfile;
import com.android.launcher3.Hotseat;
import com.android.launcher3.R;
import com.android.launcher3.Utilities;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns the dock into several pages. With one page, which is the default, it does nothing.
 *
 * <p>Every page is a grid of its own, so moving icons around never pushes one to another page. The
 * search bar and the background belong to the dock and stay where they are.
 */
public class DockPager {

    private static final int SNAP_DURATION_MS = 250;
    /** How much of a swipe past the first or last page is shown. */
    private static final float OVERSCROLL_FACTOR = 0.2f;

    private final Hotseat mDock;
    private final List<DockPage> mOtherPages = new ArrayList<>();
    private final DockPageIndicator mIndicator;

    private CellLayoutContainer mContainer;
    private int mCurrentPage;
    private float mPosition;
    private ValueAnimator mSnapAnimator;

    public DockPager(Hotseat dock) {
        mDock = dock;
        mIndicator = new DockPageIndicator(dock.getContext(), by -> snapToPage(mCurrentPage + by));
        dock.addView(mIndicator);
    }

    public void setContainer(CellLayoutContainer container) {
        mContainer = container;
        mOtherPages.forEach(page -> page.setCellLayoutContainer(container));
    }

    /** Empties all further pages and sets how many there are, and their grid. */
    public void reset(int pageCount, int countX, int countY, DeviceProfile dp) {
        while (mOtherPages.size() > pageCount - 1) {
            mDock.removeViewFromDock(mOtherPages.remove(mOtherPages.size() - 1));
        }
        while (mOtherPages.size() < pageCount - 1) {
            DockPage page = (DockPage) LayoutInflater.from(mDock.getContext())
                    .inflate(R.layout.dock_page, mDock, false);
            page.setCellLayoutContainer(mContainer);
            mOtherPages.add(page);
            mDock.addView(page);
        }
        for (DockPage page : mOtherPages) {
            page.removeAllViewsInLayout();
            page.resetCellSize(dp);
            page.setGridSize(countX, countY);
        }
        cancelSnap();
        setPosition(Math.min(mCurrentPage, pageCount - 1));
        mDock.requestLayout();
    }

    public int getPageCount() {
        return mOtherPages.size() + 1;
    }

    public int getCurrentPageIndex() {
        return mCurrentPage;
    }

    /** The page at the index, or null if so many pages are not shown. */
    public CellLayout getPage(int index) {
        if (index == 0) return mDock;
        return index > 0 && index < getPageCount() ? mOtherPages.get(index - 1) : null;
    }

    public CellLayout getCurrentPage() {
        return getPage(mCurrentPage);
    }

    /** Index of a view that is a page of the dock, otherwise -1. */
    public int indexOfPage(View view) {
        return view == mDock ? 0 : view instanceof DockPage page && mOtherPages.contains(page)
                ? mOtherPages.indexOf(page) + 1 : -1;
    }

    /** Keeps the further pages in the same place as the first one. */
    public void onMeasure(int width, int height) {
        for (DockPage page : mOtherPages) {
            page.setPadding(mDock.getPaddingLeft(), mDock.getPaddingTop(),
                    mDock.getPaddingRight(), mDock.getPaddingBottom());
            page.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
        }
        mIndicator.measure(
                MeasureSpec.makeMeasureSpec(mIndicator.getDesiredWidth(), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(mIndicator.getDesiredHeight(), MeasureSpec.EXACTLY));
    }

    public void onLayout(int width, int height, DeviceProfile dp) {
        for (DockPage page : mOtherPages) {
            page.layout(0, 0, width, height);
        }
        int left = (width - mIndicator.getMeasuredWidth()) / 2;
        int top = dp.getDockPageIndicatorCenterY(height, mDock.getPaddingTop(),
                mDock.getPaddingBottom()) - mIndicator.getMeasuredHeight() / 2;
        mIndicator.layout(left, top, left + mIndicator.getMeasuredWidth(),
                top + mIndicator.getMeasuredHeight());
        setPosition(mPosition);
    }

    /** Moves the pages with the finger. */
    public void drag(float startPosition, float distance) {
        cancelSnap();
        if (mDock.getWidth() == 0) return;
        float position = startPosition - distance * getDirection() / mDock.getWidth();
        int last = getPageCount() - 1;
        if (position < 0) position *= OVERSCROLL_FACTOR;
        if (position > last) position = last + (position - last) * OVERSCROLL_FACTOR;
        setPosition(position);
    }

    public float getPosition() {
        return mPosition;
    }

    /** 1 if later pages are on the right, -1 if they are on the left. */
    public int getDirection() {
        return Utilities.isRtl(mDock.getResources()) ? -1 : 1;
    }

    public void snapToPage(int page) {
        snapToPage(page, () -> { });
    }

    public void snapToPage(int page, Runnable onEnd) {
        cancelSnap();
        mCurrentPage = Utilities.boundToRange(page, 0, getPageCount() - 1);
        ValueAnimator animator = ValueAnimator.ofFloat(mPosition, mCurrentPage);
        animator.setDuration(SNAP_DURATION_MS);
        animator.setInterpolator(DECELERATE_1_5);
        animator.addUpdateListener(a -> setPosition((float) a.getAnimatedValue()));
        animator.addListener(new AnimatorListenerAdapter() {
            private boolean mCancelled;

            @Override
            public void onAnimationCancel(Animator animation) {
                mCancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (mCancelled) return;
                setPosition(mCurrentPage);
                onEnd.run();
            }
        });
        mSnapAnimator = animator;
        animator.start();
    }

    private void cancelSnap() {
        if (mSnapAnimator != null) {
            mSnapAnimator.cancel();
            mSnapAnimator = null;
        }
    }

    private void setPosition(float position) {
        mPosition = position;
        int count = getPageCount();
        int width = mDock.getWidth();
        for (int i = 0; i < count; i++) {
            // On the first page only the items move, not the dock with the search bar
            View content = i == 0 ? mDock.getShortcutsAndWidgets() : mOtherPages.get(i - 1);
            float offset = i - position;
            content.setTranslationX(offset * width * getDirection());
            content.setVisibility(Math.abs(offset) < 1 ? View.VISIBLE : View.INVISIBLE);
        }
        // The dock can be a column at the side, its pages may not slide over the home screen
        boolean settled = position == Math.round(position);
        mDock.setClipBounds(count == 1 || settled ? null
                : new Rect(0, -mDock.getTop(), width, mDock.getHeight()));
        mIndicator.setPages(count, position);
    }
}
