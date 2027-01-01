package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.local.HeroSave
import com.example.data.local.InventoryItem
import com.example.game.CraftSkillId
import com.example.game.CraftSkillProgress
import com.example.game.EquipSlot
import com.example.game.ForgeMaterialDef
import com.example.game.ForgeMaterialKind
import com.example.game.ForgeRecipe
import com.example.game.GameCatalog
import com.example.game.ItemRarity
import com.example.game.ItemTemplate
import com.example.game.MiningAndSmithingCatalog
import com.example.game.PotionCatalog
import com.example.game.PotionDef
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.CrimsonHp
import com.example.ui.theme.EmeraldLife
import com.example.ui.theme.HudNight
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private const val SHOP_ASPECT = 1280f / 720f

private data class ShopNormRect(val x: Float, val y: Float, val w: Float, val h: Float)

// Pixel-measured normalized rects on bg_blacksmith_shop.jpg (1280 x 720)
private val SHOP_CLOSE_RECT = ShopNormRect(0.938f, 0.050f, 0.042f, 0.075f)
private val SHOP_GOLD_RECT = ShopNormRect(0.692f, 0.135f, 0.088f, 0.057f)
private val SHOP_GEM_RECT = ShopNormRect(0.832f, 0.135f, 0.086f, 0.057f)
private val SHOP_TAB_RECTS = listOf(
    ShopNormRect(0.646f, 0.248f, 0.054f, 0.097f), // 0: Swords (Weapons)
    ShopNormRect(0.705f, 0.248f, 0.053f, 0.097f), // 1: Shield (Armor/Helm/Ring)
    ShopNormRect(0.765f, 0.248f, 0.054f, 0.097f), // 2: Potion (Potions + Low Forge Mats)
    ShopNormRect(0.825f, 0.248f, 0.053f, 0.097f), // 3: Anvil+Gem (Craft & Enhance)
    ShopNormRect(0.885f, 0.248f, 0.054f, 0.097f)  // 4: Bag (Sell)
)
private val SHOP_DROPDOWN_RECT = ShopNormRect(0.660f, 0.375f, 0.265f, 0.060f)

private data class ShopCardCoords(
    val outer: ShopNormRect,
    val icon: ShopNormRect,
    val price: ShopNormRect
)

private val SHOP_CARD_COORDS = listOf(
    ShopCardCoords(
        outer = ShopNormRect(0.658f, 0.468f, 0.120f, 0.200f),
        icon = ShopNormRect(0.681f, 0.494f, 0.074f, 0.118f),
        price = ShopNormRect(0.692f, 0.625f, 0.064f, 0.029f)
    ),
    ShopCardCoords(
        outer = ShopNormRect(0.802f, 0.468f, 0.120f, 0.200f),
        icon = ShopNormRect(0.825f, 0.494f, 0.074f, 0.118f),
        price = ShopNormRect(0.836f, 0.625f, 0.064f, 0.029f)
    ),
    ShopCardCoords(
        outer = ShopNormRect(0.658f, 0.688f, 0.120f, 0.200f),
        icon = ShopNormRect(0.681f, 0.714f, 0.074f, 0.118f),
        price = ShopNormRect(0.692f, 0.845f, 0.064f, 0.029f)
    ),
    ShopCardCoords(
        outer = ShopNormRect(0.802f, 0.688f, 0.120f, 0.200f),
        icon = ShopNormRect(0.825f, 0.714f, 0.074f, 0.118f),
        price = ShopNormRect(0.836f, 0.845f, 0.064f, 0.029f)
    )
)

private sealed interface ShopEntry {
    val key: String
    val labelAr: String
    val priceText: String
    val borderColor: Color
    val iconRes: Int?
    val fallbackVector: ImageVector?
    val badgeText: String?

    data class WeaponOrArmor(val template: ItemTemplate) : ShopEntry {
        override val key = "tpl_${template.id}"
        override val labelAr = template.nameAr
        override val priceText = "${template.price}"
        override val borderColor = template.rarity.color
        override val iconRes: Int? = null
        override val fallbackVector: ImageVector = equipIcon(template.slot)
        override val badgeText: String? = null
    }

