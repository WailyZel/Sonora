package com.example.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Looper
import android.widget.FrameLayout
import android.widget.TextView
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSessionService
import com.example.R
import com.example.SonoraAppContainer
import com.example.data.local.SonoraDatabase
import com.example.data.local.TrackEntity
import com.example.playback.SonoraPlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config

@UnstableApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SonoraWidgetsTest {

    private val context: Application = RuntimeEnvironment.getApplication()
    private val repository get() = SonoraAppContainer.get(context).musicRepository
    private val scope = CoroutineScope(Dispatchers.Default)
    private lateinit var service: ServiceController<SonoraPlaybackService>

    @Before
    fun setUp() {
        val dao = SonoraDatabase.getInstance(context).musicDao()
        runBlocking {
            repository.allTracks.first().forEach { dao.deleteTrackById(it.id) }
            // Newest first in the library, so the order there is A, B, C.
            listOf("A", "B", "C").forEachIndexed { i, name ->
                dao.insertTrack(
                    TrackEntity(
                        uriString = uri(name),
                        title = name,
                        artist = "Sonora",
                        album = "",
                        durationMs = 1000,
                        addedAt = 100L - i
                    )
                )
            }
        }
        SonoraWidgets.live = null
        context.getSharedPreferences("sonora_widget", 0).edit().clear().commit()
        service = Robolectric.buildService(SonoraPlaybackService::class.java).create()
        shadowOf(context).setComponentNameAndServiceForBindService(
            ComponentName(context, SonoraPlaybackService::class.java),
            service.get().onBind(Intent(MediaSessionService.SERVICE_INTERFACE))
        )
    }

    @After
    fun tearDown() {
        scope.cancel()
        service.destroy()
    }

    @Test
    fun `play button with an empty queue starts the library from the last track`() {
        context.getSharedPreferences("sonora_widget", 0).edit().putString("last_track_uri", uri("B")).commit()
        press(WidgetAction.TOGGLE_PLAY)
        waitUntil("B starts") { player()?.currentMediaItem?.mediaId == uri("B") }
        assertEquals(3, player()!!.mediaItemCount)
        assertTrue(player()!!.playWhenReady)
    }

    @Test
    fun `previous button with an empty queue wraps to the end`() {
        press(WidgetAction.PREVIOUS)
        waitUntil("C starts") { player()?.currentMediaItem?.mediaId == uri("C") }
    }

    @Test
    fun `heart button saves the shown track`() {
        press(WidgetAction.TOGGLE_FAVORITE)
        waitUntil("A is a favourite") { runBlocking { repository.favoriteTracks.first() }.map { it.title } == listOf("A") }
    }

    @Test
    fun `placed widget shows the track`() {
        val manager = AppWidgetManager.getInstance(context)
        val id = shadowOf(manager).createWidget(PlayerWidgetProvider::class.java, R.layout.widget_large)
        waitUntil("title is shown") {
            shadowOf(manager).getViewFor(id).findViewById<TextView>(R.id.widget_title)?.text?.toString() == "A"
        }
    }

    @Test
    fun `every layout can be drawn with and without a track`() {
        val track = runBlocking { repository.findTrack(uri("A")) }
        for (layout in listOf(R.layout.widget_square, R.layout.widget_wide, R.layout.widget_large)) {
            for ((shown, title) in listOf(track to "A", null to "Sonora")) {
                val views = runBlocking { SonoraWidgets.build(context, layout, shown, null) }
                val root = views.apply(context, FrameLayout(context))
                assertEquals(title, root.findViewById<TextView>(R.id.widget_title).text.toString())
            }
        }
    }

    private fun press(action: WidgetAction) {
        scope.launch { performWidgetAction(context, action) }
    }

    private fun player() = service.get().sessions.firstOrNull()?.player

    private fun uri(name: String) = "file:///music/$name.mp3"

    private fun waitUntil(what: String, condition: () -> Boolean) {
        repeat(200) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(25)
        }
        throw AssertionError("Timed out: $what")
    }
}
