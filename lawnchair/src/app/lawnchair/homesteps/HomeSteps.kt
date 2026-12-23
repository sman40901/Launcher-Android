package app.lawnchair.homesteps

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.os.UserManager
import com.android.launcher3.LauncherFiles
import kotlin.math.roundToInt

/**
 * The unit that home screen pages count in.
 *
 * With half-step placement a page has two steps for every cell, across and down, and an ordinary
 * icon takes two by two of them. Without it a step is a cell. While the app runs:
 * - the size of every item is in steps, also in the dock and in folders,
 * - the position of an item on a home screen page is in steps,
 * - the dock and folders themselves are laid out in cells.
 *
 * Storage always counts in cells, where a half is stored as such (1.5). Versions of the app that do
 * not know about steps read that as 1 and can still show every item, because rounding all positions
 * and sizes down never makes two items overlap.
 */
object HomeSteps {

    const val KEY_HALF_STEPS = "pref_halfStepPlacement"

    private const val NOT_READ = 0

    private lateinit var app: Context

    @Volatile
    private var storedAnswer = NOT_READ

    private val stepsPerCell: Int
        get() = if (storedAnswer != NOT_READ) storedAnswer else readAnswer()

    /** The answer is read once, before anything is loaded. A change needs a restart of the app. */
    @JvmStatic
    fun start(context: Context) {
        app = context
        readAnswer()
    }

    /**
     * After a reboot the app can run before the phone is unlocked for the first time. Settings and
     * home screen are not readable then, so the answer has to wait. Taking it as "off" for good
     * would move everything to whole cells after the unlock.
     */
    private fun readAnswer(): Int {
        if (app.getSystemService(UserManager::class.java)?.isUserUnlocked == false) return 1
        val prefs = app.getSharedPreferences(LauncherFiles.SHARED_PREFERENCES_KEY, Context.MODE_PRIVATE)
        return (if (prefs.getBoolean(KEY_HALF_STEPS, false)) 2 else 1).also { storedAnswer = it }
    }

    @JvmStatic
    fun perCell(): Int = stepsPerCell

    @JvmStatic
    fun fromCells(cells: Int): Int = cells * stepsPerCell

    /** The whole cells in a size. Sizes are never smaller than one cell. */
    @JvmStatic
    fun wholeCells(steps: Int): Int = if (stepsPerCell == 1) steps else maxOf(1, steps / stepsPerCell)

    /** Reads a stored position or size as steps. Negative values mean "none" and stay as they are. */
    @JvmStatic
    fun read(cursor: Cursor, column: Int): Int =
        if (stepsPerCell == 1) cursor.getInt(column) else fromStored(cursor.getDouble(column))

    @JvmStatic
    fun read(values: ContentValues, key: String): Int =
        if (stepsPerCell == 1) values.getAsInteger(key) else fromStored(values.getAsDouble(key))

    @JvmStatic
    fun write(values: ContentValues, key: String, steps: Int) {
        if (steps < 0 || steps % stepsPerCell == 0) {
            values.put(key, if (steps < 0) steps else steps / stepsPerCell)
        } else {
            values.put(key, steps.toDouble() / stepsPerCell)
        }
    }

    private fun fromStored(cells: Double): Int =
        if (cells < 0) cells.toInt() else (cells * stepsPerCell).roundToInt()
}
