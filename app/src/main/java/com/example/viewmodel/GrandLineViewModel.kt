package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiDungeonMasterService
import com.example.ai.CharacterDeltaResult
import com.example.ai.DmTurnResult
import com.example.ai.OtherCharacterContext
import com.example.data.CharacterGrowth
import com.example.data.CharacterVitals
import com.example.data.CombatRecord
import com.example.data.OpponentPreview
import com.example.data.RpgRepository
import com.example.data.StatusRepository
import com.example.model.AdventureEntry
import com.example.model.Campaign
import com.example.model.CharacterSheet
import com.example.model.HistoryLogEntry
import com.example.model.RelationshipEntry
import com.example.model.WorldNewsReport
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class GrandLineViewModel(
    private val repository: RpgRepository,
    private val aiService: AiDungeonMasterService,
    private val currentUserId: String,
    private val statusRepository: StatusRepository? = null
) : ViewModel() {

    companion object {
        private const val TAG = "GrandLineVM"
        private const val STOP_TIMEOUT_MS = 5000L
    }

    private fun <T> Flow<T>.toSafeUiState(tagLabel: String): StateFlow<DataUiState<T>> =
        map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Stream error [$tagLabel]", root)
                emit(DataUiState.Error(root.message ?: "Erro ao carregar $tagLabel."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = DataUiState.Loading
            )

    val charactersState: StateFlow<DataUiState<List<CharacterSheet>>> =
        repository.observeCharacters(currentUserId).toSafeUiState("personagens")

    private val _selectedCampaignId = MutableStateFlow<String?>(null)
    val selectedCampaignId: StateFlow<String?> = _selectedCampaignId.asStateFlow()

    val campaignsState: StateFlow<DataUiState<List<Campaign>>> =
        repository.observeCampaigns(currentUserId)
            .onEach { list ->
                val current = _selectedCampaignId.value
                if (current == null || list.none { it.id == current }) {
                    _selectedCampaignId.value = list.firstOrNull { it.started }?.id ?: list.firstOrNull()?.id
                }
            }
            .toSafeUiState("campanhas")

    val messagesState: StateFlow<DataUiState<List<AdventureEntry>>> =
        _selectedCampaignId.flatMapLatest { campId ->
            if (campId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeAdventureMessages(currentUserId, campId)
        }.toSafeUiState("mensagens")

    val relationshipsState: StateFlow<DataUiState<List<RelationshipEntry>>> =
        _selectedCampaignId.flatMapLatest { campId ->
            if (campId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeRelationships(currentUserId, campId)
        }.toSafeUiState("relacionamentos")

    val historyState: StateFlow<DataUiState<List<HistoryLogEntry>>> =
        _selectedCampaignId.flatMapLatest { campId ->
            if (campId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeHistory(currentUserId, campId)
        }.toSafeUiState("histórico")

    val newsState: StateFlow<DataUiState<List<WorldNewsReport>>> =
        _selectedCampaignId.flatMapLatest { campId ->
            if (campId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeWorldNews(currentUserId, campId)
        }.toSafeUiState("notícias")

    val combatRecordsState: StateFlow<DataUiState<List<CombatRecord>>> =
        _selectedCampaignId.flatMapLatest { campId ->
            val repo = statusRepository
            if (campId.isNullOrBlank() || repo == null) flowOf(emptyList<CombatRecord>())
            else repo.observeCombatRecords(currentUserId, campId)
        }.toSafeUiState("lutas")

    val vitalsState: StateFlow<DataUiState<Map<String, CharacterVitals>>> =
        _selectedCampaignId.flatMapLatest { campId ->
            val repo = statusRepository
            if (campId.isNullOrBlank() || repo == null) flowOf(emptyMap<String, CharacterVitals>())
            else repo.observeVitals(currentUserId, campId)
        }.toSafeUiState("energia e fome")

    val opponentPreviewState: StateFlow<DataUiState<OpponentPreview?>> =
        _selectedCampaignId.flatMapLatest { campId ->
            val repo = statusRepository
            if (campId.isNullOrBlank() || repo == null) flowOf<OpponentPreview?>(null)
            else repo.observeOpponentPreview(currentUserId, campId)
        }.toSafeUiState("oponente")

    val growthState: StateFlow<DataUiState<Map<String, CharacterGrowth>>> =
        _selectedCampaignId.flatMapLatest { campId ->
            val repo = statusRepository
            if (campId.isNullOrBlank() || repo == null) flowOf(emptyMap<String, CharacterGrowth>())
            else repo.observeGrowth(currentUserId, campId)
        }.toSafeUiState("evolução")

    private val _aiBusy = MutableStateFlow(false)
    val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearError() {
        _errorBanner.value = null
    }

    fun selectCampaign(campaignId: String) {
        _selectedCampaignId.value = campaignId
    }

    fun currentCharacters(): List<CharacterSheet> =
        (charactersState.value as? DataUiState.Success)?.data ?: emptyList()

    fun currentCampaigns(): List<Campaign> =
        (campaignsState.value as? DataUiState.Success)?.data ?: emptyList()

    fun activeCampaign(): Campaign? {
        val id = _selectedCampaignId.value ?: return null
        return currentCampaigns().firstOrNull { it.id == id }
    }

    // --- Character CRUD ---

    fun saveCharacter(sheet: CharacterSheet, onSaved: (String) -> Unit = {}) {
        viewModelScope.launch {
            if (sheet.firstName.isBlank()) {
                _errorBanner.value = "Informe o nome do personagem."
                return@launch
            }
            val result = repository.saveCharacter(sheet)
            result.onSuccess { id ->
                _feedbackMessage.value = "Ficha de ${sheet.fullName} salva com sucesso."
                onSaved(id)
            }.onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Erro ao salvar personagem."
            }
        }
    }

    fun deleteCharacter(characterId: String) {
        viewModelScope.launch {
            repository.deleteCharacter(characterId).onSuccess {
                _feedbackMessage.value = "Personagem removido."
            }.onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Erro ao excluir personagem."
            }
        }
    }

    // --- Campaign Preparation ---

    fun saveCampaignDraft(campaign: Campaign, onSaved: (String) -> Unit = {}) {
        viewModelScope.launch {
            if (campaign.title.isBlank()) {
                _errorBanner.value = "Dê um nome à campanha."
                return@launch
            }
            if (campaign.participantIds.isEmpty()) {
                _errorBanner.value = "Selecione ao menos um personagem para a campanha."
                return@launch
            }
            val fixedCampaign = if (campaign.activeCharacterId.isBlank() || !campaign.participantIds.contains(campaign.activeCharacterId)) {
                campaign.copy(activeCharacterId = campaign.participantIds.first())
            } else {
                campaign
            }
            repository.saveCampaignDraft(fixedCampaign).onSuccess { id ->
                _selectedCampaignId.value = id
                _feedbackMessage.value = "Preparação da campanha salva."
                onSaved(id)
            }.onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Erro ao salvar campanha."
            }
        }
    }

    fun deleteCampaign(campaignId: String) {
        viewModelScope.launch {
            repository.deleteCampaign(campaignId).onSuccess {
                if (_selectedCampaignId.value == campaignId) {
                    _selectedCampaignId.value = null
                }
                _feedbackMessage.value = "Campanha excluída."
            }.onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Erro ao excluir campanha."
            }
        }
    }

    fun setActiveCharacter(campaignId: String, characterId: String) {
        viewModelScope.launch {
            repository.updateCampaignState(
                campaignId,
                mapOf("activeCharacterId" to characterId)
            ).onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Erro ao trocar foco de personagem."
            }
        }
    }

    // --- AI Adventure Start & Turn Execution ---

    fun startAdventure(campaign: Campaign, onStarted: () -> Unit = {}) {
        if (_aiBusy.value) return
        val allChars = currentCharacters()
        val participants = allChars.filter { campaign.participantIds.contains(it.id) }
        if (participants.isEmpty()) {
            _errorBanner.value = "Cadastre e selecione ao menos um personagem antes de iniciar."
            return
        }
        val incomplete = participants.filter { !it.hasMandatorySetupFields }
        if (incomplete.isNotEmpty()) {
            _errorBanner.value = "Preencha nome, ilha de nascimento, raça e organização de: ${incomplete.joinToString { it.fullName }}."
            return
        }
        if (campaign.title.isBlank() || campaign.era.isBlank() || campaign.canonicalTiming.isBlank()) {
            _errorBanner.value = "Defina título, período da história e momento canônico antes de iniciar."
            return
        }

        viewModelScope.launch {
            _aiBusy.value = true
            _errorBanner.value = null
            try {
                // Ensure each character starts at birth/home island if currentLocation is blank
                participants.forEach { char ->
                    if (char.currentLocation.isBlank()) {
                        repository.saveCharacter(char.copy(currentLocation = char.birthIsland))
                    }
                }

                val activeChar = participants.firstOrNull { it.id == campaign.activeCharacterId } ?: participants.first()
                val aiResult = aiService.runDungeonMasterTurn(
                    campaign = campaign,
                    participants = participants,
                    activeCharacter = activeChar,
                    relationships = emptyList(),
                    recentHistory = emptyList(),
                    recentNews = emptyList(),
                    playerInput = "INICIAR AVENTURA",
                    isOpeningTurn = true,
                    isCombatAction = false
                )

                aiResult.onSuccess { dm ->
                    repository.updateCampaignState(
                        campaign.id,
                        mapOf(
                            "started" to true,
                            "activeCharacterId" to activeChar.id
                        )
                    )
                    persistDmTurn(campaign.copy(started = true, activeCharacterId = activeChar.id), participants, dm)
                    _selectedCampaignId.value = campaign.id
                    onStarted()
                }.onFailure { err ->
                    _errorBanner.value = err.localizedMessage ?: "Falha ao iniciar aventura com a IA."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start adventure", e)
                _errorBanner.value = e.localizedMessage ?: "Erro inesperado ao iniciar campanha."
            } finally {
                _aiBusy.value = false
            }
        }
    }

    fun sendPlayerAction(actionText: String, isCombatAction: Boolean = false) {
        val campaign = activeCampaign() ?: run {
            _errorBanner.value = "Selecione uma campanha ativa."
            return
        }
        if (!campaign.started) {
            _errorBanner.value = "Inicie a aventura na tela de Preparação da Campanha primeiro."
            return
        }
        val trimmed = actionText.trim()
        if (trimmed.isBlank() || _aiBusy.value) return

        val participants = currentCharacters().filter { campaign.participantIds.contains(it.id) }
        val activeChar = participants.firstOrNull { it.id == campaign.activeCharacterId } ?: participants.firstOrNull()
        val relationships = (relationshipsState.value as? DataUiState.Success)?.data ?: emptyList()
        val recentHistory = (historyState.value as? DataUiState.Success)?.data ?: emptyList()
        val recentNews = (newsState.value as? DataUiState.Success)?.data ?: emptyList()
        val vitals = (vitalsState.value as? DataUiState.Success)?.data ?: emptyMap()
        val allMessages = (messagesState.value as? DataUiState.Success)?.data ?: emptyList()
        val focusLastScene = allMessages
            .lastOrNull { m ->
                m.role != "player" && m.consequenceBadge != "Ação Tática" &&
                    (m.visibleTo.isEmpty() || (activeChar != null && activeChar.id in m.visibleTo))
            }
            ?.content?.take(1500) ?: ""
        val otherContexts = participants
            .filter { it.id != activeChar?.id }
            .mapNotNull { other ->
                val last = allMessages.lastOrNull { m ->
                    m.role != "player" && m.consequenceBadge != "Ação Tática" &&
                        (m.visibleTo.isEmpty() || other.id in m.visibleTo)
                }
                last?.let { OtherCharacterContext(other.id, it.turnNumber, it.content.take(500)) }
            }

        viewModelScope.launch {
            _aiBusy.value = true
            _errorBanner.value = null
            try {
                repository.appendAdventureMessage(
                    campaignId = campaign.id,
                    role = if (isCombatAction) "combat" else "player",
                    speakerName = activeChar?.fullName ?: "Jogador",
                    content = trimmed,
                    choices = emptyList(),
                    consequenceBadge = if (isCombatAction) "Ação Tática" else "Escolha",
                    turnNumber = campaign.turnCount + 1,
                    visibleTo = listOfNotNull(activeChar?.id)
                )

                val aiResult = aiService.runDungeonMasterTurn(
                    campaign = campaign,
                    participants = participants,
                    activeCharacter = activeChar,
                    relationships = relationships,
                    recentHistory = recentHistory,
                    recentNews = recentNews,
                    playerInput = trimmed,
                    isOpeningTurn = false,
                    isCombatAction = isCombatAction,
                    vitals = vitals,
                    focusLastScene = focusLastScene,
                    otherContexts = otherContexts
                )

                aiResult.onSuccess { dm ->
                    persistDmTurn(campaign, participants, dm)
                }.onFailure { err ->
                    _errorBanner.value = err.localizedMessage ?: "Erro na resposta do Mestre de RPG."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Player action failed", e)
                _errorBanner.value = e.localizedMessage ?: "Falha ao processar ação."
            } finally {
                _aiBusy.value = false
            }
        }
    }

    private suspend fun persistDmTurn(
        campaign: Campaign,
        participants: List<CharacterSheet>,
        dm: DmTurnResult
    ) {
        val nextTurn = campaign.turnCount + 1
        val nextWorldDay = (campaign.worldDay + dm.daysElapsed).coerceAtLeast(1L)

        // 1. Append narration entries (uma história por personagem)
        val focusId = participants.firstOrNull { it.id == campaign.activeCharacterId }?.id
            ?: participants.firstOrNull()?.id
        val scenes = dm.otherScenes
            .filter { s -> s.characterId != focusId && participants.any { it.id == s.characterId } }
            .distinctBy { it.characterId }
        val sceneIds = scenes.map { it.characterId }.toSet()
        val isOpeningTurn = campaign.turnCount == 0L
        // Na abertura, quem não recebeu cena própria vê a cena do personagem em foco (nunca fica em branco)
        val focusVisibleTo = buildList {
            if (focusId != null) add(focusId)
            if (isOpeningTurn) {
                participants.forEach { p -> if (p.id != focusId && p.id !in sceneIds) add(p.id) }
            }
        }
        repository.appendAdventureMessage(
            campaignId = campaign.id,
            role = if (dm.combatState.combatActive) "combat" else "narrator",
            speakerName = dm.speakerName.ifBlank { "Mestre da Grand Line" },
            content = dm.narration,
            choices = dm.choices,
            consequenceBadge = dm.consequenceBadge,
            turnNumber = nextTurn,
            visibleTo = focusVisibleTo
        )
        scenes.forEach { scene ->
            repository.appendAdventureMessage(
                campaignId = campaign.id,
                role = "narrator",
                speakerName = dm.speakerName.ifBlank { "Mestre da Grand Line" },
                content = scene.narration,
                choices = scene.choices.take(8),
                consequenceBadge = "",
                turnNumber = nextTurn,
                visibleTo = listOf(scene.characterId)
            )
        }

        // 2. Apply character updates (location, health, status, bounty posters, inventory, achievements)
        applyCharacterDeltas(participants, dm.characterUpdates, nextWorldDay)

        // 2b. Apply energy and hunger updates
        applyVitalDeltas(campaign.id, dm.characterUpdates)

        // 2b2. Save the estimated stats of a nearby opponent
        applyOpponentPreview(campaign.id, dm)

        // 2c. Register finished combat (win / loss / draw)
        val combatOutcome: String? = if (campaign.combatActive && !dm.combatState.combatActive) {
            normalizeOutcome(dm.combatState.outcome)
        } else {
            null
        }
        if (combatOutcome != null) {
            recordCombatResult(campaign, participants, dm, combatOutcome, nextTurn, nextWorldDay)
        }

        // 2d. Character growth (fights, training, journey)
        applyGrowth(campaign, participants, dm, combatOutcome, nextTurn)

        // 3. Apply relationship updates
        val currentRels = (relationshipsState.value as? DataUiState.Success)?.data ?: emptyList()
        dm.relationshipUpdates.forEach { rel ->
            val existing = currentRels.firstOrNull {
                (it.sourceName.equals(rel.sourceName, ignoreCase = true) && it.targetName.equals(rel.targetName, ignoreCase = true)) ||
                    (it.sourceName.equals(rel.targetName, ignoreCase = true) && it.targetName.equals(rel.sourceName, ignoreCase = true))
            }
            repository.upsertRelationship(
                campaignId = campaign.id,
                existingId = existing?.id,
                sourceName = rel.sourceName,
                targetName = rel.targetName,
                relationType = rel.relationType,
                affinity = rel.affinity,
                summary = rel.summary
            )
        }

        // 4. Append history log
        if (dm.historyTitle.isNotBlank()) {
            repository.appendHistoryLog(
                campaignId = campaign.id,
                turnNumber = nextTurn,
                worldDay = nextWorldDay,
                category = dm.historyCategory,
                title = dm.historyTitle,
                details = dm.historyDetails,
                involvedCharacters = participants.map { it.fullName },
                canonicalEvent = dm.canonicalEventFlag
            )
        }

        // 5. Publish World Economic News if triggered (or automatic bounty update happened)
        val hasBountyChange = dm.characterUpdates.any { it.bountyDelta != 0L }
        val existingNews = (newsState.value as? DataUiState.Success)?.data ?: emptyList()
        if ((dm.worldEconomicNews.shouldPublish || hasBountyChange) && dm.worldEconomicNews.headline.isNotBlank()) {
            val nextEdition = (existingNews.maxOfOrNull { it.editionNumber } ?: 0L) + 1L
            repository.appendWorldNews(
                campaignId = campaign.id,
                editionNumber = nextEdition,
                worldDay = nextWorldDay,
                headline = dm.worldEconomicNews.headline,
                subheadline = dm.worldEconomicNews.subheadline,
                articleBody = dm.worldEconomicNews.articleBody.ifBlank { dm.historyDetails },
                category = dm.worldEconomicNews.category,
                region = dm.worldEconomicNews.region.ifBlank { "Grand Line" },
                bountyUpdatesSummary = dm.worldEconomicNews.bountyUpdatesSummary,
                playerTriggered = dm.worldEconomicNews.playerTriggered || hasBountyChange
            )
        }

        // 6. Update persistent memory ledger and combat/choice state on campaign
        val updatedLedger = buildString {
            if (campaign.memoryLedger.isNotBlank()) {
                append(campaign.memoryLedger)
                append("\n")
            }
            if (dm.newMemoryNote.isNotBlank()) {
                append("[Dia $nextWorldDay | T$nextTurn] ${dm.newMemoryNote}")
            }
        }.takeLast(11500)

        repository.updateCampaignState(
            campaign.id,
            mapOf(
                "turnCount" to nextTurn,
                "worldDay" to nextWorldDay,
                "memoryLedger" to updatedLedger,
                "lastSummary" to dm.historyDetails.take(1000),
                "combatActive" to dm.combatState.combatActive,
                "combatEnemyName" to dm.combatState.enemyName.take(120),
                "combatEnemyTitle" to dm.combatState.enemyTitle.take(120),
                "combatEnemyAffiliation" to dm.combatState.enemyAffiliation.take(120),
                "combatEnemyPowerTier" to dm.combatState.enemyPowerTier.take(80),
                "combatEnemyHealthPercent" to dm.combatState.enemyHealthPercent.coerceIn(0L, 100L),
                "combatEnemyAbilities" to dm.combatState.enemyAbilities.take(500),
                "combatEnvironment" to dm.combatState.environmentFactors.take(500),
                "combatTacticalSummary" to dm.combatState.tacticalSummary.take(1500),
                "combatOptions" to dm.combatState.combatOptions.take(8),
                "activeChoices" to dm.choices.take(8)
            )
        )
    }

    private suspend fun applyCharacterDeltas(
        participants: List<CharacterSheet>,
        updates: List<CharacterDeltaResult>,
        worldDay: Long
    ) {
        updates.forEach { delta ->
            val target = participants.firstOrNull { it.id == delta.characterId } ?: return@forEach
            val anythingChanged = delta.newLocation != null ||
                delta.healthDelta != 0 ||
                delta.status != null ||
                delta.bountyDelta != 0L ||
                delta.newAchievement != null ||
                delta.newInventoryItem != null ||
                delta.skillProgressNote != null
            if (anythingChanged) {
                repository.applyCharacterDelta(
                    character = target,
                    newLocation = delta.newLocation,
                    healthDelta = delta.healthDelta,
                    newStatus = delta.status,
                    bountyDelta = delta.bountyDelta,
                    bountyReason = delta.bountyReason,
                    wantedTitle = delta.wantedTitle,
                    newAchievement = delta.newAchievement,
                    newInventoryItem = delta.newInventoryItem,
                    skillNote = delta.skillProgressNote,
                    worldDay = worldDay
                )
            }
        }
    }

    private suspend fun applyVitalDeltas(
        campaignId: String,
        updates: List<CharacterDeltaResult>
    ) {
        val repo = statusRepository ?: return
        updates.forEach { delta ->
            if (delta.characterId.isNotBlank() && (delta.energyDelta != 0 || delta.hungerDelta != 0)) {
                repo.applyVitalDelta(
                    campaignId = campaignId,
                    characterId = delta.characterId,
                    energyDelta = delta.energyDelta,
                    satietyDelta = delta.hungerDelta
                )
            }
        }
    }

    private fun normalizeOutcome(raw: String): String {
        val value = raw.trim()
        return when {
            value.startsWith("vit", ignoreCase = true) -> "Vitória"
            value.startsWith("der", ignoreCase = true) -> "Derrota"
            else -> "Empate"
        }
    }

    private suspend fun applyGrowth(
        campaign: Campaign,
        participants: List<CharacterSheet>,
        dm: DmTurnResult,
        combatOutcome: String?,
        nextTurn: Long
    ) {
        val repo = statusRepository ?: return
        participants.forEach { character ->
            val ai = dm.characterUpdates.firstOrNull { it.characterId == character.id }
            val strength = ai?.strengthGain ?: 0
            val speed = ai?.speedGain ?: 0
            val endurance = ai?.enduranceGain ?: 0
            val intelligence = ai?.intelligenceGain ?: 0
            var experience = ai?.experienceGain ?: 0
            val notes = mutableListOf<String>()
            ai?.skillProgressNote?.let { notes.add(it) }

            if (combatOutcome != null && character.id == campaign.activeCharacterId) {
                val bonus = when (combatOutcome) {
                    "Vitória" -> 3
                    "Derrota" -> 2
                    else -> 1
                }
                experience += bonus
                notes.add("Luta encerrada ($combatOutcome): +$bonus de experiência de batalha")
            }
            if (nextTurn % 10L == 0L) {
                experience += 1
                notes.add("Jornada: +1 de experiência pelo caminho percorrido")
            }

            if (strength + speed + endurance + intelligence + experience > 0) {
                repo.applyStatGrowth(
                    campaignId = campaign.id,
                    character = character,
                    strengthGain = strength,
                    speedGain = speed,
                    enduranceGain = endurance,
                    intelligenceGain = intelligence,
                    experienceGain = experience,
                    note = notes.joinToString(" • ")
                )
            }
        }
    }

    private suspend fun applyOpponentPreview(
        campaignId: String,
        dm: DmTurnResult
    ) {
        val repo = statusRepository ?: return
        val p = dm.opponentPreview?.takeIf { it.present && it.name.isNotBlank() }
        if (p != null) {
            repo.saveOpponentPreview(
                campaignId,
                OpponentPreview(
                    active = true,
                    name = p.name,
                    title = p.title,
                    affiliation = p.affiliation,
                    powerTier = p.powerTier,
                    strength = p.strength,
                    speed = p.speed,
                    endurance = p.endurance,
                    intelligence = p.intelligence,
                    experience = p.experience,
                    note = p.note
                )
            )
        } else if (!dm.combatState.combatActive) {
            repo.saveOpponentPreview(campaignId, null)
        }
    }

    private suspend fun recordCombatResult(
        campaign: Campaign,
        participants: List<CharacterSheet>,
        dm: DmTurnResult,
        outcome: String,
        turnNumber: Long,
        worldDay: Long
    ) {
        val repo = statusRepository ?: return
        val fighterName = participants.firstOrNull { it.id == campaign.activeCharacterId }?.fullName
            ?: participants.firstOrNull()?.fullName
            ?: "Jogador"
        repo.appendCombatRecord(
            campaignId = campaign.id,
            characterName = fighterName,
            enemyName = dm.combatState.enemyName.ifBlank { campaign.combatEnemyName }.ifBlank { "Oponente Desconhecido" },
            enemyTitle = dm.combatState.enemyTitle.ifBlank { campaign.combatEnemyTitle },
            enemyAffiliation = dm.combatState.enemyAffiliation.ifBlank { campaign.combatEnemyAffiliation },
            enemyPowerTier = dm.combatState.enemyPowerTier.ifBlank { campaign.combatEnemyPowerTier },
            outcome = outcome,
            summary = dm.combatState.tacticalSummary.ifBlank { dm.historyDetails },
            turnNumber = turnNumber,
            worldDay = worldDay
        )
    }

    // --- World Events Engine (Manual / Periodic News Coo Edition) ---

    fun triggerWorldEventsEngine() {
        val campaign = activeCampaign() ?: run {
            _errorBanner.value = "Selecione ou inicie uma campanha para gerar notícias mundiais."
            return
        }
        if (!campaign.started) {
            _errorBanner.value = "Inicie a aventura antes de simular o Jornal Econômico Mundial."
            return
        }
        if (_aiBusy.value) return

        val participants = currentCharacters().filter { campaign.participantIds.contains(it.id) }
        val recentHistory = (historyState.value as? DataUiState.Success)?.data ?: emptyList()
        val recentNews = (newsState.value as? DataUiState.Success)?.data ?: emptyList()

        viewModelScope.launch {
            _aiBusy.value = true
            _errorBanner.value = null
            try {
                val result = aiService.runWorldEventsEngine(
                    campaign = campaign,
                    participants = participants,
                    recentHistory = recentHistory,
                    recentNews = recentNews
                )
                result.onSuccess { worldRes ->
                    val nextDay = (campaign.worldDay + worldRes.daysElapsed).coerceAtLeast(1L)
                    val nextEdition = (recentNews.maxOfOrNull { it.editionNumber } ?: 0L) + 1L

                    applyCharacterDeltas(participants, worldRes.characterBountyUpdates, nextDay)

                    repository.appendWorldNews(
                        campaignId = campaign.id,
                        editionNumber = nextEdition,
                        worldDay = nextDay,
                        headline = worldRes.worldNews.headline,
                        subheadline = worldRes.worldNews.subheadline,
                        articleBody = worldRes.worldNews.articleBody,
                        category = worldRes.worldNews.category,
                        region = worldRes.worldNews.region,
                        bountyUpdatesSummary = worldRes.worldNews.bountyUpdatesSummary,
                        playerTriggered = worldRes.characterBountyUpdates.any { it.bountyDelta != 0L }
                    )

                    repository.appendHistoryLog(
                        campaignId = campaign.id,
                        turnNumber = campaign.turnCount,
                        worldDay = nextDay,
                        category = "Evento Mundial",
                        title = worldRes.historyTitle,
                        details = worldRes.historyDetails,
                        involvedCharacters = participants.map { it.fullName },
                        canonicalEvent = true
                    )

                    val updatedLedger = buildString {
                        if (campaign.memoryLedger.isNotBlank()) {
                            append(campaign.memoryLedger)
                            append("\n")
                        }
                        if (worldRes.memoryNote.isNotBlank()) {
                            append("[Dia $nextDay | News Coo #$nextEdition] ${worldRes.memoryNote}")
                        }
                    }.takeLast(11500)

                    repository.updateCampaignState(
                        campaign.id,
                        mapOf(
                            "worldDay" to nextDay,
                            "memoryLedger" to updatedLedger
                        )
                    )
                    _feedbackMessage.value = "Nova edição do Jornal Econômico Mundial entregue pelo News Coo!"
                }.onFailure { err ->
                    _errorBanner.value = err.localizedMessage ?: "Falha ao gerar edição do Jornal."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorBanner.value = e.localizedMessage ?: "Erro no motor de Eventos Mundiais."
            } finally {
                _aiBusy.value = false
            }
        }
    }

    // --- Manual Relationship Entry ---

    fun saveManualRelationship(
        sourceName: String,
        targetName: String,
        relationType: String,
        affinity: Long,
        summary: String
    ) {
        val campaign = activeCampaign() ?: return
        if (sourceName.isBlank() || targetName.isBlank()) {
            _errorBanner.value = "Informe ambos os nomes do relacionamento."
            return
        }
        viewModelScope.launch {
            repository.upsertRelationship(
                campaignId = campaign.id,
                existingId = null,
                sourceName = sourceName.trim(),
                targetName = targetName.trim(),
                relationType = relationType,
                affinity = affinity,
                summary = summary.trim()
            ).onSuccess {
                _feedbackMessage.value = "Relacionamento registrado."
            }.onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Erro ao salvar relacionamento."
            }
        }
    }

    fun deleteRelationship(relationshipId: String) {
        val campaign = activeCampaign() ?: return
        viewModelScope.launch {
            repository.deleteRelationship(campaign.id, relationshipId)
        }
    }
}
