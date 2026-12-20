package com.financeai.app.domain.transactions

import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.Money

enum class TransactionType(val wireValue: String, val label: String) {
    INCOME(wireValue = "income", label = "Ingreso"),
    EXPENSE(wireValue = "expense", label = "Gasto");

    companion object {
        fun fromWire(value: String): TransactionType =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: EXPENSE
    }
}

/**
 * Movimiento financiero con importe en unidades menores enteras mediante [Money].
 */
data class Transaction(
    val id: String,
    val ownerUid: String,
    val type: TransactionType,
    val amount: Money,
    val currency: CurrencyCode = amount.currency,
    val categoryId: String,
    val categoryName: String,
    val description: String,
    val dateEpochMillis: Long,
    val accountId: String,
    val accountName: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
)
