package com.financeai.app.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.financeai.app.core.ui.components.FinanceCard
import com.financeai.app.core.ui.components.FinanceSecondaryButton
import com.financeai.app.core.ui.components.FinanceTopBar
import com.financeai.app.domain.auth.AuthSessionState

@Composable
fun ProfileScreen(
    onBackClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOutToLogin: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val isDeleting by viewModel.isDeletingAccount.collectAsStateWithLifecycle()
    val deleteError by viewModel.deleteError.collectAsStateWithLifecycle()
    val authenticatedUser = (sessionState as? AuthSessionState.Authenticated)?.user
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FinanceTopBar(
                title = "Perfil",
                onBackClick = onBackClick,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FinanceCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column {
                        Text(
                            text = authenticatedUser?.displayName ?: "Modo vista previa",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = authenticatedUser?.email ?: "Sin sesión Firebase activa",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Moneda activa: ${prefs.currency.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            FinanceCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Espacio privado multiusuario", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (authenticatedUser != null) {
                            "Tus datos están aislados bajo la ruta privada users/${authenticatedUser.uid} con verificación en servidor."
                        } else {
                            "Añade google-services.json e inicia sesión para aislar tus datos bajo users/{uid}."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FinanceSecondaryButton(
                text = "Abrir Ajustes",
                icon = Icons.Rounded.Settings,
                onClick = onOpenSettings,
            )

            deleteError?.let { errorMsg ->
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            if (authenticatedUser != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    TextButton(
                        onClick = {
                            viewModel.clearDeleteError()
                            showDeleteConfirm = true
                        },
                        enabled = !isDeleting,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text(
                            text = if (isDeleting) "Eliminando cuenta..." else "Eliminar cuenta y datos",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            FinanceSecondaryButton(
                text = if (authenticatedUser != null) "Cerrar sesión" else "Volver a pantalla de acceso",
                icon = Icons.AutoMirrored.Rounded.Logout,
                enabled = !isDeleting,
                onClick = { viewModel.signOut(onSignOutToLogin) },
            )
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { if (!isDeleting) showDeleteConfirm = false },
            title = { Text("¿Eliminar cuenta permanentemente?") },
            text = {
                Text(
                    "Esta acción eliminará tu usuario de Firebase Auth y todos tus datos financieros (cuentas, movimientos, categorías, presupuestos, ahorros, chats IA y auditoría). No se puede deshacer.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAccount(onDeleted = onSignOutToLogin)
                    },
                    enabled = !isDeleting,
                ) {
                    Text("Eliminar definitivamente", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    enabled = !isDeleting,
                ) {
                    Text("Cancelar")
                }
            },
        )
    }
}
