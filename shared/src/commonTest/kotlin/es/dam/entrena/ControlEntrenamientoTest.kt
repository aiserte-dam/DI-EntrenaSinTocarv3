package es.dam.entrena

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ControlEntrenamientoTest {
    private val dicho = mutableListOf<String>()
    private fun nuevo(r: Rutina = Rutina.SUAVE) = ControlEntrenamiento(r) { dicho.add(it) }

    private val dePie = posturaManiqui(175f, 0f)
    private val abajo = posturaManiqui(90f, 0f)
    private val enCruz = posturaManiqui(175f, 90f)

    /** Hace [n] repeticiones con el maniquí a partir del instante [desde], una imagen cada 100 ms. */
    private fun repeticiones(c: ControlEntrenamiento, n: Int, desde: Long): Long {
        var t = desde
        repeat(n) {
            c.nuevaPostura(abajo, t); t += 100
            c.nuevaPostura(dePie, t); t += 100
        }
        return t
    }

    @Test fun empiezaPorCualquierOrigenYLoApunta() {
        val c = nuevo()
        assertEquals(ResultadoOrden.ACEPTADA, c.orden(Accion.EMPEZAR, Origen.VOZ, 0))
        assertEquals(Fase.EN_MARCHA, c.fase)
        assertEquals(Origen.VOZ, c.historial.last().origen)
    }

    @Test fun mismaAccionEnMenosDe1sSeIgnoraVengaDeDondeVenga() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        assertEquals(ResultadoOrden.ACEPTADA, c.orden(Accion.PAUSA, Origen.VOZ, 2000))
        assertEquals(ResultadoOrden.REPETIDA, c.orden(Accion.PAUSA, Origen.TOQUE, 2500))   // voz + botón a la vez
        assertEquals(Fase.PAUSA, c.fase)
        assertEquals(ResultadoOrden.ACEPTADA, c.orden(Accion.EMPEZAR, Origen.VOZ, 2600))  // otra acción: sí
        assertEquals(ResultadoOrden.ACEPTADA, c.orden(Accion.PAUSA, Origen.VOZ, 3100))    // ya ha pasado 1 s
    }

    @Test fun cuentaSoloEnMarcha() {
        val c = nuevo()
        repeticiones(c, 3, 0)
        assertEquals(0, c.repeticiones[0])                       // aún no ha empezado
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 1000)
        repeticiones(c, 3, 1100)
        assertEquals(3, c.repeticiones[0])
    }

    @Test fun enPausaNoCuenta() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        c.orden(Accion.PAUSA, Origen.VOZ, 1500)
        repeticiones(c, 3, 2000)
        assertEquals(0, c.repeticiones[0])
        assertTrue(c.motivoNoCuenta!!.contains("pausa"))
    }

    @Test fun sinEncuadreNoCuentaYLoDice() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        val sinPies = { p: Postura -> Postura(p.puntos - Parte.TOBILLO_IZQ - Parte.TOBILLO_DER) }
        var t = 100L
        repeat(3) { c.nuevaPostura(sinPies(abajo), t); t += 100; c.nuevaPostura(sinPies(dePie), t); t += 100 }
        assertEquals(0, c.repeticiones[0])
        assertEquals(Encuadre.PARCIAL, c.encuadreActual)
        assertTrue(c.motivoNoCuenta!!.contains("no cuento"))
    }

    @Test fun brazosEnCruz2sEmpiezaYLuegoPausa() {
        val c = nuevo()
        c.nuevaPostura(enCruz, 0); c.nuevaPostura(enCruz, 2000)
        assertEquals(Fase.EN_MARCHA, c.fase)
        assertEquals(Origen.POSTURA, c.historial.last().origen)
        c.nuevaPostura(dePie, 2100)                              // baja los brazos
        c.nuevaPostura(enCruz, 3500); c.nuevaPostura(enCruz, 5500)
        assertEquals(Fase.PAUSA, c.fase)
    }

    @Test fun brazosEnCruzMenosDe2sNoHaceNada() {
        val c = nuevo()
        c.nuevaPostura(enCruz, 0); c.nuevaPostura(enCruz, 1500); c.nuevaPostura(dePie, 1600)
        assertEquals(Fase.PREPARADO, c.fase)
    }

    @Test fun avanceAutomaticoA3Segundos() {
        val c = nuevo()                                          // Suave: sentadillas 8
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        val t = repeticiones(c, 8, 100)
        assertEquals(Fase.AVANZANDO, c.fase)
        assertTrue(dicho.last().contains("tres segundos"))       // lo anuncia en voz alta
        // La 8.ª repetición se completa en t - 100: el cambio llega 3 s después.
        c.tick(t + 2800); assertEquals(0, c.indice)
        c.tick(t + 2900); assertEquals(1, c.indice)
        assertEquals(TipoEjercicio.ZANCADAS, c.ejercicioActual.tipo)
        assertEquals(Fase.EN_MARCHA, c.fase)
    }

    @Test fun pausaDuranteLaCuentaAtrasCancelaElAvance() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        val t = repeticiones(c, 8, 100)
        c.orden(Accion.PAUSA, Origen.VOZ, t + 1000)
        c.tick(t + 5000)
        assertEquals(0, c.indice)                                // no ha avanzado
        assertEquals(Fase.PAUSA, c.fase)
        c.orden(Accion.EMPEZAR, Origen.VOZ, t + 6000)            // al seguir, pasa al siguiente
        assertEquals(1, c.indice)
    }

    @Test fun siguienteYTerminarYFavorito() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.VOZ, 0)
        c.orden(Accion.SIGUIENTE, Origen.VOZ, 1000); assertEquals(1, c.indice)
        assertEquals(ResultadoOrden.NO_APLICA, c.orden(Accion.FAVORITO, Origen.VOZ, 1500))  // solo en Resumen
        c.orden(Accion.TERMINAR, Origen.TOQUE, 2000); assertEquals(Fase.TERMINADO, c.fase)
        assertEquals(ResultadoOrden.ACEPTADA, c.orden(Accion.FAVORITO, Origen.VOZ, 2500))
        assertTrue(c.favorito)
    }

    @Test fun elUltimoEjercicioTermina() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.VOZ, 0)
        c.orden(Accion.SIGUIENTE, Origen.VOZ, 1000)
        c.orden(Accion.SIGUIENTE, Origen.VOZ, 2500)
        c.orden(Accion.SIGUIENTE, Origen.VOZ, 4000)
        assertEquals(Fase.TERMINADO, c.fase)
    }

    @Test fun ayudaSeAbreYSeCierra() {
        val c = nuevo()
        c.orden(Accion.AYUDA, Origen.VOZ, 0); assertTrue(c.ayudaVisible)
        c.orden(Accion.AYUDA, Origen.TOQUE, 1500); assertFalse(c.ayudaVisible)
    }

    @Test fun elTiempoSoloCorreEnMarcha() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        c.orden(Accion.PAUSA, Origen.TOQUE, 10_000)
        c.tick(60_000)
        assertEquals(10_000, c.tiempoMs)
    }

    /** Conflicto entre modalidades: «pausa» por voz con los brazos ya en cruz no se deshace a los 2 s. */
    @Test fun vozMientrasLosBrazosEstanEnCruz() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        c.nuevaPostura(enCruz, 5000)
        c.orden(Accion.PAUSA, Origen.VOZ, 6000)                  // la voz pausa a mitad de la postura
        c.nuevaPostura(enCruz, 7000)                             // 2 s desde que empezó la postura...
        assertEquals(Fase.PAUSA, c.fase)                         // ...pero no se reanuda: el contador volvió a 0
    }
}

class ZancadasTest {
    private fun contar(vararg grados: Float) =
        contadorPara(TipoEjercicio.ZANCADAS).also { c -> grados.forEach { c.nuevoAngulo(it) } }.repeticiones

    @Test fun una() = assertEquals(1, contar(170f, 95f, 170f))
    @Test fun aMediasNoCuenta() = assertEquals(0, contar(170f, 125f, 170f))
    @Test fun tembloresNoCuentan() = assertEquals(1, contar(170f, 109f, 111f, 109f, 154f, 156f, 154f, 156f))
    @Test fun usaLaRodillaMasDoblada() {
        val p = posturaManiqui(95f, 0f)
        val soloIzquierdaDoblada = Postura(p.puntos + (Parte.TOBILLO_DER to posturaManiqui(175f, 0f).puntos.getValue(Parte.TOBILLO_DER)))
        assertTrue(anguloZancada(soloIzquierdaDoblada)!! < 100f)
    }
}
