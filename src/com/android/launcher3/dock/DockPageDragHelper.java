package com.android.launcher3.dock;

import android.graphics.Rect;

import com.android.launcher3.Alarm;
import com.android.launcher3.Launcher;
import com.android.launcher3.R;

/** Changes the page of the dock while an item is held at its left or right edge. */
public class DockPageDragHelper {

    private static final int DELAY_MS = 600;

    private final Launcher mLauncher;
    private final Alarm mAlarm = new Alarm();
    private final int mEdgeSize;
    private int mPendingStep;

    public DockPageDragHelper(Launcher launcher) {
        mLauncher = launcher;
        mEdgeSize = launcher.getResources().getDimensionPixelSize(R.dimen.dock_page_drag_edge);
        mAlarm.setOnAlarmListener(alarm -> changePage());
    }

    /** @param dock the bounds of the dock in the same coordinates as x */
    public void onDragOverDock(int x, Rect dock) {
        DockPager pager = mLauncher.getHotseat().getPager();
        int side = x < dock.left + mEdgeSize ? -1 : x > dock.right - mEdgeSize ? 1 : 0;
        int step = side * pager.getDirection();
        int target = pager.getCurrentPageIndex() + step;
        if (step == 0 || target < 0 || target >= pager.getPageCount()) {
            cancel();
        } else if (step != mPendingStep || !mAlarm.alarmPending()) {
            mPendingStep = step;
            mAlarm.setAlarm(DELAY_MS);
        }
    }

    public void cancel() {
        mPendingStep = 0;
        mAlarm.cancelAlarm();
    }

    private void changePage() {
        DockPager pager = mLauncher.getHotseat().getPager();
        int step = mPendingStep;
        mPendingStep = 0;
        if (step == 0 || !mLauncher.getDragController().isDragging()) return;
        // Look for the drop place again, the finger may stay where it is
        pager.snapToPage(pager.getCurrentPageIndex() + step, () -> {
            if (mLauncher.getDragController().isDragging()) {
                mLauncher.getDragController().forceTouchMove();
            }
        });
    }
}
