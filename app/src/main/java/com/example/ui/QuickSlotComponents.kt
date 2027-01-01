package com.example.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.InventoryItem
import com.example.game.FarmCatalog
import com.example.game.HERB_SLOT_ID
import com.example.game.MATERIAL_SLOT_ID
import com.example.game.MiningAndSmithingCatalog
import com.example.game.POTION_SLOT_ID
import com.example.game.QUICK_SLOT_COUNT
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.TextMuted

fun potionDrawableRes(templateId: String): Int? = when (templateId) {
    "potion_hp_small" -> R.drawable.ic_potion_hp_small
    "potion_hp_medium" -> R.drawable.ic_potion_hp_medium
    "potion_hp_large" -> R.drawable.ic_potion_hp_large
    "potion_mp_small" -> R.drawable.ic_potion_mp_small
    "potion_mp_medium" -> R.drawable.ic_potion_mp_medium
    "potion_mp_large" -> R.drawable.ic_potion_mp_large
    "potion_str_small" -> R.drawable.ic_potion_str_small
    "potion_str_medium" -> R.drawable.ic_potion_str_medium
    "potion_str_large" -> R.drawable.ic_potion_str_large
    "potion_skl_small" -> R.drawable.ic_potion_skl_small
    "potion_skl_medium" -> R.drawable.ic_potion_skl_medium
    "potion_skl_large" -> R.drawable.ic_potion_skl_large
    "potion_ant_small" -> R.drawable.ic_potion_ant_small
    "potion_ant_medium" -> R.drawable.ic_potion_ant_medium
    "potion_ant_large" -> R.drawable.ic_potion_ant_large
    "potion_agi_small" -> R.drawable.ic_potion_agi_small
    "potion_agi_medium" -> R.drawable.ic_potion_agi_medium
    "potion_agi_large" -> R.drawable.ic_potion_agi_large
    else -> null
}

fun herbDrawableRes(herbId: String): Int? = when (herbId) {
    "herb_red_leaf" -> R.drawable.ic_herb_red_leaf
    "herb_frost_mint" -> R.drawable.ic_herb_frost_mint
    "herb_fire_lotus" -> R.drawable.ic_herb_fire_lotus
    "herb_purple_orchid" -> R.drawable.ic_herb_purple_orchid
    "herb_emerald_fern" -> R.drawable.ic_herb_emerald_fern
    "herb_golden_wheat" -> R.drawable.ic_herb_golden_wheat
    "herb_glow_mushroom" -> R.drawable.ic_herb_glow_mushroom
    "herb_ember_root" -> R.drawable.ic_herb_ember_root
    "herb_crystal_flower" -> R.drawable.ic_herb_crystal_flower
    "herb_shadow_berries" -> R.drawable.ic_herb_shadow_berries
    else -> null
}

