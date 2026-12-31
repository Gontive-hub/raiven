package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.HeroSave
import com.example.data.local.InventoryItem
import com.example.game.AlchemyCatalog
import com.example.game.AlchemyRecipe
import com.example.game.CraftSkillProgress
import com.example.game.PotionCatalog
import com.example.game.PotionEffect
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.EmeraldLife
import com.example.ui.theme.HudNight
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.TextMuted
import kotlinx.coroutines.delay

private const val ALCHEMY_BG_ASPECT = 1280f / 720f

@Composable
fun AlchemyOverlay(
    hero: HeroSave,
    inventory: List<InventoryItem>,
    alchemyProgress: CraftSkillProgress = CraftSkillProgress(),
    embeddedInBag: Boolean = false,
    onCraft: (AlchemyRecipe) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!embeddedInBag) {
        BackHandler(onBack = onClose)
    }

    var selectedFilter by remember { mutableStateOf<PotionEffect?>(null) }
    var selectedRecipe by remember { mutableStateOf(AlchemyCatalog.recipes.first()) }
    var craftFlash by remember { mutableStateOf(false) }

    LaunchedEffect(craftFlash) {
        if (craftFlash) {
            delay(420)
            craftFlash = false
        }
    }

    val filteredRecipes = remember(selectedFilter) {
        if (selectedFilter == null) AlchemyCatalog.recipes
        else AlchemyCatalog.recipes.filter { PotionCatalog.byId(it.outputPotionId)?.effect == selectedFilter }
    }

    val h1Def = AlchemyCatalog.herbById(selectedRecipe.herb1Id)
    val h2Def = AlchemyCatalog.herbById(selectedRecipe.herb2Id)
    val dropDef = AlchemyCatalog.dropById(selectedRecipe.dropId)
    val outDef = PotionCatalog.byId(selectedRecipe.outputPotionId)

    val haveH1 = h1Def?.let { herbCountForId(inventory, it.id) } ?: 0
    val haveH2 = h2Def?.let { herbCountForId(inventory, it.id) } ?: 0
    val haveDrop = dropDef?.let { materialCountForId(inventory, it.id) } ?: 0
    val haveOut = outDef?.let { potionCountForTemplate(inventory, it.id) } ?: 0

    val herbsEnough = if (selectedRecipe.herb1Id == selectedRecipe.herb2Id) {
        haveH1 >= selectedRecipe.herb1Count + selectedRecipe.herb2Count
    } else {
        haveH1 >= selectedRecipe.herb1Count && haveH2 >= selectedRecipe.herb2Count
    }
    val levelUnlocked = alchemyProgress.level >= selectedRecipe.requiredAlchemyLevel
    val canCraft = levelUnlocked && herbsEnough && haveDrop >= selectedRecipe.dropCount && hero.gold >= selectedRecipe.goldCost

    Box(
        modifier = if (embeddedInBag) {
            modifier.fillMaxSize()
        } else {
            modifier
                .fillMaxSize()
                .background(Color(0xE806080B))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
        },
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = if (embeddedInBag) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            },
            contentAlignment = Alignment.Center
        ) {
            val maxWFromH = maxHeight * ALCHEMY_BG_ASPECT
            val sceneW = minOf(maxWidth, maxWFromH)
            val sceneH = sceneW / ALCHEMY_BG_ASPECT

            // Lock outer frame to LTR so coordinates match bg_alchemy_panel.jpg pixels identically!
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .width(sceneW)
                        .height(sceneH)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, Color(0xAA8C6D3F), RoundedCornerShape(14.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    // Full illustrated alchemy workshop + ornate 3-slot wooden crafting panel on the right
                    Image(
                        painter = painterResource(id = R.drawable.bg_alchemy_panel),
                        contentDescription = "منضدة الخيميائي",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top-left close button + gold balance pill
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .testTag("close_alchemy_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xDD1A1410))
                                .border(1.4.dp, SunGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = SunGoldBright, modifier = Modifier.size(18.dp))
                        }
                    }

                    // LEFT SIDE: Compact translucent Recipe Selector over the workshop background
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Column(
                            modifier = Modifier
                                .absoluteOffset(x = sceneW * 0.02f, y = sceneH * 0.14f)
                                .width(sceneW * 0.56f)
                                .fillMaxHeight(0.82f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xCC16110D))
                                .border(1.2.dp, Color(0xAA9C7A47), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الخيميائي (م.${alchemyProgress.level})",
                                    color = EmeraldLife,
                                    fontSize = (sceneW.value * 0.019f).coerceIn(10.5f, 14.5f).sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "الذهب: ${hero.gold}",
                                    color = SunGold,
                                    fontSize = (sceneW.value * 0.0145f).coerceIn(8.5f, 11.5f).sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Alchemy XP Progress Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { alchemyProgress.fraction },
                                    color = EmeraldLife,
                                    trackColor = Color(0xFF0E0B09),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Text(
                                    text = "${alchemyProgress.xp}/${alchemyProgress.xpNeeded} XP",
                                    color = Color(0xFFB7F0CB),
                                    fontSize = (sceneW.value * 0.012f).coerceIn(7.5f, 9.5f).sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Effect Filter Chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilterChipPill("الكل", selectedFilter == null, Modifier.weight(1f)) { selectedFilter = null }
                                FilterChipPill("قوة", selectedFilter == PotionEffect.STRENGTH, Modifier.weight(1f)) { selectedFilter = PotionEffect.STRENGTH }
                                FilterChipPill("رشاقة", selectedFilter == PotionEffect.AGILITY, Modifier.weight(1f)) { selectedFilter = PotionEffect.AGILITY }
                                FilterChipPill("مهارة", selectedFilter == PotionEffect.SKILL, Modifier.weight(1f)) { selectedFilter = PotionEffect.SKILL }
                                FilterChipPill("سموم", selectedFilter == PotionEffect.ANTIDOTE, Modifier.weight(1f)) { selectedFilter = PotionEffect.ANTIDOTE }
                            }

                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(filteredRecipes) { recipe ->
                                    val def = PotionCatalog.byId(recipe.outputPotionId) ?: return@items
                                    val isSel = selectedRecipe.outputPotionId == recipe.outputPotionId
                                    val h1c = herbCountForId(inventory, recipe.herb1Id)
                                    val h2c = herbCountForId(inventory, recipe.herb2Id)
                                    val dc = materialCountForId(inventory, recipe.dropId)
                                    val reqMet = alchemyProgress.level >= recipe.requiredAlchemyLevel
                                    val herbsMet = if (recipe.herb1Id == recipe.herb2Id) {
                                        h1c >= recipe.herb1Count + recipe.herb2Count
                                    } else {
                                        h1c >= recipe.herb1Count && h2c >= recipe.herb2Count
                                    }
                                    val ok = reqMet && herbsMet && dc >= recipe.dropCount && hero.gold >= recipe.goldCost
                                    val potRes = potionDrawableRes(def.id)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSel) Color(0xFF3A2B18) else Color(0xAA211A14))
                                            .border(
                                                width = if (isSel) 1.6.dp else 1.dp,
                                                color = if (isSel) SunGoldBright else if (ok) EmeraldLife.copy(alpha = 0.7f) else if (!reqMet) Color(0x66C084FC) else Color(0x665E4A32),
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable { selectedRecipe = recipe }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                            .testTag("alchemy_recipe_${def.id}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (potRes != null) {
                                            Image(
                                                painter = painterResource(id = potRes),
                                                contentDescription = def.nameAr,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .size((sceneH.value * 0.085f).coerceIn(24f, 36f).dp)
                                                    .alpha(if (reqMet) 1f else 0.5f)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = def.nameAr,
                                                color = if (isSel) SunGoldBright else if (reqMet) Color(0xFFF3E4C6) else TextMuted,
                                                fontSize = (sceneW.value * 0.0155f).coerceIn(9.5f, 12f).sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val desc = when (def.effect) {
                                                PotionEffect.STRENGTH -> "+${def.buffPct}% هجوم (${def.durationSec.toInt()}ث)"
                                                PotionEffect.AGILITY -> "+${def.buffPct}% سرعة (${def.durationSec.toInt()}ث)"
                                                PotionEffect.SKILL -> "+${def.buffPct}% مهارات (${def.durationSec.toInt()}ث)"
                                                PotionEffect.ANTIDOTE -> "يزيل السم +${def.restoreAmount} HP"
                                                else -> ""
                                            }
                                            Text(
                                                text = "$desc • ${recipe.goldCost} ذهب • +${recipe.xpReward} XP",
                                                color = TextMuted,
                                                fontSize = (sceneW.value * 0.012f).coerceIn(7.2f, 9.8f).sp,
                                                maxLines = 1
                                            )
                                        }
                                        Surface(
                                            color = when {
                                                !reqMet -> Color(0xFF3B1F4A)
                                                ok -> Color(0xFF14532D)
                                                else -> Color(0xFF2D251E)
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                if (!reqMet) {
                                                    Icon(
                                                        Icons.Default.Lock,
                                                        contentDescription = null,
                                                        tint = Color(0xFFD8B4FE),
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                }
                                                Text(
                                                    text = when {
                                                        !reqMet -> "م.${recipe.requiredAlchemyLevel}"
                                                        ok -> "جاهز"
                                                        else -> "ناقص"
                                                    },
                                                    color = when {
                                                        !reqMet -> Color(0xFFD8B4FE)
                                                        ok -> EmeraldLife
                                                        else -> TextMuted
                                                    },
                                                    fontSize = (sceneW.value * 0.012f).coerceIn(7.5f, 9.5f).sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // RIGHT SIDE: Exact Pixel-Mapped Ornate Wooden Crafting Panel on bg_alchemy_panel.jpg
                    // Top-Left Slot (Herb 1): norm (0.659, 0.172) -> w=0.068, h=0.121
                    AlchemyIngredientSlot(
                        x = sceneW * 0.659f,
                        y = sceneH * 0.172f,
                        w = sceneW * 0.068f,
                        h = sceneH * 0.121f,
                        drawableRes = h1Def?.let { herbDrawableRes(it.id) },
                        fallbackLabel = h1Def?.nameAr ?: "",
                        have = haveH1,
                        need = selectedRecipe.herb1Count
                    )
                    // Top-Center Slot (Monster Drop): norm (0.758, 0.258) -> w=0.070, h=0.124
                    AlchemyIngredientSlot(
                        x = sceneW * 0.758f,
                        y = sceneH * 0.258f,
                        w = sceneW * 0.070f,
                        h = sceneH * 0.124f,
                        drawableRes = null,
                        fallbackLabel = dropDef?.nameAr ?: "",
                        have = haveDrop,
                        need = selectedRecipe.dropCount,
                        isMonsterDrop = true
                    )
                    // Top-Right Slot (Herb 2): norm (0.858, 0.172) -> w=0.068, h=0.121
                    AlchemyIngredientSlot(
                        x = sceneW * 0.858f,
                        y = sceneH * 0.172f,
                        w = sceneW * 0.068f,
                        h = sceneH * 0.121f,
                        drawableRes = h2Def?.let { herbDrawableRes(it.id) },
                        fallbackLabel = h2Def?.nameAr ?: "",
                        have = haveH2,
                        need = selectedRecipe.herb2Count
                    )

                    // Circular Output Medallion: norm (0.751, 0.522) -> w=0.083, h=0.149
                    val flashColor by animateColorAsState(
                        targetValue = if (craftFlash) Color(0x884ADE80) else Color.Transparent,
                        animationSpec = tween(durationMillis = if (craftFlash) 90 else 320),
                        label = "craftFlash"
                    )
                    Box(
                        modifier = Modifier
                            .absoluteOffset(x = sceneW * 0.751f, y = sceneH * 0.522f)
                            .width(sceneW * 0.083f)
                            .height(sceneH * 0.149f)
                            .clip(CircleShape)
                            .background(flashColor),
                        contentAlignment = Alignment.Center
                    ) {
                        val outRes = outDef?.let { potionDrawableRes(it.id) }
                        if (outRes != null) {
                            Image(
                                painter = painterResource(id = outRes),
                                contentDescription = outDef.nameAr,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize(0.84f)
                                    .alpha(if (canCraft) 1f else 0.7f)
                            )
                        }
                        if (haveOut > 0) {
                            Text(
                                text = "×$haveOut",
                                color = SunGoldBright,
                                fontSize = (sceneW.value * 0.015f).coerceIn(8f, 11f).sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 3f)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 2.dp)
                            )
                        }
                    }

                    // Bottom glowing green Craft Button: norm (0.676, 0.786) -> w=0.234, h=0.078
                    val craftInteraction = remember { MutableInteractionSource() }
                    val craftPressed by craftInteraction.collectIsPressedAsState()
                    val craftScale by animateFloatAsState(
                        targetValue = if (craftPressed && canCraft) 0.94f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "craftBtnScale"
                    )
                    val hitH = maxOf(48.dp, sceneH * 0.085f)
                    Box(
                        modifier = Modifier
                            .absoluteOffset(
                                x = sceneW * 0.676f,
                                y = sceneH * 0.825f - hitH / 2f
                            )
                            .width(sceneW * 0.234f)
                            .height(hitH)
                            .scale(craftScale)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (canCraft) Color.Transparent else Color(0x88101412))
                            .clickable(
                                enabled = canCraft,
                                role = Role.Button,
                                interactionSource = craftInteraction,
                                indication = null,
                                onClick = {
                                    onCraft(selectedRecipe)
                                    craftFlash = true
                                }
                            )
                            .testTag("alchemy_craft_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = when {
                                    !levelUnlocked -> "يتطلب م.${selectedRecipe.requiredAlchemyLevel}"
                                    canCraft -> "اصنع الجرعة"
                                    else -> "مكونات ناقصة"
                                },
                                style = TextStyle(
                                    color = if (canCraft) Color(0xFFF3FFE8) else if (!levelUnlocked) Color(0xFFE9D5FF) else Color(0xFFB5A99A),
                                    fontSize = (sceneW.value * 0.0185f).coerceIn(9.5f, 14f).sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    shadow = Shadow(Color(0xEE001809), Offset(0f, 1.5f), 4f)
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) Color(0xFF14532D) else Color(0xAA251D16),
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, if (active) EmeraldLife else Color(0x66785F3C)),
        modifier = modifier
            .height(26.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (active) EmeraldLife else Color(0xFFD8C6A8),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AlchemyIngredientSlot(
    x: Dp,
    y: Dp,
    w: Dp,
    h: Dp,
    drawableRes: Int?,
    fallbackLabel: String,
    have: Int,
    need: Int,
    isMonsterDrop: Boolean = false
) {
    val ok = have >= need
    Box(
        modifier = Modifier
            .absoluteOffset(x = x, y = y)
            .width(w)
            .height(h)
            .clip(RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (drawableRes != null) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = fallbackLabel,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize(0.84f)
                    .padding(bottom = 8.dp)
                    .alpha(if (ok) 1f else 0.55f)
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                Icon(
                    Icons.Default.Science,
                    contentDescription = fallbackLabel,
                    tint = if (isMonsterDrop) SunGoldBright else ArcaneCyan,
                    modifier = Modifier.size(minOf(w, h) * 0.40f)
                )
                Text(
                    text = fallbackLabel,
                    color = Color(0xFFF3E4C6),
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    lineHeight = 8.sp,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = "$have/$need",
            color = if (ok) EmeraldLife else Color(0xFFFF6B6B),
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 3f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .background(Color(0xBB0D0A08), RoundedCornerShape(3.dp))
                .padding(horizontal = 3.dp)
        )
    }
}
