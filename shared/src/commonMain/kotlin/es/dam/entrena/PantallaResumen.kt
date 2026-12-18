package es.dam.entrena

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Pantalla RESUMEN: repeticiones por ejercicio, tiempo, últimas órdenes con su origen
 * y guardar como favorito con una sonrisa (Fase 6), por voz («favorito») o con botón. Se sigue escuchando.
 * La cámara frontal solo está encendida aquí mientras la rutina no es favorita (una sola cámara a la vez).
 */
@Composable
fun PantallaResumen(c: ControlEntrenamiento, escucha: EscuchaOrdenes, ahora: () -> Long, alVolver: () -> Unit) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 720.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Resumen · rutina ${c.rutina.nombre.lowercase()}", fontSize = Tamanos.TITULO.sp, fontWeight = FontWeight.Bold)
            Text("⏱ Tiempo entrenando: ${formatoTiempo(c.tiempoMs)}", fontSize = Tamanos.ANUNCIO.sp)

            // Repeticiones por ejercicio.
            Column(Modifier.fillMaxWidth().background(Colores.superficie, RoundedCornerShape(16.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                c.rutina.ejercicios.forEachIndexed { i, e ->
                    val hechas = c.repeticiones[i]
                    val marca = if (hechas >= e.objetivo) "✔" else "·"
                    Text("$marca ${e.tipo.nombre}: $hechas de ${e.objetivo}", fontSize = Tamanos.APOYO.sp)
                }
            }

            // Favorito: por voz o con botón (las dos llegan a ControlEntrenamiento).
            IndicadorVoz(escucha.variante, escucha.detalle, escucha.error)
            Text("😊 Sonríe 0,8 s mirando a la cámara, di «favorito» o pulsa el botón para guardar esta rutina",
                fontSize = Tamanos.APOYO.sp, color = Colores.textoSuave)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.favorito) BotonSecundario("★ Guardada como favorita") {}
                else BotonGrande("☆ Guardar como favorito") { c.orden(Accion.FAVORITO, Origen.TOQUE, ahora()) }
                BotonSecundario("⌂ Volver al inicio", alVolver)
            }

            // Fase 6: favorito con una sonrisa (origen CARA). Componente «Acción mantenida».
            val (estado, texto) = when {
                c.favorito -> EstadoAccion.HECHA to "★ Rutina guardada como favorita"
                c.progresoSonrisa > 0f -> EstadoAccion.MANTENIENDO to "😊 Sigue sonriendo…"
                c.esperarSoltarSonrisa -> EstadoAccion.INACTIVA to "Deja de sonreír para volver a intentarlo"
                else -> EstadoAccion.INACTIVA to "😊 Sonríe 0,8 s para guardarla"
            }
            AccionMantenida(estado, texto, c.progresoSonrisa)
            if (!c.favorito) {
                ConPermiso(Recurso.CAMARA) {
                    CamaraCaraConSimulador(Modifier.fillMaxWidth(0.6f)) { cara -> c.nuevaCara(cara, ahora()) }
                }
            }
            if (c.ayudaVisible) TablaAyuda()

            // Últimas órdenes con su origen (también las ignoradas, para ver el enfriamiento de 1 s).
            Text("Últimas órdenes", fontSize = Tamanos.ANUNCIO.sp, fontWeight = FontWeight.Bold)
            Column(Modifier.fillMaxWidth().background(Colores.superficie, RoundedCornerShape(16.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val ultimas = c.historial.takeLast(12).asReversed()
                if (ultimas.isEmpty()) Text("Ninguna", fontSize = 18.sp)
                ultimas.forEach { r ->
                    val color = if (r.resultado == ResultadoOrden.ACEPTADA) Colores.texto else Colores.textoSuave
                    Text("${formatoTiempo(r.segundo * 1000)}  ${r.origen.icono} ${r.origen.nombre} → ${r.accion.nombre} (${r.resultado.texto})",
                        fontSize = 18.sp, color = color)
                }
            }
            OrdenEscrita(escucha)
        }
    }
}
