package es.dam.entrena

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Fase 6: gestos y sonrisa llegan a ControlEntrenamiento con su origen y el segundo de espera. */
class GestosYCaraTest {
    private val dicho = mutableListOf<String>()
    private fun nuevo() = ControlEntrenamiento(Rutina.SUAVE) { dicho.add(it) }

    /** Manda [n] imágenes con el gesto [nombre], una cada 66 ms desde [desde]. Devuelve el instante siguiente. */
    private fun gesto(c: ControlEntrenamiento, nombre: String, n: Int, desde: Long, confianza: Float = 0.95f): Long {
        var t = desde
        repeat(n) { c.nuevoGesto(Gesto(nombre, confianza), t); t += 66 }
        return t
    }

    /** Manda la sonrisa [sonrisa] cada 100 ms desde [desde] hasta [hasta] (los dos incluidos). */
    private fun sonrisa(c: ControlEntrenamiento, sonrisa: Float, desde: Long, hasta: Long) {
        var t = desde
        while (t <= hasta) { c.nuevaCara(Cara(true, sonrisa, 1f, 1f), t); t += 100 }
    }

    @Test fun palmaAbiertaPausaConOrigenGesto() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        gesto(c, "Open_Palm", 5, 2000)
        assertEquals(Fase.PAUSA, c.fase)
        assertEquals(Accion.PAUSA, c.historial.last().accion)
        assertEquals(Origen.GESTO, c.historial.last().origen)
    }

    @Test fun pulgarArribaPasaAlSiguiente() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        gesto(c, "Thumb_Up", 5, 2000)
        assertEquals(1, c.indice)
        assertEquals(Origen.GESTO, c.historial.last().origen)
    }

    @Test fun cuatroImagenesNoBastan() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        gesto(c, "Open_Palm", 4, 2000)
        assertEquals(Fase.EN_MARCHA, c.fase)
        assertEquals(0.8f, c.progresoGesto, 0.001f)
    }

    @Test fun gestoPocoSeguroNoCuenta() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        gesto(c, "Open_Palm", 10, 2000, confianza = 0.4f)
        assertEquals(Fase.EN_MARCHA, c.fase)
        assertEquals("None", c.gestoVisto)
    }

    @Test fun mantenerElPulgarNoRepite() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        gesto(c, "Thumb_Up", 60, 2000)                       // 4 s con el pulgar arriba
        assertEquals(1, c.indice)                            // solo ha pasado un ejercicio
        assertEquals(Accion.SIGUIENTE, c.gestoHecho)
    }

    @Test fun soltarYVolverRepite() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        var t = gesto(c, "Thumb_Up", 5, 2000)
        t = gesto(c, "None", 3, t)
        assertNull(c.gestoHecho)
        gesto(c, "Thumb_Up", 5, t + 1000)
        assertEquals(2, c.indice)
    }

    @Test fun otrosGestosNoSonOrdenes() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        gesto(c, "Victory", 10, 2000)
        assertEquals(Fase.EN_MARCHA, c.fase)
        assertEquals(1, c.historial.size)
        assertEquals(0f, c.progresoGesto)
    }

    /** Requisito 1: la misma acción en menos de 1 s, aunque venga de otro origen, se ignora. */
    @Test fun vozYGestoALaVezSeIgnoraElSegundo() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        c.orden(Accion.PAUSA, Origen.VOZ, 2000)
        gesto(c, "Open_Palm", 5, 2000)                       // la palma se confirma a los 264 ms
        assertEquals(ResultadoOrden.REPETIDA, c.historial.last().resultado)
        assertEquals(Origen.GESTO, c.historial.last().origen)
    }

    @Test fun sonrisaMantenidaGuardaFavoritoConOrigenCara() {
        val c = nuevo()
        c.orden(Accion.TERMINAR, Origen.TOQUE, 0)
        sonrisa(c, 0.9f, 1000, 1800)                         // 0,8 s
        assertTrue(c.favorito)
        assertEquals(Origen.CARA, c.historial.last().origen)
        assertEquals(Accion.FAVORITO, c.historial.last().accion)
    }

    @Test fun sonrisaCortaNoGuarda() {
        val c = nuevo()
        c.orden(Accion.TERMINAR, Origen.TOQUE, 0)
        sonrisa(c, 0.9f, 1000, 1500)
        sonrisa(c, 0.1f, 1600, 1600)
        assertFalse(c.favorito)
        assertEquals(0f, c.progresoSonrisa)
    }

    @Test fun sonrisaFlojaNoCuenta() {
        val c = nuevo()
        c.orden(Accion.TERMINAR, Origen.TOQUE, 0)
        sonrisa(c, 0.7f, 1000, 4000)
        assertFalse(c.favorito)
    }

    @Test fun sonrisaSoloSirveEnElResumen() {
        val c = nuevo()
        c.orden(Accion.EMPEZAR, Origen.TOQUE, 0)
        sonrisa(c, 0.9f, 1000, 1800)
        assertFalse(c.favorito)
        assertEquals(ResultadoOrden.NO_APLICA, c.historial.last().resultado)
    }

    @Test fun trasLaSonrisaHayQueSoltar() {
        val c = nuevo()
        c.orden(Accion.TERMINAR, Origen.TOQUE, 0)
        sonrisa(c, 0.9f, 1000, 1800)
        sonrisa(c, 0.9f, 1900, 3000)                         // sigue sonriendo: no cuenta otra vez
        assertTrue(c.esperarSoltarSonrisa)
        assertEquals(1, c.historial.count { it.origen == Origen.CARA })
        sonrisa(c, 0.1f, 3100, 3100)
        assertFalse(c.esperarSoltarSonrisa)
    }
}

