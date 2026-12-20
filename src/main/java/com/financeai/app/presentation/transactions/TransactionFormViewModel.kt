package com.financeai.app.presentation.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeai.app.core.common.AppPreferencesRepository
import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.MoneyFormatter
import com.financeai.app.domain.accounts.Account
import com.financeai.app.domain.accounts.AccountRepository
import com.financeai.app.domain.auth.AuthRepository
import com.financeai.app.domain.auth.AuthSessionState
import com.financeai.app.domain.categories.Category
import com.financeai.app.domain.categories.CategoryRepository
import com.financeai.app.domain.transactions.Transaction
import com.financeai.app.domain.transactions.TransactionRepository
import com.financeai.app.domain.transactions.TransactionType
import com.financeai.app.domain.transactions.TransactionValidator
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

data class TransactionFormUiState(
    val isAuthenticated: Boolean = false,
    val isEditing: Boolean = false,
    val currency: CurrencyCode = CurrencyCode.DEFAULT,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountInput: String = "",
    val descriptionInput: String = "",
    val dateEpochMillis: Long = System.currentTimeMillis(),
    val selectedCategoryId: String = "",
    val selectedAccountId: String = "",
    val availableCategories: List<Category> = emptyList(),
    val availableAccounts: List<Account> = emptyList(),
    val amountError: String? = null,
    val descriptionError: String? = null,
    val selectionError: String? = null,
    val statusBanner: String? = null,
    val isSaving: Boolean = false,
)

