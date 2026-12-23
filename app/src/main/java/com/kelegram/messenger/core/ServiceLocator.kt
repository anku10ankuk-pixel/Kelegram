package com.kelegram.messenger.core

import android.annotation.SuppressLint
import android.content.Context
import com.kelegram.messenger.data.local.AppDatabase
import com.kelegram.messenger.data.repository.MessengerRepository
import com.kelegram.messenger.data.settings.UserPreferences
import com.kelegram.messenger.media.MediaStorage
import com.kelegram.messenger.media.VoicePlayback
import com.kelegram.messenger.media.VoiceRecorder
import com.kelegram.messenger.p2p.P2PCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow

/** A roundel recorded by the camera screen and waiting to be sent. */
data class PendingRoundel(val chatId: Long, val path: String, val durationMs: Long)

/** Minimal manual dependency graph, initialized once from the Application. */
// Holds the application context only, so a static reference cannot leak an Activity.
@SuppressLint("StaticFieldLeak")
object ServiceLocator {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var repositoryInstance: MessengerRepository? = null
    private var preferencesInstance: UserPreferences? = null
    private var mediaStorageInstance: MediaStorage? = null
    private var p2pInstance: P2PCoordinator? = null
    private var recorderInstance: VoiceRecorder? = null
    private var playbackInstance: VoicePlayback? = null

    /** Result of the camera screen, consumed by the chat that opened it. */
    val pendingRoundel = MutableStateFlow<PendingRoundel?>(null)

    val repository: MessengerRepository
        get() = checkNotNull(repositoryInstance) { "ServiceLocator is not initialized" }

    val preferences: UserPreferences
        get() = checkNotNull(preferencesInstance) { "ServiceLocator is not initialized" }

    val mediaStorage: MediaStorage
        get() = checkNotNull(mediaStorageInstance) { "ServiceLocator is not initialized" }

    val p2p: P2PCoordinator
        get() = checkNotNull(p2pInstance) { "ServiceLocator is not initialized" }

    val voiceRecorder: VoiceRecorder
        get() = checkNotNull(recorderInstance) { "ServiceLocator is not initialized" }

    val voicePlayback: VoicePlayback
        get() = checkNotNull(playbackInstance) { "ServiceLocator is not initialized" }

    fun initialize(context: Context) {
        if (repositoryInstance != null) return
        val appContext = context.applicationContext
        val mediaStorage = MediaStorage(appContext)
        val repository = MessengerRepository(
            appContext = appContext,
            database = AppDatabase.get(appContext),
            mediaStorage = mediaStorage,
        )
        mediaStorageInstance = mediaStorage
        repositoryInstance = repository
        preferencesInstance = UserPreferences(appContext)
        p2pInstance = P2PCoordinator(appContext, repository, mediaStorage, appScope)
        recorderInstance = VoiceRecorder(appContext, appScope)
        playbackInstance = VoicePlayback(appScope)
    }
}
