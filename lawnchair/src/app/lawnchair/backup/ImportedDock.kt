package app.lawnchair.backup

import com.android.launcher3.dock.DockPositions

/**
 * Works out where the dock items of an imported layout go.
 *
 * Some layouts have several items at the same place of the dock, on different pages. These get their
 * own dock pages here. In others the page number only repeats the place, then there is one page.
 */
class ImportedDock(items: List<Item>, private val columns: Int) {

    data class Item(val page: Int, val column: Int)

    private val pages: List<Int> = items
        .takeIf { list -> list.groupBy { it.column }.any { (_, same) -> same.map { it.page }.distinct().size > 1 } }
        ?.map { it.page }?.distinct()?.sorted()
        .orEmpty()

    val pageCount = pages.size.coerceIn(1, DockPositions.MAX_PAGES)

    /** The place to store, or null if the item is outside of the dock. */
    fun placeOf(item: Item): Int? {
        val page = pages.indexOf(item.page).coerceAtLeast(0)
        if (item.column !in 0 until columns || page >= pageCount) return null
        return DockPositions.storedPlace(page, item.column, columns)
    }
}
