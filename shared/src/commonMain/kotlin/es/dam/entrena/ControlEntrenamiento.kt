package es.dam.entrena

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** En qué momento del entrenamiento estamos. */
enum class Fase {
    PREPARADO,   // en la pantalla, esperando a «empezar»
    EN_MARCHA,   // contando
    PAUSA,       // no cuenta; espera a «sigue»
    AVANZANDO,   // objetivo conseguido: cuenta atrás de 3 s hasta el siguiente ejercicio
    TERMINADO,   // pantalla Resumen
}

/** Qué ha pasado con una orden. */
enum class ResultadoOrden(val texto: String) {
    ACEPTADA("hecha"),
    REPETIDA("ignorada: repetida en menos de 1 s"),
    NO_APLICA("ignorada: no tiene sentido ahora"),
}

/** Una línea del historial de órdenes (se ve en el Resumen). */
data class RegistroOrden(val accion: Accion, val origen: Origen, val resultado: ResultadoOrden, val segundo: Long)

/**
 * REQUISITO 1. Todas las órdenes de la app llegan aquí, vengan de la voz, de un gesto, de la postura,
 * de la cara o de un toque, y siempre con su [Origen]. Esta clase decide qué hacer; las pantallas solo
 * la llaman y la pintan. También las de la Zona RA (colocar / quitar la esterilla).
 *
 * - Está en commonMain y no sabe nada de Android ni del ordenador (requisito 6).
 * - El tiempo se le pasa en cada llamada ([ahora] en ms): así los tests pueden simular segundos.
 * - Sus propiedades son estado de Compose: si cambian, la pantalla se repinta sola.
 *
 * @param hablar lo que la app dice en voz alta (en la app, el Hablante; en los tests, una lista).
 */
class ControlEntrenamiento(val rutina: Rutina, private val hablar: (String) -> Unit = {}) {

    // ---------- Estado que pintan las pantallas ----------
    var fase by mutableStateOf(Fase.PREPARADO)
        private set
    var indice by mutableIntStateOf(0)
        private set
    /** Repeticiones hechas en cada ejercicio de la rutina. */
    val repeticiones = mutableStateListOf<Int>().apply { repeat(rutina.ejercicios.size) { add(0) } }
    /** Todas las órdenes recibidas, también las ignoradas. */
    val historial = mutableStateListOf<RegistroOrden>()
    var ayudaVisible by mutableStateOf(false)
        private set
    var favorito by mutableStateOf(false)
        private set
    /** Anuncio grande en pantalla (avance automático, pausa...). */
    var anuncio by mutableStateOf(Frases.bienvenida(rutina))
        private set
    /** Por qué NO se está contando ahora mismo (requisito 4). null = se está contando. */
    var motivoNoCuenta by mutableStateOf<String?>("Di «empezar», pulsa ▶ o pon los brazos en cruz 2 s")
        private set
    /** Progreso de la postura de pausa (barra de 0 a 1). */
    var progresoCruz by mutableFloatStateOf(0f)
        private set
    /** Segundos que quedan para pasar al siguiente ejercicio (solo en AVANZANDO). */
    var cuentaAtras by mutableIntStateOf(0)
        private set
    var tiempoMs by mutableLongStateOf(0L)
        private set
    var encuadreActual by mutableStateOf(Encuadre.SIN_PERSONA)
        private set

    // ---------- Panel de medidas (para el informe y para calibrar los umbrales) ----------
    var anguloActual by mutableStateOf<Float?>(null)
        private set
    var ultimaRepeticion by mutableStateOf<Pair<Float, Float>?>(null)
        private set
    var imagenesPorSegundo by mutableFloatStateOf(0f)
        private set

    // ---------- Fase 6: gestos y sonrisa (componente «Acción mantenida») ----------
    /** Gesto que se ve ahora ("None" si ninguno o poco seguro). */
    var gestoVisto by mutableStateOf("None")
        private set
    /** De 0 a 1: cuánto falta para que el gesto visto cuente (solo si es una orden). */
    var progresoGesto by mutableFloatStateOf(0f)
        private set
    /** Acción que ha hecho el gesto que se mantiene ahora (null si aún no ha hecho nada). */
    var gestoHecho by mutableStateOf<Accion?>(null)
        private set
    /** De 0 a 1: cuánto falta para que la sonrisa cuente (0,8 s). */
    var progresoSonrisa by mutableFloatStateOf(0f)
        private set
    /** Tras una sonrisa que ha contado, hay que dejar de sonreír para que otra cuente. */
    var esperarSoltarSonrisa by mutableStateOf(false)
        private set

