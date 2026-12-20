package com.financeai.app.data.accounts

import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.Money
import com.financeai.app.domain.accounts.Account
import com.financeai.app.domain.accounts.AccountType
import com.google.firebase.firestore.PropertyName

data class AccountDto(
    val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val type: String = AccountType.CHECKING.name,
    val balanceMinorUnits: Long = 0L,
    val currency: String = CurrencyCode.DEFAULT.code,
    @get:PropertyName("isArchived")
    @set:PropertyName("isArchived")
    var isArchived: Boolean = false,
    val createdAtEpochMillis: Long = 0L,
    val updatedAtEpochMillis: Long = 0L,
) {
    fun toDomain(): Account {
        val parsedCurrency = CurrencyCode.fromCode(currency)
        val parsedType = AccountType.entries.firstOrNull { it.name == type } ?: AccountType.CHECKING
        return Account(
            id = id,
            ownerUid = ownerUid,
            name = name,
            type = parsedType,
            balance = Money(balanceMinorUnits, parsedCurrency),
            currency = parsedCurrency,
            isArchived = isArchived,
            createdAtEpochMillis = createdAtEpochMillis,
            updatedAtEpochMillis = updatedAtEpochMillis,
        )
    }

    companion object {
        fun fromDomain(account: Account): AccountDto = AccountDto(
            id = account.id,
            ownerUid = account.ownerUid,
            name = account.name.trim(),
            type = account.type.name,
            balanceMinorUnits = account.balance.minorUnits,
            currency = account.currency.code,
            isArchived = account.isArchived,
            createdAtEpochMillis = account.createdAtEpochMillis,
            updatedAtEpochMillis = account.updatedAtEpochMillis,
        )
    }
}
