package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class CharacterSheet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val age: String = "",
    val gender: String = "",
    val appearance: String = "",
    val personality: String = "",
    val backstory: String = "",
    val birthIsland: String = "",
    val homeIsland: String = "",
    val currentLocation: String = "",
    val race: String = "Humano",
    val organization: String = "Pirata",
    val crewName: String = "",
    val devilFruit: String = "Nenhuma",
    val hakiTypes: String = "Nenhum",
    val fightingStyle: String = "",
    val weaponsAndGear: String = "",
    val bounty: Long = 0L,
    val bountyReason: String = "",
    val wantedTitle: String = "",
    val powerTier: String = "Novato",
    val skillsSummary: String = "",
    val strength: Long = 15L,
    val speed: Long = 15L,
    val endurance: Long = 15L,
    val intelligence: Long = 15L,
    val battleExperience: Long = 10L,
    val healthPercent: Long = 100L,
    val status: String = "Ativo",
    val dreamsAndGoals: String = "",
    val relationshipsSummary: String = "",
    val inventory: List<String> = emptyList(),
    val achievements: List<String> = emptyList(),
    val bountyHistory: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val fullName: String
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Sem Nome" }

    val hasMandatorySetupFields: Boolean
        get() = firstName.isNotBlank() && birthIsland.isNotBlank() && race.isNotBlank() && organization.isNotBlank()

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "firstName" to firstName.trim().take(60),
        "lastName" to lastName.trim().take(60),
        "age" to age.trim().take(24),
        "gender" to gender.trim().take(40),
        "appearance" to appearance.trim().take(1000),
        "personality" to personality.trim().take(1000),
        "backstory" to backstory.trim().take(2500),
        "birthIsland" to birthIsland.trim().take(120),
        "homeIsland" to homeIsland.ifBlank { birthIsland }.trim().take(120),
        "currentLocation" to currentLocation.ifBlank { homeIsland.ifBlank { birthIsland } }.trim().take(120),
        "race" to race.trim().ifBlank { "Humano" }.take(60),
        "organization" to organization.trim().ifBlank { "Pirata" }.take(80),
        "crewName" to crewName.trim().take(100),
        "devilFruit" to devilFruit.trim().take(200),
        "hakiTypes" to hakiTypes.trim().take(150),
        "fightingStyle" to fightingStyle.trim().take(200),
        "weaponsAndGear" to weaponsAndGear.trim().take(500),
        "bounty" to bounty.coerceIn(0L, 20_000_000_000L),
        "bountyReason" to bountyReason.trim().take(400),
        "wantedTitle" to wantedTitle.trim().take(80),
        "powerTier" to powerTier.trim().take(80),
        "skillsSummary" to skillsSummary.trim().take(1000),
        "strength" to strength.coerceIn(1L, 100L),
        "speed" to speed.coerceIn(1L, 100L),
        "endurance" to endurance.coerceIn(1L, 100L),
        "intelligence" to intelligence.coerceIn(1L, 100L),
        "battleExperience" to battleExperience.coerceIn(1L, 100L),
        "healthPercent" to healthPercent.coerceIn(0L, 100L),
        "status" to status.trim().ifBlank { "Ativo" }.take(40),
        "dreamsAndGoals" to dreamsAndGoals.trim().take(600),
        "relationshipsSummary" to relationshipsSummary.trim().take(1000),
        "inventory" to inventory.take(50),
        "achievements" to achievements.take(60),
        "bountyHistory" to bountyHistory.take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "firstName" to firstName.trim().take(60),
        "lastName" to lastName.trim().take(60),
        "age" to age.trim().take(24),
        "gender" to gender.trim().take(40),
        "appearance" to appearance.trim().take(1000),
        "personality" to personality.trim().take(1000),
        "backstory" to backstory.trim().take(2500),
        "birthIsland" to birthIsland.trim().take(120),
        "homeIsland" to homeIsland.trim().take(120),
        "currentLocation" to currentLocation.trim().take(120),
        "race" to race.trim().ifBlank { "Humano" }.take(60),
        "organization" to organization.trim().ifBlank { "Pirata" }.take(80),
        "crewName" to crewName.trim().take(100),
        "devilFruit" to devilFruit.trim().take(200),
        "hakiTypes" to hakiTypes.trim().take(150),
        "fightingStyle" to fightingStyle.trim().take(200),
        "weaponsAndGear" to weaponsAndGear.trim().take(500),
        "bounty" to bounty.coerceIn(0L, 20_000_000_000L),
        "bountyReason" to bountyReason.trim().take(400),
        "wantedTitle" to wantedTitle.trim().take(80),
        "powerTier" to powerTier.trim().take(80),
        "skillsSummary" to skillsSummary.trim().take(1000),
        "strength" to strength.coerceIn(1L, 100L),
        "speed" to speed.coerceIn(1L, 100L),
        "endurance" to endurance.coerceIn(1L, 100L),
        "intelligence" to intelligence.coerceIn(1L, 100L),
        "battleExperience" to battleExperience.coerceIn(1L, 100L),
        "healthPercent" to healthPercent.coerceIn(0L, 100L),
        "status" to status.trim().ifBlank { "Ativo" }.take(40),
        "dreamsAndGoals" to dreamsAndGoals.trim().take(600),
        "relationshipsSummary" to relationshipsSummary.trim().take(1000),
        "inventory" to inventory.take(50),
        "achievements" to achievements.take(60),
        "bountyHistory" to bountyHistory.take(40),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Campaign(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val era: String = OnePieceCatalog.ERAS.first(),
    val canonicalTiming: String = "Antes",
    val referenceEvent: String = "",
    val extraScenarioInfo: String = "",
    val participantIds: List<String> = emptyList(),
    val started: Boolean = false,
    val turnCount: Long = 0L,
    val worldDay: Long = 1L,
    val memoryLedger: String = "",
    val lastSummary: String = "",
    val combatActive: Boolean = false,
    val combatEnemyName: String = "",
    val combatEnemyTitle: String = "",
    val combatEnemyAffiliation: String = "",
    val combatEnemyPowerTier: String = "",
    val combatEnemyHealthPercent: Long = 100L,
    val combatEnemyAbilities: String = "",
    val combatEnvironment: String = "",
    val combatTacticalSummary: String = "",
    val combatOptions: List<String> = emptyList(),
    val activeChoices: List<String> = emptyList(),
    val activeCharacterId: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().take(100),
        "era" to era.trim().take(120),
        "canonicalTiming" to canonicalTiming.trim().take(40),
        "referenceEvent" to referenceEvent.trim().take(200),
        "extraScenarioInfo" to extraScenarioInfo.trim().take(2500),
        "participantIds" to participantIds.take(20),
        "started" to started,
        "turnCount" to turnCount.coerceIn(0L, 100000L),
        "worldDay" to worldDay.coerceIn(1L, 100000L),
        "memoryLedger" to memoryLedger.trim().take(12000),
        "lastSummary" to lastSummary.trim().take(1000),
        "combatActive" to combatActive,
        "combatEnemyName" to combatEnemyName.trim().take(120),
        "combatEnemyTitle" to combatEnemyTitle.trim().take(120),
        "combatEnemyAffiliation" to combatEnemyAffiliation.trim().take(120),
        "combatEnemyPowerTier" to combatEnemyPowerTier.trim().take(80),
        "combatEnemyHealthPercent" to combatEnemyHealthPercent.coerceIn(0L, 100L),
        "combatEnemyAbilities" to combatEnemyAbilities.trim().take(500),
        "combatEnvironment" to combatEnvironment.trim().take(500),
        "combatTacticalSummary" to combatTacticalSummary.trim().take(1500),
        "combatOptions" to combatOptions.take(8),
        "activeChoices" to activeChoices.take(8),
        "activeCharacterId" to activeCharacterId.take(128),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AdventureEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campaignId: String = "",
    val role: String = "narrator",
    val speakerName: String = "",
    val content: String = "",
    val choices: List<String> = emptyList(),
    val consequenceBadge: String = "",
    val turnNumber: Long = 0L,
    // IDs dos personagens que enxergam esta mensagem. Vazio = mensagem antiga/global (todos veem).
    val visibleTo: List<String> = emptyList(),
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RelationshipEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campaignId: String = "",
    val sourceName: String = "",
    val targetName: String = "",
    val relationType: String = "Amizade",
    val affinity: Long = 0L,
    val summary: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HistoryLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campaignId: String = "",
    val turnNumber: Long = 0L,
    val worldDay: Long = 1L,
    val category: String = "Escolha",
    val title: String = "",
    val details: String = "",
    val involvedCharacters: List<String> = emptyList(),
    val canonicalEvent: Boolean = false,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorldNewsReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val campaignId: String = "",
    val editionNumber: Long = 1L,
    val worldDay: Long = 1L,
    val headline: String = "",
    val subheadline: String = "",
    val articleBody: String = "",
    val category: String = "Pirataria",
    val region: String = "Grand Line",
    val bountyUpdatesSummary: String = "",
    val playerTriggered: Boolean = false,
    val createdAt: Timestamp? = null
)

