package com.example.data

import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/** Energia e saciedade (100 = alimentado, 0 = faminto) de um personagem dentro de uma campanha. */
@Keep
@IgnoreExtraProperties
data class CharacterVitals(
    val characterId: String = "",
    val energy: Long = 100L,
    val satiety: Long = 100L
)

/** Registro de uma luta encerrada: Vitória, Derrota ou Empate (fuga / luta incompleta). */
@Keep
@IgnoreExtraProperties
data class CombatRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campaignId: String = "",
    val characterName: String = "",
    val enemyName: String = "",
    val enemyTitle: String = "",
    val enemyAffiliation: String = "",
    val enemyPowerTier: String = "",
    val outcome: String = "Empate",
    val summary: String = "",
    val turnNumber: Long = 0L,
    val worldDay: Long = 1L,
    val createdAt: Timestamp? = null
)

class StatusRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private companion object {
        const val TAG = "StatusRepository"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário precisa estar conectado com o Google.")
    }

    private fun campaignRef(uid: String, campaignId: String) =
        db.collection("users").document(uid).collection("campaigns").document(campaignId)

    fun observeCombatRecords(userId: String, campaignId: String): Flow<List<CombatRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            campaignRef(uid, campaignId).collection("combats")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CombatRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )
    }

    fun observeVitals(userId: String, campaignId: String): Flow<Map<String, CharacterVitals>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            campaignRef(uid, campaignId).collection("vitals")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CharacterVitals::class.java).associateBy { it.characterId }
                }
        )
    }

    suspend fun appendCombatRecord(
        campaignId: String,
        characterName: String,
        enemyName: String,
        enemyTitle: String,
        enemyAffiliation: String,
        enemyPowerTier: String,
        outcome: String,
        summary: String,
        turnNumber: Long,
        worldDay: Long
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val docRef = campaignRef(uid, campaignId).collection("combats").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "campaignId" to campaignId,
                    "characterName" to characterName.take(120),
                    "enemyName" to enemyName.take(120),
                    "enemyTitle" to enemyTitle.take(120),
                    "enemyAffiliation" to enemyAffiliation.take(120),
                    "enemyPowerTier" to enemyPowerTier.take(80),
                    "outcome" to outcome.take(20),
                    "summary" to summary.take(500),
                    "turnNumber" to turnNumber.coerceIn(0L, 100000L),
                    "worldDay" to worldDay.coerceIn(0L, 100000L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao registrar luta", e)
            Result.failure(e)
        }
    }

    suspend fun applyVitalDelta(
        campaignId: String,
        characterId: String,
        energyDelta: Int,
        satietyDelta: Int
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(characterId.isNotBlank())
            val docRef = campaignRef(uid, campaignId).collection("vitals").document(characterId)
            val snap = docRef.get().await()
            val currentEnergy = snap.getLong("energy") ?: 100L
            val currentSatiety = snap.getLong("satiety") ?: 100L
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "campaignId" to campaignId,
                    "characterId" to characterId,
                    "energy" to (currentEnergy + energyDelta).coerceIn(0L, 100L),
                    "satiety" to (currentSatiety + satietyDelta).coerceIn(0L, 100L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao atualizar energia e fome", e)
            Result.failure(e)
        }
    }
}
