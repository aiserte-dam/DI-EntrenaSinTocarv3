package es.dam.entrena

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Cámara de cara del Resumen con interruptor «Sin cámara» (como FuenteCara del Tema 7).
 * Sin cámara, un deslizador de sonrisa (0 a 100 %) que se manda unas 15 veces por segundo,
 * igual que haría la cámara con cada imagen.
 */
@Composable
fun CamaraCaraConSimulador(modifier: Modifier = Modifier, alDetectar: (Cara) -> Unit) {
    var sinCamara by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = sinCamara, onCheckedChange = { sinCamara = it })
            Text("Sin cámara: simular la sonrisa", fontSize = 18.sp, color = Colores.textoSuave)
        }
        if (sinCamara) {
            var sonrisa by remember { mutableFloatStateOf(0f) }
            val s by rememberUpdatedState(sonrisa)
            val avisar by rememberUpdatedState(alDetectar)
            Text("Sonrisa: ${(sonrisa * 100).toInt()} %", fontSize = 18.sp, color = Colores.textoSuave)
            Slider(value = sonrisa, onValueChange = { sonrisa = it })
            LaunchedEffect(Unit) {
                while (true) { avisar(Cara(true, s, 1f, 1f)); delay(66) }
            }
        } else {
            CamaraCara(Modifier.fillMaxWidth().aspectRatio(3f / 4f), alDetectar)
        }
    }
}
