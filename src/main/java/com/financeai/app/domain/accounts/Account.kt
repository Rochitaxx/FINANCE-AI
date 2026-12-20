package com.financeai.app.domain.accounts

import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.Money

enum class AccountType(val label: String) {
    CHECKING("Cuenta corriente"),
    SAVINGS("Cuenta de ahorro"),
    CASH("Efectivo"),
    CARD("Tarjeta"),
}

data class Account(
    val id: String,
    val ownerUid: String,
    val name: String,
    val type: AccountType,
    val balance: Money,
    val currency: CurrencyCode = balance.currency,
    val isArchived: Boolean = false,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
)