    // ---------- Fase 7: Zona RA ----------
    /** true mientras se está en la Zona RA: ahí solo valen colocar, quitar y ayuda. */
    var enZonaRA by mutableStateOf(false)
        private set
    /** Lo último que ha contado la escena de RA (suelo, esterilla, distancia, avisos). */
    var estadoRA by mutableStateOf(EstadoRA())
        private set
    /** La escena coloca / quita la esterilla cada vez que cambian estos contadores. */
    var colocarPedido by mutableIntStateOf(0)
        private set
    var quitarPedido by mutableIntStateOf(0)
        private set

    val ejercicioActual: Ejercicio get() = rutina.ejercicios[indice]
    val siguienteEjercicio: Ejercicio? get() = rutina.ejercicios.getOrNull(indice + 1)

    // ---------- Estado interno ----------
    private var inicioMs: Long? = null                 // primer instante recibido (para el historial)
    private val ultimaVez = mutableMapOf<Accion, Long>()
    private var contador = contadorPara(ejercicioActual.tipo)
    private val cruz = PosturaMantenida(2000)
    private var avanceEnMs = 0L
    private var acumuladoMs = 0L
    private var marchaDesdeMs: Long? = null
    private var ultimaImagenMs: Long? = null
    private var ultimoAvisoEncuadreMs = -10_000L
    private val estabilizador = Estabilizador(IMAGENES_GESTO)
    private var sonrisaDesde: Long? = null

    // =====================================================================================
    // 1. La única entrada de órdenes
    // =====================================================================================

    /**
     * Recibe una orden. Si la MISMA acción se aceptó hace menos de 1 s (venga de donde venga),
     * se ignora: así «pausa» dicho mientras se pulsa el botón de pausa no se ejecuta dos veces.
     */
    fun orden(accion: Accion, origen: Origen, ahora: Long): ResultadoOrden {
        val previa = ultimaVez[accion]
        val resultado = when {
            previa != null && ahora - previa < 1000 -> ResultadoOrden.REPETIDA
            aplicar(accion, origen, ahora) -> ResultadoOrden.ACEPTADA.also { ultimaVez[accion] = ahora }
            else -> ResultadoOrden.NO_APLICA
        }
        historial.add(RegistroOrden(accion, origen, resultado, segundo(ahora)))
        return resultado
    }

    private fun aplicar(accion: Accion, origen: Origen, ahora: Long): Boolean {
        // En la Zona RA todavía no se entrena: «empezar», «pausa»… no tienen sentido ahí.
        if (enZonaRA && accion !in ACCIONES_ZONA_RA) return false
        val antes = fase
        val hecho = when (accion) {
            Accion.EMPEZAR -> when (fase) {
                Fase.PREPARADO -> { ponerEnMarcha(ahora); decir(Frases.arranque(ejercicioActual)); true }
                Fase.PAUSA ->
                    // Si se pausó durante la cuenta atrás, el ejercicio ya estaba hecho: se pasa al siguiente.
                    if (repeticiones[indice] >= ejercicioActual.objetivo) { pasarAlSiguiente(ahora, Fase.EN_MARCHA); true }
                    else { ponerEnMarcha(ahora); decir(Frases.reanudado(ejercicioActual)); true }
                else -> false
            }
            Accion.PAUSA -> when (fase) {
                Fase.EN_MARCHA, Fase.AVANZANDO -> {   // en AVANZANDO, la pausa cancela el avance automático
                    pararReloj(ahora); fase = Fase.PAUSA; anuncio = "⏸ EN PAUSA"; decir(Frases.PAUSADO); true
                }
                else -> false
            }
            Accion.SIGUIENTE -> when (fase) {
                Fase.TERMINADO -> false
                Fase.PAUSA -> { pasarAlSiguiente(ahora, Fase.PAUSA); true }
                Fase.PREPARADO -> { pasarAlSiguiente(ahora, Fase.PREPARADO); true }
                else -> { pasarAlSiguiente(ahora, Fase.EN_MARCHA); true }
            }
            Accion.TERMINAR -> if (fase == Fase.TERMINADO) false else { terminar(ahora); true }
            Accion.AYUDA -> {
                ayudaVisible = !ayudaVisible
                if (ayudaVisible) decir(Frases.AYUDA)
                true
            }
            Accion.FAVORITO -> if (fase == Fase.TERMINADO && !favorito) { favorito = true; decir(Frases.GUARDADA); true } else false
            // Fase 7: solo en la Zona RA. Colocar necesita suelo encontrado; quitar, una esterilla colocada.
            Accion.COLOCAR -> if (enZonaRA && estadoRA.sueloEncontrado) { colocarPedido++; decir(Frases.ESTERILLA_COLOCADA); true } else false
            Accion.QUITAR -> if (enZonaRA && estadoRA.colocado) { quitarPedido++; decir(Frases.ESTERILLA_QUITADA); true } else false
        }
        // Conflicto entre modalidades: si la voz o un toque cambian la fase mientras el usuario tiene
        // los brazos en cruz, el contador de la postura vuelve a cero. Así no se deshace la orden
        // en cuanto se cumplen los 2 s de la postura.
        if (hecho && origen != Origen.POSTURA && fase != antes) cruz.reiniciar()
        return hecho
    }

