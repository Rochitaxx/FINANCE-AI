package com.financeai.app.domain.accounts

import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.model.CurrencyCode
import kotlinx.coroutines.flow.Flow

interface AccountRepository {
    fun observeAccounts(uid: String): Flow<List<Account>>
    suspend fun ensureDefaultAccount(uid: String, currency: CurrencyCode): DomainResult<Account>
    suspend fun saveAccount(uid: String, account: Account): DomainResult<Unit>
    suspend fun archiveAccount(uid: String, accountId: String): DomainResult<Unit>
}

object AccountValidator {
    fun validateName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Introduce un nombre para la cuenta."
            trimmed.length > 60 -> "El nombre no puede superar 60 caracteres."
            else -> null
        }
    }
}
