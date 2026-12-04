package com.gai.assistant.speech

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.gai.assistant.R
import com.gai.assistant.util.toast
import java.util.Locale

/** Inline speech-to-text with live partial results and a mic level for animation. */
@Stable
class SpeechController(
    private val context: Context,
    private val onFailure: (Int) -> Unit,
) : RecognitionListener {

    var listening by mutableStateOf(false)
        private set
    var partial by mutableStateOf("")
        private set
    var level by mutableFloatStateOf(0f)
        private set

    private var recognizer: SpeechRecognizer? = null
    private var callback: ((String) -> Unit)? = null
    private var delivered = false
    /** The user pressed stop: an empty result means "cancelled", not "didn't hear you". */
    private var stopRequested = false
    /** Dropped via [cancel]: ignore any late callbacks from this session. */
    private var cancelled = false

    val available: Boolean get() = SpeechRecognizer.isRecognitionAvailable(context)

    fun start(locale: Locale, autoDetect: List<String>, onResult: (String) -> Unit) {
        val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also {
            it.setRecognitionListener(this)
            recognizer = it
        }
        callback = onResult
        delivered = false
        stopRequested = false
        cancelled = false
        partial = ""
        level = 0f
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putVoiceLanguage(locale, autoDetect)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        listening = true
        try {
            r.startListening(intent)
        } catch (e: Exception) {
            listening = false
            onFailure(R.string.voice_error)
        }
    }

    /** Stop button: finish now and keep whatever was heard so far. */
    fun stop() {
        stopRequested = true
        recognizer?.stopListening()
    }

    /** Throw the session away silently, e.g. because the user started typing instead. */
    fun cancel() {
        if (!listening) return
        cancelled = true
        recognizer?.cancel()
        listening = false
        level = 0f
        partial = ""
    }

    fun destroy() {
        recognizer?.destroy()
        recognizer = null
        listening = false
    }

    private fun deliver(text: String?) {
        listening = false
        level = 0f
        val t = text?.trim().orEmpty()
        if (!delivered && t.isNotEmpty()) {
            delivered = true
            partial = ""
            callback?.invoke(t)
        }
    }

    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {
        level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
    }
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {
        level = 0f
    }

    override fun onError(error: Int) {
        if (cancelled) return
        val heard = partial
        deliver(heard)
        if (heard.isBlank()) {
            partial = ""
            when {
                stopRequested && error != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    onFailure(R.string.voice_cancelled)
                else -> when (error) {
                    SpeechRecognizer.ERROR_CLIENT -> Unit
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> onFailure(R.string.voice_no_match)
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> onFailure(R.string.voice_permission_denied)
                    else -> onFailure(R.string.voice_error)
                }
            }
        }
    }

    override fun onResults(results: Bundle?) {
        if (cancelled) return
        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: partial
        if (stopRequested && text.isBlank() && !delivered) {
            listening = false
            level = 0f
            onFailure(R.string.voice_cancelled)
            return
        }
        deliver(text)
    }

    override fun onPartialResults(partialResults: Bundle?) {
        if (cancelled) return
        partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull()
            ?.takeIf { it.isNotBlank() }
            ?.let { partial = it }
    }

    override fun onEvent(eventType: Int, params: Bundle?) {}
}

@Stable
class VoiceInput(val controller: SpeechController, val toggle: () -> Unit)

/**
 * Mic permission + inline recognizer, falling back to the system speech dialog
 * when no recognition service is bound.
 */
@Composable
fun rememberVoiceInput(language: String = "", onResult: (String) -> Unit): VoiceInput {
    val context = LocalContext.current
    val latestResult by rememberUpdatedState(onResult)
    // NOT the app's UI language: you can use the app in English and still speak Russian.
    val locale by rememberUpdatedState(voiceLocale(language))
    val autoDetect by rememberUpdatedState(if (language.isBlank()) phoneLanguages() else emptyList())

    val controller = remember {
        SpeechController(context.applicationContext) { msg -> context.toast(msg) }
    }
    DisposableEffect(controller) { onDispose { controller.destroy() } }

    val fallback = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            ?.takeIf { it.isNotBlank() }
            ?.let { latestResult(it) }
    }

    val start: () -> Unit = remember(controller) {
        fun() {
            if (controller.available) {
                controller.start(locale, autoDetect) { latestResult(it) }
            } else {
                try {
                    fallback.launch(
                        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            .apply { putVoiceLanguage(locale, autoDetect) }
                    )
                } catch (e: ActivityNotFoundException) {
                    context.toast(R.string.voice_error)
                }
            }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) start() else context.toast(R.string.voice_permission_denied)
    }

    val toggle: () -> Unit = remember(controller) {
        fun() {
            when {
                controller.listening -> controller.stop()
                !controller.available -> start()
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED -> start()
                else -> permission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }
    return remember(controller) { VoiceInput(controller, toggle) }
}

/** Phone (system) languages in preference order, e.g. [ru-RU, en-US]. Ignores the in-app language. */
fun phoneLanguages(): List<String> {
    val list = android.content.res.Resources.getSystem().configuration.locales
    return List(list.size()) { list[it].toLanguageTag() }.distinct()
}

/** "" = the phone's first language; otherwise the chosen tag. */
fun voiceLocale(language: String): Locale =
    if (language.isBlank()) android.content.res.Resources.getSystem().configuration.locales[0] ?: Locale.getDefault()
    else Locale.forLanguageTag(language)

/**
 * Sets the recognition language. With automatic language and several phone languages, Android 14+
 * recognizers (Google's included) may also detect and switch between those languages.
 */
private fun Intent.putVoiceLanguage(locale: Locale, autoDetect: List<String>) {
    val tag = locale.toLanguageTag()
    putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, tag)
    putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
    if (android.os.Build.VERSION.SDK_INT >= 34 && autoDetect.size > 1) {
        val langs = ArrayList(autoDetect)
        putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_DETECTION, true)
        putStringArrayListExtra(RecognizerIntent.EXTRA_LANGUAGE_DETECTION_ALLOWED_LANGUAGES, langs)
        putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH, RecognizerIntent.LANGUAGE_SWITCH_BALANCED)
        putStringArrayListExtra(RecognizerIntent.EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES, langs)
    }
}
