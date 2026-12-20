package com.financeai.app.domain.categories

import com.financeai.app.core.common.DomainResult
import com.financeai.app.domain.transactions.TransactionType
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun observeCategories(uid: String): Flow<List<Category>>
    suspend fun ensureDefaultCategories(uid: String): DomainResult<Unit>
    suspend fun saveCategory(uid: String, category: Category): DomainResult<Unit>
    suspend fun deleteCategory(uid: String, categoryId: String): DomainResult<Unit>
}

object CategoryValidator {
    fun validateName(
        name: String,
        type: TransactionType,
        existingCategories: List<Category>,
        editingCategoryId: String? = null,
    ): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Introduce un nombre para la categoría."
            trimmed.length > 50 -> "El nombre no puede superar 50 caracteres."
            existingCategories.any {
                it.id != editingCategoryId &&
                    it.type == type &&
                    it.name.equals(trimmed, ignoreCase = true)
            } -> "Ya existe una categoría de ${type.label.lowercase()} con ese nombre."
            else -> null
        }
    }
}

object DefaultCategoriesFactory {
    fun createDefaults(uid: String, nowEpochMillis: Long): List<Category> = listOf(
        Category("cat_food", uid, "Alimentación", TransactionType.EXPENSE, "restaurant", 0xFF16C784, true, nowEpochMillis),
        Category("cat_home", uid, "Hogar", TransactionType.EXPENSE, "home", 0xFF4DA6FF, true, nowEpochMillis),
        Category("cat_transport", uid, "Transporte", TransactionType.EXPENSE, "directions_car", 0xFFF5A623, true, nowEpochMillis),
        Category("cat_leisure", uid, "Ocio", TransactionType.EXPENSE, "movie", 0xFFB388FF, true, nowEpochMillis),
        Category("cat_health", uid, "Salud", TransactionType.EXPENSE, "favorite", 0xFFFF6B6B, true, nowEpochMillis),
        Category("cat_subs", uid, "Suscripciones", TransactionType.EXPENSE, "subscriptions", 0xFF26C6DA, true, nowEpochMillis),
        Category("cat_salary", uid, "Salario", TransactionType.INCOME, "work", 0xFF16C784, true, nowEpochMillis),
        Category("cat_freelance", uid, "Freelance", TransactionType.INCOME, "laptop", 0xFF35D68B, true, nowEpochMillis),
        Category("cat_other_income", uid, "Otros ingresos", TransactionType.INCOME, "payments", 0xFF4DA6FF, true, nowEpochMillis),
    )
}
