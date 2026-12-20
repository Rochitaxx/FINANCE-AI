package com.financeai.app.presentation.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeai.app.core.common.DomainResult
import com.financeai.app.domain.auth.AuthRepository
import com.financeai.app.domain.auth.AuthSessionState
import com.financeai.app.domain.categories.Category
import com.financeai.app.domain.categories.CategoryRepository
import com.financeai.app.domain.categories.CategoryValidator
import com.financeai.app.domain.transactions.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CategoriesUiState(
    val isAuthenticated: Boolean = false,
    val selectedTab: TransactionType = TransactionType.EXPENSE,
    val categories: List<Category> = emptyList(),
    val isDialogOpen: Boolean = false,
    val nameInput: String = "",
    val selectedColorHex: Long = 0xFF16C784,
    val nameError: String? = null,
    val feedbackMessage: String? = null,
    val isSaving: Boolean = false,
)

private data class CategoryDraft(
    val selectedTab: TransactionType = TransactionType.EXPENSE,
    val isDialogOpen: Boolean = false,
    val nameInput: String = "",
    val selectedColorHex: Long = 0xFF16C784,
    val nameError: String? = null,
    val feedbackMessage: String? = null,
    val isSaving: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val categoryRepository: CategoryRepository,
) : ViewModel() {

    private val draft = MutableStateFlow(CategoryDraft())

    private val allCategoriesFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            categoryRepository.observeCategories(session.user.uid)
        } else {
            flowOf(emptyList())
        }
    }

    val uiState: StateFlow<CategoriesUiState> = combine(
        authRepository.sessionState,
        allCategoriesFlow,
        draft,
    ) { session, all, editor ->
        CategoriesUiState(
            isAuthenticated = session is AuthSessionState.Authenticated,
            selectedTab = editor.selectedTab,
            categories = all.filter { it.type == editor.selectedTab },
            isDialogOpen = editor.isDialogOpen,
            nameInput = editor.nameInput,
            selectedColorHex = editor.selectedColorHex,
            nameError = editor.nameError,
            feedbackMessage = editor.feedbackMessage,
            isSaving = editor.isSaving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CategoriesUiState(),
    )

    fun onTabSelected(type: TransactionType) {
        draft.update { it.copy(selectedTab = type) }
    }

    fun openCreateDialog() {
        draft.update {
            it.copy(isDialogOpen = true, nameInput = "", nameError = null, feedbackMessage = null)
        }
    }

    fun dismissDialog() {
        draft.update { it.copy(isDialogOpen = false, nameError = null) }
    }

    fun onNameChange(value: String) {
        draft.update { it.copy(nameInput = value, nameError = null) }
    }

    fun onColorSelected(colorHex: Long) {
        draft.update { it.copy(selectedColorHex = colorHex) }
    }

    fun saveCategory() {
        val session = authRepository.sessionState.value
        if (session !is AuthSessionState.Authenticated) return

        val current = draft.value
        val existingInType = uiState.value.categories
        val nameErr = CategoryValidator.validateName(
            name = current.nameInput,
            type = current.selectedTab,
            existingCategories = existingInType,
        )
        if (nameErr != null) {
            draft.update { it.copy(nameError = nameErr) }
            return
        }

        viewModelScope.launch {
            draft.update { it.copy(isSaving = true) }
            val category = Category(
                id = "",
                ownerUid = session.user.uid,
                name = current.nameInput.trim(),
                type = current.selectedTab,
                iconKey = "label",
                colorHex = current.selectedColorHex,
                isSystemDefault = false,
                createdAtEpochMillis = 0L,
            )
            when (val res = categoryRepository.saveCategory(session.user.uid, category)) {
                is DomainResult.Success -> {
                    draft.update {
                        it.copy(
                            isDialogOpen = false,
                            isSaving = false,
                            nameInput = "",
                            feedbackMessage = "Categoría creada.",
                        )
                    }
                }
                is DomainResult.Error -> {
                    draft.update { it.copy(isSaving = false, feedbackMessage = res.message) }
                }
            }
        }
    }

    fun deleteCategory(categoryId: String) {
        val session = authRepository.sessionState.value as? AuthSessionState.Authenticated ?: return
        viewModelScope.launch {
            when (val res = categoryRepository.deleteCategory(session.user.uid, categoryId)) {
                is DomainResult.Success -> draft.update { it.copy(feedbackMessage = "Categoría eliminada.") }
                is DomainResult.Error -> draft.update { it.copy(feedbackMessage = res.message) }
            }
        }
    }
}
