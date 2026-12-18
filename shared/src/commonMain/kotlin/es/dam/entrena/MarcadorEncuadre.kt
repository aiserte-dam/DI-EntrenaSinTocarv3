package es.dam.entrena

import androidx.compose.foundation.background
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

/** Variantes del componente «Marcador de encuadre» de Figma (propiedad Estado). Icono + color + texto. */
enum class Encuadre(val icono: String, val texto: String, val color: Color) {
    SIN_PERSONA("✖", "No te veo: ponte delante de la cámara", Colores.rojo),
    PARCIAL("↔", "Aléjate: necesito verte de la cabeza a los pies", Colores.ambar),
    CORRECTO("✔", "Te veo bien", Colores.verde),
}

/** Decide la variante a partir de la postura (Tema 6). */
fun encuadre(p: Postura?): Encuadre {
    if (p == null || p.puntos.values.none { it.confianza > 0.6f }) return Encuadre.SIN_PERSONA
    val necesarias = listOf(Parte.HOMBRO_IZQ, Parte.HOMBRO_DER, Parte.CADERA_IZQ, Parte.CADERA_DER, Parte.TOBILLO_IZQ, Parte.TOBILLO_DER)
    return if (necesarias.all { p.visible(it) != null }) Encuadre.CORRECTO else Encuadre.PARCIAL
}

/** Componente «Marcador de encuadre»: una pastilla de color con icono e instrucción. Región viva. */
@Composable
fun MarcadorEncuadre(encuadre: Encuadre, modifier: Modifier = Modifier) {
    Text(
        "${encuadre.icono}  ${encuadre.texto}",
        modifier = modifier
            .background(encuadre.color, RoundedCornerShape(50))
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        color = Color.White,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
    )
}
