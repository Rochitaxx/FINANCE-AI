package com.financeai.app.domain.auth

import com.financeai.app.core.model.CurrencyCode

data class UserProfile(
    val uid: String,
    val displayName: String,
    val email: String,
    val preferredCurrency: CurrencyCode = CurrencyCode.DEFAULT,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
)

/**
 * Validaciones deterministas para los formularios de autenticación.
 */
object AuthValidator {
    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Introduce tu nombre completo."
            trimmed.length < 2 -> "El nombre debe tener al menos 2 caracteres."
            trimmed.length > 80 -> "El nombre es demasiado largo."
            else -> null
        }
    }

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Introduce tu correo electrónico."
            !emailRegex.matches(trimmed) -> "Introduce un correo electrónico válido."
            else -> null
        }
    }

    fun validatePassword(password: String): String? = when {
        password.isEmpty() -> "Introduce una contraseña."
        password.length < 8 -> "La contraseña debe tener al menos 8 caracteres."
        !password.any { it.isDigit() } -> "Incluye al menos un número."
        !password.any { it.isLetter() } -> "Incluye al menos una letra."
        else -> null
    }

    fun validatePasswordConfirmation(password: String, confirmation: String): String? = when {
        confirmation.isEmpty() -> "Confirma tu contraseña."
        password != confirmation -> "Las contraseñas no coinciden."
        else -> null
    }
}
