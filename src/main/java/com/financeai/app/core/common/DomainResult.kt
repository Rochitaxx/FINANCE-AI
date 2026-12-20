package com.financeai.app.core.common

/**
 * Resultado tipado para operaciones de dominio y repositorios.
 */
sealed interface DomainResult<out T> {
    data class Success<T>(val data: T) : DomainResult<T>
    data class Error(val message: String) : DomainResult<Nothing>
}