    // =====================================================================================
    // 2. Lo que llega de la cámara
    // =====================================================================================

    /**
     * Cada imagen analizada: postura de pausa y conteo.
     * Solo se cuenta EN MARCHA y con encuadre CORRECTO (requisito 4).
     */
    fun nuevaPostura(p: Postura, ahora: Long) {
        medirImagenes(ahora)
        encuadreActual = encuadre(p)
        anguloActual = ejercicioActual.tipo.medir(p)

        // a) Brazos en cruz 2 s: empieza/sigue si está parado, pausa si está en marcha.
        val enCruz = brazosEnCruz(p)
        if (fase != Fase.TERMINADO && cruz.actualizar(enCruz, ahora)) {
            when (fase) {
                Fase.PREPARADO, Fase.PAUSA -> orden(Accion.EMPEZAR, Origen.POSTURA, ahora)
                Fase.EN_MARCHA, Fase.AVANZANDO -> orden(Accion.PAUSA, Origen.POSTURA, ahora)
                Fase.TERMINADO -> {}
            }
        }
        progresoCruz = cruz.progreso

        // b) Conteo: solo con datos fiables.
        val encuadreOk = encuadreActual == Encuadre.CORRECTO
        if (fase == Fase.EN_MARCHA && encuadreOk && !enCruz) {
            val grados = anguloActual
            if (grados != null && contador.nuevoAngulo(grados)) sumarRepeticion(ahora)
        }
        // Si se sale del encuadre en marcha, se avisa también hablando (como mucho cada 6 s).
        if (fase == Fase.EN_MARCHA && !encuadreOk && ahora - ultimoAvisoEncuadreMs > 6000) {
            ultimoAvisoEncuadreMs = ahora
            decir(Frases.NO_CUENTO)
        }
        actualizarMotivo()
    }

    private fun sumarRepeticion(ahora: Long) {
        repeticiones[indice] = repeticiones[indice] + 1
        ultimaRepeticion = contador.ultimaRepeticion
        val hechas = repeticiones[indice]
        if (hechas >= ejercicioActual.objetivo) {
            // REQUISITO 3. Avance automático: se anuncia y a los 3 s se pasa, salvo que pidan pausa.
            fase = Fase.AVANZANDO
            avanceEnMs = ahora + 3000
            cuentaAtras = 3
            val sig = siguienteEjercicio
            anuncio = if (sig == null) "🏁 ¡Objetivo! Terminamos en 3 s" else "✅ ¡Objetivo! En 3 s: ${sig.tipo.nombre} (${sig.objetivo})"
            decir(Frases.objetivoConseguido(sig))
        }
    }

    // =====================================================================================
    // 2 bis. Fase 6: la mano (en cada imagen de la cámara frontal) y la cara (en el Resumen)
    // =====================================================================================

    /**
     * Cada imagen analizada trae también el gesto de la mano. Un gesto es una orden (ACCION_DE_GESTO)
     * solo si se ve con confianza en [IMAGENES_GESTO] imágenes seguidas; para repetirlo hay que soltarlo.
     * Llega a [orden] con origen GESTO, así que respeta el segundo de espera como todas.
     */
    fun nuevoGesto(g: Gesto, ahora: Long) {
        val nombre = if (g.confianza > CONFIANZA_GESTO) g.nombre else "None"
        if (nombre != gestoVisto) gestoHecho = null
        gestoVisto = nombre
        val confirmado = estabilizador.confirmar(nombre)
        val accion = ACCION_DE_GESTO[nombre]
        progresoGesto = if (accion != null) estabilizador.progreso else 0f
        if (confirmado && accion != null && fase != Fase.TERMINADO && !enZonaRA) {
            if (orden(accion, Origen.GESTO, ahora) == ResultadoOrden.ACEPTADA) gestoHecho = accion
        }
    }

    /**
     * Cada imagen de la cámara de cara (Resumen). Sonrisa de más de 0,8 mantenida 0,8 s → FAVORITO con
     * origen CARA. Para que otra sonrisa cuente hay que bajar de 0,3 (histéresis, como en el Tema 7).
     */
    fun nuevaCara(c: Cara, ahora: Long) {
        val sonrisa = if (c.hayCara) c.sonrisa else 0f
        when {
            esperarSoltarSonrisa -> { progresoSonrisa = 0f; if (sonrisa < SONRISA_SOLTAR) esperarSoltarSonrisa = false }
            sonrisa > SONRISA_MINIMA -> {
                val inicio = sonrisaDesde ?: ahora.also { sonrisaDesde = it }
                progresoSonrisa = ((ahora - inicio).toFloat() / SONRISA_MS).coerceAtMost(1f)
                if (progresoSonrisa >= 1f) {
                    sonrisaDesde = null; progresoSonrisa = 0f; esperarSoltarSonrisa = true
                    orden(Accion.FAVORITO, Origen.CARA, ahora)
                }
            }
            else -> { sonrisaDesde = null; progresoSonrisa = 0f }
        }
    }

