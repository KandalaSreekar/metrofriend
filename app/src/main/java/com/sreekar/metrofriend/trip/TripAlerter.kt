package com.sreekar.metrofriend.trip

import android.content.Context
import android.content.Intent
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
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.sreekar.metrofriend.MainActivity
import com.sreekar.metrofriend.bubble.ComposeOverlay
import com.sreekar.metrofriend.data.EventLog
import com.sreekar.metrofriend.data.ThemeMode
import com.sreekar.metrofriend.data.TransferGuideRepository
import com.sreekar.metrofriend.stations.TransferKey
import com.sreekar.metrofriend.tracking.TrackingPermissions
import com.sreekar.metrofriend.ui.theme.AppTheme
import com.sreekar.metrofriend.ui.trip.TripAlertOverlay
import java.io.File
import java.util.Locale

class TripAlerter(
    context: Context,
    private val themeMode: () -> ThemeMode,
    private val guides: TransferGuideRepository,
    private val log: EventLog,
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val overlay = ComposeOverlay(appContext)
    private val releaseRunnable = Runnable {
        log.add("TRIP", "Alert closed by itself after ${secondsSinceAlert()} s with no tap.")
        release()
    }
    private var alertShownAt = 0L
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
    private var voiceName = ""

    fun prepare(messages: List<String>) {
        withTts { messages.forEach { synthesize(it) } }
    }

    fun alert(alert: TripAlert, onNewRoute: (() -> Unit)? = null, onChangeDestination: (() -> Unit)? = null) {
        release()
        hasFocus = audioManager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        vibrate()
        alertShownAt = SystemClock.elapsedRealtime()
        playTone { speak(alert.message) }
        if (TrackingPermissions.canDrawOverlays(appContext)) {
            val steps = alert.transfer?.let(guides::steps).orEmpty()
            val emptyGuide = alert.transfer?.takeIf { steps.isEmpty() }
            overlay.show {
                AppTheme(themeMode()) {
                    TripAlertOverlay(
                        title = alert.title,
                        detail = alert.detail,
                        onOk = {
                            log.add("TRIP", "Alert closed: OK tapped after ${secondsSinceAlert()} s.")
                            release()
                        },
                        steps = steps,
                        photoFile = guides::photoFile,
                        callNumber = alert.call,
                        onCall = ::dial,
                        onAddGuide = emptyGuide?.let { key ->
                            {
                                log.add("TRIP", "Add steps tapped after ${secondsSinceAlert()} s for ${key.description}.")
                                openGuide(key)
                            }
                        },
                        onNewRoute = onNewRoute?.let(::releasing),
                        onChangeDestination = onChangeDestination?.let(::releasing),
                    )
                }
            }
        }
        handler.postDelayed(releaseRunnable, AUTO_RELEASE_MS)
    }

    private fun releasing(action: () -> Unit): () -> Unit = {
        release()
        action()
    }

    private fun dial(number: String) {
        log.add("TRIP", "Call button tapped after ${secondsSinceAlert()} s.")
        release()
        runCatching {
            appContext.startActivity(
                Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    private fun secondsSinceAlert(): Long = (SystemClock.elapsedRealtime() - alertShownAt) / 1000

    private fun openGuide(key: TransferKey) {
        release()
        appContext.startActivity(
            Intent(appContext, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .setAction(MainActivity.ACTION_EDIT_GUIDE)
                .putExtra(MainActivity.EXTRA_GUIDE_KEY, key.id),
        )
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
            chooseVoice()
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

    private fun chooseVoice() {
        val engine = tts ?: return
        val indian = runCatching { engine.voices }.getOrNull().orEmpty()
            .filter {
                it.locale.language == "en" && it.locale.country == "IN" &&
                    !it.isNetworkConnectionRequired &&
                    TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features
            }
            .maxByOrNull { it.quality }
        if (indian != null) engine.voice = indian else engine.language = Locale.forLanguageTag("en-IN")
        val active = runCatching { engine.voice }.getOrNull()
        voiceName = active?.name.orEmpty()
        log.add(
            "VOICE",
            if (indian != null) {
                "Indian English voice: ${indian.name}."
            } else {
                "No Indian English voice is installed. Using ${active?.locale?.toLanguageTag() ?: "the default voice"}."
            },
        )
    }

    private fun speechFile(message: String) = File(appContext.cacheDir, "trip-alert-${(voiceName + message).hashCode()}.wav")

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
        withTts { synthesize(message) { play(Uri.fromFile(speechFile(message)), repeat = SPEECH_REPEATS) } }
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
