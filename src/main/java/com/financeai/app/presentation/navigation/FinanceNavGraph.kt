package com.financeai.app.presentation.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.financeai.app.domain.transactions.TransactionType
import com.financeai.app.presentation.accounts.AccountsScreen
import com.financeai.app.presentation.ai.AiAgentScreen
import com.financeai.app.presentation.ai.PendingActionApprovalScreen
import com.financeai.app.presentation.analytics.AnalyticsScreen
import com.financeai.app.presentation.auth.ForgotPasswordScreen
import com.financeai.app.presentation.auth.LoginScreen
import com.financeai.app.presentation.auth.RegisterScreen
import com.financeai.app.presentation.auth.SplashScreen
import com.financeai.app.presentation.budgets.BudgetsScreen
import com.financeai.app.presentation.categories.CategoriesScreen
import com.financeai.app.presentation.dashboard.DashboardScreen
import com.financeai.app.presentation.savings.SavingsScreen
import com.financeai.app.presentation.settings.ProfileScreen
import com.financeai.app.presentation.settings.SettingsScreen
import com.financeai.app.presentation.transactions.TransactionFormScreen
import com.financeai.app.presentation.transactions.TransactionsScreen

private data class TopLevelDestination(
    val route: FinanceRoute,
    val label: String,
    val icon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(FinanceRoute.Dashboard, "Inicio", Icons.Rounded.Home),
    TopLevelDestination(FinanceRoute.Transactions, "Movimientos", Icons.AutoMirrored.Rounded.ReceiptLong),
    TopLevelDestination(FinanceRoute.Analytics, "Análisis", Icons.Rounded.PieChart),
    TopLevelDestination(FinanceRoute.Savings, "Ahorros", Icons.Rounded.Savings),
    TopLevelDestination(FinanceRoute.AiAgent, "Agente IA", Icons.Rounded.AutoAwesome),
)

@Composable
fun FinanceNavGraph() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = topLevelDestinations.any { dest ->
        currentDestination?.hasRoute(dest.route::class) == true
    }

    val navigateClearingAuth: () -> Unit = {
        navController.navigate(FinanceRoute.Dashboard) {
            popUpTo(navController.graph.findStartDestination().id) {
                inclusive = true
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    topLevelDestinations.forEach { dest ->
                        val selected = currentDestination?.hasRoute(dest.route::class) == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(FinanceRoute.Dashboard) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(imageVector = dest.icon, contentDescription = dest.label)
                            },
                            label = {
                                Text(
                                    text = dest.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())) {
            NavHost(
                navController = navController,
                startDestination = FinanceRoute.Splash,
                enterTransition = { fadeIn(animationSpec = tween(220)) },
                exitTransition = { fadeOut(animationSpec = tween(180)) },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                composable<FinanceRoute.Splash> {
                    SplashScreen(
                        onNavigateToLogin = {
                            navController.navigate(FinanceRoute.Login) {
                                popUpTo(FinanceRoute.Splash) { inclusive = true }
                            }
                        },
                        onNavigateToDashboard = {
                            navController.navigate(FinanceRoute.Dashboard) {
                                popUpTo(FinanceRoute.Splash) { inclusive = true }
                            }
                        },
                    )
                }

                composable<FinanceRoute.Login> {
                    LoginScreen(
                        onNavigateToRegister = { navController.navigate(FinanceRoute.Register) },
                        onNavigateToForgotPassword = { navController.navigate(FinanceRoute.ForgotPassword) },
                        onAuthenticated = navigateClearingAuth,
                        onEnterPreviewShell = navigateClearingAuth,
                    )
                }

                composable<FinanceRoute.Register> {
                    RegisterScreen(
                        onBackClick = { navController.popBackStack() },
                        onAuthenticated = navigateClearingAuth,
                    )
                }

                composable<FinanceRoute.ForgotPassword> {
                    ForgotPasswordScreen(onBackClick = { navController.popBackStack() })
                }

                composable<FinanceRoute.Dashboard> {
                    DashboardScreen(
                        onOpenIncomeForm = {
                            navController.navigate(
                                FinanceRoute.TransactionForm(TransactionType.INCOME.wireValue),
                            )
                        },
                        onOpenExpenseForm = {
                            navController.navigate(
                                FinanceRoute.TransactionForm(TransactionType.EXPENSE.wireValue),
                            )
                        },
                        onOpenAiAgent = {
                            navController.navigate(FinanceRoute.AiAgent) {
                                popUpTo(FinanceRoute.Dashboard) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenProfile = { navController.navigate(FinanceRoute.Profile) },
                        onOpenSettings = { navController.navigate(FinanceRoute.Settings) },
                    )
                }

                composable<FinanceRoute.Transactions> {
                    TransactionsScreen(
                        onOpenNewIncome = {
                            navController.navigate(
                                FinanceRoute.TransactionForm(TransactionType.INCOME.wireValue),
                            )
                        },
                        onOpenNewExpense = {
                            navController.navigate(
                                FinanceRoute.TransactionForm(TransactionType.EXPENSE.wireValue),
                            )
                        },
                        onEditTransaction = { txId ->
                            navController.navigate(
                                FinanceRoute.TransactionForm(
                                    typeWireValue = TransactionType.EXPENSE.wireValue,
                                    transactionId = txId,
                                ),
                            )
                        },
                        onOpenCategories = { navController.navigate(FinanceRoute.Categories) },
                        onOpenAccounts = { navController.navigate(FinanceRoute.Accounts) },
                    )
                }

                composable<FinanceRoute.Analytics> {
                    AnalyticsScreen(
                        onOpenBudgets = { navController.navigate(FinanceRoute.Budgets) },
                    )
                }

                composable<FinanceRoute.Savings> {
                    SavingsScreen()
                }

                composable<FinanceRoute.AiAgent> {
                    AiAgentScreen(
                        onOpenPendingApprovals = {
                            navController.navigate(FinanceRoute.PendingActionApproval)
                        },
                    )
                }

                composable<FinanceRoute.TransactionForm> { backStackEntry ->
                    val args = backStackEntry.toRoute<FinanceRoute.TransactionForm>()
                    TransactionFormScreen(
                        initialType = TransactionType.fromWire(args.typeWireValue),
                        transactionId = args.transactionId,
                        onBackClick = { navController.popBackStack() },
                    )
                }

                composable<FinanceRoute.Categories> {
                    CategoriesScreen(onBackClick = { navController.popBackStack() })
                }

                composable<FinanceRoute.Accounts> {
                    AccountsScreen(onBackClick = { navController.popBackStack() })
                }

                composable<FinanceRoute.Budgets> {
                    BudgetsScreen(onBackClick = { navController.popBackStack() })
                }

                composable<FinanceRoute.PendingActionApproval> {
                    PendingActionApprovalScreen(onBackClick = { navController.popBackStack() })
                }

                composable<FinanceRoute.Profile> {
                    ProfileScreen(
                        onBackClick = { navController.popBackStack() },
                        onOpenSettings = { navController.navigate(FinanceRoute.Settings) },
                        onSignOutToLogin = {
                            navController.navigate(FinanceRoute.Login) {
                                popUpTo(FinanceRoute.Dashboard) { inclusive = true }
                            }
                        },
                    )
                }

                composable<FinanceRoute.Settings> {
                    SettingsScreen(onBackClick = { navController.popBackStack() })
                }
            }
        }
    }
}
