package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GamePanel
import com.example.ui.CreateHeroOverlay
import com.example.ui.GameHudOverlay
import com.example.ui.GamePanelOverlay
import com.example.ui.GlGameView
import com.example.ui.MainMenuOverlay
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val screen by viewModel.screen.collectAsStateWithLifecycle()
                val heroes by viewModel.allHeroes.collectAsStateWithLifecycle()
                val activeHero by viewModel.activeHero.collectAsStateWithLifecycle()
                val stats by viewModel.stats.collectAsStateWithLifecycle()
                val inventory by viewModel.inventory.collectAsStateWithLifecycle()
                val quests by viewModel.quests.collectAsStateWithLifecycle()
                val openPanel by viewModel.openPanel.collectAsStateWithLifecycle()
                val hudSnapshot by viewModel.hudSnapshot.collectAsStateWithLifecycle()
                val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
                val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
                val quickSlots by viewModel.quickSlots.collectAsStateWithLifecycle()
                val pendingAssignSlot by viewModel.pendingAssignSlot.collectAsStateWithLifecycle()
                val craftSkills by viewModel.craftSkills.collectAsStateWithLifecycle()
                val activeNpcQuestId by viewModel.activeNpcQuestId.collectAsStateWithLifecycle()
                val activeNpcName by viewModel.activeNpcName.collectAsStateWithLifecycle()
                val isPickaxeEquipped by viewModel.isPickaxeEquipped.collectAsStateWithLifecycle()

                Box(modifier = Modifier.fillMaxSize()) {
                    // Live 3D OpenGL World always running behind menus & HUD!
                    GlGameView(
                        simulation = viewModel.simulation,
                        onHudSnapshot = viewModel::onHudSnapshotFromGl,
                        modifier = Modifier.fillMaxSize()
                    )

                    when (screen) {
                        AppScreen.MAIN_MENU -> {
                            MainMenuOverlay(
                                savedHeroes = heroes,
                                onContinueHero = viewModel::continueHero,
                                onCreateHeroClick = viewModel::openCreateHero,
                                onDeleteHero = viewModel::deleteHero
                            )
                        }
                        AppScreen.CREATE_HERO -> {
                            CreateHeroOverlay(
                                onBack = viewModel::returnToMainMenu,
                                onConfirmCreate = viewModel::createAndPlayHero
                            )
                        }
                        AppScreen.PLAYING -> {
                            activeHero?.let { hero ->
                                GameHudOverlay(
                                    hero = hero,
                                    stats = stats,
                                    snapshot = hudSnapshot,
                                    isMuted = isMuted,
                                    toastMessage = toastMessage,
                                    onJoystickMove = { x, y ->
                                        viewModel.simulation.moveInputX = x
                                        viewModel.simulation.moveInputY = y
                                    },
                                    onAttackClick = { viewModel.simulation.triggerBasicAttack() },
                                    onSkillClick = { viewModel.simulation.triggerSkill(it) },
                                    onCycleTarget = { viewModel.simulation.cycleTarget() },
                                    onToggleAutoHunt = viewModel::toggleAutoHunt,
                                    onToggleMount = viewModel::toggleMount,
                                    onOpenPanel = viewModel::setPanel,
                                    onInteractNpc = viewModel::interactWithNearbyNpc,
                                    onEnterPortal = { viewModel.simulation.enterNearbyPortal() },
                                    onToggleMute = viewModel::toggleMute,
                                    onReturnToMenu = viewModel::returnToMainMenu,
                                    onRespawn = viewModel::respawnHero,
                                    inventory = inventory,
                                    quickSlots = quickSlots,
                                    onQuickSlotClick = viewModel::useQuickSlot,
                                    onQuickSlotLongClick = viewModel::clearQuickSlot,
                                    onHarvestHerb = viewModel::harvestNearbyHerb,
                                    onMineCrystal = viewModel::mineNearbyCrystal,
                                    onCollectLoot = viewModel::collectLootDrop,
                                    isPickaxeEquipped = isPickaxeEquipped,
                                    onTillFarmPlot = viewModel::tillFarmPlot,
                                    onPlantSeed = viewModel::plantSeed,
                                    onHarvestFarmPlot = viewModel::harvestFarmPlot,
                                    onOpenSeedShop = { viewModel.setPanel(GamePanel.SEED_SHOP) }
                                )

                                if (openPanel != GamePanel.NONE) {
                                    GamePanelOverlay(
                                        panel = openPanel,
                                        hero = hero,
                                        stats = stats,
                                        inventory = inventory,
                                        quests = quests,
                                        onClose = viewModel::closePanel,
                                        onEquipItem = viewModel::equipItem,
                                        onSellItem = viewModel::sellItem,
                                        onAcceptQuest = viewModel::acceptQuest,
                                        onClaimQuest = viewModel::claimQuest,
                                        onUpgradeSkill = viewModel::upgradeSkill,
                                        onBuyShopItem = viewModel::buyShopItem,
                                        onEnhanceWeapon = viewModel::enhanceEquippedWeapon,
                                        onTravelToZone = viewModel::travelToZone,
                                        currentDungeonFloor = hudSnapshot.currentDungeonFloor,
                                        quickSlots = quickSlots,
                                        pendingAssignSlot = pendingAssignSlot,
                                        onAssignQuickSlot = viewModel::assignQuickSlot,
                                        onUsePotion = viewModel::usePotionByTemplateId,
                                        onBuyTieredPotion = viewModel::buyTieredPotion,
                                        craftSkills = craftSkills,
                                        onCraftAlchemyPotion = viewModel::craftAlchemyPotion,
                                        onBuyForgeMaterial = viewModel::buyForgeMaterial,
                                        onCraftForgeMaterial = viewModel::craftForgeMaterial,
                                        onEnhanceEquippedItem = viewModel::enhanceEquippedItem,
                                        activeNpcQuestId = activeNpcQuestId,
                                        activeNpcName = activeNpcName,
                                        isPickaxeEquipped = isPickaxeEquipped,
                                        onToggleEquipPickaxe = viewModel::toggleEquipPickaxe,
                                        onBuySeed = viewModel::buySeed,
                                        onSellCrop = { cropId -> viewModel.sellFarmCrop(cropId, sellAll = true) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onPause() {
        viewModel.savePositionNow()
        super.onPause()
    }
}
