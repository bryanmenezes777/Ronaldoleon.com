package com.bryan.ia

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class Voice(private val ctx: Context) {
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var rec: SpeechRecognizer? = null
    var onFinished: (() -> Unit)? = null
    var lastError by mutableStateOf<String?>(null)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private var player: MediaPlayer? = null

    init {
        tts = TextToSpeech(ctx) { st ->
            if (st == TextToSpeech.SUCCESS) {
                tts?.language = Locale.forLanguageTag("pt-BR")
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { main.post { onFinished?.invoke() } }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) { main.post { onFinished?.invoke() } }
                })
            }
        }
    }

    private fun speakDevice(clean: String) {
        tts?.setPitch(Settings.pitch)
        tts?.setSpeechRate(Settings.rate)
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "bryan")
    }

    private fun stopAudio() {
        job?.cancel()
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        tts?.stop()
    }

    private fun play(bytes: ByteArray) {
        val f = File(ctx.cacheDir, "tts.mp3")
        f.writeBytes(bytes)
        val mp = MediaPlayer()
        player = mp
        mp.setDataSource(f.path)
        mp.setOnCompletionListener { runCatching { it.release() }; player = null; onFinished?.invoke() }
        mp.setOnErrorListener { m, _, _ -> runCatching { m.release() }; player = null; onFinished?.invoke(); true }
        mp.setOnPreparedListener { it.start() }
        mp.prepareAsync()
    }

    fun speak(text: String) {
        stopAudio()
        val clean = text.replace(Regex("[*_#`>]"), "").take(3500)
        val mode = Settings.voiceMode
        if (mode == "device") { speakDevice(clean); return }
        job = scope.launch {
            try {
                val bytes = ApiTts.synth(clean)
                lastError = null
                play(bytes)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e.message
                speakDevice(clean)
            }
        }
    }

    fun stop() {
        stopAudio()
        rec?.cancel()
    }

    fun listen(onResult: (String) -> Unit, onFail: () -> Unit) {
        main.post {
            if (!SpeechRecognizer.isRecognitionAvailable(ctx)) { onFail(); return@post }
            rec?.destroy()
            val r = SpeechRecognizer.createSpeechRecognizer(ctx)
            rec = r
            r.setRecognitionListener(object : RecognitionListener {
                override fun onResults(b: Bundle?) {
                    val t = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (t.isNullOrBlank()) onFail() else onResult(t)
                }
                override fun onError(e: Int) { onFail() }
                override fun onReadyForSpeech(p: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(v: Float) {}
                override fun onBufferReceived(b: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(b: Bundle?) {}
                override fun onEvent(t: Int, b: Bundle?) {}
            })
            r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            })
        }
    }

    fun shutdown() {
        stopAudio()
        scope.cancel()
        rec?.destroy()
        tts?.shutdown()
    }
}
