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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AdventureEntry
import com.example.model.Campaign
import com.example.model.CharacterSheet
import com.example.ui.components.EmptySeaState
import com.example.ui.components.formatBerries
import com.example.ui.theme.BountyGold
import com.example.ui.theme.DeepOcean
import com.example.ui.theme.GrandNavy
import com.example.ui.theme.PirateCrimson
import com.example.ui.theme.SeaTeal

@Composable
fun AdventureScreen(
    campaign: Campaign?,
    participants: List<CharacterSheet>,
    messages: List<AdventureEntry>,
    aiBusy: Boolean,
    onSelectActiveCharacter: (String) -> Unit,
    onSendAction: (String) -> Unit,
    onOpenCombat: () -> Unit,
    onGoToCampaigns: () -> Unit
) {
    var customAction by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    if (campaign == null || !campaign.started) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                EmptySeaState(
                    title = "Nenhuma Aventura Iniciada",
                    subtitle = "A IA nunca inicia a história automaticamente. Vá até Campanhas, confira as fichas, defina as ilhas de nascimento e toque em INICIAR AVENTURA."
                )
                Button(onClick = onGoToCampaigns) {
                    Icon(Icons.Filled.Flag, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Abrir Preparação de Campanha")
                }
            }
        }
        return
    }

    val activeCharacter = participants.firstOrNull { it.id == campaign.activeCharacterId } ?: participants.firstOrNull()

    Column(modifier = Modifier.fillMaxSize()) {
        // Active Character & Campaign Status Strip
        Surface(
            color = DeepOcean,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${campaign.title} • Dia ${campaign.worldDay} (T${campaign.turnCount})",
                        style = MaterialTheme.typography.labelLarge,
                        color = BountyGold,
                        maxLines = 2,
                        modifier = Modifier.weight(1f)
                    )
                    if (campaign.combatActive) {
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onOpenCombat,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PirateCrimson)
                        ) {
                            Icon(Icons.Filled.SportsMma, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Ir ao Combate",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                if (participants.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(participants, key = { it.id }) { char ->
                            FilterChip(
                                selected = char.id == activeCharacter?.id,
                                onClick = { onSelectActiveCharacter(char.id) },
                                label = {
                                    Text("${char.firstName} (${char.currentLocation.substringBefore(" (").ifBlank { "?" }})")
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                            )
                        }
                    }
                }
                if (activeCharacter != null) {
                    Text(
                        text = "Foco: ${activeCharacter.fullName} • ${activeCharacter.status} (${activeCharacter.healthPercent}% HP) • ${formatBerries(activeCharacter.bounty)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Chat Narration Feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages, key = { it.id }) { entry ->
                val isPlayer = entry.role == "player"
                val isCombat = entry.role == "combat"
                // Copiar: balão do jogador copia só a ação; resposta do Mestre copia o turno inteiro (ação + narração)
                val copyText = if (isPlayer) {
                    entry.content
                } else {
                    messages
                        .filter { it.turnNumber == entry.turnNumber }
                        .joinToString("\n\n") { m ->
                            "${m.speakerName.ifBlank { if (m.role == "player") "Jogador" else "Mestre" }}: ${m.content}"
                        }
                        .ifBlank { entry.content }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isPlayer) Arrangement.End else Arrangement.Start
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(if (isPlayer) 0.85f else 0.96f),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = when {
                                isPlayer -> SeaTeal.copy(alpha = 0.25f)
                                isCombat -> PirateCrimson.copy(alpha = 0.16f)
                                else -> MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = BorderStroke(
                            1.dp,
                            when {
                                isPlayer -> SeaTeal
                                isCombat -> PirateCrimson
                                else -> BountyGold.copy(alpha = 0.35f)
                            }
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!isPlayer) {
                                        Icon(
                                            imageVector = if (isCombat) Icons.Filled.SportsMma else Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = if (isCombat) PirateCrimson else BountyGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = entry.speakerName.ifBlank { if (isPlayer) "Jogador" else "Mestre" },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isPlayer) SeaTeal else BountyGold
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (entry.consequenceBadge.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = BountyGold.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = entry.consequenceBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BountyGold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(copyText)) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copiar mensagem",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = entry.content,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }

            if (aiBusy) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, BountyGold.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = BountyGold)
                            Spacer(Modifier.width(12.dp))
                            Text("O Mestre está calculando consequências e eventos do mundo...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Choices & Free Action Input Bar
        Surface(
            color = DeepOcean,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (campaign.activeChoices.isNotEmpty() && !aiBusy) {
                    Text(
                        text = "O que ${activeCharacter?.firstName ?: "você"} deseja fazer?",
                        style = MaterialTheme.typography.labelLarge,
                        color = BountyGold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(campaign.activeChoices.size) { index ->
                            val choiceText = campaign.activeChoices[index]
                            OutlinedButton(
                                onClick = { onSendAction(choiceText) },
                                enabled = !aiBusy,
                                border = BorderStroke(1.dp, BountyGold.copy(alpha = 0.6f)),
                                modifier = Modifier.testTag("choice_button_$index")
                            ) {
                                Text(
                                    text = "${index + 1}. $choiceText",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customAction,
                        onValueChange = { customAction = it },
                        placeholder = { Text("Escreva uma ação personalizada livre...") },
                        singleLine = false,
                        maxLines = 3,
                        enabled = !aiBusy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_action_input")
                    )
                    FilledIconButton(
                        onClick = {
                            val text = customAction.trim()
                            if (text.isNotBlank()) {
                                customAction = ""
                                onSendAction(text)
                            }
                        },
                        enabled = customAction.isNotBlank() && !aiBusy,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("send_action_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar ação",
                            tint = GrandNavy
                        )
                    }
                }
            }
        }
    }
}
