package app.lawnchair.icons

import org.xmlpull.v1.XmlPullParser

/**
 * How an icon pack wants icons to be drawn for apps that it has no icon for.
 *
 * @param backs names of the background images. Each app gets one of them.
 * @param mask name of the image whose opaque parts are cut out of the app's icon.
 * @param upon name of the image drawn on top of the app's icon.
 * @param scale size of the app's icon, relative to the background.
 */
data class IconPackFallback(
    val backs: List<String>,
    val mask: String?,
    val upon: String?,
    val scale: Float,
)

/** Collects the `iconback`, `iconmask`, `iconupon` and `scale` tags of an icon pack's appfilter. */
class IconPackFallbackParser {

    private val backs = mutableListOf<String>()
    private var mask: String? = null
    private var upon: String? = null
    private var scale = 1f

    /** Reads the current start tag of [parser], and ignores tags that aren't about fallback icons. */
    fun parseTag(parser: XmlPullParser) {
        when (parser.name) {
            "iconback" -> backs += parser.imageNames()
            "iconmask" -> mask = parser.imageNames().firstOrNull() ?: mask
            "iconupon" -> upon = parser.imageNames().firstOrNull() ?: upon
            "scale" -> {
                val factor = parser.getAttributeValue(null, "factor")?.toFloatOrNull()
                if (factor != null && factor > 0f && factor.isFinite()) {
                    scale = factor.coerceAtMost(MAX_SCALE)
                }
            }
        }
    }

    /** Returns null if the pack has no images to draw, in which case icons must be left alone. */
    fun build(): IconPackFallback? {
        if (backs.isEmpty() && mask == null && upon == null) return null
        return IconPackFallback(backs.toList(), mask, upon, scale)
    }

    /** The images are in attributes called `img`, or `img1`, `img2` and so on. */
    private fun XmlPullParser.imageNames() = (0 until attributeCount)
        .filter { getAttributeName(it).startsWith("img") }
        .mapNotNull { getAttributeValue(it)?.trim()?.ifEmpty { null } }

    private companion object {
        const val MAX_SCALE = 2f
    }
}
