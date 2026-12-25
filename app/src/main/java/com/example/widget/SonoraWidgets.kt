package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import com.example.MainActivity
import com.example.R
import com.example.SonoraAppContainer
import com.example.audio.DotCoverArt
import com.example.data.local.TrackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Draws every Sonora widget on the home screen. */
object SonoraWidgets {

    /** State of the player while its service is running. */
    data class Live(val mediaId: String?, val isPlaying: Boolean, val positionMs: Long, val durationMs: Long)

    @Volatile
    var live: Live? = null

    private const val PREFS = "sonora_widget"
    private const val KEY_LAST_TRACK = "last_track_uri"
    private const val COVER_PX = 220
    private const val DOT_GRID = 30

    private val refreshLock = Mutex()
    private var cachedArt: Pair<String, Art>? = null

    private class Art(val cover: Bitmap, val dots: Bitmap)

    fun refreshInBackground(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch { refresh(appContext) }
    }

    suspend fun refresh(context: Context) = withContext(Dispatchers.Default) {
        refreshLock.withLock {
            val state = live
            if (state?.mediaId != null) rememberTrack(context, state.mediaId)

            val manager = AppWidgetManager.getInstance(context) ?: return@withLock
            val ids = listOf(PlayerWidgetProvider::class.java, SquareWidgetProvider::class.java)
                .flatMap { manager.getAppWidgetIds(ComponentName(context, it)).toList() }
            if (ids.isEmpty()) return@withLock

            val track = currentTrack(context)
            for (id in ids) {
                manager.updateAppWidget(id, viewsFor(context, track, state, manager.getAppWidgetOptions(id)))
            }
        }
    }

    /** The playing track, or the one that would start if the user pressed play. */
    suspend fun currentTrack(context: Context): TrackEntity? {
        val repository = SonoraAppContainer.get(context).musicRepository
        val uri = live?.mediaId ?: prefs(context).getString(KEY_LAST_TRACK, null)
        return uri?.let { repository.findTrack(it) } ?: repository.allTracks.first().firstOrNull()
    }

    private fun rememberTrack(context: Context, mediaId: String) {
        val prefs = prefs(context)
        if (prefs.getString(KEY_LAST_TRACK, null) != mediaId) {
            prefs.edit().putString(KEY_LAST_TRACK, mediaId).apply()
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private suspend fun viewsFor(
        context: Context,
        track: TrackEntity?,
        state: Live?,
        options: Bundle
    ): RemoteViews {
        val square = build(context, R.layout.widget_square, track, state)
        val wide = build(context, R.layout.widget_wide, track, state)
        // Two cells in one row: only the title and the play button fit.
        val mini = build(context, R.layout.widget_wide, track, state).apply {
            setViewVisibility(R.id.widget_cover, View.GONE)
            setViewVisibility(R.id.widget_next, View.GONE)
        }
        val large = build(context, R.layout.widget_large, track, state)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return RemoteViews(
                mapOf(
                    SizeF(110f, 50f) to mini,
                    SizeF(110f, 110f) to square,
                    SizeF(230f, 50f) to wide,
                    SizeF(230f, 155f) to large
                )
            )
        }
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 150)
        return when {
            width >= 230 && height >= 155 -> large
            width >= 230 -> wide
            height >= 110 -> square
            else -> mini
        }
    }

    suspend fun build(context: Context, @LayoutRes layout: Int, track: TrackEntity?, state: Live?): RemoteViews {
        val views = RemoteViews(context.packageName, layout)
        val isPlaying = state?.isPlaying == true
        val art = artFor(context, track)

        views.setTextViewText(R.id.widget_title, track?.title ?: context.getString(R.string.widget_empty_title))
        views.setTextViewText(R.id.widget_artist, track?.artist ?: context.getString(R.string.widget_empty_text))
        views.setOnClickPendingIntent(android.R.id.background, openApp(context))

        views.setImageViewResource(
            R.id.widget_play_pause,
            if (isPlaying) R.drawable.ic_dot_pause else R.drawable.ic_dot_play
        )
        views.setContentDescription(
            R.id.widget_play_pause,
            context.getString(if (isPlaying) R.string.widget_pause else R.string.widget_play)
        )
        views.setOnClickPendingIntent(
            R.id.widget_play_pause,
            // Without music there is nothing to play, so the button leads to the app.
            if (track == null) openApp(context) else action(context, WidgetAction.TOGGLE_PLAY)
        )

        if (layout == R.layout.widget_square) {
            views.setImageViewBitmap(R.id.widget_dots, art.dots)
            return views
        }

        views.setImageViewBitmap(R.id.widget_cover, art.cover)
        views.setOnClickPendingIntent(R.id.widget_next, action(context, WidgetAction.NEXT))

        if (layout == R.layout.widget_large) {
            val isFavorite = track?.isFavorite == true
            val durationMs = state?.durationMs?.takeIf { it > 0L } ?: track?.durationMs ?: 0L
            views.setImageViewBitmap(
                R.id.widget_waveform,
                WidgetArt.waveform(
                    track?.waveformAmplitudes().orEmpty(),
                    WidgetArt.playheadColumn(state?.positionMs ?: 0L, durationMs)
                )
            )
            views.setImageViewResource(
                R.id.widget_favorite,
                if (isFavorite) R.drawable.ic_dot_heart_filled else R.drawable.ic_dot_heart
            )
            views.setContentDescription(
                R.id.widget_favorite,
                context.getString(if (isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite)
            )
            views.setViewVisibility(R.id.widget_favorite, if (track == null) View.INVISIBLE else View.VISIBLE)
            views.setOnClickPendingIntent(R.id.widget_favorite, action(context, WidgetAction.TOGGLE_FAVORITE))
            views.setOnClickPendingIntent(R.id.widget_previous, action(context, WidgetAction.PREVIOUS))
        }
        return views
    }

    private suspend fun artFor(context: Context, track: TrackEntity?): Art {
        val title = track?.title.orEmpty()
        val artist = track?.artist.orEmpty()
        val key = listOf(title, artist, track?.artworkFilePath, track?.artworkResName).joinToString("|")
        cachedArt?.let { (cachedKey, art) -> if (cachedKey == key) return art }

        val cover = track?.let { DotCoverArt.loadSquareCover(context, it, COVER_PX) }
            ?: DotCoverArt.renderCover(title, artist, COVER_PX)
        val levels = track?.let { DotCoverArt.sampleArtwork(context, it, DOT_GRID) }
            ?: DotCoverArt.pattern(title, artist, DOT_GRID)
        return Art(WidgetArt.roundCorners(cover), WidgetArt.dotMatrix(levels, DOT_GRID))
            .also { cachedArt = key to it }
    }

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun action(context: Context, action: WidgetAction): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, PlayerWidgetProvider::class.java)
            .setAction(action.intentAction)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
