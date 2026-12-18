package es.dam.entrena

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// =====================================================================================
// FASE 6 (Tema 7): manos y cara.
// =====================================================================================

/** Lo que devuelve el reconocedor de gestos en cada imagen (Tema 7). */
class Gesto(
    val nombre: String,      // "Thumb_Up", "Open_Palm", "Closed_Fist", "Victory", "Pointing_Up", "Thumb_Down", "ILoveYou" o "None"
    val confianza: Float,    // 0 a 1
)

/** Los 7 gestos que reconoce el modelo, más "None" (ninguno). */
val GESTOS = listOf("None", "Thumb_Up", "Thumb_Down", "Open_Palm", "Closed_Fist", "Victory", "Pointing_Up", "ILoveYou")

/** Nombre en castellano de cada gesto de MediaPipe. */
fun enCastellano(nombre: String) = when (nombre) {
    "Thumb_Up" -> "👍 Pulgar arriba"
    "Thumb_Down" -> "👎 Pulgar abajo"
    "Open_Palm" -> "✋ Palma abierta"
    "Closed_Fist" -> "✊ Puño cerrado"
    "Victory" -> "✌ Victoria"
    "Pointing_Up" -> "☝ Señalar arriba"
    "ILoveYou" -> "🤟 Te quiero"
    else -> "Sin gesto"
}

/** Lo que devuelve el detector de caras en cada imagen (Tema 7). */
class Cara(
    val hayCara: Boolean,
    val sonrisa: Float,      // probabilidad de 0 a 1
    val ojoIzquierdo: Float, // probabilidad de que esté abierto
    val ojoDerecho: Float,
)

/** Un gesto solo se tiene en cuenta si el modelo está bastante seguro (Tema 7, paso 5). */
const val CONFIANZA_GESTO = 0.6f

/** Imágenes seguidas que hay que mantener un gesto para que cuente (Tema 7, paso 2). */
const val IMAGENES_GESTO = 5

/**
 * Mapa de órdenes, columna «Gesto»: pocos gestos y muy distintos entre sí, para no confundirlos.
 * Los demás gestos se ven en pantalla, pero no hacen nada.
 */
val ACCION_DE_GESTO: Map<String, Accion> = mapOf(
    "Open_Palm" to Accion.PAUSA,
    "Thumb_Up" to Accion.SIGUIENTE,
)

/** Sonrisa: más de 0,8 durante 0,8 s es intención; para repetir hay que bajar de 0,3 (histéresis). */
const val SONRISA_MINIMA = 0.8f
const val SONRISA_SOLTAR = 0.3f
const val SONRISA_MS = 800L

/**
 * Convierte un gesto que llega en cada imagen (15–30 veces por segundo) en UNA acción (Tema 7).
 * Reglas: el mismo gesto en [imagenes] imágenes seguidas, y para repetirlo hay que soltarlo antes.
 */
class Estabilizador(private val imagenes: Int = IMAGENES_GESTO) {
    private var candidato = ""
    private var seguidas = 0
    private var yaUsado = false

    /** De 0 a 1: cuánto falta para confirmar el gesto actual. Para la barra de «Acción mantenida». */
    val progreso: Float get() = if (candidato == "None") 0f else (seguidas.toFloat() / imagenes).coerceAtMost(1f)

    /** Devuelve true solo cuando el gesto queda confirmado. */
    fun confirmar(gesto: String): Boolean {
        if (gesto != candidato) { candidato = gesto; seguidas = 0; yaUsado = false }
        seguidas++
        if (seguidas >= imagenes && !yaUsado && gesto != "None") { yaUsado = true; return true }
        return false
    }
}

/**
 * Cámara FRONTAL del Entrenamiento. Una sola cámara para todo: en cada imagen se busca
 * el cuerpo (postura, Tema 6) y la mano (gesto, Tema 7), y se entregan los dos resultados.
 * Android: CameraX + ML Kit Pose + MediaPipe Gesture Recognizer. Escritorio: cámara web + OpenCV.
 */
@Composable
expect fun CamaraEntrenamiento(modifier: Modifier, alPostura: (Postura) -> Unit, alGesto: (Gesto) -> Unit)

/** Cámara FRONTAL que mira la cara (sonrisa) en el Resumen. Android: ML Kit Face Detection. */
@Composable
expect fun CamaraCara(modifier: Modifier, alDetectar: (Cara) -> Unit)
