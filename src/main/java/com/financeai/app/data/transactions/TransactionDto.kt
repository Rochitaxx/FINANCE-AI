package com.financeai.app.data.transactions

import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.Money
import com.financeai.app.domain.transactions.Transaction
import com.financeai.app.domain.transactions.TransactionType

data class TransactionDto(
    val id: String = "",
    val ownerUid: String = "",
    val type: String = TransactionType.EXPENSE.wireValue,
    val amountMinorUnits: Long = 0L,
    val currency: String = CurrencyCode.DEFAULT.code,
    val categoryId: String = "",
    val categoryName: String = "",
    val description: String = "",
    val dateEpochMillis: Long = 0L,
    val accountId: String = "",
    val accountName: String = "",
    val createdAtEpochMillis: Long = 0L,
    val updatedAtEpochMillis: Long = 0L,
) {
    fun toDomain(): Transaction {
        val parsedCurrency = CurrencyCode.fromCode(currency)
        return Transaction(
            id = id,
            ownerUid = ownerUid,
            type = TransactionType.fromWire(type),
            amount = Money(amountMinorUnits, parsedCurrency),
            currency = parsedCurrency,
            categoryId = categoryId,
            categoryName = categoryName,
            description = description,
            dateEpochMillis = dateEpochMillis,
            accountId = accountId,
            accountName = accountName,
            createdAtEpochMillis = createdAtEpochMillis,
            updatedAtEpochMillis = updatedAtEpochMillis,
        )
    }

    companion object {
        fun fromDomain(tx: Transaction): TransactionDto = TransactionDto(
            id = tx.id,
            ownerUid = tx.ownerUid,
            type = tx.type.wireValue,
            amountMinorUnits = tx.amount.minorUnits,
            currency = tx.currency.code,
            categoryId = tx.categoryId,
            categoryName = tx.categoryName,
            description = tx.description.trim(),
            dateEpochMillis = tx.dateEpochMillis,
            accountId = tx.accountId,
            accountName = tx.accountName,
            createdAtEpochMillis = tx.createdAtEpochMillis,
            updatedAtEpochMillis = tx.updatedAtEpochMillis,
        )
    }
}
