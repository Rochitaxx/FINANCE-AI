package com.financeai.app.presentation.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.financeai.app.core.ui.components.EmptyStateView
import com.financeai.app.core.ui.components.FinanceCard
import com.financeai.app.core.ui.components.FinanceTextField
import com.financeai.app.core.ui.components.FinanceTopBar
import com.financeai.app.core.ui.components.StatusBadge
import com.financeai.app.domain.transactions.TransactionType

private val categoryColorOptions = listOf(
    0xFF16C784L,
    0xFF4DA6FFL,
    0xFFF5A623L,
    0xFFFF6B6BL,
    0xFFB388FFL,
    0xFF26C6DAL,
)

@Composable
fun CategoriesScreen(
    onBackClick: () -> Unit,
    viewModel: CategoriesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FinanceTopBar(
                title = "Categorías",
                subtitle = "Personalizadas para ingresos y gastos",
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
                    Icon(Icons.Rounded.Add, contentDescription = "Nueva categoría")
                }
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransactionType.entries.forEach { type ->
                        FilterChip(
                            selected = state.selectedTab == type,
                            onClick = { viewModel.onTabSelected(type) },
                            label = { Text(if (type == TransactionType.EXPENSE) "Gastos" else "Ingresos") },
                        )
                    }
                }
            }

            if (!state.isAuthenticated) {
                item {
                    EmptyStateView(
                        title = "Inicia sesión para gestionar categorías",
                        description = "Las categorías se almacenan por usuario bajo users/{uid}/categories en Firestore.",
                        icon = Icons.Rounded.Category,
                    )
                }
            } else if (state.categories.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Sin categorías en este apartado",
                        description = "Añade tu propia categoría personalizada para organizar tus movimientos.",
                        icon = Icons.Rounded.Category,
                        actionLabel = "Crear categoría",
                        onActionClick = viewModel::openCreateDialog,
                    )
                }
            } else {
                items(state.categories, key = { it.id }) { category ->
                    FinanceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(category.colorHex)),
                            )
                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            if (category.isSystemDefault) {
                                StatusBadge(
                                    text = "Base",
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                IconButton(onClick = { viewModel.deleteCategory(category.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Eliminar categoría",
                                    )
                                }
                            }
                        }
                    }
                }
            }

            state.feedbackMessage?.let { msg ->
                item {
                    Text(
                        text = msg,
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
            title = { Text("Nueva categoría (${state.selectedTab.label.lowercase()})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FinanceTextField(
                        value = state.nameInput,
                        onValueChange = viewModel::onNameChange,
                        label = "Nombre de la categoría",
                        placeholder = "Ej. Mascotas, Inversiones...",
                        errorText = state.nameError,
                    )
                    Text("Color", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        categoryColorOptions.forEach { hex ->
                            val selected = state.selectedColorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                2.dp,
                                                MaterialTheme.colorScheme.onBackground,
                                                CircleShape,
                                            )
                                        } else Modifier,
                                    )
                                    .clickable { viewModel.onColorSelected(hex) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::saveCategory, enabled = !state.isSaving) {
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
