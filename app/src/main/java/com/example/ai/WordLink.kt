package com.example.ai

import com.example.model.OnePieceCatalog

/** Como dois personagens da mesma campanha se relacionam no mapa do mundo. */
enum class WorldRelation { TOGETHER, SAME_REGION, DIFFERENT_REGION, UNKNOWN }

/**
 * Liga os personagens de uma campanha ao MESMO mundo de One Piece.
 * Decide, só pela localização, se eles estão juntos, na mesma região ou longe,
 * e qual a chance de os caminhos se cruzarem em um turno.
 */
object WorldLinks {

    private val SEA_WORDS = listOf(
        "navio", "bote", "barco", "alto-mar", "alto mar", "oceano", "jangada",
        "embarcação", "embarcacao", "a bordo", "calm belt", "em viagem", "navegando"
    )
    private val SEA_REGEX = Regex("\\bmar\\b", RegexOption.IGNORE_CASE)

    private val REGION_KEYWORDS = listOf(
        "east blue" to "East Blue",
        "west blue" to "West Blue",
        "north blue" to "North Blue",
        "south blue" to "South Blue",
        "grand line" to "Grand Line (Paraíso)",
        "paraíso" to "Grand Line (Paraíso)",
        "paraiso" to "Grand Line (Paraíso)",
        "novo mundo" to "Novo Mundo",
        "new world" to "Novo Mundo",
        "red line" to "Red Line"
    )

    fun isAtSea(location: String): Boolean {
        val text = location.lowercase()
        return SEA_WORDS.any { text.contains(it) } || SEA_REGEX.containsMatchIn(text)
    }

    private fun islandNames(islandName: String): List<String> =
        islandName.substringBefore(" (").split(" / ")
            .map { it.trim().lowercase() }
            .filter { it.length >= 4 }

    /** Região do mapa a partir do texto da localização (ou null se o app não souber). */
    fun regionOf(location: String): String? {
        val text = location.lowercase()
        if (text.isBlank()) return null
        REGION_KEYWORDS.firstOrNull { text.contains(it.first) }?.let { return it.second }
        OnePieceCatalog.ISLANDS
            .firstOrNull { island -> islandNames(island.name).any { text.contains(it) } }
            ?.let { return it.region }
        return null
    }

    private fun placeKey(location: String): String =
        location.lowercase().substringBefore(" (").substringBefore(" - ").trim()

    private fun samePlace(a: String, b: String): Boolean {
        val na = a.trim().lowercase()
        val nb = b.trim().lowercase()
        if (na.isBlank() || nb.isBlank()) return false
        if (na == nb) return true
        // No mar, "East Blue - Navio A" e "East Blue - Navio B" são lugares diferentes.
        if (isAtSea(a) || isAtSea(b)) return false
        val ka = placeKey(a)
        return ka.isNotBlank() && ka == placeKey(b)
    }

    fun relation(a: String, b: String): WorldRelation {
        if (a.isBlank() || b.isBlank()) return WorldRelation.UNKNOWN
        if (samePlace(a, b)) return WorldRelation.TOGETHER
        val regionA = regionOf(a)
        val regionB = regionOf(b)
        return when {
            regionA == null || regionB == null -> WorldRelation.UNKNOWN
            regionA == regionB -> WorldRelation.SAME_REGION
            else -> WorldRelation.DIFFERENT_REGION
        }
    }

    /** Chance (0 a 100) de os caminhos se cruzarem em um turno. */
    fun encounterChance(relation: WorldRelation, anyAtSea: Boolean): Int = when (relation) {
        WorldRelation.TOGETHER -> 100
        WorldRelation.SAME_REGION -> if (anyAtSea) 25 else 15
        WorldRelation.UNKNOWN -> 8
        WorldRelation.DIFFERENT_REGION -> 0
    }

    fun describe(relation: WorldRelation): String = when (relation) {
        WorldRelation.TOGETHER -> "no mesmo local"
        WorldRelation.SAME_REGION -> "na mesma região do mundo, mas em locais diferentes"
        WorldRelation.DIFFERENT_REGION -> "em regiões diferentes do mundo"
        WorldRelation.UNKNOWN -> "distância desconhecida para o app (use o mapa de One Piece para julgar se é plausível)"
    }
}
