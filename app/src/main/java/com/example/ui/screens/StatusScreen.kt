package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.CharacterVitals
import com.example.data.CombatRecord
import com.example.model.Campaign
import com.example.model.CharacterSheet
import com.example.ui.components.AttributeBar
import com.example.ui.components.EmptySeaState
import com.example.ui.components.StatusPill
import com.example.ui.theme.BountyGold
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.PirateCrimson
import com.example.ui.theme.SeaTeal

private val SEA_WORDS = listOf(
    "navio", "bote", "barco", "alto-mar", "alto mar", "oceano", "jangada",
    "embarcação", "embarcacao", "a bordo", "calm belt", "em viagem", "navegando"
)
private val SEA_REGEX = Regex("\\bmar\\b", RegexOption.IGNORE_CASE)

private fun isAtSea(location: String): Boolean {
    val text = location.lowercase()
    return SEA_WORDS.any { text.contains(it) } || SEA_REGEX.containsMatchIn(text)
}

private fun hungerLabel(satiety: Long): String = when {
    satiety >= 70L -> "Fome: saciado"
    satiety >= 40L -> "Fome: começando a sentir fome"
    satiety >= 15L -> "Fome: faminto"
    else -> "Fome: desnutrido (risco de desmaio)"
}

private fun outcomeColor(outcome: String): Color = when (outcome) {
    "Vitória" -> EmeraldVictory
    "Derrota" -> PirateCrimson
    else -> BountyGold
}

@Composable
fun StatusScreen(
    campaign: Campaign?,
    participants: List<CharacterSheet>,
    vitals: Map<String, CharacterVitals>,
    combatRecords: List<CombatRecord>,
    loadError: String?
) {
    if (campaign == null || !campaign.started) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            EmptySeaState(
                title = "Status Indisponível",
                subtitle = "Inicie uma campanha na aba Campanhas para acompanhar a saúde, energia, fome e o histórico de lutas da sua tripulação."
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = PirateCrimson)
                Spacer(Modifier.width(8.dp))
                Text("Status da Tripulação", style = MaterialTheme.typography.headlineSmall)
            }
        }

        if (!loadError.isNullOrBlank()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PirateCrimson.copy(alpha = 0.14f)),
                    border = BorderStroke(1.dp, PirateCrimson)
                ) {
                    Text(
                        text = "Não foi possível carregar parte dos dados: $loadError",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (participants.isEmpty()) {
            item {
                Text(
                    "Nenhum personagem participando desta campanha.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            // Cada personagem tem o seu próprio cartão, placar de lutas e lista de oponentes
            participants.forEach { character ->
                val records = combatRecords.filter {
                    it.characterName.trim().equals(character.fullName.trim(), ignoreCase = true)
                }
                val wins = records.count { it.outcome == "Vitória" }
                val losses = records.count { it.outcome == "Derrota" }
                val draws = records.size - wins - losses

                item(key = "status_${character.id}") {
                    CharacterStatusCard(character = character, vital = vitals[character.id])
                }

                item(key = "score_${character.id}") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Placar de Lutas — ${character.firstName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = BountyGold
                            )
                            Row(modifier = Modifier.fillMaxWidth()) {
                                ScoreColumn(modifier = Modifier.weight(1f), value = wins, label = "Vitórias", color = EmeraldVictory)
                                ScoreColumn(modifier = Modifier.weight(1f), value = losses, label = "Derrotas", color = PirateCrimson)
                                ScoreColumn(modifier = Modifier.weight(1f), value = draws, label = "Empates", color = BountyGold)
                            }
                            Text(
                                "Total de lutas: ${records.size} • Empate = fuga ou luta incompleta",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item(key = "opp_title_${character.id}") {
                    Text(
                        "Oponentes Enfrentados — ${character.firstName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = BountyGold
                    )
                }

                if (records.isEmpty()) {
                    item(key = "opp_empty_${character.id}") {
                        Text(
                            "Nenhuma luta registrada ainda. Quando um combate terminar, o oponente e o resultado aparecem aqui.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(records, key = { "opp_${character.id}_${it.id}" }) { record ->
                        OpponentCard(record)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreColumn(modifier: Modifier, value: Int, label: String, color: Color) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value", style = MaterialTheme.typography.headlineMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun CharacterStatusCard(character: CharacterSheet, vital: CharacterVitals?) {
    val energy = vital?.energy ?: 100L
    val satiety = vital?.satiety ?: 100L
    val atSea = isAtSea(character.currentLocation)
    val locationText = character.currentLocation.ifBlank { "Localização desconhecida" }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, SeaTeal)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(character.fullName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${character.powerTier} • ${character.organization}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(character.status)
            }
            AttributeBar("HP", character.healthPercent, EmeraldVictory)
            AttributeBar("Energia", energy, BountyGold)
            AttributeBar("Fome (saciedade)", satiety, SeaTeal)
            Text(hungerLabel(satiety), style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = BountyGold)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${if (atSea) "No mar" else "Em uma ilha"} — $locationText",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun OpponentCard(record: CombatRecord) {
    val color = outcomeColor(record.outcome)
    val subtitle = listOf(record.enemyTitle, record.enemyAffiliation)
        .filter { it.isNotBlank() }
        .joinToString(" • ")

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.10f)),
        border = BorderStroke(1.dp, color)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        record.enemyName.ifBlank { "Oponente Desconhecido" },
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(record.outcome)
            }
            Text(
                "${record.characterName} • Dia ${record.worldDay} (T${record.turnNumber})",
                style = MaterialTheme.typography.bodySmall
            )
            if (record.summary.isNotBlank()) {
                Text(record.summary, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
