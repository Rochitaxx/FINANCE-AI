package com.financeai.app.data.categories

import com.financeai.app.core.common.DomainResult
import com.financeai.app.core.common.FirestoreUserPaths
import com.financeai.app.data.firebase.FirebaseClientProvider
import com.financeai.app.domain.categories.Category
import com.financeai.app.domain.categories.CategoryRepository
import com.financeai.app.domain.categories.DefaultCategoriesFactory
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
class FirestoreCategoryRepository @Inject constructor(
    private val clientProvider: FirebaseClientProvider,
) : CategoryRepository {

    override fun observeCategories(uid: String): Flow<List<Category>> {
        val firestore = clientProvider.firestoreOrNull() ?: return flowOf(emptyList())
        val safeUid = FirestoreUserPaths.requireValidUid(uid)
        return callbackFlow {
            val registration = firestore.collection(FirestoreUserPaths.categories(safeUid))
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val categories = snapshot?.documents
                        ?.mapNotNull { doc ->
                            doc.toObject(CategoryDto::class.java)?.copy(id = doc.id)?.toDomain()
                        }
                        ?.sortedBy { it.name.lowercase() }
                        ?: emptyList()
                    trySend(categories)
                }
            awaitClose { registration.remove() }
        }
    }

    override suspend fun ensureDefaultCategories(uid: String): DomainResult<Unit> {
        val firestore = clientProvider.firestoreOrNull()
            ?: return DomainResult.Error("Firebase no está configurado.")
        return try {
            val safeUid = FirestoreUserPaths.requireValidUid(uid)
            val col = firestore.collection(FirestoreUserPaths.categories(safeUid))
            val existing = col.limit(1).get().await()
            if (!existing.isEmpty) return DomainResult.Success(Unit)

            val defaults = DefaultCategoriesFactory.createDefaults(safeUid, System.currentTimeMillis())
            val batch = firestore.batch()
            defaults.forEach { category ->
                batch.set(col.document(category.id), CategoryDto.fromDomain(category))
            }
            batch.commit().await()
            DomainResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            DomainResult.Error(
                "No se pudieron inicializar las categorías: ${t.localizedMessage ?: "error de Firestore"}",
            )
        }
    }

    override suspend fun saveCategory(uid: String, category: Category): DomainResult<Unit> {
        val firestore = clientProvider.firestoreOrNull()
            ?: return DomainResult.Error("Firebase no está configurado.")
        return try {
            val safeUid = FirestoreUserPaths.requireValidUid(uid)
            val id = category.id.ifBlank { UUID.randomUUID().toString() }
            val now = System.currentTimeMillis()
            val normalized = category.copy(
                id = id,
                ownerUid = safeUid,
                name = category.name.trim(),
                createdAtEpochMillis = if (category.createdAtEpochMillis == 0L) now else category.createdAtEpochMillis,
            )
            firestore.collection(FirestoreUserPaths.categories(safeUid))
                .document(id)
                .set(CategoryDto.fromDomain(normalized))
                .await()
            DomainResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            DomainResult.Error("No se pudo guardar la categoría.")
        }
    }

    override suspend fun deleteCategory(uid: String, categoryId: String): DomainResult<Unit> {
        val firestore = clientProvider.firestoreOrNull()
            ?: return DomainResult.Error("Firebase no está configurado.")
        return try {
            val safeUid = FirestoreUserPaths.requireValidUid(uid)
            firestore.collection(FirestoreUserPaths.categories(safeUid))
                .document(categoryId)
                .delete()
                .await()
            DomainResult.Success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            DomainResult.Error("No se pudo eliminar la categoría.")
        }
    }
}
