package es.dam.entrena

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import java.util.Locale

/**
 * Reconocedor de Android (Tema 5) con ESCUCHA CONTINUA.
 * SpeechRecognizer escucha una frase y se para; aquí, al acabar cada frase (o si no oye nada),
 * se vuelve a lanzar solo, hasta que se llama a parar(). El permiso se pide en Inicio (Tarjeta de permiso).
 */
private class ReconocedorAndroid(private val context: Context) : Reconocedor {
    override var estado by mutableStateOf(EstadoVoz.PARADO)
    override var error by mutableStateOf<String?>(null)
    override var latenciaMs by mutableStateOf<Long?>(null)

    /** El reconocedor del sistema. Es null si el móvil no tiene ninguno (p. ej. emulador sin Google Play). */
    val sistema: SpeechRecognizer? =
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null

    private val principal = Handler(Looper.getMainLooper())   // SpeechRecognizer solo se usa en el hilo principal
    private var activo = false
    private var alOir: (List<String>) -> Unit = {}
    private var finDeVozMs = 0L

    // Qué queremos que escuche: habla libre, en español, con hasta 5 alternativas.
    private val peticion = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES")
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)     // si el móvil tiene el modelo, sin Internet
    }

    init {
        sistema?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { estado = EstadoVoz.ESCUCHANDO; error = null }
            override fun onEndOfSpeech() { estado = EstadoVoz.PROCESANDO; finDeVozMs = SystemClock.elapsedRealtime() }
            override fun onResults(results: Bundle?) {
                latenciaMs = SystemClock.elapsedRealtime() - finDeVozMs
                estado = EstadoVoz.ESCUCHANDO
                val frases = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: arrayListOf()
                if (activo) alOir(frases)                           // TODAS las alternativas, no solo la primera
                relanzar()
            }
            override fun onError(codigo: Int) {
                estado = EstadoVoz.ESCUCHANDO
                when (codigo) {
                    // No ha oído nada: no es un fallo, se vuelve a escuchar.
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> relanzar()
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY, SpeechRecognizer.ERROR_CLIENT -> { sistema?.cancel(); relanzar(500) }
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                        error = "Sin conexión: el reconocedor de este móvil necesita Internet. Usa los botones."
                        relanzar(3000)
                    }
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        error = "Falta el permiso de micrófono: dalo en Inicio. Mientras, usa los botones."
                        relanzar(3000)
                    }
                    else -> { error = "El reconocedor ha fallado (código $codigo)"; relanzar(1000) }
                }
            }
            // Momentos que esta app no usa, pero que la interfaz obliga a escribir.
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    override fun empezar(alOir: (List<String>) -> Unit) {
        this.alOir = alOir
        if (activo) return
        activo = true
        lanzar()
    }

    override fun parar() {
        activo = false
        principal.removeCallbacksAndMessages(null)
        sistema?.cancel()
        estado = EstadoVoz.PARADO
    }

    private fun lanzar() {
        if (!activo) return
        if (sistema == null) {
            error = "Este dispositivo no tiene reconocimiento de voz. Usa los botones."
            return
        }
        val tienePermiso = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!tienePermiso) {
            error = "Sin permiso de micrófono no te oigo: dalo en Inicio. Mientras, usa los botones."
            relanzar(2000)                                          // se vuelve a mirar por si lo conceden
            return
        }
        sistema.startListening(peticion)
    }

    private fun relanzar(esperaMs: Long = 100) {
        if (activo) principal.postDelayed({ lanzar() }, esperaMs)
    }

    fun destruir() { parar(); sistema?.destroy() }
}

@Composable
actual fun rememberReconocedor(): Reconocedor {
    val context = LocalContext.current
    val reconocedor = remember { ReconocedorAndroid(context) }
    // Al salir de la app se suelta el micrófono.
    DisposableEffect(Unit) { onDispose { reconocedor.destruir() } }
    return reconocedor
}

/** Texto a voz de Android. Sabe cuándo está hablando para que la app no se tome en serio a sí misma. */
private class HablanteAndroid(context: Context) : Hablante {
    @Volatile private var hablando = false
    @Volatile private var terminoMs = 0L
    private lateinit var tts: TextToSpeech

    init {
        // Cuando el motor de voz está listo, se le pone el idioma español.
        tts = TextToSpeech(context) { ok ->
            if (ok == TextToSpeech.SUCCESS) tts.language = Locale.forLanguageTag("es-ES")
        }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { hablando = true }
            override fun onDone(id: String?) { hablando = false; terminoMs = SystemClock.elapsedRealtime() }
            @Deprecated("Obligatorio en versiones antiguas de Android")
            override fun onError(id: String?) { hablando = false; terminoMs = SystemClock.elapsedRealtime() }
        })
    }

    override fun decir(texto: String) {
        hablando = true
        // QUEUE_FLUSH: si estaba diciendo otra cosa, la corta y dice esta.
        tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "frase")
    }

    override val ocupado: Boolean get() = hablando || SystemClock.elapsedRealtime() - terminoMs < 1200

    fun cerrar() = tts.shutdown()
}

@Composable
actual fun rememberHablante(): Hablante {
    val context = LocalContext.current
    val hablante = remember { HablanteAndroid(context) }
    DisposableEffect(Unit) { onDispose { hablante.cerrar() } }
    return hablante
}
