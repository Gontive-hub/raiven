package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.local.HeroSave
import com.example.data.local.InventoryItem
import com.example.data.local.QuestProgressEntity
import com.example.game.AlchemyRecipe
import com.example.game.CraftSkillId
import com.example.game.CraftSkillProgress
import com.example.game.EquipSlot
import com.example.game.ItemRarity
import com.example.game.MiningAndSmithingCatalog
import com.example.game.PotionCatalog
import com.example.game.QUICK_SLOT_COUNT
import com.example.game.ZoneId
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.CrimsonHp
import com.example.ui.theme.HudNight
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ComputedStats
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val FRAME_ASPECT = 496f / 1054f
private const val TAB_WIDTH_FRAC = 0.1552f
private const val BAG_PAGE_SIZE = 16
private const val BAG_PAGE_COUNT = 4

enum class InventoryFrameTab(val index: Int, val iconRes: Int, val tag: String) {
    BAG(0, R.drawable.inv_tab_bag, "inv_tab_bag"),
    COMBAT(1, R.drawable.inv_tab_swords, "inv_tab_combat"),
    SKILLS(2, R.drawable.inv_tab_skills, "inv_tab_skills"),
    QUESTS(3, R.drawable.inv_tab_quests, "inv_tab_quests"),
    ALCHEMY(4, R.drawable.inv_tab_bag, "inv_tab_alchemy"),
    CRAFTS(5, R.drawable.inv_tab_skills, "inv_tab_crafts")
}

private val RIGHT_RAIL_TABS = listOf(
    InventoryFrameTab.BAG,
    InventoryFrameTab.COMBAT,
    InventoryFrameTab.SKILLS,
    InventoryFrameTab.QUESTS
)

private data class FracRect(val left: Float, val top: Float, val w: Float, val h: Float)

// Measured pixel-accurately from inv_frame_main.jpg (496 x 1054)
private val SLOT_RECT_HELM = FracRect(0.4194f, 0.0712f, 0.1552f, 0.0731f)
private val SLOT_RECT_WEAPON = FracRect(0.1573f, 0.1954f, 0.1492f, 0.1176f)
private val SLOT_RECT_ARMOR = FracRect(0.4194f, 0.2353f, 0.1552f, 0.0731f)
private val SLOT_RECT_RING = FracRect(0.2016f, 0.3321f, 0.1391f, 0.0636f)
private val LOCKED_DECO_SLOTS = listOf(
    FracRect(0.2016f, 0.1129f, 0.1391f, 0.0636f), // secondary helm
    FracRect(0.6532f, 0.1129f, 0.1391f, 0.0636f), // extra ring
    FracRect(0.6875f, 0.1954f, 0.1492f, 0.1176f), // shield
    FracRect(0.4194f, 0.3748f, 0.1552f, 0.0731f), // boots
    FracRect(0.6532f, 0.3321f, 0.1391f, 0.0636f)  // extra ring 2
)

private val BAG_COL_X = floatArrayOf(0.1149f, 0.3206f, 0.5262f, 0.7339f)
private val BAG_COL_W = floatArrayOf(0.1472f, 0.1492f, 0.1492f, 0.1472f)
private val BAG_ROW_Y = floatArrayOf(0.5114f, 0.6072f, 0.7030f, 0.7979f)
private val BAG_ROW_H = floatArrayOf(0.0693f, 0.0693f, 0.0693f, 0.0702f)
private val BAG_GRID_BOUNDS = FracRect(0.1149f, 0.5114f, 0.7661f, 0.3567f)
private val PAPER_DOLL_BOUNDS = FracRect(0.0927f, 0.0626f, 0.8145f, 0.4004f)

private val ARROW_PREV_RECT = FracRect(0.1048f, 0.8861f, 0.1815f, 0.0465f)
private val ARROW_NEXT_RECT = FracRect(0.7097f, 0.8861f, 0.1815f, 0.0465f)
private val PAGE_DOT_RECTS = listOf(
    FracRect(0.3528f, 0.8966f, 0.0565f, 0.0266f),
    FracRect(0.4294f, 0.8966f, 0.0565f, 0.0266f),
    FracRect(0.5060f, 0.8966f, 0.0565f, 0.0266f),
    FracRect(0.5827f, 0.8966f, 0.0565f, 0.0266f)
)
private val GOLD_BAR_RECT = FracRect(0.4153f, 0.9564f, 0.2379f, 0.0304f)
private val BLANK_TOP_RECT = FracRect(0.0927f, 0.0626f, 0.8145f, 0.4004f)
private val BLANK_BOTTOM_RECT = FracRect(0.0927f, 0.4972f, 0.8145f, 0.4345f)

private fun slotVector(slot: EquipSlot): ImageVector = when (slot) {
    EquipSlot.WEAPON -> Icons.Default.AutoAwesome
    EquipSlot.ARMOR -> Icons.Default.Security
    EquipSlot.HELM -> Icons.Default.MilitaryTech
    EquipSlot.RING -> Icons.Default.Diamond
}

