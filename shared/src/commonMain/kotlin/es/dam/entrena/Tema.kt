package es.dam.entrena

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Variables de color de Figma (colección «Entrena»). Fondo oscuro y texto claro:
 * a 2-3 m se lee mejor y todos los pares texto/fondo pasan el nivel AA de contraste.
 */
object Colores {
    val fondo = Color(0xFF0F1418)
    val superficie = Color(0xFF1E262D)
    val texto = Color(0xFFFFFFFF)
    val textoSuave = Color(0xFFC7D0D8)
    val verde = Color(0xFF1B8A5A)       // correcto / reconocido
    val azul = Color(0xFF1565C0)        // escuchando
    val ambar = Color(0xFFB26A00)       // procesando / aviso
    val rojo = Color(0xFFC62828)        // error / no entendido
    val rojoClaro = Color(0xFFFF8A80)
    val gris = Color(0xFF5F6B75)        // inactivo
    val acento = Color(0xFF4DD0E1)      // botón principal y esqueleto
    val amarilloTexto = Color(0xFFFFD54F)
}

/** Tamaños de Figma para leer a distancia (1 px de Figma = 1 sp). */
object Tamanos {
    const val CONTADOR = 120          // el número grande
    const val TITULO = 40             // ejercicio actual
    const val ANUNCIO = 28
    const val APOYO = 22              // textos de apoyo: 20 o más
    const val BOTON_ALTO = 64         // botones de 56 dp o más
}

@Composable
fun TemaEntrena(contenido: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(
        primary = Colores.acento,
        onPrimary = Colores.fondo,
        secondary = Colores.ambar,
        background = Colores.fondo,
        surface = Colores.fondo,
        surfaceVariant = Colores.superficie,
        onBackground = Colores.texto,
        onSurface = Colores.texto,
        error = Colores.rojo,
    ),
    content = contenido,
)
