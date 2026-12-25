package com.strawbie.study.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.strawbie.study.MainActivity
import com.strawbie.study.StrawbieApplication
import com.strawbie.study.data.db.RadioTrackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RadioPlaybackState(
    val currentTrackId: String = "golden_window",
    val isPlaying: Boolean = false,
    val title: String = "Golden Window",
    val mood: String = "Warm Study",
    val bpm: Int = 72,
    val isLocalLibrary: Boolean = false,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
)

class StrawbieRadioService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                repeatMode = Player.REPEAT_MODE_OFF
                addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _state.value = _state.value.copy(
                            isPlaying = isPlaying,
                            durationMs = duration.coerceAtLeast(0L),
                        )
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            if (_state.value.isLocalLibrary) {
                                // Loop current local song gently or continue cleanly.
                                seekTo(0)
                                play()
                            } else {
                                advanceSmartShuffle(isSkip = false)
                            }
                        }
                    }
                })
            }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPi = PendingIntent.getActivity(
            this,
            50,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(sessionActivityPi)
            .setCallback(object : MediaSession.Callback {
                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle,
                ): ListenableFuture<SessionResult> {
                    if (customCommand.customAction == ACTION_NEXT_SMART) {
                        advanceSmartShuffle(isSkip = true)
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            })
            .build()

        player = exoPlayer
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_TOGGLE_PLAY -> {
                val p = player ?: return START_STICKY
                if (p.isPlaying) {
                    p.pause()
                } else if (p.mediaItemCount > 0) {
                    p.play()
                } else {
                    advanceSmartShuffle(isSkip = false)
                }
            }
            ACTION_PLAY_SPECIFIC -> {
                intent.getStringExtra(EXTRA_TRACK_ID)?.let { playTrackById(it) }
            }
            ACTION_PLAY_URI -> {
                val uriStr = intent.getStringExtra(EXTRA_URI)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "My Song"
                val artist = intent.getStringExtra(EXTRA_ARTIST) ?: "My Library"
                if (uriStr != null) {
                    playLocalUri(uriStr, title, artist)
                }
            }
            ACTION_NEXT_SMART -> advanceSmartShuffle(isSkip = true)
            ACTION_PAUSE_RADIO -> player?.pause()
            ACTION_RESUME_RADIO -> {
                val p = player ?: return START_STICKY
                if (p.mediaItemCount > 0) p.play() else advanceSmartShuffle(isSkip = false)
            }
        }
        return START_STICKY
    }

    private fun playLocalUri(uriStr: String, title: String, artist: String) {
        val uri = Uri.parse(uriStr)
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .build()
        val item = MediaItem.Builder()
            .setMediaId("local:$uriStr")
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
        player?.apply {
            setMediaItem(item)
            prepare()
            play()
        }
        _state.value = RadioPlaybackState(
            currentTrackId = "local:$uriStr",
            isPlaying = true,
            title = title,
            mood = artist,
            bpm = 0,
            isLocalLibrary = true,
        )
    }

    private fun playTrackById(trackId: String) {
        serviceScope.launch {
            val repo = (application as StrawbieApplication).repository
            val db = com.strawbie.study.data.db.StrawbieDatabase.getInstance(applicationContext)
            val track = db.radioTrackDao().getById(trackId) ?: return@launch
            repo.markTrackPlayed(track.id)
            loadAndPlay(track)
        }
    }

    private fun advanceSmartShuffle(isSkip: Boolean) {
        serviceScope.launch {
            val repo = (application as StrawbieApplication).repository
            if (isSkip && !_state.value.isLocalLibrary) {
                repo.recordSkipTrack(_state.value.currentTrackId)
            }
            val next = repo.pickNextTrack(_state.value.currentTrackId) ?: return@launch
            loadAndPlay(next)
        }
    }

    private fun loadAndPlay(track: RadioTrackEntity) {
        val resId = resources.getIdentifier(track.rawResName, "raw", packageName)
        if (resId == 0) return
        val uri = Uri.parse("android.resource://$packageName/$resId")
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist("${track.artist} · ${track.mood}")
            .build()
        val item = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()

        player?.apply {
            setMediaItem(item)
            prepare()
            play()
        }
        _state.value = RadioPlaybackState(
            currentTrackId = track.id,
            isPlaying = true,
            title = track.title,
            mood = track.mood,
            bpm = track.bpm,
            isLocalLibrary = false,
            durationMs = track.durationSec * 1000L,
        )
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_TOGGLE_PLAY = "com.strawbie.study.RADIO_TOGGLE"
        const val ACTION_PLAY_SPECIFIC = "com.strawbie.study.RADIO_PLAY_TRACK"
        const val ACTION_PLAY_URI = "com.strawbie.study.RADIO_PLAY_URI"
        const val ACTION_NEXT_SMART = "com.strawbie.study.RADIO_NEXT_SMART"
        const val ACTION_PAUSE_RADIO = "com.strawbie.study.RADIO_PAUSE"
        const val ACTION_RESUME_RADIO = "com.strawbie.study.RADIO_RESUME"
        const val EXTRA_TRACK_ID = "extra_track_id"
        const val EXTRA_URI = "extra_uri"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_ARTIST = "extra_artist"

        private val _state = MutableStateFlow(RadioPlaybackState())
        val state: StateFlow<RadioPlaybackState> = _state.asStateFlow()

        fun togglePlay(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, StrawbieRadioService::class.java).apply { action = ACTION_TOGGLE_PLAY },
            )
        }

        fun playTrack(context: Context, trackId: String) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, StrawbieRadioService::class.java).apply {
                    action = ACTION_PLAY_SPECIFIC
                    putExtra(EXTRA_TRACK_ID, trackId)
                },
            )
        }

        fun playLocalUri(context: Context, uriString: String, title: String, artist: String) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, StrawbieRadioService::class.java).apply {
                    action = ACTION_PLAY_URI
                    putExtra(EXTRA_URI, uriString)
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_ARTIST, artist)
                },
            )
        }

        fun nextSmart(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, StrawbieRadioService::class.java).apply { action = ACTION_NEXT_SMART },
            )
        }

        fun pause(context: Context) {
            context.startService(
                Intent(context, StrawbieRadioService::class.java).apply { action = ACTION_PAUSE_RADIO }
            )
        }
    }
}
