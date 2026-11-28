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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.model.Campaign
import com.example.model.OnePieceCatalog
import com.example.model.RelationshipEntry
import com.example.ui.components.EmptySeaState
import com.example.ui.components.StatusPill
import com.example.ui.theme.BountyGold
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.GrandNavy
import com.example.ui.theme.PirateCrimson
import com.example.ui.theme.SeaTeal

@Composable
fun RelationshipsScreen(
    campaign: Campaign?,
    relationships: List<RelationshipEntry>,
    onAddManualRelationship: (String, String, String, Long, String) -> Unit,
    onDeleteRelationship: (String) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("Todos") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(relationships, selectedFilter) {
        if (selectedFilter == "Todos") relationships
        else relationships.filter { it.relationType.equals(selectedFilter, ignoreCase = true) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Relacionamentos & Vínculos", style = MaterialTheme.typography.headlineSmall, color = BountyGold)
                Text(
                    "Amizades, rivalidades, alianças, tripulação, traições e inimigos formados durante a campanha.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                val filters = listOf("Todos") + OnePieceCatalog.RELATION_TYPES
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filters) { f ->
                        FilterChip(
                            selected = selectedFilter == f,
                            onClick = { selectedFilter = f },
                            label = { Text(f) }
                        )
                    }
                }
            }

            if (campaign == null) {
                item {
                    EmptySeaState(
                        title = "Nenhuma Campanha Selecionada",
                        subtitle = "Crie ou selecione uma campanha para acompanhar os relacionamentos."
                    )
                }
            } else if (filtered.isEmpty()) {
                item {
                    EmptySeaState(
                        title = "Nenhum vínculo registrado ainda",
                        subtitle = "Conforme os personagens interagem com outros jogadores ou NPCs, a IA registra automaticamente os laços aqui."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { rel ->
                    val barColor = when {
                        rel.affinity >= 35 -> EmeraldVictory
                        rel.affinity <= -25 -> PirateCrimson
                        else -> SeaTeal
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, barColor.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${rel.sourceName} ↔ ${rel.targetName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(rel.relationType)
                                IconButton(onClick = { onDeleteRelationship(rel.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remover vínculo", tint = PirateCrimson)
                                }
                            }
                            if (rel.summary.isNotBlank()) {
                                Text(rel.summary, style = MaterialTheme.typography.bodyMedium)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Afinidade", style = MaterialTheme.typography.labelSmall)
                                Text("${rel.affinity}", style = MaterialTheme.typography.labelSmall, color = barColor)
                            }
                            LinearProgressIndicator(
                                progress = { ((rel.affinity + 100L) / 200f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                                color = barColor
                            )
                        }
                    }
                }
            }
        }

        if (campaign != null) {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = BountyGold,
                contentColor = GrandNavy,
                modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Registrar vínculo")
            }
        }
    }

    if (showAddDialog) {
        var source by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(OnePieceCatalog.RELATION_TYPES.first()) }
        var affinity by remember { mutableLongStateOf(20L) }
        var summary by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Novo Relacionamento") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text("Personagem 1") })
                    OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Personagem 2 / NPC") })
                    DropdownSelector(
                        label = "Tipo de relação",
                        selected = type,
                        options = OnePieceCatalog.RELATION_TYPES,
                        onSelect = { type = it }
                    )
                    Text("Afinidade: $affinity")
                    Slider(
                        value = affinity.toFloat(),
                        onValueChange = { affinity = it.toLong() },
                        valueRange = -100f..100f
                    )
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Contexto / Promessa / Motivo") })
                }
            },
            confirmButton = {
                Button(
                    enabled = source.isNotBlank() && target.isNotBlank(),
                    onClick = {
                        onAddManualRelationship(source, target, type, affinity, summary)
                        showAddDialog = false
                    }
                ) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
