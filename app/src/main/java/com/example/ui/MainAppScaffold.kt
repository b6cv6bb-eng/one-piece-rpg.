package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ai.AiDungeonMasterService
import com.example.data.RpgRepository
import com.example.data.StatusRepository
import com.example.firebase.signOut
import com.example.model.Campaign
import com.example.model.CharacterSheet
import com.example.ui.components.ErrorBannerCard
import com.example.ui.navigation.AppDestination
import com.example.ui.screens.AdventureScreen
import com.example.ui.screens.CampaignsScreen
import com.example.ui.screens.CharactersScreen
import com.example.ui.screens.CombatScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.RelationshipsScreen
import com.example.ui.screens.StatusScreen
import com.example.ui.screens.WorldMapScreen
import com.example.ui.theme.BountyGold
import com.example.ui.theme.DeepOcean
import com.example.ui.theme.GrandNavy
import com.example.ui.theme.PirateCrimson
import com.example.viewmodel.DataUiState
import com.example.viewmodel.GrandLineViewModel
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: GrandLineViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GrandLineViewModel(
                    repository = RpgRepository(db),
                    aiService = AiDungeonMasterService(),
                    currentUserId = currentUserId,
                    statusRepository = StatusRepository(db)
                )
            }
        }
    )

    val charactersState by viewModel.charactersState.collectAsStateWithLifecycle()
    val campaignsState by viewModel.campaignsState.collectAsStateWithLifecycle()
    val selectedCampaignId by viewModel.selectedCampaignId.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val relationshipsState by viewModel.relationshipsState.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val newsState by viewModel.newsState.collectAsStateWithLifecycle()
    val combatRecordsState by viewModel.combatRecordsState.collectAsStateWithLifecycle()
    val vitalsState by viewModel.vitalsState.collectAsStateWithLifecycle()
    val opponentPreviewState by viewModel.opponentPreviewState.collectAsStateWithLifecycle()
    val growthState by viewModel.growthState.collectAsStateWithLifecycle()
    val aiBusy by viewModel.aiBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()

    val characters = (charactersState as? DataUiState.Success)?.data ?: emptyList()
    val campaigns = (campaignsState as? DataUiState.Success)?.data ?: emptyList()
    val activeCampaign: Campaign? = campaigns.firstOrNull { it.id == selectedCampaignId }
    val participants: List<CharacterSheet> = if (activeCampaign != null) {
        characters.filter { activeCampaign.participantIds.contains(it.id) }
    } else emptyList()
    val activeCharacter = participants.firstOrNull { it.id == activeCampaign?.activeCharacterId }
        ?: participants.firstOrNull()

    val messages = (messagesState as? DataUiState.Success)?.data ?: emptyList()
    val relationships = (relationshipsState as? DataUiState.Success)?.data ?: emptyList()
    val history = (historyState as? DataUiState.Success)?.data ?: emptyList()
    val news = (newsState as? DataUiState.Success)?.data ?: emptyList()
    val combatRecords = (combatRecordsState as? DataUiState.Success)?.data ?: emptyList()
    val vitals = (vitalsState as? DataUiState.Success)?.data ?: emptyMap()
    val opponentPreview = (opponentPreviewState as? DataUiState.Success)?.data
    val growth = (growthState as? DataUiState.Success)?.data ?: emptyMap()
    val statusLoadError = listOf(combatRecordsState, vitalsState, opponentPreviewState, growthState)
        .filterIsInstance<DataUiState.Error>()
        .firstOrNull()?.message

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        val msg = feedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: AppDestination.HOME.route

    fun navigateTo(dest: AppDestination) {
        navController.navigate(dest.route) {
            launchSingleTop = true
            restoreState = true
        }
    }

    val primaryTabs = listOf(
        AppDestination.HOME to Icons.Filled.Home,
        AppDestination.ADVENTURE to Icons.Filled.AutoStories,
        AppDestination.CHARACTERS to Icons.Filled.Person,
        AppDestination.CAMPAIGNS to Icons.Filled.Flag,
        AppDestination.WORLD to Icons.Filled.Map
    )

    val secondarySubAreas = listOf(
        AppDestination.STATUS to Icons.Filled.Favorite,
        AppDestination.COMBAT to Icons.Filled.SportsMma,
        AppDestination.RELATIONSHIPS to Icons.Filled.Groups,
        AppDestination.HISTORY to Icons.AutoMirrored.Filled.MenuBook,
        AppDestination.NEWS to Icons.Filled.Newspaper
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    CenterAlignedTopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Explore,
                                    contentDescription = null,
                                    tint = BountyGold
                                )
                                Text(
                                    text = "  ${AppDestination.entries.firstOrNull { it.route == currentRoute }?.label ?: "Grand Line"}",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = DeepOcean,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    // Quick-access strip for Status, Combate, Relacionamentos, Histórico, Notícias on compact screens
                    if (!useRail) {
                        Surface(color = GrandNavy) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(secondarySubAreas) { (dest, icon) ->
                                    val selected = currentRoute == dest.route
                                    FilterChip(
                                        selected = selected,
                                        onClick = { navigateTo(dest) },
                                        label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                        leadingIcon = {
                                            if ((dest == AppDestination.COMBAT && activeCampaign?.combatActive == true) ||
                                                (dest == AppDestination.STATUS && opponentPreview?.active == true)
                                            ) {
                                                BadgedBox(badge = { Badge(containerColor = PirateCrimson) }) {
                                                    Icon(icon, contentDescription = null)
                                                }
                                            } else {
                                                Icon(icon, contentDescription = null)
                                            }
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BountyGold.copy(alpha = 0.25f),
                                            selectedLabelColor = BountyGold
                                        ),
                                        modifier = Modifier.testTag("subnav_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = DeepOcean) {
                        primaryTabs.forEach { (dest, icon) ->
                            NavigationBarItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateTo(dest) },
                                icon = { Icon(icon, contentDescription = dest.label) },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = DeepOcean,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        (primaryTabs + secondarySubAreas).forEach { (dest, icon) ->
                            NavigationRailItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateTo(dest) },
                                icon = { Icon(icon, contentDescription = dest.label) },
                                label = { Text(dest.label, maxLines = 1) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    // Surface any stream errors or action errors explicitly
                    val streamError = listOf(charactersState, campaignsState, messagesState, relationshipsState, historyState, newsState)
                        .filterIsInstance<DataUiState.Error>()
                        .firstOrNull()?.message

                    errorBanner?.let { msg ->
                        ErrorBannerCard(
                            message = msg,
                            onDismiss = { viewModel.clearError() },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    streamError?.let { msg ->
                        ErrorBannerCard(
                            message = msg,
                            onDismiss = {},
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    if (charactersState is DataUiState.Loading && campaignsState is DataUiState.Loading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = BountyGold)
                        }
                    } else {
                        NavHost(
                            navController = navController,
                            startDestination = AppDestination.HOME.route,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(AppDestination.HOME.route) {
                                HomeScreen(
                                    characters = characters,
                                    campaigns = campaigns,
                                    activeCampaign = activeCampaign,
                                    latestNews = news.firstOrNull(),
                                    onNavigate = { navigateTo(it) },
                                    onSelectCampaignAndPlay = { camp ->
                                        viewModel.selectCampaign(camp.id)
                                        navigateTo(AppDestination.ADVENTURE)
                                    },
                                    onSignOut = {
                                        signOut(credentialManager, scope)
                                    }
                                )
                            }
                            composable(AppDestination.CHARACTERS.route) {
                                CharactersScreen(
                                    characters = characters,
                                    onSaveCharacter = { sheet, cb -> viewModel.saveCharacter(sheet, cb) },
                                    onDeleteCharacter = { viewModel.deleteCharacter(it) }
                                )
                            }
                            composable(AppDestination.CAMPAIGNS.route) {
                                CampaignsScreen(
                                    campaigns = campaigns,
                                    characters = characters,
                                    selectedCampaignId = selectedCampaignId,
                                    aiBusy = aiBusy,
                                    onSelectCampaign = { viewModel.selectCampaign(it) },
                                    onSaveCampaignDraft = { draft, cb -> viewModel.saveCampaignDraft(draft, cb) },
                                    onUpdateCharacterBirthIsland = { viewModel.saveCharacter(it) },
                                    onStartAdventure = { camp ->
                                        viewModel.startAdventure(camp) {
                                            navigateTo(AppDestination.ADVENTURE)
                                        }
                                    },
                                    onOpenAdventure = { campId ->
                                        viewModel.selectCampaign(campId)
                                        navigateTo(AppDestination.ADVENTURE)
                                    },
                                    onDeleteCampaign = { viewModel.deleteCampaign(it) }
                                )
                            }
                            composable(AppDestination.WORLD.route) {
                                WorldMapScreen(characters = characters)
                            }
                            composable(AppDestination.ADVENTURE.route) {
                                AdventureScreen(
                                    campaign = activeCampaign,
                                    participants = participants,
                                    messages = messages,
                                    aiBusy = aiBusy,
                                    onSelectActiveCharacter = { charId ->
                                        activeCampaign?.let { viewModel.setActiveCharacter(it.id, charId) }
                                    },
                                    onSendAction = { action -> viewModel.sendPlayerAction(action, isCombatAction = false) },
                                    onOpenCombat = { navigateTo(AppDestination.COMBAT) },
                                    onGoToCampaigns = { navigateTo(AppDestination.CAMPAIGNS) }
                                )
                            }
                            composable(AppDestination.STATUS.route) {
                                StatusScreen(
                                    campaign = activeCampaign,
                                    participants = participants,
                                    vitals = vitals,
                                    growth = growth,
                                    combatRecords = combatRecords,
                                    opponentPreview = opponentPreview,
                                    loadError = statusLoadError
                                )
                            }
                            composable(AppDestination.COMBAT.route) {
                                CombatScreen(
                                    campaign = activeCampaign,
                                    activeCharacter = activeCharacter,
                                    aiBusy = aiBusy,
                                    onSendCombatAction = { move -> viewModel.sendPlayerAction(move, isCombatAction = true) },
                                    onBackToAdventure = { navigateTo(AppDestination.ADVENTURE) }
                                )
                            }
                            composable(AppDestination.RELATIONSHIPS.route) {
                                RelationshipsScreen(
                                    campaign = activeCampaign,
                                    relationships = relationships,
                                    onAddManualRelationship = { s, t, type, aff, sum ->
                                        viewModel.saveManualRelationship(s, t, type, aff, sum)
                                    },
                                    onDeleteRelationship = { viewModel.deleteRelationship(it) }
                                )
                            }
                            composable(AppDestination.HISTORY.route) {
                                HistoryScreen(
                                    campaign = activeCampaign,
                                    historyEntries = history
                                )
                            }
                            composable(AppDestination.NEWS.route) {
                                NewsScreen(
                                    campaign = activeCampaign,
                                    participants = participants,
                                    newsReports = news,
                                    aiBusy = aiBusy,
                                    onGenerateWorldEventsEdition = { viewModel.triggerWorldEventsEngine() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