fun materialDrawableRes(materialId: String): Int? = when (materialId) {
    // 9 Forging Materials (Ingots, Scrolls, Hammers)
    "mat_ingot_low" -> R.drawable.ic_mat_ingot_low
    "mat_ingot_med" -> R.drawable.ic_mat_ingot_med
    "mat_ingot_high" -> R.drawable.ic_mat_ingot_high
    "mat_scroll_low" -> R.drawable.ic_mat_scroll_low
    "mat_scroll_med" -> R.drawable.ic_mat_scroll_med
    "mat_scroll_high" -> R.drawable.ic_mat_scroll_high
    "mat_hammer_low" -> R.drawable.ic_mat_hammer_low
    "mat_hammer_med" -> R.drawable.ic_mat_hammer_med
    "mat_hammer_high" -> R.drawable.ic_mat_hammer_high
    // 12 Mined Crystals
    "crys_blue_low" -> R.drawable.ic_crys_blue_low
    "crys_blue_med" -> R.drawable.ic_crys_blue_med
    "crys_blue_high" -> R.drawable.ic_crys_blue_high
    "crys_red_low" -> R.drawable.ic_crys_red_low
    "crys_red_med" -> R.drawable.ic_crys_red_med
    "crys_red_high" -> R.drawable.ic_crys_red_high
    "crys_green_low" -> R.drawable.ic_crys_green_low
    "crys_green_med" -> R.drawable.ic_crys_green_med
    "crys_green_high" -> R.drawable.ic_crys_green_high
    "crys_purple_low" -> R.drawable.ic_crys_purple_low
    "crys_purple_med" -> R.drawable.ic_crys_purple_med
    "crys_purple_high" -> R.drawable.ic_crys_purple_high
    // 4 Metallic Ores (Copper, Iron, Silver, Gold)
    "ore_copper" -> R.drawable.ic_mat_ingot_low
    "ore_iron" -> R.drawable.ic_mat_ingot_low
    "ore_silver" -> R.drawable.ic_mat_ingot_med
    "ore_gold" -> R.drawable.ic_mat_ingot_high
    // 12 Tiered Monster Drops (Wolf Fang, Wolf Pelt, Mushroom Dust, Nitrates)
    "drop_wolf_fang" -> R.drawable.ic_drop_wolf_fang
    "drop_wolf_fang_med" -> R.drawable.ic_drop_wolf_fang_med
    "drop_wolf_fang_rare" -> R.drawable.ic_drop_wolf_fang_rare
    "drop_wolf_pelt_low" -> R.drawable.ic_drop_wolf_pelt_low
    "drop_wolf_pelt_med" -> R.drawable.ic_drop_wolf_pelt_med
    "drop_wolf_pelt_rare" -> R.drawable.ic_drop_wolf_pelt_rare
    "drop_shroom_dust_low" -> R.drawable.ic_drop_shroom_dust_low
    "drop_shroom_dust_med" -> R.drawable.ic_drop_shroom_dust_med
    "drop_shroom_dust_rare" -> R.drawable.ic_drop_shroom_dust_rare
    "drop_nitrate_low" -> R.drawable.ic_drop_nitrate_low
    "drop_nitrate_med" -> R.drawable.ic_drop_nitrate_med
    "drop_nitrate_rare" -> R.drawable.ic_drop_nitrate_rare
    // 5 Exclusive Single-Monster Drops
    "drop_grey_horn" -> R.drawable.ic_drop_grey_horn
    "drop_magma_fang" -> R.drawable.ic_drop_magma_fang
    "drop_fire_claw" -> R.drawable.ic_drop_fire_claw
    "drop_frozen_claw" -> R.drawable.ic_drop_frozen_claw
    "drop_bat_wings" -> R.drawable.ic_drop_bat_wings
    // Mining Pickaxe Tool
    MiningAndSmithingCatalog.PICKAXE_TOOL_ID -> R.drawable.ic_tool_pickaxe
    // Farm Seeds & Harvested Crops
    "seed_cabbage", "seed_carrot", "seed_potato" -> R.drawable.ic_herb_shadow_berries
    "seed_wheat", "seed_pumpkin", "seed_melon" -> R.drawable.ic_herb_golden_wheat
    "crop_cabbage" -> R.drawable.ic_herb_emerald_fern
    "crop_wheat" -> R.drawable.ic_herb_golden_wheat
    "crop_carrot" -> R.drawable.ic_herb_ember_root
    "crop_potato" -> R.drawable.ic_herb_ember_root
    "crop_pumpkin" -> R.drawable.ic_herb_fire_lotus
    "crop_melon" -> R.drawable.ic_herb_red_leaf
    else -> null
}

fun crystalDrawableRes(crystalId: String): Int? = materialDrawableRes(crystalId)

fun oreTintColor(itemId: String): Color? = when (itemId) {
    MiningAndSmithingCatalog.ORE_COPPER_ID -> Color(0xFFD97736)
    MiningAndSmithingCatalog.ORE_IRON_ID -> Color(0xFF94A3B8)
    MiningAndSmithingCatalog.ORE_SILVER_ID -> Color(0xFFE2E8F0)
    MiningAndSmithingCatalog.ORE_GOLD_ID -> Color(0xFFFACC15)
    else -> FarmCatalog.cropById(itemId)?.uiColor ?: FarmCatalog.cropBySeedId(itemId)?.uiColor
}

fun InventoryItem.isPotionItem(): Boolean = slotId == POTION_SLOT_ID
fun InventoryItem.isHerbItem(): Boolean = slotId == HERB_SLOT_ID
fun InventoryItem.isMaterialItem(): Boolean = slotId == MATERIAL_SLOT_ID

fun potionCountForTemplate(inventory: List<InventoryItem>, templateId: String): Int =
    inventory.firstOrNull { it.slotId == POTION_SLOT_ID && it.templateId == templateId }?.atkBonus ?: 0

fun herbCountForId(inventory: List<InventoryItem>, herbId: String): Int =
    inventory.firstOrNull { it.slotId == HERB_SLOT_ID && it.templateId == herbId }?.atkBonus ?: 0

fun materialCountForId(inventory: List<InventoryItem>, dropId: String): Int =
    inventory.firstOrNull { it.slotId == MATERIAL_SLOT_ID && it.templateId == dropId }?.atkBonus ?: 0

fun totalCrystalCount(inventory: List<InventoryItem>): Int =
    inventory.filter { it.slotId == MATERIAL_SLOT_ID && it.templateId.startsWith("crys_") }.sumOf { it.atkBonus }

