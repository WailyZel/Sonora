package com.example

import android.content.Context
import com.example.audio.DspAudioEffectsManager
import com.example.data.local.EqPreferencesStore
import com.example.data.local.SonoraDatabase
import com.example.data.lyrics.LyricsRepository
import com.example.data.online.JamendoApi
import com.example.data.repository.MusicRepository

class SonoraAppContainer private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val database = SonoraDatabase.getInstance(appContext)
    private val eqPreferencesStore = EqPreferencesStore(appContext)

    val musicRepository = MusicRepository(
        context = appContext,
        musicDao = database.musicDao(),
        eqPreferencesStore = eqPreferencesStore
    )

    val dspAudioEffectsManager = DspAudioEffectsManager()

    val lyricsRepository = LyricsRepository(appContext)

    val jamendoApi = JamendoApi(BuildConfig.JAMENDO_CLIENT_ID)

    companion object {
        @Volatile
        private var INSTANCE: SonoraAppContainer? = null

        fun get(context: Context): SonoraAppContainer {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SonoraAppContainer(context).also { INSTANCE = it }
            }
        }
    }
}
