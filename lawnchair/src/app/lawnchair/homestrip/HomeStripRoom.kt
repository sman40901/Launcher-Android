package app.lawnchair.homestrip

import android.content.ContentValues
import android.content.Context
import android.util.Log
import androidx.annotation.WorkerThread
import app.lawnchair.homesteps.HomeSteps
import app.lawnchair.preferences2.PreferenceManager2
import com.android.launcher3.InvariantDeviceProfile
import com.android.launcher3.LauncherSettings.Favorites
import com.android.launcher3.WorkspaceLayoutManager.FIRST_SCREEN_ID
import com.android.launcher3.model.ModelDbController
import com.android.launcher3.util.CellAndSpan
import com.android.launcher3.util.GridOccupancy
import com.patrykmichalik.opto.core.firstBlocking

/**
 * Moves icons and widgets out of the row that the strip takes.
 *
 * They can be there after the strip is turned on, or after a layout without a strip is restored. They
 * go to the first free place, on a new page if there is none.
 */
object HomeStripRoom {

    private const val TAG = "HomeStripRoom"

    private class Item(val id: Int, val screen: Int, val cells: CellAndSpan)

    /**
     * Returns whether the strip takes the row. A load has to use this answer to the end: the setting
     * can change in the meantime, and then items that were not moved would count as overlapping.
     */
    @WorkerThread
    @JvmStatic
    fun freeRow(context: Context, database: ModelDbController): Boolean {
        if (!PreferenceManager2.getInstance(context).showHomeStrip.firstBlocking()) return false
        moveItems(context, database)
        return true
    }

    private fun moveItems(context: Context, database: ModelDbController) {
        val profile = InvariantDeviceProfile.INSTANCE.get(context)
        val columns = HomeSteps.fromCells(profile.numColumns)
        val rows = HomeSteps.fromCells(profile.numRows)
        val stripRows = HomeSteps.perCell()

        val (inTheWay, others) = readItems(database)
            .partition { it.screen == FIRST_SCREEN_ID && it.cells.cellY < stripRows }
        if (inTheWay.isEmpty()) return

        val pages = sortedMapOf(FIRST_SCREEN_ID to GridOccupancy(columns, rows))
        pages.getValue(FIRST_SCREEN_ID).markCells(0, 0, columns, stripRows, true)
        others.forEach { item ->
            pages.getOrPut(item.screen) { GridOccupancy(columns, rows) }.markCells(item.cells, true)
        }

        database.newTransaction().use { transaction ->
            inTheWay.sortedBy { it.cells.cellX }.forEach { item ->
                val place = IntArray(2)
                val spanX = item.cells.spanX.coerceAtMost(columns)
                val spanY = item.cells.spanY.coerceAtMost(rows)
                val page = pages.entries.firstOrNull { it.value.findVacantCell(place, spanX, spanY, HomeSteps.perCell()) }?.key
                    ?: (pages.lastKey() + 1).also {
                        pages[it] = GridOccupancy(columns, rows)
                        place.fill(0)
                    }
                pages.getValue(page).markCells(place[0], place[1], spanX, spanY, true)
                val values = ContentValues().apply {
                    put(Favorites.SCREEN, page)
                    HomeSteps.write(this, Favorites.CELLX, place[0])
                    HomeSteps.write(this, Favorites.CELLY, place[1])
                }
                database.update(Favorites.TABLE_NAME, values, "${Favorites._ID} = ?", arrayOf(item.id.toString()))
            }
            transaction.commit()
        }
        Log.i(TAG, "Moved ${inTheWay.size} items out of the row of the strip")
    }

    private fun readItems(database: ModelDbController): List<Item> {
        val columns = arrayOf(
            Favorites._ID,
            Favorites.SCREEN,
            Favorites.CELLX,
            Favorites.CELLY,
            Favorites.SPANX,
            Favorites.SPANY,
        )
        val onHomeScreen = "${Favorites.CONTAINER} = ${Favorites.CONTAINER_DESKTOP}"
        return database.query(Favorites.TABLE_NAME, columns, onHomeScreen, null, null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val cells = CellAndSpan(
                        HomeSteps.read(cursor, 2),
                        HomeSteps.read(cursor, 3),
                        HomeSteps.read(cursor, 4),
                        HomeSteps.read(cursor, 5),
                    )
                    if (cells.cellX >= 0 && cells.cellY >= 0) add(Item(cursor.getInt(0), cursor.getInt(1), cells))
                }
            }
        }
    }
}
