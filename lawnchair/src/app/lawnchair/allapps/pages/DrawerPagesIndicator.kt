package app.lawnchair.allapps.pages

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.android.launcher3.R
import com.android.launcher3.util.Themes
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Draws a dot for each page of the app drawer below the apps, if there is more than one page. */
class DrawerPagesIndicator(
    context: Context,
    private val pages: DrawerPagesLayoutManager,
) : RecyclerView.ItemDecoration() {

    private val dotSize = context.resources.getDimension(R.dimen.page_indicator_dot_size)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Themes.getAttrColor(context, android.R.attr.textColorPrimary)
    }

    override fun onDrawOver(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val count = pages.pageCount
        if (count < 2 || state.itemCount == 0) return

        // Move the dots closer together if there are too many for the width.
        val spacing = min(dotSize * 2.5f, (parent.width - dotSize) / count)
        val radius = min(dotSize, spacing * 0.8f) / 2
        val direction = if (parent.layoutDirection == View.LAYOUT_DIRECTION_RTL) -1 else 1
        val firstX = parent.width / 2f - direction * spacing * (count - 1) / 2
        val y = parent.height - parent.paddingBottom - pages.indicatorHeight / 2f

        for (page in 0 until count) {
            val activeness = max(0f, 1 - abs(pages.pageProgress - page))
            paint.alpha = (INACTIVE_ALPHA + (ACTIVE_ALPHA - INACTIVE_ALPHA) * activeness).roundToInt()
            canvas.drawCircle(firstX + direction * page * spacing, y, radius, paint)
        }
    }

    private companion object {
        const val ACTIVE_ALPHA = 255
        const val INACTIVE_ALPHA = 80
    }
}
