package com.sreekar.metrodost.trip

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.sreekar.metrodost.bubble.ComposeOverlay
import com.sreekar.metrodost.data.ThemeMode
import com.sreekar.metrodost.data.TransferGuideRepository
import com.sreekar.metrodost.tracking.TrackingPermissions
import com.sreekar.metrodost.ui.theme.AppTheme
import com.sreekar.metrodost.ui.trip.TripAlertOverlay
import java.io.File
import java.util.Locale

class TripAlerter(
    context: Context,
    private val themeMode: () -> ThemeMode,
    private val guides: TransferGuideRepository,
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val overlay = ComposeOverlay(appContext)
    private val releaseRunnable = Runnable { release() }
    private val alarmAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(alarmAttributes)
        .setOnAudioFocusChangeListener { }
        .build()
    private val whenReady = mutableListOf<() -> Unit>()
    private val onSynthesized = mutableMapOf<String, () -> Unit>()
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var player: MediaPlayer? = null
    private var hasFocus = false

    fun prepare(messages: List<String>) {
        withTts { messages.forEach { synthesize(it) } }
    }

    fun alert(alert: TripAlert) {
        release()
        hasFocus = audioManager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        vibrate()
        playTone { speak(alert.message) }
        if (TrackingPermissions.canDrawOverlays(appContext)) {
            overlay.show {
                AppTheme(themeMode()) {
                    TripAlertOverlay(
                        title = alert.title,
                        detail = alert.detail,
                        onOk = ::release,
                        steps = alert.transfer?.let(guides::steps).orEmpty(),
                        photoFile = guides::photoFile,
                    )
                }
            }
        }
        handler.postDelayed(releaseRunnable, AUTO_RELEASE_MS)
    }

    fun release() {
        handler.removeCallbacks(releaseRunnable)
        stopPlayer()
        overlay.hide()
        if (hasFocus) {
            audioManager.abandonAudioFocusRequest(focusRequest)
            hasFocus = false
        }
    }

    private fun withTts(action: () -> Unit) {
        if (ttsReady) {
            action()
            return
        }
        whenReady += action
        if (tts != null) return
        tts = TextToSpeech(appContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (!ttsReady) {
                whenReady.clear()
                return@TextToSpeech
            }
            tts?.language = Locale.forLanguageTag("en-IN")
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                    handler.post { utteranceId?.let { onSynthesized.remove(it)?.invoke() } }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    handler.post { utteranceId?.let { onSynthesized.remove(it) } }
                }
            })
            whenReady.toList().forEach { it() }
            whenReady.clear()
        }
    }

    private fun speechFile(message: String) = File(appContext.cacheDir, "trip-alert-${message.hashCode()}.wav")

    private fun synthesize(message: String, onDone: (() -> Unit)? = null) {
        val file = speechFile(message)
        if (file.length() > 0) {
            onDone?.invoke()
            return
        }
        val engine = tts ?: return
        val id = "alert-${message.hashCode()}"
        onDone?.let { onSynthesized[id] = it }
        engine.synthesizeToFile(message, Bundle(), file, id)
    }

    private fun speak(message: String) {
        val file = speechFile(message)
        if (file.length() > 0) {
            play(Uri.fromFile(file), repeat = SPEECH_REPEATS)
        } else {
            withTts { synthesize(message) { play(Uri.fromFile(file), repeat = SPEECH_REPEATS) } }
        }
    }

    private fun playTone(then: () -> Unit) {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val created = uri?.let { play(it, repeat = 0, looping = true) }
        if (created == null) {
            then()
            return
        }
        handler.postDelayed({
            if (player === created) {
                stopPlayer()
                then()
            }
        }, TONE_MS)
    }

    private fun play(uri: Uri, repeat: Int, looping: Boolean = false): MediaPlayer? {
        stopPlayer()
        val created = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(alarmAttributes)
                setDataSource(appContext, uri)
                isLooping = looping
                prepare()
            }
        }.getOrNull() ?: return null
        var remaining = repeat
        created.setOnCompletionListener {
            if (remaining > 0 && player === created) {
                remaining--
                handler.postDelayed({ if (player === created) created.start() }, SPEECH_GAP_MS)
            }
        }
        created.start()
        player = created
        return created
    }

    private fun stopPlayer() {
        player?.run {
            runCatching { stop() }
            release()
        }
        player = null
    }

    private fun vibrate() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            appContext.getSystemService(Vibrator::class.java)
        } ?: return
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 300, 600, 300, 600), -1))
    }

    private companion object {
        const val TONE_MS = 2_500L
        const val SPEECH_REPEATS = 1
        const val SPEECH_GAP_MS = 600L
        const val AUTO_RELEASE_MS = 60_000L
    }
}
