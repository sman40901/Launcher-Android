package app.lawnchair.homestrip

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout

/**
 * Takes the first row of the first home screen page, and shows the strip there.
 *
 * With the search bar at the top, [app.lawnchair.qsb.TopSearchBar] shows the strip above the bar
 * instead, and this only keeps the row free.
 */
class HomeStripRow(context: Context, attrs: AttributeSet?) : FrameLayout(context, attrs) {

    private val strip = HomeStripView(context)

    init {
        addView(strip, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    fun setStripVisible(isVisible: Boolean) {
        strip.visibility = if (isVisible) VISIBLE else GONE
    }
}
