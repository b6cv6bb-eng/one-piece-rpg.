package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AdventureEntry
import com.example.model.Campaign
import com.example.model.CharacterSheet
import com.example.model.HistoryLogEntry
import com.example.model.RelationshipEntry
import com.example.model.WorldNewsReport
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RpgRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário precisa estar conectado com o Google.")
    }

    private fun handleStreamError(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }

    // --- Characters ---

    fun observeCharacters(userId: String): Flow<List<CharacterSheet>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado divergente." }
        val path = "users/$uid/characters"
        emitAll(
            db.collection("users").document(uid).collection("characters")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CharacterSheet::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun saveCharacter(character: CharacterSheet): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/characters"
        return try {
            val uid = requireUserId()
            val collectionRef = db.collection("users").document(uid).collection("characters")
            val docRef = if (character.id.isBlank()) {
                collectionRef.document()
            } else {
                collectionRef.document(character.id)
            }
            docPath = docRef.path
            if (character.id.isBlank()) {
                docRef.set(character.toCreateMap(uid)).await()
            } else {
                docRef.update(character.toUpdateMap()).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun applyCharacterDelta(
        character: CharacterSheet,
        newLocation: String?,
        healthDelta: Int,
        newStatus: String?,
        bountyDelta: Long,
        bountyReason: String?,
        wantedTitle: String?,
        newAchievement: String?,
        newInventoryItem: String?,
        skillNote: String?,
        worldDay: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/characters/${character.id}"
        return try {
            val uid = requireUserId()
            require(character.id.isNotBlank()) { "Character ID inválido." }
            val docRef = db.collection("users").document(uid).collection("characters").document(character.id)
            docPath = docRef.path

            val nextHealth = (character.healthPercent + healthDelta).coerceIn(0L, 100L)
            val resolvedStatus = when {
                !newStatus.isNullOrBlank() -> newStatus.take(40)
                nextHealth <= 0L -> "Incapacitado"
                nextHealth < 45L && character.status == "Ativo" -> "Ferido"
                else -> character.status
            }
            val nextBounty = (character.bounty + bountyDelta).coerceIn(0L, 20_000_000_000L)
            val nextHistory = if (bountyDelta != 0L) {
                val entry = "Dia $worldDay: ฿$nextBounty (${bountyReason?.ifBlank { "Ações de alto impacto" } ?: "Atualização da Marinha"})"
                (listOf(entry) + character.bountyHistory).take(40)
            } else {
                character.bountyHistory
            }
            val nextAchievements = if (!newAchievement.isNullOrBlank() && !character.achievements.contains(newAchievement)) {
                (listOf(newAchievement.take(140)) + character.achievements).take(60)
            } else {
                character.achievements
            }
            val nextInventory = if (!newInventoryItem.isNullOrBlank() && !character.inventory.contains(newInventoryItem)) {
                (character.inventory + newInventoryItem.take(100)).take(50)
            } else {
                character.inventory
            }
            val nextSkills = if (!skillNote.isNullOrBlank()) {
                if (character.skillsSummary.isBlank()) skillNote.take(1000)
                else "${character.skillsSummary}\n• ${skillNote}".take(1000)
            } else {
                character.skillsSummary
            }

            val updates = mapOf(
                "currentLocation" to (newLocation?.takeIf { it.isNotBlank() } ?: character.currentLocation).take(120),
                "healthPercent" to nextHealth,
                "status" to resolvedStatus,
                "bounty" to nextBounty,
                "bountyReason" to (bountyReason?.takeIf { it.isNotBlank() } ?: character.bountyReason).take(400),
                "wantedTitle" to (wantedTitle?.takeIf { it.isNotBlank() } ?: character.wantedTitle).take(80),
                "bountyHistory" to nextHistory,
                "achievements" to nextAchievements,
                "inventory" to nextInventory,
                "skillsSummary" to nextSkills,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCharacter(characterId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/characters/$characterId"
        return try {
            val uid = requireUserId()
            require(characterId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("characters").document(characterId)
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

    // --- Campaigns ---

    fun observeCampaigns(userId: String): Flow<List<Campaign>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/campaigns"
        emitAll(
            db.collection("users").document(uid).collection("campaigns")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Campaign::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun saveCampaignDraft(campaign: Campaign): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/campaigns"
        return try {
            val uid = requireUserId()
            val collectionRef = db.collection("users").document(uid).collection("campaigns")
            val docRef = if (campaign.id.isBlank()) collectionRef.document() else collectionRef.document(campaign.id)
            docPath = docRef.path
            if (campaign.id.isBlank()) {
                docRef.set(campaign.toCreateMap(uid)).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to campaign.title.trim().take(100),
                        "era" to campaign.era.trim().take(120),
                        "canonicalTiming" to campaign.canonicalTiming.trim().take(40),
                        "referenceEvent" to campaign.referenceEvent.trim().take(200),
                        "extraScenarioInfo" to campaign.extraScenarioInfo.trim().take(2500),
                        "participantIds" to campaign.participantIds.take(20),
                        "activeCharacterId" to campaign.activeCharacterId.take(128),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCampaignState(
        campaignId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/campaigns/$campaignId"
        return try {
            val uid = requireUserId()
            require(campaignId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("campaigns").document(campaignId)
            docPath = docRef.path
            val payload = updates.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCampaign(campaignId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/campaigns/$campaignId"
        return try {
            val uid = requireUserId()
            require(campaignId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("campaigns").document(campaignId)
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

    // --- Subcollections ---

    fun observeAdventureMessages(userId: String, campaignId: String): Flow<List<AdventureEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/campaigns/$campaignId/messages"
        emitAll(
            db.collection("users").document(uid).collection("campaigns").document(campaignId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdventureEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun appendAdventureMessage(
        campaignId: String,
        role: String,
        speakerName: String,
        content: String,
        choices: List<String>,
        consequenceBadge: String,
        turnNumber: Long,
        visibleTo: List<String> = emptyList()
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/campaigns/$campaignId/messages"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("campaigns").document(campaignId)
                .collection("messages").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "campaignId" to campaignId,
                    "role" to role.take(30),
                    "speakerName" to speakerName.take(100),
                    "content" to content.take(12000),
                    "choices" to choices.take(8),
                    "consequenceBadge" to consequenceBadge.take(300),
                    "turnNumber" to turnNumber.coerceIn(0L, 100000L),
                    "visibleTo" to visibleTo.take(20),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeRelationships(userId: String, campaignId: String): Flow<List<RelationshipEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/campaigns/$campaignId/relationships"
        emitAll(
            db.collection("users").document(uid).collection("campaigns").document(campaignId)
                .collection("relationships")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        RelationshipEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun upsertRelationship(
        campaignId: String,
        existingId: String?,
        sourceName: String,
        targetName: String,
        relationType: String,
        affinity: Long,
        summary: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/campaigns/$campaignId/relationships"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("campaigns").document(campaignId)
                .collection("relationships")
            if (!existingId.isNullOrBlank()) {
                val docRef = col.document(existingId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "relationType" to relationType.take(60),
                        "affinity" to affinity.coerceIn(-100L, 100L),
                        "summary" to summary.take(800),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = col.document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "campaignId" to campaignId,
                        "sourceName" to sourceName.take(100),
                        "targetName" to targetName.take(100),
                        "relationType" to relationType.take(60),
                        "affinity" to affinity.coerceIn(-100L, 100L),
                        "summary" to summary.take(800),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteRelationship(campaignId: String, relationshipId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/campaigns/$campaignId/relationships/$relationshipId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("campaigns").document(campaignId)
                .collection("relationships").document(relationshipId)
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

    fun observeHistory(userId: String, campaignId: String): Flow<List<HistoryLogEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/campaigns/$campaignId/history"
        emitAll(
            db.collection("users").document(uid).collection("campaigns").document(campaignId)
                .collection("history")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        HistoryLogEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun appendHistoryLog(
        campaignId: String,
        turnNumber: Long,
        worldDay: Long,
        category: String,
        title: String,
        details: String,
        involvedCharacters: List<String>,
        canonicalEvent: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/campaigns/$campaignId/history"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("campaigns").document(campaignId)
                .collection("history").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "campaignId" to campaignId,
                    "turnNumber" to turnNumber.coerceIn(0L, 100000L),
                    "worldDay" to worldDay.coerceIn(0L, 100000L),
                    "category" to category.take(60),
                    "title" to title.take(160),
                    "details" to details.take(2500),
                    "involvedCharacters" to involvedCharacters.take(20),
                    "canonicalEvent" to canonicalEvent,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeWorldNews(userId: String, campaignId: String): Flow<List<WorldNewsReport>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/campaigns/$campaignId/news"
        emitAll(
            db.collection("users").document(uid).collection("campaigns").document(campaignId)
                .collection("news")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        WorldNewsReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun appendWorldNews(
        campaignId: String,
        editionNumber: Long,
        worldDay: Long,
        headline: String,
        subheadline: String,
        articleBody: String,
        category: String,
        region: String,
        bountyUpdatesSummary: String,
        playerTriggered: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/campaigns/$campaignId/news"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("campaigns").document(campaignId)
                .collection("news").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "campaignId" to campaignId,
                    "editionNumber" to editionNumber.coerceIn(1L, 100000L),
                    "worldDay" to worldDay.coerceIn(1L, 100000L),
                    "headline" to headline.take(200),
                    "subheadline" to subheadline.take(300),
                    "articleBody" to articleBody.take(5000),
                    "category" to category.take(60),
                    "region" to region.take(100),
                    "bountyUpdatesSummary" to bountyUpdatesSummary.take(1000),
                    "playerTriggered" to playerTriggered,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
