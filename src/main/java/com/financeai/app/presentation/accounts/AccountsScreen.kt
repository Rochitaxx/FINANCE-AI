package com.financeai.app.presentation.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.financeai.app.core.ui.components.AmountText
import com.financeai.app.core.ui.components.EmptyStateView
import com.financeai.app.core.ui.components.FinanceCard
import com.financeai.app.core.ui.components.FinanceHeroCard
import com.financeai.app.core.ui.components.FinanceTextField
import com.financeai.app.core.ui.components.FinanceTopBar
import com.financeai.app.domain.accounts.AccountType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountsScreen(
    onBackClick: () -> Unit,
    viewModel: AccountsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FinanceTopBar(
                title = "Cuentas",
                subtitle = "Saldos y carteras manuales",
                onBackClick = onBackClick,
            )
        },
        floatingActionButton = {
            if (state.isAuthenticated) {
                FloatingActionButton(
                    onClick = viewModel::openCreateDialog,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Nueva cuenta")
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                FinanceHeroCard {
                    Text(
                        text = "Saldo total en cuentas",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    AmountText(
                        money = state.totalBalance,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            if (!state.isAuthenticated) {
                item {
                    EmptyStateView(
                        title = "Inicia sesión para gestionar tus cuentas",
                        description = "Las cuentas se guardan de forma privada en Firestore bajo tu UID (users/{uid}/accounts). Añade google-services.json e inicia sesión para crear o editar cuentas.",
                        icon = Icons.Rounded.AccountBalanceWallet,
                    )
                }
            } else if (state.accounts.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Sin cuentas activas",
                        description = "Crea tu primera cuenta corriente, de ahorro, efectivo o tarjeta manual.",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        actionLabel = "Crear cuenta",
                        onActionClick = viewModel::openCreateDialog,
                    )
                }
            } else {
                items(state.accounts, key = { it.id }) { account ->
                    FinanceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(account.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = account.type.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            AmountText(money = account.balance)
                            IconButton(onClick = { viewModel.openEditDialog(account) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar cuenta")
                            }
                            IconButton(onClick = { viewModel.archiveAccount(account.id) }) {
                                Icon(Icons.Rounded.Archive, contentDescription = "Archivar cuenta")
                            }
                        }
                    }
                }
            }

            state.feedbackMessage?.let { message ->
                item {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (state.isDialogOpen) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDialog,
            title = {
                Text(if (state.editingAccount == null) "Nueva cuenta" else "Editar cuenta")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FinanceTextField(
                        value = state.nameInput,
                        onValueChange = viewModel::onNameChange,
                        label = "Nombre de la cuenta",
                        placeholder = "Ej. Cuenta principal, Efectivo...",
                        errorText = state.nameError,
                    )
                    FinanceTextField(
                        value = state.balanceInput,
                        onValueChange = viewModel::onBalanceChange,
                        label = "Saldo (${state.totalBalance.currency.code})",
                        errorText = state.balanceError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AccountType.entries.forEach { type ->
                            FilterChip(
                                selected = state.selectedType == type,
                                onClick = { viewModel.onTypeSelected(type) },
                                label = { Text(type.label) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::saveAccount,
                    enabled = !state.isSaving,
                ) {
                    Text(if (state.isSaving) "Guardando..." else "Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDialog) {
                    Text("Cancelar")
                }
            },
        )
    }
}
