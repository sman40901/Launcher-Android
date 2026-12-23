package app.lawnchair.workspace

import android.graphics.Camera
import android.graphics.Canvas
import android.graphics.Matrix
import android.view.View
import kotlin.math.abs

/**
 * Draws home screen pages with the selected [WorkspaceScrollEffect].
 *
 * The effect is applied to the canvas instead of the page's view properties. It depends only on the
 * current scroll position, so there is nothing to reset, and it can't conflict with the
 * translation, scale and alpha animations that launcher states run on the same pages.
 */
class WorkspaceScrollEffectRenderer {

    var effect = WorkspaceScrollEffect.NONE

    private val camera = Camera()
    private val matrix = Matrix()

    /**
     * Transforms [canvas] for drawing [page]. The caller must save the canvas before this call and
     * restore it to that save count afterwards.
     *
     * @param progress distance of the page from its resting position, in pages. Positive when the
     * page is to the left of the center of the screen, in both LTR and RTL layouts.
     * @param offset the same distance, in pixels.
     */
    fun apply(
        canvas: Canvas,
        page: View,
        progress: Float,
        offset: Int,
        pageSpacing: Int,
        isRtl: Boolean,
    ) {
        // Pages at rest, and pages that are completely off-screen, are drawn normally.
        if (progress == 0f || abs(progress) >= 1f) return

        when (effect) {
            WorkspaceScrollEffect.NONE -> {}
            WorkspaceScrollEffect.SOFT_FADE -> {
                scale(canvas, page, lerp(1f, SOFT_FADE_MIN_SCALE, abs(progress)))
                fade(canvas, page, lerp(1f, SOFT_FADE_MIN_ALPHA, abs(progress)))
            }
            WorkspaceScrollEffect.BOX_TURN -> turnBox(canvas, page, progress, pageSpacing)
            WorkspaceScrollEffect.SLIDE_OVER -> {
                // Later pages wait in place below the earlier ones, which slide away normally.
                val isBelow = if (isRtl) progress > 0 else progress < 0
                if (isBelow) {
                    canvas.translate(offset.toFloat(), 0f)
                    scale(canvas, page, lerp(1f, SLIDE_OVER_MIN_SCALE, abs(progress)))
                    fade(canvas, page, 1f - abs(progress))
                }
            }
        }
    }

    private fun scale(canvas: Canvas, page: View, scale: Float) {
        canvas.scale(scale, scale, page.left + page.width / 2f, page.top + page.height / 2f)
    }

    private fun fade(canvas: Canvas, page: View, alpha: Float) {
        canvas.saveLayerAlpha(
            page.left.toFloat(),
            page.top.toFloat(),
            page.right.toFloat(),
            page.bottom.toFloat(),
            (alpha * 255).toInt(),
        )
    }

    /** Rotates the page around the edge that it shares with the page next to it. */
    private fun turnBox(canvas: Canvas, page: View, progress: Float, pageSpacing: Int) {
        val pivotX = if (progress > 0) {
            page.right + pageSpacing / 2f
        } else {
            page.left - pageSpacing / 2f
        }
        val pivotY = page.top + page.height / 2f

        camera.save()
        camera.setLocation(0f, 0f, -BOX_TURN_CAMERA_DISTANCE * page.width / CAMERA_UNIT_PX)
        camera.rotateY(-90f * progress)
        camera.getMatrix(matrix)
        camera.restore()
        matrix.preTranslate(-pivotX, -pivotY)
        matrix.postTranslate(pivotX, pivotY)
        canvas.concat(matrix)
    }

    private fun lerp(start: Float, end: Float, fraction: Float) = start + (end - start) * fraction

    private companion object {
        const val SOFT_FADE_MIN_SCALE = 0.85f
        const val SOFT_FADE_MIN_ALPHA = 0.4f
        const val SLIDE_OVER_MIN_SCALE = 0.75f

        /** Distance of the camera from the page, in page widths. */
        const val BOX_TURN_CAMERA_DISTANCE = 3f

        /** [Camera.setLocation] takes units of 72 pixels. */
        const val CAMERA_UNIT_PX = 72f
    }
}
