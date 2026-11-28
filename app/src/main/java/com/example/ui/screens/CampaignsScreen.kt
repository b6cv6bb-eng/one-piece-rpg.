package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Campaign
import com.example.model.CharacterSheet
import com.example.model.OnePieceCatalog
import com.example.ui.components.EmptySeaState
import com.example.ui.components.StatusPill
import com.example.ui.components.WantedPosterCard
import com.example.ui.theme.BountyGold
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.GrandNavy
import com.example.ui.theme.PirateCrimson

@Composable
fun CampaignsScreen(
    campaigns: List<Campaign>,
    characters: List<CharacterSheet>,
    selectedCampaignId: String?,
    aiBusy: Boolean,
    onSelectCampaign: (String) -> Unit,
    onSaveCampaignDraft: (Campaign, (String) -> Unit) -> Unit,
    onUpdateCharacterBirthIsland: (CharacterSheet) -> Unit,
    onStartAdventure: (Campaign) -> Unit,
    onOpenAdventure: (String) -> Unit,
    onDeleteCampaign: (String) -> Unit
) {
    var preparingCampaign by remember { mutableStateOf<Campaign?>(null) }
    var inspectCharacter by remember { mutableStateOf<CharacterSheet?>(null) }
    var editBirthIslandChar by remember { mutableStateOf<CharacterSheet?>(null) }

    BackHandler(enabled = preparingCampaign != null) {
        preparingCampaign = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val activePrep = preparingCampaign
        if (activePrep == null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Campanhas & Preparação",
                        style = MaterialTheme.typography.headlineSmall,
                        color = BountyGold
                    )
                    Text(
                        text = "A IA nunca inicia a história sozinha. Configure elenco, ilhas de nascimento e período antes de clicar em INICIAR AVENTURA.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (campaigns.isEmpty()) {
                    item {
                        EmptySeaState(
                            title = "Nenhuma campanha preparada",
                            subtitle = "Toque em + para configurar uma nova campanha no mundo de One Piece."
                        )
                    }
                } else {
                    items(campaigns, key = { it.id }) { camp ->
                        val isSelected = camp.id == selectedCampaignId
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelectCampaign(camp.id)
                                    if (!camp.started) {
                                        preparingCampaign = camp
                                    } else {
                                        onOpenAdventure(camp.id)
                                    }
                                },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) BountyGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(camp.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    StatusPill(if (camp.started) "Ativa • Dia ${camp.worldDay}" else "Preparação")
                                }
                                Text(
                                    text = "${camp.era} • ${camp.canonicalTiming} (${camp.referenceEvent.ifBlank { "Cânone geral" }})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${camp.participantIds.size} personagem(ns) • ${camp.turnCount} turnos",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BountyGold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (camp.started) {
                                        Button(onClick = {
                                            onSelectCampaign(camp.id)
                                            onOpenAdventure(camp.id)
                                        }) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Jogar")
                                        }
                                    } else {
                                        Button(onClick = { preparingCampaign = camp }) {
                                            Text("Preparar & Iniciar")
                                        }
                                    }
                                    IconButton(onClick = { onDeleteCampaign(camp.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Excluir campanha", tint = PirateCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = {
                    preparingCampaign = Campaign(
                        era = OnePieceCatalog.ERAS[1],
                        canonicalTiming = "Antes",
                        referenceEvent = OnePieceCatalog.REFERENCE_EVENTS[1]
                    )
                },
                containerColor = BountyGold,
                contentColor = GrandNavy,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("add_campaign_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Nova Campanha")
            }
        } else {
            CampaignPreparationView(
                initial = campaigns.firstOrNull { it.id == activePrep.id } ?: activePrep,
                characters = characters,
                aiBusy = aiBusy,
                onBack = { preparingCampaign = null },
                onInspectCharacter = { inspectCharacter = it },
                onEditBirthIsland = { editBirthIslandChar = it },
                onSaveDraft = { draft ->
                    onSaveCampaignDraft(draft) { savedId ->
                        preparingCampaign = draft.copy(id = savedId)
                    }
                },
                onStartAdventure = { readyCamp ->
                    if (readyCamp.id.isBlank()) {
                        onSaveCampaignDraft(readyCamp) { savedId ->
                            onStartAdventure(readyCamp.copy(id = savedId))
                        }
                    } else {
                        onSaveCampaignDraft(readyCamp) {
                            onStartAdventure(readyCamp)
                        }
                    }
                }
            )
        }
    }

    inspectCharacter?.let { char ->
        AlertDialog(
            onDismissRequest = { inspectCharacter = null },
            title = { Text("Conferência de Ficha") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WantedPosterCard(character = char)
                    Text("Ilha de Nascimento: ${char.birthIsland.ifBlank { "Não definida" }}")
                    Text("Akuma no Mi: ${char.devilFruit}")
                    Text("Haki: ${char.hakiTypes}")
                    Text("Estilo de Luta: ${char.fightingStyle.ifBlank { "-" }}")
                    Text("Sonhos: ${char.dreamsAndGoals.ifBlank { "-" }}")
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectCharacter = null }) {
                    Text("Fechar")
                }
            }
        )
    }

    editBirthIslandChar?.let { char ->
        var island by remember(char.id) { mutableStateOf(char.birthIsland) }
        AlertDialog(
            onDismissRequest = { editBirthIslandChar = null },
            title = { Text("Ilha de Nascimento de ${char.fullName}") },
            text = {
                DropdownSelector(
                    label = "Selecione ou digite a ilha",
                    selected = island,
                    options = OnePieceCatalog.ISLANDS.map { it.name },
                    allowFreeText = true,
                    onSelect = { island = it }
                )
            },
            confirmButton = {
                Button(
                    enabled = island.isNotBlank(),
                    onClick = {
                        onUpdateCharacterBirthIsland(
                            char.copy(
                                birthIsland = island,
                                homeIsland = char.homeIsland.ifBlank { island },
                                currentLocation = char.currentLocation.ifBlank { island }
                            )
                        )
                        editBirthIslandChar = null
                    }
                ) {
                    Text("Salvar Ilha")
                }
            },
            dismissButton = {
                TextButton(onClick = { editBirthIslandChar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun CampaignPreparationView(
    initial: Campaign,
    characters: List<CharacterSheet>,
    aiBusy: Boolean,
    onBack: () -> Unit,
    onInspectCharacter: (CharacterSheet) -> Unit,
    onEditBirthIsland: (CharacterSheet) -> Unit,
    onSaveDraft: (Campaign) -> Unit,
    onStartAdventure: (Campaign) -> Unit
) {
    var title by remember(initial.id) { mutableStateOf(initial.title) }
    var era by remember(initial.id) { mutableStateOf(initial.era) }
    var timing by remember(initial.id) { mutableStateOf(initial.canonicalTiming) }
    var refEvent by remember(initial.id) { mutableStateOf(initial.referenceEvent) }
    var extraInfo by remember(initial.id) { mutableStateOf(initial.extraScenarioInfo) }
    var selectedIds by remember(initial.id) { mutableStateOf(initial.participantIds.toSet()) }

    val selectedChars = characters.filter { selectedIds.contains(it.id) }
    val allParticipantsValid = selectedChars.isNotEmpty() && selectedChars.all { it.hasMandatorySetupFields }
    val canStartAdventure = title.isNotBlank() && era.isNotBlank() && timing.isNotBlank() && allParticipantsValid && !aiBusy

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
            Text(
                text = "Preparação da Campanha",
                style = MaterialTheme.typography.headlineSmall,
                color = BountyGold
            )
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Nome da Campanha *") },
            placeholder = { Text("Ex: A Ascensão dos Mares Azuis") },
            modifier = Modifier.fillMaxWidth().testTag("campaign_title_input")
        )

        DropdownSelector(
            label = "Período da História de One Piece *",
            selected = era,
            options = OnePieceCatalog.ERAS,
            onSelect = { era = it }
        )

        Text("Momento em relação a acontecimentos do anime/mangá *", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OnePieceCatalog.CANONICAL_TIMINGS.forEach { t ->
                FilterChip(
                    selected = timing == t,
                    onClick = { timing = t },
                    label = { Text(t) }
                )
            }
        }

        DropdownSelector(
            label = "Evento Canônico de Referência",
            selected = refEvent,
            options = OnePieceCatalog.REFERENCE_EVENTS,
            allowFreeText = true,
            onSelect = { refEvent = it }
        )

        OutlinedTextField(
            value = extraInfo,
            onValueChange = { extraInfo = it },
            label = { Text("Informações extras sobre o cenário") },
            placeholder = { Text("Ex: Os personagens não se conhecem ainda; foco em exploração e política da Marinha.") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Personagens Participantes (${selectedChars.size}) *", style = MaterialTheme.typography.titleMedium, color = BountyGold)
        if (characters.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = PirateCrimson.copy(alpha = 0.15f))) {
                Text(
                    text = "Você precisa cadastrar pelo menos 1 personagem na aba Personagens antes de iniciar.",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            characters.forEach { char ->
                val isChecked = selectedIds.contains(char.id)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (isChecked) BountyGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    selectedIds = if (checked) selectedIds + char.id else selectedIds - char.id
                                },
                                modifier = Modifier.testTag("select_char_checkbox_${char.id}")
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(char.fullName, style = MaterialTheme.typography.titleSmall)
                                Text("${char.race} • ${char.organization}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onInspectCharacter(char) }) {
                                Icon(Icons.Filled.Visibility, contentDescription = "Conferir ficha", tint = BountyGold)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (char.birthIsland.isNotBlank()) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = if (char.birthIsland.isNotBlank()) EmeraldVictory else PirateCrimson,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (char.birthIsland.isNotBlank()) "Nasceu em: ${char.birthIsland}" else "Ilha de nascimento obrigatória!",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TextButton(onClick = { onEditBirthIsland(char) }) {
                                Text("Definir Ilha")
                            }
                        }
                    }
                }
            }
        }

        val draft = initial.copy(
            title = title,
            era = era,
            canonicalTiming = timing,
            referenceEvent = refEvent,
            extraScenarioInfo = extraInfo,
            participantIds = selectedIds.toList(),
            activeCharacterId = selectedChars.firstOrNull()?.id ?: ""
        )

        OutlinedButton(
            onClick = { onSaveDraft(draft) },
            enabled = title.isNotBlank() && selectedIds.isNotEmpty() && !aiBusy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Save, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Salvar Rascunho de Preparação")
        }

        if (!canStartAdventure && !aiBusy) {
            Text(
                text = "Preencha o título, selecione ao menos 1 personagem e garanta que todos tenham ilha de nascimento definida para liberar o início.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Button(
            onClick = { onStartAdventure(draft) },
            enabled = canStartAdventure,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("start_adventure_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = PirateCrimson,
                contentColor = MaterialTheme.colorScheme.onTertiary
            )
        ) {
            if (aiBusy) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Gerando Abertura com IA...")
            } else {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("INICIAR AVENTURA", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
