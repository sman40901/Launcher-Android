package app.lawnchair.animation

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.annotation.MainThread
import com.android.launcher3.Utilities
import kotlin.math.roundToInt

/**
 * Applies the [AnimationSpeed] to all animations in the process of the launcher.
 *
 * Android gives every process the animation scale from the system settings. This multiplies that
 * scale, so animations that the user or the battery saver turned off for the system stay off.
 * Nothing is changed while the speed is normal.
 */
class AnimationSpeedController private constructor(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())

    @Volatile
    private var systemScale = readSystemScale()

    private var isChanged = false
    private var isSettingScale = false

    // Android only keeps weak references to these listeners.
    private val scaleListener: Any? = if (Utilities.ATLEAST_T) {
        ValueAnimator.DurationScaleChangeListener(::onScaleChanged).also {
            ValueAnimator.registerDurationScaleChangeListener(it)
        }
    } else {
        null
    }

    init {
        if (scaleListener == null) {
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                object : ContentObserver(handler) {
                    override fun onChange(selfChange: Boolean) = refresh()
                },
            )
        }
    }

    @MainThread
    fun setSpeed(speed: AnimationSpeed) {
        durationScale = speed.durationScale
        apply()
    }

    /** Applies the speed again, in case Android replaced the scale of this process. */
    @MainThread
    fun refresh() {
        if (scaleListener == null) {
            systemScale = readSystemScale()
        }
        apply()
    }

    private fun onScaleChanged(scale: Float) {
        if (isSettingScale && Looper.getMainLooper().isCurrentThread) return
        systemScale = scale
        // Other listeners still have to be told about the scale of the system first.
        handler.post(::apply)
    }

    private fun apply() {
        if (durationScale == 1f && !isChanged) return
        isChanged = durationScale != 1f
        isSettingScale = true
        setAnimatorScale(systemScale * durationScale)
        isSettingScale = false
    }

    /** This method isn't in the SDK, but Android allows all apps to call it. */
    @SuppressLint("DiscouragedPrivateApi", "SoonBlockedPrivateApi")
    private fun setAnimatorScale(scale: Float) {
        try {
            ValueAnimator::class.java
                .getDeclaredMethod("setDurationScale", Float::class.javaPrimitiveType)
                .invoke(null, scale)
        } catch (e: ReflectiveOperationException) {
            Log.w(TAG, "Can't change the animation speed", e)
        }
    }

    private fun readSystemScale() = if (Utilities.ATLEAST_T) {
        ValueAnimator.getDurationScale()
    } else {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    companion object {
        private const val TAG = "AnimationSpeed"

        @Volatile
        private var durationScale = 1f

        @SuppressLint("StaticFieldLeak") // It's the application context.
        private var instance: AnimationSpeedController? = null

        @MainThread
        fun getInstance(context: Context) = instance ?: AnimationSpeedController(context.applicationContext).also { instance = it }

        /** Scales the duration of a scroll, which Android doesn't treat as an animation. */
        @JvmStatic
        fun scaleScrollDuration(duration: Int): Int = when {
            durationScale == 1f || duration <= 0 -> duration

            // Scrolls without a duration get a default one.
            else -> (duration * durationScale).roundToInt().coerceAtLeast(1)
        }
    }
}
