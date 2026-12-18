package es.dam.entrena

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlin.time.TimeSource

/** Las pantallas del enunciado, más la transición que explica el cambio de cámara (trasera → frontal). */
enum class Pantalla { INICIO, ZONA_RA, CAMBIO_CAMARA, ENTRENAMIENTO, RESUMEN }

/**
 * Raíz de la app, igual en Android y en el ordenador (requisito 6).
 * Aquí viven el reconocedor, el hablante y el ControlEntrenamiento de la sesión.
 */
@Composable
fun App() = TemaEntrena {
    Surface(Modifier.fillMaxSize()) {
        val reloj = remember { TimeSource.Monotonic.markNow() }
        val ahora: () -> Long = { reloj.elapsedNow().inWholeMilliseconds }

        val hablante = rememberHablante()
        val reconocedor = rememberReconocedor()

        var pantalla by remember { mutableStateOf(Pantalla.INICIO) }
        var rutina by remember { mutableStateOf(Rutina.SUAVE) }
        val favoritas = remember { mutableStateListOf<Rutina>() }
        var control by remember { mutableStateOf<ControlEntrenamiento?>(null) }

        // Escucha continua en Zona RA, Entrenamiento y Resumen. Cada orden entendida va a ControlEntrenamiento con origen VOZ.
        val escucha = rememberEscuchaOrdenes(reconocedor, hablante, activa = pantalla != Pantalla.INICIO, ahora = ahora) { accion ->
            control?.orden(accion, Origen.VOZ, ahora())
        }

        val c = control
        // Al terminar (por voz, botón o al acabar la rutina) se pasa al Resumen.
        LaunchedEffect(c?.fase) { if (c?.fase == Fase.TERMINADO) pantalla = Pantalla.RESUMEN }
        // «favorito» (voz o botón) en el Resumen marca la rutina en Inicio.
        LaunchedEffect(c?.favorito) { if (c?.favorito == true && c.rutina !in favoritas) favoritas.add(c.rutina) }
        // Fase 7: ControlEntrenamiento sabe si está en la Zona RA (ahí solo valen colocar, quitar y ayuda).
        LaunchedEffect(c, pantalla) { c?.zonaRA(pantalla == Pantalla.ZONA_RA) }

        val empezarEntrenamiento = {
            pantalla = Pantalla.ENTRENAMIENTO
            hablante.decir(Frases.bienvenida(rutina))
        }

        when {
            pantalla == Pantalla.INICIO || c == null -> PantallaInicio(
                rutina = rutina,
                favoritas = favoritas,
                alElegir = { rutina = it },
                // La Zona RA ya usa ControlEntrenamiento: sus órdenes (colocar / quitar) también llegan ahí.
                alZonaRA = {
                    control = ControlEntrenamiento(rutina, hablante::decir)
                    pantalla = Pantalla.ZONA_RA
                },
                alEmpezar = {
                    control = ControlEntrenamiento(rutina, hablante::decir)
                    empezarEntrenamiento()
                },
            )
            pantalla == Pantalla.ZONA_RA -> PantallaZonaRA(
                c, escucha, ahora,
                alVolver = { control = null; pantalla = Pantalla.INICIO },
                alEntrenar = { pantalla = Pantalla.CAMBIO_CAMARA },
            )
            pantalla == Pantalla.CAMBIO_CAMARA -> PantallaCambioCamara(hablante::decir) { empezarEntrenamiento() }
            pantalla == Pantalla.ENTRENAMIENTO -> PantallaEntrenamiento(c, escucha, ahora)
            else -> PantallaResumen(c, escucha, ahora, alVolver = { control = null; pantalla = Pantalla.INICIO })
        }
    }
}
