package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class StudioMusicTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val bpm: Int,
    val accentHex: String,
    val chordFrequencies: List<List<Double>>
)

data class MusicPlayerState(
    val currentTrack: StudioMusicTrack = STUDIO_MUSIC_TRACKS.first(),
    val customAudioTitle: String? = null,
    val customAudioUri: Uri? = null,
    val isPlaying: Boolean = false,
    val isMuted: Boolean = false,
)

val STUDIO_MUSIC_TRACKS = listOf(
    StudioMusicTrack(
        id = "lofi_sunrise",
        title = "Lo-Fi Sunrise",
        subtitle = "Warm Rhodes • Chill Reading & Scrolling",
        bpm = 78,
        accentHex = "#FFB800",
        chordFrequencies = listOf(
            listOf(261.63, 329.63, 392.00, 493.88),
            listOf(220.00, 261.63, 329.63, 392.00),
            listOf(174.61, 220.00, 261.63, 329.63),
            listOf(196.00, 246.94, 293.66, 392.00)
        )
    ),
    StudioMusicTrack(
        id = "creator_spark",
        title = "Creator Spark",
        subtitle = "Upbeat Synth • Latest Trends & Ideas",
        bpm = 112,
        accentHex = "#FF4D3D",
        chordFrequencies = listOf(
            listOf(293.66, 369.99, 440.00, 587.33),
            listOf(220.00, 277.18, 329.63, 440.00),
            listOf(246.94, 293.66, 369.99, 493.88),
            listOf(196.00, 246.94, 293.66, 392.00)
        )
    ),
    StudioMusicTrack(
        id = "helping_hands",
        title = "Helping Hands",
        subtitle = "Acoustic Pluck • Community & Kindness",
        bpm = 94,
        accentHex = "#10B981",
        chordFrequencies = listOf(
            listOf(196.00, 246.94, 293.66, 392.00),
            listOf(164.81, 196.00, 246.94, 329.63),
            listOf(261.63, 329.63, 392.00, 523.25),
            listOf(293.66, 369.99, 440.00, 587.33)
        )
    ),
    StudioMusicTrack(
        id = "midnight_hop",
        title = "Midnight Chill Hop",
        subtitle = "Mellow Groove • Late Night Stories",
        bpm = 86,
        accentHex = "#00D2FF",
        chordFrequencies = listOf(
            listOf(220.00, 261.63, 329.63, 440.00),
            listOf(174.61, 220.00, 261.63, 349.23),
            listOf(261.63, 329.63, 392.00, 493.88),
            listOf(164.81, 196.00, 246.94, 329.63)
        )
    ),
    StudioMusicTrack(
        id = "happy_bounce",
        title = "Fun Reel Bounce",
        subtitle = "Playful Chime • Comedy & Short Reels",
        bpm = 122,
        accentHex = "#E1306C",
        chordFrequencies = listOf(
            listOf(349.23, 440.00, 523.25, 659.25),
            listOf(392.00, 493.88, 587.33, 698.46),
            listOf(329.63, 392.00, 493.88, 659.25),
            listOf(220.00, 261.63, 329.63, 440.00)
        )
    )
)

class PulseMusicPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(MusicPlayerState())
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()

    private var synthJob: Job? = null
    private var exoPlayer: ExoPlayer? = null

    fun selectAndPlayTrack(trackId: String) {
        val target = STUDIO_MUSIC_TRACKS.firstOrNull { it.id == trackId }
            ?: STUDIO_MUSIC_TRACKS.first()
        stopExoPlayer()
        _state.value = _state.value.copy(
            currentTrack = target,
            customAudioTitle = null,
            customAudioUri = null,
            isPlaying = true
        )
        restartSynth()
    }

    fun playCustomAudio(uri: Uri, title: String) {
        stopSynth()
        val player = exoPlayer ?: ExoPlayer.Builder(appContext).build().also { exoPlayer = it }
        player.setMediaItem(MediaItem.fromUri(uri))
        player.repeatMode = Player.REPEAT_MODE_ALL
        player.volume = if (_state.value.isMuted) 0f else 1f
        player.prepare()
        player.playWhenReady = true
        _state.value = _state.value.copy(
            customAudioTitle = title.ifBlank { "Custom Audio Track" },
            customAudioUri = uri,
            isPlaying = true
        )
    }

    fun togglePlayPause() {
        val current = _state.value
        val nextPlaying = !current.isPlaying
        _state.value = current.copy(isPlaying = nextPlaying)

        if (current.customAudioUri != null) {
            exoPlayer?.playWhenReady = nextPlaying
        } else {
            if (nextPlaying) restartSynth() else stopSynth()
        }
    }

    fun nextTrack() {
        val current = _state.value
        val idx = STUDIO_MUSIC_TRACKS.indexOfFirst { it.id == current.currentTrack.id }
        val next = STUDIO_MUSIC_TRACKS[(idx + 1) % STUDIO_MUSIC_TRACKS.size]
        selectAndPlayTrack(next.id)
    }

    fun previousTrack() {
        val current = _state.value
        val idx = STUDIO_MUSIC_TRACKS.indexOfFirst { it.id == current.currentTrack.id }
        val prevIdx = if (idx <= 0) STUDIO_MUSIC_TRACKS.lastIndex else idx - 1
        selectAndPlayTrack(STUDIO_MUSIC_TRACKS[prevIdx].id)
    }

    fun toggleMute() {
        val nextMuted = !_state.value.isMuted
        _state.value = _state.value.copy(isMuted = nextMuted)
        exoPlayer?.volume = if (nextMuted) 0f else 1f
    }

    private fun restartSynth() {
        stopSynth()
        val track = _state.value.currentTrack
        synthJob = scope.launch {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val audioTrack = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                return@launch
            }

            try {
                audioTrack.play()
                val beatSamples = (sampleRate * (60.0 / track.bpm)).toInt().coerceAtLeast(2048)
                val chunk = ShortArray(1024)
                var samplePos = 0L
                var chordIdx = 0
                var beatSamplePos = 0

                while (isActive && _state.value.isPlaying && _state.value.customAudioUri == null) {
                    val muted = _state.value.isMuted
                    val chord = track.chordFrequencies[chordIdx % track.chordFrequencies.size]

                    for (i in chunk.indices) {
                        if (muted) {
                            chunk[i] = 0
                        } else {
                            val t = samplePos.toDouble() / sampleRate
                            val beatPhase = beatSamplePos.toDouble() / beatSamples
                            val env = (1.0 - beatPhase * 0.45).coerceIn(0.2, 1.0)
                            var sum = 0.0
                            chord.forEachIndexed { voiceIdx, freq ->
                                val voiceWeight = if (voiceIdx == 0) 0.45 else 0.22
                                sum += sin(2.0 * PI * freq * t) * voiceWeight
                            }
                            val kick = if (beatSamplePos < sampleRate / 10) {
                                val kt = beatSamplePos.toDouble() / sampleRate
                                sin(2.0 * PI * (95.0 - 45.0 * kt * 10.0) * kt) * exp(-kt * 28.0) * 0.45
                            } else 0.0

                            val mixed = ((sum * env * 0.35) + kick * 0.4).coerceIn(-0.9, 0.9)
                            chunk[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
                        }

                        samplePos++
                        beatSamplePos++
                        if (beatSamplePos >= beatSamples) {
                            beatSamplePos = 0
                            chordIdx++
                        }
                    }
                    audioTrack.write(chunk, 0, chunk.size)
                }
            } catch (_: Exception) {
            } finally {
                runCatching {
                    audioTrack.stop()
                    audioTrack.release()
                }
            }
        }
    }

    private fun stopSynth() {
        synthJob?.cancel()
        synthJob = null
    }

    private fun stopExoPlayer() {
        exoPlayer?.stop()
    }

    fun release() {
        stopSynth()
        exoPlayer?.release()
        exoPlayer = null
        scope.cancel()
    }
}
