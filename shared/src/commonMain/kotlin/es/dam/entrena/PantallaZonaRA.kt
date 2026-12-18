package es.dam.entrena

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Pantalla ZONA RA (Fase 7, Tema 8): con la cámara TRASERA se coloca una esterilla virtual en el suelo
 * y se ve a cuántos metros está el móvil. Colocar y quitar llegan a ControlEntrenamiento como órdenes
 * (voz «colocar» / «quitar», toque en el suelo o botones) y la escena obedece a sus contadores.
 */
@Composable
fun PantallaZonaRA(c: ControlEntrenamiento, escucha: EscuchaOrdenes, ahora: () -> Long, alVolver: () -> Unit, alEntrenar: () -> Unit) {
    val toque: (Accion) -> Unit = { c.orden(it, Origen.TOQUE, ahora()) }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Zona RA · coloca la esterilla", fontSize = Tamanos.ANUNCIO.sp, fontWeight = FontWeight.Bold)
            Text("📷 Cámara trasera. ${compatibilidadRA()}", fontSize = 18.sp, color = Colores.textoSuave)

            // Componente «Instrucción de RA»: qué hacer en cada fase, y la distancia al colocar.
            InstruccionRA(faseRA(c.estadoRA), textoInstruccion(c.estadoRA))

            ConPermiso(Recurso.CAMARA) {
                EscenaRA(
                    Modifier.fillMaxWidth().height(420.dp),
                    colocar = c.colocarPedido,
                    quitar = c.quitarPedido,
                    alTocar = { toque(Accion.COLOCAR) },          // toque en el suelo = orden COLOCAR
                    alCambiar = { c.actualizarRA(it) },
                )
            }

            IndicadorVoz(escucha.variante, escucha.detalle, escucha.error)
            Text("Di «colocar» o toca el suelo · di «quitar» o pulsa el botón", fontSize = Tamanos.APOYO.sp, color = Colores.textoSuave)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonGrande("📍 Colocar") { toque(Accion.COLOCAR) }
                BotonSecundario("✖ Quitar") { toque(Accion.QUITAR) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonSecundario("⌂ Volver", alVolver)
                BotonGrande("▶ Ir a entrenar", alPulsar = alEntrenar)
            }
            if (c.ayudaVisible) TablaAyuda()                  // «ayuda» también funciona aquí
            OrdenEscrita(escucha)
        }
    }
}

/**
 * Transición entre la Zona RA y el Entrenamiento (requisito «una sola cámara a la vez»):
 * explica que se apaga la trasera y se enciende la frontal, en pantalla y en voz alta.
 * Pasa sola a los 8 s o al pulsar el botón.
 */
@Composable
fun PantallaCambioCamara(hablar: (String) -> Unit, alContinuar: () -> Unit) {
    var quedan by remember { mutableIntStateOf(8) }
    LaunchedEffect(Unit) {
        hablar(Frases.CAMBIO_CAMARA)
        while (quedan > 0) { delay(1000); quedan-- }
        alContinuar()
    }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
    ) {
        Text("📷 ➜ 🤳", fontSize = 64.sp)
        Text("Cambio de cámara", fontSize = Tamanos.TITULO.sp, fontWeight = FontWeight.Bold)
        Text(
            "Se apaga la cámara trasera, que has usado para colocar la esterilla, y se enciende la frontal, " +
                "que te verá entrenar. Solo se usa una cámara a la vez.",
            fontSize = Tamanos.APOYO.sp, color = Colores.texto,
        )
        Text(
            "Apoya el móvil de pie, con la pantalla hacia la esterilla, a la distancia que has medido.",
            fontSize = Tamanos.APOYO.sp, color = Colores.textoSuave,
        )
        Text("Continúo en $quedan s", fontSize = Tamanos.APOYO.sp, color = Colores.amarilloTexto,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        Row(Modifier.fillMaxWidth()) { BotonGrande("Entendido, continuar", alPulsar = alContinuar) }
    }
}
