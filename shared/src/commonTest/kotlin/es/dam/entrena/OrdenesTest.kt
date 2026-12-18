package es.dam.entrena

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OrdenesTest {
    @Test fun ordenesDelEnunciado() {
        assertEquals(Accion.EMPEZAR, accionEnFrase("empezar"))
        assertEquals(Accion.EMPEZAR, accionEnFrase("Sigue"))
        assertEquals(Accion.PAUSA, accionEnFrase("pausa"))
        assertEquals(Accion.PAUSA, accionEnFrase("¡Para!"))
        assertEquals(Accion.SIGUIENTE, accionEnFrase("siguiente"))
        assertEquals(Accion.TERMINAR, accionEnFrase("terminar"))
        assertEquals(Accion.AYUDA, accionEnFrase("ayuda"))
        assertEquals(Accion.FAVORITO, accionEnFrase("favorito"))
    }

    @Test fun sinonimosYTildes() {
        assertEquals(Accion.EMPEZAR, accionEnFrase("Continúa, por favor"))
        assertEquals(Accion.SIGUIENTE, accionEnFrase("el próximo"))
        assertEquals(Accion.AYUDA, accionEnFrase("ayúdame"))
        assertEquals(Accion.FAVORITO, accionEnFrase("me gusta esta rutina"))
        assertEquals(Accion.PAUSA, accionEnFrase("espera un momento"))
    }

    @Test fun palabrasEnterasNoTrozos() {
        assertNull(accionEnFrase("parada"))          // contiene «para», pero no es la palabra
        assertNull(accionEnFrase("hola qué tal"))
        assertNull(accionEnFrase("[unk]"))           // lo que devuelve Vosk cuando no es una orden
    }

    @Test fun buscaEnTodasLasAlternativas() {
        // La primera alternativa no es orden, la segunda sí → se acepta.
        assertEquals(Accion.PAUSA, interpretar(listOf("parra", "para", "cara")))
        assertNull(interpretar(listOf("parra", "cara")))
        assertNull(interpretar(emptyList()))
    }

    /** REQUISITO 5: la app no se obedece a sí misma. */
    @Test fun ningunaFraseDeLaAppContieneUnaOrden() {
        for (frase in Frases.todas()) assertNull(accionEnFrase(frase), "La app diría una orden: «$frase»")
    }
}
