package com.financeai.app.data.transactions

import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.common.FirestoreUserPaths
import com.financeai.app.data.accounts.AccountDto
import com.financeai.app.data.firebase.FirebaseClientProvider
import com.financeai.app.domain.transactions.Transaction
import com.financeai.app.domain.transactions.TransactionCalculator
import com.financeai.app.domain.transactions.TransactionRepository
import com.financeai.app.domain.transactions.TransactionValidator
import com.google.firebase.firestore.Query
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
class FirestoreTransactionRepository @Inject constructor(
    private val clientProvider: FirebaseClientProvider,
) : TransactionRepository {

    override fun observeTransactions(uid: String): Flow<List<Transaction>> {
        val firestore = clientProvider.firestoreOrNull() ?: return flowOf(emptyList())
        val safeUid = FirestoreUserPaths.requireValidUid(uid)
        return callbackFlow {
            val registration = firestore.collection(FirestoreUserPaths.transactions(safeUid))
                .orderBy("dateEpochMillis", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents
                        ?.mapNotNull { doc ->
                            doc.toObject(TransactionDto::class.java)?.copy(id = doc.id)?.toDomain()
                        }
                        ?: emptyList()
                    trySend(list)
                }
            awaitClose { registration.remove() }
        }
    }

    override suspend fun getTransactionById(uid: String, transactionId: String): Transaction? {
        val firestore = clientProvider.firestoreOrNull() ?: return null
        val safeUid = FirestoreUserPaths.requireValidUid(uid)
        val snap = firestore.collection(FirestoreUserPaths.transactions(safeUid))
            .document(transactionId)
            .get()
            .await()
        return snap.toObject(TransactionDto::class.java)?.copy(id = snap.id)?.toDomain()
    }

    override suspend fun createTransaction(uid: String, transaction: Transaction): DomainResult<Unit> {
        val firestore = clientProvider.firestoreOrNull()
            ?: return DomainResult.Error("Firebase no está configurado.")
        TransactionValidator.validateTransaction(transaction)?.let { return DomainResult.Error(it) }

        return try {
            val safeUid = FirestoreUserPaths.requireValidUid(uid)
            val txId = transaction.id.ifBlank { UUID.randomUUID().toString() }
            val now = System.currentTimeMillis()
            val normalized = transaction.copy(
                id = txId,
                ownerUid = safeUid,
                description = transaction.description.trim(),
                createdAtEpochMillis = if (transaction.createdAtEpochMillis == 0L) now else transaction.createdAtEpochMillis,
                updatedAtEpochMillis = now,
            )

            val txRef = firestore.collection(FirestoreUserPaths.transactions(safeUid)).document(txId)
            val accountRef = firestore.collection(FirestoreUserPaths.accounts(safeUid))
                .document(normalized.accountId)

            firestore.runTransaction { fsTx ->
                val accountSnap = fsTx.get(accountRef)
                val accountDto = accountSnap.toObject(AccountDto::class.java)
                    ?: throw IllegalStateException("La cuenta asociada no existe.")

                if (accountDto.currency == normalized.currency.code) {
                    val delta = TransactionCalculator.signedAccountDelta(
                        normalized.type,
                        normalized.amount.minorUnits,
                    )
                    val newBalance = Math.addExact(accountDto.balanceMinorUnits, delta)
                    fsTx.update(
                        accountRef,
                        mapOf(
                            "balanceMinorUnits" to newBalance,
                            "updatedAtEpochMillis" to now,
                        ),
                    )
                }

                fsTx.set(txRef, TransactionDto.fromDomain(normalized))
            }.await()

            DomainResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: IllegalStateException) {
            DomainResult.Error(e.message ?: "No se pudo registrar el movimiento.")
        } catch (_: Throwable) {
            DomainResult.Error("No se pudo registrar el movimiento en Firestore.")
        }
    }

    override suspend fun updateTransaction(
        uid: String,
        previous: Transaction,
        updated: Transaction,
    ): DomainResult<Unit> {
        val firestore = clientProvider.firestoreOrNull()
            ?: return DomainResult.Error("Firebase no está configurado.")
        TransactionValidator.validateTransaction(updated)?.let { return DomainResult.Error(it) }

        return try {
            val safeUid = FirestoreUserPaths.requireValidUid(uid)
            val now = System.currentTimeMillis()
            val normalized = updated.copy(
                id = previous.id,
                ownerUid = safeUid,
                description = updated.description.trim(),
                createdAtEpochMillis = previous.createdAtEpochMillis,
                updatedAtEpochMillis = now,
            )

            val txRef = firestore.collection(FirestoreUserPaths.transactions(safeUid))
                .document(previous.id)
            val prevAccountRef = firestore.collection(FirestoreUserPaths.accounts(safeUid))
                .document(previous.accountId)
            val nextAccountRef = firestore.collection(FirestoreUserPaths.accounts(safeUid))
                .document(normalized.accountId)

            firestore.runTransaction { fsTx ->
                val prevSnap = fsTx.get(prevAccountRef)
                val prevDto = prevSnap.toObject(AccountDto::class.java)

                if (previous.accountId == normalized.accountId) {
                    if (prevDto != null && prevDto.currency == normalized.currency.code) {
                        val revert = -TransactionCalculator.signedAccountDelta(
                            previous.type,
                            previous.amount.minorUnits,
                        )
                        val apply = TransactionCalculator.signedAccountDelta(
                            normalized.type,
                            normalized.amount.minorUnits,
                        )
                        val newBalance = Math.addExact(
                            prevDto.balanceMinorUnits,
                            Math.addExact(revert, apply),
                        )
                        fsTx.update(
                            prevAccountRef,
                            mapOf(
                                "balanceMinorUnits" to newBalance,
                                "updatedAtEpochMillis" to now,
                            ),
                        )
                    }
                } else {
                    val nextSnap = fsTx.get(nextAccountRef)
                    val nextDto = nextSnap.toObject(AccountDto::class.java)
                        ?: throw IllegalStateException("La nueva cuenta seleccionada no existe.")

                    if (prevDto != null && prevDto.currency == previous.currency.code) {
                        val revert = -TransactionCalculator.signedAccountDelta(
                            previous.type,
                            previous.amount.minorUnits,
                        )
                        fsTx.update(
                            prevAccountRef,
                            mapOf(
                                "balanceMinorUnits" to Math.addExact(prevDto.balanceMinorUnits, revert),
                                "updatedAtEpochMillis" to now,
                            ),
                        )
                    }
                    if (nextDto.currency == normalized.currency.code) {
                        val apply = TransactionCalculator.signedAccountDelta(
                            normalized.type,
                            normalized.amount.minorUnits,
                        )
                        fsTx.update(
                            nextAccountRef,
                            mapOf(
                                "balanceMinorUnits" to Math.addExact(nextDto.balanceMinorUnits, apply),
                                "updatedAtEpochMillis" to now,
                            ),
                        )
                    }
                }

                fsTx.set(txRef, TransactionDto.fromDomain(normalized))
            }.await()

            DomainResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: IllegalStateException) {
            DomainResult.Error(e.message ?: "No se pudo actualizar el movimiento.")
        } catch (_: Throwable) {
            DomainResult.Error("No se pudo actualizar el movimiento en Firestore.")
        }
    }

    override suspend fun deleteTransaction(uid: String, transaction: Transaction): DomainResult<Unit> {
        val firestore = clientProvider.firestoreOrNull()
            ?: return DomainResult.Error("Firebase no está configurado.")

        return try {
            val safeUid = FirestoreUserPaths.requireValidUid(uid)
            val now = System.currentTimeMillis()
            val txRef = firestore.collection(FirestoreUserPaths.transactions(safeUid))
                .document(transaction.id)
            val accountRef = firestore.collection(FirestoreUserPaths.accounts(safeUid))
                .document(transaction.accountId)

            firestore.runTransaction { fsTx ->
                val accountSnap = fsTx.get(accountRef)
                val accountDto = accountSnap.toObject(AccountDto::class.java)
                if (accountDto != null && accountDto.currency == transaction.currency.code) {
                    val revert = -TransactionCalculator.signedAccountDelta(
                        transaction.type,
                        transaction.amount.minorUnits,
                    )
                    fsTx.update(
                        accountRef,
                        mapOf(
                            "balanceMinorUnits" to Math.addExact(accountDto.balanceMinorUnits, revert),
                            "updatedAtEpochMillis" to now,
                        ),
                    )
                }
                fsTx.delete(txRef)
            }.await()

            DomainResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            DomainResult.Error("No se pudo eliminar el movimiento.")
        }
    }
}
