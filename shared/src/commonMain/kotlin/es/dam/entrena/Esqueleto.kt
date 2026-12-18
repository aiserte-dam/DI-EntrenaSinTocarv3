package es.dam.entrena

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HUESOS = listOf(
    Parte.HOMBRO_IZQ to Parte.HOMBRO_DER, Parte.CADERA_IZQ to Parte.CADERA_DER,
    Parte.HOMBRO_IZQ to Parte.CADERA_IZQ, Parte.HOMBRO_DER to Parte.CADERA_DER,
    Parte.HOMBRO_IZQ to Parte.CODO_IZQ, Parte.CODO_IZQ to Parte.MUNECA_IZQ,
    Parte.HOMBRO_DER to Parte.CODO_DER, Parte.CODO_DER to Parte.MUNECA_DER,
    Parte.CADERA_IZQ to Parte.RODILLA_IZQ, Parte.RODILLA_IZQ to Parte.TOBILLO_IZQ,
    Parte.CADERA_DER to Parte.RODILLA_DER, Parte.RODILLA_DER to Parte.TOBILLO_DER,
)

/**
 * Cámara con el esqueleto y el Marcador de encuadre encima (Tema 6).
 * El esqueleto cambia de color (estados de diseño del Tema 3): [colorEsqueleto] verde si se está contando,
 * naranja si no. Con el interruptor «Sin cámara» se usa el maniquí (Maniqui.kt) y [alDetectar]
 * recibe la postura igual que si viniera de la cámara. [alGesto] recibe el gesto de la mano (Fase 6).
 */
@Composable
fun CamaraConEsqueleto(
    postura: Postura?,
    colorEsqueleto: Color,
    modifier: Modifier = Modifier,
    alGesto: (Gesto) -> Unit = {},
    alDetectar: (Postura) -> Unit,
) {
    var sinCamara by remember { mutableStateOf(false) }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = sinCamara, onCheckedChange = { sinCamara = it })
            Text("Sin cámara: usar el maniquí", fontSize = 18.sp, color = Colores.textoSuave)
        }
        if (sinCamara) Maniqui(alDetectar, alGesto)

        Box(Modifier.fillMaxWidth().aspectRatio(3f / 4f).background(Color.DarkGray)) {
            // Fase 6: una sola cámara frontal para el cuerpo y la mano.
            if (!sinCamara) CamaraEntrenamiento(Modifier.fillMaxSize(), alDetectar, alGesto)
            Canvas(Modifier.fillMaxSize()) {
                val p = postura ?: return@Canvas
                // De 0..1 a píxeles de la pantalla.
                fun Punto.enPantalla() = Offset(x * size.width, y * size.height)
                for ((a, b) in HUESOS) {
                    val pa = p.visible(a) ?: continue
                    val pb = p.visible(b) ?: continue
                    drawLine(colorEsqueleto, pa.enPantalla(), pb.enPantalla(), strokeWidth = 10f)
                }
                p.puntos.values.filter { it.confianza > 0.6f }.forEach { drawCircle(Color.White, 9f, it.enPantalla()) }
            }
            // Componente de Figma encima de la cámara: le dice al usuario si se le ve bien.
            MarcadorEncuadre(encuadre(postura), Modifier.align(Alignment.TopCenter).padding(8.dp))
        }
    }
}
