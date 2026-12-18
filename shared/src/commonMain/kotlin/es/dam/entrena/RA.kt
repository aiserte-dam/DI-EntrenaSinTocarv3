package es.dam.entrena

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.White
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

// =====================================================================================
// FASE 7 (Tema 8): Zona RA con distancia.
// =====================================================================================

/** Lo que la escena de RA cuenta a la pantalla (y a ControlEntrenamiento). */
class EstadoRA(
    val sueloEncontrado: Boolean = false,
    val colocado: Boolean = false,
    val distanciaM: Float? = null,   // del móvil a la esterilla, en metros
    val aviso: String? = null,       // poca luz, movimiento brusco…
)

/** Qué tiene que hacer el usuario para que se encuentre el suelo. Cambia entre móvil y escritorio. */
expect val comoBuscar: String

/** Qué tiene que hacer el usuario para colocar la esterilla. */
expect val comoColocar: String

/** "Compatible", "No compatible" o "Hay que instalar los servicios de RA". */
@Composable
expect fun compatibilidadRA(): String

/**
 * Escena de RA con la cámara TRASERA (en el ordenador, la cámara web sin espejo).
 * Las órdenes de colocar y quitar NO se deciden aquí: llegan a ControlEntrenamiento (voz, toque o botón)
 * y la escena solo obedece cuando cambian los contadores.
 * @param colocar cada vez que cambia, se coloca la esterilla (donde se tocó o, si no, en el centro).
 * @param quitar cada vez que cambia, se quita la esterilla.
 * @param alTocar el usuario ha tocado la escena (toque en el suelo): la pantalla lo manda como orden COLOCAR.
 */
@Composable
expect fun EscenaRA(modifier: Modifier, colocar: Int, quitar: Int, alTocar: () -> Unit, alCambiar: (EstadoRA) -> Unit)

/** Variantes del componente «Instrucción de RA» de Figma: una por fase. Colores de la app (texto blanco, contraste AA). */
enum class FaseRA(val icono: String, val fondo: Color) {
    BUSCANDO("📱", Colores.ambar),    // aún no hay suelo: hay que mover el dispositivo
    LISTO("👆", Colores.azul),        // hay suelo: ya se puede colocar
    COLOCADO("✅", Colores.verde),    // la esterilla está en su sitio
    PROBLEMA("⚠", Colores.rojo),      // poca luz, movimiento brusco…
}

/** En qué fase está la experiencia de RA. El aviso de un problema tiene prioridad sobre todo lo demás. */
fun faseRA(estado: EstadoRA): FaseRA = when {
    estado.aviso != null -> FaseRA.PROBLEMA
    estado.colocado -> FaseRA.COLOCADO
    estado.sueloEncontrado -> FaseRA.LISTO
    else -> FaseRA.BUSCANDO
}

/** Consejo para que la cámara frontal vea el cuerpo entero al entrenar sobre la esterilla. */
fun consejo(metros: Float) = when {
    metros < 1.8f -> "Demasiado cerca"
    metros <= 3.2f -> "Distancia buena para entrenar"
    else -> "Demasiado lejos"
}

/** 2.345 → "2,3". Con una cifra decimal basta: la medida tiene un error de varios centímetros. */
fun metrosConComa(d: Float): String {
    val decimas = (d * 10).roundToInt()
    return "${decimas / 10},${decimas % 10}"
}

/** Texto de la instrucción en cada fase (con la distancia cuando la esterilla está colocada). */
fun textoInstruccion(estado: EstadoRA): String {
    val d = estado.distanciaM
    return when (faseRA(estado)) {
        FaseRA.PROBLEMA -> estado.aviso!!
        FaseRA.BUSCANDO -> comoBuscar
        FaseRA.LISTO -> "$comoColocar, o di «colocar»"
        FaseRA.COLOCADO -> if (d != null) "${metrosConComa(d)} m · ${consejo(d)}" else "Esterilla colocada"
    }
}

/**
 * Componente «Instrucción de RA» de Figma: icono + instrucción corta que dice QUÉ HACER en cada fase.
 * Color y texto (no solo color) y región viva: el lector de pantalla la lee al cambiar.
 */
@Composable
fun InstruccionRA(fase: FaseRA, texto: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth()
            .background(fase.fondo, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(fase.icono, fontSize = 28.sp)
        Text(texto, color = White, fontSize = Tamanos.APOYO.sp, fontWeight = FontWeight.Bold)
    }
}
