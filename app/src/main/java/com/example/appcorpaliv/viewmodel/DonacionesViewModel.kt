package com.example.appcorpaliv.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appcorpaliv.network.DonacionDto
import com.example.appcorpaliv.network.RetrofitClient
import com.example.appcorpaliv.util.DonacionesValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DonacionesUiState(
    val monto: Int = 10000,
    val nombreDonante: String = "",
    val email: String = "",
    val telefono: String = "",
    val metodoPago: String = "TARJETA", // "TARJETA" o "TRANSFERENCIA"
    val numeroTarjeta: String = "",
    val titularTarjeta: String = "",
    val fechaExpiracion: String = "",
    val cvv: String = "",
    val mensaje: String = "",
    val marcaTarjeta: String = "",
    val errorTarjeta: String? = null,
    val errorFecha: String? = null,
    val errorCvv: String? = null,
    val errorEmail: String? = null,
    val esValido: Boolean = false,
    val enviando: Boolean = false,
    val donacionConfirmada: DonacionDto? = null,
    val errorRed: String? = null
)

class DonacionesViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DonacionesUiState())
    val uiState: StateFlow<DonacionesUiState> = _uiState.asStateFlow()

    fun onMontoChanged(nuevoMonto: Int) {
        _uiState.update { recalcularEstado(it.copy(monto = nuevoMonto)) }
    }

    fun onNombreChanged(nombre: String) {
        _uiState.update { recalcularEstado(it.copy(nombreDonante = nombre)) }
    }

    fun onEmailChanged(email: String) {
        _uiState.update { recalcularEstado(it.copy(email = email)) }
    }

    fun onTelefonoChanged(telefono: String) {
        _uiState.update { recalcularEstado(it.copy(telefono = telefono)) }
    }

    fun onMetodoPagoChanged(metodo: String) {
        _uiState.update { recalcularEstado(it.copy(metodoPago = metodo)) }
    }

    fun onNumeroTarjetaChanged(numero: String) {
        val limpio = numero.filter { it.isDigit() }.take(16)
        _uiState.update { recalcularEstado(it.copy(numeroTarjeta = limpio)) }
    }

    fun onTitularChanged(titular: String) {
        _uiState.update { recalcularEstado(it.copy(titularTarjeta = titular.uppercase())) }
    }

    fun onFechaExpiracionChanged(mmaa: String) {
        val limpio = mmaa.filter { it.isDigit() }.take(4)
        _uiState.update { recalcularEstado(it.copy(fechaExpiracion = limpio)) }
    }

    fun onCvvChanged(cvv: String) {
        val limpio = cvv.filter { it.isDigit() }.take(4)
        _uiState.update { recalcularEstado(it.copy(cvv = limpio)) }
    }

    fun onMensajeChanged(mensaje: String) {
        _uiState.update { it.copy(mensaje = mensaje) }
    }

    private fun recalcularEstado(state: DonacionesUiState): DonacionesUiState {
        val emailOk = DonacionesValidator.esEmailValido(state.email)
        val errorEmail = if (state.email.isNotBlank() && !emailOk) "Correo electrónico inválido" else null

        val marca = DonacionesValidator.detectarMarcaTarjeta(state.numeroTarjeta)
        val tarjetaOk = DonacionesValidator.esTarjetaValidaLuhn(state.numeroTarjeta)
        val errorTarjeta = if (state.numeroTarjeta.isNotEmpty() && !tarjetaOk) "Número de tarjeta inválido" else null

        val fechaOk = DonacionesValidator.esFechaExpiracionVigente(state.fechaExpiracion)
        val errorFecha = if (state.fechaExpiracion.isNotEmpty() && !fechaOk) "Fecha inválida o vencida" else null

        val cvvOk = DonacionesValidator.esCvvValido(state.cvv)
        val errorCvv = if (state.cvv.isNotEmpty() && !cvvOk) "CVV inválido" else null

        val datosTarjetaOk = if (state.metodoPago == "TARJETA") {
            tarjetaOk && state.titularTarjeta.trim().length >= 3 && fechaOk && cvvOk
        } else {
            true
        }

        val valido = state.monto > 0 &&
                state.nombreDonante.trim().length >= 3 &&
                emailOk &&
                DonacionesValidator.esTelefonoValido(state.telefono) &&
                datosTarjetaOk

        return state.copy(
            marcaTarjeta = marca,
            errorEmail = errorEmail,
            errorTarjeta = errorTarjeta,
            errorFecha = errorFecha,
            errorCvv = errorCvv,
            esValido = valido
        )
    }

    fun enviarDonacion() {
        val actual = _uiState.value
        if (!actual.esValido) return

        viewModelScope.launch {
            _uiState.update { it.copy(enviando = true, errorRed = null) }
            try {
                val dto = DonacionDto(
                    nombreDonante = actual.nombreDonante.trim(),
                    email = actual.email.trim(),
                    telefono = actual.telefono.ifBlank { null },
                    monto = actual.monto,
                    metodoPago = actual.metodoPago,
                    ultimos4Digitos = if (actual.metodoPago == "TARJETA") actual.numeroTarjeta.takeLast(4) else null,
                    mensaje = actual.mensaje.trim().ifBlank { null }
                )

                val response = RetrofitClient.donacionesApi.registrarDonacion(dto)
                if (response.isSuccessful && response.body() != null) {
                    _uiState.update { it.copy(enviando = false, donacionConfirmada = response.body()) }
                } else {
                    _uiState.update { it.copy(enviando = false, errorRed = "Error HTTP ${response.code()}") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(enviando = false, errorRed = e.localizedMessage ?: "Error de conexión") }
            }
        }
    }
}