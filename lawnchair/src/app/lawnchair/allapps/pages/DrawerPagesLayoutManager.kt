package app.lawnchair.allapps.pages

import android.content.Context
import android.graphics.PointF
import android.graphics.Rect
import android.os.Bundle
import android.os.Parcelable
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.android.launcher3.R
import com.android.launcher3.views.ActivityContext
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Lays out apps in pages that are swiped sideways. Each page is filled row by row, with as many
 * rows as fit in the list. The column count and row height come from the device profile, just like
 * in the vertical list.
 *
 * All items must be icons. Items that need a full row, such as headers, aren't supported.
 */
class DrawerPagesLayoutManager(context: Context) :
    RecyclerView.LayoutManager(),
    RecyclerView.SmoothScroller.ScrollVectorProvider {

    private val activityContext: ActivityContext = ActivityContext.lookupContext(context)
    private val snapHelper = DrawerPagesSnapHelper()
    private val indicator = DrawerPagesIndicator(context, this)
    /** Height of the area for the page indicator, directly above the bottom padding. */
    val indicatorHeight =
        context.resources.getDimensionPixelSize(R.dimen.drawer_pages_indicator_height)

    private var columns = 1
    private var rows = 1
    private var rowHeight = 0

    /** Distance from the start of one page to the start of the next. */
    private var pageWidth = 0

    /** Distance scrolled from the first page, also in right-to-left layouts. */
    private var scrollOffset = 0
    private var laidOutPages = IntRange.EMPTY
    private var pendingPosition = RecyclerView.NO_POSITION

    private val isRtl get() = layoutDirection == View.LAYOUT_DIRECTION_RTL
    private val itemsPerPage get() = columns * rows
    private val maxScrollOffset get() = (pageCount - 1) * pageWidth
    private val currentPage get() = pageProgress.roundToInt()

    val pageCount get() = max(1, (itemCount + itemsPerPage - 1) / itemsPerPage)

    /** The page that is shown, with a fraction while moving to another page. */
    val pageProgress get() = if (pageWidth == 0) 0f else scrollOffset / pageWidth.toFloat()

    fun install(recyclerView: RecyclerView) {
        recyclerView.layoutManager = this
        recyclerView.addItemDecoration(indicator)
        snapHelper.attachToRecyclerView(recyclerView)
    }

    fun uninstall(recyclerView: RecyclerView) {
        snapHelper.attachToRecyclerView(null)
        recyclerView.removeItemDecoration(indicator)
    }

    // Layout

    override fun generateDefaultLayoutParams() = RecyclerView.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
    )

    override fun onLayoutChildren(recycler: RecyclerView.Recycler, state: RecyclerView.State) {
        detachAndScrapAttachedViews(recycler)
        laidOutPages = IntRange.EMPTY
        if (state.itemCount == 0 || width == 0 || height == 0) return

        val firstVisiblePosition = currentPage * itemsPerPage
        val gridChanged = updateGrid()
        if (pendingPosition != RecyclerView.NO_POSITION) {
            scrollOffset = pageOf(pendingPosition) * pageWidth
        } else if (gridChanged) {
            // Stay at the same apps when the size of the pages changes.
            scrollOffset = pageOf(firstVisiblePosition) * pageWidth
        }
        pendingPosition = RecyclerView.NO_POSITION
        scrollOffset = scrollOffset.coerceIn(0, maxScrollOffset)
        fillPages(recycler)
    }

    /** Returns whether the grid is different from before. */
    private fun updateGrid(): Boolean {
        val deviceProfile = activityContext.deviceProfile
        val newColumns = max(1, deviceProfile.numShownAllAppsColumns)
        val newRowHeight = max(1, deviceProfile.allAppsCellHeightPx)
        val availableHeight = height - paddingTop - paddingBottom - indicatorHeight
        val newRows = max(1, availableHeight / newRowHeight)
        val changed = newColumns != columns || newRows != rows || width != pageWidth
        columns = newColumns
        rows = newRows
        rowHeight = newRowHeight
        pageWidth = width
        return changed
    }

    /**
     * Lays out the current page and the ones next to it, so that they are ready for swiping and for
     * moving the focus with a keyboard.
     */
    private fun fillPages(recycler: RecyclerView.Recycler) {
        val pages = max(0, currentPage - 1)..minOf(pageCount - 1, currentPage + 1)
        if (pages == laidOutPages) return

        for (i in childCount - 1 downTo 0) {
            val child = getChildAt(i) ?: continue
            if (getPosition(child) / itemsPerPage !in pages) removeAndRecycleViewAt(i, recycler)
        }
        var insertIndex = 0
        for (page in pages) {
            val first = page * itemsPerPage
            val last = minOf(first + itemsPerPage, itemCount) - 1
            if (page !in laidOutPages) {
                for (position in first..last) {
                    layoutItem(recycler, position, insertIndex + position - first)
                }
            }
            insertIndex += last - first + 1
        }
        laidOutPages = pages
    }

    private fun layoutItem(recycler: RecyclerView.Recycler, position: Int, childIndex: Int) {
        val view = recycler.getViewForPosition(position)
        addView(view, childIndex)

        val indexInPage = position % itemsPerPage
        val column = indexInPage % columns
        val row = indexInPage / columns
        val contentWidth = width - paddingLeft - paddingRight
        val start = contentWidth * column / columns
        val end = contentWidth * (column + 1) / columns
        val pageOffset = position / itemsPerPage * pageWidth - scrollOffset

        val left: Int
        val right: Int
        if (isRtl) {
            right = width - paddingRight - start - pageOffset
            left = width - paddingRight - end - pageOffset
        } else {
            left = paddingLeft + start + pageOffset
            right = paddingLeft + end + pageOffset
        }
        val top = paddingTop + row * rowHeight

        val lp = view.layoutParams as RecyclerView.LayoutParams
        val decoration = Rect().also { calculateItemDecorationsForChild(view, it) }
        view.measure(
            View.MeasureSpec.makeMeasureSpec(
                max(0, right - left - lp.leftMargin - lp.rightMargin - decoration.left - decoration.right),
                View.MeasureSpec.EXACTLY,
            ),
            // Items fill the row, so that folders line up with apps.
            View.MeasureSpec.makeMeasureSpec(
                max(0, rowHeight - lp.topMargin - lp.bottomMargin - decoration.top - decoration.bottom),
                View.MeasureSpec.EXACTLY,
            ),
        )
        layoutDecoratedWithMargins(view, left, top, right, top + rowHeight)
    }

    // Scrolling

    override fun canScrollHorizontally() = pageCount > 1

    override fun scrollHorizontallyBy(
        dx: Int,
        recycler: RecyclerView.Recycler,
        state: RecyclerView.State,
    ): Int {
        if (childCount == 0) return 0
        val direction = if (isRtl) -1 else 1
        val newOffset = (scrollOffset + dx * direction).coerceIn(0, maxScrollOffset)
        val consumed = (newOffset - scrollOffset) * direction
        scrollOffset = newOffset
        offsetChildrenHorizontal(-consumed)
        fillPages(recycler)
        return consumed
    }

    override fun computeHorizontalScrollExtent(state: RecyclerView.State) = pageWidth

    override fun computeHorizontalScrollRange(state: RecyclerView.State) = pageCount * pageWidth

    override fun computeHorizontalScrollOffset(state: RecyclerView.State) =
        if (isRtl) maxScrollOffset - scrollOffset else scrollOffset

    override fun scrollToPosition(position: Int) {
        pendingPosition = position
        requestLayout()
    }

    override fun smoothScrollToPosition(
        recyclerView: RecyclerView,
        state: RecyclerView.State,
        position: Int,
    ) {
        startSmoothScroll(
            DrawerPagesScroller(recyclerView.context, this).apply {
                targetPosition = firstPositionOf(pageOf(position))
            },
        )
    }

    override fun computeScrollVectorForPosition(targetPosition: Int): PointF {
        val forward = pageOf(targetPosition) * pageWidth >= scrollOffset
        return PointF(if (forward != isRtl) 1f else -1f, 0f)
    }

    /** Shows the whole page of a view that gets the focus, instead of only the view itself. */
    override fun requestChildRectangleOnScreen(
        parent: RecyclerView,
        child: View,
        rect: Rect,
        immediate: Boolean,
        focusedChildVisible: Boolean,
    ): Boolean {
        val position = getPosition(child)
        if (distanceToPageOf(position) == 0) return false
        if (immediate) scrollToPosition(position) else parent.smoothScrollToPosition(position)
        return true
    }

    /** How far to scroll, in screen coordinates, to show the page that has [position]. */
    fun distanceToPageOf(position: Int): Int {
        val distance = pageOf(position) * pageWidth - scrollOffset
        return if (isRtl) -distance else distance
    }

    /** First item of the page to stop at. A [velocityX] of 0 means the nearest page. */
    fun findTargetPosition(velocityX: Int): Int {
        if (itemCount == 0 || pageWidth == 0) return RecyclerView.NO_POSITION
        val velocity = if (isRtl) -velocityX else velocityX
        val page = when {
            velocity > 0 -> scrollOffset / pageWidth + 1
            velocity < 0 -> (scrollOffset + pageWidth - 1) / pageWidth - 1
            else -> currentPage
        }
        return firstPositionOf(page.coerceIn(0, pageCount - 1))
    }

    private fun firstPositionOf(page: Int) = page * itemsPerPage

    private fun pageOf(position: Int) = position.coerceIn(0, max(0, itemCount - 1)) / itemsPerPage

    // Saved state

    override fun onSaveInstanceState(): Parcelable = Bundle().apply {
        // A requested position may not be laid out yet, for example while the drawer is closed.
        val isPending = pendingPosition != RecyclerView.NO_POSITION
        putInt(KEY_POSITION, if (isPending) pendingPosition else firstPositionOf(currentPage))
    }

    override fun onRestoreInstanceState(state: Parcelable?) {
        // The state is of another class if it was saved by the vertical list.
        if (state is Bundle) scrollToPosition(state.getInt(KEY_POSITION))
    }

    private companion object {
        const val KEY_POSITION = "position"
    }
}
