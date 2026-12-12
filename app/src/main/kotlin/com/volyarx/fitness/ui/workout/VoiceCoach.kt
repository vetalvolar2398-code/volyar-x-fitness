package com.volyarx.fitness.ui.workout

import android.content.Context
import android.content.res.Configuration
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.volyarx.fitness.R
import com.volyarx.fitness.core.model.AppLanguage
import com.volyarx.fitness.core.model.ExerciseLibrary
import com.volyarx.fitness.data.AppSettings
import com.volyarx.fitness.engine.workout.Cue
import com.volyarx.fitness.engine.workout.Segment
import com.volyarx.fitness.engine.workout.SegmentKind
import com.volyarx.fitness.engine.workout.Side
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

enum class VoiceStatus { INITIALIZING, READY, LANGUAGE_MISSING, UNAVAILABLE, DISABLED }

/** Builds the spoken phrase for a cue in the given language. Pure function of resources, testable. */
class CuePhrases(private val ctx: Context, private val library: ExerciseLibrary, private val lang: AppLanguage) {
    private val res = ctx.resources
    private fun name(id: String?) = id?.let { library[it]?.name(lang) } ?: ""

    fun phrase(cue: Cue): String? = when (cue) {
        is Cue.SegmentStarted -> segment(cue.segment, cue.next)
        is Cue.Countdown -> cue.secondsLeft.toString()
        is Cue.TimeLeft -> res.getQuantityString(R.plurals.voice_seconds_left, cue.seconds, cue.seconds)
        is Cue.HalfTime -> res.getString(R.string.voice_half_time)
        Cue.Paused -> res.getString(R.string.voice_paused)
        Cue.Resumed -> res.getString(R.string.voice_resumed)
        Cue.Completed -> res.getString(R.string.voice_completed)
        Cue.Cancelled -> res.getString(R.string.voice_cancelled)
    }

    private fun segment(s: Segment, next: Segment?): String? = when (s.kind) {
        SegmentKind.PREPARATION -> res.getString(R.string.voice_prepare, name(s.exerciseId))
        SegmentKind.WARM_UP -> res.getString(R.string.voice_warm_up, name(s.exerciseId))
        SegmentKind.COOL_DOWN -> res.getString(R.string.voice_cool_down, name(s.exerciseId))
        SegmentKind.COUNTDOWN -> null
        SegmentKind.SIDE_SWITCH -> res.getString(R.string.voice_switch_side)
        SegmentKind.REST -> if (next?.exerciseId != null) res.getString(R.string.voice_rest_next, name(next.exerciseId)) else res.getString(R.string.voice_rest)
        SegmentKind.ROUND_REST -> res.getString(R.string.voice_round_rest, s.round)
        SegmentKind.ACTIVE -> buildString {
            if (s.amrapExerciseIds.isNotEmpty()) {
                append(res.getString(R.string.voice_amrap_go)); return@buildString
            }
            append(name(s.exerciseId))
            when (s.side) {
                Side.RIGHT -> append(". ").append(res.getString(R.string.voice_right_side))
                Side.LEFT -> append(". ").append(res.getString(R.string.voice_left_side))
                Side.NONE -> {}
            }
            if (s.targetReps != null) append(". ").append(res.getQuantityString(R.plurals.voice_reps, s.targetReps!!, s.targetReps!!))
            else if (s.durationMs != null) append(". ").append(res.getQuantityString(R.plurals.voice_seconds, (s.durationMs!! / 1000).toInt(), (s.durationMs!! / 1000).toInt()))
            if (s.emomWindow) append(". ").append(res.getString(R.string.voice_emom))
        }
    }

    companion object {
        fun localizedContext(base: Context, lang: AppLanguage): Context {
            val cfg = Configuration(base.resources.configuration)
            cfg.setLocale(Locale.forLanguageTag(lang.code))
            return base.createConfigurationContext(cfg)
        }
    }
}

/**
 * Voice coach on the on-device Android TextToSpeech engine (no paid or network APIs).
 * Falls back to beeps + visual cues when TTS or the language voice is not available.
 * New segment announcements flush the queue, minor cues are dropped while speaking, so phrases never overlap.
 */
class VoiceCoach(private val app: Context, private val library: ExerciseLibrary, private val onFocusLost: () -> Unit) {
    var status: VoiceStatus = VoiceStatus.INITIALIZING
        private set
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var lang: AppLanguage = AppLanguage.RU
    private var settings = AppSettings()
    private var phrases = CuePhrases(app, library, lang)
    private val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var tone: ToneGenerator? = null
    private val utterances = AtomicInteger()
    var onStatusChanged: (VoiceStatus) -> Unit = {}

