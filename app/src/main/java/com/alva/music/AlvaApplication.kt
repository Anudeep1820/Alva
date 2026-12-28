package com.alva.music

import android.app.Application
import com.alva.music.data.library.LibraryStore
import com.alva.music.data.lyrics.LyricsClient
import com.alva.music.data.settings.AlvaSettingsStore
import com.alva.music.data.youtube.YouTubeMusicClient
import com.alva.music.playback.AudioEnhancerController
import com.alva.music.playback.AudioPlayerController

class AlvaApplication : Application() {

    lateinit var libraryStore: LibraryStore
        private set

    lateinit var settingsStore: AlvaSettingsStore
        private set

    lateinit var audioEnhancer: AudioEnhancerController
        private set

    lateinit var youtubeClient: YouTubeMusicClient
        private set

    lateinit var lyricsClient: LyricsClient
        private set

    lateinit var playerController: AudioPlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        libraryStore = LibraryStore(this)
        settingsStore = AlvaSettingsStore(this)
        audioEnhancer = AudioEnhancerController().apply {
            applyProfile(settingsStore.soundProfile.value)
        }
        youtubeClient = YouTubeMusicClient()
        lyricsClient = LyricsClient(youtubeClient.okHttpClient)
        playerController = AudioPlayerController(
            context = this,
            youtubeClient = youtubeClient,
            lyricsClient = lyricsClient,
            libraryStore = libraryStore
        )
    }
}
