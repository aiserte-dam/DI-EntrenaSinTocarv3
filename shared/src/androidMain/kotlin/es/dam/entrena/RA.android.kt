package es.dam.entrena

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import com.google.ar.core.Anchor
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Frame
import com.google.ar.core.Plane
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState
import io.github.sceneview.ar.ARSceneView
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelInstance
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberOnGestureListener
import kotlin.math.abs
import kotlin.math.sqrt

// Fase 7 (Tema 8) en el móvil: ARCore con SceneView y la cámara TRASERA (ARCore siempre usa la trasera).

actual val comoBuscar = "Mueve el móvil despacio apuntando al suelo"
actual val comoColocar = "Toca la rejilla para colocar la esterilla"

@Composable
actual fun compatibilidadRA(): String {
    val context = LocalContext.current
    return when (ArCoreApk.getInstance().checkAvailability(context)) {
        ArCoreApk.Availability.SUPPORTED_INSTALLED -> "✅ Compatible con RA"
        ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED,
        ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD -> "⚠ Falta instalar o actualizar «Servicios de Google Play para RA»"
        ArCoreApk.Availability.UNSUPPORTED_DEVICE_NOT_CAPABLE -> "❌ Este móvil no es compatible con RA"
        else -> "… Comprobando la RA"
    }
}

@Composable
actual fun EscenaRA(modifier: Modifier, colocar: Int, quitar: Int, alTocar: () -> Unit, alCambiar: (EstadoRA) -> Unit) {
    val motor = rememberEngine()
    val cargador = rememberModelLoader(motor)
    val modelo = rememberModelInstance(cargador, "models/esterilla.glb")   // null mientras carga
    val avisar by rememberUpdatedState(alCambiar)
    val tocar by rememberUpdatedState(alTocar)

    var ancla by remember { mutableStateOf<Anchor?>(null) }
    var suelo by remember { mutableStateOf(false) }
    var distancia by remember { mutableStateOf<Float?>(null) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var tamano by remember { mutableStateOf(IntSize.Zero) }
    val ultimoFrame = remember { arrayOfNulls<Frame>(1) }
    // Dónde tocó el usuario por última vez: ahí se coloca cuando llegue la orden COLOCAR (origen TOQUE).
    val toquePendiente = remember { arrayOfNulls<Pair<Float, Float>>(1) }

    // La orden COLOCAR (voz, toque o botón) llega desde ControlEntrenamiento como un contador.
    LaunchedEffect(colocar) {
        if (colocar == 0) return@LaunchedEffect
        // Si no se ha tocado, se coloca en el centro de la imagen, un poco por debajo (donde suele estar el suelo).
        val (x, y) = toquePendiente[0] ?: (tamano.width / 2f to tamano.height * 0.6f)
        toquePendiente[0] = null
        val impacto = ultimoFrame[0]?.hitTest(x, y)?.firstOrNull { it.trackable is Plane }
        impacto?.createAnchor()?.let { nueva -> ancla?.detach(); ancla = nueva }
    }
    LaunchedEffect(quitar) { ancla?.detach(); ancla = null; distancia = null }
    LaunchedEffect(suelo, ancla, distancia, aviso) { avisar(EstadoRA(suelo, ancla != null, distancia, aviso)) }

    ARSceneView(
        modifier = modifier.onSizeChanged { tamano = it },
        engine = motor,
        modelLoader = cargador,
        planeRenderer = ancla == null,                       // rejilla solo mientras no hay nada colocado
        sessionConfiguration = { _, config ->
            config.planeFindingMode = Config.PlaneFindingMode.HORIZONTAL   // solo suelos y mesas
        },
        onTrackingFailureChanged = { razon ->
            aviso = when (razon) {
                null, TrackingFailureReason.NONE -> null
                TrackingFailureReason.INSUFFICIENT_LIGHT -> "Hay poca luz"
                TrackingFailureReason.EXCESSIVE_MOTION -> "Mueve el móvil más despacio"
                TrackingFailureReason.INSUFFICIENT_FEATURES -> "Apunta a una zona con más textura"
                else -> "He perdido la referencia"
            }
        },
        onSessionUpdated = { _, frame ->
            ultimoFrame[0] = frame
            if (!suelo) suelo = frame.getUpdatedTrackables(Plane::class.java).any { it.trackingState == TrackingState.TRACKING }
            val a = ancla
            if (a != null) {
                val c = frame.camera.pose; val p = a.pose
                val dx = c.tx() - p.tx(); val dy = c.ty() - p.ty(); val dz = c.tz() - p.tz()
                val d = sqrt(dx * dx + dy * dy + dz * dz)
                val antes = distancia
                if (antes == null || abs(d - antes) > 0.05f) distancia = d
            }
        },
        onGestureListener = rememberOnGestureListener(
            onSingleTapConfirmed = { evento, _ ->
                // Toque en el suelo: se apunta dónde y se manda la orden COLOCAR (origen TOQUE).
                toquePendiente[0] = evento.x to evento.y
                tocar()
            },
        ),
    ) {
        ancla?.let { a ->
            AnchorNode(anchor = a) {
                modelo?.let { ModelNode(modelInstance = it, scaleToUnits = 1.8f) }   // 1,8 m de largo
            }
        }
    }
}