private data class FormDraft(
    val initializedKey: String? = null,
    val editingTransaction: Transaction? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountInput: String = "",
    val descriptionInput: String = "",
    val dateEpochMillis: Long = System.currentTimeMillis(),
    val selectedCategoryId: String = "",
    val selectedAccountId: String = "",
    val amountError: String? = null,
    val descriptionError: String? = null,
    val selectionError: String? = null,
    val statusBanner: String? = null,
    val isSaving: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionFormViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val accountRepository: AccountRepository,
    private val preferencesRepository: AppPreferencesRepository,
) : ViewModel() {

    private val draft = MutableStateFlow(FormDraft())

    private val accountsFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            accountRepository.observeAccounts(session.user.uid)
        } else {
            flowOf(emptyList())
        }
    }

    private val categoriesFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            categoryRepository.observeCategories(session.user.uid)
        } else {
            flowOf(emptyList())
        }
    }

    val uiState: StateFlow<TransactionFormUiState> = combine(
        authRepository.sessionState,
        accountsFlow,
        categoriesFlow,
        preferencesRepository.preferences,
        draft,
    ) { session, accounts, categories, prefs, form ->
        val filteredCategories = categories.filter { it.type == form.type }
        val resolvedCategoryId = if (filteredCategories.any { it.id == form.selectedCategoryId }) {
            form.selectedCategoryId
        } else {
            filteredCategories.firstOrNull()?.id.orEmpty()
        }
        val resolvedAccountId = if (accounts.any { it.id == form.selectedAccountId }) {
            form.selectedAccountId
        } else {
            accounts.firstOrNull()?.id.orEmpty()
        }

        TransactionFormUiState(
            isAuthenticated = session is AuthSessionState.Authenticated,
            isEditing = form.editingTransaction != null,
            currency = prefs.currency,
            type = form.type,
            amountInput = form.amountInput,
            descriptionInput = form.descriptionInput,
            dateEpochMillis = form.dateEpochMillis,
            selectedCategoryId = resolvedCategoryId,
            selectedAccountId = resolvedAccountId,
            availableCategories = filteredCategories,
            availableAccounts = accounts,
            amountError = form.amountError,
            descriptionError = form.descriptionError,
            selectionError = form.selectionError,
            statusBanner = form.statusBanner,
            isSaving = form.isSaving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionFormUiState(),
    )

    fun initialize(initialType: TransactionType, transactionId: String?) {
        val key = "${initialType.wireValue}:${transactionId.orEmpty()}"
        if (draft.value.initializedKey == key) return

        draft.update { it.copy(initializedKey = key, type = initialType) }

        val session = authRepository.sessionState.value as? AuthSessionState.Authenticated ?: return
        viewModelScope.launch {
            val accRes = accountRepository.ensureDefaultAccount(
                uid = session.user.uid,
                currency = preferencesRepository.preferences.value.currency,
            )
            val catRes = categoryRepository.ensureDefaultCategories(session.user.uid)

            val initError = (accRes as? DomainResult.Error)?.message
                ?: (catRes as? DomainResult.Error)?.message
            if (initError != null) {
                draft.update { it.copy(statusBanner = initError) }
            }

            if (!transactionId.isNullOrBlank()) {
                val existing = transactionRepository.getTransactionById(session.user.uid, transactionId)
                if (existing != null) {
                    val amountText = MoneyFormatter.format(existing.amount)
                        .replace(existing.currency.symbol, "")
                        .replace(".", "")
                        .trim()
                    draft.update {
                        it.copy(
                            editingTransaction = existing,
                            type = existing.type,
                            amountInput = amountText,
                            descriptionInput = existing.description,
                            dateEpochMillis = existing.dateEpochMillis,
                            selectedCategoryId = existing.categoryId,
                            selectedAccountId = existing.accountId,
                        )
                    }
                }
            }
        }
    }

    fun onTypeSelected(type: TransactionType) {
        draft.update { it.copy(type = type, statusBanner = null, selectionError = null) }
    }

    fun onAmountChange(value: String) {
        draft.update { it.copy(amountInput = value, amountError = null, statusBanner = null) }
    }

    fun onDescriptionChange(value: String) {
        draft.update { it.copy(descriptionInput = value, descriptionError = null, statusBanner = null) }
    }

    fun onCategorySelected(categoryId: String) {
        draft.update { it.copy(selectedCategoryId = categoryId, selectionError = null) }
    }

    fun onAccountSelected(accountId: String) {
        draft.update { it.copy(selectedAccountId = accountId, selectionError = null) }
    }

    fun onDateSelected(epochMillis: Long) {
        draft.update { it.copy(dateEpochMillis = epochMillis) }
    }

    fun submit(onSaved: () -> Unit) {
        val currentState = uiState.value
        val parsedMoney = MoneyFormatter.parseInput(
            rawInput = currentState.amountInput,
            currency = currentState.currency,
        )
        val amountErr = if (parsedMoney == null) {
            "Introduce un importe positivo válido (máximo ${currentState.currency.fractionDigits} decimales)."
        } else null
        val descErr = TransactionValidator.validateDescription(currentState.descriptionInput)

        if (amountErr != null || descErr != null || parsedMoney == null) {
            draft.update { it.copy(amountError = amountErr, descriptionError = descErr) }
            return
        }

        val session = authRepository.sessionState.value
        if (session !is AuthSessionState.Authenticated) {
            draft.update {
                it.copy(
                    statusBanner = "Importe exacto validado: ${MoneyFormatter.format(parsedMoney)} (${parsedMoney.minorUnits} unidades menores). Inicia sesión en Firebase para guardarlo en Firestore.",
                )
            }
            return
        }

        val category = currentState.availableCategories.firstOrNull {
            it.id == currentState.selectedCategoryId
        }
        val account = currentState.availableAccounts.firstOrNull {
            it.id == currentState.selectedAccountId
        }

        viewModelScope.launch {
            draft.update { it.copy(isSaving = true, selectionError = null, statusBanner = null) }

            if (category == null || account == null) {
                val accRes = accountRepository.ensureDefaultAccount(
                    uid = session.user.uid,
                    currency = currentState.currency,
                )
                val catRes = categoryRepository.ensureDefaultCategories(session.user.uid)
                val retryError = (accRes as? DomainResult.Error)?.message
                    ?: (catRes as? DomainResult.Error)?.message
                draft.update {
                    it.copy(
                        isSaving = false,
                        selectionError = retryError
                            ?: "Sincronizando cuenta y categorías predeterminadas. Pulsa Guardar de nuevo en un segundo.",
                    )
                }
                return@launch
            }

            val previous = draft.value.editingTransaction
            val tx = Transaction(
                id = previous?.id.orEmpty(),
                ownerUid = session.user.uid,
                type = currentState.type,
                amount = parsedMoney,
                currency = account.currency,
                categoryId = category.id,
                categoryName = category.name,
                description = currentState.descriptionInput.trim(),
                dateEpochMillis = currentState.dateEpochMillis,
                accountId = account.id,
                accountName = account.name,
                createdAtEpochMillis = previous?.createdAtEpochMillis ?: 0L,
                updatedAtEpochMillis = 0L,
            )

            val result = if (previous == null) {
                transactionRepository.createTransaction(session.user.uid, tx)
            } else {
                transactionRepository.updateTransaction(session.user.uid, previous, tx)
            }

            when (result) {
                is DomainResult.Success -> {
                    draft.update { it.copy(isSaving = false) }
                    onSaved()
                }
                is DomainResult.Error -> {
                    draft.update { it.copy(isSaving = false, statusBanner = result.message) }
                }
            }
        }
    }
}
