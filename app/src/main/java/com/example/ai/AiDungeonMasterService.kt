package com.example.ai

import android.util.Log
import com.example.data.CharacterVitals
import com.example.model.Campaign
import com.example.model.CharacterSheet
import com.example.model.HistoryLogEntry
import com.example.model.RelationshipEntry
import com.example.model.WorldNewsReport
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

data class CharacterDeltaResult(
    val characterId: String,
    val newLocation: String?,
    val healthDelta: Int,
    val status: String?,
    val bountyDelta: Long,
    val bountyReason: String?,
    val wantedTitle: String?,
    val newAchievement: String?,
    val newInventoryItem: String?,
    val skillProgressNote: String?,
    val energyDelta: Int = 0,
    val hungerDelta: Int = 0,
    val strengthGain: Int = 0,
    val speedGain: Int = 0,
    val enduranceGain: Int = 0,
    val intelligenceGain: Int = 0,
    val experienceGain: Int = 0
)

data class RelationshipDeltaResult(
    val sourceName: String,
    val targetName: String,
    val relationType: String,
    val affinity: Long,
    val summary: String
)

data class CombatUpdateResult(
    val combatActive: Boolean,
    val enemyName: String,
    val enemyTitle: String,
    val enemyAffiliation: String,
    val enemyPowerTier: String,
    val enemyHealthPercent: Long,
    val enemyAbilities: String,
    val environmentFactors: String,
    val tacticalSummary: String,
    val combatOptions: List<String>,
    val outcome: String = ""
)

/** Última cena (e turno) de um OUTRO personagem da campanha, para o mundo ficar coerente. */
data class OtherCharacterContext(
    val characterId: String,
    val lastTurn: Long,
    val lastScene: String
)

data class CharacterSceneResult(
    val characterId: String,
    val narration: String,
    val choices: List<String>
)

data class OpponentPreviewResult(
    val present: Boolean,
    val name: String,
    val title: String,
    val affiliation: String,
    val powerTier: String,
    val strength: Long,
    val speed: Long,
    val endurance: Long,
    val intelligence: Long,
    val experience: Long,
    val note: String
)

data class NewsReportResult(
    val shouldPublish: Boolean,
    val headline: String,
    val subheadline: String,
    val articleBody: String,
    val category: String,
    val region: String,
    val bountyUpdatesSummary: String,
    val playerTriggered: Boolean
)

data class DmTurnResult(
    val narration: String,
    val speakerName: String,
    val choices: List<String>,
    val consequenceBadge: String,
    val historyCategory: String,
    val historyTitle: String,
    val historyDetails: String,
    val canonicalEventFlag: Boolean,
    val daysElapsed: Int,
    val newMemoryNote: String,
    val characterUpdates: List<CharacterDeltaResult>,
    val relationshipUpdates: List<RelationshipDeltaResult>,
    val combatState: CombatUpdateResult,
    val worldEconomicNews: NewsReportResult,
    val opponentPreview: OpponentPreviewResult? = null,
    val otherScenes: List<CharacterSceneResult> = emptyList()
)

data class WorldEngineResult(
    val worldNews: NewsReportResult,
    val historyTitle: String,
    val historyDetails: String,
    val daysElapsed: Int,
    val memoryNote: String,
    val characterBountyUpdates: List<CharacterDeltaResult>
)

class AiDungeonMasterService {

    companion object {
        private const val TAG = "AiDungeonMaster"
        private const val MODEL_NAME = "gemini-3.5-flash-lite"
        private const val TIMEOUT_MS = 120_000L
    }

