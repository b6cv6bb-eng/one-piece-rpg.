package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Campaign
import com.example.model.CharacterSheet
import com.example.model.WorldNewsReport
import com.example.ui.components.EmptySeaState
import com.example.ui.components.WantedPosterCard
import com.example.ui.theme.BountyGold
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.GrandNavy
import com.example.ui.theme.InkSepia
import com.example.ui.theme.MutedInk
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.ParchmentCream

@Composable
fun NewsScreen(
    campaign: Campaign?,
    participants: List<CharacterSheet>,
    newsReports: List<WorldNewsReport>,
    aiBusy: Boolean,
    onGenerateWorldEventsEdition: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Jornal Econômico Mundial",
                        style = MaterialTheme.typography.headlineSmall,
                        color = BountyGold
                    )
                    Text(
                        text = "Motor de Eventos Mundiais • Repercussões dos jogadores, movimentos de Yonkou/Marinha e novos Cartazes de Procurado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (campaign != null && campaign.started) {
            item {
                Button(
                    onClick = onGenerateWorldEventsEdition,
                    enabled = !aiBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trigger_world_news_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BountyGold, contentColor = GrandNavy)
                ) {
                    if (aiBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = GrandNavy)
                        Spacer(Modifier.width(10.dp))
                        Text("News Coo em voo... Gerando Edição")
                    } else {
                        Icon(Icons.Filled.Public, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Avançar Relógio Mundial (Nova Edição News Coo)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Updated Wanted Posters Strip
        val wantedCharacters = participants.filter { it.bounty > 0L || it.organization == "Pirata" || it.organization == "Exército Revolucionário" }
        if (wantedCharacters.isNotEmpty()) {
            item {
                Text(
                    text = "Cartazes de Procurado Atuais",
                    style = MaterialTheme.typography.titleMedium,
                    color = BountyGold
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(wantedCharacters, key = { it.id }) { char ->
                        Box(modifier = Modifier.width(250.dp)) {
                            WantedPosterCard(character = char)
                        }
                    }
                }
            }
        }

        if (campaign == null || !campaign.started) {
            item {
                EmptySeaState(
                    title = "Jornal Aguardando Início da Campanha",
                    subtitle = "Assim que você iniciar uma campanha, o News Coo passará a entregar edições do Jornal Econômico Mundial."
                )
            }
        } else if (newsReports.isEmpty()) {
            item {
                EmptySeaState(
                    title = "Nenhuma Edição Publicada Ainda",
                    subtitle = "Realize ações marcantes na Aventura ou clique no botão acima para simular eventos globais do mundo de One Piece."
                )
            }
        } else {
            items(newsReports, key = { it.id }) { report ->
                WorldNewsPaperCard(report = report)
            }
        }
    }
}

@Composable
private fun WorldNewsPaperCard(report: WorldNewsReport) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, ParchmentBorder),
        colors = CardDefaults.cardColors(containerColor = ParchmentCream)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_wanted_parchment),
                contentDescription = "Papel do Jornal Econômico Mundial",
                contentScale = ContentScale.Crop,
                alpha = 0.32f,
                modifier = Modifier.matchParentSize()
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Newspaper, contentDescription = null, tint = InkSepia, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "WORLD ECONOMIC JOURNAL • #${report.editionNumber}",
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = InkSepia
                        )
                    }
                    Text(
                        text = "Dia ${report.worldDay} • ${report.region}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedInk
                    )
                }

                HorizontalDivider(color = InkSepia.copy(alpha = 0.4f))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = CrimsonDark, shape = RoundedCornerShape(4.dp)) {
                        Text(
                            text = report.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentCream,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (report.playerTriggered) {
                        Surface(color = InkSepia, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = "IMPACTO DOS JOGADORES",
                                style = MaterialTheme.typography.labelSmall,
                                color = BountyGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = report.headline,
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    color = InkSepia
                )
                if (report.subheadline.isNotBlank()) {
                    Text(
                        text = report.subheadline,
                        style = MaterialTheme.typography.titleSmall,
                        color = CrimsonDark
                    )
                }
                Text(
                    text = report.articleBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSepia
                )
                if (report.bountyUpdatesSummary.isNotBlank()) {
                    Surface(
                        color = InkSepia.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CrimsonDark.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "Recompensas Atualizadas: ${report.bountyUpdatesSummary}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonDark,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}
