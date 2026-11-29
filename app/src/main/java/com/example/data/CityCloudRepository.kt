package com.example.data

import android.content.Context
import com.example.R
import com.example.game.CityWorldState
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CityCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireMatchingUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("必须先通过 Google 账号登录才能访问云端存档。")
        check(uid == expectedUserId) { "登录账号已变更，拒绝跨账号数据操作。" }
        return uid
    }

    fun observeCities(userId: String): Flow<List<CitySave>> = flow {
        val uid = requireMatchingUserId(userId)
        val path = "users/$uid/cities"
        emitAll(
            db.collection("users").document(uid).collection("cities")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CitySave::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createCity(userId: String, world: CityWorldState): Result<String> {
        var docPath = "users/$userId/cities"
        return try {
            val uid = requireMatchingUserId(userId)
            val colRef = db.collection("users").document(uid).collection("cities")
            val docRef = if (world.cityId.isNotBlank() && ID_REGEX.matches(world.cityId)) {
                colRef.document(world.cityId)
            } else {
                colRef.document()
            }
            docPath = docRef.path
            val payload = CitySave.toCreatePayload(uid, world)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCity(userId: String, world: CityWorldState): Result<Unit> {
        var docPath = "users/$userId/cities/${world.cityId}"
        return try {
            val uid = requireMatchingUserId(userId)
            require(world.cityId.isNotBlank() && ID_REGEX.matches(world.cityId)) {
                "无效的城市存档 ID"
            }
            val docRef = db.collection("users").document(uid)
                .collection("cities").document(world.cityId)
            docPath = docRef.path
            val payload = CitySave.toUpdatePayload(world)
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun renameCity(userId: String, cityId: String, newName: String): Result<Unit> {
        var docPath = "users/$userId/cities/$cityId"
        return try {
            val uid = requireMatchingUserId(userId)
            val trimmed = newName.trim()
            require(trimmed.length in 1..40) { "城市名称需为 1 至 40 个字符" }
            require(cityId.isNotBlank() && ID_REGEX.matches(cityId)) { "无效的城市 ID" }
            val docRef = db.collection("users").document(uid)
                .collection("cities").document(cityId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "cityName" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCity(userId: String, cityId: String): Result<Unit> {
        var docPath = "users/$userId/cities/$cityId"
        return try {
            val uid = requireMatchingUserId(userId)
            require(cityId.isNotBlank() && ID_REGEX.matches(cityId)) { "无效的城市 ID" }
            val docRef = db.collection("users").document(uid)
                .collection("cities").document(cityId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private companion object {
        val ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
    }
}