    // =====================================================================================
    // 2 ter. Fase 7: Zona RA
    // =====================================================================================

    /** La pantalla avisa al entrar y al salir de la Zona RA. Al salir se olvida el estado de la escena. */
    fun zonaRA(activa: Boolean) {
        enZonaRA = activa
        if (!activa) estadoRA = EstadoRA()
    }

    /** Lo que cuenta la escena de RA en cada cambio. */
    fun actualizarRA(e: EstadoRA) { estadoRA = e }

    // =====================================================================================
    // 3. El paso del tiempo (la pantalla lo llama cada 100 ms)
    // =====================================================================================

    fun tick(ahora: Long) {
        if (inicioMs == null) inicioMs = ahora
        if (fase == Fase.AVANZANDO) {
            val quedan = avanceEnMs - ahora
            cuentaAtras = ((quedan + 999) / 1000).toInt().coerceAtLeast(0)
            if (quedan <= 0) pasarAlSiguiente(ahora, Fase.EN_MARCHA)
        }
        tiempoMs = acumuladoMs + (marchaDesdeMs?.let { ahora - it } ?: 0L)
        actualizarMotivo()
    }

    // =====================================================================================
    // Piezas internas
    // =====================================================================================

    private fun ponerEnMarcha(ahora: Long) {
        fase = Fase.EN_MARCHA
        if (marchaDesdeMs == null) marchaDesdeMs = ahora
        anuncio = "${ejercicioActual.tipo.nombre}: ${ejercicioActual.objetivo}"
    }

    private fun pararReloj(ahora: Long) {
        marchaDesdeMs?.let { acumuladoMs += ahora - it }
        marchaDesdeMs = null
        tiempoMs = acumuladoMs
    }

    /** Pasa al siguiente ejercicio (o termina si era el último) y deja la fase en [faseNueva]. */
    private fun pasarAlSiguiente(ahora: Long, faseNueva: Fase) {
        if (siguienteEjercicio == null) { terminar(ahora); return }
        indice++
        contador = contadorPara(ejercicioActual.tipo)
        cuentaAtras = 0
        if (faseNueva == Fase.EN_MARCHA) ponerEnMarcha(ahora) else fase = faseNueva
        anuncio = "${ejercicioActual.tipo.nombre}: ${ejercicioActual.objetivo}"
        decir(Frases.cambio(ejercicioActual))
    }

    private fun terminar(ahora: Long) {
        pararReloj(ahora)
        fase = Fase.TERMINADO
        progresoCruz = 0f
        anuncio = "🏁 Entrenamiento completado"
        decir(Frases.COMPLETADO)
    }

    private fun actualizarMotivo() {
        motivoNoCuenta = when {
            fase == Fase.PREPARADO -> "Di «empezar», pulsa ▶ o pon los brazos en cruz 2 s"
            fase == Fase.PAUSA -> "⏸ En pausa: no cuento. Di «sigue» o brazos en cruz 2 s"
            fase == Fase.AVANZANDO -> "Cambio de ejercicio en $cuentaAtras s. Di «pausa» para esperar"
            fase == Fase.TERMINADO -> null
            encuadreActual == Encuadre.SIN_PERSONA -> "No te veo: no cuento"
            encuadreActual == Encuadre.PARCIAL -> "No te veo entero: no cuento"
            else -> null
        }
    }

    private fun medirImagenes(ahora: Long) {
        ultimaImagenMs?.let { previa ->
            val dt = (ahora - previa).coerceAtLeast(1)
            // Media móvil: el número no salta de una imagen a otra.
            imagenesPorSegundo = if (imagenesPorSegundo == 0f) 1000f / dt else imagenesPorSegundo * 0.9f + (1000f / dt) * 0.1f
        }
        ultimaImagenMs = ahora
    }

    private fun segundo(ahora: Long): Long {
        val inicio = inicioMs ?: ahora.also { inicioMs = it }
        return (ahora - inicio) / 1000
    }

    private fun decir(texto: String) = hablar(texto)
}

/** Las únicas órdenes que tienen sentido en la Zona RA. */
private val ACCIONES_ZONA_RA = setOf(Accion.COLOCAR, Accion.QUITAR, Accion.AYUDA)
