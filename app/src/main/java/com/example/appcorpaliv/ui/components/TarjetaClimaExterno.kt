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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.appcorpaliv.network.ClimaActualDto
import com.example.appcorpaliv.network.ClimaExternaClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun TarjetaClimaExterno(
    modifier: Modifier = Modifier
) {
    var cargando by remember { mutableStateOf(true) }
    var clima by remember { mutableStateOf<ClimaActualDto?>(null) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        cargando = true
        errorMensaje = null
        try {
            val respuesta = withContext(Dispatchers.IO) {
                ClimaExternaClient.api.obtenerClimaActual()
            }
            clima = respuesta.current
            if (clima == null) {
                errorMensaje = "Sin datos de clima disponibles"
            }
        } catch (_: Exception) {
            errorMensaje = "No se pudo consultar el servicio externo"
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
                text = "Clima local (API externa · Open-Meteo)",
                style = MaterialTheme.typography.titleSmall
            )
            when {
                cargando -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Consultando servicio externo...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                errorMensaje != null -> {
                    Text(
                        text = errorMensaje!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                clima != null -> {
                    Text(
                        text = "Temperatura: ${clima?.temperaturaC ?: "--"} °C · Viento: ${clima?.vientoKmh ?: "--"} km/h",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}