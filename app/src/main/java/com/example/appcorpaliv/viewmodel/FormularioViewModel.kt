package com.example.appcorpaliv.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appcorpaliv.data.AppDatabase
import com.example.appcorpaliv.data.BeneficiarioEntity
import com.example.appcorpaliv.network.RetrofitClient
import com.example.appcorpaliv.network.SolicitudColaboracionDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FormularioViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(FormularioState())
    val uiState: StateFlow<FormularioState> = _uiState.asStateFlow()

    fun onNombreChanged(nuevoNombre: String) {
        val error = if (nuevoNombre.isBlank()) "El nombre es obligatorio" else null
        _uiState.update { recalcular(it.copy(nombre = nuevoNombre, errorNombre = error)) }
    }

    fun onRutChanged(nuevoRut: String) {
        val error = when {
            nuevoRut.isBlank() -> "El RUT es obligatorio"
            nuevoRut.length < 8 -> "Ingrese un RUT válido"
            else -> null
        }
        _uiState.update { recalcular(it.copy(rut = nuevoRut, errorRut = error)) }
    }

    fun onEmailChanged(nuevoEmail: String) {
        val error = when {
            nuevoEmail.isBlank() -> "El correo es obligatorio"
            !nuevoEmail.contains("@") || !nuevoEmail.contains(".") -> "Formato de correo inválido"
            else -> null
        }
        _uiState.update { recalcular(it.copy(email = nuevoEmail, errorEmail = error)) }
    }

    fun onTelefonoChanged(nuevoTelefono: String) {
        _uiState.update { it.copy(telefono = nuevoTelefono) }
    }

    fun onTipoDiscapacidadChanged(nuevoTipo: String) {
        _uiState.update { it.copy(tipoDiscapacidad = nuevoTipo) }
    }

    fun onImagenUriChanged(uriString: String?) {
        _uiState.update { it.copy(imagenUri = uriString) }
    }

    fun limpiarEstadoGuardado() {
        _uiState.update { it.copy(guardando = false, guardadoExitoso = false, avisoSincronizacion = null) }
    }

    private fun recalcular(state: FormularioState): FormularioState {
        val valido = state.nombre.isNotBlank() &&
                state.rut.isNotBlank() &&
                state.email.isNotBlank() &&
                state.errorNombre == null &&
                state.errorRut == null &&
                state.errorEmail == null
        return state.copy(esValido = valido)
    }

    fun guardarBeneficiario(context: Context) {
        val stateActual = _uiState.value
        if (!stateActual.esValido || stateActual.guardando) return

        viewModelScope.launch {
            _uiState.update { it.copy(guardando = true, avisoSincronizacion = null) }

            // 1. Persistencia local en Room (SQLite)
            val db = AppDatabase.getDatabase(context)
            val nuevoBeneficiario = BeneficiarioEntity(
                nombre = stateActual.nombre.trim(),
                rut = stateActual.rut.trim(),
                email = stateActual.email.trim(),
                telefono = stateActual.telefono.trim(),
                tipoDiscapacidad = stateActual.tipoDiscapacidad.trim(),
                imagenUri = stateActual.imagenUri
            )
            db.beneficiarioDao().insertarBeneficiario(nuevoBeneficiario)

            // 2. Sincronización remota con ms-vinculacion (puerto 9092)
            val aviso = try {
                val solicitudRemota = SolicitudColaboracionDto(
                    nombreContacto = stateActual.nombre.trim(),
                    rutOOrganizacion = stateActual.rut.trim(),
                    email = stateActual.email.trim(),
                    telefono = stateActual.telefono.trim().ifBlank { null },
                    tipoColaboracion = "REGISTRO_BENEFICIARIO",
                    mensaje = "Apoyo requerido: ${stateActual.tipoDiscapacidad.ifBlank { "No especificado" }}"
                )
                val response = RetrofitClient.vinculacionApi.crearSolicitud(solicitudRemota)
                if (!response.isSuccessful) {
                    "Guardado local en Room. El servidor respondió HTTP ${response.code()}."
                } else {
                    null
                }
            } catch (e: Exception) {
                "Guardado local en Room. Sin conexión con ms-vinculacion (${e.localizedMessage ?: "error de red"})."
            }

            _uiState.update {
                it.copy(
                    guardando = false,
                    guardadoExitoso = true,
                    avisoSincronizacion = aviso
                )
            }
        }
    }
}