package app.lawnchair.allapps.pages

import android.content.Context
import androidx.recyclerview.widget.RecyclerView
import app.lawnchair.preferences2.PreferenceManager2
import com.android.launcher3.allapps.AllAppsRecyclerView
import com.patrykmichalik.opto.core.firstBlocking

/** Switches an app list between its normal vertical layout and pages that are swiped sideways. */
object DrawerPages {

    @JvmStatic
    fun isEnabled(context: Context) =
        PreferenceManager2.getInstance(context).drawerStyle.firstBlocking() == DrawerStyle.HORIZONTAL

    @JvmStatic
    fun isPaged(recyclerView: RecyclerView) =
        recyclerView.layoutManager is DrawerPagesLayoutManager

    /** Makes [recyclerView] use pages if [paged], or else [verticalLayoutManager]. */
    @JvmStatic
    fun update(
        recyclerView: AllAppsRecyclerView,
        verticalLayoutManager: RecyclerView.LayoutManager,
        paged: Boolean,
    ) {
        val current = recyclerView.layoutManager as? DrawerPagesLayoutManager
        if (paged == (current != null)) return
        if (current != null) {
            current.uninstall(recyclerView)
            recyclerView.layoutManager = verticalLayoutManager
        } else {
            DrawerPagesLayoutManager(recyclerView.context).install(recyclerView)
        }
    }
}
