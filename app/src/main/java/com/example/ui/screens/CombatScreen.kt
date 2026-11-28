package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.Campaign
import com.example.model.CharacterSheet
import com.example.ui.components.AttributeBar
import com.example.ui.components.EmptySeaState
import com.example.ui.components.StatusPill
import com.example.ui.theme.BountyGold
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.PirateCrimson
import com.example.ui.theme.SeaTeal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CombatScreen(
    campaign: Campaign?,
    activeCharacter: CharacterSheet?,
    aiBusy: Boolean,
    onSendCombatAction: (String) -> Unit,
    onBackToAdventure: () -> Unit
) {
    var customMove by remember { mutableStateOf("") }

    if (campaign == null || !campaign.started) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            EmptySeaState(
                title = "Arena de Combate Inativa",
                subtitle = "Inicie uma campanha na aba Campanhas para vivenciar batalhas táticas."
            )
        }
        return
    }

    if (!campaign.combatActive) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                EmptySeaState(
                    title = "Nenhum Combate em Andamento",
                    subtitle = "No momento seus mares estão sem confronto direto. Continue a narrativa em Aventura — quando surgir um duelo, a interface tática abrirá aqui."
                )
                Button(onClick = onBackToAdventure) {
                    Text("Voltar para Aventura")
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.SportsMma, contentDescription = null, tint = PirateCrimson)
                    Spacer(Modifier.width(8.dp))
                    Text("Combate Tático", style = MaterialTheme.typography.headlineSmall, color = PirateCrimson)
                }
                OutlinedButton(onClick = onBackToAdventure) {
                    Text("Chat da Aventura")
                }
            }
        }

        // Enemy Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PirateCrimson.copy(alpha = 0.14f)),
                border = BorderStroke(1.5.dp, PirateCrimson)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(campaign.combatEnemyName.ifBlank { "Oponente Desconhecido" }, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${campaign.combatEnemyTitle} • ${campaign.combatEnemyAffiliation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(campaign.combatEnemyPowerTier.ifBlank { "Hostil" })
                    }
                    AttributeBar("Vitalidade do Inimigo", campaign.combatEnemyHealthPercent, PirateCrimson)
                    if (campaign.combatEnemyAbilities.isNotBlank()) {
                        Text("Habilidades / Fruta / Haki: ${campaign.combatEnemyAbilities}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (campaign.combatEnvironment.isNotBlank()) {
                        Text("Ambiente & Fatores: ${campaign.combatEnvironment}", style = MaterialTheme.typography.bodySmall, color = BountyGold)
                    }
                }
            }
        }

        // Active Player Combatant Card
        if (activeCharacter != null) {
            item {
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
                            Column {
                                Text(activeCharacter.fullName, style = MaterialTheme.typography.titleMedium)
                                Text("${activeCharacter.powerTier} • ${activeCharacter.fightingStyle.ifBlank { activeCharacter.organization }}", style = MaterialTheme.typography.bodySmall)
                            }
                            StatusPill(activeCharacter.status)
                        }
                        AttributeBar("HP de ${activeCharacter.firstName}", activeCharacter.healthPercent, EmeraldVictory)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AttributeBar("Força", activeCharacter.strength)
                                AttributeBar("Velocidade", activeCharacter.speed)
                                AttributeBar("Resistência", activeCharacter.endurance)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AttributeBar("Inteligência", activeCharacter.intelligence, SeaTeal)
                                AttributeBar("Exp. Batalha", activeCharacter.battleExperience, SeaTeal)
                            }
                        }
                        Text(
                            "Akuma no Mi: ${activeCharacter.devilFruit} | Haki: ${activeCharacter.hakiTypes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BountyGold
                        )
                        if (activeCharacter.weaponsAndGear.isNotBlank()) {
                            Text("Equipamentos: ${activeCharacter.weaponsAndGear}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Tactical Summary
        if (campaign.combatTacticalSummary.isNotBlank()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Situação Atual do Confronto", style = MaterialTheme.typography.titleSmall, color = BountyGold)
                        Text(campaign.combatTacticalSummary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Tactical Options
        item {
            Text("Manobras Táticas", style = MaterialTheme.typography.titleMedium, color = BountyGold)
            Spacer(Modifier.height(8.dp))
            val tacticalOptions = campaign.combatOptions.ifEmpty {
                listOf(
                    "Ataque direto usando estilo de luta",
                    "Usar habilidade especial / Akuma no Mi / Haki",
                    "Esquivar e analisar padrão do inimigo",
                    "Explorar vantagem do ambiente",
                    "Recuar estrategicamente"
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tacticalOptions.forEachIndexed { idx, opt ->
                    Button(
                        onClick = { onSendCombatAction(opt) },
                        enabled = !aiBusy,
                        modifier = Modifier.fillMaxWidth().testTag("combat_option_$idx"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (idx == 0) PirateCrimson else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onBackground
                        )
                    ) {
                        Icon(
                            imageVector = if (idx % 2 == 0) Icons.Filled.Bolt else Icons.Filled.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(opt, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Custom Combat Input
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customMove,
                    onValueChange = { customMove = it },
                    label = { Text("Golpe ou tática personalizada") },
                    enabled = !aiBusy,
                    modifier = Modifier.weight(1f)
                )
                FilledIconButton(
                    onClick = {
                        val move = customMove.trim()
                        if (move.isNotBlank()) {
                            customMove = ""
                            onSendCombatAction(move)
                        }
                    },
                    enabled = customMove.isNotBlank() && !aiBusy,
                    modifier = Modifier.size(48.dp)
                ) {
                    if (aiBusy) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Executar movimento")
                }
            }
        }
    }
}