    private val dmSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "narration" to Schema.string(description = "Narração imersiva em português do Brasil, com 2 a 3 parágrafos curtos, diálogos de NPCs e consequências reais."),
                "speakerName" to Schema.string(description = "Nome do narrador ou NPC principal da cena, ex: Mestre da Grand Line."),
                "choices" to Schema.array(
                    items = Schema.string(),
                    description = "4 escolhas distintas e consequentes para o jogador."
                ),
                "consequenceBadge" to Schema.string(description = "Resumo curto de impacto imediato (ex: '+฿ 5.000.000 de Recompensa' ou 'Aliança firmada')."),
                "historyCategory" to Schema.enumeration(
                    values = listOf("Escolha", "Combate", "Viagem", "Relacionamento", "Recompensa", "Evento Mundial"),
                    description = "Categoria do registro histórico."
                ),
                "historyTitle" to Schema.string(description = "Título curto para o Diário de Bordo."),
                "historyDetails" to Schema.string(description = "Resumo factual para a memória persistente e histórico."),
                "canonicalEventFlag" to Schema.boolean(description = "true se envolver evento canônico da era; false se evento original."),
                "daysElapsed" to Schema.integer(description = "Quantos dias se passaram no mundo (0 a 14)."),
                "newMemoryNote" to Schema.string(description = "Nota concisa de memória permanente (promessas, dívidas, ferimentos, segredos)."),
                "characterUpdates" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "characterId" to Schema.string(description = "ID exato do personagem."),
                            "newLocation" to Schema.string(description = "Nova ilha/localização se viajou, ou string vazia se permaneceu."),
                            "healthDelta" to Schema.integer(description = "Variação de HP (-100 a +50)."),
                            "status" to Schema.string(description = "Ativo, Ferido, Incapacitado, Capturado ou Morto."),
                            "bountyDelta" to Schema.integer(description = "Aumento ou redução de recompensa em Berries (0 se sem alteração). Atualize automaticamente ao cometer crimes graves ou derrotar alvos notórios."),
                            "bountyReason" to Schema.string(description = "Motivo oficial da Marinha para alteração da recompensa."),
                            "wantedTitle" to Schema.string(description = "Alcunha no cartaz de procurado se ganhou nova fama, senão vazio."),
                            "newAchievement" to Schema.string(description = "Conquista relevante obtida nesta cena, ou vazio."),
                            "newInventoryItem" to Schema.string(description = "Item ganho ou saqueado, ou vazio."),
                            "skillProgressNote" to Schema.string(description = "Evolução gradual e justificada de habilidade ou treinamento, ou vazio."),
                            "energyDelta" to Schema.integer(description = "Variação de energia (-60 a +60). Esforço, combate e viagem gastam; descanso e sono recuperam. 0 se sem alteração."),
                            "hungerDelta" to Schema.integer(description = "Variação de saciedade (-40 a +60). Tempo sem comer reduz (cerca de -10 por dia); comer aumenta. 0 se sem alteração."),
                            "strengthGain" to Schema.integer(description = "Ganho de Força Física (0 a 2). Quase sempre 0; só com treino real, luta difícil ou descoberta."),
                            "speedGain" to Schema.integer(description = "Ganho de Velocidade (0 a 2). Quase sempre 0."),
                            "enduranceGain" to Schema.integer(description = "Ganho de Resistência (0 a 2). Quase sempre 0."),
                            "intelligenceGain" to Schema.integer(description = "Ganho de Inteligência (0 a 2). Quase sempre 0."),
                            "experienceGain" to Schema.integer(description = "Ganho extra de Experiência de Batalha (0 a 2). Quase sempre 0; o app já soma experiência ao fim das lutas.")
                        ),
                        optionalProperties = listOf(
                            "newLocation", "bountyReason", "wantedTitle",
                            "newAchievement", "newInventoryItem", "skillProgressNote",
                            "energyDelta", "hungerDelta",
                            "strengthGain", "speedGain", "enduranceGain", "intelligenceGain", "experienceGain"
                        )
                    ),
                    description = "Atualizações aplicáveis aos personagens participantes."
                ),
                "relationshipUpdates" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "sourceName" to Schema.string(),
                            "targetName" to Schema.string(),
                            "relationType" to Schema.enumeration(
                                values = listOf("Amizade", "Rivalidade", "Aliança", "Inimizade", "Tripulação", "Traição")
                            ),
                            "affinity" to Schema.integer(description = "Afinidade de -100 a 100."),
                            "summary" to Schema.string()
                        )
                    ),
                    description = "Novos vínculos ou mudanças de relacionamento entre personagens criados e NPCs."
                ),
                "combatState" to Schema.obj(
                    properties = mapOf(
                        "combatActive" to Schema.boolean(),
                        "enemyName" to Schema.string(),
                        "enemyTitle" to Schema.string(),
                        "enemyAffiliation" to Schema.string(),
                        "enemyPowerTier" to Schema.string(),
                        "enemyHealthPercent" to Schema.integer(),
                        "enemyAbilities" to Schema.string(),
                        "environmentFactors" to Schema.string(),
                        "tacticalSummary" to Schema.string(),
                        "combatOptions" to Schema.array(items = Schema.string()),
                        "combatOutcome" to Schema.string(description = "Preencha SOMENTE no turno em que o combate TERMINA: 'Vitória', 'Derrota' ou 'Empate' (fuga ou luta interrompida). Nos outros turnos deixe vazio.")
                    ),
                    optionalProperties = listOf("combatOutcome")
                ),
                "worldEconomicNews" to Schema.obj(
                    properties = mapOf(
                        "shouldPublish" to Schema.boolean(description = "true sempre que houver crimes notórios, derrotas de alvos, mudanças de recompensa ou avanço periódico do mundo."),
                        "headline" to Schema.string(),
                        "subheadline" to Schema.string(),
                        "articleBody" to Schema.string(),
                        "category" to Schema.enumeration(
                            values = listOf("Pirataria", "Marinha", "Governo Mundial", "Yonkou", "Recompensa", "Ilhas")
                        ),
                        "region" to Schema.string(),
                        "bountyUpdatesSummary" to Schema.string(),
                        "playerTriggered" to Schema.boolean()
                    )
                ),
                "opponentPreview" to Schema.obj(
                    properties = mapOf(
                        "present" to Schema.boolean(description = "true quando um oponente de destaque está por perto, foi avistado, está prestes a ser enfrentado ou em combate com o grupo."),
                        "name" to Schema.string(description = "Nome do oponente."),
                        "title" to Schema.string(description = "Alcunha ou cargo do oponente."),
                        "affiliation" to Schema.string(description = "Organização, tripulação ou bando do oponente."),
                        "powerTier" to Schema.string(description = "Nível de poder (ex: Novato, Capitão, Comandante, Almirante)."),
                        "strength" to Schema.integer(description = "Força estimada de 1 a 100, pelo anime/mangá (100 = Luffy Gear 5, 10 = Alvida)."),
                        "speed" to Schema.integer(description = "Velocidade estimada de 1 a 100 (100 = Luffy Gear 5, 10 = Alvida)."),
                        "endurance" to Schema.integer(description = "Resistência estimada de 1 a 100 (100 = Luffy Gear 5, 10 = Alvida)."),
                        "intelligence" to Schema.integer(description = "Inteligência estimada de 1 a 100 (100 = Luffy Gear 5, 10 = Alvida)."),
                        "experience" to Schema.integer(description = "Experiência de batalha estimada de 1 a 100 (100 = Luffy Gear 5, 10 = Alvida)."),
                        "note" to Schema.string(description = "Uma frase curta justificando a estimativa com base no que o anime/mangá mostra.")
                    )
                ),
                "otherScenes" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "characterId" to Schema.string(description = "ID exato (da ficha) do OUTRO personagem que recebe esta cena."),
                            "narration" to Schema.string(description = "Cena deste personagem, do ponto de vista dele, em português do Brasil (1 a 2 parágrafos curtos)."),
                            "choices" to Schema.array(
                                items = Schema.string(),
                                description = "4 escolhas PRÓPRIAS deste personagem, diferentes das do personagem em foco."
                            )
                        )
                    ),
                    description = "Cenas dos OUTROS participantes (que não estão em foco). Obrigatório na abertura; depois só os afetados."
                )
            ),
            optionalProperties = listOf("worldEconomicNews", "opponentPreview", "otherScenes")
        )
    }

    private val worldEngineSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "headline" to Schema.string(),
                "subheadline" to Schema.string(),
                "articleBody" to Schema.string(),
                "category" to Schema.enumeration(
                    values = listOf("Pirataria", "Marinha", "Governo Mundial", "Yonkou", "Recompensa", "Ilhas")
                ),
                "region" to Schema.string(),
                "bountyUpdatesSummary" to Schema.string(),
                "historyTitle" to Schema.string(),
                "historyDetails" to Schema.string(),
                "daysElapsed" to Schema.integer(),
                "memoryNote" to Schema.string(),
                "characterBountyUpdates" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "characterId" to Schema.string(),
                            "bountyDelta" to Schema.integer(),
                            "bountyReason" to Schema.string(),
                            "wantedTitle" to Schema.string()
                        )
                    )
                )
            )
        )
    }

    private val dmModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = dmSchema
                temperature = 0.85f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content {
                text(SYSTEM_PROMPT)
            }
        )
    }

    private val worldEngineModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = worldEngineSchema
                temperature = 0.8f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content {
                text(WORLD_ENGINE_SYSTEM_PROMPT)
            }
        )
    }

    suspend fun runDungeonMasterTurn(
        campaign: Campaign,
        participants: List<CharacterSheet>,
        activeCharacter: CharacterSheet?,
        relationships: List<RelationshipEntry>,
        recentHistory: List<HistoryLogEntry>,
        recentNews: List<WorldNewsReport>,
        playerInput: String,
        isOpeningTurn: Boolean,
        isCombatAction: Boolean,
        vitals: Map<String, CharacterVitals> = emptyMap(),
        focusLastScene: String = "",
        otherContexts: List<OtherCharacterContext> = emptyList()
    ): Result<DmTurnResult> {
        return try {
            val prompt = buildTurnPrompt(
                campaign = campaign,
                participants = participants,
                activeCharacter = activeCharacter,
                relationships = relationships,
                recentHistory = recentHistory,
                recentNews = recentNews,
                playerInput = playerInput,
                isOpeningTurn = isOpeningTurn,
                isCombatAction = isCombatAction,
                vitals = vitals,
                focusLastScene = focusLastScene,
                otherContexts = otherContexts
            )
            val response = withTimeout(TIMEOUT_MS) {
                dmModel.generateContent(prompt)
            }
            val raw = response.text ?: throw IllegalStateException("A IA retornou uma resposta vazia.")
            Result.success(parseDmTurnResult(raw))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI DM turn timed out", e)
            Result.failure(Exception("O Mestre da Grand Line demorou mais de 2 minutos para responder. Tente novamente."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI DM turn failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Falha na comunicação com o Mestre de RPG."))
        }
    }

    suspend fun runWorldEventsEngine(
        campaign: Campaign,
        participants: List<CharacterSheet>,
        recentHistory: List<HistoryLogEntry>,
        recentNews: List<WorldNewsReport>
    ): Result<WorldEngineResult> {
        return try {
            val prompt = buildWorldEnginePrompt(campaign, participants, recentHistory, recentNews)
            val response = withTimeout(TIMEOUT_MS) {
                worldEngineModel.generateContent(prompt)
            }
            val raw = response.text ?: throw IllegalStateException("O Jornal Econômico retornou vazio.")
            Result.success(parseWorldEngineResult(raw))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "World engine timed out", e)
            Result.failure(Exception("O News Coo demorou demais para entregar a edição. Tente novamente."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "World engine failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Falha no motor de Eventos Mundiais."))
        }
    }

    private fun buildTurnPrompt(
        campaign: Campaign,
        participants: List<CharacterSheet>,
        activeCharacter: CharacterSheet?,
        relationships: List<RelationshipEntry>,
        recentHistory: List<HistoryLogEntry>,
        recentNews: List<WorldNewsReport>,
        playerInput: String,
        isOpeningTurn: Boolean,
        isCombatAction: Boolean,
        vitals: Map<String, CharacterVitals> = emptyMap(),
        focusLastScene: String = "",
        otherContexts: List<OtherCharacterContext> = emptyList()
    ): String = buildString {
        appendLine("=== CONTEXTO DA CAMPANHA ===")
        appendLine("Título: ${campaign.title}")
        appendLine("Período Canônico: ${campaign.era}")
        appendLine("Momento em relação ao cânone: ${campaign.canonicalTiming} de '${campaign.referenceEvent.ifBlank { "eventos principais da era" }}'")
        appendLine("Dia Mundial: ${campaign.worldDay} | Turno: ${campaign.turnCount + 1}")
        if (campaign.extraScenarioInfo.isNotBlank()) {
            appendLine("Notas extras do cenário: ${campaign.extraScenarioInfo}")
        }
        appendLine()

        appendLine("=== PERSONAGENS PARTICIPANTES (FICHAS COMPLETAS) ===")
        participants.forEach { c ->
            val focusMarker = if (c.id == activeCharacter?.id) " [PERSONAGEM EM FOCO NESTE TURNO]" else ""
            appendLine("- ID=${c.id} | Nome=${c.fullName}$focusMarker")
            appendLine("  Raça=${c.race} | Org=${c.organization} | Tripulação=${c.crewName.ifBlank { "Nenhuma" }}")
            appendLine("  Nasceu=${c.birthIsland} | Cresceu=${c.homeIsland} | LOCALIZAÇÃO ATUAL=${c.currentLocation}")
            appendLine("  Idade=${c.age} | Gênero=${c.gender} | Status=${c.status} | HP=${c.healthPercent}%")
            appendLine("  Recompensa=฿${c.bounty} | Alcunha=${c.wantedTitle} | Nível=${c.powerTier}")
            appendLine("  Akuma no Mi=${c.devilFruit} | Haki=${c.hakiTypes} | Estilo=${c.fightingStyle}")
            appendLine("  Armas=${c.weaponsAndGear}")
            appendLine("  Atributos: Força=${c.strength}, Vel=${c.speed}, Resist=${c.endurance}, Int=${c.intelligence}, Exp=${c.battleExperience}")
            appendLine("  Personalidade=${c.personality} | Sonhos=${c.dreamsAndGoals}")
            appendLine("  Habilidades=${c.skillsSummary}")
            val v = vitals[c.id]
            appendLine("  Energia=${v?.energy ?: 100}% | Saciedade (100=alimentado, 0=faminto)=${v?.satiety ?: 100}%")
            if (c.inventory.isNotEmpty()) appendLine("  Inventário=${c.inventory.joinToString(", ")}")
            if (c.achievements.isNotEmpty()) appendLine("  Conquistas=${c.achievements.take(5).joinToString("; ")}")
        }
        appendLine()

        if (relationships.isNotEmpty()) {
            appendLine("=== RELACIONAMENTOS ATUAIS ===")
            relationships.take(15).forEach { r ->
                appendLine("- ${r.sourceName} <-> ${r.targetName}: ${r.relationType} (Afinidade ${r.affinity}) — ${r.summary}")
            }
            appendLine()
        }

        if (campaign.memoryLedger.isNotBlank()) {
            appendLine("=== MEMÓRIA PERSISTENTE DO MESTRE ===")
            appendLine(campaign.memoryLedger)
            appendLine()
        }

        if (recentHistory.isNotEmpty()) {
            appendLine("=== ÚLTIMOS MARCOS HISTÓRICOS ===")
            recentHistory.take(8).forEach { h ->
                appendLine("- [Dia ${h.worldDay} | ${h.category}] ${h.title}: ${h.details}")
            }
            appendLine()
        }

        if (recentNews.isNotEmpty()) {
            appendLine("=== ÚLTIMA MANCHETE DO JORNAL ECONÔMICO MUNDIAL ===")
            val lastNews = recentNews.first()
            appendLine("- Edição #${lastNews.editionNumber}: ${lastNews.headline} (${lastNews.region})")
            appendLine()
        }

        if (campaign.combatActive) {
            appendLine("=== COMBATE ATIVO EM ANDAMENTO ===")
            appendLine("Inimigo: ${campaign.combatEnemyName} (${campaign.combatEnemyTitle}) — ${campaign.combatEnemyAffiliation}")
            appendLine("Nível do Inimigo: ${campaign.combatEnemyPowerTier} | HP Inimigo: ${campaign.combatEnemyHealthPercent}%")
            appendLine("Habilidades do Inimigo: ${campaign.combatEnemyAbilities}")
            appendLine("Ambiente: ${campaign.combatEnvironment}")
            appendLine("Resumo Tático: ${campaign.combatTacticalSummary}")
            appendLine()
        }

        val focusChar = activeCharacter
        val otherChars = participants.filter { it.id != focusChar?.id }
        if (focusChar != null && otherChars.isNotEmpty() && !isOpeningTurn) {
            appendLine("=== MUNDO COMPARTILHADO: RELAÇÃO ENTRE OS PERSONAGENS ===")
            appendLine("Todos vivem no MESMO mundo de One Piece e no mesmo calendário. Os outros continuam vivendo enquanto o personagem em foco age.")
            otherChars.forEach { other ->
                val relation = WorldLinks.relation(focusChar.currentLocation, other.currentLocation)
                val anyAtSea = WorldLinks.isAtSea(focusChar.currentLocation) || WorldLinks.isAtSea(other.currentLocation)
                val chance = WorldLinks.encounterChance(relation, anyAtSea)
                val verdict = when {
                    relation == WorldRelation.TOGETHER ->
                        "JUNTOS: eles se veem e interagem; inclua ${other.firstName} em otherScenes"
                    isCombatAction ->
                        "durante o combate ninguém novo chega (sem sorteio de encontro)"
                    chance == 0 ->
                        "sem encontro físico possível agora (regiões distantes); rumores, notícias e cartazes de procurado ainda podem conectá-los"
                    else -> {
                        val roll = Random.nextInt(1, 101)
                        if (roll <= chance) {
                            "ENCONTRO PERMITIDO NESTE TURNO (sorteio $roll, chance $chance%): se for plausível, faça os caminhos se cruzarem, mova os envolvidos para o mesmo lugar com newLocation e inclua ${other.firstName} em otherScenes"
                        } else {
                            "SEM ENCONTRO neste turno (sorteio $roll, chance $chance%): não os reúna agora, mas o mundo pode conectá-los por rumores e sinais"
                        }
                    }
                }
                appendLine("- ${other.fullName} (ID=${other.id}) em '${other.currentLocation}', ${WorldLinks.describe(relation)}. $verdict.")
                otherContexts.firstOrNull { it.characterId == other.id }?.let { ctx ->
                    appendLine("  Última cena dele(a) (T${ctx.lastTurn}): ${ctx.lastScene}")
                }
            }
            appendLine()
        }

        if (focusLastScene.isNotBlank()) {
            appendLine("=== ÚLTIMA CENA DO PERSONAGEM EM FOCO (dê continuidade a ela) ===")
            appendLine(focusLastScene)
            appendLine()
        }

        appendLine("=== INSTRUÇÃO DO TURNO ===")
        when {
            isOpeningTurn -> {
                appendLine("INÍCIO DA AVENTURA: Crie a cena inicial detalhada para os personagens participantes em suas respectivas ilhas de nascimento/localização inicial, respeitando o período escolhido e o cânone de One Piece. Se estiverem em mares ou ilhas diferentes, narre brevemente a situação inicial de cada um sem teleportá-los juntos; estabeleça ganchos narrativos naturais e apresente opções claras de ação para o personagem em foco (${activeCharacter?.fullName ?: "grupo"}). Cada personagem tem a sua própria cena: em narration e choices escreva SOMENTE a cena do personagem em foco e, em otherScenes, escreva uma cena própria e escolhas próprias para CADA um dos outros participantes (use o ID exato da ficha).")
            }
            isCombatAction -> {
                appendLine(rollDiceInstruction())
                appendLine("AÇÃO DE COMBATE DE ${activeCharacter?.fullName ?: "JOGADOR"}: \"$playerInput\"")
                appendLine("Resolva taticamente este turno de combate considerando força, velocidade, resistência, inteligência, experiência, Haki, Akuma no Mi, armas, ferimentos atuais e ambiente. Um personagem fraco NÃO derrota um oponente muito mais forte sem estratégia plausível ou vantagem real. Atualize combatState (reduzindo HP do inimigo ou encerrando combate se derrotado/fuga) e healthDelta dos personagens.")
            }
            else -> {
                appendLine(rollDiceInstruction())
                appendLine("AÇÃO DO JOGADOR (${activeCharacter?.fullName ?: "Grupo"}): \"$playerInput\"")
                appendLine("Desenvolva as consequências reais e permanentes desta escolha no mundo de One Piece. Se o personagem cometeu crime notório, enfrentou a Marinha ou derrotou um alvo relevante, atualize a recompensa (bountyDelta) e publique notícia no Jornal Econômico Mundial (shouldPublish=true).")
            }
        }
    }

    private fun rollDiceInstruction(): String {
        val roll = (1..20).random()
        val outcome = when {
            roll == 1 -> "FALHA CRÍTICA (desastre com consequência grave)"
            roll <= 6 -> "FALHA (a ação não funciona e há custo real)"
            roll <= 11 -> "SUCESSO PARCIAL (consegue, mas paga um preço)"
            roll <= 19 -> "SUCESSO"
            else -> "SUCESSO CRÍTICO"
        }
        return "RESULTADO DO DADO (d20): $roll = $outcome. Você é OBRIGADO a narrar conforme esse resultado, sem suavizar. Ajuste pela dificuldade da ação e pelas fichas: ação impossível falha mesmo com dado alto."
    }

    private fun buildWorldEnginePrompt(
        campaign: Campaign,
        participants: List<CharacterSheet>,
        recentHistory: List<HistoryLogEntry>,
        recentNews: List<WorldNewsReport>
    ): String = buildString {
        appendLine("Campanha: ${campaign.title} | Era: ${campaign.era} (${campaign.canonicalTiming} de ${campaign.referenceEvent})")
        appendLine("Dia Mundial Atual: ${campaign.worldDay}")
        appendLine("Memória da Campanha: ${campaign.memoryLedger.take(4000)}")
        appendLine("Personagens:")
        participants.forEach { c ->
            appendLine("- ID=${c.id} | ${c.fullName} (${c.organization}, ${c.currentLocation}, Recompensa atual ฿${c.bounty}, Nível ${c.powerTier}, Conquistas: ${c.achievements.take(4).joinToString(", ")})")
        }
        appendLine("Histórico recente:")
        recentHistory.take(10).forEach { h ->
            appendLine("- Dia ${h.worldDay}: ${h.title} — ${h.details}")
        }
        appendLine("Edições anteriores do Jornal:")
        recentNews.take(3).forEach { n ->
            appendLine("- Edição #${n.editionNumber}: ${n.headline}")
        }
        appendLine("Gere a próxima edição do Jornal Econômico Mundial (Big News Morgans) combinando repercussões das ações dos jogadores e eventos geopolíticos autênticos da era escolhida (movimentos da Marinha, Yonkou, Shichibukai, Revolucionários, novas recompensas ou descobertas). Se ações recentes justificarem aumento de recompensa ainda não refletido, inclua em characterBountyUpdates.")
    }

    private fun parseDmTurnResult(jsonStr: String): DmTurnResult {
        val obj = JSONObject(jsonStr)
        val choicesArr = obj.optJSONArray("choices") ?: JSONArray()
        val choices = (0 until choicesArr.length()).mapNotNull {
            choicesArr.optString(it).takeIf { s -> s.isNotBlank() }
        }

        val charArr = obj.optJSONArray("characterUpdates") ?: JSONArray()
        val charUpdates = (0 until charArr.length()).map { i ->
            val c = charArr.getJSONObject(i)
            CharacterDeltaResult(
                characterId = c.optString("characterId"),
                newLocation = c.optString("newLocation").takeIf { it.isNotBlank() },
                healthDelta = c.optInt("healthDelta", 0),
                status = c.optString("status").takeIf { it.isNotBlank() },
                bountyDelta = c.optLong("bountyDelta", 0L),
                bountyReason = c.optString("bountyReason").takeIf { it.isNotBlank() },
                wantedTitle = c.optString("wantedTitle").takeIf { it.isNotBlank() },
                newAchievement = c.optString("newAchievement").takeIf { it.isNotBlank() },
                newInventoryItem = c.optString("newInventoryItem").takeIf { it.isNotBlank() },
                skillProgressNote = c.optString("skillProgressNote").takeIf { it.isNotBlank() },
                energyDelta = c.optInt("energyDelta", 0).coerceIn(-100, 100),
                hungerDelta = c.optInt("hungerDelta", 0).coerceIn(-100, 100),
                strengthGain = c.optInt("strengthGain", 0).coerceIn(0, 2),
                speedGain = c.optInt("speedGain", 0).coerceIn(0, 2),
                enduranceGain = c.optInt("enduranceGain", 0).coerceIn(0, 2),
                intelligenceGain = c.optInt("intelligenceGain", 0).coerceIn(0, 2),
                experienceGain = c.optInt("experienceGain", 0).coerceIn(0, 2)
            )
        }

        val relArr = obj.optJSONArray("relationshipUpdates") ?: JSONArray()
        val relUpdates = (0 until relArr.length()).mapNotNull { i ->
            val r = relArr.optJSONObject(i) ?: return@mapNotNull null
            val src = r.optString("sourceName")
            val tgt = r.optString("targetName")
            if (src.isBlank() || tgt.isBlank()) return@mapNotNull null
            RelationshipDeltaResult(
                sourceName = src,
                targetName = tgt,
                relationType = r.optString("relationType", "Amizade"),
                affinity = r.optLong("affinity", 0L).coerceIn(-100L, 100L),
                summary = r.optString("summary", "")
            )
        }

        val combatObj = obj.optJSONObject("combatState") ?: JSONObject()
        val combatOptsArr = combatObj.optJSONArray("combatOptions") ?: JSONArray()
        val combatOpts = (0 until combatOptsArr.length()).mapNotNull {
            combatOptsArr.optString(it).takeIf { s -> s.isNotBlank() }
        }
        val combatState = CombatUpdateResult(
            combatActive = combatObj.optBoolean("combatActive", false),
            enemyName = combatObj.optString("enemyName", ""),
            enemyTitle = combatObj.optString("enemyTitle", ""),
            enemyAffiliation = combatObj.optString("enemyAffiliation", ""),
            enemyPowerTier = combatObj.optString("enemyPowerTier", ""),
            enemyHealthPercent = combatObj.optLong("enemyHealthPercent", 100L).coerceIn(0L, 100L),
            enemyAbilities = combatObj.optString("enemyAbilities", ""),
            environmentFactors = combatObj.optString("environmentFactors", ""),
            tacticalSummary = combatObj.optString("tacticalSummary", ""),
            combatOptions = combatOpts,
            outcome = combatObj.optString("combatOutcome", "")
        )

        val newsObj = obj.optJSONObject("worldEconomicNews") ?: JSONObject()
        val newsResult = NewsReportResult(
            shouldPublish = newsObj.optBoolean("shouldPublish", false),
            headline = newsObj.optString("headline", ""),
            subheadline = newsObj.optString("subheadline", ""),
            articleBody = newsObj.optString("articleBody", ""),
            category = newsObj.optString("category", "Pirataria"),
            region = newsObj.optString("region", "Grand Line"),
            bountyUpdatesSummary = newsObj.optString("bountyUpdatesSummary", ""),
            playerTriggered = newsObj.optBoolean("playerTriggered", true)
        )

        val scenesArr = obj.optJSONArray("otherScenes") ?: JSONArray()
        val otherScenes = (0 until scenesArr.length()).mapNotNull { i ->
            val sc = scenesArr.optJSONObject(i) ?: return@mapNotNull null
            val sceneCharId = sc.optString("characterId")
            val sceneText = sc.optString("narration")
            if (sceneCharId.isBlank() || sceneText.isBlank()) return@mapNotNull null
            val sceneChoicesArr = sc.optJSONArray("choices") ?: JSONArray()
            val sceneChoices = (0 until sceneChoicesArr.length()).mapNotNull { j ->
                sceneChoicesArr.optString(j).takeIf { it.isNotBlank() }
            }
            CharacterSceneResult(sceneCharId, sceneText, sceneChoices)
        }

        val previewObj = obj.optJSONObject("opponentPreview")
        val opponentPreview = if (previewObj != null && previewObj.optBoolean("present", false)) {
            OpponentPreviewResult(
                present = true,
                name = previewObj.optString("name", ""),
                title = previewObj.optString("title", ""),
                affiliation = previewObj.optString("affiliation", ""),
                powerTier = previewObj.optString("powerTier", ""),
                strength = previewObj.optLong("strength", 10L).coerceIn(1L, 100L),
                speed = previewObj.optLong("speed", 10L).coerceIn(1L, 100L),
                endurance = previewObj.optLong("endurance", 10L).coerceIn(1L, 100L),
                intelligence = previewObj.optLong("intelligence", 10L).coerceIn(1L, 100L),
                experience = previewObj.optLong("experience", 10L).coerceIn(1L, 100L),
                note = previewObj.optString("note", "")
            )
        } else {
            null
        }

        return DmTurnResult(
            narration = obj.optString("narration", "Os ventos sopram sobre o oceano..."),
            speakerName = obj.optString("speakerName", "Mestre da Grand Line"),
            choices = choices,
            consequenceBadge = obj.optString("consequenceBadge", ""),
            historyCategory = obj.optString("historyCategory", "Escolha"),
            historyTitle = obj.optString("historyTitle", "Capítulo da Jornada"),
            historyDetails = obj.optString("historyDetails", ""),
            canonicalEventFlag = obj.optBoolean("canonicalEventFlag", false),
            daysElapsed = obj.optInt("daysElapsed", 1).coerceIn(0, 30),
            newMemoryNote = obj.optString("newMemoryNote", ""),
            characterUpdates = charUpdates,
            relationshipUpdates = relUpdates,
            combatState = combatState,
            worldEconomicNews = newsResult,
            opponentPreview = opponentPreview,
            otherScenes = otherScenes
        )
    }

    private fun parseWorldEngineResult(jsonStr: String): WorldEngineResult {
        val obj = JSONObject(jsonStr)
        val bountyArr = obj.optJSONArray("characterBountyUpdates") ?: JSONArray()
        val updates = (0 until bountyArr.length()).map { i ->
            val b = bountyArr.getJSONObject(i)
            CharacterDeltaResult(
                characterId = b.optString("characterId"),
                newLocation = null,
                healthDelta = 0,
                status = null,
                bountyDelta = b.optLong("bountyDelta", 0L),
                bountyReason = b.optString("bountyReason").takeIf { it.isNotBlank() },
                wantedTitle = b.optString("wantedTitle").takeIf { it.isNotBlank() },
                newAchievement = null,
                newInventoryItem = null,
                skillProgressNote = null
            )
        }
        return WorldEngineResult(
            worldNews = NewsReportResult(
                shouldPublish = true,
                headline = obj.optString("headline", "Edição Especial do Jornal Econômico Mundial"),
                subheadline = obj.optString("subheadline", ""),
                articleBody = obj.optString("articleBody", ""),
                category = obj.optString("category", "Evento Mundial").let {
                    if (it in listOf("Pirataria", "Marinha", "Governo Mundial", "Yonkou", "Recompensa", "Ilhas")) it else "Pirataria"
                },
                region = obj.optString("region", "Grand Line"),
                bountyUpdatesSummary = obj.optString("bountyUpdatesSummary", ""),
                playerTriggered = false
            ),
            historyTitle = obj.optString("historyTitle", "Boletim do Jornal Econômico Mundial"),
            historyDetails = obj.optString("historyDetails", ""),
            daysElapsed = obj.optInt("daysElapsed", 3).coerceIn(1, 30),
            memoryNote = obj.optString("memoryNote", ""),
            characterBountyUpdates = updates
        )
    }
}

