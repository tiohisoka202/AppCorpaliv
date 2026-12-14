package com.example.appcorpaliv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.appcorpaliv.network.OportunidadVoluntariadoDto
import com.example.appcorpaliv.network.VoluntariadoExternaClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun TarjetaVoluntariadoExterno(
    modifier: Modifier = Modifier
) {
    var cargando by remember { mutableStateOf(true) }
    var oportunidad by remember { mutableStateOf<OportunidadVoluntariadoDto?>(null) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }
    var reintento by remember { mutableStateOf(0) }

    LaunchedEffect(reintento) {
        cargando = true
        errorMensaje = null
        try {
            val respuesta = withContext(Dispatchers.IO) {
                VoluntariadoExternaClient.api.buscarOportunidades(limite = 1)
            }
            val primera = respuesta.results?.firstOrNull()
            if (primera != null) {
                oportunidad = primera
            } else {
                errorMensaje = "No se encontraron iniciativas externas disponibles"
            }
        } catch (_: Exception) {
            errorMensaje = "No se pudo consultar el directorio externo"
        } finally {
            cargando = false
        }
    }

    Card(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Red y voluntariado social",
                style = MaterialTheme.typography.titleSmall
            )
            when {
                cargando -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Consultando directorio externo...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                errorMensaje != null -> {
                    Text(
                        text = errorMensaje!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = { reintento++ }) {
                        Text("Reintentar")
                    }
                }
                oportunidad != null -> {
                    val modalidad = if (oportunidad?.esRemoto == true) "Remota/Online" else "Presencial"
                    Text(
                        text = oportunidad?.titulo ?: "Iniciativa comunitaria",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Organización: ${oportunidad?.organizacion?.nombre ?: "No informada"} · $modalidad",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}