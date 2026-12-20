package com.financeai.app.presentation.transactions

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Euro
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.financeai.app.core.ui.components.FinanceCard
import com.financeai.app.core.ui.components.FinancePrimaryButton
import com.financeai.app.core.ui.components.FinanceSecondaryButton
import com.financeai.app.core.ui.components.FinanceTextField
import com.financeai.app.core.ui.components.FinanceTopBar
import com.financeai.app.domain.transactions.TransactionType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormScreen(
    initialType: TransactionType,
    transactionId: String? = null,
    onBackClick: () -> Unit,
    viewModel: TransactionFormViewModel = hiltViewModel(),
) {
    LaunchedEffect(initialType, transactionId) {
        viewModel.initialize(initialType, transactionId)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    val dateFormatter = remember {
        SimpleDateFormat("dd 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-ES"))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FinanceTopBar(
                title = when {
                    state.isEditing -> "Editar movimiento"
                    state.type == TransactionType.INCOME -> "Nuevo ingreso"
                    else -> "Nuevo gasto"
                },
                subtitle = "Moneda: ${state.currency.code}",
                onBackClick = onBackClick,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TransactionType.entries.forEach { type ->
                    FilterChip(
                        selected = state.type == type,
                        onClick = { viewModel.onTypeSelected(type) },
                        label = { Text(type.label) },
                    )
                }
            }

            FinanceCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    FinanceTextField(
                        value = state.amountInput,
                        onValueChange = viewModel::onAmountChange,
                        label = "Importe (${state.currency.code})",
                        placeholder = "0,00",
                        leadingIcon = Icons.Rounded.Euro,
                        errorText = state.amountError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    FinanceTextField(
                        value = state.descriptionInput,
                        onValueChange = viewModel::onDescriptionChange,
                        label = "Descripción",
                        placeholder = "Ej. Supermercado o Nómina",
                        leadingIcon = Icons.Rounded.Description,
                        errorText = state.descriptionError,
                    )

                    FinanceSecondaryButton(
                        text = "Fecha: ${dateFormatter.format(Date(state.dateEpochMillis))}",
                        icon = Icons.Rounded.CalendarToday,
                        onClick = { showDatePicker = true },
                    )

                    if (state.availableCategories.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Categoría", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                state.availableCategories.forEach { cat ->
                                    FilterChip(
                                        selected = state.selectedCategoryId == cat.id,
                                        onClick = { viewModel.onCategorySelected(cat.id) },
                                        label = { Text(cat.name) },
                                    )
                                }
                            }
                        }
                    }

                    if (state.availableAccounts.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Cuenta asociada", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                state.availableAccounts.forEach { account ->
                                    FilterChip(
                                        selected = state.selectedAccountId == account.id,
                                        onClick = { viewModel.onAccountSelected(account.id) },
                                        label = { Text(account.name) },
                                    )
                                }
                            }
                        }
                    }

                    state.selectionError?.let { error ->
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    FinancePrimaryButton(
                        text = when {
                            state.isSaving -> "Guardando..."
                            !state.isAuthenticated -> "Validar importe (sin Firebase)"
                            state.isEditing -> "Guardar cambios"
                            else -> "Guardar movimiento"
                        },
                        enabled = !state.isSaving,
                        onClick = { viewModel.submit(onSaved = onBackClick) },
                    )

                    state.statusBanner?.let { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = state.dateEpochMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let(viewModel::onDateSelected)
                        showDatePicker = false
                    },
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
