package app.lawnchair.qsb

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import androidx.core.view.children
import app.lawnchair.homestrip.HomeStripRow
import app.lawnchair.homestrip.HomeStripView
import app.lawnchair.hotseat.LawnchairHotseat
import app.lawnchair.hotseat.SearchBarPosition
import app.lawnchair.preferences2.PreferenceManager2
import com.android.launcher3.Insettable
import com.android.launcher3.InsettableFrameLayout
import com.android.launcher3.Launcher
import com.android.launcher3.R
import com.android.launcher3.Workspace
import com.android.launcher3.WorkspaceLayoutManager
import com.patrykmichalik.opto.core.firstBlocking
import kotlin.math.abs
import kotlin.math.sign

/**
 * Holds the search bar when it is at the top of the home screen.
 *
 * It stays in place while the pages below it move. The pages start under it, see
 * [com.android.launcher3.DeviceProfile.topSearchBarHeightPx].
 *
 * On the first page the home strip comes first, and the bar is under it. The strip and the bar then
 * use the space of the bar and the first row together, so icons and widgets stay where they are.
 */
@SuppressLint("ViewConstructor")
class TopSearchBar(context: Context, private val workspace: Workspace<*>) :
    FrameLayout(context),
    Insettable {

    private val searchBar: View
    private val strip: HomeStripView?
    private val stripPlace = Rect()
    private val nextRow = Rect()
    private var visibleAlpha = 1f
    private var touchGoesToWorkspace = false

    private val placeOnDraw = ViewTreeObserver.OnPreDrawListener {
        placeStripAndBar()
        true
    }

    private val barHeight get() = Launcher.getLauncher(context).deviceProfile.topSearchBarHeightPx

    /** There is no room for the bar in landscape on phones. The strip is in the grid then. */
    private val isShowingStrip get() = strip != null && barHeight > 0

    init {
        val mode = PreferenceManager2.getInstance(context).hotseatMode.firstBlocking()
            .takeIf { it.isAvailable(context) } ?: LawnchairHotseat
        searchBar = LayoutInflater.from(context).inflate(mode.layoutResourceId, this, false)
        val height = resources.getDimensionPixelSize(R.dimen.qsb_widget_height)
        addView(searchBar, LayoutParams(LayoutParams.MATCH_PARENT, height, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        val showStrip = PreferenceManager2.getInstance(context).showHomeStrip.firstBlocking()
        strip = if (showStrip) HomeStripView(context) else null
        strip?.let { addView(it, LayoutParams(0, 0, Gravity.TOP or Gravity.LEFT)) }
        clipChildren = false
        clipToPadding = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (strip != null) viewTreeObserver.addOnPreDrawListener(placeOnDraw)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnPreDrawListener(placeOnDraw)
        super.onDetachedFromWindow()
    }

    override fun setInsets(insets: Rect) {
        val dp = Launcher.getLauncher(context).deviceProfile
        // There is no room for the bar in landscape on phones, just like in the dock
        searchBar.visibility = if (dp.topSearchBarHeightPx > 0) VISIBLE else GONE
        (layoutParams as FrameLayout.LayoutParams).apply {
            width = LayoutParams.MATCH_PARENT
            height = LayoutParams.MATCH_PARENT
            gravity = Gravity.TOP
            topMargin = insets.top
        }
        val padding = dp.getHotseatLayoutPadding(context)
        (searchBar.layoutParams as LayoutParams).apply {
            leftMargin = padding.left
            rightMargin = padding.right
        }
        requestLayout()
    }

    fun setSearchBarAlpha(alpha: Float) {
        visibleAlpha = alpha
        if (strip == null) searchBar.alpha = alpha else invalidate()
    }

    /**
     * The strip moves with the first page. So does the bar until it has faded out, and then it comes
     * in with the other page at its place there. This way they never cover an icon.
     */
    private fun placeStripAndBar() {
        val strip = strip ?: return
        val page = workspace.getScreenWithId(WorkspaceLayoutManager.FIRST_SCREEN_ID)
        strip.visibility = if (isShowingStrip && page != null) VISIBLE else GONE
        page?.findViewById<HomeStripRow>(R.id.search_container_workspace)?.setStripVisible(!isShowingStrip)
        if (!isShowingStrip || page == null || page.width == 0) return

        page.cellToRect(0, 0, page.countX, 1, stripPlace)
        page.cellToRect(0, 1, 1, 1, nextRow)
        val pageScroll = workspace.getScrollForPage(workspace.indexOfChild(page))
        stripPlace.offset(page.left - pageScroll, 0)
        strip.updatePlace(stripPlace)

        val width = workspace.width.toFloat()
        val pageOffset = (pageScroll - workspace.scrollX).toFloat()
        val distance = abs(pageOffset) / width
        strip.translationX = pageOffset
        if (distance < 0.5f) {
            searchBar.translationY = (nextRow.top - stripPlace.top).toFloat()
            searchBar.translationX = pageOffset
            searchBar.alpha = visibleAlpha * (1 - 2 * distance)
        } else {
            searchBar.translationY = 0f
            searchBar.translationX = if (distance < 1) pageOffset - sign(pageOffset) * width else 0f
            searchBar.alpha = visibleAlpha * (2 * distance - 1).coerceAtMost(1f)
        }
    }

    private fun View.updatePlace(place: Rect) {
        val lp = layoutParams as LayoutParams
        if (lp.width == place.width() && lp.height == place.height() && lp.leftMargin == place.left) return
        lp.width = place.width()
        lp.height = place.height()
        lp.leftMargin = place.left
        requestLayout()
    }

    /** Leaves touches next to the bar and the strip to the pages below. */
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN && !isOnContent(ev.x, ev.y)) return false
        return super.dispatchTouchEvent(ev)
    }

    private fun isOnContent(x: Float, y: Float) = children.any {
        it.visibility == VISIBLE && x >= it.x && x < it.x + it.width && y >= it.y && y < it.y + it.height
    }

    /** Lets sideways swipes that start on the bar change the home page. */
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        touchGoesToWorkspace = workspace.onInterceptTouchEvent(ev)
        return touchGoesToWorkspace
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!touchGoesToWorkspace) return false
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            touchGoesToWorkspace = false
        }
        return workspace.onTouchEvent(event)
    }

    companion object {
        /** Adds the bar behind the other layers of the home screen, if it belongs at the top. */
        @JvmStatic
        fun addIfNeeded(parent: ViewGroup, workspace: Workspace<*>): TopSearchBar? {
            if (SearchBarPosition.current(parent.context) != SearchBarPosition.TOP_OF_HOME_SCREEN) return null
            return TopSearchBar(workspace.context, workspace).also {
                val lp = InsettableFrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, 0)
                parent.addView(it, parent.indexOfChild(workspace) + 1, lp)
            }
        }
    }
}
