package com.example.appcorpaliv.ui.screens

import android.util.Patterns
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appcorpaliv.network.DonacionDto
import com.example.appcorpaliv.network.RetrofitClient
import com.example.appcorpaliv.util.NetworkUtils
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DonacionesScreen(
    onVolverClick: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    // Montos
    val montosRapidos = listOf("5000", "10000", "20000")
    var montoSeleccionado by remember { mutableStateOf("10000") }
    var montoPersonalizado by remember { mutableStateOf("") }

    // Datos del donante
    var nombreDonante by remember { mutableStateOf("") }
    var emailDonante by remember { mutableStateOf("") }
    var telefonoDonante by remember { mutableStateOf("") }
    var mensajeApoyo by remember { mutableStateOf("") }

    // Método de pago: "TARJETA" o "TRANSFERENCIA"
    var metodoPago by remember { mutableStateOf("TARJETA") }

    // Campos de tarjeta
    var numeroTarjeta by remember { mutableStateOf("") }
    var titularTarjeta by remember { mutableStateOf("") }
    var fechaExpiracion by remember { mutableStateOf("") } // Formato MMAA (4 dígitos)
    var cvv by remember { mutableStateOf("") }

    // Estados de envío
    var enviando by remember { mutableStateOf(false) }
    var donacionConfirmada by remember { mutableStateOf<DonacionDto?>(null) }
    var tieneInternet by remember { mutableStateOf(true) }

    val montoFinal = if (montoSeleccionado == "OTRO") montoPersonalizado else montoSeleccionado
    val montoInt = montoFinal.toIntOrNull() ?: 0

    // --- VALIDACIONES GENERALES ---
    val emailValido = emailDonante.isNotBlank() &&
            Patterns.EMAIL_ADDRESS.matcher(emailDonante.trim()).matches()
    val mostrarErrorEmail = emailDonante.isNotBlank() && !emailValido

    val telefonoValido = telefonoDonante.isBlank() || telefonoDonante.length >= 8
    val mostrarErrorTelefono = telefonoDonante.isNotBlank() && !telefonoValido

    // --- VALIDACIONES DE TARJETA ---
    val tarjetaLimpia = numeroTarjeta.filter { it.isDigit() }
    val tarjetaValida = tarjetaLimpia.length == 16 && esTarjetaValidaLuhn(tarjetaLimpia)
    val mostrarErrorTarjeta = tarjetaLimpia.isNotEmpty() && !tarjetaValida

    val marcaTarjeta = when {
        tarjetaLimpia.startsWith("4") -> "Visa"
        tarjetaLimpia.take(2).toIntOrNull() in 51..55 -> "Mastercard"
        tarjetaLimpia.startsWith("34") || tarjetaLimpia.startsWith("37") -> "Amex"
        else -> ""
    }

    val titularValido = titularTarjeta.trim().length >= 3
    val mostrarErrorTitular = titularTarjeta.isNotEmpty() && !titularValido

    val fechaValida = fechaExpiracion.length == 4 && esFechaExpiracionVigente(fechaExpiracion)
    val mostrarErrorFecha = fechaExpiracion.isNotEmpty() && !fechaValida

    val cvvValido = cvv.length in 3..4
    val mostrarErrorCvv = cvv.isNotEmpty() && !cvvValido

    val datosTarjetaCompletos = if (metodoPago == "TARJETA") {
        tarjetaValida && titularValido && fechaValida && cvvValido
    } else {
        true
    }

    val formularioValido = nombreDonante.trim().length >= 3 &&
            emailValido &&
            telefonoValido &&
            montoInt > 0 &&
            datosTarjetaCompletos

    // Diálogo de comprobante
    donacionConfirmada?.let { donacion ->
        AlertDialog(
            onDismissRequest = { },
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(42.dp)
                )
            },
            title = {
                Text(
                    text = if (donacion.metodoPago == "TARJETA") "¡Pago Aprobado!" else "¡Compromiso Registrado!",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (donacion.metodoPago == "TARJETA") {
                        Text(
                            text = "Tu donación de $${donacion.monto} CLP fue procesada exitosamente con tarjeta terminada en •••• ${donacion.ultimos4Digitos}."
                        )
                        Text(
                            text = "N° Comprobante: #${donacion.id}\nEstado: ${donacion.estado}\nEnviado a: ${donacion.email}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Tu compromiso de donación por $${donacion.monto} CLP quedó registrado (ID: #${donacion.id})."
                        )
                        Text(
                            text = "Completa la transferencia a:\n• BancoEstado Cta Cte: 000-12345678\n• RUT: 65.123.456-7\n• donaciones@corpaliv.cl",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        donacionConfirmada = null
                        onVolverClick()
                    }
                ) {
                    Text("Finalizar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Aportes y Donaciones", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onVolverClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver al inicio")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Apoya la inclusión en Alba Lab",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "Selecciona el monto y el medio de pago para contribuir directamente a nuestros programas.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Selección de monto
            Text("1. Monto del aporte (CLP) *", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                montosRapidos.forEach { monto ->
                    FilterChip(
                        selected = montoSeleccionado == monto,
                        onClick = { montoSeleccionado = monto },
                        label = { Text("$$monto") },
                        modifier = Modifier.weight(1f)
                    )
                }
                FilterChip(
                    selected = montoSeleccionado == "OTRO",
                    onClick = { montoSeleccionado = "OTRO" },
                    label = { Text("Otro") },
                    modifier = Modifier.weight(1f)
                )
            }

            if (montoSeleccionado == "OTRO") {
                OutlinedTextField(
                    value = montoPersonalizado,
                    onValueChange = { montoPersonalizado = it.filter { c -> c.isDigit() } },
                    label = { Text("Monto en pesos (CLP) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Datos del donante
            Text("2. Tus datos", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)

            OutlinedTextField(
                value = nombreDonante,
                onValueChange = { nombreDonante = it },
                label = { Text("Nombre completo o Razón Social *") },
                isError = nombreDonante.isNotBlank() && nombreDonante.trim().length < 3,
                supportingText = {
                    if (nombreDonante.isNotBlank() && nombreDonante.trim().length < 3) {
                        Text("Ingresa al menos 3 caracteres")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = emailDonante,
                onValueChange = { emailDonante = it },
                label = { Text("Correo electrónico (para comprobante) *") },
                isError = mostrarErrorEmail,
                supportingText = {
                    if (mostrarErrorEmail) {
                        Text("Ingresa un correo válido (ej: nombre@correo.cl)")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = telefonoDonante,
                onValueChange = { telefonoDonante = it.filter { c -> c.isDigit() || c == '+' } },
                label = { Text("Teléfono (opcional)") },
                isError = mostrarErrorTelefono,
                supportingText = {
                    if (mostrarErrorTelefono) {
                        Text("Debe tener al menos 8 dígitos")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Selector de método de pago
            Text("3. Medio de pago *", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = metodoPago == "TARJETA",
                    onClick = { metodoPago = "TARJETA" },
                    label = { Text("Tarjeta Crédito / Débito") },
                    leadingIcon = {
                        Icon(Icons.Default.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = metodoPago == "TRANSFERENCIA",
                    onClick = { metodoPago = "TRANSFERENCIA" },
                    label = { Text("Transferencia") },
                    leadingIcon = {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Formulario dinámico según medio de pago
            if (metodoPago == "TARJETA") {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Datos de la Tarjeta",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (marcaTarjeta.isNotEmpty()) {
                                AssistChip(
                                    onClick = {},
                                    label = { Text(marcaTarjeta, fontWeight = FontWeight.Bold) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = formatearNumeroTarjeta(tarjetaLimpia),
                            onValueChange = { input ->
                                val digitos = input.filter { it.isDigit() }.take(16)
                                numeroTarjeta = digitos
                            },
                            label = { Text("Número de tarjeta (16 dígitos) *") },
                            placeholder = { Text("4532 0151 1283 0366") },
                            isError = mostrarErrorTarjeta,
                            supportingText = {
                                if (mostrarErrorTarjeta) {
                                    Text(
                                        if (tarjetaLimpia.length < 16) "Faltan dígitos (${tarjetaLimpia.length}/16)"
                                        else "Número de tarjeta inválido"
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = titularTarjeta,
                            onValueChange = { input ->
                                titularTarjeta = input.filter { it.isLetter() || it.isWhitespace() }.uppercase()
                            },
                            label = { Text("Nombre del titular *") },
                            placeholder = { Text("JUAN PEREZ") },
                            isError = mostrarErrorTitular,
                            supportingText = {
                                if (mostrarErrorTitular) Text("Ingresa el nombre tal como figura en la tarjeta")
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = formatearFechaExpiracion(fechaExpiracion),
                                onValueChange = { input ->
                                    fechaExpiracion = input.filter { it.isDigit() }.take(4)
                                },
                                label = { Text("Vence (MM/AA) *") },
                                placeholder = { Text("08/28") },
                                isError = mostrarErrorFecha,
                                supportingText = {
                                    if (mostrarErrorFecha) Text("Fecha inválida o vencida")
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = cvv,
                                onValueChange = { input ->
                                    cvv = input.filter { it.isDigit() }.take(4)
                                },
                                label = { Text("CVV *") },
                                placeholder = { Text("123") },
                                isError = mostrarErrorCvv,
                                supportingText = {
                                    if (mostrarErrorCvv) Text("3 o 4 dígitos")
                                },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            } else {
                // Tarjeta datos bancarios
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Datos de Transferencia CORPALIV",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(
                                        AnnotatedString("CORPALIV | RUT: 65.123.456-7 | BancoEstado Cta Cte: 000-12345678 | donaciones@corpaliv.cl")
                                    )
                                    Toast.makeText(context, "Datos bancarios copiados", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copiar datos")
                            }
                        }
                        Text("BancoEstado • Cuenta Corriente N° 000-12345678", fontSize = 13.sp)
                        Text("RUT: 65.123.456-7 • donaciones@corpaliv.cl", fontSize = 13.sp)
                    }
                }
            }

            OutlinedTextField(
                value = mensajeApoyo,
                onValueChange = { mensajeApoyo = it },
                label = { Text("Mensaje de apoyo (opcional)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                shape = RoundedCornerShape(12.dp)
            )

            AnimatedVisibility(visible = !tieneInternet, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Text(
                            text = "No se detecta conexión activa a internet.",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    tieneInternet = NetworkUtils.isInternetAvailable(context)
                    scope.launch {
                        enviando = true
                        try {
                            val nuevaDonacion = DonacionDto(
                                nombreDonante = nombreDonante.trim(),
                                email = emailDonante.trim(),
                                telefono = telefonoDonante.ifBlank { null },
                                monto = montoInt,
                                metodoPago = metodoPago,
                                ultimos4Digitos = if (metodoPago == "TARJETA") tarjetaLimpia.takeLast(4) else null,
                                mensaje = mensajeApoyo.trim().ifBlank { null }
                            )

                            val response = RetrofitClient.donacionesApi.registrarDonacion(nuevaDonacion)
                            if (response.isSuccessful && response.body() != null) {
                                donacionConfirmada = response.body()
                            } else {
                                Toast.makeText(
                                    context,
                                    "Error al procesar (${response.code()}): revisa los datos",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        } catch (e: Exception) {
                            Toast.makeText(
                                context,
                                "Error de conexión con ms-donaciones (9093): ${e.localizedMessage}",
                                Toast.LENGTH_LONG
                            ).show()
                        } finally {
                            enviando = false
                        }
                    }
                },
                enabled = formularioValido && !enviando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (enviando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Procesando donación...", fontSize = 15.sp)
                } else {
                    Icon(Icons.Default.Favorite, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (metodoPago == "TARJETA") "Donar $$montoFinal CLP" else "Registrar Compromiso de Aporte",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            OutlinedButton(
                onClick = onVolverClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Volver al Inicio", fontSize = 15.sp)
            }
        }
    }
}

// --- FUNCIONES AUXILIARES DE VALIDACIÓN Y FORMATO ---

private fun formatearNumeroTarjeta(digitos: String): String {
    return digitos.chunked(4).joinToString(" ")
}

private fun formatearFechaExpiracion(digitos: String): String {
    return if (digitos.length <= 2) digitos
    else "${digitos.substring(0, 2)}/${digitos.substring(2)}"
}

private fun esTarjetaValidaLuhn(numero: String): Boolean {
    var suma = 0
    var alternar = false
    for (i in numero.length - 1 downTo 0) {
        var n = numero[i].digitToIntOrNull() ?: return false
        if (alternar) {
            n *= 2
            if (n > 9) n -= 9
        }
        suma += n
        alternar = !alternar
    }
    return suma % 10 == 0
}

private fun esFechaExpiracionVigente(mmaa: String): Boolean {
    if (mmaa.length != 4) return false
    val mes = mmaa.substring(0, 2).toIntOrNull() ?: return false
    val anioCorto = mmaa.substring(2, 4).toIntOrNull() ?: return false
    if (mes !in 1..12) return false

    val calendario = Calendar.getInstance()
    val anioActual = calendario.get(Calendar.YEAR) % 100
    val mesActual = calendario.get(Calendar.MONTH) + 1

    return when {
        anioCorto > anioActual -> true
        anioCorto == anioActual -> mes >= mesActual
        else -> false
    }
}