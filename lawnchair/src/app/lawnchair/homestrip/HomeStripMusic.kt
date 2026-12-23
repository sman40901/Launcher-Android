package app.lawnchair.homestrip

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import com.android.launcher3.notification.NotificationListener

/**
 * Reports what is playing at the moment.
 *
 * Android only tells this to apps with notification access. Without it nothing is reported.
 */
class HomeStripMusic(private val context: Context, private val onChange: (Track?) -> Unit) {

    class Track(val title: String, val player: MediaController)

    private val sessionManager = context.getSystemService(MediaSessionManager::class.java)!!
    private val listener = ComponentName(context, NotificationListener::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var players = emptyList<MediaController>()
    private var isStarted = false

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { watch(it.orEmpty()) }

    private val playerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = report()
        override fun onMetadataChanged(metadata: MediaMetadata?) = report()
        override fun onSessionDestroyed() = report()
    }

    /** Can be called again, for example after the user has allowed notification access. */
    fun start() {
        if (isStarted) return
        try {
            sessionManager.addOnActiveSessionsChangedListener(sessionsListener, listener, handler)
            isStarted = true
            watch(sessionManager.getActiveSessions(listener))
        } catch (_: SecurityException) {
            stop()
        }
    }

    fun stop() {
        sessionManager.removeOnActiveSessionsChangedListener(sessionsListener)
        isStarted = false
        watch(emptyList())
    }

    private fun watch(newPlayers: List<MediaController>) {
        players.forEach { it.unregisterCallback(playerCallback) }
        players = newPlayers
        players.forEach { it.registerCallback(playerCallback, handler) }
        report()
    }

    private fun report() = onChange(players.firstNotNullOfOrNull { it.currentTrack() })

    private fun MediaController.currentTrack(): Track? {
        if (playbackState?.state != PlaybackState.STATE_PLAYING) return null
        val info = metadata ?: return null
        val title = info.getText(MediaMetadata.METADATA_KEY_TITLE)
            ?: info.getText(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        return title?.toString()?.takeIf { it.isNotBlank() }?.let { Track(it, this) }
    }
}
