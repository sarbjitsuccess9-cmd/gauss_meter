package com.example.hardware

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import com.example.domain.SoundMode
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real-time procedural AudioTrack synthesizer (no bundled sound files).
 *
 * Modes:
 * - CONTINUOUS: Smooth gliding pitch (150 Hz .. 3000 Hz) tracking magnetic field strength.
 * - HEARTBEAT_BEEP: Crisp monitor-style pitched beep triggered on each ECG R-peak.
 * - GEIGER_TICK: Stochastic sharp clicks whose rate scales with field strength.
 * - Alarm overlay: Distinct dual-tone warning pulse when field exceeds user alarm limit.
 *
 * Respects Android AudioFocus and immediately halts on background/screen-off.
 */
class SoundSynthEngine(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null

    private val isRunning = AtomicBoolean(false)
    private val hasAudioFocus = AtomicBoolean(false)
    private var synthThread: Thread? = null

    // Lock-free atomic-friendly volatile parameters read by the audio thread
    @Volatile private var mode: SoundMode = SoundMode.HEARTBEAT_BEEP
    @Volatile private var isMuted: Boolean = false
    @Volatile private var isHeld: Boolean = false
    @Volatile private var volume: Float = 0.65f
    @Volatile private var aboveThreshold: Boolean = false
    @Volatile private var targetPitchHz: Float = 220f
    @Volatile private var geigerRateHz: Float = 0f
    @Volatile private var alarmActive: Boolean = false

    // Pending one-shot R-peak beep trigger
    @Volatile private var pendingBeepPitchHz: Float = 0f
    private val beepTriggerFlag = AtomicBoolean(false)

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> hasAudioFocus.set(true)
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                if (focusChange != AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                    hasAudioFocus.set(false)
                }
            }
        }
    }

    fun updateParameters(
        soundMode: SoundMode,
        muted: Boolean,
        held: Boolean,
        masterVolume: Float,
        signalAboveThreshold: Boolean,
        pitchHz: Float,
        geigerClicksPerSec: Float,
        isAlarm: Boolean
    ) {
        mode = soundMode
        isMuted = muted
        isHeld = held
        volume = masterVolume.coerceIn(0f, 1f)
        aboveThreshold = signalAboveThreshold
        targetPitchHz = pitchHz.coerceIn(150f, 3000f)
        geigerRateHz = geigerClicksPerSec.coerceIn(0f, 55f)
        alarmActive = isAlarm
    }

    /** Trigger a short ECG R-peak beep if currently in HEARTBEAT_BEEP mode. */
    fun triggerHeartbeatBeep(pitchHz: Float) {
        if (mode != SoundMode.HEARTBEAT_BEEP || isMuted || isHeld || !aboveThreshold) return
        pendingBeepPitchHz = pitchHz.coerceIn(220f, 2600f)
        beepTriggerFlag.set(true)
    }

    @Synchronized
    fun resume() {
        if (isRunning.get()) return
        requestFocus()
        isRunning.set(true)
        synthThread = Thread(::audioLoop, "GaussPowerAudioSynth").apply {
            priority = Thread.MAX_PRIORITY
            isDaemon = true
            start()
        }
    }

    @Synchronized
    fun pause() {
        isRunning.set(false)
        synthThread?.let { thread ->
            runCatching { thread.join(250) }
        }
        synthThread = null
        abandonFocus()
    }

    fun release() {
        pause()
    }

    private fun requestFocus() {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
        hasAudioFocus.set(granted)
    }

    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { runCatching { audioManager.abandonAudioFocusRequest(it) } }
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            runCatching { audioManager.abandonAudioFocus(focusChangeListener) }
        }
        hasAudioFocus.set(false)
    }

    private fun audioLoop() {
        val sampleRate = 44100
        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val audioTrack = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
                .setBufferSizeInBytes(minBufBytes * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        val chunkSamples = 512
        val pcm = ShortArray(chunkSamples)
        val rng = Random(System.nanoTime())

        var phase = 0.0
        var smoothPitchHz = 200.0
        var smoothGain = 0.0

        // Heartbeat beep state
        var beepSamplesLeft = 0
        val beepTotalSamples = (sampleRate * 0.068).toInt()
        var beepPhase = 0.0
        var beepFreq = 700.0

        // Geiger state
        var samplesUntilNextClick = 2000
        var clickEnvelopeSamples = 0
        val clickDurationSamples = 95

        // Alarm oscillator state
        var alarmTimeSamples = 0L
        var alarmPhase = 0.0

        try {
            audioTrack.play()
            val twoPiOverSr = (2.0 * PI) / sampleRate

            while (isRunning.get()) {
                val activeMode = mode
                val canSound = !isMuted && !isHeld && hasAudioFocus.get() && volume > 0.005f
                val masterVol = if (canSound) volume.toDouble() else 0.0

                if (beepTriggerFlag.compareAndSet(true, false) && canSound) {
                    beepFreq = pendingBeepPitchHz.toDouble()
                    beepSamplesLeft = beepTotalSamples
                    beepPhase = 0.0
                }

                val targetP = targetPitchHz.toDouble()
                val rateGeiger = geigerRateHz.toDouble()
                val shouldTone = canSound && activeMode == SoundMode.CONTINUOUS && aboveThreshold
                val targetGain = if (shouldTone) masterVol * 0.36 else 0.0
                val isAlarming = canSound && alarmActive

                for (i in 0 until chunkSamples) {
                    var sample = 0.0

                    // Smooth pitch glide & envelope for click-free transitions
                    smoothPitchHz += (targetP - smoothPitchHz) * 0.0018
                    smoothGain += (targetGain - smoothGain) * 0.003

                    if (smoothGain > 0.0005) {
                        phase += twoPiOverSr * smoothPitchHz
                        if (phase > 2.0 * PI) phase -= 2.0 * PI
                        // Warm instrument sine with subtle 2nd harmonic
                        sample += (sin(phase) * 0.85 + sin(phase * 2.0) * 0.15) * smoothGain
                    }

                    // Heartbeat monitor beep on R-peak
                    if (beepSamplesLeft > 0) {
                        val progress = 1.0 - (beepSamplesLeft.toDouble() / beepTotalSamples)
                        val env = 0.5 * (1.0 - cos(2.0 * PI * progress))
                        beepPhase += twoPiOverSr * beepFreq
                        if (beepPhase > 2.0 * PI) beepPhase -= 2.0 * PI
                        sample += sin(beepPhase) * env * masterVol * 0.45
                        beepSamplesLeft--
                    }

                    // Geiger stochastic clicks
                    if (canSound && activeMode == SoundMode.GEIGER_TICK && aboveThreshold && rateGeiger > 0.1) {
                        samplesUntilNextClick--
                        if (samplesUntilNextClick <= 0) {
                            clickEnvelopeSamples = clickDurationSamples
                            val u = rng.nextDouble(0.05, 0.999)
                            val waitSec = (-ln(u) / rateGeiger).coerceIn(0.012, 1.8)
                            samplesUntilNextClick = (waitSec * sampleRate).toInt()
                        }
                    } else {
                        samplesUntilNextClick = 1500
                    }

                    if (clickEnvelopeSamples > 0) {
                        val env = clickEnvelopeSamples.toDouble() / clickDurationSamples
                        val impulse = (rng.nextDouble(-1.0, 1.0) * 0.6 + sin(clickEnvelopeSamples * 1.15) * 0.4)
                        sample += impulse * env * env * masterVol * 0.55
                        clickEnvelopeSamples--
                    }

                    // Alarm dual-tone warning beep when threshold exceeded
                    if (isAlarming) {
                        val cyclePos = (alarmTimeSamples % (sampleRate / 2)).toDouble() / (sampleRate / 2)
                        val gate = if (cyclePos < 0.45) 1.0 else 0.0
                        val alarmHz = if (cyclePos < 0.22) 1040.0 else 1380.0
                        alarmPhase += twoPiOverSr * alarmHz
                        if (alarmPhase > 2.0 * PI) alarmPhase -= 2.0 * PI
                        sample += sin(alarmPhase) * gate * masterVol * 0.28
                        alarmTimeSamples++
                    } else {
                        alarmTimeSamples = 0L
                    }

                    val clamped = sample.coerceIn(-0.95, 0.95)
                    pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
                }

                val written = audioTrack.write(pcm, 0, chunkSamples)
                if (written < 0) break
            }
        } catch (_: Throwable) {
            // Gracefully exit audio loop on device audio disruption
        } finally {
            runCatching { audioTrack.pause() }
            runCatching { audioTrack.flush() }
            runCatching { audioTrack.stop() }
            runCatching { audioTrack.release() }
        }
    }
}
