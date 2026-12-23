package app.lawnchair.icons

import android.content.ComponentName
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.Drawable
import android.util.DisplayMetrics
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave

/** Draws app icons in the style that an icon pack defines with [IconPackFallback]. */
object IconPackFallbackRenderer {

    private const val ICON_SIZE_DP = 48

    /**
     * Returns [icon] drawn in the style of [iconPack], or [icon] itself if the pack has no style for
     * apps that it doesn't cover. The pack must be loaded.
     */
    fun render(
        context: Context,
        iconPack: IconPack,
        componentName: ComponentName,
        icon: Drawable,
        iconDpi: Int,
    ): Drawable {
        val fallback = iconPack.fallback ?: return icon

        fun load(name: String) = iconPack.getIcon(
            IconEntry(iconPack.packPackageName, name, IconType.Normal),
            iconDpi,
        )

        val back = pickBack(fallback.backs, componentName)?.let(::load)
        val mask = fallback.mask?.let(::load)
        val upon = fallback.upon?.let(::load)
        if (back == null && mask == null && upon == null) return icon

        val dpi = if (iconDpi > 0) iconDpi else context.resources.displayMetrics.densityDpi
        val size = ICON_SIZE_DP * dpi / DisplayMetrics.DENSITY_DEFAULT
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)

        // The mask must only cut the app's icon, so the background is added below it afterwards.
        canvas.withSave {
            scale(fallback.scale, fallback.scale, size / 2f, size / 2f)
            icon.drawInto(this, size)
        }
        mask?.let { canvas.drawLayer(it, size, PorterDuff.Mode.DST_OUT) }
        back?.let { canvas.drawLayer(it, size, PorterDuff.Mode.DST_OVER) }
        upon?.drawInto(canvas, size)

        // Marked as an icon pack icon, so that it isn't put on another background.
        return ExtendedBitmapDrawable(context.resources, bitmap, true)
    }

    /** Depends only on the app, so that its background stays the same across restarts. */
    private fun pickBack(backs: List<String>, componentName: ComponentName): String? {
        if (backs.isEmpty()) return null
        return backs[componentName.flattenToString().hashCode().mod(backs.size)]
    }

    private fun Canvas.drawLayer(drawable: Drawable, size: Int, mode: PorterDuff.Mode) {
        val paint = Paint().apply { xfermode = PorterDuffXfermode(mode) }
        val count = saveLayer(0f, 0f, size.toFloat(), size.toFloat(), paint)
        drawable.drawInto(this, size)
        restoreToCount(count)
    }

    private fun Drawable.drawInto(canvas: Canvas, size: Int) {
        val oldBounds = copyBounds()
        setBounds(0, 0, size, size)
        draw(canvas)
        bounds = oldBounds
    }
}
