package es.dam.entrena

/** Lo que el usuario puede pedir. Es igual venga de la voz, de la postura o de un toque. */
enum class Accion(val nombre: String) {
    EMPEZAR("Empezar / seguir"),
    PAUSA("Pausa"),
    SIGUIENTE("Siguiente ejercicio"),
    TERMINAR("Terminar"),
    AYUDA("Ayuda"),
    FAVORITO("Favorito"),
    COLOCAR("Colocar esterilla"),   // Fase 7: solo en la Zona RA
    QUITAR("Quitar esterilla"),     // Fase 7: solo en la Zona RA
}

/** De dónde viene cada orden (requisito 1: ControlEntrenamiento la recibe con su origen). */
enum class Origen(val nombre: String, val icono: String) {
    VOZ("voz", "🎤"),
    GESTO("gesto", "✋"),       // Fase 6: palma abierta, pulgar arriba
    POSTURA("postura", "🙆"),
    CARA("cara", "😊"),         // Fase 6: sonrisa mantenida
    TOQUE("toque", "👆"),
}

/**
 * Mapa de órdenes de VOZ (requisito 2). Las dos primeras de cada lista son las del enunciado;
 * el resto son sinónimos para que la app entienda a más gente (rúbrica c, 9-10).
 * Se comparan palabras enteras y sin tildes: «para» es una orden, pero «parada» no.
 */
val SINONIMOS: Map<Accion, List<String>> = mapOf(
    Accion.EMPEZAR to listOf("empezar", "sigue", "empieza", "comenzar", "comienza", "seguir", "continuar", "continua", "reanudar", "vamos", "adelante"),
    Accion.PAUSA to listOf("pausa", "para", "parar", "espera", "detente", "alto", "stop", "descanso"),
    Accion.SIGUIENTE to listOf("siguiente", "proximo", "salta", "saltar", "otro"),
    Accion.TERMINAR to listOf("terminar", "termina", "acabar", "acaba", "finalizar", "fin"),
    Accion.AYUDA to listOf("ayuda", "ayudame", "comandos", "ordenes"),
    Accion.FAVORITO to listOf("favorito", "favorita", "guardar", "guarda", "megusta"),
    Accion.COLOCAR to listOf("colocar", "coloca", "colocala"),   // Fase 7
    Accion.QUITAR to listOf("quitar", "quita", "quitala"),        // Fase 7
)

/** Minúsculas, sin tildes ni signos y sin espacios de más: «¡Sígue!» → «sigue». */
fun limpiar(frase: String): String {
    val sinTildes = frase.lowercase()
        .replace('á', 'a').replace('é', 'e').replace('í', 'i').replace('ó', 'o').replace('ú', 'u').replace('ü', 'u')
    return sinTildes.replace(Regex("[^\\p{L}\\p{N} ]"), " ").replace(Regex(" +"), " ").trim()
        .replace("me gusta", "megusta")               // la única orden de dos palabras se junta en una
}

/** Primera acción que aparece en UNA frase, o null. */
fun accionEnFrase(frase: String): Accion? {
    val palabras = limpiar(frase).split(" ")
    // Se recorren las palabras en orden: «para, sigue» → PAUSA (la primera que se dice).
    for (palabra in palabras) {
        for ((accion, lista) in SINONIMOS) if (palabra in lista) return accion
    }
    return null
}

/**
 * El reconocedor devuelve varias alternativas («para», «parra», «cara»...), de más a menos probable.
 * Se busca una orden en TODAS (rúbrica c): la primera alternativa que contenga una orden gana.
 */
fun interpretar(alternativas: List<String>): Accion? = alternativas.firstNotNullOfOrNull { accionEnFrase(it) }

/**
 * Todo lo que la app dice en voz alta. Requisito 5: «la app no se obedece a sí misma»,
 * así que NINGUNA de estas frases puede contener una orden (lo comprueba OrdenesTest).
 * Por eso se dice «Descansamos» en vez de «Pausa» y «Ahora, zancadas» en vez de «Siguiente».
 */