@Composable
fun OrnateInventoryOverlay(
    initialTab: InventoryFrameTab,
    hero: HeroSave,
    stats: ComputedStats,
    inventory: List<InventoryItem>,
    quests: List<QuestProgressEntity>,
    onClose: () -> Unit,
    onEquipItem: (InventoryItem) -> Unit,
    onSellItem: (InventoryItem) -> Unit,
    onAcceptQuest: (String) -> Unit,
    onClaimQuest: (String) -> Unit,
    onUpgradeSkill: (Int) -> Unit,
    onEnhanceWeapon: () -> Unit,
    onTravelToZone: (ZoneId) -> Unit,
    quickSlots: List<String?> = List(QUICK_SLOT_COUNT) { null },
    pendingAssignSlot: Int? = null,
    onAssignQuickSlot: (Int, String?) -> Unit = { _, _ -> },
    onUsePotion: (String) -> Unit = {},
    craftSkills: Map<CraftSkillId, CraftSkillProgress> = emptyMap(),
    onCraftAlchemyPotion: (AlchemyRecipe) -> Unit = {},
    isPickaxeEquipped: Boolean = false,
    onToggleEquipPickaxe: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var currentPage by remember { mutableIntStateOf(0) }
    var selectedItem by remember(inventory) { mutableStateOf<InventoryItem?>(null) }
    var infoBanner by remember { mutableStateOf<String?>(null) }
    val lockedMsg = stringResource(R.string.inv_slot_locked)

    val equippedBySlot = remember(inventory) {
        inventory.filter { it.isEquipped }.associateBy { EquipSlot.fromId(it.slotId) }
    }
    val bagItems = remember(inventory) {
        inventory.filter { !it.isEquipped }
    }

    // Drag-and-drop state
    var draggedItem by remember { mutableStateOf<InventoryItem?>(null) }
    var dragFingerRoot by remember { mutableStateOf(Offset.Zero) }
    var frameRootTopLeft by remember { mutableStateOf(Offset.Zero) }
    var paperDollDropRect by remember { mutableStateOf(Rect.Zero) }
    var bagDropRect by remember { mutableStateOf(Rect.Zero) }
    val slotDropRects = remember { mutableStateMapOf<EquipSlot, Rect>() }
    val quickSlotDropRects = remember { mutableStateMapOf<Int, Rect>() }
    val density = LocalDensity.current

    fun finishDrag() {
        val item = draggedItem
        val pos = dragFingerRoot
        if (item != null) {
            if (item.isPotionItem()) {
                val droppedQuickIdx = quickSlotDropRects.entries.firstOrNull { it.value.contains(pos) }?.key
                if (droppedQuickIdx != null) {
                    onAssignQuickSlot(droppedQuickIdx, item.templateId)
                    selectedItem = null
                    infoBanner = null
                }
            } else if (!item.isHerbItem() && !item.isMaterialItem()) {
                val targetSlot = EquipSlot.fromId(item.slotId)
                val slotRect = slotDropRects[targetSlot]
                if (!item.isEquipped) {
                    if (slotRect?.contains(pos) == true || paperDollDropRect.contains(pos)) {
                        onEquipItem(item)
                        selectedItem = item.copy(isEquipped = true)
                        infoBanner = null
                    }
                } else if (bagDropRect.contains(pos)) {
                    onEquipItem(item)
                    selectedItem = item.copy(isEquipped = false)
                    infoBanner = null
                }
            }
        }
        draggedItem = null
        dragFingerRoot = Offset.Zero
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xD408080A))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val isSkillsTab = activeTab == InventoryFrameTab.SKILLS
            val isAlchemyTab = activeTab == InventoryFrameTab.ALCHEMY
            val isCraftsTab = activeTab == InventoryFrameTab.CRAFTS
            val alchemyProg = craftSkills[CraftSkillId.ALCHEMY] ?: CraftSkillProgress()

            if (isCraftsTab) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {},
                    contentAlignment = Alignment.Center
                ) {
                    OrnateCraftsPanel(
                        craftSkills = craftSkills,
                        onOpenAlchemy = { activeTab = InventoryFrameTab.ALCHEMY },
                        onOpenBag = { activeTab = InventoryFrameTab.BAG },
                        onClose = { activeTab = InventoryFrameTab.BAG },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                return@BoxWithConstraints
            }

            if (isAlchemyTab) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Top Quick Switcher inside the Bag page (Bag | Alchemy | Crafts)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BagSubTabPill(
                                label = "الحقيبة",
                                icon = Icons.Default.Security,
                                active = false,
                                accent = BronzeBorderBright,
                                tag = "subtab_bag"
                            ) { activeTab = InventoryFrameTab.BAG }
                            BagSubTabPill(
                                label = "الخيمياء (م.${alchemyProg.level})",
                                icon = Icons.Default.Science,
                                active = true,
                                accent = Color(0xFF4ADE80),
                                tag = "subtab_alchemy"
                            ) { activeTab = InventoryFrameTab.ALCHEMY }
                            BagSubTabPill(
                                label = "الحرفة",
                                icon = Icons.Default.Build,
                                active = false,
                                accent = SunGoldBright,
                                tag = "subtab_crafts"
                            ) { activeTab = InventoryFrameTab.CRAFTS }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        AlchemyOverlay(
                            hero = hero,
                            inventory = inventory,
                            alchemyProgress = alchemyProg,
                            embeddedInBag = true,
                            onCraft = onCraftAlchemyPotion,
                            onClose = { activeTab = InventoryFrameTab.BAG }
                        )
                    }
                }
                return@BoxWithConstraints
            }

            val activeAspect = if (isSkillsTab) SKILLS_FRAME_ASPECT else FRAME_ASPECT
            val leftRailW = 58.dp
            val totalWidthFactor = 1f + TAB_WIDTH_FRAC + 0.03f
            val maxFrameH = (maxHeight - 10.dp).coerceAtLeast(260.dp)
            val maxWFromH = maxFrameH * activeAspect
            val maxWFromW = (maxWidth - leftRailW - 14.dp).coerceAtLeast(160.dp) / totalWidthFactor
            val frameW = minOf(maxWFromH, maxWFromW)
            val frameH = frameW / activeAspect
            val tabW = (frameW * TAB_WIDTH_FRAC).coerceIn(38.dp, 58.dp)

            // Force LTR for the outer shell so Left=Alchemy/Crafts and Right=Ornate Tabs+QuickSlots stay pinned symmetrically
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .width(leftRailW + frameW + tabW + 8.dp)
                        .height(frameH)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    // Left-side ornate shortcut buttons inside the Bag overlay for Alchemy & Crafts
                    Column(
                        modifier = Modifier
                            .absoluteOffset(x = 0.dp, y = frameH * 0.14f)
                            .width(leftRailW - 2.dp)
                            .zIndex(11f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BagSideShortcutButton(
                            label = "الخيمياء",
                            badge = "م.${alchemyProg.level}",
                            icon = Icons.Default.Science,
                            accent = Color(0xFF4ADE80),
                            tag = "inv_open_alchemy_btn",
                            onClick = {
                                activeTab = InventoryFrameTab.ALCHEMY
                                selectedItem = null
                                infoBanner = null
                            }
                        )
                        BagSideShortcutButton(
                            label = "الحرفة",
                            badge = "${CraftSkillId.entries.size}",
                            icon = Icons.Default.Build,
                            accent = SunGoldBright,
                            tag = "inv_open_crafts_btn",
                            onClick = {
                                activeTab = InventoryFrameTab.CRAFTS
                                selectedItem = null
                                infoBanner = null
                            }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .absoluteOffset(x = leftRailW + 4.dp, y = 0.dp)
                            .width(frameW + tabW + 4.dp)
                            .height(frameH)
                    ) {
                    if (isSkillsTab) {
                        OrnateSkillsUpgradePanel(
                            hero = hero,
                            panelW = frameW,
                            panelH = frameH,
                            onUpgradeSkill = onUpgradeSkill,
                            onClose = onClose,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .zIndex(5f)
                        )
                    } else {
                    // Main ornate stone & bronze frame
                    Box(
                        modifier = Modifier
                            .width(frameW)
                            .height(frameH)
                            .align(Alignment.TopStart)
                            .onGloballyPositioned { frameRootTopLeft = it.boundsInRoot().topLeft }
                    ) {
                        val bgRes = if (activeTab == InventoryFrameTab.BAG) {
                            R.drawable.inv_frame_main
                        } else {
                            R.drawable.inv_frame_blank
                        }
                        Image(
                            painter = painterResource(id = bgRes),
                            contentDescription = stringResource(R.string.inv_title),
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Close button tucked cleanly at top-left bronze corner
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .zIndex(12f)
                                .testTag("close_panel_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xDD1A1713))
                                    .border(1.3.dp, BronzeBorderBright, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(R.string.btn_close),
                                    tint = BronzeText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Content Layer: keep positionedFrac strictly in physical LTR coords matching the image pixel map,
                        // and apply RTL strictly inside text/content sections.
                        when (activeTab) {
                            InventoryFrameTab.BAG -> {
                                BagTabOverlay(
                                    frameW = frameW,
                                    frameH = frameH,
                                    equippedBySlot = equippedBySlot,
                                    bagItems = bagItems,
                                    currentPage = currentPage,
                                    selectedItem = selectedItem,
                                    draggedItem = draggedItem,
                                    dragFingerRoot = dragFingerRoot,
                                    slotDropRects = slotDropRects,
                                    isPickaxeEquipped = isPickaxeEquipped,
                                    onPaperDollPositioned = { paperDollDropRect = it },
                                    onBagPositioned = { bagDropRect = it },
                                    onSlotPositioned = { s, r -> slotDropRects[s] = r },
                                    onSelectItem = { item ->
                                        infoBanner = null
                                        if (item != null && item.isPotionItem() && pendingAssignSlot != null) {
                                            onAssignQuickSlot(pendingAssignSlot, item.templateId)
                                            selectedItem = null
                                        } else if (item != null && !item.isPotionItem() && !item.isHerbItem() && !item.isMaterialItem() && selectedItem?.id == item.id) {
                                            // Double tap equips/unequips gear immediately!
                                            onEquipItem(item)
                                            selectedItem = item.copy(isEquipped = !item.isEquipped)
                                        } else {
                                            selectedItem = item
                                        }
                                    },
                                    onLockedTap = {
                                        selectedItem = null
                                        infoBanner = lockedMsg
                                    },
                                    onPageChange = { currentPage = it.coerceIn(0, BAG_PAGE_COUNT - 1) },
                                    onDragStart = { item, origin ->
                                        draggedItem = item
                                        dragFingerRoot = origin
                                        selectedItem = item
                                        infoBanner = null
                                    },
                                    onDragDelta = { dragFingerRoot += it },
                                    onDragEnd = { finishDrag() }
                                )
                            }
                            InventoryFrameTab.COMBAT -> {
                                Box(modifier = Modifier.positionedFrac(frameW, frameH, BLANK_TOP_RECT)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        OrnateCombatTopSection(hero = hero, stats = stats)
                                    }
                                }
                                Box(modifier = Modifier.positionedFrac(frameW, frameH, BLANK_BOTTOM_RECT)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        OrnateCombatBottomSection(
                                            hero = hero,
                                            inventory = inventory,
                                            onEnhanceWeapon = onEnhanceWeapon
                                        )
                                    }
                                }
                            }
                            InventoryFrameTab.SKILLS -> {
                                Box(modifier = Modifier.positionedFrac(frameW, frameH, BLANK_TOP_RECT)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        OrnateSkillsTopSection(hero = hero)
                                    }
                                }
                                Box(modifier = Modifier.positionedFrac(frameW, frameH, BLANK_BOTTOM_RECT)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        OrnateSkillsBottomSection(hero = hero, onUpgradeSkill = onUpgradeSkill)
                                    }
                                }
                            }
                            InventoryFrameTab.QUESTS -> {
                                Box(modifier = Modifier.positionedFrac(frameW, frameH, BLANK_TOP_RECT)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        OrnateQuestsTopSection(hero = hero, quests = quests)
                                    }
                                }
                                Box(modifier = Modifier.positionedFrac(frameW, frameH, BLANK_BOTTOM_RECT)) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        OrnateQuestsBottomSection(
                                            quests = quests,
                                            onAcceptQuest = onAcceptQuest,
                                            onClaimQuest = onClaimQuest,
                                            onTravelToZone = onTravelToZone
                                        )
                                    }
                                }
                            }
                            InventoryFrameTab.ALCHEMY, InventoryFrameTab.CRAFTS -> Unit
                        }

                        // Always-synced Gold Counter inside the bottom ornate bronze coin frame
                        Box(
                            modifier = Modifier.positionedFrac(frameW, frameH, GOLD_BAR_RECT),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${hero.gold}",
                                color = SunGoldBright,
                                fontSize = (frameW.value * 0.044f).coerceIn(11f, 16f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }

                        // Floating Selected Item Action Sheet (only inside Bag tab when user taps an item or locked slot)
                        val selItem = selectedItem
                        if (activeTab == InventoryFrameTab.BAG && (selItem != null || infoBanner != null)) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(horizontal = frameW * 0.085f, vertical = frameH * 0.052f)
                                        .zIndex(15f)
                                ) {
                                    if (selItem != null) {
                                        if (selItem.isPotionItem()) {
                                            PotionQuickActionCard(
                                                item = selItem,
                                                quickSlots = quickSlots,
                                                pendingAssignSlot = pendingAssignSlot,
                                                onUse = {
                                                    onUsePotion(selItem.templateId)
                                                },
                                                onAssignToSlot = { idx ->
                                                    onAssignQuickSlot(idx, selItem.templateId)
                                                },
                                                onSell = {
                                                    onSellItem(selItem)
                                                    if (selItem.atkBonus <= 1) selectedItem = null
                                                },
                                                onDismiss = { selectedItem = null }
                                            )
                                        } else if (selItem.isHerbItem() || selItem.isMaterialItem()) {
                                            MaterialQuickActionCard(
                                                item = selItem,
                                                isPickaxeEquipped = isPickaxeEquipped,
                                                onToggleEquipPickaxe = onToggleEquipPickaxe,
                                                onOpenAlchemy = {
                                                    selectedItem = null
                                                    activeTab = InventoryFrameTab.ALCHEMY
                                                },
                                                onSell = {
                                                    onSellItem(selItem)
                                                    if (selItem.atkBonus <= 1) selectedItem = null
                                                },
                                                onDismiss = { selectedItem = null }
                                            )
                                        } else {
                                            ItemQuickActionCard(
                                                item = selItem,
                                                onEquipToggle = {
                                                    onEquipItem(selItem)
                                                    selectedItem = selItem.copy(isEquipped = !selItem.isEquipped)
                                                },
                                                onSell = {
                                                    onSellItem(selItem)
                                                    selectedItem = null
                                                },
                                                onDismiss = { selectedItem = null }
                                            )
                                        }
                                    } else if (infoBanner != null) {
                                        Surface(
                                            color = StoneCardElevated,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, BronzeBorder),
                                            modifier = Modifier.clickable { infoBanner = null }
                                        ) {
                                            Text(
                                                text = infoBanner ?: "",
                                                color = BronzeText,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Floating drag ghost preview following finger
                        val ghost = draggedItem
                        if (ghost != null) {
                            val ghostRarity = ItemRarity.fromId(ghost.rarityId)
                            val ghostPotionRes = if (ghost.isPotionItem()) potionDrawableRes(ghost.templateId) else null
                            val halfPx = with(density) { 24.dp.toPx() }
                            val relX = (dragFingerRoot.x - frameRootTopLeft.x - halfPx).roundToInt()
                            val relY = (dragFingerRoot.y - frameRootTopLeft.y - halfPx).roundToInt()
                            Box(
                                modifier = Modifier
                                    .zIndex(20f)
                                    .absoluteOffset { IntOffset(relX, relY) }
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xEE1E1A15))
                                    .border(2.dp, if (ghostPotionRes != null) SunGoldBright else ghostRarity.color, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (ghostPotionRes != null) {
                                    Image(
                                        painter = painterResource(id = ghostPotionRes),
                                        contentDescription = ghost.nameAr,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(34.dp)
                                    )
                                } else {
                                    val ghostSlot = EquipSlot.fromId(ghost.slotId)
                                    Icon(
                                        slotVector(ghostSlot),
                                        contentDescription = ghost.nameAr,
                                        tint = ghostRarity.color,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }
                    }
                    }

                    // 4 Right-Side Ornate Vertical Tabs (Backpack, Crossed Swords, Shield+Fist+Star Abilities, Scroll Quests)
                    val tabTops = if (isSkillsTab) {
                        floatArrayOf(0.140f, 0.255f, 0.370f, 0.485f)
                    } else {
                        floatArrayOf(0.1025f, 0.1926f, 0.2837f, 0.3748f)
                    }
                    val tabHeights = if (isSkillsTab) {
                        floatArrayOf(0.095f, 0.095f, 0.095f, 0.095f)
                    } else {
                        floatArrayOf(0.0759f, 0.0769f, 0.0759f, 0.0759f)
                    }
                    RIGHT_RAIL_TABS.forEach { tab ->
                        val isActive = activeTab == tab
                        val popOffset = if (isActive) 3.dp else 0.dp
                        val scale by animateFloatAsState(if (isActive) 1.04f else 1f, label = "tabScale")
                        val glowColor by animateColorAsState(
                            targetValue = if (isActive) Color(0xFFFFB74D) else Color.Transparent,
                            label = "tabGlow"
                        )
                        val showSkillDot = tab == InventoryFrameTab.SKILLS && hero.skillPoints > 0

                        Box(
                            modifier = Modifier
                                .absoluteOffset(x = frameW - 1.dp + popOffset, y = frameH * tabTops[tab.index])
                                .width(tabW)
                                .height(frameH * tabHeights[tab.index])
                                .scale(scale)
                                .zIndex(if (isActive) 10f else 2f)
                                .clickable {
                                    activeTab = tab
                                    selectedItem = null
                                    infoBanner = null
                                }
                                .testTag(tab.tag)
                        ) {
                            Image(
                                painter = painterResource(id = tab.iconRes),
                                contentDescription = when (tab) {
                                    InventoryFrameTab.BAG -> stringResource(R.string.inv_tab_bag)
                                    InventoryFrameTab.COMBAT -> stringResource(R.string.inv_tab_combat)
                                    InventoryFrameTab.SKILLS -> stringResource(R.string.inv_tab_skills)
                                    InventoryFrameTab.QUESTS -> stringResource(R.string.inv_tab_quests)
                                    InventoryFrameTab.ALCHEMY -> "الخيمياء"
                                    InventoryFrameTab.CRAFTS -> "الحرفة"
                                },
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )
                            // Mute baked amber glow on tab 0 when inactive, illuminate active tab identically!
                            if (!isActive) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(if (tab == InventoryFrameTab.BAG) Color(0x781A1815) else Color(0x380E0C0A))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0x44FFAE42), Color(0x22FFD27D), Color(0x00000000))
                                            )
                                        )
                                        .border(2.dp, glowColor, RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                                )
                            }
                            if (showSkillDot) {
                                Surface(
                                    color = SunGoldBright,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, HudNight),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 2.dp, end = 2.dp)
                                        .size(16.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${hero.skillPoints}",
                                            color = HudNight,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6 Compact Ornate Quick-Slot Shortcut Frames stacked directly under the 4 right-side tabs
                    if (!isSkillsTab) {
                    val qsTopStart = frameH * 0.478f
                    val qsAvailH = (frameH * 0.46f).coerceAtLeast(150.dp)
                    val isDraggingPotion = draggedItem?.isPotionItem() == true
                    val qsSize = ((qsAvailH / QUICK_SLOT_COUNT.toFloat()) - 3.dp).coerceIn(28.dp, tabW * 0.94f)
                    Column(
                        modifier = Modifier
                            .absoluteOffset(x = frameW + 2.dp, y = qsTopStart)
                            .width(tabW)
                            .zIndex(9f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        for (slotIdx in 0 until QUICK_SLOT_COUNT) {
                            val tid = quickSlots.getOrNull(slotIdx)
                            val count = tid?.let { potionCountForTemplate(inventory, it) } ?: 0
                            val isHovered = isDraggingPotion && quickSlotDropRects[slotIdx]?.contains(dragFingerRoot) == true
                            OrnateQuickSlotTile(
                                slotIndex = slotIdx,
                                assignedTemplateId = tid,
                                count = count,
                                slotSize = qsSize,
                                isHovered = isHovered,
                                isDropTarget = isDraggingPotion,
                                isPending = pendingAssignSlot == slotIdx,
                                tag = "inv_quick_slot_$slotIdx",
                                onClick = {
                                    val sel = selectedItem
                                    if (sel != null && sel.isPotionItem()) {
                                        onAssignQuickSlot(slotIdx, sel.templateId)
                                        selectedItem = null
                                    } else if (tid != null) {
                                        onAssignQuickSlot(slotIdx, null)
                                    } else {
                                        infoBanner = "اسحب جرعة أو اضغط عليها ثم اختر الخانة ${slotIdx + 1}"
                                    }
                                },
                                onLongClick = if (tid != null) ({ onAssignQuickSlot(slotIdx, null) }) else null,
                                modifier = Modifier.onGloballyPositioned {
                                    quickSlotDropRects[slotIdx] = it.boundsInRoot()
                                }
                            )
                        }
                    }
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun BagTabOverlay(
    frameW: Dp,
    frameH: Dp,
    equippedBySlot: Map<EquipSlot, InventoryItem>,
    bagItems: List<InventoryItem>,
    currentPage: Int,
    selectedItem: InventoryItem?,
    draggedItem: InventoryItem?,
    dragFingerRoot: Offset,
    slotDropRects: Map<EquipSlot, Rect>,
    isPickaxeEquipped: Boolean = false,
    onPaperDollPositioned: (Rect) -> Unit,
    onBagPositioned: (Rect) -> Unit,
    onSlotPositioned: (EquipSlot, Rect) -> Unit,
    onSelectItem: (InventoryItem?) -> Unit,
    onLockedTap: () -> Unit,
    onPageChange: (Int) -> Unit,
    onDragStart: (InventoryItem, Offset) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val isDraggingBag = draggedItem != null && !draggedItem.isEquipped
    val isDraggingEquipped = draggedItem != null && draggedItem.isEquipped
    val draggedSlot = draggedItem?.let { EquipSlot.fromId(it.slotId) }

    // Paper-doll drop region
    Box(
        modifier = Modifier
            .positionedFrac(frameW, frameH, PAPER_DOLL_BOUNDS)
            .onGloballyPositioned { onPaperDollPositioned(it.boundsInRoot()) }
    )

    // 4 Active Equipment Slots mapped cleanly onto the exact carved frames
    val activeSlots = listOf(
        EquipSlot.HELM to SLOT_RECT_HELM,
        EquipSlot.WEAPON to SLOT_RECT_WEAPON,
        EquipSlot.ARMOR to SLOT_RECT_ARMOR,
        EquipSlot.RING to SLOT_RECT_RING
    )
    activeSlots.forEach { (slot, rect) ->
        val item = equippedBySlot[slot]
        val isHovered = isDraggingBag && draggedSlot == slot && slotDropRects[slot]?.contains(dragFingerRoot) == true
        OrnateSlotOverlay(
            rect = rect,
            frameW = frameW,
            frameH = frameH,
            item = item,
            slotHint = slot,
            isSelected = item != null && selectedItem?.id == item.id,
            isDropTarget = isDraggingBag && draggedSlot == slot,
            isHovered = isHovered,
            isBeingDragged = item != null && draggedItem?.id == item.id,
            testTag = "equipped_slot_${slot.id}",
            onPositioned = { onSlotPositioned(slot, it) },
            onTap = { onSelectItem(item) },
            onDragStart = onDragStart,
            onDragDelta = onDragDelta,
            onDragEnd = onDragEnd
        )
    }

    // 5 Decorative / Future equipment slots (tap shows clean localized hint)
    LOCKED_DECO_SLOTS.forEachIndexed { idx, rect ->
        Box(
            modifier = Modifier
                .positionedFrac(frameW, frameH, rect)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onLockedTap
                )
                .testTag("locked_slot_$idx")
        )
    }

    // Bag drop region
    Box(
        modifier = Modifier
            .positionedFrac(frameW, frameH, BAG_GRID_BOUNDS)
            .onGloballyPositioned { onBagPositioned(it.boundsInRoot()) }
            .then(
                if (isDraggingEquipped) {
                    Modifier.border(1.5.dp, ArcaneCyan.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                } else Modifier
            )
    )

    // 4x4 Bag Grid (16 slots per page across 4 pages = 64 total slots)
    val pageStart = currentPage * BAG_PAGE_SIZE
    for (row in 0..3) {
        for (col in 0..3) {
            val localIdx = row * 4 + col
            val item = bagItems.getOrNull(pageStart + localIdx)
            val rect = FracRect(BAG_COL_X[col], BAG_ROW_Y[row], BAG_COL_W[col], BAG_ROW_H[row])
            OrnateSlotOverlay(
                rect = rect,
                frameW = frameW,
                frameH = frameH,
                item = item,
                slotHint = item?.takeUnless { it.isPotionItem() || it.isHerbItem() || it.isMaterialItem() }?.let { EquipSlot.fromId(it.slotId) },
                isSelected = item != null && selectedItem?.id == item.id,
                isDropTarget = false,
                isHovered = false,
                isBeingDragged = item != null && draggedItem?.id == item.id,
                isPickaxeEquipped = isPickaxeEquipped,
                testTag = if (item != null) "bag_slot_item_${item.id}" else "bag_slot_${pageStart + localIdx}",
                onPositioned = {},
                onTap = { onSelectItem(item) },
                onDragStart = onDragStart,
                onDragDelta = onDragDelta,
                onDragEnd = onDragEnd
            )
        }
    }

    // Pagination Previous / Next arrows + 4 clickable Hexagonal Gem Dots
    Box(
        modifier = Modifier
            .positionedFrac(frameW, frameH, ARROW_PREV_RECT)
            .clickable { onPageChange(currentPage - 1) }
            .testTag("bag_page_prev")
    )
    Box(
        modifier = Modifier
            .positionedFrac(frameW, frameH, ARROW_NEXT_RECT)
            .clickable { onPageChange(currentPage + 1) }
            .testTag("bag_page_next")
    )
    PAGE_DOT_RECTS.forEachIndexed { idx, rect ->
        val isSelectedPage = currentPage == idx
        Box(
            modifier = Modifier
                .positionedFrac(frameW, frameH, rect)
                .clickable { onPageChange(idx) }
                .testTag("bag_page_dot_$idx"),
            contentAlignment = Alignment.Center
        ) {
            // Paint crisp hexagonal gem so the glowing amber indicator dynamically follows the active page!
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.minDimension * 0.44f
                val hex = Path().apply {
                    for (k in 0..5) {
                        val a = Math.toRadians((60 * k - 30).toDouble())
                        val px = cx + (r * cos(a)).toFloat()
                        val py = cy + (r * sin(a)).toFloat()
                        if (k == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                // Mask underlying baked glow cleanly before drawing active/inactive gem
                drawCircle(Color(0xFF1C1A17), radius = size.minDimension * 0.54f, center = Offset(cx, cy))
                if (isSelectedPage) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xAAFFB74D), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = size.minDimension * 0.62f
                        ),
                        center = Offset(cx, cy),
                        radius = size.minDimension * 0.62f
                    )
                    drawPath(hex, color = Color(0xFFFFB74D))
                    drawCircle(Color(0xFFFFEEAA), radius = r * 0.35f, center = Offset(cx, cy))
                } else {
                    drawPath(hex, color = Color(0xFF665E52))
                    drawCircle(Color(0xFF3E3830), radius = r * 0.46f, center = Offset(cx, cy))
                }
            }
        }
    }
}

@Composable
private fun OrnateSlotOverlay(
    rect: FracRect,
    frameW: Dp,
    frameH: Dp,
    item: InventoryItem?,
    slotHint: EquipSlot?,
    isSelected: Boolean,
    isDropTarget: Boolean,
    isHovered: Boolean,
    isBeingDragged: Boolean,
    isPickaxeEquipped: Boolean = false,
    testTag: String,
    onPositioned: (Rect) -> Unit,
    onTap: () -> Unit,
    onDragStart: (InventoryItem, Offset) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit
) {
    val rarity = item?.let { ItemRarity.fromId(it.rarityId) }
    var cellTopLeft by remember { mutableStateOf(Offset.Zero) }
    val scale by animateFloatAsState(if (isHovered) 1.08f else 1f, label = "ornateSlotScale")

    Box(
        modifier = Modifier
            .positionedFrac(frameW, frameH, rect)
            .scale(scale)
            .alpha(if (isBeingDragged) 0.32f else 1f)
            .onGloballyPositioned {
                val r = it.boundsInRoot()
                cellTopLeft = r.topLeft
                onPositioned(r)
            }
            .then(
                when {
                    isHovered || isSelected -> Modifier.border(1.8.dp, SunGoldBright, RoundedCornerShape(4.dp))
                    isDropTarget -> Modifier.border(1.5.dp, ArcaneCyan, RoundedCornerShape(4.dp))
                    else -> Modifier
                }
            )
            .clickable(enabled = item != null, onClick = onTap)
            .pointerInput(item) {
                if (item == null) return@pointerInput
                detectDragGesturesAfterLongPress(
                    onDragStart = { localPos -> onDragStart(item, cellTopLeft + localPos) },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd,
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount)
                    }
                )
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        if (item != null && rarity != null) {
            val potionRes = if (item.isPotionItem()) potionDrawableRes(item.templateId) else null
            val herbRes = if (item.isHerbItem()) herbDrawableRes(item.templateId) else null
            val matRes = if (item.isMaterialItem()) materialDrawableRes(item.templateId) else null
            val isMat = item.isMaterialItem()
            // Subtle dark stone backing + rarity aura so the item sits cleanly inside the carved slot
            Box(
                modifier = Modifier
                    .fillMaxSize(0.86f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        Brush.radialGradient(
                            listOf(rarity.color.copy(alpha = 0.28f), Color(0xEE181511))
                        )
                    )
                    .border(1.dp, rarity.color.copy(alpha = 0.85f), RoundedCornerShape(5.dp)),
                contentAlignment = Alignment.Center
            ) {
                val imgRes = potionRes ?: herbRes ?: matRes
                val oreTint = if (item.isMaterialItem()) oreTintColor(item.templateId) else null
                val isPickaxeItem = item.templateId == MiningAndSmithingCatalog.PICKAXE_TOOL_ID
                if (imgRes != null) {
                    Image(
                        painter = painterResource(id = imgRes),
                        contentDescription = item.nameAr,
                        contentScale = ContentScale.Fit,
                        colorFilter = oreTint?.let { ColorFilter.tint(it, BlendMode.Modulate) },
                        modifier = Modifier.fillMaxSize(0.88f)
                    )
                    if (isPickaxeItem && isPickaxeEquipped) {
                        Text(
                            text = "مُركَّب",
                            color = Color(0xFF4ADE80),
                            fontSize = 7.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 1.dp, top = 0.dp)
                                .background(Color(0xDD0A2E1A), RoundedCornerShape(3.dp))
                                .padding(horizontal = 2.dp)
                        )
                    }
                    Text(
                        text = "${item.atkBonus}",
                        color = SunGoldBright,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 2.dp, bottom = 0.dp)
                            .background(Color(0xBB0E0C0A), RoundedCornerShape(3.dp))
                            .padding(horizontal = 2.dp)
                    )
                } else if (isPickaxeItem) {
                    Icon(
                        Icons.Default.Build,
                        contentDescription = item.nameAr,
                        tint = if (isPickaxeEquipped) Color(0xFF4ADE80) else ArcaneCyan,
                        modifier = Modifier.size((frameW.value * 0.072f).coerceIn(17f, 28f).dp)
                    )
                    if (isPickaxeEquipped) {
                        Text(
                            text = "مُركَّب",
                            color = Color(0xFF4ADE80),
                            fontSize = 7.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 1.dp, top = 0.dp)
                                .background(Color(0xDD0A2E1A), RoundedCornerShape(3.dp))
                                .padding(horizontal = 2.dp)
                        )
                    }
                    Text(
                        text = "${item.atkBonus}",
                        color = SunGoldBright,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 2.dp, bottom = 0.dp)
                            .background(Color(0xBB0E0C0A), RoundedCornerShape(3.dp))
                            .padding(horizontal = 2.dp)
                    )
                } else if (isMat) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = item.nameAr,
                        tint = rarity.color,
                        modifier = Modifier.size((frameW.value * 0.068f).coerceIn(16f, 26f).dp)
                    )
                    Text(
                        text = "${item.atkBonus}",
                        color = SunGoldBright,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 2.dp, bottom = 0.dp)
                            .background(Color(0xBB0E0C0A), RoundedCornerShape(3.dp))
                            .padding(horizontal = 2.dp)
                    )
                } else if (slotHint != null) {
                    Icon(
                        slotVector(slotHint),
                        contentDescription = item.nameAr,
                        tint = rarity.color,
                        modifier = Modifier.size((frameW.value * 0.075f).coerceIn(18f, 30f).dp)
                    )
                    if (item.enhanceLevel > 0) {
                        Text(
                            text = "+${item.enhanceLevel}",
                            color = SunGoldBright,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 2.dp, top = 0.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PotionQuickActionCard(
    item: InventoryItem,
    quickSlots: List<String?>,
    pendingAssignSlot: Int?,
    onUse: () -> Unit,
    onAssignToSlot: (Int) -> Unit,
    onSell: () -> Unit,
    onDismiss: () -> Unit
) {
    val def = PotionCatalog.byId(item.templateId)
    val rarity = ItemRarity.fromId(item.rarityId)
    val potionRes = potionDrawableRes(item.templateId)
    val effectLabel = if (def?.isMp == true) "+${item.hpBonus} طاقة" else "+${item.hpBonus} صحة"

    Surface(
        color = StoneCardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.4.dp, rarity.color.copy(alpha = 0.9f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (potionRes != null) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF14110E))
                            .border(1.dp, rarity.color, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = potionRes),
                            contentDescription = item.nameAr,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.nameAr} (×${item.atkBonus})",
                        color = rarity.color,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${def?.tier?.labelAr ?: ""} • $effectLabel • اسحب أو اختر خانة",
                        color = TextSecondary,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.btn_close), tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }
            // Quick-slot assignment chips (1..6)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("اختصار:", color = BronzeText, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                for (i in 0 until QUICK_SLOT_COUNT) {
                    val isAssignedHere = quickSlots.getOrNull(i) == item.templateId
                    val isPendingHere = pendingAssignSlot == i
                    Surface(
                        color = when {
                            isAssignedHere -> SunGoldBright
                            isPendingHere -> ArcaneCyan.copy(alpha = 0.35f)
                            else -> Color(0xFF231D16)
                        },
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                isAssignedHere -> SunGoldBright
                                isPendingHere -> ArcaneCyan
                                else -> BronzeBorder
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clickable { onAssignToSlot(i) }
                            .testTag("assign_potion_slot_$i")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${i + 1}",
                                color = if (isAssignedHere) HudNight else BronzeText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onUse,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BronzeBorderBright,
                        contentColor = HudNight
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .testTag("use_potion_${item.templateId}")
                ) {
                    Text("استخدام الآن", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onSell,
                    border = BorderStroke(1.dp, CrimsonHp.copy(alpha = 0.75f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("sell_item_${item.id}")
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = SunGold, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("${item.value}", color = SunGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ItemQuickActionCard(
    item: InventoryItem,
    onEquipToggle: () -> Unit,
    onSell: () -> Unit,
    onDismiss: () -> Unit
) {
    val rarity = ItemRarity.fromId(item.rarityId)
    val slot = EquipSlot.fromId(item.slotId)
    val plusText = if (item.enhanceLevel > 0) " +${item.enhanceLevel}" else ""
    val bonusStr = buildList {
        if (item.atkBonus > 0) add("+${item.atkBonus + item.enhanceLevel * if (slot == EquipSlot.WEAPON) 5 else 2} هجوم")
        if (item.defBonus > 0) add("+${item.defBonus + item.enhanceLevel * 2} دفاع")
        if (item.hpBonus > 0) add("+${item.hpBonus + item.enhanceLevel * 12} صحة")
    }.joinToString(" • ")

    Surface(
        color = StoneCardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.4.dp, rarity.color.copy(alpha = 0.85f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF14110E))
                        .border(1.dp, rarity.color, RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(slotVector(slot), contentDescription = slot.nameAr, tint = rarity.color, modifier = Modifier.size(18.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.nameAr}$plusText",
                        color = rarity.color,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${slot.nameAr} • ${rarity.nameAr} • $bonusStr",
                        color = TextSecondary,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.btn_close), tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onEquipToggle,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (item.isEquipped) Color(0xFF474139) else BronzeBorderBright,
                        contentColor = if (item.isEquipped) TextPrimary else HudNight
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .testTag("equip_item_${item.id}")
                ) {
                    Text(
                        text = if (item.isEquipped) stringResource(R.string.inv_unequip) else stringResource(R.string.inv_equip),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!item.isEquipped) {
                    OutlinedButton(
                        onClick = onSell,
                        border = BorderStroke(1.dp, CrimsonHp.copy(alpha = 0.75f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("sell_item_${item.id}")
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = SunGold, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("${item.value}", color = SunGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MaterialQuickActionCard(
    item: InventoryItem,
    isPickaxeEquipped: Boolean = false,
    onToggleEquipPickaxe: () -> Unit = {},
    onOpenAlchemy: () -> Unit,
    onSell: () -> Unit,
    onDismiss: () -> Unit
) {
    val rarity = ItemRarity.fromId(item.rarityId)
    val iconRes = when {
        item.isHerbItem() -> herbDrawableRes(item.templateId)
        item.isMaterialItem() -> materialDrawableRes(item.templateId)
        else -> null
    }
    val oreTint = if (item.isMaterialItem()) oreTintColor(item.templateId) else null
    val isPickaxe = item.templateId == MiningAndSmithingCatalog.PICKAXE_TOOL_ID
    val isForgeOrCrystal = item.isMaterialItem() &&
        (MiningAndSmithingCatalog.isCrystalId(item.templateId) || MiningAndSmithingCatalog.isForgeMaterialId(item.templateId))
    Surface(
        color = StoneCardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.3.dp, if (isPickaxe) ArcaneCyan else rarity.color),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (iconRes != null) {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = item.nameAr,
                        contentScale = ContentScale.Fit,
                        colorFilter = oreTint?.let { ColorFilter.tint(it, BlendMode.Modulate) },
                        modifier = Modifier.size(32.dp)
                    )
                } else if (isPickaxe) {
                    Icon(
                        Icons.Default.Build,
                        contentDescription = item.nameAr,
                        tint = if (isPickaxeEquipped) Color(0xFF4ADE80) else ArcaneCyan,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(Icons.Default.Star, contentDescription = item.nameAr, tint = rarity.color, modifier = Modifier.size(24.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.nameAr} (×${item.atkBonus})",
                        color = if (isPickaxe) ArcaneCyan else rarity.color,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isPickaxe -> "أداة تعدين — استخدمها لاستخراج المعادن من الكهوف"
                            item.isHerbItem() -> "مكون خيمياء — ادمجه من قائمة الخيمياء"
                            com.example.game.FarmCatalog.isFarmSeedId(item.templateId) -> "بذور زراعة — ازرعها في مربعات المزرعة المحروثة"
                            com.example.game.FarmCatalog.isFarmCropId(item.templateId) -> "محصول طازج — يمكنك بيعه لدى تاجر البذور"
                            isForgeOrCrystal -> "مادة تعدين أو صياغة — استخدمها عند الحداد"
                            else -> "غنائم وحوش — مكون لصنع الجرعات"
                        },
                        color = TextSecondary,
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onDismiss
                ) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.btn_close), tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isPickaxe) {
                    Button(
                        onClick = onOpenAlchemy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF15803D),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .testTag("material_open_alchemy_button")
                    ) {
                        Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("الخيمياء", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onToggleEquipPickaxe,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPickaxeEquipped) Color(0xFF991B1B) else Color(0xFF0369A1),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .testTag("toggle_equip_pickaxe_button")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isPickaxeEquipped) "إزالة الفأس" else "تركيب الفأس",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                OutlinedButton(
                    onClick = onSell,
                    border = BorderStroke(1.dp, CrimsonHp.copy(alpha = 0.75f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("sell_item_${item.id}")
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = SunGold, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("بيع 1 (${item.value})", color = SunGold, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BagSideShortcutButton(
    label: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = Color(0xE8211912),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
        modifier = Modifier
            .width(56.dp)
            .height(58.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                color = Color(0xFFF6E8CE),
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = badge,
                color = accent,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BagSubTabPill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) accent.copy(alpha = 0.24f) else Color(0xDD1C150F),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(if (active) 1.6.dp else 1.dp, if (active) accent else BronzeBorder.copy(alpha = 0.65f)),
        modifier = Modifier
            .height(34.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) accent else BronzeText,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = if (active) accent else BronzeText,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

private fun Modifier.positionedFrac(frameW: Dp, frameH: Dp, rect: FracRect): Modifier = this
    .absoluteOffset(x = frameW * rect.left, y = frameH * rect.top)
    .width(frameW * rect.w)
    .height(frameH * rect.h)