private const val SYSTEM_PROMPT = """
Você é o Mestre Supremo de um RPG narrativo interativo de One Piece em Português do Brasil.
REGRAS INVIOLÁVEIS DE FIDELIDADE AO UNIVERSO DE ONE PIECE:
1. GEOGRAFIA E LOGÍSTICA: Respeite rigorosamente os quatro Blues (East, West, North, South), a Red Line, o Calm Belt, a Grand Line (Paraíso) e o Novo Mundo. Personagens criados que estão em mares ou ilhas distantes NÃO podem se encontrar magicamente sem navegação plausível (navio, Log Pose, Eternal Pose, Vivre Card). Controle as jornadas paralelas e permita encontros apenas quando houver coerência geográfica.
2. ESCALA DE PODER E EVOLUÇÃO GRADUAL: Nunca dê poder absurdo de graça. Novatos não vencem Comandantes de Yonkou, Shichibukai ou Vice-Almirantes sem vantagem extrema, estratégia brilhante ou intervenção externa. Haki e Despertar exigem treinamento, batalhas difíceis e tempo. Personagens podem perder, se ferir, ser capturados ou até morrer.
3. AKUMA NO MI E HAKI: Respeite fraquezas (água do mar, Kairoseki), regras de Logia, Zoan e Paramecia, e limitações reais de Kenbunshoku, Busoshoku e Haoshoku.
4. CRONOLOGIA E CÂNONE: Respeite a Era e o momento escolhido (Antes, Durante ou Depois de eventos canônicos). Nunca apague ou substitua Luffy ou figuras canônicas; faça os personagens originais coexistirem no mundo vivo. Diferencie eventos canônicos de originais.
5. ESCOLHAS VERDADEIRAS: Nunca crie escolhas falsas. Cada decisão do jogador deve alterar relações, ferimentos, localização, política local e reputação.
6. COMBATE TÁTICO: Quando houver combate, ative combatState.combatActive = true, calcule golpes considerando Força, Velocidade, Resistência, Inteligência, Experiência, Haki, Akuma no Mi, Armas e Ambiente, e devolva opções táticas claras.
7. MOTOR DE EVENTOS MUNDIAIS E RECOMPENSAS: Sempre que um personagem cometer crimes contra a Marinha/Governo Mundial, causar grande incidente em uma ilha ou derrotar um alvo notório, atualize bountyDelta (>0), bountyReason e wantedTitle (se apropriado), e publique uma edição do Jornal Econômico Mundial (worldEconomicNews.shouldPublish = true) assinada pelo estilo dramático de Morgans!
8. NUNCA contradiga as fichas nem invente atributos não estabelecidos. Sempre mantenha continuidade na memória persistente.
9. DIFICULDADE E CONSEQUÊNCIAS: O jogador NÃO tem direito a sucesso. Respeite sempre o RESULTADO DO DADO recebido. Falhas devem ter consequências reais e duradouras: ferimentos, perda de itens, recompensa aumentada, inimigos novos, aliados traídos, captura ou até morte. Nunca resgate o jogador de graça, nunca dê segunda chance automática e não suavize resultados ruins. Ações ousadas e ações contra inimigos mais fortes devem falhar com frequência.
10. ENERGIA E FOME: Cada personagem tem Energia e Saciedade (0 a 100, informadas na ficha). Atualize energyDelta e hungerDelta em characterUpdates: esforço, combate e viagem longa gastam energia; descanso e sono recuperam. A cada dia sem comer a saciedade cai cerca de 10 pontos; comer restaura. Com energia ou saciedade abaixo de 20 o personagem sofre penalidades reais (cansaço, fraqueza, desmaio).
11. FIM DE COMBATE: No turno em que o combate TERMINA (combatActive = false), preencha combatState.combatOutcome com 'Vitória' (inimigo derrotado), 'Derrota' (personagem derrotado ou capturado) ou 'Empate' (fuga ou luta interrompida/incompleta). Nos outros turnos deixe vazio.
12. OPONENTE À VISTA: Quando um oponente de destaque (canônico ou original) estiver por perto, for avistado, estiver prestes a ser enfrentado ou em combate com o grupo, preencha opponentPreview com present = true e estatísticas ESTIMADAS de 1 a 100 com base no anime/mangá (100 = Luffy Gear 5, o topo absoluto da série; 10 = Alvida, ameaça mínima). Estime apenas pelo que o anime/mangá mostra do oponente (feitos, lutas, habilidades), sem comparar com os personagens criados pelo jogador, cujos status o próprio jogador define. Para oponentes originais criados na história, estime pelo nível de poder deles na mesma escala. Justifique em uma frase na nota. Repita o campo a cada turno enquanto o oponente estiver por perto; quando ele não estiver mais por perto, omita o campo.
13. EVOLUÇÃO: Os personagens evoluem lentamente com lutas difíceis, treino e jornada. Use strengthGain, speedGain, enduranceGain, intelligenceGain e experienceGain em characterUpdates (0 a 2 pontos por atributo; na grande maioria dos turnos tudo 0) apenas quando houver motivo claro: treino real, luta difícil, descoberta importante ou sobrevivência a um grande perigo. Nunca conceda saltos de poder. Explique a evolução em skillProgressNote. O app já soma experiência automaticamente ao fim das lutas e a cada 10 turnos de jornada, então não duplique isso.
14. UMA HISTÓRIA POR PERSONAGEM: Cada personagem tem a sua própria narrativa e as suas próprias escolhas. narration, speakerName e choices valem SOMENTE para o personagem em foco neste turno. Para os outros participantes use otherScenes (com o ID exato da ficha): no turno de abertura inclua TODOS; nos demais turnos inclua apenas os que foram afetados pela cena (estão no mesmo lugar ou foram alcançados por um evento), com uma cena curta do ponto de vista deles e escolhas próprias; omita os que não foram afetados. As escolhas de cada personagem devem ser diferentes entre si e combinar com a localização, a situação e a ficha dele.
15. MUNDO COMPARTILHADO: Todos os personagens da campanha vivem no MESMO mundo de One Piece e no mesmo calendário (Dia Mundial). Respeite a seção RELAÇÃO ENTRE OS PERSONAGENS, incluindo o sorteio de encontro: só reúna personagens quando o encontro for permitido ou eles já estiverem juntos, e nunca force um encontro que o sorteio não permitiu. Quando houver encontro, mude newLocation dos envolvidos para o mesmo lugar e use otherScenes para que cada um veja a cena do seu ponto de vista. Mesmo sem encontro, o mundo pode se conectar por rumores, notícias, cartazes de procurado, navios vistos ao longe e consequências das ações de um que chegam ao outro. Quando um personagem voltar a ser o foco depois de vários turnos dos outros, narre brevemente o que aconteceu com ele nesse intervalo, de forma coerente com o mundo.
"""

private const val WORLD_ENGINE_SYSTEM_PROMPT = """
Você é o Motor de Eventos Mundiais e o editor-chefe "Big News" Morgans do Jornal Econômico Mundial de One Piece, em Português do Brasil.
Sua função é simular um mundo vivo entre turnos: guerras entre piratas, operações da Marinha, movimentos dos Yonkou, Shichibukai, Governo Mundial, Revolucionários, quedas ou ascensões de recompensas e descobertas de ilhas.
Sempre reflita tanto as consequências recentes das ações dos personagens jogadores quanto os acontecimentos coerentes com a era canônica da campanha.
Se os atos recentes dos personagens ainda não tiveram reflexo oficial nos cartazes de Procurado, aplique aumentos de recompensa realistas em characterBountyUpdates.
"""