/** Fase 7: colocar y quitar la esterilla en la Zona RA, siempre a través de ControlEntrenamiento. */
class ZonaRATest {
    private val dicho = mutableListOf<String>()
    private fun enZonaRA() = ControlEntrenamiento(Rutina.SUAVE) { dicho.add(it) }.apply { zonaRA(true) }

    @Test fun colocarSinSueloNoAplica() {
        val c = enZonaRA()
        assertEquals(ResultadoOrden.NO_APLICA, c.orden(Accion.COLOCAR, Origen.VOZ, 0))
        assertEquals(0, c.colocarPedido)
    }

    @Test fun colocarConSueloPorVozYPorToque() {
        val c = enZonaRA()
        c.actualizarRA(EstadoRA(sueloEncontrado = true))
        assertEquals(ResultadoOrden.ACEPTADA, c.orden(Accion.COLOCAR, Origen.VOZ, 0))
        assertEquals(1, c.colocarPedido)
        assertEquals(Frases.ESTERILLA_COLOCADA, dicho.last())
        assertEquals(ResultadoOrden.REPETIDA, c.orden(Accion.COLOCAR, Origen.TOQUE, 500))   // menos de 1 s
        assertEquals(ResultadoOrden.ACEPTADA, c.orden(Accion.COLOCAR, Origen.TOQUE, 1600))
        assertEquals(2, c.colocarPedido)
        assertEquals(Origen.TOQUE, c.historial.last().origen)
    }

    @Test fun quitarSoloConLaEsterillaColocada() {
        val c = enZonaRA()
        c.actualizarRA(EstadoRA(sueloEncontrado = true))
        assertEquals(ResultadoOrden.NO_APLICA, c.orden(Accion.QUITAR, Origen.VOZ, 0))
        c.actualizarRA(EstadoRA(sueloEncontrado = true, colocado = true, distanciaM = 2.4f))
        assertEquals(ResultadoOrden.ACEPTADA, c.orden(Accion.QUITAR, Origen.TOQUE, 1000))
        assertEquals(1, c.quitarPedido)
    }

    @Test fun fueraDeLaZonaRANoSeColoca() {
        val c = ControlEntrenamiento(Rutina.SUAVE)
        c.actualizarRA(EstadoRA(sueloEncontrado = true))
        assertEquals(ResultadoOrden.NO_APLICA, c.orden(Accion.COLOCAR, Origen.VOZ, 0))
    }

    @Test fun enLaZonaRANoSeEntrena() {
        val c = enZonaRA()
        assertEquals(ResultadoOrden.NO_APLICA, c.orden(Accion.EMPEZAR, Origen.VOZ, 0))
        assertEquals(Fase.PREPARADO, c.fase)
        assertEquals(ResultadoOrden.ACEPTADA, c.orden(Accion.AYUDA, Origen.VOZ, 100))   // la ayuda sí
    }

    @Test fun losGestosNoActuanEnLaZonaRA() {
        val c = enZonaRA()
        repeat(10) { c.nuevoGesto(Gesto("Open_Palm", 0.95f), it * 66L) }
        assertTrue(c.historial.isEmpty())
    }

    @Test fun alSalirSeOlvidaLaEscenaYSePuedeEntrenar() {
        val c = enZonaRA()
        c.actualizarRA(EstadoRA(sueloEncontrado = true, colocado = true, distanciaM = 2.4f))
        c.zonaRA(false)
        assertFalse(c.estadoRA.colocado)
        assertEquals(ResultadoOrden.ACEPTADA, c.orden(Accion.EMPEZAR, Origen.VOZ, 0))
    }

    @Test fun instruccionConDistancia() =
        assertEquals("2,4 m · Distancia buena para entrenar", textoInstruccion(EstadoRA(true, true, 2.42f)))
}

/** Voz de la Fase 7 y requisito 5 con las frases nuevas. */
class OrdenesFase7Test {
    @Test fun colocarYQuitarPorVoz() {
        assertEquals(Accion.COLOCAR, accionEnFrase("colocar"))
        assertEquals(Accion.COLOCAR, accionEnFrase("Colócala aquí"))
        assertEquals(Accion.QUITAR, accionEnFrase("quita la esterilla"))
    }

    @Test fun colocateNoEsColocar() = assertNull(accionEnFrase("Colócate a dos o tres metros"))

    @Test fun lasFrasesNuevasNoContienenOrdenes() {
        for (f in listOf(Frases.ESTERILLA_COLOCADA, Frases.ESTERILLA_QUITADA, Frases.CAMBIO_CAMARA)) assertNull(accionEnFrase(f), f)
    }

    @Test fun elMapaDeGestosEsElDelEnunciado() {
        assertEquals(Accion.PAUSA, ACCION_DE_GESTO["Open_Palm"])
        assertEquals(Accion.SIGUIENTE, ACCION_DE_GESTO["Thumb_Up"])
        assertEquals(2, ACCION_DE_GESTO.size)
    }

    @Test fun laAyudaTieneTodasLasFilas() = assertEquals(7, AYUDA_ORDENES.size)
}
