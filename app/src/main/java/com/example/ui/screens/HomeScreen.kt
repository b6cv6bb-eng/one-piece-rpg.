package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Campaign
import com.example.model.CharacterSheet
import com.example.model.WorldNewsReport
import com.example.ui.components.StatusPill
import com.example.ui.components.formatBerries
import com.example.ui.navigation.AppDestination
import com.example.ui.theme.BountyGold
import com.example.ui.theme.GrandNavy
import com.example.ui.theme.PirateCrimson
import com.example.ui.theme.SeaTeal

@Composable
fun HomeScreen(
    characters: List<CharacterSheet>,
    campaigns: List<Campaign>,
    activeCampaign: Campaign?,
    latestNews: WorldNewsReport?,
    onNavigate: (AppDestination) -> Unit,
    onSelectCampaignAndPlay: (Campaign) -> Unit,
    onSignOut: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_grand_line_hero),
                        contentDescription = "Banner da Grand Line",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        GrandNavy.copy(alpha = 0.25f),
                                        GrandNavy.copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sair da conta",
                            tint = Color.White
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "GRAND LINE RPG",
                            style = MaterialTheme.typography.headlineMedium,
                            color = BountyGold
                        )
                        Text(
                            text = "Simulador narrativo canônico com IA Mestre & Jornal Econômico Mundial",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onNavigate(AppDestination.CHARACTERS) },
                                modifier = Modifier.testTag("home_create_char_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = BountyGold, contentColor = GrandNavy)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Personagem")
                            }
                            FilledTonalButton(
                                onClick = { onNavigate(AppDestination.CAMPAIGNS) },
                                modifier = Modifier.testTag("home_campaigns_button")
                            ) {
                                Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Campanhas")
                            }
                        }
                    }
                }
            }
        }

        // Active Campaign Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BountyGold.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Campanha em Destaque",
                            style = MaterialTheme.typography.titleMedium,
                            color = BountyGold
                        )
                        if (activeCampaign != null) {
                            StatusPill(if (activeCampaign.started) "Em Curso • Dia ${activeCampaign.worldDay}" else "Em Preparação")
                        }
                    }

                    if (activeCampaign == null) {
                        Text(
                            text = "Nenhuma campanha criada ainda. Cadastre seus personagens e configure sua campanha antes de clicar em INICIAR AVENTURA.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = { onNavigate(AppDestination.CAMPAIGNS) }) {
                            Text("Preparar Primeira Campanha")
                        }
                    } else {
                        Text(
                            text = activeCampaign.title,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${activeCampaign.era} • ${activeCampaign.canonicalTiming}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (activeCampaign.lastSummary.isNotBlank()) {
                            Text(
                                text = activeCampaign.lastSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    if (activeCampaign.started) {
                                        onSelectCampaignAndPlay(activeCampaign)
                                    } else {
                                        onNavigate(AppDestination.CAMPAIGNS)
                                    }
                                },
                                modifier = Modifier.testTag("home_continue_campaign_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (activeCampaign.started) "Continuar Aventura" else "Ir para Preparação")
                            }
                            if (activeCampaign.combatActive) {
                                Button(
                                    onClick = { onNavigate(AppDestination.COMBAT) },
                                    colors = ButtonDefaults.buttonColors(containerColor = PirateCrimson)
                                ) {
                                    Icon(Icons.Filled.SportsMma, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Combate!")
                                }
                            }
                        }
                    }
                }
            }
        }

        // All 9 Areas Quick Navigation Grid
        item {
            Text(
                text = "Áreas do Mundo",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            val quickLinks = listOf(
                Triple("Personagens", "${characters.size} fichas", Icons.Filled.Person to AppDestination.CHARACTERS),
                Triple("Campanhas", "${campaigns.size} histórias", Icons.Filled.Flag to AppDestination.CAMPAIGNS),
                Triple("Mundo", "Mapa e Ilhas", Icons.Filled.Map to AppDestination.WORLD),
                Triple("Aventura", "Mestre de RPG", Icons.Filled.AutoStories to AppDestination.ADVENTURE),
                Triple("Combate", "Arena Tática", Icons.Filled.SportsMma to AppDestination.COMBAT),
                Triple("Relacionamentos", "Laços e Rivais", Icons.Filled.Groups to AppDestination.RELATIONSHIPS),
                Triple("Histórico", "Diário de Bordo", Icons.AutoMirrored.Filled.MenuBook to AppDestination.HISTORY),
                Triple("Notícias", "Jornal Mundial", Icons.Filled.Newspaper to AppDestination.NEWS)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                quickLinks.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (title, subtitle, iconAndDest) ->
                            QuickAreaTile(
                                title = title,
                                subtitle = subtitle,
                                icon = iconAndDest.first,
                                onClick = { onNavigate(iconAndDest.second) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Latest World Economic News Teaser
        if (latestNews != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(AppDestination.NEWS) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, SeaTeal.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "JORNAL ECONÔMICO MUNDIAL • EDIÇÃO #${latestNews.editionNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BountyGold
                        )
                        Text(
                            text = latestNews.headline,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = latestNews.articleBody,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Character Bounties Strip
        if (characters.isNotEmpty()) {
            item {
                Text(
                    text = "Fichas Registradas",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(characters, key = { it.id }) { char ->
                        Surface(
                            modifier = Modifier
                                .width(200.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onNavigate(AppDestination.CHARACTERS) },
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(char.fullName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${char.race} • ${char.organization}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (char.bounty > 0L) formatBerries(char.bounty) else "Sem recompensa",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BountyGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAreaTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("quick_area_${title.lowercase()}"),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = BountyGold,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}
