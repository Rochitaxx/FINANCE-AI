package com.financeai.app.core.di

import com.financeai.app.core.common.AppPreferencesRepository
import com.financeai.app.data.accounts.FirestoreAccountRepository
import com.financeai.app.data.ai.AiFunctionsGateway
import com.financeai.app.data.ai.FirestoreAiAgentRepository
import com.financeai.app.data.ai.HybridAiFunctionsGateway
import com.financeai.app.data.auth.FirebaseAuthGateway
import com.financeai.app.data.auth.FirebaseAuthRepository
import com.financeai.app.data.auth.RealFirebaseAuthGateway
import com.financeai.app.data.budgets.FirestoreBudgetRepository
import com.financeai.app.data.categories.FirestoreCategoryRepository
import com.financeai.app.data.firebase.FirebaseClientProvider
import com.financeai.app.data.firebase.FirebaseClients
import com.financeai.app.data.savings.FirestoreSavingsGoalRepository
import com.financeai.app.data.settings.DataStorePreferencesRepository
import com.financeai.app.data.transactions.FirestoreTransactionRepository
import com.financeai.app.domain.accounts.AccountRepository
import com.financeai.app.domain.ai.AiAgentRepository
import com.financeai.app.domain.auth.AuthRepository
import com.financeai.app.domain.budgets.BudgetRepository
import com.financeai.app.domain.categories.CategoryRepository
import com.financeai.app.domain.savings.SavingsGoalRepository
import com.financeai.app.domain.transactions.TransactionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CoreModule {

    @Binds
    @Singleton
    abstract fun bindFirebaseClients(
        impl: FirebaseClientProvider,
    ): FirebaseClients

    @Binds
    @Singleton
    abstract fun bindAppPreferencesRepository(
        impl: DataStorePreferencesRepository,
    ): AppPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindFirebaseAuthGateway(
        impl: RealFirebaseAuthGateway,
    ): FirebaseAuthGateway

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: FirebaseAuthRepository,
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindAccountRepository(
        impl: FirestoreAccountRepository,
    ): AccountRepository

    @Binds
    @Singleton
    abstract fun bindCategoryRepository(
        impl: FirestoreCategoryRepository,
    ): CategoryRepository

    @Binds
    @Singleton
    abstract fun bindTransactionRepository(
        impl: FirestoreTransactionRepository,
    ): TransactionRepository

    @Binds
    @Singleton
    abstract fun bindBudgetRepository(
        impl: FirestoreBudgetRepository,
    ): BudgetRepository

    @Binds
    @Singleton
    abstract fun bindSavingsGoalRepository(
        impl: FirestoreSavingsGoalRepository,
    ): SavingsGoalRepository

    @Binds
    @Singleton
    abstract fun bindAiFunctionsGateway(
        impl: HybridAiFunctionsGateway,
    ): AiFunctionsGateway

    @Binds
    @Singleton
    abstract fun bindAiAgentRepository(
        impl: FirestoreAiAgentRepository,
    ): AiAgentRepository
}
