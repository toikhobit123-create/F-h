package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.ui.screens.AdventureMapScreen
import com.example.ui.screens.AdventureSelectScreen
import com.example.ui.screens.CardDraftScreen
import com.example.ui.screens.ChampionDetailScreen
import com.example.ui.screens.CombatScreen
import com.example.ui.screens.HealerScreen
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.ItemChestScreen
import com.example.ui.screens.NarrativeEventScreen
import com.example.ui.screens.PowerDraftScreen
import com.example.ui.screens.ReinforcementScreen
import com.example.ui.screens.RunSummaryScreen
import com.example.ui.screens.SandboxItemLabScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PathOfChampionsTheme
import com.example.viewmodel.*

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels {
        GameViewModel.provideFactory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch(Dispatchers.IO) {
            CardCatalog.ensureLocalized(applicationContext)
        }
        setContent {
            PathOfChampionsTheme {
                PathOfChampionsApp(viewModel = viewModel)
            }
        }
        window.decorView.post {
            if (!isFinishing && !isDestroyed) {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    hide(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
    }
}

@Composable
fun PathOfChampionsApp(
    viewModel: GameViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        val isCombatScreen = uiState.screen is AppScreen.Combat
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isCombatScreen) Modifier else Modifier.padding(innerPadding))
        ) {
            when (val screen = uiState.screen) {
                AppScreen.HomeHub -> {
                    HomeHubScreen(
                        selectedChampionId = uiState.selectedChampionId,
                        legendProfile = uiState.legendProfile,
                        championLoadouts = uiState.championLoadouts,
                        savedRun = uiState.savedRun,
                        onSelectChampion = viewModel::selectChampion,
                        onUnlockChampion = viewModel::unlockChampion,
                        onOpenChampionDetail = viewModel::openChampionDetail,
                        onOpenAdventures = viewModel::openAdventureSelect,
                        onQuickBattle = viewModel::quickStartBattle,
                        onResumeRun = viewModel::resumeSavedRun,
                        onAbandonRun = viewModel::abandonSavedRun,
                        onGrantUnlimitedTestResources = viewModel::grantUnlimitedTestResources
                    )
                }

                is AppScreen.ChampionDetail -> {
                    val champion = CardCatalog.findChampionOrNull(screen.championId)
                        ?: CardCatalog.champions.firstOrNull()
                    val loadout = champion?.let { uiState.championLoadouts[it.id] }
                        ?: uiState.championLoadouts[screen.championId]
                    if (loadout != null) {
                        ChampionDetailScreen(
                            championId = screen.championId,
                            loadout = loadout,
                            ownedRelicIds = uiState.legendProfile.ownedRelicIds,
                            onUpgradeStar = viewModel::upgradeStarPower,
                            onUnlockConstellation = viewModel::unlockConstellationNode,
                            onEquipRelic = viewModel::equipRelic,
                            onSaveRelics = viewModel::saveEquippedRelics,
                            onCosmicForge = viewModel::cosmicForgeSlot,
                            onMaxChampionForTesting = viewModel::maxChampionForTesting,
                            onBack = viewModel::navigateHome
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateHome() }
                    }
                }

                AppScreen.AdventureSelect -> {
                    AdventureSelectScreen(
                        selectedChampionId = uiState.selectedChampionId,
                        completedAdventureIds = uiState.legendProfile.completedAdventureIds,
                        onStartAdventure = viewModel::startAdventure,
                        onBack = viewModel::navigateHome
                    )
                }

                AppScreen.AdventureMap -> {
                    val run = uiState.activeRun
                    if (run != null) {
                        AdventureMapScreen(
                            run = run,
                            isNodeAvailable = viewModel::isNodeAvailable,
                            onSelectNode = viewModel::selectMapNode,
                            onAbandonRun = viewModel::abandonSavedRun,
                            onBackHome = viewModel::navigateHome,
                            onOpenSandboxLab = viewModel::openSandboxItemLab
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateHome() }
                    }
                }

                AppScreen.Combat -> {
                    val combat = uiState.combatState
                    val run = uiState.activeRun
                    if (combat != null && run != null) {
                        CombatScreen(
                            combat = combat,
                            revivesRemaining = run.revivesRemaining,
                            onPlayCard = { cardId -> viewModel.playCard(cardId) },
                            onPlayTargetedCard = { cardId, targetId -> viewModel.playCard(cardId, targetId) },
                            onPlayCardWithReplacement = viewModel::playCard,
                            onChooseFollowerTransform = viewModel::chooseFollowerTransform,
                            onChooseHandCardToShuffle = viewModel::chooseHandCardToShuffle,
                            onChooseHandCardToBuff = viewModel::chooseHandCardToBuff,
                            onChoosePredictCard = viewModel::choosePredictCard,
                            onEnterAttack = viewModel::enterAttack,
                            onCancelAttack = viewModel::cancelAttack,
                            onToggleAttacker = viewModel::toggleAttacker,
                            onSelectChallengerAttacker = viewModel::selectChallengerAttacker,
                            onChallengeEnemyUnit = viewModel::challengeEnemyUnit,
                            onClearChallenge = viewModel::clearChallenge,
                            onDragBenchUnitToAttack = viewModel::dragBenchUnitToAttack,
                            onRemoveAttacker = viewModel::removeAttacker,
                            onCommitAttack = viewModel::commitAttack,
                            onSelectEnemyAttackerForBlock = viewModel::selectEnemyAttackerForBlock,
                            onAssignBlocker = viewModel::assignBlocker,
                            onRemoveBlocker = viewModel::removeBlocker,
                            onCommitBlock = viewModel::commitBlock,
                            onResolveStack = viewModel::resolveSpellStack,
                            onPassTurn = viewModel::passTurn,
                            onVictoryContinue = viewModel::finishCombatVictory,
                            onUseRevive = viewModel::useReviveAndRetry,
                            onAcceptDefeat = viewModel::acceptDefeat,
                            onAbandonRun = viewModel::abandonSavedRun
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateHome() }
                    }
                }

                AppScreen.CardDraft -> {
                    val run = uiState.activeRun
                    if (run != null) {
                        CardDraftScreen(
                            run = run,
                            offers = uiState.cardDraftOptions,
                            onPick = viewModel::pickCardReward,
                            onReroll = viewModel::rerollCardDraft,
                            onSkip = viewModel::skipCardDraft
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateHome() }
                    }
                }

                AppScreen.PowerDraft -> {
                    val run = uiState.activeRun
                    if (run != null) {
                        PowerDraftScreen(
                            run = run,
                            powers = uiState.powerDraftOptions,
                            onPick = viewModel::pickPowerReward,
                            onReroll = viewModel::rerollPowerDraft
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateHome() }
                    }
                }

                AppScreen.Shop -> {
                    val run = uiState.activeRun
                    if (run != null) {
                        ShopScreen(
                            run = run,
                            shopCards = uiState.shopCards,
                            shopItems = uiState.shopItems,
                            shopPower = uiState.shopPower,
                            pendingShopItemIndex = uiState.pendingShopItemIndex,
                            onBuyCard = viewModel::buyShopCard,
                            onSelectItem = viewModel::selectShopItemToAttach,
                            onAttachItemToCard = viewModel::attachPendingShopItemToDeckCard,
                            onBuyPower = viewModel::buyShopPower,
                            onLeave = viewModel::leaveShop
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateHome() }
                    }
                }

                AppScreen.Healer -> {
                    val run = uiState.activeRun
                    if (run != null) {
                        val activeNode = uiState.activeNodeIdInProgress?.let { activeId ->
                            AdventureCatalog.findAdventureOrNull(run.adventureId)?.mapNodes?.find { it.id == activeId }
                        }
                        HealerScreen(
                            run = run,
                            activeNode = activeNode,
                            onHeal = viewModel::healAtHealer,
                            onCutCard = viewModel::cutCardAtHealer
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateHome() }
                    }
                }

                AppScreen.Reinforcement -> {
                    val run = uiState.activeRun
                    if (run != null) {
                        ReinforcementScreen(
                            run = run,
                            packages = uiState.reinforcementOptions,
                            onPick = viewModel::pickReinforcementPackage
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateHome() }
                    }
                }

                AppScreen.ItemChest -> {
                    val run = uiState.activeRun
                    if (run != null) {
                        val activeNode = uiState.activeNodeIdInProgress?.let { activeId ->
                            AdventureCatalog.findAdventureOrNull(run.adventureId)?.mapNodes?.find { it.id == activeId }
                        }
                        val champOptions = if (activeNode?.isChampionItemNode == true || uiState.chestChampionItemOptions.isNotEmpty()) {
                            uiState.chestChampionItemOptions
                        } else emptyList()
                        ItemChestScreen(
                            run = run,
                            item = uiState.chestOfferedItem,
                            championItemOptions = champOptions,
                            onAttachToCard = viewModel::applyChestItemToCard,
                            onPickChampionItem = viewModel::applyChampionChestItem,
                            onSkipEmptyChest = viewModel::skipEmptyItemChest
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateHome() }
                    }
                }

                AppScreen.NarrativeEvent -> {
                    val run = uiState.activeRun
                    val event = uiState.narrativeEvent
                    if (run != null && event != null) {
                        NarrativeEventScreen(
                            run = run,
                            event = event,
                            onChooseOption = viewModel::chooseNarrativeOption
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateHome() }
                    }
                }

                AppScreen.SandboxItemLab -> {
                    val run = uiState.activeRun
                    if (run != null) {
                        SandboxItemLabScreen(
                            run = run,
                            isItemCompatible = viewModel::isItemCompatibleWithCard,
                            onAttachItem = viewModel::sandboxAttachItemToCard,
                            onRemoveItemAtIndex = viewModel::sandboxRemoveItemAtIndex,
                            onClearCardItems = viewModel::sandboxClearCardItems,
                            onAddCardToDeck = { cardId -> viewModel.sandboxAddCardToDeck(cardId) },
                            onRemoveCardFromDeck = viewModel::sandboxRemoveCardFromDeck,
                            onLaunchTestCombat = viewModel::sandboxLaunchTestCombat,
                            onBack = viewModel::closeSandboxItemLab
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateHome() }
                    }
                }

                AppScreen.RunSummary -> {
                    val summary = uiState.runRewardsSummary
                    if (summary != null) {
                        RunSummaryScreen(
                            summary = summary,
                            onDone = viewModel::navigateHome
                        )
                    } else {
                        LaunchedEffect(Unit) { viewModel.navigateHome() }
                    }
                }

            }
        }
    }
}
