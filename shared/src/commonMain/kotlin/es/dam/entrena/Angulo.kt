package es.dam.entrena

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.sqrt

/**
 * Ángulo en grados (0 a 180) en el punto [b], formado por a-b-c.
 * Rodilla: angulo(cadera, rodilla, tobillo) → unos 175° de pie y menos de 100° agachado.
 * x se multiplica por 3/4 porque la imagen es más alta que ancha (3:4).
 */
fun angulo(a: Punto, b: Punto, c: Punto): Float {
    val ux = (a.x - b.x) * 0.75f; val uy = a.y - b.y
    val vx = (c.x - b.x) * 0.75f; val vy = c.y - b.y
    val coseno = (ux * vx + uy * vy) / (sqrt(ux * ux + uy * uy) * sqrt(vx * vx + vy * vy))
    return (acos(coseno.coerceIn(-1f, 1f)) * 180 / PI).toFloat()
}

/** Ángulo de una rodilla, o null si no se ven su cadera, su rodilla y su tobillo. */
private fun rodilla(p: Postura, cadera: Parte, rodilla: Parte, tobillo: Parte): Float? {
    val c = p.visible(cadera) ?: return null
    val r = p.visible(rodilla) ?: return null
    val t = p.visible(tobillo) ?: return null
    return angulo(c, r, t)
}

fun anguloRodillaIzq(p: Postura): Float? = rodilla(p, Parte.CADERA_IZQ, Parte.RODILLA_IZQ, Parte.TOBILLO_IZQ)
fun anguloRodillaDer(p: Postura): Float? = rodilla(p, Parte.CADERA_DER, Parte.RODILLA_DER, Parte.TOBILLO_DER)

/** Tema 6: la rodilla izquierda. Se mantiene para los tests del tema. */
fun anguloRodilla(p: Postura): Float? = anguloRodillaIzq(p)

/**
 * Sentadilla: las dos rodillas se doblan a la vez → media de las que se vean.
 * Con una sola rodilla visible se usa esa; sin ninguna, null.
 */
fun anguloSentadilla(p: Postura): Float? {
    val vistas = listOfNotNull(anguloRodillaIzq(p), anguloRodillaDer(p))
    return if (vistas.isEmpty()) null else vistas.average().toFloat()
}

/**
 * Zancada: se adelanta una pierna y se dobla mucho → la rodilla MÁS doblada de las dos.
 * Así da igual con qué pierna se haga cada zancada.
 */
fun anguloZancada(p: Postura): Float? = listOfNotNull(anguloRodillaIzq(p), anguloRodillaDer(p)).minOrNull()
