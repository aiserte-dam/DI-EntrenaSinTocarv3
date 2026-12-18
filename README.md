# Entrena sin tocar

Práctica evaluable · Desarrollo de Interfaces · 2.º DAM · Fases 1 a 7 (Temas 2 a 8)

App de entrenamiento en casa que se usa **sin tocar el dispositivo**. El móvil se apoya en el suelo a 2–3 metros. La app cuenta sentadillas y zancadas con la cámara y obedece a la **voz**, a los **gestos de la mano**, a la **postura** y a la **sonrisa**. Antes de entrenar, la **Zona RA** coloca una esterilla virtual en el suelo y dice a qué distancia está el móvil. Funciona en un **móvil Android** y en el **ordenador** con el mismo `commonMain`. Todo se puede hacer también **tocando la pantalla**.

## Cómo ejecutarla

Se necesita IntelliJ IDEA o Android Studio con el plugin *Kotlin Multiplatform* (AGP 9.1, Gradle 9.3.1, Kotlin 2.4.10).

1. *File → Open* → esta carpeta y espera a que sincronice. La primera vez hace falta Internet: Gradle descarga las librerías, los modelos de visión del ordenador (`~/.di-modelos`: postura, palma, mano, cara y sonrisa), el modelo de voz de Vosk (`~/.vosk`, unos 40 MB) y el modelo de gestos del móvil (`androidApp/src/main/assets/gesture_recognizer.task`, unos 8 MB).
2. **Móvil:** conecta el móvil con la depuración USB activada y ejecuta la configuración **androidApp** ▶. Para la Zona RA hace falta un móvil compatible con ARCore y los *Servicios de Google Play para RA*.
3. **Ordenador:** panel **Gradle** → `EntrenaSinTocar → desktopApp → Tasks → compose desktop → run`. Para la Zona RA, imprime `marcador_7.png` de forma que el cuadrado negro mida **15 cm** de lado; hace de suelo.
4. **Tests:** panel **Gradle** → `shared → Tasks → verification → jvmTest` (o `./gradlew :shared:jvmTest`).

**Sin cámara o sin micrófono** (para probar):
- **Entrenamiento:** el interruptor *Sin cámara: usar el maniquí* muestra deslizadores para la rodilla y los brazos, otro para *salir del encuadre* y botones para la **mano** (✋ palma, 👍 pulgar, ✌ victoria o ninguno).
- **Resumen:** *Sin cámara: simular la sonrisa* muestra un deslizador de sonrisa.
- **Zona RA (ordenador):** *Sin cámara: imagen de prueba con el marcador*, con un deslizador para la distancia.
- Con *Panel de medidas y orden escrita* (Entrenamiento), y en la Zona RA y el Resumen, hay un campo para escribir órdenes. Lo escrito pasa por el mismo intérprete que la voz.

## Pantallas

| Pantalla | Qué hace |
|---|---|
| Inicio | Permisos de cámara y micrófono con la *Tarjeta de permiso* (sin pedir, concedido y denegado con *Abrir Ajustes*), elección de rutina y acceso a la **Zona RA** |
| Zona RA | **Cámara trasera.** Buscar el suelo, colocar y quitar la esterilla (voz, toque en el suelo o botón) y ver la distancia del móvil con un consejo («Demasiado cerca», «Distancia buena para entrenar», «Demasiado lejos»). Componente *Instrucción de RA* |
| Cambio de cámara | Transición que explica que se apaga la cámara trasera y se enciende la frontal (en pantalla y en voz alta). Continúa sola a los 8 s o con el botón |
| Entrenamiento | **Cámara frontal** con esqueleto y *Marcador de encuadre*, contador grande, ejercicio y objetivo, cronómetro, *Indicador de voz*, barra de la postura de pausa, *Acción mantenida* del gesto de la mano, botones, ayuda de comandos y panel de medidas |
| Resumen | Repeticiones por ejercicio, tiempo total, últimas órdenes con su origen y **guardar como favorito con una sonrisa** (o por voz o con botón). La cámara frontal se apaga al guardarla |

Rutinas: **Suave** (sentadillas 8 · zancadas 8 · sentadillas 8) e **Intensa** (sentadillas 15 · zancadas 16 · sentadillas 20).

