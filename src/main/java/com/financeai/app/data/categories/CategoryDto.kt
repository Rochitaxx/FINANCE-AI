package com.financeai.app.data.categories

import com.financeai.app.domain.categories.Category
import com.financeai.app.domain.transactions.TransactionType
import com.google.firebase.firestore.PropertyName

data class CategoryDto(
    val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val type: String = TransactionType.EXPENSE.wireValue,
    val iconKey: String = "category",
    val colorHex: Long = 0xFF16C784,
    @get:PropertyName("isSystemDefault")
    @set:PropertyName("isSystemDefault")
    var isSystemDefault: Boolean = false,
    val createdAtEpochMillis: Long = 0L,
) {
    fun toDomain(): Category = Category(
        id = id,
        ownerUid = ownerUid,
        name = name,
        type = TransactionType.fromWire(type),
        iconKey = iconKey,
        colorHex = colorHex,
        isSystemDefault = isSystemDefault,
        createdAtEpochMillis = createdAtEpochMillis,
    )

    companion object {
        fun fromDomain(category: Category): CategoryDto = CategoryDto(
            id = category.id,
            ownerUid = category.ownerUid,
            name = category.name.trim(),
            type = category.type.wireValue,
            iconKey = category.iconKey,
            colorHex = category.colorHex,
            isSystemDefault = category.isSystemDefault,
            createdAtEpochMillis = category.createdAtEpochMillis,
        )
    }
}
