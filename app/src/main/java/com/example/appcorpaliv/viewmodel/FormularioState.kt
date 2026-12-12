package com.example.appcorpaliv.viewmodel

data class FormularioState(
    val nombre: String = "",
    val rut: String = "",
    val email: String = "",
    val telefono: String = "",
    val tipoDiscapacidad: String = "",
    val imagenUri: String? = null,

    val errorNombre: String? = null,
    val errorRut: String? = null,
    val errorEmail: String? = null,

    val esValido: Boolean = false,
    val guardando: Boolean = false,
    val guardadoExitoso: Boolean = false,
    val avisoSincronizacion: String? = null
)