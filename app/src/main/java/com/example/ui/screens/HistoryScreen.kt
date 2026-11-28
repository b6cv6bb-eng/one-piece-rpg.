package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.Campaign
import com.example.model.HistoryLogEntry
import com.example.ui.components.EmptySeaState
import com.example.ui.components.StatusPill
import com.example.ui.theme.BountyGold
import com.example.ui.theme.SeaTeal

@Composable
fun HistoryScreen(
    campaign: Campaign?,
    historyEntries: List<HistoryLogEntry>
) {
    var categoryFilter by remember { mutableStateOf("Todos") }
    var showMemoryLedger by remember { mutableStateOf(false) }

    val categories = listOf("Todos", "Escolha", "Combate", "Viagem", "Relacionamento", "Recompensa", "Evento Mundial")
    val filtered = remember(historyEntries, categoryFilter) {
        if (categoryFilter == "Todos") historyEntries
        else historyEntries.filter { it.category.equals(categoryFilter, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Diário de Bordo & Memória", style = MaterialTheme.typography.headlineSmall, color = BountyGold)
                    Text(
                        "Registro permanente de escolhas, combates, promessas e eventos canônicos vs. originais.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (campaign != null && campaign.memoryLedger.isNotBlank()) {
                    TextButton(onClick = { showMemoryLedger = !showMemoryLedger }) {
                        Text(if (showMemoryLedger) "Ocultar Memória" else "Ver Memória IA")
                    }
                }
            }
        }

        if (showMemoryLedger && campaign != null && campaign.memoryLedger.isNotBlank()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, SeaTeal)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Memória Persistente do Mestre", style = MaterialTheme.typography.titleSmall, color = SeaTeal)
                        Text(campaign.memoryLedger, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        if (campaign == null) {
            item {
                EmptySeaState(
                    title = "Nenhuma Campanha Ativa",
                    subtitle = "Selecione ou inicie uma campanha para consultar o histórico."
                )
            }
        } else if (filtered.isEmpty()) {
            item {
                EmptySeaState(
                    title = "Diário de Bordo em Branco",
                    subtitle = "Suas decisões, batalhas e marcos do mundo aparecerão aqui automaticamente."
                )
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Dia ${entry.worldDay} • Turno ${entry.turnNumber}",
                                style = MaterialTheme.typography.labelMedium,
                                color = BountyGold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(entry.category)
                                StatusPill(if (entry.canonicalEvent) "Canônico" else "Original")
                            }
                        }
                        Text(entry.title, style = MaterialTheme.typography.titleMedium)
                        if (entry.details.isNotBlank()) {
                            Text(entry.details, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (entry.involvedCharacters.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Envolvidos: ${entry.involvedCharacters.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
