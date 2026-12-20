package com.financeai.app.data.savings

import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.common.FirestoreUserPaths
import com.financeai.app.core.model.Money
import com.financeai.app.data.firebase.FirebaseClientProvider
import com.financeai.app.domain.savings.SavingsGoal
import com.financeai.app.domain.savings.SavingsGoalRepository
import com.financeai.app.domain.savings.SavingsGoalValidator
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
class FirestoreSavingsGoalRepository @Inject constructor(
    private val clientProvider: FirebaseClientProvider,
) : SavingsGoalRepository {

    override fun observeSavingsGoals(uid: String): Flow<List<SavingsGoal>> {
        val firestore = clientProvider.firestoreOrNull() ?: return flowOf(emptyList())
        val safeUid = FirestoreUserPaths.requireValidUid(uid)
        return callbackFlow {
            val registration = firestore.collection(FirestoreUserPaths.savingsGoals(safeUid))
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents
                        ?.mapNotNull { doc ->
                            doc.toObject(SavingsGoalDto::class.java)?.copy(id = doc.id)?.toDomain()
                        }
                        ?.sortedBy { it.createdAtEpochMillis }
                        ?: emptyList()
                    trySend(list)
                }
            awaitClose { registration.remove() }
        }
    }

    override suspend fun saveSavingsGoal(uid: String, goal: SavingsGoal): DomainResult<Unit> {
        val firestore = clientProvider.firestoreOrNull()
            ?: return DomainResult.Error("Firebase no está configurado.")
        SavingsGoalValidator.validateGoal(goal)?.let { return DomainResult.Error(it) }

        return try {
            val safeUid = FirestoreUserPaths.requireValidUid(uid)
            val id = goal.id.ifBlank { UUID.randomUUID().toString() }
            val now = System.currentTimeMillis()
            val normalized = goal.copy(
                id = id,
                ownerUid = safeUid,
                name = goal.name.trim(),
                createdAtEpochMillis = if (goal.createdAtEpochMillis == 0L) now else goal.createdAtEpochMillis,
                updatedAtEpochMillis = now,
            )
            firestore.collection(FirestoreUserPaths.savingsGoals(safeUid))
                .document(id)
                .set(SavingsGoalDto.fromDomain(normalized))
                .await()
            DomainResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            DomainResult.Error("No se pudo guardar el objetivo de ahorro.")
        }
    }

    override suspend fun addContribution(
        uid: String,
        goalId: String,
        contribution: Money,
    ): DomainResult<Unit> {
        val firestore = clientProvider.firestoreOrNull()
            ?: return DomainResult.Error("Firebase no está configurado.")
        SavingsGoalValidator.validateContribution(contribution)?.let { return DomainResult.Error(it) }

        return try {
            val safeUid = FirestoreUserPaths.requireValidUid(uid)
            val now = System.currentTimeMillis()
            val docRef = firestore.collection(FirestoreUserPaths.savingsGoals(safeUid))
                .document(goalId)

            firestore.runTransaction { tx ->
                val snap = tx.get(docRef)
                val dto = snap.toObject(SavingsGoalDto::class.java)
                    ?: throw IllegalStateException("El objetivo de ahorro no existe.")
                if (dto.currency != contribution.currency.code) {
                    throw IllegalStateException("La moneda de la aportación (${contribution.currency.code}) no coincide con la del objetivo (${dto.currency}).")
                }
                val nextCurrent = Math.addExact(dto.currentMinorUnits, contribution.minorUnits)
                tx.update(
                    docRef,
                    mapOf(
                        "currentMinorUnits" to nextCurrent,
                        "updatedAtEpochMillis" to now,
                    ),
                )
            }.await()

            DomainResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: IllegalStateException) {
            DomainResult.Error(e.message ?: "No se pudo registrar la aportación.")
        } catch (_: Throwable) {
            DomainResult.Error("No se pudo registrar la aportación.")
        }
    }

    override suspend fun deleteSavingsGoal(uid: String, goalId: String): DomainResult<Unit> {
        val firestore = clientProvider.firestoreOrNull()
            ?: return DomainResult.Error("Firebase no está configurado.")
        return try {
            val safeUid = FirestoreUserPaths.requireValidUid(uid)
            firestore.collection(FirestoreUserPaths.savingsGoals(safeUid))
                .document(goalId)
                .delete()
                .await()
            DomainResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            DomainResult.Error("No se pudo eliminar el objetivo de ahorro.")
        }
    }
}
