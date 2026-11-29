package com.example.data

import android.util.Log
import androidx.annotation.Keep
import com.example.model.CharacterSheet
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
import com.google.firebase.firestore.SetOptions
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

/** Pontos de atributo ganhos (acumulados) por um personagem ao longo da campanha. */
@Keep
@IgnoreExtraProperties
data class CharacterGrowth(
    val characterId: String = "",
    val strength: Long = 0L,
    val speed: Long = 0L,
    val endurance: Long = 0L,
    val intelligence: Long = 0L,
    val experience: Long = 0L,
    val lastNote: String = ""
)

/** Estatísticas estimadas pela IA (1 a 100, 100 = Luffy Gear 5, 10 = Alvida) de um oponente por perto. */
@Keep
@IgnoreExtraProperties
data class OpponentPreview(
    val active: Boolean = false,
    val name: String = "",
    val title: String = "",
    val affiliation: String = "",
    val powerTier: String = "",
    val strength: Long = 10L,
    val speed: Long = 10L,
    val endurance: Long = 10L,
    val intelligence: Long = 10L,
    val experience: Long = 10L,
    val note: String = ""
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

    fun observeGrowth(userId: String, campaignId: String): Flow<Map<String, CharacterGrowth>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            campaignRef(uid, campaignId).collection("growth")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CharacterGrowth::class.java).associateBy { it.characterId }
                }
        )
    }

    suspend fun applyStatGrowth(
        campaignId: String,
        character: CharacterSheet,
        strengthGain: Int,
        speedGain: Int,
        enduranceGain: Int,
        intelligenceGain: Int,
        experienceGain: Int,
        note: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(character.id.isNotBlank())
            val newStrength = (character.strength + strengthGain).coerceIn(1L, 100L)
            val newSpeed = (character.speed + speedGain).coerceIn(1L, 100L)
            val newEndurance = (character.endurance + enduranceGain).coerceIn(1L, 100L)
            val newIntelligence = (character.intelligence + intelligenceGain).coerceIn(1L, 100L)
            val newExperience = (character.battleExperience + experienceGain).coerceIn(1L, 100L)

            val gainStrength = (newStrength - character.strength).coerceAtLeast(0L)
            val gainSpeed = (newSpeed - character.speed).coerceAtLeast(0L)
            val gainEndurance = (newEndurance - character.endurance).coerceAtLeast(0L)
            val gainIntelligence = (newIntelligence - character.intelligence).coerceAtLeast(0L)
            val gainExperience = (newExperience - character.battleExperience).coerceAtLeast(0L)
            val totalGain = gainStrength + gainSpeed + gainEndurance + gainIntelligence + gainExperience

            if (totalGain > 0L) {
                db.collection("users").document(uid).collection("characters").document(character.id)
                    .update(
                        mapOf(
                            "strength" to newStrength,
                            "speed" to newSpeed,
                            "endurance" to newEndurance,
                            "intelligence" to newIntelligence,
                            "battleExperience" to newExperience,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()

                campaignRef(uid, campaignId).collection("growth").document(character.id)
                    .set(
                        mapOf(
                            "userId" to uid,
                            "campaignId" to campaignId,
                            "characterId" to character.id,
                            "strength" to FieldValue.increment(gainStrength),
                            "speed" to FieldValue.increment(gainSpeed),
                            "endurance" to FieldValue.increment(gainEndurance),
                            "intelligence" to FieldValue.increment(gainIntelligence),
                            "experience" to FieldValue.increment(gainExperience),
                            "lastNote" to note.take(300),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao aplicar evolução de atributos", e)
            Result.failure(e)
        }
    }

    fun observeOpponentPreview(userId: String, campaignId: String): Flow<OpponentPreview?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            campaignRef(uid, campaignId).collection("threat").document("current")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(OpponentPreview::class.java) else null
                }
        )
    }

    suspend fun saveOpponentPreview(campaignId: String, preview: OpponentPreview?): Result<Unit> {
        return try {
            val uid = requireUserId()
            val docRef = campaignRef(uid, campaignId).collection("threat").document("current")
            if (preview == null) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "campaignId" to campaignId,
                        "active" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "campaignId" to campaignId,
                        "active" to true,
                        "name" to preview.name.take(120),
                        "title" to preview.title.take(120),
                        "affiliation" to preview.affiliation.take(120),
                        "powerTier" to preview.powerTier.take(80),
                        "strength" to preview.strength.coerceIn(1L, 100L),
                        "speed" to preview.speed.coerceIn(1L, 100L),
                        "endurance" to preview.endurance.coerceIn(1L, 100L),
                        "intelligence" to preview.intelligence.coerceIn(1L, 100L),
                        "experience" to preview.experience.coerceIn(1L, 100L),
                        "note" to preview.note.take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao salvar oponente à vista", e)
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
