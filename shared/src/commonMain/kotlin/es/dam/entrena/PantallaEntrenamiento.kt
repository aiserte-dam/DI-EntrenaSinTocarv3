package es.dam.entrena

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Pantalla ENTRENAMIENTO: cámara con esqueleto y Marcador de encuadre, contador grande, ejercicio y
 * objetivo, tiempo, Indicador de voz, barra de la postura de pausa, botones y ayuda.
 * En el móvil va en columna; en una ventana ancha (ordenador), la cámara a la izquierda.
 */
@Composable
fun PantallaEntrenamiento(c: ControlEntrenamiento, escucha: EscuchaOrdenes, ahora: () -> Long) {
    var postura by remember { mutableStateOf<Postura?>(null) }
    var confirmarFin by remember { mutableStateOf(false) }
    val toque: (Accion) -> Unit = { c.orden(it, Origen.TOQUE, ahora()) }

    // El paso del tiempo: cronómetro y cuenta atrás del avance automático.
    LaunchedEffect(c) {
        while (true) { c.tick(ahora()); delay(100) }
    }

    // Verde si se está contando, naranja si no (estados del marcador de postura, Tema 3).
    val colorEsqueleto = if (c.fase == Fase.EN_MARCHA && c.motivoNoCuenta == null) Color(0xFF4CAF50) else Color(0xFFFF9800)
    val camara: @Composable (Modifier) -> Unit = { m ->
        Column(m) {
            ConPermiso(Recurso.CAMARA) {
                CamaraConEsqueleto(postura, colorEsqueleto, alGesto = { g -> c.nuevoGesto(g, ahora()) }) { p ->
                    postura = p; c.nuevaPostura(p, ahora())
                }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        if (maxWidth > 800.dp) {
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                camara(Modifier.weight(1f).verticalScroll(rememberScrollState()))
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Panel(c, escucha, toque) { confirmarFin = true }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Cabecera(c)
                camara(Modifier.fillMaxWidth())
                Panel(c, escucha, toque, conCabecera = false) { confirmarFin = true }
            }
        }
    }

    // Terminar con el dedo pide confirmación (no se puede deshacer). Por voz, «terminar» ya es una orden explícita.
    if (confirmarFin) {
        AlertDialog(
            onDismissRequest = { confirmarFin = false },
            title = { Text("¿Terminar el entrenamiento?", fontSize = 24.sp) },
            text = { Text("Irás al resumen y no podrás continuar esta sesión.", fontSize = 20.sp) },
            confirmButton = { TextButton(onClick = { confirmarFin = false; toque(Accion.TERMINAR) }) { Text("Sí, terminar", fontSize = 20.sp) } },
            dismissButton = { TextButton(onClick = { confirmarFin = false }) { Text("Seguir entrenando", fontSize = 20.sp) } },
        )
    }
}

/** Ejercicio, objetivo y tiempo. */
@Composable
private fun Cabecera(c: ControlEntrenamiento) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(c.ejercicioActual.tipo.nombre, fontSize = Tamanos.TITULO.sp, fontWeight = FontWeight.Bold)
            Text("Ejercicio ${c.indice + 1} de ${c.rutina.ejercicios.size} · objetivo ${c.ejercicioActual.objetivo}", fontSize = Tamanos.APOYO.sp, color = Colores.textoSuave)
        }
        Text("⏱ ${formatoTiempo(c.tiempoMs)}", fontSize = 32.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { contentDescription = "Tiempo ${formatoTiempo(c.tiempoMs)}" })
    }
}