    data class PotionOffer(val def: PotionDef, val owned: Int) : ShopEntry {
        override val key = "pot_${def.id}"
        override val labelAr = def.nameAr
        override val priceText = "${def.price * 3}"
        override val borderColor = if (def.isMp) ArcaneCyan else CrimsonHp
        override val iconRes: Int? = potionDrawableRes(def.id)
        override val fallbackVector: ImageVector? = null
        override val badgeText: String = "×3"
    }

    data class MatOffer(val def: ForgeMaterialDef, val owned: Int) : ShopEntry {
        override val key = "buy_mat_${def.id}"
        override val labelAr = def.nameAr
        override val priceText = "${def.shopPrice ?: 0}"
        override val borderColor = def.rarity.color
        override val iconRes: Int? = materialDrawableRes(def.id)
        override val fallbackVector: ImageVector? = if (def.kind == ForgeMaterialKind.TOOL) Icons.Default.Build else null
        override val badgeText: String = "معك $owned"
    }

    data class ForgeCraft(val recipe: ForgeRecipe, val outDef: ForgeMaterialDef, val canCraft: Boolean, val unlocked: Boolean) : ShopEntry {
        override val key = "craft_${recipe.outputMaterialId}"
        override val labelAr = outDef.nameAr
        override val priceText = "${recipe.goldCost}"
        override val borderColor = when {
            !unlocked -> Color(0xFF6B6560)
            canCraft -> EmeraldLife
            else -> outDef.rarity.color
        }
        override val iconRes: Int? = materialDrawableRes(outDef.id)
        override val fallbackVector: ImageVector? = null
        override val badgeText: String = "م.${recipe.requiredLevel}"
    }

    data class EnhanceGear(val item: InventoryItem) : ShopEntry {
        override val key = "enh_${item.id}"
        override val labelAr = "${item.nameAr} +${item.enhanceLevel}"
        override val priceText = if (item.enhanceLevel >= 10) "MAX" else "${MiningAndSmithingCatalog.enhanceRequirements(item.enhanceLevel).goldCost}"
        override val borderColor = ItemRarity.fromId(item.rarityId).color
        override val iconRes: Int? = null
        override val fallbackVector: ImageVector = equipIcon(EquipSlot.fromId(item.slotId))
        override val badgeText: String = "+${item.enhanceLevel}"
    }

    data class SellBagItem(val item: InventoryItem) : ShopEntry {
        override val key = "sell_${item.id}"
        override val labelAr = item.nameAr
        override val priceText = "${item.value}"
        override val borderColor = ItemRarity.fromId(item.rarityId).color
        override val iconRes: Int? = when {
            item.isPotionItem() -> potionDrawableRes(item.templateId)
            item.isHerbItem() -> herbDrawableRes(item.templateId)
            item.isMaterialItem() -> materialDrawableRes(item.templateId)
            else -> null
        }
        override val fallbackVector: ImageVector = when {
            item.templateId == MiningAndSmithingCatalog.PICKAXE_TOOL_ID -> Icons.Default.Build
            item.isMaterialItem() || item.isHerbItem() || item.isPotionItem() -> Icons.Default.Star
            else -> equipIcon(EquipSlot.fromId(item.slotId))
        }
        override val badgeText: String? = when {
            item.isPotionItem() || item.isHerbItem() || item.isMaterialItem() -> "×${item.atkBonus}"
            item.enhanceLevel > 0 -> "+${item.enhanceLevel}"
            else -> null
        }
    }
}

private fun equipIcon(slot: EquipSlot): ImageVector = when (slot) {
    EquipSlot.WEAPON -> Icons.Default.AutoAwesome
    EquipSlot.ARMOR -> Icons.Default.Security
    EquipSlot.HELM -> Icons.Default.MilitaryTech
    EquipSlot.RING -> Icons.Default.Diamond
}

