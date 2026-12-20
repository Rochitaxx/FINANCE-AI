package com.financeai.app.presentation.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financeai.app.core.common.AppPreferencesRepository
import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.model.Money
import com.financeai.app.core.model.MoneyFormatter
import com.financeai.app.domain.accounts.Account
import com.financeai.app.domain.accounts.AccountRepository
import com.financeai.app.domain.accounts.AccountType
import com.financeai.app.domain.accounts.AccountValidator
import com.financeai.app.domain.auth.AuthRepository
import com.financeai.app.domain.auth.AuthSessionState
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

data class AccountsUiState(
    val isAuthenticated: Boolean = false,
    val accounts: List<Account> = emptyList(),
    val totalBalance: Money = Money.zero(),
    val isDialogOpen: Boolean = false,
    val editingAccount: Account? = null,
    val nameInput: String = "",
    val balanceInput: String = "0,00",
    val selectedType: AccountType = AccountType.CHECKING,
    val nameError: String? = null,
    val balanceError: String? = null,
    val feedbackMessage: String? = null,
    val isSaving: Boolean = false,
)

private data class AccountEditorDraft(
    val isDialogOpen: Boolean = false,
    val editingAccount: Account? = null,
    val nameInput: String = "",
    val balanceInput: String = "0,00",
    val selectedType: AccountType = AccountType.CHECKING,
    val nameError: String? = null,
    val balanceError: String? = null,
    val feedbackMessage: String? = null,
    val isSaving: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AccountsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val accountRepository: AccountRepository,
    private val preferencesRepository: AppPreferencesRepository,
) : ViewModel() {

    private val draft = MutableStateFlow(AccountEditorDraft())

    private val accountsFlow = authRepository.sessionState.flatMapLatest { session ->
        if (session is AuthSessionState.Authenticated) {
            accountRepository.observeAccounts(session.user.uid)
        } else {
            flowOf(emptyList())
        }
    }

    val uiState: StateFlow<AccountsUiState> = combine(
        authRepository.sessionState,
        accountsFlow,
        preferencesRepository.preferences,
        draft,
    ) { session, accounts, prefs, editor ->
        val totalMinor = accounts
            .filter { it.currency == prefs.currency }
            .fold(0L) { acc, item -> Math.addExact(acc, item.balance.minorUnits) }

        AccountsUiState(
            isAuthenticated = session is AuthSessionState.Authenticated,
            accounts = accounts,
            totalBalance = Money(totalMinor, prefs.currency),
            isDialogOpen = editor.isDialogOpen,
            editingAccount = editor.editingAccount,
            nameInput = editor.nameInput,
            balanceInput = editor.balanceInput,
            selectedType = editor.selectedType,
            nameError = editor.nameError,
            balanceError = editor.balanceError,
            feedbackMessage = editor.feedbackMessage,
            isSaving = editor.isSaving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AccountsUiState(),
    )

    fun openCreateDialog() {
        draft.value = AccountEditorDraft(isDialogOpen = true, balanceInput = "0,00")
    }

    fun openEditDialog(account: Account) {
        val decimal = MoneyFormatter.format(account.balance)
            .replace(account.currency.symbol, "")
            .replace(".", "")
            .trim()
        draft.value = AccountEditorDraft(
            isDialogOpen = true,
            editingAccount = account,
            nameInput = account.name,
            balanceInput = decimal,
            selectedType = account.type,
        )
    }

    fun dismissDialog() {
        draft.update { it.copy(isDialogOpen = false, nameError = null, balanceError = null) }
    }

    fun onNameChange(value: String) {
        draft.update { it.copy(nameInput = value, nameError = null) }
    }

    fun onBalanceChange(value: String) {
        draft.update { it.copy(balanceInput = value, balanceError = null) }
    }

    fun onTypeSelected(type: AccountType) {
        draft.update { it.copy(selectedType = type) }
    }

    fun saveAccount() {
        val session = authRepository.sessionState.value
        if (session !is AuthSessionState.Authenticated) {
            draft.update {
                it.copy(feedbackMessage = "Inicia sesión en Firebase para guardar cuentas en tu espacio privado.")
            }
            return
        }

        val currentDraft = draft.value
        val currency = preferencesRepository.preferences.value.currency
        val nameErr = AccountValidator.validateName(currentDraft.nameInput)
        val parsedMoney = MoneyFormatter.parseInput(
            rawInput = currentDraft.balanceInput,
            currency = currency,
            allowZero = true,
            allowNegative = true,
        )
        val balanceErr = if (parsedMoney == null) {
            "Importe inválido (máximo ${currency.fractionDigits} decimales)."
        } else null

        if (nameErr != null || balanceErr != null || parsedMoney == null) {
            draft.update { it.copy(nameError = nameErr, balanceError = balanceErr) }
            return
        }

        viewModelScope.launch {
            draft.update { it.copy(isSaving = true) }
            val existing = currentDraft.editingAccount
            val account = Account(
                id = existing?.id.orEmpty(),
                ownerUid = session.user.uid,
                name = currentDraft.nameInput.trim(),
                type = currentDraft.selectedType,
                balance = parsedMoney,
                currency = existing?.currency ?: currency,
                isArchived = false,
                createdAtEpochMillis = existing?.createdAtEpochMillis ?: 0L,
                updatedAtEpochMillis = 0L,
            )
            when (val res = accountRepository.saveAccount(session.user.uid, account)) {
                is DomainResult.Success -> {
                    draft.value = AccountEditorDraft(feedbackMessage = "Cuenta guardada correctamente.")
                }
                is DomainResult.Error -> {
                    draft.update { it.copy(isSaving = false, feedbackMessage = res.message) }
                }
            }
        }
    }

    fun archiveAccount(accountId: String) {
        val session = authRepository.sessionState.value as? AuthSessionState.Authenticated ?: return
        viewModelScope.launch {
            when (val res = accountRepository.archiveAccount(session.user.uid, accountId)) {
                is DomainResult.Success -> draft.update { it.copy(feedbackMessage = "Cuenta archivada.") }
                is DomainResult.Error -> draft.update { it.copy(feedbackMessage = res.message) }
            }
        }
    }
}
