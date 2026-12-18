package es.dam.entrena

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.vosk.LibVosk
import org.vosk.LogLevel
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.util.concurrent.Executors
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.swing.SwingUtilities
import kotlin.concurrent.thread

/** Dónde deja Gradle el modelo de español de Vosk (lo descarga la primera vez que compilas desktopApp). */
private val CARPETA_MODELO = File(System.getProperty("user.home"), ".vosk/vosk-model-small-es-0.42")

/** El modelo tarda un par de segundos en cargarse: se carga una sola vez. */
private val modelo: Model by lazy {
    LibVosk.setLogLevel(LogLevel.WARNINGS)
    Model(CARPETA_MODELO.path)
}

/**
 * GRAMÁTICA: a Vosk se le dice qué palabras puede oír (las órdenes y sus sinónimos, con tildes, como
 * están en su diccionario) y «[unk]» para todo lo demás. Así acierta mucho más con las órdenes
 * y lo que no es una orden llega como «[unk]» → «No te he entendido».
 */
private val GRAMATICA: String = run {
    val palabras = listOf(
        "empezar", "sigue", "empieza", "comenzar", "comienza", "seguir", "continuar", "continúa", "reanudar", "vamos", "adelante",
        "pausa", "para", "parar", "espera", "detente", "alto", "descanso",
        "siguiente", "próximo", "salta", "saltar", "otro",
        "terminar", "termina", "acabar", "acaba", "finalizar", "fin",
        "ayuda", "ayúdame", "comandos", "órdenes",
        "favorito", "favorita", "guardar", "guarda", "me gusta",
        "colocar", "coloca", "quitar", "quita",   // Fase 7: Zona RA
    )
    (palabras + "[unk]").joinToString(",", "[", "]") { "\"$it\"" }
}

/** Vosk devuelve JSON. Con alternativas: {"alternatives":[{"confidence":..,"text":"pausa"}, ...]}. */
private fun textosDe(json: String): List<String> =
    Regex("\"text\"\\s*:\\s*\"([^\"]*)\"").findAll(json).map { it.groupValues[1] }.toList()

private fun parcialDe(json: String): String =
    Regex("\"partial\"\\s*:\\s*\"([^\"]*)\"").find(json)?.groupValues?.get(1) ?: ""

/**
 * Reconocedor de escritorio: Vosk + micrófono, sin Internet, con ESCUCHA CONTINUA.
 * Un hilo lee el micrófono sin parar; cada vez que Vosk detecta un silencio después de hablar,
 * entrega la frase (con sus alternativas) y sigue escuchando.
 */
private class ReconocedorEscritorio : Reconocedor {
    override var estado by mutableStateOf(EstadoVoz.PARADO)
    override var error by mutableStateOf<String?>(null)
    override var latenciaMs by mutableStateOf<Long?>(null)
    @Volatile private var activo = false
    @Volatile private var alOir: (List<String>) -> Unit = {}

    override fun empezar(alOir: (List<String>) -> Unit) {
        this.alOir = alOir
        if (activo) return
        if (!CARPETA_MODELO.exists()) {
            error = "Falta el modelo de voz en ${CARPETA_MODELO.path}. Compila desktopApp con Internet una vez."
            return
        }
        activo = true
        estado = EstadoVoz.ESCUCHANDO
        thread(isDaemon = true, name = "voz") { bucle() }   // otro hilo: la ventana no se congela
    }

    override fun parar() {
        activo = false
        estado = EstadoVoz.PARADO
    }

    private fun bucle() {
        try {
            val formato = AudioFormat(16000f, 16, 1, true, false)   // 16 kHz, mono: lo que pide Vosk
            val micro = AudioSystem.getTargetDataLine(formato).apply { open(formato); start() }
            Recognizer(modelo, 16000f, GRAMATICA).use { rec ->
                rec.setMaxAlternatives(3)
                val trozo = ByteArray(4096)
                var ultimoParcial = ""
                var ultimoCambioMs = System.currentTimeMillis()
                while (activo) {
                    val n = micro.read(trozo, 0, trozo.size)
                    if (n <= 0) continue
                    if (rec.acceptWaveForm(trozo, n)) {                 // true = silencio después de hablar
                        val textos = textosDe(rec.result).filter { it.isNotBlank() }
                        val latencia = System.currentTimeMillis() - ultimoCambioMs
                        ultimoParcial = ""
                        if (textos.isNotEmpty()) SwingUtilities.invokeLater {
                            latenciaMs = latencia
                            estado = EstadoVoz.ESCUCHANDO
                            if (activo) alOir(textos)
                        } else SwingUtilities.invokeLater { estado = EstadoVoz.ESCUCHANDO }
                    } else {
                        // Mientras hablas, Vosk da un resultado parcial: es el momento «Pensando…».
                        val parcial = parcialDe(rec.partialResult)
                        if (parcial != ultimoParcial) {
                            ultimoParcial = parcial
                            ultimoCambioMs = System.currentTimeMillis()
                            if (parcial.isNotBlank()) SwingUtilities.invokeLater { estado = EstadoVoz.PROCESANDO }
                        }
                    }
                }
            }
            micro.stop(); micro.close()
        } catch (e: Exception) {
            // Sin micrófono, o lo está usando otra aplicación.
            SwingUtilities.invokeLater { estado = EstadoVoz.PARADO; error = "No puedo usar el micrófono: ${e.message}. Usa los botones." }
            activo = false
        }
    }
}

@Composable
actual fun rememberReconocedor(): Reconocedor {
    val r = remember { ReconocedorEscritorio() }
    DisposableEffect(Unit) { onDispose { r.parar() } }
    return r
}

/** La app habla con la voz del sistema operativo, de una en una frase y cortando la anterior. */
private class HablanteEscritorio : Hablante {
    private val cola = Executors.newSingleThreadExecutor { Thread(it, "habla").apply { isDaemon = true } }
    @Volatile private var proceso: Process? = null
    @Volatile private var hablando = false
    @Volatile private var terminoMs = 0L

    override fun decir(texto: String) {
        hablando = true
        proceso?.destroy()                                     // como QUEUE_FLUSH en Android
        cola.execute {
            val so = System.getProperty("os.name").lowercase()
            val orden = when {
                so.contains("win") -> listOf(
                    "powershell", "-NoProfile", "-Command",
                    "Add-Type -AssemblyName System.Speech; " +
                        "(New-Object System.Speech.Synthesis.SpeechSynthesizer).Speak('${texto.replace("'", "")}')",
                )
                so.contains("mac") -> listOf("say", "-v", "Monica", texto)
                else -> listOf("espeak-ng", "-v", "es", texto)          // Linux: sudo apt install espeak-ng
            }
            runCatching {
                hablando = true
                val p = ProcessBuilder(orden).start()
                proceso = p
                p.waitFor()
            }
            hablando = false
            terminoMs = System.currentTimeMillis()
        }
    }

    override val ocupado: Boolean get() = hablando || System.currentTimeMillis() - terminoMs < 1200
}

@Composable
actual fun rememberHablante(): Hablante = remember { HablanteEscritorio() }
