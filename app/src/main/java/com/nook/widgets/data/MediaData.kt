package com.nook.widgets.data

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState

data class NowPlaying(
    val hasSession: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val packageName: String = "",
    val canSkipNext: Boolean = false,
    val canSkipPrevious: Boolean = false,
    val ratingType: Int = 0,
    val liked: Boolean? = null,
)

object MediaRepository {

    fun hasNotificationAccess(context: Context): Boolean = runCatching {
        val manager = context.getSystemService(MediaSessionManager::class.java) ?: return false
        manager.getActiveSessions(ComponentName(context, MediaNotificationListener::class.java))
        true
    }.getOrDefault(false)

    private fun controller(context: Context): MediaController? = runCatching {
        val manager = context.getSystemService(MediaSessionManager::class.java) ?: return null
        manager.getActiveSessions(ComponentName(context, MediaNotificationListener::class.java))
            .maxByOrNull { session -> if (session.playbackState?.state == PlaybackState.STATE_PLAYING) 1 else 0 }
    }.getOrNull()

    fun current(context: Context): NowPlaying {
        val controller = controller(context) ?: return NowPlaying()
        val metadata = controller.metadata
        val state = controller.playbackState
        val actions = state?.actions ?: 0L
        val rating = metadata?.getRating(MediaMetadata.METADATA_KEY_RATING)
        return NowPlaying(
            hasSession = true,
            isPlaying = state?.state == PlaybackState.STATE_PLAYING,
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).orEmpty(),
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty(),
            packageName = controller.packageName,
            canSkipNext = actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L,
            canSkipPrevious = actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L,
            ratingType = rating?.ratingStyle ?: 0,
            liked = rating?.let { it.isRated && (it.hasHeart() || it.isThumbUp()) },
        )
    }

    fun togglePlayPause(context: Context) {
        val controller = controller(context) ?: return
        if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) controller.transportControls.pause()
        else controller.transportControls.play()
    }

    fun next(context: Context) {
        controller(context)?.transportControls?.skipToNext()
    }

    fun previous(context: Context) {
        controller(context)?.transportControls?.skipToPrevious()
    }

    fun toggleLike(context: Context) {
        val controller = controller(context) ?: return
        val rating = controller.metadata?.getRating(MediaMetadata.METADATA_KEY_RATING) ?: return
        val liked = rating.isRated && (rating.hasHeart() || rating.isThumbUp())
        val replacement = when (rating.ratingStyle) {
            android.media.Rating.RATING_HEART ->
                android.media.Rating.newHeartRating(!liked)
            android.media.Rating.RATING_THUMB_UP_DOWN ->
                android.media.Rating.newThumbRating(!liked)
            else -> return
        }
        controller.transportControls.setRating(replacement)
    }

    fun openNotificationAccessSettings(context: Context) {
        val intent = android.content.Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
