package es.dam.entrena

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 75 000 ms → «01:15». */
fun formatoTiempo(ms: Long): String {
    val s = ms / 1000
    return "${(s / 60).toString().padStart(2, '0')}:${(s % 60).toString().padStart(2, '0')}"
}

/** Botón principal de 64 dp de alto (la regla del curso: 56 dp o más). */
@Composable
fun RowScope.BotonGrande(texto: String, color: Color = Colores.acento, alPulsar: () -> Unit) {
    Button(
        onClick = alPulsar,
        modifier = Modifier.weight(1f).heightIn(min = Tamanos.BOTON_ALTO.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = if (color == Colores.acento) Colores.fondo else Color.White),
    ) { Text(texto, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
}

/** Botón secundario, también de 64 dp. */
@Composable
fun RowScope.BotonSecundario(texto: String, alPulsar: () -> Unit) {
    OutlinedButton(onClick = alPulsar, modifier = Modifier.weight(1f).heightIn(min = Tamanos.BOTON_ALTO.dp)) {
        Text(texto, fontSize = 20.sp, color = Colores.texto)
    }
}

/**
 * Campo de orden escrita (el enunciado lo permite si no hay micrófono para probar).
 * Lo escrito pasa por el MISMO intérprete que la voz y llega con origen VOZ.
 */
@Composable
fun OrdenEscrita(escucha: EscuchaOrdenes) {
    var texto by remember { mutableStateOf("") }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = texto, onValueChange = { texto = it }, singleLine = true,
            label = { Text("Orden escrita (simula la voz)") }, modifier = Modifier.weight(1f),
        )
        Button(onClick = { escucha.procesar(listOf(texto)); texto = "" }, modifier = Modifier.heightIn(min = 56.dp)) { Text("Enviar") }
    }
}
