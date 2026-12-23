package app.lawnchair.homesteps

import android.content.Context
import app.lawnchair.preferences.PreferenceManager
import app.lawnchair.util.restartLauncher
import com.android.launcher3.util.Executors.MAIN_EXECUTOR
import com.android.launcher3.util.Executors.MODEL_EXECUTOR

/**
 * Saves the setting and restarts the app, which reads it only at the start.
 *
 * Changes to the home screen that are still waiting to be stored are stored first.
 */
fun setHalfStepPlacement(context: Context, enabled: Boolean) {
    MODEL_EXECUTOR.execute {
        PreferenceManager.getInstance(context).sp.edit()
            .putBoolean(HomeSteps.KEY_HALF_STEPS, enabled)
            .commit()
        MAIN_EXECUTOR.execute { restartLauncher(context) }
    }
}
