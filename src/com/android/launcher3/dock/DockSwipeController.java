package com.android.launcher3.dock;

import static com.android.launcher3.LauncherState.NORMAL;

import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.ViewConfiguration;

import com.android.launcher3.AbstractFloatingView;
import com.android.launcher3.Launcher;
import com.android.launcher3.R;
import com.android.launcher3.util.TouchController;

/**
 * Changes the page of the dock with sideways swipes that start on it. Without further pages the
 * swipes go to the home screen as usual.
 */
public class DockSwipeController implements TouchController {

    private static final float MIN_PART_TO_CHANGE_PAGE = 0.4f;

    private final Launcher mLauncher;
    private final int mTouchSlop;
    private final int mMinFlingVelocity;
    private final Rect mDockBounds = new Rect();

    private VelocityTracker mVelocityTracker;
    private boolean mCanSwipe;
    private boolean mSwiping;
    private float mDownX;
    private float mDownY;
    private float mSwipeStartX;
    private float mStartPosition;

    public DockSwipeController(Launcher launcher) {
        mLauncher = launcher;
        mTouchSlop = ViewConfiguration.get(launcher).getScaledTouchSlop();
        mMinFlingVelocity = launcher.getResources()
                .getDimensionPixelSize(R.dimen.dock_page_fling_velocity);
    }

    private DockPager getPager() {
        return mLauncher.getHotseat().getPager();
    }

    @Override
    public boolean onControllerInterceptTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                mSwiping = false;
                mDownX = ev.getX();
                mDownY = ev.getY();
                mCanSwipe = getPager().getPageCount() > 1
                        && mLauncher.isInState(NORMAL)
                        && AbstractFloatingView.getTopOpenView(mLauncher) == null
                        && isOverDock(ev);
                recycleTracker();
                if (mCanSwipe) {
                    mVelocityTracker = VelocityTracker.obtain();
                    mVelocityTracker.addMovement(ev);
                }
            }
            case MotionEvent.ACTION_POINTER_DOWN -> mCanSwipe = false;
            case MotionEvent.ACTION_MOVE -> {
                if (!mCanSwipe) break;
                mVelocityTracker.addMovement(ev);
                float dx = Math.abs(ev.getX() - mDownX);
                float dy = Math.abs(ev.getY() - mDownY);
                if (mLauncher.getDragController().isDragging() || dy > mTouchSlop && dy >= dx) {
                    mCanSwipe = false;
                } else if (dx > mTouchSlop) {
                    mSwiping = true;
                    mSwipeStartX = ev.getX();
                    mStartPosition = getPager().getPosition();
                }
            }
            case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                mCanSwipe = false;
                recycleTracker();
            }
            default -> { }
        }
        return mSwiping;
    }

    @Override
    public boolean onControllerTouchEvent(MotionEvent ev) {
        if (!mSwiping) return false;
        if (mVelocityTracker != null) mVelocityTracker.addMovement(ev);
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_MOVE ->
                    getPager().drag(mStartPosition, ev.getX() - mSwipeStartX);
            case MotionEvent.ACTION_UP -> finish(ev.getX() - mSwipeStartX, getVelocity());
            case MotionEvent.ACTION_CANCEL -> finish(0, 0);
            default -> { }
        }
        return true;
    }

    private void finish(float distance, float velocity) {
        mSwiping = false;
        mCanSwipe = false;
        recycleTracker();
        DockPager pager = getPager();
        // Positive when the swipe goes to a later page
        float moved = -distance * pager.getDirection();
        float speed = -velocity * pager.getDirection();
        int step = 0;
        if (Math.abs(speed) > mMinFlingVelocity) {
            step = speed * moved > 0 ? (int) Math.signum(moved) : 0;
        } else if (Math.abs(moved) > mLauncher.getHotseat().getWidth() * MIN_PART_TO_CHANGE_PAGE) {
            step = (int) Math.signum(moved);
        }
        pager.snapToPage(pager.getCurrentPageIndex() + step);
    }

    private float getVelocity() {
        if (mVelocityTracker == null) return 0;
        mVelocityTracker.computeCurrentVelocity(1000);
        return mVelocityTracker.getXVelocity();
    }

    /** Leaves out the system gesture area below the dock. */
    private boolean isOverDock(MotionEvent ev) {
        mLauncher.getDragLayer()
                .getDescendantRectRelativeToSelf(mLauncher.getHotseat(), mDockBounds);
        int gestureArea = mLauncher.getDeviceProfile().isVerticalBarLayout()
                ? 0 : mLauncher.getDeviceProfile().getInsets().bottom;
        mDockBounds.bottom -= gestureArea;
        return mDockBounds.contains((int) ev.getX(), (int) ev.getY());
    }

    private void recycleTracker() {
        if (mVelocityTracker != null) {
            mVelocityTracker.recycle();
            mVelocityTracker = null;
        }
    }
}
