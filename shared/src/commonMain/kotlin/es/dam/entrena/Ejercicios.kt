package es.dam.entrena

/**
 * UMBRALES DE LOS CONTADORES (calibrados con la tabla de medidas del informe, Tema 6).
 * Cómo se calibran: con el «Panel de medidas» de la pantalla Entrenamiento se apunta el ángulo
 * mínimo (abajo) y máximo (arriba) de 10 repeticiones bien hechas, en el móvil y en el ordenador.
 *   umbral ABAJO  = el mínimo más alto de las 10 + un margen de unos 10°
 *   umbral ARRIBA = el máximo más bajo de las 10 − un margen de unos 10°
 * Si cambiáis los valores aquí, cambiadlos también en el informe.
 */
object Umbrales {
    const val SENTADILLA_ABAJO = 100f
    const val SENTADILLA_ARRIBA = 160f
    const val ZANCADA_ABAJO = 110f
    const val ZANCADA_ARRIBA = 155f
}

/** Los dos ejercicios de la app: cada uno sabe qué ángulo mira y con qué dos umbrales cuenta. */
enum class TipoEjercicio(val nombre: String, val umbralAbajo: Float, val umbralArriba: Float, val medir: (Postura) -> Float?) {
    SENTADILLAS("Sentadillas", Umbrales.SENTADILLA_ABAJO, Umbrales.SENTADILLA_ARRIBA, ::anguloSentadilla),
    ZANCADAS("Zancadas", Umbrales.ZANCADA_ABAJO, Umbrales.ZANCADA_ARRIBA, ::anguloZancada),
}

/** Un ejercicio de una rutina: qué se hace y cuántas repeticiones. */
data class Ejercicio(val tipo: TipoEjercicio, val objetivo: Int)

/** Las rutinas del enunciado. */
enum class Rutina(val nombre: String, val ejercicios: List<Ejercicio>) {
    SUAVE("Suave", listOf(
        Ejercicio(TipoEjercicio.SENTADILLAS, 8), Ejercicio(TipoEjercicio.ZANCADAS, 8), Ejercicio(TipoEjercicio.SENTADILLAS, 8),
    )),
    INTENSA("Intensa", listOf(
        Ejercicio(TipoEjercicio.SENTADILLAS, 15), Ejercicio(TipoEjercicio.ZANCADAS, 16), Ejercicio(TipoEjercicio.SENTADILLAS, 20),
    )),
}

/**
 * Cuenta repeticiones con dos umbrales (histéresis), como en el Tema 6:
 *   ARRIBA --(ángulo < umbralAbajo)--> ABAJO --(ángulo > umbralArriba)--> ARRIBA y suma 1
 * Entre los dos umbrales no cambia nada: así el temblor del modelo no cuenta repeticiones falsas.
 * Además guarda el ángulo mínimo y máximo de la última repetición, para calibrar los umbrales.
 */
open class ContadorRepeticiones(private val umbralAbajo: Float, private val umbralArriba: Float) {
    var repeticiones = 0
        private set
    var abajo = false
        private set
    /** Ángulo más pequeño y más grande de la repetición en curso (para el panel de medidas). */
    var minimo = 180f
        private set
    var maximo = 0f
        private set
    /** Mínimo y máximo de la última repetición completada. */
    var ultimaRepeticion: Pair<Float, Float>? = null
        private set

    /** Devuelve true si este ángulo completa una repetición. */
    fun nuevoAngulo(grados: Float): Boolean {
        minimo = minOf(minimo, grados); maximo = maxOf(maximo, grados)
        if (!abajo && grados < umbralAbajo) abajo = true
        else if (abajo && grados > umbralArriba) {
            abajo = false; repeticiones++
            ultimaRepeticion = minimo to maximo
            minimo = 180f; maximo = 0f
            return true
        }
        return false
    }
}

/** El contador del Tema 6, ahora como caso particular del genérico. */
class ContadorSentadillas : ContadorRepeticiones(Umbrales.SENTADILLA_ABAJO, Umbrales.SENTADILLA_ARRIBA)

fun contadorPara(tipo: TipoEjercicio) = ContadorRepeticiones(tipo.umbralAbajo, tipo.umbralArriba)
