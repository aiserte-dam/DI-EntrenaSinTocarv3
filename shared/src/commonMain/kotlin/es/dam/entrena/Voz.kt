package es.dam.entrena

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/** Los momentos del micrófono (Tema 5). */
enum class EstadoVoz { PARADO, ESCUCHANDO, PROCESANDO }

/**
 * Convierte voz en texto. Tema 5, ampliado a ESCUCHA CONTINUA (rúbrica c, 7-10):
 * se llama una vez a [empezar] y la app escucha sin pulsar nada hasta [parar].
 *   Android    → SpeechRecognizer del móvil, que se relanza solo tras cada frase.
 *   Escritorio → Vosk en un hilo que lee el micrófono sin parar.
 */
interface Reconocedor {
    val estado: EstadoVoz
    /** Motivo si algo va mal (sin permiso, sin micrófono, sin Internet...). Si no, null. */
    val error: String?
    /** Medida para el informe: ms desde que acabas de hablar hasta que llega el texto. */
    val latenciaMs: Long?
    /** Escucha sin parar. Cada frase llega como lista de ALTERNATIVAS, de más a menos probable. */
    fun empezar(alOir: (alternativas: List<String>) -> Unit)
    fun parar()
}

/** Convierte texto en voz: la app contesta hablando. */
interface Hablante {
    fun decir(texto: String)
    /** true mientras habla y un momento después: lo que se oiga entonces puede ser la propia app. */
    val ocupado: Boolean
}

@Composable
expect fun rememberReconocedor(): Reconocedor

@Composable
expect fun rememberHablante(): Hablante

/**
 * Une el reconocedor con las órdenes: escucha mientras [activa] sea true, interpreta cada frase
 * y entrega la acción a [alOrden] (que la manda a ControlEntrenamiento con origen VOZ).
 * También decide qué variante del Indicador de voz se ve en cada momento.
 */
class EscuchaOrdenes {
    var variante by mutableStateOf(VarianteVoz.INACTIVO)
        internal set
    /** Texto de la variante: la orden entendida o lo que se ha oído. */
    var detalle by mutableStateOf("")
        internal set
    var error by mutableStateOf<String?>(null)
        internal set
    var latenciaMs by mutableStateOf<Long?>(null)
        internal set
    /** Para el campo de orden escrita (pruebas sin micrófono). Lo rellena rememberEscuchaOrdenes. */
    var procesar: (List<String>) -> Unit = {}
        internal set

    internal var temporal: VarianteVoz? = null
    internal var temporalHasta = 0L
    internal var ultimoNoEntendidoHablado = -10_000L
}

@Composable
fun rememberEscuchaOrdenes(
    reconocedor: Reconocedor,
    hablante: Hablante,
    activa: Boolean,
    ahora: () -> Long,
    alOrden: (Accion) -> Unit,
): EscuchaOrdenes {
    val e = remember { EscuchaOrdenes() }
    val avisar by rememberUpdatedState(alOrden)
    val escuchando by rememberUpdatedState(activa)

    e.procesar = procesar@{ alternativas ->
        val utiles = alternativas.map { it.trim() }.filter { it.isNotEmpty() }
        if (utiles.isEmpty()) return@procesar
        val accion = interpretar(utiles)
        if (accion != null) {
            // Ninguna frase de la app contiene una orden (requisito 5): si hay orden, la ha dicho el usuario,
            // aunque la app estuviera hablando en ese momento.
            e.temporal = VarianteVoz.RECONOCIDO; e.detalle = accion.nombre
            e.temporalHasta = ahora() + 1500
            avisar(accion)
        } else if (!hablante.ocupado) {
            // Sin orden y con la app callada: el usuario ha dicho algo que no es una orden.
            // (Si la app estaba hablando, lo más probable es que se haya oído a sí misma: se ignora.)
            e.temporal = VarianteVoz.NO_ENTENDIDO; e.detalle = utiles.first()
            e.temporalHasta = ahora() + 2500
            if (ahora() - e.ultimoNoEntendidoHablado > 4000) {      // no repetirlo en bucle con el ruido
                e.ultimoNoEntendidoHablado = ahora()
                hablante.decir(Frases.NO_ENTENDIDO)
            }
        }
    }

    // Escucha continua: empieza al entrar en la pantalla y se para al salir.
    DisposableEffect(activa) {
        if (activa) reconocedor.empezar { e.procesar(it) }
        onDispose { reconocedor.parar() }
    }

    // Variante del indicador: la temporal (reconocido / no entendido) durante un momento; si no, la del micro.
    LaunchedEffect(Unit) {
        while (true) {
            val t = e.temporal
            e.variante = when {
                t != null && ahora() < e.temporalHasta -> t
                !escuchando || reconocedor.error != null -> VarianteVoz.INACTIVO
                reconocedor.estado == EstadoVoz.PROCESANDO -> VarianteVoz.PROCESANDO
                reconocedor.estado == EstadoVoz.ESCUCHANDO -> VarianteVoz.ESCUCHANDO
                else -> VarianteVoz.INACTIVO
            }
            e.error = reconocedor.error
            e.latenciaMs = reconocedor.latenciaMs
            delay(100)
        }
    }
    return e
}