    private val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) onFocusLost()
    }
    private val focusRequest: AudioFocusRequest? = if (Build.VERSION.SDK_INT >= 26)
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK).setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener(focusListener).build() else null

    fun configure(s: AppSettings) {
        val langChanged = s.language != lang || tts == null
        settings = s
        lang = s.language
        phrases = CuePhrases(CuePhrases.localizedContext(app, lang), library, lang)
        if (!s.voiceEnabled) { setStatus(VoiceStatus.DISABLED); return }
        if (tts == null) {
            setStatus(VoiceStatus.INITIALIZING)
            tts = TextToSpeech(app) { result ->
                ttsReady = result == TextToSpeech.SUCCESS
                if (ttsReady) applyLanguage() else setStatus(VoiceStatus.UNAVAILABLE)
            }.also { t ->
                t.setAudioAttributes(attrs)
                t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { if (utterances.decrementAndGet() <= 0) abandonFocus() }
                    @Deprecated("Deprecated in Java") override fun onError(id: String?) { if (utterances.decrementAndGet() <= 0) abandonFocus() }
                })
            }
        } else if (langChanged && ttsReady) applyLanguage() else if (ttsReady && status == VoiceStatus.DISABLED) applyLanguage()
        tts?.setSpeechRate(s.speechRate)
    }

    private fun applyLanguage() {
        val t = tts ?: return
        val r = t.setLanguage(Locale.forLanguageTag(lang.code))
        setStatus(if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) VoiceStatus.LANGUAGE_MISSING else VoiceStatus.READY)
    }

    private fun setStatus(s: VoiceStatus) { status = s; onStatusChanged(s) }

    fun handle(cue: Cue) {
        val text = phrases.phrase(cue)
        val major = cue is Cue.SegmentStarted || cue is Cue.Completed || cue is Cue.Cancelled || cue is Cue.Paused || cue is Cue.Resumed
        val voiceOk = settings.voiceEnabled && status == VoiceStatus.READY
        if (cue is Cue.Countdown) beep(short = true)
        if (cue is Cue.SegmentStarted && cue.segment.kind == SegmentKind.ACTIVE) beep(short = false)
        if (cue is Cue.Completed) beep(short = false)
        if (!voiceOk) {
            // Fallback: beeps for time cues so the user still hears the structure.
            if (cue is Cue.TimeLeft || cue is Cue.HalfTime) beep(short = true)
            return
        }
        if (text == null) return
        val t = tts ?: return
        if (!major && t.isSpeaking) return
        speak(text, flush = major || cue is Cue.Countdown)
        vibrate(cue)
    }

    fun haptic(cue: Cue) = vibrate(cue)

    private fun speak(text: String, flush: Boolean) {
        val t = tts ?: return
        requestFocus()
        utterances.incrementAndGet()
        val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, settings.volume) }
        if (flush) utterances.set(1)
        t.speak(text, if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, params, "vx-${System.nanoTime()}")
    }

    fun test() {
        speak(app.let { CuePhrases.localizedContext(it, lang) }.getString(R.string.voice_test), flush = true)
        if (status != VoiceStatus.READY) beep(false)
    }

    private fun beep(short: Boolean) {
        if (!settings.beepsEnabled) return
        val g = tone ?: runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, (settings.volume * 100).toInt().coerceIn(10, 100)) }.getOrNull()?.also { tone = it } ?: return
        g.startTone(if (short) ToneGenerator.TONE_PROP_BEEP else ToneGenerator.TONE_PROP_BEEP2, if (short) 120 else 350)
    }

    private fun vibrate(cue: Cue) {
        if (!settings.vibrationEnabled) return
        val ms = when (cue) {
            is Cue.SegmentStarted -> if (cue.segment.kind == SegmentKind.ACTIVE) 180L else 80L
            is Cue.Countdown -> 30L
            Cue.Completed -> 500L
            else -> return
        }
        val v: Vibrator? = if (Build.VERSION.SDK_INT >= 31) (app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        else @Suppress("DEPRECATION") (app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
        if (v?.hasVibrator() == true) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    private fun requestFocus() { focusRequest?.let { audio.requestAudioFocus(it) } }
    private fun abandonFocus() { focusRequest?.let { audio.abandonAudioFocusRequest(it) } }

    fun stopSpeaking() { tts?.stop(); abandonFocus() }

    fun release() {
        tts?.stop(); tts?.shutdown(); tts = null; ttsReady = false
        tone?.release(); tone = null
        abandonFocus()
    }
}