data class IslandInfo(
    val name: String,
    val region: String,
    val dangerLevel: String,
    val control: String,
    val logPoseDays: String,
    val climate: String,
    val description: String,
    val mapX: Float,
    val mapY: Float
)

object OnePieceCatalog {
    val RACES = listOf(
        "Humano",
        "Mink",
        "Tritão / Sereiano",
        "Gigante",
        "Skypean / Bilkan",
        "Braços Longos",
        "Pernas Longas",
        "Bucaneiro",
        "Ciborgue",
        "Meio-Oni"
    )

    val ORGANIZATIONS = listOf(
        "Pirata",
        "Marinheiro",
        "Exército Revolucionário",
        "Caçador de Recompensas",
        "Governo Mundial / Cipher Pol",
        "Shichibukai / Corsário",
        "Guarda Real",
        "Civil / Mercador"
    )

    val HAKI_OPTIONS = listOf(
        "Nenhum",
        "Kenbunshoku (Observação)",
        "Busoshoku (Armamento)",
        "Observação + Armamento",
        "Haoshoku (Conquistador) latente",
        "Todos os Três Tipos"
    )

    val STATUSES = listOf("Ativo", "Ferido", "Incapacitado", "Capturado", "Morto")

    val ERAS = listOf(
        "Era de Gol D. Roger (Passado — 24 anos atrás)",
        "Início da Grande Era dos Piratas (East Blue / Pré-Timeskip)",
        "Saga de Alabasta & Skypiea (Paraíso)",
        "Guerra dos Melhores (Marineford)",
        "Pós-Timeskip: Novo Mundo (Dressrosa / Whole Cake)",
        "Era dos Quatro Imperadores Atuais (País de Wano / Egghead)"
    )