@Composable
private fun ColumnScope.Panel(
    c: ControlEntrenamiento,
    escucha: EscuchaOrdenes,
    toque: (Accion) -> Unit,
    conCabecera: Boolean = true,
    pedirFin: () -> Unit,
) {
    if (conCabecera) Cabecera(c)

    // Contador grande: región viva para que el lector de pantalla diga cada repetición.
    val hechas = c.repeticiones[c.indice]
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
            contentDescription = "$hechas de ${c.ejercicioActual.objetivo} ${c.ejercicioActual.tipo.nombre.lowercase()}"
        },
        verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center,
    ) {
        Text("$hechas", fontSize = Tamanos.CONTADOR.sp, fontWeight = FontWeight.Black, lineHeight = Tamanos.CONTADOR.sp)
        Text(" / ${c.ejercicioActual.objetivo}", fontSize = 48.sp, color = Colores.textoSuave, modifier = Modifier.padding(bottom = 16.dp))
    }

    // Anuncio (avance automático, pausa...) y por qué no se cuenta (requisito 4).
    Text(c.anuncio, fontSize = Tamanos.ANUNCIO.sp, fontWeight = FontWeight.Bold, color = Colores.texto,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
    c.motivoNoCuenta?.let {
        Text(it, fontSize = Tamanos.APOYO.sp, fontWeight = FontWeight.Bold, color = Colores.amarilloTexto,
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
    }

    IndicadorVoz(escucha.variante, escucha.detalle, escucha.error)

    // Barra de la postura de pausa.
    val queHace = if (c.fase == Fase.PAUSA || c.fase == Fase.PREPARADO) "empezar / seguir" else "pausa"
    Column(Modifier.fillMaxWidth().background(Colores.superficie, RoundedCornerShape(16.dp)).padding(12.dp)) {
        Text("🙆 Brazos en cruz 2 s → $queHace", fontSize = Tamanos.APOYO.sp)
        LinearProgressIndicator(progress = { c.progresoCruz }, modifier = Modifier.fillMaxWidth().height(16.dp).padding(top = 6.dp))
    }

    // Fase 6: componente «Acción mantenida» con el gesto de la mano que se ve.
    GestoMantenido(c)

    // Alternativa táctil para TODAS las órdenes.
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        when (c.fase) {
            Fase.EN_MARCHA, Fase.AVANZANDO -> BotonGrande("⏸ Pausa", Colores.ambar) { toque(Accion.PAUSA) }
            Fase.PREPARADO -> BotonGrande("▶ Empezar") { toque(Accion.EMPEZAR) }
            else -> BotonGrande("▶ Seguir") { toque(Accion.EMPEZAR) }
        }
        BotonSecundario("⏭ Siguiente") { toque(Accion.SIGUIENTE) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BotonSecundario(if (c.ayudaVisible) "✖ Cerrar ayuda" else "? Ayuda") { toque(Accion.AYUDA) }
        BotonGrande("■ Terminar", Colores.rojo) { pedirFin() }
    }

    // Ayuda de comandos: una línea siempre visible y la tabla completa al pedir «ayuda».
    Text("Di «pausa», «sigue», «siguiente», «terminar» o «ayuda» · ✋ palma = pausa · 👍 pulgar = siguiente",
        fontSize = Tamanos.APOYO.sp, color = Colores.textoSuave)
    if (c.ayudaVisible) TablaAyuda()

    ModoPrueba(c, escucha)
}

/** Fase 6: qué gesto se ve, cuánto falta para que cuente y qué ha hecho (color + texto). */
@Composable
private fun GestoMantenido(c: ControlEntrenamiento) {
    val visto = c.gestoVisto
    val accion = ACCION_DE_GESTO[visto]
    val hecho = c.gestoHecho
    val (estado, texto) = when {
        hecho != null -> EstadoAccion.HECHA to "${enCastellano(visto)} → ${hecho.nombre} ✔  (baja la mano para repetir)"
        visto == "None" -> EstadoAccion.INACTIVA to "✋ Palma = pausa · 👍 Pulgar = siguiente (mantén el gesto)"
        accion != null -> EstadoAccion.MANTENIENDO to "${enCastellano(visto)} → ${accion.nombre}…"
        else -> EstadoAccion.INACTIVA to "${enCastellano(visto)}: no es una orden"
    }
    AccionMantenida(estado, texto, c.progresoGesto)
}

/** Tabla de órdenes: el mapa completo, con voz, gesto, postura, cara y toque (descubribilidad). */
@Composable
fun TablaAyuda() {
    Column(Modifier.fillMaxWidth().background(Colores.superficie, RoundedCornerShape(16.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Órdenes", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        AYUDA_ORDENES.forEach { f ->
            val formas = listOf("voz" to f.voz, "gesto" to f.gesto, "postura" to f.postura, "cara" to f.cara, "toque" to f.toque)
                .filter { it.second != "—" }
                .joinToString(" · ") { (modo, valor) -> "$modo: $valor" }
            Column {
                Text(f.accion, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(formas, fontSize = 18.sp, color = Colores.textoSuave)
            }
        }
    }
}

/** Panel de medidas (para el informe y para calibrar umbrales) y orden escrita. Oculto por defecto. */
@Composable
private fun ModoPrueba(c: ControlEntrenamiento, escucha: EscuchaOrdenes) {
    var abierto by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Switch(checked = abierto, onCheckedChange = { abierto = it })
        Text("Panel de medidas y orden escrita", fontSize = 18.sp, color = Colores.textoSuave)
    }
    if (!abierto) return
    Column(Modifier.fillMaxWidth().background(Colores.superficie, RoundedCornerShape(16.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val t = c.ejercicioActual.tipo
        Text("Imágenes analizadas por segundo: ${c.imagenesPorSegundo.toInt()}", fontSize = 18.sp)
        Text("Ángulo ${t.nombre.lowercase()}: ${c.anguloActual?.toInt()?.let { "$it°" } ?: "—"}  (umbrales ${t.umbralAbajo.toInt()}° / ${t.umbralArriba.toInt()}°)", fontSize = 18.sp)
        Text("Última repetición: mínimo ${c.ultimaRepeticion?.first?.toInt() ?: "—"}° · máximo ${c.ultimaRepeticion?.second?.toInt() ?: "—"}°", fontSize = 18.sp)
        Text("Latencia de la voz: ${escucha.latenciaMs?.let { "$it ms" } ?: "—"}", fontSize = 18.sp)
        Text("Encuadre: ${c.encuadreActual.texto}", fontSize = 18.sp)
        OrdenEscrita(escucha)
    }
}
