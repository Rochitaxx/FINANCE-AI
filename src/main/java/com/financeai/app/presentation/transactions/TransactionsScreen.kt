package com.financeai.app.presentation.transactions

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.financeai.app.core.designsystem.theme.FinanceTheme
import com.financeai.app.core.ui.components.AmountText
import com.financeai.app.core.ui.components.EmptyStateView
import com.financeai.app.core.ui.components.FinanceCard
import com.financeai.app.core.ui.components.FinanceSecondaryButton
import com.financeai.app.core.ui.components.FinanceTextField
import com.financeai.app.core.ui.components.FinanceTopBar
import com.financeai.app.domain.transactions.DateRangeFilter
import com.financeai.app.domain.transactions.TransactionType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransactionsScreen(
    onOpenNewIncome: () -> Unit,
    onOpenNewExpense: () -> Unit,
    onEditTransaction: (String) -> Unit,
    onOpenCategories: () -> Unit,
    onOpenAccounts: () -> Unit,
    viewModel: TransactionsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dateFormatter = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("es-ES"))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FinanceTopBar(
                title = "Movimientos",
                subtitle = "Ingresos, gastos y filtros",
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenNewExpense,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Añadir movimiento")
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                FinanceTextField(
                    value = state.filter.query,
                    onValueChange = viewModel::onQueryChange,
                    label = "Buscar movimientos",
                    placeholder = "Supermercado, nómina, cuenta...",
                    leadingIcon = Icons.Rounded.Search,
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = state.filter.type == null,
                        onClick = { viewModel.onTypeFilterSelected(null) },
                        label = { Text("Todos") },
                    )
                    TransactionType.entries.forEach { type ->
                        FilterChip(
                            selected = state.filter.type == type,
                            onClick = { viewModel.onTypeFilterSelected(type) },
                            label = { Text(if (type == TransactionType.INCOME) "Ingresos" else "Gastos") },
                        )
                    }
                    DateRangeFilter.entries.forEach { range ->
                        FilterChip(
                            selected = state.filter.dateRange == range,
                            onClick = { viewModel.onDateRangeSelected(range) },
                            label = { Text(range.label) },
                        )
                    }
                }
            }

            if (state.categories.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = state.filter.categoryId == null,
                            onClick = { viewModel.onCategoryFilterSelected(null) },
                            label = { Text("Todas las categorías") },
                        )
                        state.categories.forEach { cat ->
                            FilterChip(
                                selected = state.filter.categoryId == cat.id,
                                onClick = { viewModel.onCategoryFilterSelected(cat.id) },
                                label = { Text(cat.name) },
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FinanceSecondaryButton(
                        text = "Categorías",
                        icon = Icons.Rounded.Category,
                        onClick = onOpenCategories,
                        modifier = Modifier.weight(1f),
                    )
                    FinanceSecondaryButton(
                        text = "Cuentas",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        onClick = onOpenAccounts,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (state.isAuthenticated) {
                item {
                    FinanceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    "Ingresos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                AmountText(
                                    money = state.totals.totalIncome,
                                    color = FinanceTheme.extendedColors.income,
                                )
                            }
                            Column {
                                Text(
                                    "Gastos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                AmountText(
                                    money = state.totals.totalExpense,
                                    color = FinanceTheme.extendedColors.expense,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "Balance",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                AmountText(money = state.totals.netSavings)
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

            if (!state.isAuthenticated) {
                item {
                    EmptyStateView(
                        title = "Inicia sesión para guardar movimientos",
                        description = "Cada movimiento se registra bajo users/{uid}/transactions y actualiza el saldo de tu cuenta de forma atómica. Puedes probar la validación del formulario igualmente.",
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        actionLabel = "Probar formulario de ingreso",
                        onActionClick = onOpenNewIncome,
                    )
                }
            } else if (state.transactions.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Sin movimientos para los filtros actuales",
                        description = "Registra un ingreso o un gasto para empezar a controlar tu balance.",
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        actionLabel = "Registrar ingreso",
                        onActionClick = onOpenNewIncome,
                    )
                }
            } else {
                items(state.transactions, key = { it.id }) { tx ->
                    val isIncome = tx.type == TransactionType.INCOME
                    FinanceCard(onClick = { onEditTransaction(tx.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.description, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${tx.categoryName} • ${tx.accountName} • ${dateFormatter.format(Date(tx.dateEpochMillis))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            AmountText(
                                money = if (isIncome) tx.amount else -tx.amount,
                                color = if (isIncome) {
                                    FinanceTheme.extendedColors.income
                                } else {
                                    FinanceTheme.extendedColors.expense
                                },
                                showPlusSign = isIncome,
                            )
                            IconButton(onClick = { viewModel.requestDelete(tx) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Eliminar movimiento",
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    state.pendingDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text("Eliminar movimiento") },
            text = {
                Text("¿Deseas eliminar «${tx.description}» y revertir su impacto en la cuenta ${tx.accountName}?")
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) {
                    Text("Cancelar")
                }
            },
        )
    }
}
