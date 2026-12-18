package es.dam.entrena

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Pantalla INICIO: permisos con la Tarjeta de permiso, elección de rutina y acceso a la Zona RA. */
@Composable
fun PantallaInicio(rutina: Rutina, favoritas: List<Rutina>, alElegir: (Rutina) -> Unit, alZonaRA: () -> Unit, alEmpezar: () -> Unit) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 640.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Entrena sin tocar", fontSize = Tamanos.TITULO.sp, fontWeight = FontWeight.Bold)
            Text(
                "Apoya el dispositivo a 2-3 metros. La app cuenta tus sentadillas y zancadas y obedece a tu voz " +
                    "y a tu postura. Todo se puede hacer también con los botones.",
                fontSize = 20.sp, color = Colores.textoSuave,
            )

            Text("1. Permisos", fontSize = Tamanos.ANUNCIO.sp, fontWeight = FontWeight.Bold)
            TarjetaDe(Recurso.CAMARA)
            TarjetaDe(Recurso.MICROFONO)

            Text("2. Elige rutina", fontSize = Tamanos.ANUNCIO.sp, fontWeight = FontWeight.Bold)
            Rutina.entries.forEach { r ->
                val elegida = r == rutina
                Row(
                    Modifier.fillMaxWidth()
                        .background(Colores.superficie, RoundedCornerShape(16.dp))
                        .border(3.dp, if (elegida) Colores.acento else Color.Transparent, RoundedCornerShape(16.dp))
                        .selectable(selected = elegida, role = Role.RadioButton) { alElegir(r) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioButton(selected = elegida, onClick = null)
                    Column(Modifier.weight(1f)) {
                        Text(
                            r.nombre + if (r in favoritas) "  ★ favorita" else "",
                            fontSize = 24.sp, fontWeight = FontWeight.Bold,
                        )
                        Text(r.ejercicios.joinToString(" · ") { "${it.tipo.nombre} ${it.objetivo}" }, fontSize = 18.sp, color = Colores.textoSuave)
                    }
                }
            }

            // Fase 7: acceso a la Zona RA (cámara trasera) para colocar la esterilla y medir la distancia.
            Text("3. Zona RA (recomendado)", fontSize = Tamanos.ANUNCIO.sp, fontWeight = FontWeight.Bold)
            Text("Coloca una esterilla virtual en el suelo con la cámara trasera y comprueba que el móvil está a 2–3 m.",
                fontSize = 20.sp, color = Colores.textoSuave)
            Row { BotonSecundario("📐 Zona RA: colocar la esterilla", alZonaRA) }

            Row { BotonGrande("▶  Ir a entrenar", alPulsar = alEmpezar) }
        }
    }
}
