package com.mawaqeet.prayer.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import com.mawaqeet.prayer.core.ToneType
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Plays prayer alarms and tone previews: supports user-selected MP3/audio URIs,
 * system alarm ringtones, and synthesized spiritual built-in tones via AudioTrack
 * so every alarm works reliably offline without external media downloads.
 *
 * Fires [onComplete] on the main thread when non-looping playback finishes naturally
 * (or fails unrecoverably) so alarms can automatically close themselves.
 */
class AdhanAudioPlayer(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var synthThread: Thread? = null
    private val isPlayingFlag = AtomicBoolean(false)
    private val generation = AtomicInteger(0)

    fun play(
        toneType: ToneType,
        customUri: String? = null,
        loop: Boolean = false,
        onComplete: (() -> Unit)? = null
    ) {
        stop()
        val myGen = generation.incrementAndGet()
        isPlayingFlag.set(true)

        val notifyComplete: () -> Unit = {
            if (generation.get() == myGen) {
                isPlayingFlag.set(false)
                mainHandler.post {
                    if (generation.get() == myGen) {
                        onComplete?.invoke()
                    }
                }
            }
        }

        when (toneType) {
            ToneType.CUSTOM_URI -> {
                val uri = customUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
                if (uri != null && playUri(uri, loop, myGen, notifyComplete)) return
                if (!playSystemAlarm(loop, myGen, notifyComplete)) {
                    playSynthesized(ToneType.ADHAN_MELODY, loop, myGen, notifyComplete)
                }
            }
            ToneType.SYSTEM_ALARM -> {
                if (!playSystemAlarm(loop, myGen, notifyComplete)) {
                    playSynthesized(ToneType.CLASSIC_ALARM, loop, myGen, notifyComplete)
                }
            }
            ToneType.ADHAN_MELODY,
            ToneType.TAKBEER_CHIME,
            ToneType.SOFT_BELL,
            ToneType.CLASSIC_ALARM -> {
                playSynthesized(toneType, loop, myGen, notifyComplete)
            }
        }
    }

    private fun playSystemAlarm(
        loop: Boolean,
        myGen: Int,
        onComplete: () -> Unit
    ): Boolean {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return false
        return playUri(uri, loop, myGen, onComplete)
    }

    private fun playUri(
        uri: Uri,
        loop: Boolean,
        myGen: Int,
        onComplete: () -> Unit
    ): Boolean {
        return runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = loop
                setOnCompletionListener {
                    if (!loop && generation.get() == myGen) {
                        releaseMediaPlayerOnly()
                        onComplete()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (!loop && generation.get() == myGen) {
                        releaseMediaPlayerOnly()
                        onComplete()
                    }
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            true
        }.getOrElse {
            false
        }
    }

    private fun playSynthesized(
        toneType: ToneType,
        loop: Boolean,
        myGen: Int,
        onComplete: () -> Unit
    ) {
        val sampleRate = 22050
        val pcm = buildMelodySamples(toneType, sampleRate)
        synthThread = Thread {
            var track: AudioTrack? = null
            var completedNaturally = false
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(sampleRate)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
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

                track.play()
                do {
                    var offset = 0
                    val chunkSize = 2048
                    while (offset < pcm.size && isPlayingFlag.get() && !Thread.currentThread().isInterrupted) {
                        val len = minOf(chunkSize, pcm.size - offset)
                        track.write(pcm, offset, len)
                        offset += len
                    }
                } while (loop && isPlayingFlag.get() && !Thread.currentThread().isInterrupted)

                if (!loop && isPlayingFlag.get() && !Thread.currentThread().isInterrupted) {
                    // Let remaining buffered audio finish draining naturally
                    val tailWaitMs = ((minBuf.toLong() * 500L) / sampleRate).coerceIn(120L, 600L)
                    Thread.sleep(tailWaitMs)
                    completedNaturally = true
                }
            } catch (_: InterruptedException) {
                // Stopped deliberately
            } catch (_: Throwable) {
                if (!loop && isPlayingFlag.get()) {
                    completedNaturally = true
                }
            } finally {
                runCatching { track?.stop() }
                runCatching { track?.release() }
                if (completedNaturally && generation.get() == myGen) {
                    onComplete()
                }
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    private fun buildMelodySamples(toneType: ToneType, sampleRate: Int): ShortArray {
        val notes: List<Triple<Double, Int, Double>> = when (toneType) {
            // Hijaz-inspired serene melodic phrase
            ToneType.ADHAN_MELODY -> listOf(
                Triple(293.66, 650, 0.55), // D4
                Triple(311.13, 450, 0.50), // Eb4
                Triple(369.99, 850, 0.65), // F#4
                Triple(392.00, 950, 0.70), // G4
                Triple(0.0, 260, 0.0),
                Triple(392.00, 500, 0.60),
                Triple(369.99, 650, 0.55),
                Triple(311.13, 550, 0.45),
                Triple(293.66, 1100, 0.60),
                Triple(0.0, 900, 0.0)
            )
            // Short dignified Takbeer chime
            ToneType.TAKBEER_CHIME -> listOf(
                Triple(392.00, 280, 0.55),
                Triple(440.00, 260, 0.55),
                Triple(523.25, 620, 0.65),
                Triple(0.0, 220, 0.0),
                Triple(440.00, 320, 0.50),
                Triple(392.00, 750, 0.60),
                Triple(0.0, 1000, 0.0)
            )
            // Gentle waking bell
            ToneType.SOFT_BELL -> listOf(
                Triple(523.25, 480, 0.42),
                Triple(659.25, 480, 0.40),
                Triple(783.99, 800, 0.45),
                Triple(0.0, 350, 0.0),
                Triple(659.25, 500, 0.38),
                Triple(523.25, 900, 0.42),
                Triple(0.0, 1000, 0.0)
            )
            // Clear classic alarm pulse (plays a dignified 2-phrase sequence)
            else -> listOf(
                Triple(880.0, 220, 0.75),
                Triple(0.0, 120, 0.0),
                Triple(880.0, 220, 0.75),
                Triple(0.0, 120, 0.0),
                Triple(1046.5, 320, 0.80),
                Triple(0.0, 500, 0.0),
                Triple(880.0, 220, 0.75),
                Triple(0.0, 120, 0.0),
                Triple(880.0, 220, 0.75),
                Triple(0.0, 120, 0.0),
                Triple(1046.5, 320, 0.80),
                Triple(0.0, 450, 0.0)
            )
        }

        val totalSamples = notes.sumOf { (it.second * sampleRate) / 1000 }
        val out = ShortArray(totalSamples)
        var cursor = 0

        for ((freq, durationMs, gain) in notes) {
            val count = (durationMs * sampleRate) / 1000
            if (freq <= 0.0) {
                cursor += count
                continue
            }
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val progress = i.toDouble() / count.coerceAtLeast(1)
                val attack = (progress / 0.06).coerceIn(0.0, 1.0)
                val decay = when (toneType) {
                    ToneType.SOFT_BELL -> exp(-progress * 3.0)
                    ToneType.ADHAN_MELODY -> (1.0 - (progress - 0.75).coerceAtLeast(0.0) / 0.25).coerceIn(0.0, 1.0)
                    else -> (1.0 - (progress - 0.7).coerceAtLeast(0.0) / 0.3).coerceIn(0.0, 1.0)
                }
                val fundamental = sin(2.0 * PI * freq * t)
                val harmonic = if (toneType == ToneType.CLASSIC_ALARM) {
                    0.35 * sin(2.0 * PI * freq * 2.0 * t)
                } else {
                    0.22 * sin(2.0 * PI * freq * 2.0 * t) + 0.08 * sin(2.0 * PI * freq * 3.0 * t)
                }
                val sample = (fundamental + harmonic) * attack * decay * gain * 22000.0
                out[cursor++] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    private fun releaseMediaPlayerOnly() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    fun stop() {
        generation.incrementAndGet()
        isPlayingFlag.set(false)
        synthThread?.interrupt()
        synthThread = null
        releaseMediaPlayerOnly()
    }
}