fun hasMiningPickaxe(inventory: List<InventoryItem>): Boolean =
    inventory.any { it.templateId == MiningAndSmithingCatalog.PICKAXE_TOOL_ID && (it.atkBonus > 0 || it.isEquipped) }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OrnateQuickSlotTile(
    slotIndex: Int,
    assignedTemplateId: String?,
    count: Int,
    slotSize: Dp,
    isHovered: Boolean = false,
    isDropTarget: Boolean = false,
    isPending: Boolean = false,
    tag: String = "quick_slot_$slotIndex",
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isHovered -> 1.12f
            pressed -> 0.90f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "quick_slot_scale"
    )
    val potionRes = assignedTemplateId?.let { potionDrawableRes(it) }
    val countShadow = Shadow(color = Color(0xFF000000), offset = Offset(0.8f, 1.2f), blurRadius = 2.5f)
    val fontSizeSp = (slotSize.value * 0.22f).coerceIn(7.5f, 10.5f).sp

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .size(slotSize)
                .scale(scale)
                .then(
                    when {
                        isHovered || isPending -> Modifier.border(1.8.dp, SunGoldBright, RoundedCornerShape(5.dp))
                        isDropTarget -> Modifier.border(1.4.dp, ArcaneCyan.copy(alpha = 0.85f), RoundedCornerShape(5.dp))
                        else -> Modifier
                    }
                )
                .combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .testTag(tag),
            contentAlignment = Alignment.Center
        ) {
            // Subtle dark glass backing inside the square hole so items stand out on snow/grass/dungeon
            Box(
                modifier = Modifier
                    .fillMaxSize(0.76f)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xA60E0D0C))
            )

            // Assigned item icon (real potion bottle PNG)
            if (potionRes != null) {
                Image(
                    painter = painterResource(id = potionRes),
                    contentDescription = assignedTemplateId,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize(0.72f)
                        .padding(bottom = 1.dp)
                        .alpha(if (count > 0) 1f else 0.38f)
                )
            }

            // Ornate bronze diamond frame overlaid cleanly on top
            Image(
                painter = painterResource(id = R.drawable.hud_quick_slot_frame),
                contentDescription = "اختصار ${slotIndex + 1}",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            // Bottom-right solid bronze plaque text: live stack count if filled, or subtle slot index if empty
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = slotSize * 0.045f,
                        bottom = slotSize * 0.055f
                    )
                    .size(width = slotSize * 0.34f, height = slotSize * 0.21f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (assignedTemplateId != null) "$count" else "${slotIndex + 1}",
                    color = when {
                        assignedTemplateId == null -> TextMuted.copy(alpha = 0.72f)
                        count > 0 -> SunGoldBright
                        else -> Color(0xFFFF6B6B)
                    },
                    fontSize = fontSizeSp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    style = TextStyle(shadow = countShadow)
                )
            }
        }
    }
}

@Composable
fun HudQuickSlotsRail(
    quickSlots: List<String?>,
    inventory: List<InventoryItem>,
    isCompactLandscape: Boolean,
    onSlotClick: (Int) -> Unit,
    onSlotLongClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val slotSize = if (isCompactLandscape) 38.dp else 42.dp
    val gap = if (isCompactLandscape) 3.dp else 4.dp

    if (isCompactLandscape) {
        // Compact 3x2 grid flush against the right edge so it fits cleanly between Hero Bar & Combat Arc
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(gap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            for (r in 0..1) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        val tid = quickSlots.getOrNull(idx)
                        val count = tid?.let { potionCountForTemplate(inventory, it) } ?: 0
                        OrnateQuickSlotTile(
                            slotIndex = idx,
                            assignedTemplateId = tid,
                            count = count,
                            slotSize = slotSize,
                            onClick = { onSlotClick(idx) },
                            onLongClick = if (tid != null) ({ onSlotLongClick(idx) }) else null
                        )
                    }
                }
            }
        }
    } else {
        // Ultra-slim vertical 1x6 strip flush against the right edge on portrait screens
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(gap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            for (idx in 0 until QUICK_SLOT_COUNT) {
                val tid = quickSlots.getOrNull(idx)
                val count = tid?.let { potionCountForTemplate(inventory, it) } ?: 0
                OrnateQuickSlotTile(
                    slotIndex = idx,
                    assignedTemplateId = tid,
                    count = count,
                    slotSize = slotSize,
                    onClick = { onSlotClick(idx) },
                    onLongClick = if (tid != null) ({ onSlotLongClick(idx) }) else null
                )
            }
        }
    }
}
