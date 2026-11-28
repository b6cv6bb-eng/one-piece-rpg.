package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonPinCircle
import androidx.compose.material.icons.filled.Sailing
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CharacterSheet
import com.example.model.IslandInfo
import com.example.model.OnePieceCatalog
import com.example.ui.theme.BountyGold
import com.example.ui.theme.GrandNavy
import com.example.ui.theme.PirateCrimson
import com.example.ui.theme.SeaTeal
import kotlin.math.roundToInt

@Composable
fun WorldMapScreen(
    characters: List<CharacterSheet>
) {
    var selectedRegion by remember { mutableStateOf("Todos os Mares") }
    var selectedIsland by remember { mutableStateOf<IslandInfo>(OnePieceCatalog.ISLANDS.first()) }

    val filteredIslands = remember(selectedRegion) {
        if (selectedRegion == "Todos os Mares") OnePieceCatalog.ISLANDS
        else OnePieceCatalog.ISLANDS.filter { it.region == selectedRegion }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Mapa do Mundo de One Piece", style = MaterialTheme.typography.headlineSmall, color = BountyGold)
            Text(
                "Explore os Quatro Blues, a Red Line, o Paraíso e o Novo Mundo. Personagens em mares distintos seguem rotas geográficas reais.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Interactive Sea Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, BountyGold.copy(alpha = 0.55f))
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                ) {
                    val widthPx = constraints.maxWidth.toFloat()
                    val heightPx = constraints.maxHeight.toFloat()

                    Image(
                        painter = painterResource(id = R.drawable.img_world_map_chart),
                        contentDescription = "Carta Náutica de One Piece",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    filteredIslands.forEach { island ->
                        val hasPlayerHere = characters.any {
                            it.currentLocation.contains(island.name.substringBefore(" ("), ignoreCase = true) ||
                                (it.currentLocation.isBlank() && it.birthIsland.contains(island.name.substringBefore(" ("), ignoreCase = true))
                        }
                        val isSelected = island.name == selectedIsland.name
                        val pinColor = when {
                            hasPlayerHere -> PirateCrimson
                            isSelected -> BountyGold
                            else -> SeaTeal
                        }
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = (island.mapX * widthPx - 14f).roundToInt(),
                                        y = (island.mapY * heightPx - 14f).roundToInt()
                                    )
                                }
                                .size(if (isSelected || hasPlayerHere) 26.dp else 18.dp)
                                .clip(CircleShape)
                                .background(pinColor)
                                .border(2.dp, GrandNavy, CircleShape)
                                .clickable { selectedIsland = island }
                                .testTag("map_pin_${island.name}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (hasPlayerHere) {
                                Icon(
                                    imageVector = Icons.Filled.Sailing,
                                    contentDescription = "Personagem nesta ilha",
                                    tint = MaterialTheme.colorScheme.onTertiary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selected Island Detail Card
        item {
            val charsHere = characters.filter {
                val loc = it.currentLocation.ifBlank { it.birthIsland }
                loc.contains(selectedIsland.name.substringBefore(" ("), ignoreCase = true)
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BountyGold.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = BountyGold)
                        Spacer(Modifier.width(6.dp))
                        Text(selectedIsland.name, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "${selectedIsland.region} • Perigo: ${selectedIsland.dangerLevel} • Log Pose: ${selectedIsland.logPoseDays}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SeaTeal
                    )
                    Text("Controle: ${selectedIsland.control} | Clima: ${selectedIsland.climate}", style = MaterialTheme.typography.bodySmall)
                    Text(selectedIsland.description, style = MaterialTheme.typography.bodyMedium)
                    if (charsHere.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.PersonPinCircle, contentDescription = null, tint = PirateCrimson, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Personagens presentes: ${charsHere.joinToString { it.fullName }}",
                                style = MaterialTheme.typography.labelLarge,
                                color = BountyGold
                            )
                        }
                    }
                }
            }
        }

        // Region Filters
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(OnePieceCatalog.REGIONS) { region ->
                    FilterChip(
                        selected = selectedRegion == region,
                        onClick = { selectedRegion = region },
                        label = { Text(region) }
                    )
                }
            }
        }

        // Island Directory
        items(filteredIslands, key = { it.name }) { island ->
            val charsHere = characters.filter {
                val loc = it.currentLocation.ifBlank { it.birthIsland }
                loc.contains(island.name.substringBefore(" ("), ignoreCase = true)
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { selectedIsland = island },
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (selectedIsland.name == island.name) BountyGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(island.name, style = MaterialTheme.typography.titleSmall)
                        Text("${island.region} • ${island.control}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (charsHere.isNotEmpty()) {
                            Text(
                                "Aqui: ${charsHere.joinToString { it.firstName }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PirateCrimson
                            )
                        }
                    }
                    Text(island.dangerLevel, style = MaterialTheme.typography.labelMedium, color = BountyGold)
                }
            }
        }
    }
}
