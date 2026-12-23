package app.lawnchair.homestrip

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.view.updateLayoutParams
import app.lawnchair.font.FontManager
import app.lawnchair.preferences2.PreferenceManager2
import app.lawnchair.theme.labels.LabelColors
import com.android.launcher3.R
import com.android.launcher3.util.Themes
import com.patrykmichalik.opto.core.firstBlocking
import java.text.NumberFormat

/** The strip itself: the date, and below it the battery level and the music that is playing. */
@SuppressLint("ViewConstructor")
class HomeStripView(context: Context) : LinearLayout(context) {

    private val prefs = PreferenceManager2.getInstance(context)
    private val textColor = LabelColors.onHomeScreen(context)
        ?: Themes.getAttrColor(context, R.attr.workspaceTextColor)

    private val dateLabel = createLabel()
    private val batteryLabel = createLabel()
    private val musicLabel = createLabel()
    private val details = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        isBaselineAligned = false
    }

    private val date = HomeStripDate(context) { dateLabel.text = it }
        .takeIf { prefs.homeStripDate.firstBlocking() }
    private val battery = HomeStripBattery(context, ::showBattery)
        .takeIf { prefs.homeStripBattery.firstBlocking() }
    private val music = HomeStripMusic(context, ::showTrack)
        .takeIf { prefs.homeStripMusic.firstBlocking() }

    private val touchPadding = resources.getDimensionPixelSize(R.dimen.home_strip_touch_padding)
    private var textScale = 0f

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_VERTICAL or Gravity.START
        // The grid of the home screen always goes from left to right, the text doesn't
        layoutDirection = resources.configuration.layoutDirection
        val sidePadding = resources.getDimensionPixelSize(R.dimen.home_strip_side_padding)
        setPadding(sidePadding, 0, sidePadding, 0)

        addView(dateLabel, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        details.addView(batteryLabel, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        details.addView(musicLabel, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        addView(details, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        // Also shown in previews, which don't start the date
        dateLabel.text = date?.today()
        dateLabel.visibility = if (date != null) VISIBLE else GONE
        dateLabel.setOnClickListener { HomeStripActions.openCalendar(context) }
        // Space that belongs to the labels, so that they are easy to tap
        dateLabel.setPadding(0, touchPadding, 0, 0)
        listOf(batteryLabel, musicLabel).forEach { it.setPadding(0, touchPadding / 4, 0, touchPadding) }
        showBattery(null)
        showTrack(null)
    }

    private fun createLabel() = TextView(context).apply {
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        gravity = Gravity.CENTER_VERTICAL
        setTextColor(textColor)
        setShadowLayer(
            resources.getDimension(R.dimen.home_strip_shadow_radius),
            0f,
            0f,
            Themes.getAttrColor(context, R.attr.workspaceShadowColor),
        )
        FontManager.INSTANCE.get(context).setCustomFont(this, R.id.font_base_icon)
        setOnLongClickListener {
            HomeStripActions.openSettings(context)
            true
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        date?.start()
        battery?.start()
        music?.start()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        date?.stop()
        battery?.stop()
        music?.stop()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE && isAttachedToWindow) {
            date?.let { dateLabel.text = it.today() }
            // Notification access may have been allowed in the meantime
            music?.start()
        }
    }

    private fun showBattery(level: HomeStripBattery.Level?) {
        batteryLabel.visibility = if (level != null) VISIBLE else GONE
        if (level != null) {
            val percent = NumberFormat.getPercentInstance().format(level.percent / 100.0)
            batteryLabel.text = percent
            batteryLabel.contentDescription = resources.getString(
                if (level.isCharging) R.string.home_strip_charging_label else R.string.home_strip_low_battery_label,
                percent,
            )
            batteryLabel.setStartIcon(
                if (level.isCharging) R.drawable.ic_home_strip_charging else R.drawable.ic_home_strip_low_battery,
            )
        }
        updateDetails()
    }

    private fun showTrack(track: HomeStripMusic.Track?) {
        musicLabel.visibility = if (track != null) VISIBLE else GONE
        if (track != null) {
            musicLabel.text = track.title
            musicLabel.contentDescription = resources.getString(R.string.home_strip_music_label, track.title)
            musicLabel.setStartIcon(R.drawable.ic_home_strip_music)
            musicLabel.setOnClickListener { HomeStripActions.openPlayer(context, track.player) }
        }
        updateDetails()
    }

    private fun updateDetails() {
        details.visibility =
            if (batteryLabel.visibility == VISIBLE || musicLabel.visibility == VISIBLE) VISIBLE else GONE
        val gap = if (batteryLabel.visibility == VISIBLE) {
            resources.getDimensionPixelSize(R.dimen.home_strip_item_gap)
        } else {
            0
        }
        musicLabel.updateLayoutParams<LayoutParams> { marginStart = gap }
    }

    private fun TextView.setStartIcon(@DrawableRes icon: Int) {
        val drawable = context.getDrawable(icon)?.mutate() ?: return
        val size = textSize.toInt()
        drawable.setBounds(0, 0, size, size)
        drawable.setTintList(ColorStateList.valueOf(textColor))
        compoundDrawablePadding = size / 4
        setCompoundDrawablesRelative(drawable, null, null, null)
    }

    /** Makes the text smaller if both lines don't fit, for example with a very large system font. */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val dateSize = resources.getDimension(R.dimen.home_strip_date_text_size)
        val detailSize = resources.getDimension(R.dimen.home_strip_detail_text_size)
        val needed = (dateSize + detailSize) * LINE_HEIGHT
        val available = (View.MeasureSpec.getSize(heightMeasureSpec) - touchPadding * 9 / 4).coerceAtLeast(0)
        val fits = View.MeasureSpec.getMode(heightMeasureSpec) == View.MeasureSpec.UNSPECIFIED || needed <= available
        val scale = if (fits) 1f else available / needed
        if (scale != textScale && scale > 0) {
            textScale = scale
            dateLabel.setTextSize(TypedValue.COMPLEX_UNIT_PX, dateSize * scale)
            listOf(batteryLabel, musicLabel).forEach { label ->
                label.setTextSize(TypedValue.COMPLEX_UNIT_PX, detailSize * scale)
                val icon = label.compoundDrawablesRelative[0]
                if (icon != null) {
                    val size = label.textSize.toInt()
                    icon.setBounds(0, 0, size, size)
                    label.setCompoundDrawablesRelative(icon, null, null, null)
                }
            }
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private companion object {
        const val LINE_HEIGHT = 1.4f
    }
}
