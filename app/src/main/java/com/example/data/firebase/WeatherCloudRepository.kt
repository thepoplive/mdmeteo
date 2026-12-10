package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.model.FirestoreCity
import com.example.model.FirestoreSettings
import com.example.model.SavedCity
import com.example.model.UserSettings
import com.google.firebase.Firebase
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

class WeatherCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeCities(userId: String): Flow<List<SavedCity>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/weather_cities"
        emitAll(
            db.collection("users").document(uid).collection("weather_cities")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreCity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toDomain() }.sortedBy { it.sortOrder }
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

    suspend fun saveCity(userId: String, city: SavedCity): Result<Unit> {
        val safeId = city.id.ifBlank { SavedCity.buildId(city.latitude, city.longitude) }
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(128)
        var docPath = "users/$userId/weather_cities/$safeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val safeName = city.name.trim().ifBlank { "City" }.take(120)
            val safeCountry = city.country.trim().take(120)
            val safeAdmin = city.admin1.trim().take(120)
            val safeLat = city.latitude.coerceIn(-90.0, 90.0)
            val safeLon = city.longitude.coerceIn(-180.0, 180.0)
            val safeOrder = city.sortOrder.coerceIn(0, 10000).toLong()

            val docRef = db.collection("users").document(uid)
                .collection("weather_cities").document(safeId)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "name" to safeName,
                        "country" to safeCountry,
                        "admin1" to safeAdmin,
                        "latitude" to safeLat,
                        "longitude" to safeLon,
                        "sortOrder" to safeOrder,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to safeName,
                        "country" to safeCountry,
                        "admin1" to safeAdmin,
                        "latitude" to safeLat,
                        "longitude" to safeLon,
                        "sortOrder" to safeOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCity(userId: String, cityId: String): Result<Unit> {
        var docPath = "users/$userId/weather_cities/$cityId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(cityId.isNotBlank()) { "City ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("weather_cities").document(cityId)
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

    fun observeSettings(userId: String): Flow<UserSettings?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/weather_settings/preferences"
        emitAll(
            db.collection("users").document(uid)
                .collection("weather_settings").document("preferences")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            FirestoreSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.toDomain()
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSettings(userId: String, settings: UserSettings): Result<Unit> {
        val docPath = "users/$userId/weather_settings/preferences"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user settings write." }
            val docRef = db.collection("users").document(uid)
                .collection("weather_settings").document("preferences")
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "themeMode" to settings.themeMode.name,
                        "accentColor" to settings.accentColor.name,
                        "tempUnit" to settings.tempUnit.name,
                        "windUnit" to settings.windUnit.name,
                        "pressureUnit" to settings.pressureUnit.name,
                        "animationsEnabled" to settings.animationsEnabled,
                        "language" to settings.language.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "themeMode" to settings.themeMode.name,
                        "accentColor" to settings.accentColor.name,
                        "tempUnit" to settings.tempUnit.name,
                        "windUnit" to settings.windUnit.name,
                        "pressureUnit" to settings.pressureUnit.name,
                        "animationsEnabled" to settings.animationsEnabled,
                        "language" to settings.language.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
