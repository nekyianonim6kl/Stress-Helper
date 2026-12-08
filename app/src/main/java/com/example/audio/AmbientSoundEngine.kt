package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.model.AmbientSoundType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class AmbientSoundEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null

    private val _activeSound = MutableStateFlow<AmbientSoundType?>(null)
    val activeSound: StateFlow<AmbientSoundType?> = _activeSound.asStateFlow()

    private val _volume = MutableStateFlow(0.55f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    fun setVolume(value: Float) {
        _volume.value = value.coerceIn(0f, 1f)
    }

    fun toggle(sound: AmbientSoundType) {
        if (_activeSound.value == sound) {
            stop()
        } else {
            start(sound)
        }
    }

    fun start(sound: AmbientSoundType) {
        stop()
        _activeSound.value = sound
        playJob = scope.launch {
            val sampleRate = 22050
            val bufferFrames = 2048
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufferFrames * 2)

            val track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val samples = ShortArray(bufferFrames)
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var lp = 0.0
            var phase1 = 0.0
            var phase2 = 0.0
            var phase3 = 0.0
            var lfoPhase = 0.0
            var dropEnv = 0.0
            var dropPhase = 0.0
            var dropFreq = 900.0
            val rng = Random(System.currentTimeMillis())

            try {
                track.play()
                while (isActive) {
                    val vol = _volume.value
                    for (i in 0 until bufferFrames) {
                        val white = rng.nextDouble() * 2.0 - 1.0
                        b0 = 0.997 * b0 + white * 0.029
                        b1 = 0.985 * b1 + white * 0.032
                        b2 = 0.950 * b2 + white * 0.048
                        val pink = (b0 + b1 + b2 + white * 0.18) * 0.25

                        lfoPhase += 2.0 * PI * 0.11 / sampleRate
                        if (lfoPhase > 2.0 * PI) lfoPhase -= 2.0 * PI
                        val waveSwell = 0.45 + 0.55 * ((sin(lfoPhase) + 1.0) * 0.5)

                        val signal = when (sound) {
                            AmbientSoundType.WHITE_NOISE -> {
                                lp = lp * 0.72 + white * 0.28
                                lp * 0.45
                            }
                            AmbientSoundType.RAIN -> {
                                lp = lp * 0.82 + pink * 0.18
                                if (dropEnv < 0.001 && rng.nextInt(3200) == 0) {
                                    dropEnv = 0.22
                                    dropFreq = 700.0 + rng.nextDouble() * 700.0
                                }
                                dropPhase += 2.0 * PI * dropFreq / sampleRate
                                val drop = sin(dropPhase) * dropEnv
                                dropEnv *= 0.996
                                lp * 0.75 + drop * 0.35
                            }
                            AmbientSoundType.OCEAN -> {
                                lp = lp * 0.91 + pink * 0.09
                                lp * waveSwell * 1.15
                            }
                            AmbientSoundType.NATURE -> {
                                lp = lp * 0.88 + pink * 0.12
                                if (dropEnv < 0.001 && rng.nextInt(14000) == 0) {
                                    dropEnv = 0.18
                                    val notes = listOf(523.25, 587.33, 659.25, 783.99, 880.0)
                                    dropFreq = notes[rng.nextInt(notes.size)]
                                }
                                dropPhase += 2.0 * PI * dropFreq / sampleRate
                                val chime = sin(dropPhase) * dropEnv
                                dropEnv *= 0.9992
                                lp * (0.45 + 0.25 * waveSwell) + chime * 0.4
                            }
                            AmbientSoundType.INSTRUMENTAL -> {
                                phase1 += 2.0 * PI * 220.0 / sampleRate
                                phase2 += 2.0 * PI * 277.18 / sampleRate
                                phase3 += 2.0 * PI * 329.63 / sampleRate
                                val pad = (sin(phase1) + 0.7 * sin(phase2) + 0.6 * sin(phase3)) / 2.3
                                pad * (0.35 + 0.25 * waveSwell) * 0.45
                            }
                        }

                        val clamped = (signal * vol).coerceIn(-0.95, 0.95)
                        samples[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                    }
                    track.write(samples, 0, bufferFrames)
                }
            } finally {
                try {
                    track.stop()
                } catch (_: Exception) {
                }
                track.release()
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        _activeSound.value = null
    }
}
