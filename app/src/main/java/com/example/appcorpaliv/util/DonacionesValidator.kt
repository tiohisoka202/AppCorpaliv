package com.example.appcorpaliv.util

import java.util.Calendar

object DonacionesValidator {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun esEmailValido(email: String): Boolean {
        return email.isNotBlank() && EMAIL_REGEX.matches(email.trim())
    }

    fun esTelefonoValido(telefono: String): Boolean {
        return telefono.isBlank() || telefono.filter { it.isDigit() }.length >= 8
    }

    fun detectarMarcaTarjeta(numeroLimpio: String): String {
        val digitos = numeroLimpio.filter { it.isDigit() }
        return when {
            digitos.startsWith("4") -> "Visa"
            digitos.take(2).toIntOrNull() in 51..55 -> "Mastercard"
            digitos.startsWith("34") || digitos.startsWith("37") -> "Amex"
            else -> ""
        }
    }

    fun esTarjetaValidaLuhn(numero: String): Boolean {
        val digitos = numero.filter { it.isDigit() }
        if (digitos.length != 16) return false

        var suma = 0
        var alternar = false
        for (i in digitos.length - 1 downTo 0) {
            var n = digitos[i].digitToIntOrNull() ?: return false
            if (alternar) {
                n *= 2
                if (n > 9) n -= 9
            }
            suma += n
            alternar = !alternar
        }
        return suma % 10 == 0
    }

    fun esFechaExpiracionVigente(
        mmaa: String,
        anioActualCorto: Int = Calendar.getInstance().get(Calendar.YEAR) % 100,
        mesActual: Int = Calendar.getInstance().get(Calendar.MONTH) + 1
    ): Boolean {
        if (mmaa.length != 4) return false
        val mes = mmaa.substring(0, 2).toIntOrNull() ?: return false
        val anioCorto = mmaa.substring(2, 4).toIntOrNull() ?: return false
        if (mes !in 1..12) return false

        return when {
            anioCorto > anioActualCorto -> true
            anioCorto == anioActualCorto -> mes >= mesActual
            else -> false
        }
    }

    fun esCvvValido(cvv: String): Boolean {
        val digitos = cvv.filter { it.isDigit() }
        return digitos.length in 3..4
    }
}