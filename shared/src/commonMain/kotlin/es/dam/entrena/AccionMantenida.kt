package es.dam.entrena

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Variantes del componente «Acción mantenida» de Figma (Tema 7), con los colores de la app. */
enum class EstadoAccion(val color: Color) {
    INACTIVA(Colores.gris),        // no se detecta nada
    MANTENIENDO(Colores.ambar),    // se detecta: la barra se llena
    HECHA(Colores.verde),          // acción ejecutada
}

/**
 * Componente «Acción mantenida» de Figma: qué gesto o expresión se ve y cuánto falta para que cuente.
 * Propiedades → parámetros: Estado → [estado], Texto → [texto], Progreso → [progreso].
 * El estado se dice con texto además de con color, y es región viva (accesibilidad).
 */
@Composable
fun AccionMantenida(estado: EstadoAccion, texto: String, progreso: Float, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth()
            .background(Colores.superficie, RoundedCornerShape(16.dp))
            .padding(12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(texto, fontSize = Tamanos.APOYO.sp, fontWeight = FontWeight.Bold, color = Colores.texto)
        Box(Modifier.fillMaxWidth().height(12.dp).background(Colores.fondo, RoundedCornerShape(6.dp))) {
            val lleno = if (estado == EstadoAccion.HECHA) 1f else progreso.coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth(lleno).height(12.dp).background(estado.color, RoundedCornerShape(6.dp)))
        }
    }
}
