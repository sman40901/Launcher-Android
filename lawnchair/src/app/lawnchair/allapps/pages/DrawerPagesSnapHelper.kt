package app.lawnchair.allapps.pages

import android.content.Context
import android.util.DisplayMetrics
import android.view.View
import androidx.recyclerview.widget.LinearSmoothScroller
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SnapHelper

/** Makes swipes stop at a whole page, and move by at most one page. */
class DrawerPagesSnapHelper : SnapHelper() {

    private var context: Context? = null

    override fun attachToRecyclerView(recyclerView: RecyclerView?) {
        context = recyclerView?.context
        super.attachToRecyclerView(recyclerView)
    }

    override fun calculateDistanceToFinalSnap(
        layoutManager: RecyclerView.LayoutManager,
        targetView: View,
    ): IntArray {
        layoutManager as DrawerPagesLayoutManager
        return intArrayOf(layoutManager.distanceToPageOf(layoutManager.getPosition(targetView)), 0)
    }

    override fun findSnapView(layoutManager: RecyclerView.LayoutManager): View? {
        layoutManager as DrawerPagesLayoutManager
        return layoutManager.findViewByPosition(layoutManager.findTargetPosition(velocityX = 0))
    }

    override fun findTargetSnapPosition(
        layoutManager: RecyclerView.LayoutManager,
        velocityX: Int,
        velocityY: Int,
    ) = (layoutManager as DrawerPagesLayoutManager).findTargetPosition(velocityX)

    override fun createScroller(layoutManager: RecyclerView.LayoutManager) = context?.let {
        DrawerPagesScroller(it, layoutManager as DrawerPagesLayoutManager)
    }
}

/** Scrolls until the page of the target item is shown. */
class DrawerPagesScroller(
    context: Context,
    private val pages: DrawerPagesLayoutManager,
) : LinearSmoothScroller(context) {

    override fun onTargetFound(targetView: View, state: RecyclerView.State, action: Action) {
        val dx = pages.distanceToPageOf(getChildPosition(targetView))
        if (dx != 0) action.update(dx, 0, SNAP_DURATION_MS, mDecelerateInterpolator)
    }

    override fun calculateSpeedPerPixel(displayMetrics: DisplayMetrics) =
        MS_PER_INCH / displayMetrics.densityDpi

    private companion object {
        const val SNAP_DURATION_MS = 280
        const val MS_PER_INCH = 25f
    }
}
