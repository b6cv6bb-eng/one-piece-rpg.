package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.CharacterSheet
import com.example.model.OnePieceCatalog
import com.example.ui.components.AttributeBar
import com.example.ui.components.EmptySeaState
import com.example.ui.components.StatusPill
import com.example.ui.components.WantedPosterCard
import com.example.ui.components.formatBerries
import com.example.ui.theme.BountyGold
import com.example.ui.theme.PirateCrimson
import com.example.ui.theme.SeaTeal

private enum class CharSubMode { LIST, DETAIL, EDIT }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharactersScreen(
    characters: List<CharacterSheet>,
    onSaveCharacter: (CharacterSheet, (String) -> Unit) -> Unit,
    onDeleteCharacter: (String) -> Unit
) {
    var mode by remember { mutableStateOf(CharSubMode.LIST) }
    var selectedCharId by remember { mutableStateOf<String?>(null) }
    var editingDraft by remember { mutableStateOf(CharacterSheet()) }
    var showDeleteConfirm by remember { mutableStateOf<CharacterSheet?>(null) }

    val selectedChar = characters.firstOrNull { it.id == selectedCharId }

    BackHandler(enabled = mode != CharSubMode.LIST) {
        mode = if (mode == CharSubMode.EDIT && selectedChar != null) CharSubMode.DETAIL else CharSubMode.LIST
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (mode) {
            CharSubMode.LIST -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "Fichas de Personagens",
                            style = MaterialTheme.typography.headlineSmall,
                            color = BountyGold
                        )
                        Text(
                            text = "Crie piratas, marinheiros, revolucionários ou caçadores. Todas as fichas ficam salvas permanentemente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (characters.isEmpty()) {
                        item {
                            EmptySeaState(
                                title = "Nenhum personagem criado",
                                subtitle = "Toque no botão + abaixo para criar a primeira ficha completa do seu universo One Piece."
                            )
                        }
                    } else {
                        items(characters, key = { it.id }) { char ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedCharId = char.id
                                        mode = CharSubMode.DETAIL
                                    }
                                    .testTag("character_card_${char.id}"),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(char.fullName, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${char.race} • ${char.organization}" +
                                                    if (char.crewName.isNotBlank()) " (${char.crewName})" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusPill(char.status)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = SeaTeal, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = char.currentLocation.ifBlank { char.birthIsland.ifBlank { "Sem ilha definida" } },
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Text(
                                            text = if (char.bounty > 0L) formatBerries(char.bounty) else "฿ 0",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BountyGold
                                        )
                                    }
                                    if (!char.hasMandatorySetupFields) {
                                        Text(
                                            text = "⚠ Faltam dados obrigatórios (ex.: ilha de nascimento) para iniciar campanha.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PirateCrimson
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                FloatingActionButton(
                    onClick = {
                        editingDraft = CharacterSheet()
                        mode = CharSubMode.EDIT
                    },
                    containerColor = BountyGold,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(18.dp)
                        .testTag("add_character_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Criar personagem")
                }
            }

            CharSubMode.DETAIL -> {
                val char = selectedChar
                if (char == null) {
                    mode = CharSubMode.LIST
                } else {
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
                                IconButton(onClick = { mode = CharSubMode.LIST }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                                }
                                Text(char.fullName, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        editingDraft = char
                                        mode = CharSubMode.EDIT
                                    },
                                    modifier = Modifier.testTag("edit_character_button")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Editar ficha", tint = BountyGold)
                                }
                                IconButton(onClick = { showDeleteConfirm = char }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Excluir ficha", tint = PirateCrimson)
                                }
                            }
                        }

                        item { WantedPosterCard(character = char) }

                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Identidade & Origem", style = MaterialTheme.typography.titleMedium, color = BountyGold)
                                    DetailRow("Idade / Gênero", "${char.age.ifBlank { "-" }} • ${char.gender.ifBlank { "-" }}")
                                    DetailRow("Raça / Organização", "${char.race} • ${char.organization}")
                                    DetailRow("Tripulação", char.crewName.ifBlank { "Sem tripulação" })
                                    DetailRow("Ilha de Nascimento", char.birthIsland.ifBlank { "Não definida" })
                                    DetailRow("Ilha onde Cresceu", char.homeIsland.ifBlank { "Não definida" })
                                    DetailRow("Localização Atual", char.currentLocation.ifBlank { char.birthIsland.ifBlank { "-" } })
                                    DetailRow("Aparência", char.appearance.ifBlank { "-" })
                                    DetailRow("Personalidade", char.personality.ifBlank { "-" })
                                    DetailRow("Sonhos & Objetivos", char.dreamsAndGoals.ifBlank { "-" })
                                    DetailRow("História & Passado", char.backstory.ifBlank { "-" })
                                }
                            }
                        }

                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Poderes & Atributos (${char.powerTier})", style = MaterialTheme.typography.titleMedium, color = BountyGold)
                                    DetailRow("Akuma no Mi", char.devilFruit.ifBlank { "Nenhuma" })
                                    DetailRow("Tipos de Haki", char.hakiTypes.ifBlank { "Nenhum" })
                                    DetailRow("Estilo de Luta", char.fightingStyle.ifBlank { "-" })
                                    DetailRow("Armas e Equipamentos", char.weaponsAndGear.ifBlank { "-" })
                                    DetailRow("Habilidades", char.skillsSummary.ifBlank { "-" })
                                    AttributeBar("Saúde / Condição (${char.status})", char.healthPercent, SeaTeal)
                                    AttributeBar("Força Física", char.strength)
                                    AttributeBar("Velocidade", char.speed)
                                    AttributeBar("Resistência", char.endurance)
                                    AttributeBar("Inteligência", char.intelligence)
                                    AttributeBar("Experiência de Batalha", char.battleExperience)
                                }
                            }
                        }

                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Inventário, Conquistas & Histórico de Recompensa", style = MaterialTheme.typography.titleMedium, color = BountyGold)
                                    DetailRow("Relacionamentos", char.relationshipsSummary.ifBlank { "Gerenciados na aba Relacionamentos" })
                                    Text("Inventário:", style = MaterialTheme.typography.labelLarge)
                                    if (char.inventory.isEmpty()) {
                                        Text("Vazio", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            char.inventory.forEach { item -> AssistChip(onClick = {}, label = { Text(item) }) }
                                        }
                                    }
                                    Text("Conquistas & Acontecimentos:", style = MaterialTheme.typography.labelLarge)
                                    if (char.achievements.isEmpty()) {
                                        Text("Nenhuma conquista registrada ainda.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        char.achievements.forEach { ach ->
                                            Text("• $ach", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    if (char.bountyHistory.isNotEmpty()) {
                                        Text("Histórico de Recompensas:", style = MaterialTheme.typography.labelLarge)
                                        char.bountyHistory.forEach { bh ->
                                            Text("• $bh", style = MaterialTheme.typography.bodySmall, color = BountyGold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            CharSubMode.EDIT -> {
                CharacterEditorForm(
                    initial = editingDraft,
                    onCancel = {
                        mode = if (editingDraft.id.isNotBlank()) CharSubMode.DETAIL else CharSubMode.LIST
                    },
                    onSave = { saved ->
                        onSaveCharacter(saved) { newId ->
                            selectedCharId = newId
                            mode = CharSubMode.DETAIL
                        }
                    }
                )
            }
        }
    }

    showDeleteConfirm?.let { target ->
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = null },
            title = { Text("Excluir ${target.fullName}?") },
            text = { Text("A ficha será apagada permanentemente.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteCharacter(target.id)
                    showDeleteConfirm = null
                    mode = CharSubMode.LIST
                }) {
                    Text("Excluir", color = PirateCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CharacterEditorForm(
    initial: CharacterSheet,
    onCancel: () -> Unit,
    onSave: (CharacterSheet) -> Unit
) {
    var firstName by remember(initial.id) { mutableStateOf(initial.firstName) }
    var lastName by remember(initial.id) { mutableStateOf(initial.lastName) }
    var age by remember(initial.id) { mutableStateOf(initial.age) }
    var gender by remember(initial.id) { mutableStateOf(initial.gender) }
    var appearance by remember(initial.id) { mutableStateOf(initial.appearance) }
    var personality by remember(initial.id) { mutableStateOf(initial.personality) }
    var backstory by remember(initial.id) { mutableStateOf(initial.backstory) }
    var birthIsland by remember(initial.id) { mutableStateOf(initial.birthIsland) }
    var homeIsland by remember(initial.id) { mutableStateOf(initial.homeIsland) }
    var currentLocation by remember(initial.id) { mutableStateOf(initial.currentLocation) }
    var race by remember(initial.id) { mutableStateOf(initial.race.ifBlank { OnePieceCatalog.RACES.first() }) }
    var organization by remember(initial.id) { mutableStateOf(initial.organization.ifBlank { OnePieceCatalog.ORGANIZATIONS.first() }) }
    var crewName by remember(initial.id) { mutableStateOf(initial.crewName) }
    var devilFruit by remember(initial.id) { mutableStateOf(initial.devilFruit) }
    var hakiTypes by remember(initial.id) { mutableStateOf(initial.hakiTypes.ifBlank { OnePieceCatalog.HAKI_OPTIONS.first() }) }
    var fightingStyle by remember(initial.id) { mutableStateOf(initial.fightingStyle) }
    var weaponsAndGear by remember(initial.id) { mutableStateOf(initial.weaponsAndGear) }
    var bountyText by remember(initial.id) { mutableStateOf(initial.bounty.toString()) }
    var wantedTitle by remember(initial.id) { mutableStateOf(initial.wantedTitle) }
    var powerTier by remember(initial.id) { mutableStateOf(initial.powerTier) }
    var skillsSummary by remember(initial.id) { mutableStateOf(initial.skillsSummary) }
    var strength by remember(initial.id) { mutableLongStateOf(initial.strength) }
    var speed by remember(initial.id) { mutableLongStateOf(initial.speed) }
    var endurance by remember(initial.id) { mutableLongStateOf(initial.endurance) }
    var intelligence by remember(initial.id) { mutableLongStateOf(initial.intelligence) }
    var battleExp by remember(initial.id) { mutableLongStateOf(initial.battleExperience) }
    var dreamsAndGoals by remember(initial.id) { mutableStateOf(initial.dreamsAndGoals) }
    var relationshipsSummary by remember(initial.id) { mutableStateOf(initial.relationshipsSummary) }
    var inventoryText by remember(initial.id) { mutableStateOf(initial.inventory.joinToString(", ")) }
    var achievementsText by remember(initial.id) { mutableStateOf(initial.achievements.joinToString("; ")) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cancelar")
            }
            Text(
                text = if (initial.id.isBlank()) "Novo Personagem" else "Editar ${initial.fullName}",
                style = MaterialTheme.typography.headlineSmall,
                color = BountyGold
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = firstName,
                onValueChange = { firstName = it },
                label = { Text("Nome *") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("char_first_name_input")
            )
            OutlinedTextField(
                value = lastName,
                onValueChange = { lastName = it },
                label = { Text("Sobrenome") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = age, onValueChange = { age = it }, label = { Text("Idade") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = gender, onValueChange = { gender = it }, label = { Text("Gênero") }, singleLine = true, modifier = Modifier.weight(1f))
        }

        DropdownSelector(
            label = "Raça *",
            selected = race,
            options = OnePieceCatalog.RACES,
            onSelect = { race = it }
        )
        DropdownSelector(
            label = "Organização *",
            selected = organization,
            options = OnePieceCatalog.ORGANIZATIONS,
            onSelect = { organization = it }
        )
        OutlinedTextField(value = crewName, onValueChange = { crewName = it }, label = { Text("Tripulação / Divisão") }, modifier = Modifier.fillMaxWidth())

        DropdownSelector(
            label = "Ilha onde nasceu *",
            selected = birthIsland,
            options = OnePieceCatalog.ISLANDS.map { it.name },
            allowFreeText = true,
            onSelect = { birthIsland = it }
        )
        OutlinedTextField(value = homeIsland, onValueChange = { homeIsland = it }, label = { Text("Ilha onde cresceu") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = currentLocation, onValueChange = { currentLocation = it }, label = { Text("Localização atual") }, modifier = Modifier.fillMaxWidth())

        OutlinedTextField(value = appearance, onValueChange = { appearance = it }, label = { Text("Aparência física") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = personality, onValueChange = { personality = it }, label = { Text("Personalidade") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = backstory, onValueChange = { backstory = it }, label = { Text("História e passado") }, minLines = 3, modifier = Modifier.fillMaxWidth())

        OutlinedTextField(value = devilFruit, onValueChange = { devilFruit = it }, label = { Text("Akuma no Mi (nome e tipo)") }, modifier = Modifier.fillMaxWidth())
        DropdownSelector(
            label = "Tipos de Haki",
            selected = hakiTypes,
            options = OnePieceCatalog.HAKI_OPTIONS,
            allowFreeText = true,
            onSelect = { hakiTypes = it }
        )
        OutlinedTextField(value = fightingStyle, onValueChange = { fightingStyle = it }, label = { Text("Estilo de luta") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = weaponsAndGear, onValueChange = { weaponsAndGear = it }, label = { Text("Armas e equipamentos") }, modifier = Modifier.fillMaxWidth())

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = bountyText,
                onValueChange = { bountyText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Recompensa (Berries)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(value = wantedTitle, onValueChange = { wantedTitle = it }, label = { Text("Alcunha") }, modifier = Modifier.weight(1f))
        }

        OutlinedTextField(value = powerTier, onValueChange = { powerTier = it }, label = { Text("Nível de força (ex: Novato, Supernova)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = skillsSummary, onValueChange = { skillsSummary = it }, label = { Text("Habilidades e técnicas") }, minLines = 2, modifier = Modifier.fillMaxWidth())

        StatSlider("Força Física", strength) { strength = it }
        StatSlider("Velocidade", speed) { speed = it }
        StatSlider("Resistência", endurance) { endurance = it }
        StatSlider("Inteligência", intelligence) { intelligence = it }
        StatSlider("Experiência de Batalha", battleExp) { battleExp = it }

        OutlinedTextField(value = dreamsAndGoals, onValueChange = { dreamsAndGoals = it }, label = { Text("Sonhos e objetivos") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = relationshipsSummary, onValueChange = { relationshipsSummary = it }, label = { Text("Notas de relacionamentos") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = inventoryText, onValueChange = { inventoryText = it }, label = { Text("Inventário (separado por vírgula)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = achievementsText, onValueChange = { achievementsText = it }, label = { Text("Conquistas (separado por ponto e vírgula)") }, modifier = Modifier.fillMaxWidth())

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text("Cancelar")
            }
            Button(
                onClick = {
                    val sheet = initial.copy(
                        firstName = firstName,
                        lastName = lastName,
                        age = age,
                        gender = gender,
                        appearance = appearance,
                        personality = personality,
                        backstory = backstory,
                        birthIsland = birthIsland,
                        homeIsland = homeIsland.ifBlank { birthIsland },
                        currentLocation = currentLocation.ifBlank { homeIsland.ifBlank { birthIsland } },
                        race = race,
                        organization = organization,
                        crewName = crewName,
                        devilFruit = devilFruit.ifBlank { "Nenhuma" },
                        hakiTypes = hakiTypes.ifBlank { "Nenhum" },
                        fightingStyle = fightingStyle,
                        weaponsAndGear = weaponsAndGear,
                        bounty = bountyText.toLongOrNull() ?: 0L,
                        wantedTitle = wantedTitle,
                        powerTier = powerTier.ifBlank { "Novato" },
                        skillsSummary = skillsSummary,
                        strength = strength,
                        speed = speed,
                        endurance = endurance,
                        intelligence = intelligence,
                        battleExperience = battleExp,
                        dreamsAndGoals = dreamsAndGoals,
                        relationshipsSummary = relationshipsSummary,
                        inventory = inventoryText.split(",").map { it.trim() }.filter { it.isNotBlank() },
                        achievements = achievementsText.split(";").map { it.trim() }.filter { it.isNotBlank() }
                    )
                    onSave(sheet)
                },
                enabled = firstName.isNotBlank(),
                modifier = Modifier.weight(1f).testTag("save_character_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Salvar Ficha")
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun StatSlider(label: String, value: Long, onChange: (Long) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("$value/100", style = MaterialTheme.typography.labelMedium, color = BountyGold)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toLong().coerceIn(1L, 100L)) },
            valueRange = 1f..100f
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelector(
    label: String,
    selected: String,
    options: List<String>,
    allowFreeText: Boolean = false,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = { if (allowFreeText) onSelect(it) },
            readOnly = !allowFreeText,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}
