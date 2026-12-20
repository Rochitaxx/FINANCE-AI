package com.financeai.app.data.budgets

import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.common.FirestoreUserPaths
import com.financeai.app.data.firebase.FirebaseClientProvider
import com.financeai.app.domain.budgets.Budget
import com.financeai.app.domain.budgets.BudgetRepository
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
class FirestoreBudgetRepository @Inject constructor(
    private val clientProvider: FirebaseClientProvider,
) : BudgetRepository {

    override fun observeBudgets(uid: String): Flow<List<Budget>> {
        val firestore = clientProvider.firestoreOrNull() ?: return flowOf(emptyList())
        val safeUid = FirestoreUserPaths.requireValidUid(uid)
        return callbackFlow {
            val registration = firestore.collection(FirestoreUserPaths.budgets(safeUid))
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val budgets = snapshot?.documents
                        ?.mapNotNull { doc ->
                            doc.toObject(BudgetDto::class.java)?.copy(id = doc.id)?.toDomain()
                        }
                        ?.sortedBy { it.categoryName.lowercase() }
                        ?: emptyList()
                    trySend(budgets)
                }
            awaitClose { registration.remove() }
        }
    }

    override suspend fun saveBudget(uid: String, budget: Budget): DomainResult<Unit> {
        val firestore = clientProvider.firestoreOrNull()
            ?: return DomainResult.Error("Firebase no está configurado.")
        if (budget.limitAmount.minorUnits <= 0L) {
            return DomainResult.Error("El límite debe ser mayor que cero.")
        }

        return try {
            val safeUid = FirestoreUserPaths.requireValidUid(uid)
            val id = budget.id.ifBlank { UUID.randomUUID().toString() }
            val now = System.currentTimeMillis()
            val normalized = budget.copy(
                id = id,
                ownerUid = safeUid,
                createdAtEpochMillis = if (budget.createdAtEpochMillis == 0L) now else budget.createdAtEpochMillis,
                updatedAtEpochMillis = now,
            )
            firestore.collection(FirestoreUserPaths.budgets(safeUid))
                .document(id)
                .set(BudgetDto.fromDomain(normalized))
                .await()
            DomainResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            DomainResult.Error("No se pudo guardar el presupuesto.")
        }
    }

    override suspend fun deleteBudget(uid: String, budgetId: String): DomainResult<Unit> {
        val firestore = clientProvider.firestoreOrNull()
            ?: return DomainResult.Error("Firebase no está configurado.")
        return try {
            val safeUid = FirestoreUserPaths.requireValidUid(uid)
            firestore.collection(FirestoreUserPaths.budgets(safeUid))
                .document(budgetId)
                .delete()
                .await()
            DomainResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            DomainResult.Error("No se pudo eliminar el presupuesto.")
        }
    }
}