    val CANONICAL_TIMINGS = listOf("Antes", "Durante", "Depois")

    val REFERENCE_EVENTS = listOf(
        "Execução de Gol D. Roger em Loguetown",
        "Partida de Monkey D. Luffy da Vila Foosha",
        "Queda do Barqueiro Arlong no East Blue",
        "Conspiração da Baroque Works em Alabasta",
        "Incidente de Enies Lobby",
        "Guerra de Marineford",
        "Reunião dos Chapéus de Palha em Sabaody",
        "Queda de Donquixote Doflamingo em Dressrosa",
        "Ataque a Onigashima (Queda de Kaido e Big Mom)"
    )

    val RELATION_TYPES = listOf(
        "Amizade",
        "Rivalidade",
        "Aliança",
        "Inimizade",
        "Tripulação",
        "Traição"
    )

    val REGIONS = listOf(
        "Todos os Mares",
        "East Blue",
        "West Blue",
        "North Blue",
        "South Blue",
        "Red Line",
        "Grand Line (Paraíso)",
        "Novo Mundo"
    )

    val ISLANDS = listOf(
        IslandInfo(
            name = "Ilha Dawn / Vila Foosha (East Blue)",
            region = "East Blue",
            dangerLevel = "Baixo",
            control = "Reino de Goa / Marinha local",
            logPoseDays = "N/A (Mar Azul)",
            climate = "Temperado costeiro",
            description = "Reino estratificado com a pacata Vila Foosha, o Monte Colubo e o Terminal Cinza.",
            mapX = 0.78f,
            mapY = 0.24f
        ),
        IslandInfo(
            name = "Shells Town (East Blue)",
            region = "East Blue",
            dangerLevel = "Baixo-Médio",
            control = "153ª Filial da Marinha",
            logPoseDays = "N/A",
            climate = "Ameno",
            description = "Cidade portuária marcada pela imponente base naval e patrulhas constantes.",
            mapX = 0.72f,
            mapY = 0.19f
        ),
        IslandInfo(
            name = "Ilha Shimotsuki (East Blue)",
            region = "East Blue",
            dangerLevel = "Baixo",
            control = "Dojo Isshin",
            logPoseDays = "N/A",
            climate = "Temperado",
            description = "Vila tradicional de espadachins descendentes de Wano.",
            mapX = 0.85f,
            mapY = 0.30f
        ),
        IslandInfo(
            name = "Arquipélago Conomi / Cocoyashi (East Blue)",
            region = "East Blue",
            dangerLevel = "Médio",
            control = "Piratas Tritões / Local",
            logPoseDays = "N/A",
            climate = "Tropical",
            description = "Ilha agrícola cercada por pomares de tangerinas e costas rochosas.",
            mapX = 0.67f,
            mapY = 0.32f
        ),
        IslandInfo(
            name = "Loguetown (East Blue)",
            region = "East Blue",
            dangerLevel = "Médio-Alto",
            control = "Marinha (Base Avançada)",
            logPoseDays = "Entrada da Reverse Mountain",
            climate = "Chuvoso / Ventos fortes",
            description = "A cidade do início e do fim; última parada antes da Reverse Mountain.",
            mapX = 0.60f,
            mapY = 0.41f
        ),
        IslandInfo(
            name = "Ilha de Ohara (West Blue)",
            region = "West Blue",
            dangerLevel = "Extremo (Histórico)",
            control = "Governo Mundial / Ruínas",
            logPoseDays = "N/A",
            climate = "Temperado",
            description = "Lar da Árvore do Conhecimento; destino marcado pelo Buster Call.",
            mapX = 0.18f,
            mapY = 0.72f
        ),
        IslandInfo(
            name = "Toroa / País das Flores (West Blue)",
            region = "West Blue",
            dangerLevel = "Médio-Alto",
            control = "Famílias da Máfia / Marinha",
            logPoseDays = "N/A",
            climate = "Quente e úmido",
            description = "Centro de sindicatos criminosos e contrabandistas do West Blue.",
            mapX = 0.25f,
            mapY = 0.82f
        ),
        IslandInfo(
            name = "Reino de Lvneel (North Blue)",
            region = "North Blue",
            dangerLevel = "Médio",
            control = "Governo Mundial",
            logPoseDays = "N/A",
            climate = "Frio temperado",
            description = "Terra natal de Montblanc Noland, famosa por navegadores e exploradores.",
            mapX = 0.22f,
            mapY = 0.22f
        ),
        IslandInfo(
            name = "Ilha Swallow / Minion (North Blue)",
            region = "North Blue",
            dangerLevel = "Médio-Alto",
            control = "Disputada por Piratas",
            logPoseDays = "N/A",
            climate = "Invernal rigoroso",
            description = "Ilha nevada frequentada por mercenários e traficantes de Akuma no Mi.",
            mapX = 0.33f,
            mapY = 0.16f
        ),
        IslandInfo(
            name = "Ilha Baterilla (South Blue)",
            region = "South Blue",
            dangerLevel = "Médio",
            control = "Governo Mundial",
            logPoseDays = "N/A",
            climate = "Tropical ameno",
            description = "Ilha tranquila ligada ao legado de Portgas D. Rouge.",
            mapX = 0.77f,
            mapY = 0.78f
        ),
        IslandInfo(
            name = "Reino de Torino (South Blue)",
            region = "South Blue",
            dangerLevel = "Baixo-Médio",
            control = "Tribo Local & Aves Gigantes",
            logPoseDays = "N/A",
            climate = "Floresta tropical",
            description = "Ilha rica em plantas medicinais raras e biblioteca botânica.",
            mapX = 0.68f,
            mapY = 0.84f
        ),
        IslandInfo(
            name = "Reverse Mountain (Red Line)",
            region = "Red Line",
            dangerLevel = "Alto",
            control = "Natural / Cabos Gêmeos",
            logPoseDays = "Ponto de partida da Grand Line",
            climate = "Correntes ascendentes",
            description = "Montanha onde as correntes dos quatro Blues convergem rumo ao Paraíso.",
            mapX = 0.50f,
            mapY = 0.49f
        ),
        IslandInfo(
            name = "Whiskey Peak (Grand Line)",
            region = "Grand Line (Paraíso)",
            dangerLevel = "Médio-Alto",
            control = "Baroque Works / Caçadores",
            logPoseDays = "1 dia",
            climate = "Cactos áridos",
            description = "Cidade festeira onde caçadores de recompensas emboscam piratas recém-chegados.",
            mapX = 0.43f,
            mapY = 0.50f
        ),
        IslandInfo(
            name = "Little Garden (Grand Line)",
            region = "Grand Line (Paraíso)",
            dangerLevel = "Alto",
            control = "Selva Pré-Histórica / Gigantes",
            logPoseDays = "1 ano",
            climate = "Selva primordial",
            description = "Ilha pré-histórica de dinossauros; seu magnetismo leva um ano para carregar.",
            mapX = 0.36f,
            mapY = 0.46f
        ),
        IslandInfo(
            name = "Alabasta (Grand Line)",
            region = "Grand Line (Paraíso)",
            dangerLevel = "Alto",
            control = "Família Nefertari / Governo Mundial",
            logPoseDays = "Alguns dias",
            climate = "Desértico extremo",
            description = "Vasto reino desértico de história milenar e conflitos políticos intensos.",
            mapX = 0.30f,
            mapY = 0.54f
        ),
        IslandInfo(
            name = "Water 7 (Grand Line)",
            region = "Grand Line (Paraíso)",
            dangerLevel = "Alto",
            control = "Galley-La Company / CP9 oculta",
            logPoseDays = "1 semana",
            climate = "Aqua Laguna (marés extremas)",
            description = "Metrópole dos maiores carpinteiros navais do mundo, cortada por canais.",
            mapX = 0.22f,
            mapY = 0.49f
        ),
        IslandInfo(
            name = "Arquipélago de Sabaody (Grand Line)",
            region = "Grand Line (Paraíso)",
            dangerLevel = "Extremo",
            control = "Marinha / Nobres Mundiais / Submundo",
            logPoseDays = "Revestimento para Ilha dos Tritões",
            climate = "Manguezais de resina Yarukiman",
            description = "Última parada antes do Novo Mundo; ponto de convergência de Supernovas.",
            mapX = 0.13f,
            mapY = 0.52f
        ),
        IslandInfo(
            name = "Ilha dos Tritões (Submarino)",
            region = "Red Line",
            dangerLevel = "Alto",
            control = "Reino Ryugu",
            logPoseDays = "Acesso ao Novo Mundo",
            climate = "10.000 metros abaixo do mar",
            description = "Reino submarino iluminado pela Árvore Eva na base da Red Line.",
            mapX = 0.08f,
            mapY = 0.50f
        ),
        IslandInfo(
            name = "Dressrosa (Novo Mundo)",
            region = "Novo Mundo",
            dangerLevel = "Extremo",
            control = "Família Riku / Donquixote (por era)",
            logPoseDays = "Log Pose Triplo",
            climate = "Mediterrâneo vibrante",
            description = "Ilha da paixão, do Coliseu Corrida e das intrigas do submundo.",
            mapX = 0.58f,
            mapY = 0.53f
        ),
        IslandInfo(
            name = "Zou / Mokomo Dukedom (Novo Mundo)",
            region = "Novo Mundo",
            dangerLevel = "Alto",
            control = "Tribo Mink",
            logPoseDays = "Ilha Móvel (Vivre Card)",
            climate = "Chuva de erupção marinha",
            description = "Civilização oculta no dorso do elefante milenar Zunesha.",
            mapX = 0.66f,
            mapY = 0.47f
        ),
        IslandInfo(
            name = "Totto Land / Whole Cake (Novo Mundo)",
            region = "Novo Mundo",
            dangerLevel = "Yonkou",
            control = "Piratas da Big Mom",
            logPoseDays = "Arquipélago protegido",
            climate = "Ilhas gastronômicas",
            description = "Território soberano de uma Imperatriz do Mar com vigilância implacável.",
            mapX = 0.74f,
            mapY = 0.55f
        ),
        IslandInfo(
            name = "País de Wano (Novo Mundo)",
            region = "Novo Mundo",
            dangerLevel = "Yonkou",
            control = "Shogunato / Piratas das Feras (por era)",
            logPoseDays = "Fronteiras fechadas",
            climate = "Regiões climáticas variadas",
            description = "Nação isolacionista de samurais e forjadores de Kairoseki.",
            mapX = 0.84f,
            mapY = 0.50f
        ),
        IslandInfo(
            name = "Ilha Egghead (Novo Mundo)",
            region = "Novo Mundo",
            dangerLevel = "Extremo",
            control = "Dr. Vegapunk / Governo Mundial",
            logPoseDays = "Log Pose Triplo",
            climate = "Invernal tecnologicamente climatizado",
            description = "Ilha do futuro repleta de invenções avançadas e laboratórios.",
            mapX = 0.91f,
            mapY = 0.53f
        )
    )
}
