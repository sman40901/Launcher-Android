package app.lawnchair.homesteps

import android.content.ContentValues
import android.content.Context
import android.util.Log
import androidx.annotation.WorkerThread
import app.lawnchair.preferences2.PreferenceManager2
import com.android.launcher3.InvariantDeviceProfile
import com.android.launcher3.LauncherSettings.Favorites
import com.android.launcher3.model.ModelDbController
import com.android.launcher3.util.GridOccupancy
import com.patrykmichalik.opto.core.firstBlocking
import kotlin.math.floor

/**
 * Moves stored items from half cells to whole ones where halves can not be used.
 *
 * An item goes to the whole cell above and to the left of it, and a size loses its half. Items that
 * did not overlap before do not overlap after that, so there is always room for all of them.
 */
object StoredHalves {

    private const val TAG = "StoredHalves"

    private val CELL_COLUMNS = arrayOf(Favorites.CELLX, Favorites.CELLY, Favorites.SPANX, Favorites.SPANY)

    private class Item(val id: Int, val container: Int, val screen: Int, val cells: List<Double>) {
        val hasHalves = cells.any { it != floor(it) }
    }

    /** Has to run before the items are loaded. */
    @WorkerThread
    @JvmStatic
    fun prepare(context: Context, database: ModelDbController) {
        val items = readItems(database)
        if (items.none { it.hasHalves }) return
        if (HomeSteps.perCell() == 1) {
            moveToWholeCells(database, items.filter { it.hasHalves })
            return
        }

        // A version without half steps may have put items where it did not see the halves
        if (PreferenceManager2.getInstance(context).allowWidgetOverlap.firstBlocking()) return
        val profile = InvariantDeviceProfile.INSTANCE.get(context)
        items.filter { it.container == Favorites.CONTAINER_DESKTOP }
            .groupBy { it.screen }
            .values
            .filterNot { fitTogether(it, profile.numColumns, profile.numRows) }
            .forEach { page -> moveToWholeCells(database, page.filter { it.hasHalves }) }
    }

    private fun fitTogether(items: List<Item>, columns: Int, rows: Int): Boolean {
        val page = GridOccupancy(HomeSteps.fromCells(columns), HomeSteps.fromCells(rows))
        return items.all { item ->
            val (x, y, spanX, spanY) = item.cells.map { (it * HomeSteps.perCell()).toInt() }
            page.isRegionVacant(x, y, spanX, spanY).also { page.markCells(x, y, spanX, spanY, true) }
        }
    }

    private fun moveToWholeCells(database: ModelDbController, items: List<Item>) {
        if (items.isEmpty()) return
        database.newTransaction().use { transaction ->
            items.forEach { item ->
                val values = ContentValues()
                CELL_COLUMNS.forEachIndexed { index, column -> values.put(column, floor(item.cells[index]).toInt()) }
                database.update(Favorites.TABLE_NAME, values, "${Favorites._ID} = ?", arrayOf(item.id.toString()))
            }
            transaction.commit()
        }
        Log.i(TAG, "Moved to whole cells: ${items.joinToString { "${it.id} from ${it.cells}" }}")
    }

    private fun readItems(database: ModelDbController): List<Item> {
        val columns = arrayOf(Favorites._ID, Favorites.CONTAINER, Favorites.SCREEN, *CELL_COLUMNS)
        return database.query(Favorites.TABLE_NAME, columns, null, null, null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val cells = List(CELL_COLUMNS.size) { cursor.getDouble(it + 3) }
                    add(Item(cursor.getInt(0), cursor.getInt(1), cursor.getInt(2), cells))
                }
            }
        }
    }
}
