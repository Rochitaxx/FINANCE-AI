package com.financeai.app.domain.categories

import com.financeai.app.domain.transactions.TransactionType

data class Category(
    val id: String,
    val ownerUid: String,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorHex: Long,
    val isSystemDefault: Boolean = false,
    val createdAtEpochMillis: Long,
)