object Frases {
    fun bienvenida(rutina: Rutina) = "Rutina ${rutina.nombre.lowercase()}. Colócate a dos o tres metros y cuando quieras, arrancamos."
    fun arranque(e: Ejercicio) = "Arrancamos con ${e.tipo.nombre.lowercase()}. Objetivo: ${e.objetivo}."
    const val PAUSADO = "Descansamos un momento."
    fun reanudado(e: Ejercicio) = "Seguimos con ${e.tipo.nombre.lowercase()}."
    fun objetivoConseguido(siguiente: Ejercicio?) =
        if (siguiente == null) "¡Objetivo conseguido! Era el último ejercicio."
        else "¡Objetivo conseguido! En tres segundos, ${siguiente.tipo.nombre.lowercase()}: ${siguiente.objetivo} repeticiones."
    fun cambio(e: Ejercicio) = "Ahora, ${e.tipo.nombre.lowercase()}. Objetivo: ${e.objetivo}."
    const val COMPLETADO = "Entrenamiento completado. ¡Buen trabajo!"
    const val AYUDA = "Tienes la lista en la pantalla."   // ni «ayuda» ni «órdenes»: son órdenes
    const val GUARDADA = "Rutina guardada entre tus preferidas."
    const val NO_ENTENDIDO = "No te he entendido. Mira la pantalla."
    const val NO_CUENTO = "No te veo entero. Aléjate un poco."
    // Fase 7. Tampoco contienen órdenes: «colocada» y «retirada» no son «colocar» ni «quitar».
    const val ESTERILLA_COLOCADA = "Esterilla en el suelo. Mira la distancia en la pantalla."
    const val ESTERILLA_QUITADA = "Esterilla retirada."
    const val CAMBIO_CAMARA = "Cambio a la cámara frontal. Apoya el móvil de pie, con la pantalla hacia ti."

    /** Todas las frases posibles, para el test del requisito 5. */
    fun todas(): List<String> = buildList {
        for (r in Rutina.entries) {
            add(bienvenida(r))
            r.ejercicios.forEach { add(arranque(it)); add(reanudado(it)); add(cambio(it)); add(objetivoConseguido(it)) }
        }
        add(objetivoConseguido(null))
        addAll(listOf(PAUSADO, COMPLETADO, AYUDA, GUARDADA, NO_ENTENDIDO, NO_CUENTO, ESTERILLA_COLOCADA, ESTERILLA_QUITADA, CAMBIO_CAMARA))
    }
}

/** Una fila del mapa de órdenes: la misma acción por cada modalidad («—» = no se puede). */
class FilaAyuda(val accion: String, val voz: String, val gesto: String, val postura: String, val cara: String, val toque: String)

/** Texto de la ayuda en pantalla (principio de descubribilidad): el mapa de órdenes completo. */
val AYUDA_ORDENES: List<FilaAyuda> = listOf(
    FilaAyuda("Empezar / seguir", "«empezar», «sigue»", "—", "Brazos en cruz 2 s (parado o en pausa)", "—", "Botón ▶"),
    FilaAyuda("Pausa", "«pausa», «para»", "✋ Palma abierta", "Brazos en cruz 2 s (en marcha)", "—", "Botón ⏸"),
    FilaAyuda("Siguiente ejercicio", "«siguiente»", "👍 Pulgar arriba", "—", "—", "Botón ⏭"),
    FilaAyuda("Terminar", "«terminar»", "—", "—", "—", "Botón ■ (con confirmación)"),
    FilaAyuda("Ayuda", "«ayuda»", "—", "—", "—", "Botón ?"),
    FilaAyuda("Favorito (Resumen)", "«favorito»", "—", "—", "😊 Sonrisa 0,8 s", "Botón ☆"),
    FilaAyuda("Colocar / quitar (Zona RA)", "«colocar», «quitar»", "—", "—", "—", "Toque en el suelo / botón"),
)