## Órdenes admitidas (mapa de órdenes)

| Acción | Voz (y sinónimos) | Gesto | Postura | Cara | Toque |
|---|---|---|---|---|---|
| Empezar / seguir | «empezar», «sigue» (también: empieza, comenzar, comienza, seguir, continuar, continúa, reanudar, vamos, adelante) | — | Brazos en cruz 2 s (al principio o en pausa) | — | Botón ▶ |
| Pausa | «pausa», «para» (también: parar, espera, detente, alto, stop, descanso) | ✋ Palma abierta | Brazos en cruz 2 s (en marcha) | — | Botón ⏸ |
| Siguiente ejercicio | «siguiente» (también: próximo, salta, saltar, otro) | 👍 Pulgar arriba | — | — | Botón ⏭ |
| Terminar | «terminar» (también: termina, acabar, acaba, finalizar, fin) | — | — | — | Botón ■, con confirmación |
| Ayuda | «ayuda» (también: ayúdame, comandos, órdenes) | — | — | — | Botón ? |
| Favorito (Resumen) | «favorito» (también: favorita, guardar, guarda, me gusta) | — | — | 😊 Sonrisa 0,8 s | Botón ☆ |
| Colocar / quitar (Zona RA) | «colocar», «quitar» (también: coloca, colócala, quita, quítala) | — | — | — | Toque en el suelo / botón |

- **Gestos:** cuentan si se ven con más del 60 % de confianza en **5 imágenes seguidas**. Para repetir hay que bajar la mano. La barra de *Acción mantenida* muestra el gesto que se ve, cuánto falta y lo que ha hecho. Los demás gestos se ven, pero no son órdenes.
- **Sonrisa:** más del 80 % durante **0,8 s**. Para que otra cuente hay que dejar de sonreír (menos del 30 %).
- **Escucha continua** en Zona RA, Entrenamiento y Resumen: no hay que pulsar nada para hablar.
- **Se busca en todas las alternativas** que devuelve el reconocedor, hasta 5 en Android y 3 en el ordenador.
- Se comparan **palabras enteras y sin tildes**: «para» es una orden y «parada» no; «colócala» es una orden y «colócate» no.
- Lo que no es una orden muestra **«No te he entendido»** en el *Indicador de voz*, y la app también lo dice en voz alta.

## Cómo está hecho (requisitos de integración)

1. **Una sola entrada:** `ControlEntrenamiento.orden(accion, origen, ahora)` (commonMain) recibe **todas** las órdenes con su origen: `VOZ`, `GESTO`, `POSTURA`, `CARA` y `TOQUE`, también las de la Zona RA. Si la misma acción llega dos veces en menos de 1 s, venga de donde venga, la segunda se ignora y queda apuntada en el historial como *repetida*.
   - La postura entra por `nuevaPostura`, los gestos por `nuevoGesto` (con el `Estabilizador` del Tema 7) y la cara por `nuevaCara`. Los tres acaban llamando a `orden`.
   - Colocar y quitar la esterilla también son órdenes. `ControlEntrenamiento` decide si tienen sentido (suelo encontrado, esterilla colocada) y la escena de RA obedece a sus contadores `colocarPedido` y `quitarPedido`.
   - En la Zona RA solo valen colocar, quitar y ayuda. Los gestos y «empezar» no hacen nada hasta entrenar.
