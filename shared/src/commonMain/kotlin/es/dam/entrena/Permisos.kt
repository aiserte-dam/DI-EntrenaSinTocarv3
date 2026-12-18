package es.dam.entrena

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Los recursos que piden permiso. */
enum class Recurso(val nombre: String) { CAMARA("acceso a la cámara"), MICROFONO("acceso al micrófono") }

/** Para qué se usa cada uno: se le explica al usuario antes de pedirlo (Tema 1, privacidad). */
val MOTIVOS = mapOf(
    Recurso.CAMARA to "La cámara te mira para contar tus repeticiones y ver si pones los brazos en cruz. " +
        "Las imágenes se analizan en el propio dispositivo y no se guardan ni se envían.",
    Recurso.MICROFONO to "El micrófono sirve para obedecer tus órdenes («pausa», «sigue»...). " +
        "Solo se escucha durante el entrenamiento.",
)

/** Igual que en el Tema 4: estado del permiso y las dos acciones posibles. */
class Permiso(val estado: EstadoPermiso, val pedir: () -> Unit, val abrirAjustes: () -> Unit)

@Composable
expect fun rememberPermiso(recurso: Recurso): Permiso

/** La tarjeta de Figma para un recurso, rellena con su permiso. */
@Composable
fun TarjetaDe(recurso: Recurso, modifier: Modifier = Modifier) {
    val permiso = rememberPermiso(recurso)
    TarjetaPermiso(permiso.estado, recurso.nombre, MOTIVOS.getValue(recurso), permiso.pedir, permiso.abrirAjustes, modifier)
}

/** Muestra [contenido] solo con el permiso concedido; si no, la tarjeta de Figma. */
@Composable
fun ConPermiso(recurso: Recurso, contenido: @Composable () -> Unit) {
    val permiso = rememberPermiso(recurso)
    if (permiso.estado == EstadoPermiso.CONCEDIDO) contenido()
    else TarjetaPermiso(permiso.estado, recurso.nombre, MOTIVOS.getValue(recurso), permiso.pedir, permiso.abrirAjustes)
}
