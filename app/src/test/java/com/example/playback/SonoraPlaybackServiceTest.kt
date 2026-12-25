package com.example.playback

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaController
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.SonoraAppContainer
import com.example.data.local.SonoraDatabase
import com.example.data.local.TrackEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
class SonoraPlaybackServiceTest {

    private lateinit var service: ServiceController<SonoraPlaybackService>
    private lateinit var session: MediaSession
    private lateinit var controller: MediaController

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        runBlocking {
            SonoraDatabase.getInstance(context).musicDao().insertTrack(
                TrackEntity(uriString = TRACK_URI, title = "Луна", artist = "Sonora", album = "Ночь", durationMs = 1000)
            )
        }
        service = Robolectric.buildService(SonoraPlaybackService::class.java).create()
        val component = ComponentName(context, SonoraPlaybackService::class.java)
        val binder = service.get().onBind(Intent(MediaSessionService.SERVICE_INTERFACE))
        shadowOf(context).setComponentNameAndServiceForBindService(component, binder)
        val future = MediaController.Builder(context, SessionToken(context, component)).buildAsync()
        waitUntil("controller is connected") { future.isDone }
        controller = future.get()
        session = service.get().sessions.single()
        controller.setMediaItem(
            MediaItem.Builder()
                .setMediaId(TRACK_URI)
                .setUri(TRACK_URI)
                .setMediaMetadata(
                    MediaMetadata.Builder().setTitle("Луна").setArtist("Sonora").setAlbumTitle("Ночь").build()
                )
                .build()
        )
    }

    @After
    fun tearDown() {
        controller.release()
        service.destroy()
    }

    @Test
    fun `heart button saves the track and becomes filled`() {
        waitUntil("track is known") { session.player.currentMediaItem != null }
        waitUntil("heart turns filled") {
            if (button(0).icon == CommandButton.ICON_HEART_UNFILLED) press(button(0))
            button(0).icon == CommandButton.ICON_HEART_FILLED
        }
        val favorites = runBlocking {
            SonoraAppContainer.get(RuntimeEnvironment.getApplication()).musicRepository.favoriteTracks.first()
        }
        assertEquals(listOf(TRACK_URI), favorites.map { it.uriString })
    }

    @Test
    fun `shuffle button toggles the player and is remembered`() {
        waitUntil("shuffle button is there") { controller.mediaButtonPreferences.size == 2 }
        press(button(1))
        waitUntil("shuffle turns on") { button(1).icon == CommandButton.ICON_SHUFFLE_ON }
        assertTrue(session.player.shuffleModeEnabled)
        val settings = SonoraAppContainer.get(RuntimeEnvironment.getApplication()).musicRepository.dspSettings
        waitUntil("setting is saved") { runBlocking { settings.first().shuffleEnabled } }
    }

    @Test
    fun `notification has artist with album and a drawn cover`() {
        waitUntil("metadata arrives") { session.player.mediaMetadata.title != null }
        var notification: MediaNotification? = null
        val provider = SonoraNotificationProvider(service.get())
        notification = provider.createNotification(session, session.mediaButtonPreferences, actionFactory()) {
            notification = it
        }
        waitUntil("cover is loaded") { notification?.notification?.getLargeIcon() != null }
        val extras = notification!!.notification.extras
        assertEquals("Луна", extras.getCharSequence(Notification.EXTRA_TITLE).toString())
        assertEquals("Sonora · Ночь", extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        assertNotNull(notification!!.notification.smallIcon)
    }

    private fun actionFactory() = object : MediaNotification.ActionFactory {
        private val intent = PendingIntent.getActivity(service.get(), 0, Intent(), PendingIntent.FLAG_IMMUTABLE)

        override fun createMediaAction(session: MediaSession, icon: IconCompat, title: CharSequence, command: Int) =
            NotificationCompat.Action(icon, title, intent)

        override fun createCustomAction(
            session: MediaSession,
            icon: IconCompat,
            title: CharSequence,
            customAction: String,
            extras: Bundle
        ) = NotificationCompat.Action(icon, title, intent)

        override fun createCustomActionFromCustomCommandButton(session: MediaSession, button: CommandButton) =
            NotificationCompat.Action(button.iconResId, button.displayName, intent)

        override fun createMediaActionPendingIntent(session: MediaSession, command: Long): PendingIntent = intent
    }

    private fun button(index: Int): CommandButton = controller.mediaButtonPreferences[index]

    private fun press(button: CommandButton) {
        controller.sendCustomCommand(button.sessionCommand as SessionCommand, Bundle.EMPTY)
    }

    private fun waitUntil(what: String, condition: () -> Boolean) {
        repeat(200) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(25)
        }
        throw AssertionError("Timed out: $what")
    }

    private companion object {
        const val TRACK_URI = "file:///music/luna.mp3"
    }
}