2. **Mapa de órdenes completo:** `Ordenes.kt` (`SINONIMOS` y `AYUDA_ORDENES`, que se ve en la ayuda) y `Gestos.kt` (`ACCION_DE_GESTO`).
3. **Avance automático:** al llegar al objetivo, la app anuncia el siguiente ejercicio en pantalla y en voz alta y, 3 s después, pasa a él (`tick`). Si en esos 3 s se pide pausa (voz, palma, postura o botón), no avanza.
4. **Una sola cámara a la vez:** la Zona RA usa la trasera (ARCore) y Entrenamiento y Resumen, la frontal. Cada cámara se enciende al entrar en su pantalla y se apaga al salir. En Entrenamiento, **una sola cámara frontal** analiza a la vez el cuerpo y la mano. La pantalla *Cambio de cámara* lo explica al pasar de la Zona RA al Entrenamiento.
5. **Accesibilidad:** cada estado tiene color, icono y texto (*Indicador de voz*, *Marcador de encuadre*, *Acción mantenida*, *Instrucción de RA*). El indicador de voz, el contador, el anuncio, la *Acción mantenida* y la *Instrucción de RA* son **regiones vivas**. Los botones de la app (`BotonGrande` y `BotonSecundario`) miden **64 dp** (56 o más).
6. **Solo se cuenta con datos fiables:** sin encuadre correcto o en pausa no se cuenta, y la pantalla dice por qué (`motivoNoCuenta`). El esqueleto se pone naranja.
7. **La app no se obedece a sí misma:** ninguna frase de `Frases` contiene una orden, y lo comprueba el test `ningunaFraseDeLaAppContieneUnaOrden`, también con las frases nuevas («Esterilla en el suelo», «Esterilla retirada», «Cambio a la cámara frontal…»).
8. **Android y ordenador** con el mismo `commonMain`. Solo las cámaras, los modelos, la RA, la voz y los permisos tienen un `actual` en cada plataforma.

**Conflictos entre modalidades.**
- Si la voz, un gesto o un botón cambian la fase mientras el usuario tiene los brazos en cruz, la cuenta de la postura vuelve a cero. Así no se deshace la orden en cuanto se cumplen los 2 s.
- Si se dice «pausa» y a la vez se enseña la palma, la segunda orden llega en menos de 1 s y se ignora.
- Un gesto mantenido no repite la orden: hay que bajar la mano.

### Herramientas de aprendizaje automático y RA

| | Android | Ordenador |
|---|---|---|
| Postura | ML Kit Pose Detection (en el dispositivo) | MediaPipe Pose (ONNX, OpenCV Zoo) con OpenCV DNN |
| Gestos de la mano | MediaPipe Gesture Recognizer (`gesture_recognizer.task`) | Detector de palma + 21 puntos de la mano (ONNX, OpenCV Zoo) y reglas sobre los dedos |
| Cara y sonrisa | ML Kit Face Detection (probabilidad de sonrisa) | Clasificadores Haar de OpenCV (cara y sonrisa) |
| RA (suelo y distancia) | ARCore con SceneView: planos horizontales, ancla y distancia cámara–ancla | Marcador ArUco impreso (OpenCV) y `solvePnP` para la distancia |
| Voz a texto | `SpeechRecognizer` del sistema, relanzado tras cada frase | Vosk (`vosk-model-small-es-0.42`) con gramática de órdenes, sin Internet |
| Texto a voz | `TextToSpeech` | Voz del sistema (PowerShell / `say` / `espeak-ng`) |

### Umbrales de los contadores

Están en `Ejercicios.kt`, en el objeto `Umbrales`. Se han calibrado con los ángulos medidos en el *Panel de medidas*. Los datos están en el informe.

| Ejercicio | Ángulo que se mide | Abajo | Arriba |
|---|---|---|---|
| Sentadillas | Media de las dos rodillas | < 100° | > 160° |
| Zancadas | La rodilla más doblada | < 110° | > 155° |

## Archivos principales (`shared/src/commonMain/kotlin/es/dam/entrena`)

| Archivo | Qué hay |
|---|---|
| `ControlEntrenamiento.kt` | Entrada única de órdenes, fases, conteo, gestos, sonrisa, Zona RA, avance automático y tiempo |
| `Ordenes.kt` | Acciones, orígenes, sinónimos, intérprete, frases habladas y mapa de órdenes de la ayuda |
| `Gestos.kt` | Fase 6: `Gesto`, `Cara`, `Estabilizador`, gestos que son órdenes y las cámaras `CamaraEntrenamiento` / `CamaraCara` (expect) |
| `RA.kt` | Fase 7: `EstadoRA`, `EscenaRA` (expect), componente *Instrucción de RA*, distancia y consejo |
| `Ejercicios.kt` | Rutinas, umbrales y contador con histéresis |
| `Voz.kt` | Contrato `Reconocedor` / `Hablante` (expect) y escucha continua |
| `IndicadorVoz.kt`, `MarcadorEncuadre.kt`, `TarjetaPermiso.kt`, `AccionMantenida.kt` | Componentes de Figma |
| `PantallaInicio.kt`, `PantallaZonaRA.kt` (con *Cambio de cámara*), `PantallaEntrenamiento.kt`, `PantallaResumen.kt` | Las pantallas |
| `Maniqui.kt`, `CamaraCaraConSimulador.kt` | Simuladores sin cámara (cuerpo, mano y sonrisa) |
| `Tema.kt` | Variables de color y tamaños de Figma |

