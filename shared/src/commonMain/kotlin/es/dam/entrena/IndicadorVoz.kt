package es.dam.entrena

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Variantes del componente «Indicador de voz» de Figma (propiedad Estado).
 * Cada variante = color + icono + texto: el estado no depende solo del color (accesibilidad).
 */
enum class VarianteVoz(val color: Color, val icono: String, val texto: String) {
    INACTIVO(Colores.gris, "🎤", "Micrófono apagado"),
    ESCUCHANDO(Colores.azul, "🎤", "Te escucho…"),
    PROCESANDO(Colores.ambar, "⏳", "Pensando…"),
    RECONOCIDO(Colores.verde, "✔", "Entendido:"),
    NO_ENTENDIDO(Colores.rojo, "✖", "No te he entendido. Prueba: «pausa»"),
}

/**
 * Componente «Indicador de voz» de Figma.
 * Propiedades de Figma → parámetros: Estado → [variante], Texto → [detalle].
 * Es una región viva: el lector de pantalla anuncia cada cambio.
 */
@Composable
fun IndicadorVoz(variante: VarianteVoz, detalle: String = "", error: String? = null, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth()
            .background(Colores.superficie, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).background(variante.color, CircleShape), contentAlignment = Alignment.Center) {
                Text(variante.icono, fontSize = 20.sp, color = Color.White)
            }
            val texto = when (variante) {
                VarianteVoz.RECONOCIDO -> "${variante.texto} ${detalle}"
                VarianteVoz.NO_ENTENDIDO -> if (detalle.isBlank()) variante.texto else "«$detalle»: ${variante.texto.lowercase()}"
                else -> variante.texto
            }
            Text(texto, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Colores.texto)
        }
        if (error != null) Text(error, fontSize = 20.sp, color = Colores.rojoClaro)
    }
}
