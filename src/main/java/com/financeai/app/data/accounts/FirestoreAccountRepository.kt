package com.financeai.app.data.accounts

import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.common.FirestoreUserPaths
import com.financeai.app.core.model.CurrencyCode
import com.financeai.app.core.model.Money
import com.financeai.app.data.firebase.FirebaseClientProvider
import com.financeai.app.domain.accounts.Account
import com.financeai.app.domain.accounts.AccountRepository
import com.financeai.app.domain.accounts.AccountType
import com.financeai.app.domain.accounts.AccountValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreAccountRepository @Inject constructor(
    private val clientProvider: FirebaseClientProvider,
) : AccountRepository {

    override fun observeAccounts(uid: String): Flow<List<Account>> {
        val firestore = clientProvider.firestoreOrNull() ?: return flowOf(emptyList())
        val safeUid = FirestoreUserPaths.requireValidUid(uid)
        return callbackFlow {
            val registration = firestore.collection(FirestoreUserPaths.accounts(safeUid))
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val accounts = snapshot?.documents
                        ?.mapNotNull { doc ->
                            doc.toObject(AccountDto::class.java)?.copy(id = doc.id)?.toDomain()
                        }
                        ?.filter { !it.isArchived }
                        ?.sortedBy { it.createdAtEpochMillis }
                        ?: emptyList()
                    trySend(accounts)
                }
            awaitClose { registration.remove() }
        }
    }

    override suspend fun ensureDefaultAccount(
        uid: String,
        currency: CurrencyCode,
    ): DomainResult<Account> {
        val firestore = clientProvider.firestoreOrNull()
            ?: return DomainResult.Error("Firebase no está configurado.")
        return try {
            val safeUid = FirestoreUserPaths.requireValidUid(uid)
            val col = firestore.collection(FirestoreUserPaths.accounts(safeUid))
            val existing = col.limit(1).get().await()
            val first = existing.documents.firstOrNull()?.let { doc ->
                doc.toObject(AccountDto::class.java)?.copy(id = doc.id)?.toDomain()
            }
            if (first != null) return DomainResult.Success(first)

            val now = System.currentTimeMillis()
            val defaultAccount = Account(
                id = "acc_main",
                ownerUid = safeUid,
                name = "Cuenta principal",
                type = AccountType.CHECKING,
                balance = Money.zero(currency),
                currency = currency,
                isArchived = false,
                createdAtEpochMillis = now,
                updatedAtEpochMillis = now,
            )
            col.document(defaultAccount.id).set(AccountDto.fromDomain(defaultAccount)).await()
            DomainResult.Success(defaultAccount)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            DomainResult.Error(
                "No se pudo inicializar la cuenta principal: ${t.localizedMessage ?: "error de Firestore"}",
            )
        }
    }

    override suspend fun saveAccount(uid: String, account: Account): DomainResult<Unit> {
        val firestore = clientProvider.firestoreOrNull()
            ?: return DomainResult.Error("Firebase no está configurado.")
        AccountValidator.validateName(account.name)?.let { return DomainResult.Error(it) }

        return try {
            val safeUid = FirestoreUserPaths.requireValidUid(uid)
            val accountId = account.id.ifBlank { UUID.randomUUID().toString() }
            val now = System.currentTimeMillis()
            val normalized = account.copy(
                id = accountId,
                ownerUid = safeUid,
                name = account.name.trim(),
                createdAtEpochMillis = if (account.createdAtEpochMillis == 0L) now else account.createdAtEpochMillis,
                updatedAtEpochMillis = now,
            )
            firestore.collection(FirestoreUserPaths.accounts(safeUid))
                .document(accountId)
                .set(AccountDto.fromDomain(normalized))
                .await()
            DomainResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            DomainResult.Error("No se pudo guardar la cuenta.")
        }
    }

    override suspend fun archiveAccount(uid: String, accountId: String): DomainResult<Unit> {
        val firestore = clientProvider.firestoreOrNull()
            ?: return DomainResult.Error("Firebase no está configurado.")
        return try {
            val safeUid = FirestoreUserPaths.requireValidUid(uid)
            firestore.collection(FirestoreUserPaths.accounts(safeUid))
                .document(accountId)
                .update(
                    mapOf(
                        "isArchived" to true,
                        "updatedAtEpochMillis" to System.currentTimeMillis(),
                    ),
                )
                .await()
            DomainResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            DomainResult.Error("No se pudo archivar la cuenta.")
        }
    }
}