Tests (`shared/src/commonTest`): los de los Temas 6, 7 y 8, los de `ControlEntrenamiento` y los de integración de las fases 6 y 7 (`IntegracionTest.kt`).

## Pruebas y limitaciones

- **Informe de herramientas:** `Informe_herramientas_EntrenaSinTocar_IserteTena.pdf`, con las medidas tomadas en el ordenador.
- **Tests:** 90 pruebas en `commonTest` (Temas 6, 7 y 8, `ControlEntrenamiento` e integración de las fases 6 y 7), todas en verde con `jvmTest`.
- **Ordenador:** probado el flujo completo con cámara web y micrófono: Inicio → Zona RA (marcador impreso) → Cambio de cámara → Entrenamiento (postura, gestos y voz) → Resumen (sonrisa).
- **Android:** no dispongo de un móvil Android, por lo que la app se ha probado en la versión de escritorio (cámara web y micrófono reales) y no hay vídeo en un móvil real. Se entrega, como demostración parcial, [una grabación de 2 minutos en el ordenador](https://gvaedu-my.sharepoint.com/:v:/r/personal/aliiseten2_alu_edu_gva_es/_layouts/15/stream.aspx?id=%2Fpersonal%2Faliiseten2_alu_edu_gva_es%2FDocuments%2F2CURSO%2FDI%2FDI_EntrenaSinTocar_demo_IserteTena.mp4&share=cQp0sQDBLawiR6p-VHVhitdlEgUD9Skr0wif-hLx_OUV6j9hCw) con la webcam y el micrófono reales (voz, gestos de palma y pulgar, encuadre y panel de medidas); no cubre todas las filas del mapa de órdenes. La versión Android está implementada con las mismas herramientas de los temas (ML Kit, MediaPipe Gesture Recognizer y ARCore con SceneView) y comparte todo el `commonMain` con la de escritorio.
- **Zona RA:** en el ordenador se muestra con el marcador ArUco impreso (`marcador_7.png` a 15 cm), que hace de suelo, como en el ejemplo del Tema 8. La distancia se calcula con `solvePnP` y una cámara sin calibrar, así que tiene un error aproximado del 20 %.

## Qué ha hecho cada miembro

Práctica realizada **de forma individual** por **Alicia Iserte Tena**: informe de herramientas, diseño en Figma, proyecto KMP (Android y ordenador), voz, postura, gestos y sonrisa, Zona RA e integración en `ControlEntrenamiento` y tests.

## Base y licencias

El proyecto parte de los ejemplos de los Temas 4 a 8 del módulo.

**Modelos 3D**

| Modelo | Origen | Licencia |
|---|---|---|
| `androidApp/src/main/assets/models/esterilla.glb` (esterilla de 0,6 × 1,8 m) | Ejemplo del Tema 8 del módulo, generado con el script `generar_esterilla.py` (NuiLab) | Modelo propio del material del curso, sin licencia de terceros |
| `marcador_7.png` (marcador ArUco 4×4 n.º 7) | Generado con OpenCV (`Objdetect.generateImageMarker`) | Apache 2.0 (OpenCV) |

**Modelos de aprendizaje automático:** ML Kit Pose y Face Detection (Google, términos de ML Kit), MediaPipe Gesture Recognizer (Apache 2.0), modelos de OpenCV Zoo: MediaPipe Pose, detección de palma y puntos de la mano (Apache 2.0), clasificadores Haar de OpenCV (licencia BSD de Intel / OpenCV), Vosk `vosk-model-small-es-0.42` (Apache 2.0). Librerías: SceneView (Apache 2.0) y ARCore (Google).