@Composable
fun OrnateBlacksmithShopOverlay(
    hero: HeroSave,
    inventory: List<InventoryItem>,
    craftSkills: Map<CraftSkillId, CraftSkillProgress>,
    initialTab: Int = 3,
    onBuyShopItem: (ItemTemplate) -> Unit,
    onBuyTieredPotion: (PotionDef) -> Unit,
    onBuyForgeMaterial: (ForgeMaterialDef) -> Unit,
    onCraftForgeMaterial: (ForgeRecipe) -> Unit,
    onEnhanceEquippedItem: (InventoryItem) -> Unit,
    onSellItem: (InventoryItem) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    // 0 = Weapons, 1 = Armor, 2 = Potions & Starter Mats, 3 = Blacksmith (Craft/Enhance), 4 = Sell
    var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    // Sub-mode for Tab 3: 0 = Craft Materials from Crystals, 1 = Enhance Equipped Gear
    var smithSubMode by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(0) }
    var selectedKey by remember { mutableStateOf<String?>(null) }

    val totalCrystals = remember(inventory) { totalCrystalCount(inventory) }
    val miningLvl = craftSkills[CraftSkillId.MINING]?.level ?: 1
    val smithingLvl = craftSkills[CraftSkillId.SMITHING]?.level ?: 1
    val stoneLvl = craftSkills[CraftSkillId.STONE_CRAFT]?.level ?: 1

    val entries: List<ShopEntry> = remember(activeTab, smithSubMode, inventory, craftSkills, hero.gold) {
        when (activeTab) {
            0 -> buildList {
                MiningAndSmithingCatalog.materialById(MiningAndSmithingCatalog.PICKAXE_TOOL_ID)?.let { pick ->
                    add(ShopEntry.MatOffer(pick, materialCountForId(inventory, pick.id)))
                }
                GameCatalog.itemTemplates
                    .filter { it.slot == EquipSlot.WEAPON && it.id != "wpn_starter" && it.id != "wpn_tenebra" }
                    .forEach { add(ShopEntry.WeaponOrArmor(it)) }
            }

            1 -> GameCatalog.itemTemplates
                .filter { it.slot != EquipSlot.WEAPON && it.id != "arm_starter" }
                .map { ShopEntry.WeaponOrArmor(it) }

            2 -> buildList {
                // Place Pickaxe & starter forging materials FIRST on page 1 before potions
                MiningAndSmithingCatalog.materials
                    .filter { it.shopPrice != null }
                    .sortedByDescending { it.kind == ForgeMaterialKind.TOOL }
                    .forEach { mat ->
                        add(ShopEntry.MatOffer(mat, materialCountForId(inventory, mat.id)))
                    }
                PotionCatalog.shopPotions.forEach { def ->
                    add(ShopEntry.PotionOffer(def, potionCountForTemplate(inventory, def.id)))
                }
            }

            3 -> if (smithSubMode == 0) {
                MiningAndSmithingCatalog.recipes.mapNotNull { recipe ->
                    val outDef = MiningAndSmithingCatalog.materialById(recipe.outputMaterialId) ?: return@mapNotNull null
                    val sLvl = craftSkills[recipe.craftSkill]?.level ?: 1
                    val unlocked = sLvl >= recipe.requiredLevel
                    val hasMats = recipe.ingredients.all { ing -> materialCountForId(inventory, ing.itemId) >= ing.count }
                    val canCraft = unlocked && hasMats && hero.gold >= recipe.goldCost
                    ShopEntry.ForgeCraft(recipe, outDef, canCraft, unlocked)
                }
            } else {
                inventory.filter {
                    it.isEquipped && !it.isPotionItem() && !it.isHerbItem() && !it.isMaterialItem()
                }.sortedBy { EquipSlot.fromId(it.slotId).ordinal }
                    .map { ShopEntry.EnhanceGear(it) }
            }

            else -> inventory.filter { !it.isEquipped }.map { ShopEntry.SellBagItem(it) }
        }
    }

    val totalPages = ((entries.size + 3) / 4).coerceAtLeast(1)
    val safePage = currentPage.coerceIn(0, totalPages - 1)
    if (safePage != currentPage) currentPage = safePage
    val pageItems = entries.drop(safePage * 4).take(4)

    val selectedEntry = remember(entries, selectedKey, safePage) {
        entries.firstOrNull { it.key == selectedKey } ?: pageItems.firstOrNull()
    }

    val dropdownText = when (activeTab) {
        0 -> "الأسلحة وأداة التعدين • ${entries.size} معروض"
        1 -> "الدروع والخواتم • ${entries.size} معروض"
        2 -> "فأس التعدين والمواد والبوشنات"
        3 -> if (smithSubMode == 0) "صناعة المواد (من البلورات) ▾" else "تطوير العتاد (أسلحة ودروع) ▾"
        else -> "بيع من الحقيبة (${entries.size})"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF140E0A))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        // Blurred-feel darkened workshop backdrop filling edge-to-edge on any screen ratio
        Image(
            painter = painterResource(id = R.drawable.bg_blacksmith_shop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.28f)
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            val maxW = maxWidth
            val maxH = maxHeight
            val stageW = minOf(maxW, maxH * SHOP_ASPECT)
            val stageH = stageW / SHOP_ASPECT

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .width(stageW)
                        .height(stageH)
                ) {
                    // Exact pixel-aligned Blacksmith Shop Artwork
                    Image(
                        painter = painterResource(id = R.drawable.bg_blacksmith_shop),
                        contentDescription = stringResource(R.string.shop_title),
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top-left live Craft Skill pills over the workshop shelves
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Row(
                            modifier = Modifier
                                .absoluteOffset(x = stageW * 0.025f, y = stageH * 0.032f)
                                .zIndex(10f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SkillTinyPill("التعدين", miningLvl, Color(0xFF38BDF8))
                            SkillTinyPill("الصياغة", smithingLvl, Color(0xFFFB923C))
                            SkillTinyPill("الأحجار", stoneLvl, Color(0xFFC084FC))
                        }
                    }

                    // Left Workshop Inspection & Action Card
                    if (selectedEntry != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            ShopDetailCard(
                                entry = selectedEntry,
                                hero = hero,
                                inventory = inventory,
                                craftSkills = craftSkills,
                                onBuyShopItem = onBuyShopItem,
                                onBuyTieredPotion = onBuyTieredPotion,
                                onBuyForgeMaterial = onBuyForgeMaterial,
                                onCraftForgeMaterial = onCraftForgeMaterial,
                                onEnhanceEquippedItem = onEnhanceEquippedItem,
                                onSellItem = onSellItem,
                                modifier = Modifier
                                    .absoluteOffset(x = stageW * 0.032f, y = stageH * 0.34f)
                                    .width(stageW * 0.545f)
                                    .height(stageH * 0.61f)
                                    .zIndex(10f)
                            )
                        }
                    } else if (activeTab == 3 && smithSubMode == 1) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Surface(
                                color = Color(0xDD1A120C),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, SunGold.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .absoluteOffset(x = stageW * 0.08f, y = stageH * 0.52f)
                                    .width(stageW * 0.44f)
                            ) {
                                Text(
                                    text = "جهّز سلاحاً أو درعاً من الحقيبة لتطويره لدى الحداد!",
                                    color = SunGoldBright,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    // Close (X) Hitbox centered over ornate X button (>=48dp touch target)
                    val closeCenterX = stageW * (SHOP_CLOSE_RECT.x + SHOP_CLOSE_RECT.w / 2f)
                    val closeCenterY = stageH * (SHOP_CLOSE_RECT.y + SHOP_CLOSE_RECT.h / 2f)
                    Box(
                        modifier = Modifier
                            .absoluteOffset(x = closeCenterX - 24.dp, y = closeCenterY - 24.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onClose)
                            .zIndex(20f)
                            .testTag("close_panel_button")
                    )

                    // Gold Counter Text inside the carved top-left gold bar
                    Box(
                        modifier = Modifier.shopRect(stageW, stageH, SHOP_GOLD_RECT),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${hero.gold}",
                            color = SunGoldBright,
                            fontSize = (stageW.value * 0.017f).coerceIn(10f, 15f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 3f))
                        )
                    }

                    // Crystal Counter Text inside the carved top-right crystal bar
                    Box(
                        modifier = Modifier.shopRect(stageW, stageH, SHOP_GEM_RECT),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$totalCrystals",
                            color = Color(0xFFD8B4FE),
                            fontSize = (stageW.value * 0.017f).coerceIn(10f, 15f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 3f))
                        )
                    }

                    // 5 Ornate Tabs Hitboxes + Active Golden Glow Frame
                    SHOP_TAB_RECTS.forEachIndexed { idx, rect ->
                        val isActive = activeTab == idx
                        Box(
                            modifier = Modifier
                                .shopRect(stageW, stageH, rect)
                                .clip(RoundedCornerShape(6.dp))
                                .then(
                                    if (isActive) {
                                        Modifier
                                            .background(Color(0x33FFB74D))
                                            .border(2.dp, SunGoldBright, RoundedCornerShape(6.dp))
                                    } else {
                                        Modifier.background(Color(0x280C0805))
                                    }
                                )
                                .clickable {
                                    activeTab = idx
                                    currentPage = 0
                                    selectedKey = null
                                }
                                .testTag("shop_tab_$idx")
                        )
                    }

                    // Sub-mode Dropdown Bar (toggles Craft vs Enhance on Tab 3!)
                    Box(
                        modifier = Modifier
                            .shopRect(stageW, stageH, SHOP_DROPDOWN_RECT)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = activeTab == 3) {
                                smithSubMode = if (smithSubMode == 0) 1 else 0
                                currentPage = 0
                                selectedKey = null
                            }
                            .testTag("shop_mode_dropdown"),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = dropdownText,
                                    color = if (activeTab == 3) SunGoldBright else Color(0xFFF3E4C8),
                                    fontSize = (stageW.value * 0.0155f).coerceIn(9.5f, 13.5f).sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 3f))
                                )
                                if (activeTab == 3) {
                                    Icon(
                                        Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = SunGoldBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 2x2 Ornate Item Cards inside the carved wooden frames
                    for (slotIdx in 0 until 4) {
                        val entry = pageItems.getOrNull(slotIdx)
                        val coords = SHOP_CARD_COORDS[slotIdx]
                        if (entry != null) {
                            val isSelected = selectedEntry?.key == entry.key
                            val isLockedCraft = entry is ShopEntry.ForgeCraft && !entry.unlocked

                            // Card selection halo
                            Box(
                                modifier = Modifier
                                    .shopRect(stageW, stageH, coords.outer)
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(2.2.dp, SunGoldBright, RoundedCornerShape(6.dp))
                                        } else Modifier
                                    )
                                    .clickable { selectedKey = entry.key }
                                    .testTag("shop_card_$slotIdx")
                            )

                            // Icon inside the carved inner square
                            Box(
                                modifier = Modifier.shopRect(stageW, stageH, coords.icon),
                                contentAlignment = Alignment.Center
                            ) {
                                if (entry.iconRes != null) {
                                    Image(
                                        painter = painterResource(id = entry.iconRes!!),
                                        contentDescription = entry.labelAr,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize(0.92f)
                                            .alpha(if (isLockedCraft) 0.48f else 1f)
                                    )
                                } else if (entry.fallbackVector != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize(0.84f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(entry.borderColor.copy(alpha = 0.28f), Color(0xCC18120C))
                                                )
                                            )
                                            .border(1.2.dp, entry.borderColor.copy(alpha = 0.85f), RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = entry.fallbackVector!!,
                                            contentDescription = entry.labelAr,
                                            tint = entry.borderColor,
                                            modifier = Modifier.fillMaxSize(0.58f)
                                        )
                                    }
                                }

                                // Lock badge or tiny stack/level badge
                                if (isLockedCraft) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = Color(0xFFFFB74D),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(16.dp)
                                            .background(Color(0xCC140E0A), CircleShape)
                                            .padding(2.dp)
                                    )
                                }
                                entry.badgeText?.let { badge ->
                                    Text(
                                        text = badge,
                                        color = if (entry is ShopEntry.ForgeCraft && entry.canCraft) Color(0xFF86EFAC) else SunGoldBright,
                                        fontSize = (stageW.value * 0.0115f).coerceIn(7.5f, 10f).sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .background(Color(0xCC120C08), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 3.dp)
                                    )
                                }
                            }

                            // Price text inside the bottom pill
                            Box(
                                modifier = Modifier.shopRect(stageW, stageH, coords.price),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = entry.priceText,
                                    color = if (entry is ShopEntry.EnhanceGear && entry.item.enhanceLevel >= 10) EmeraldLife else SunGoldBright,
                                    fontSize = (stageW.value * 0.013f).coerceIn(8.5f, 11.5f).sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 2f))
                                )
                            }
                        }
                    }

                    // Pagination bar cleanly docked beneath the 2x2 grid
                    if (totalPages > 1) {
                        Row(
                            modifier = Modifier
                                .absoluteOffset(x = stageW * 0.655f, y = stageH * 0.892f)
                                .width(stageW * 0.27f)
                                .zIndex(15f),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = safePage > 0) {
                                        currentPage = (safePage - 1).coerceAtLeast(0)
                                        selectedKey = null
                                    }
                                    .testTag("shop_page_prev"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xDD2A1E14))
                                        .border(1.dp, if (safePage > 0) SunGold else TextMuted, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "السابق",
                                        tint = if (safePage > 0) SunGoldBright else TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${safePage + 1} / $totalPages",
                                color = SunGoldBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 2f))
                            )
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = safePage < totalPages - 1) {
                                        currentPage = (safePage + 1).coerceAtMost(totalPages - 1)
                                        selectedKey = null
                                    }
                                    .testTag("shop_page_next"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xDD2A1E14))
                                        .border(1.dp, if (safePage < totalPages - 1) SunGold else TextMuted, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "التالي",
                                        tint = if (safePage < totalPages - 1) SunGoldBright else TextMuted,
                                        modifier = Modifier.size(18.dp)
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
private fun SkillTinyPill(label: String, level: Int, accent: Color) {
    Surface(
        color = Color(0xD91A120C),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.78f))
    ) {
        Text(
            text = "$label م.$level",
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun ShopDetailCard(
    entry: ShopEntry,
    hero: HeroSave,
    inventory: List<InventoryItem>,
    craftSkills: Map<CraftSkillId, CraftSkillProgress>,
    onBuyShopItem: (ItemTemplate) -> Unit,
    onBuyTieredPotion: (PotionDef) -> Unit,
    onBuyForgeMaterial: (ForgeMaterialDef) -> Unit,
    onCraftForgeMaterial: (ForgeRecipe) -> Unit,
    onEnhanceEquippedItem: (InventoryItem) -> Unit,
    onSellItem: (InventoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xDE1B130D),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.6.dp, entry.borderColor.copy(alpha = 0.85f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header row: Icon + Title + Rarity/Tier tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(entry.borderColor.copy(alpha = 0.28f), Color(0xEE120C08))
                            )
                        )
                        .border(1.4.dp, entry.borderColor, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (entry.iconRes != null) {
                        Image(
                            painter = painterResource(id = entry.iconRes!!),
                            contentDescription = entry.labelAr,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(40.dp)
                        )
                    } else if (entry.fallbackVector != null) {
                        Icon(
                            imageVector = entry.fallbackVector!!,
                            contentDescription = entry.labelAr,
                            tint = entry.borderColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.labelAr,
                        color = SunGoldBright,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = when (entry) {
                        is ShopEntry.WeaponOrArmor -> "${entry.template.slot.nameAr} • ${entry.template.rarity.nameAr}"
                        is ShopEntry.PotionOffer -> "${entry.def.tier.labelAr} • معك ${entry.owned}"
                        is ShopEntry.MatOffer -> "${entry.def.kind.labelAr} • معك ${entry.owned}"
                        is ShopEntry.ForgeCraft -> "${entry.recipe.craftSkill.nameAr} م.${entry.recipe.requiredLevel} • +${entry.recipe.xpReward} XP"
                        is ShopEntry.EnhanceGear -> "${EquipSlot.fromId(entry.item.slotId).nameAr} • +${entry.item.enhanceLevel}/10"
                        is ShopEntry.SellBagItem -> "بيع 1 من الحقيبة"
                    }
                    Text(
                        text = subtitle,
                        color = TextSecondary,
                        fontSize = 10.5.sp,
                        maxLines = 1
                    )
                }
            }

            // Dynamic body: Ingredients / Stats / Upgrade Requirements
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                when (entry) {
                    is ShopEntry.WeaponOrArmor -> {
                        val t = entry.template
                        val details = buildList {
                            if (t.atkBonus > 0) add("هجوم +${t.atkBonus}")
                            if (t.defBonus > 0) add("دفاع +${t.defBonus}")
                            if (t.hpBonus > 0) add("صحة +${t.hpBonus}")
                        }.joinToString("  •  ")
                        Text(details, color = EmeraldLife, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("يمكنك تطوير هذا العتاد في تبويب الحداد باستخدام السبائك واللفائف والمطارق.", color = TextMuted, fontSize = 10.sp)
                    }

                    is ShopEntry.PotionOffer -> {
                        Text(
                            text = if (entry.def.isMp) "تستعيد +${entry.def.restoreAmount} طاقة سحرية (MP)" else "تستعيد +${entry.def.restoreAmount} صحة (HP)",
                            color = if (entry.def.isMp) ArcaneCyan else Color(0xFFFF8A80),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("الحزمة تحتوي على 3 جرعات.", color = TextSecondary, fontSize = 10.5.sp)
                    }

                    is ShopEntry.MatOffer -> {
                        if (entry.def.kind == ForgeMaterialKind.TOOL) {
                            Text(
                                text = "أداة أساسية مطلوبة لاستخراج البلورات والمعادن داخل الكهوف.",
                                color = ArcaneCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text("احتفظ بها في حقيبتك ثم اقترب من عروق البلورات داخل الكهف للتعدين.", color = SunGold, fontSize = 10.sp)
                        } else {
                            Text(
                                text = "مادة أساسية لتطوير الأسلحة والدروع (+1 إلى +3) عند الحداد.",
                                color = TextPrimary,
                                fontSize = 11.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text("يمكنك أيضاً صناعتها من البلورات في تبويب الحداد لرفع مستوى الصياغة!", color = SunGold, fontSize = 10.sp)
                        }
                    }

                    is ShopEntry.ForgeCraft -> {
                        val r = entry.recipe
                        val mySkillLvl = craftSkills[r.craftSkill]?.level ?: 1
                        val lvlOk = mySkillLvl >= r.requiredLevel
                        Text(
                            text = if (lvlOk) "المكونات المطلوبة:" else "يتطلب ${r.craftSkill.nameAr} مستوى ${r.requiredLevel} (مستواك $mySkillLvl)",
                            color = if (lvlOk) Color(0xFFE5D4B8) else CrimsonHp,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            r.ingredients.forEach { ing ->
                                val have = materialCountForId(inventory, ing.itemId)
                                IngredientChip(
                                    itemId = ing.itemId,
                                    have = have,
                                    need = ing.count
                                )
                            }
                        }
                    }

                    is ShopEntry.EnhanceGear -> {
                        val it = entry.item
                        if (it.enhanceLevel >= 10) {
                            Text("وصل هذا العتاد إلى الحد الأقصى للتطوير +10!", color = EmeraldLife, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        } else {
                            val req = MiningAndSmithingCatalog.enhanceRequirements(it.enhanceLevel)
                            val myStoneLvl = craftSkills[CraftSkillId.STONE_CRAFT]?.level ?: 1
                            val lvlOk = myStoneLvl >= req.requiredStoneCraftLevel
                            val isWeapon = it.slotId == EquipSlot.WEAPON.id
                            val statPreview = if (isWeapon) "هجوم +5 • دفاع +2 • صحة +12" else "هجوم +2 • دفاع +2 • صحة +12"
                            Text(
                                text = "الزيادة عند +${it.enhanceLevel + 1}: $statPreview",
                                color = EmeraldLife,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (lvlOk) "صنعة الأحجار م.${req.requiredStoneCraftLevel} (+${req.xpReward} XP)" else "يتطلب صنعة الأحجار م.${req.requiredStoneCraftLevel} (مستواك $myStoneLvl)",
                                color = if (lvlOk) Color(0xFFC084FC) else CrimsonHp,
                                fontSize = 9.5.sp
                            )
                            Spacer(Modifier.height(3.dp))
                            LinearProgressIndicator(
                                progress = { it.enhanceLevel / 10f },
                                color = SunGold,
                                trackColor = Color(0xFF33271D),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Spacer(Modifier.height(5.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IngredientChip(req.ingotId, materialCountForId(inventory, req.ingotId), req.ingotCount)
                                IngredientChip(req.scrollId, materialCountForId(inventory, req.scrollId), req.scrollCount)
                                IngredientChip(req.hammerId, materialCountForId(inventory, req.hammerId), req.hammerCount)
                            }
                        }
                    }

                    is ShopEntry.SellBagItem -> {
                        val it = entry.item
                        Text("الكمية في الحقيبة: ${if (it.isPotionItem() || it.isHerbItem() || it.isMaterialItem()) it.atkBonus else 1}", color = TextPrimary, fontSize = 11.sp)
                        Spacer(Modifier.height(3.dp))
                        Text("سعر بيع الوحدة الواحدة: ${it.value} ذهب", color = SunGoldBright, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Action Button
            when (entry) {
                is ShopEntry.WeaponOrArmor -> {
                    val canBuy = hero.gold >= entry.template.price
                    Button(
                        onClick = { onBuyShopItem(entry.template) },
                        enabled = canBuy,
                        colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = HudNight),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp).testTag("shop_action_buy")
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("شراء (${entry.template.price} ذهب)", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                    }
                }

                is ShopEntry.PotionOffer -> {
                    val total = entry.def.price * 3
                    Button(
                        onClick = { onBuyTieredPotion(entry.def) },
                        enabled = hero.gold >= total,
                        colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = HudNight),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp).testTag("shop_action_buy_potion")
                    ) {
                        Text("شراء 3× ($total ذهب)", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                    }
                }

                is ShopEntry.MatOffer -> {
                    val price = entry.def.shopPrice ?: 0
                    Button(
                        onClick = { onBuyForgeMaterial(entry.def) },
                        enabled = hero.gold >= price,
                        colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = HudNight),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp).testTag("shop_action_buy_mat")
                    ) {
                        Text("شراء 1× ($price ذهب)", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                    }
                }

                is ShopEntry.ForgeCraft -> {
                    Button(
                        onClick = { onCraftForgeMaterial(entry.recipe) },
                        enabled = entry.canCraft,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF15803D),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF3E352E),
                            disabledContentColor = Color(0xFFA89F96)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp).testTag("shop_action_craft")
                    ) {
                        Icon(if (entry.unlocked) Icons.Default.Build else Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = when {
                                !entry.unlocked -> "يتطلب ${entry.recipe.craftSkill.nameAr} م.${entry.recipe.requiredLevel}"
                                entry.canCraft -> "صناعة (${entry.recipe.goldCost} ذهب)"
                                else -> "مكونات غير كافية (${entry.recipe.goldCost} ذهب)"
                            },
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }

                is ShopEntry.EnhanceGear -> {
                    val it = entry.item
                    val req = MiningAndSmithingCatalog.enhanceRequirements(it.enhanceLevel)
                    val myStoneLvl = craftSkills[CraftSkillId.STONE_CRAFT]?.level ?: 1
                    val okMats = materialCountForId(inventory, req.ingotId) >= req.ingotCount &&
                        materialCountForId(inventory, req.scrollId) >= req.scrollCount &&
                        materialCountForId(inventory, req.hammerId) >= req.hammerCount
                    val canEnh = it.enhanceLevel < 10 && myStoneLvl >= req.requiredStoneCraftLevel && okMats && hero.gold >= req.goldCost
                    Button(
                        onClick = { onEnhanceEquippedItem(it) },
                        enabled = canEnh,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SunGold,
                            contentColor = HudNight,
                            disabledContainerColor = Color(0xFF3E352E),
                            disabledContentColor = Color(0xFFA89F96)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp).testTag("enhance_weapon_button")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (it.enhanceLevel >= 10) "الحد الأقصى +10!" else "تطوير إلى +${it.enhanceLevel + 1} (${req.goldCost} ذهب)",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }

                is ShopEntry.SellBagItem -> {
                    Button(
                        onClick = { onSellItem(entry.item) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB45309), contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp).testTag("shop_action_sell")
                    ) {
                        Text("بيع 1 مقابل ${entry.item.value} ذهب", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun IngredientChip(itemId: String, have: Int, need: Int) {
    val ok = have >= need
    val res = materialDrawableRes(itemId)
    Surface(
        color = if (ok) Color(0xCC14532D) else Color(0xCC451A1A),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (ok) Color(0xFF4ADE80) else Color(0xFFEF4444))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (res != null) {
                val oreTint = oreTintColor(itemId)
                Image(
                    painter = painterResource(id = res),
                    contentDescription = MiningAndSmithingCatalog.anyItemName(itemId),
                    contentScale = ContentScale.Fit,
                    colorFilter = oreTint?.let { androidx.compose.ui.graphics.ColorFilter.tint(it, androidx.compose.ui.graphics.BlendMode.Modulate) },
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "$have/$need",
                color = if (ok) Color(0xFFBBF7D0) else Color(0xFFFECACA),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
            )
            if (ok) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(11.dp))
            }
        }
    }
}

private fun Modifier.shopRect(stageW: Dp, stageH: Dp, rect: ShopNormRect): Modifier = this
    .absoluteOffset(x = stageW * rect.x, y = stageH * rect.y)
    .width(stageW * rect.w)
    .height(stageH * rect.h)
