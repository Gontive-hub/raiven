package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.HeroSave
import com.example.data.local.InventoryItem
import com.example.game.FarmCatalog
import com.example.game.FarmPlotStage
import com.example.game.GameCatalog
import com.example.game.GamePanel
import com.example.game.HeroClass
import com.example.game.HudSnapshot
import com.example.game.NpcRole
import com.example.game.QUICK_SLOT_COUNT
import com.example.ui.theme.ArcaneBlue
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.CrimsonHp
import com.example.ui.theme.EmeraldLife
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudNight
import com.example.ui.theme.HudNightGlass
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.XpAmber
import com.example.viewmodel.ComputedStats
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun GameHudOverlay(
    hero: HeroSave,
    stats: ComputedStats,
    snapshot: HudSnapshot,
    isMuted: Boolean,
    toastMessage: String?,
    onJoystickMove: (Float, Float) -> Unit,
    onAttackClick: () -> Unit,
    onSkillClick: (Int) -> Unit,
    onCycleTarget: () -> Unit,
    onToggleAutoHunt: () -> Unit,
    onToggleMount: () -> Unit,
    onOpenPanel: (GamePanel) -> Unit,
    onInteractNpc: () -> Unit,
    onEnterPortal: () -> Unit,
    onToggleMute: () -> Unit,
    onReturnToMenu: () -> Unit,
    onRespawn: () -> Unit,
    inventory: List<InventoryItem> = emptyList(),
    quickSlots: List<String?> = List(QUICK_SLOT_COUNT) { null },
    onQuickSlotClick: (Int) -> Unit = {},
    onQuickSlotLongClick: (Int) -> Unit = {},
    onHarvestHerb: () -> Unit = {},
    onMineCrystal: () -> Unit = {},
    onCollectLoot: (Int?) -> Unit = {},
    isPickaxeEquipped: Boolean = false,
    onTillFarmPlot: () -> Unit = {},
    onPlantSeed: (String) -> Unit = {},
    onHarvestFarmPlot: () -> Unit = {},
    onOpenSeedShop: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val heroClass = HeroClass.fromId(hero.heroClassId)
    val density = LocalDensity.current
    val hasPickaxe = remember(inventory) { hasMiningPickaxe(inventory) }
    val pickaxeReady = hasPickaxe && (isPickaxeEquipped || snapshot.isPickaxeEquipped)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullW = constraints.maxWidth.toFloat()
        val fullH = constraints.maxHeight.toFloat()

        // 1 & 2. World-space projected labels and floating popups in LTR physical screen coordinates
        // (prevents RTL Alignment.TopStart from shifting absoluteOffset relative to the right screen edge).
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopStart
            ) {
                // Nearby gatherable herb label only (no 2D plant PNG image stamped on the ground; real 3D glowing plants render in world space)
                snapshot.herbMarkers.forEach { hm ->
                    if (hm.isNearby) {
                        key("herb_${hm.uid}") {
                            val px = (hm.screenX * fullW).roundToInt()
                            val py = (hm.screenY * fullH).roundToInt()
                            val herbColor = when (hm.herbId) {
                                "herb_red_leaf", "herb_fire_lotus" -> Color(0xFFFF6B4A)
                                "herb_golden_wheat" -> Color(0xFFFDE047)
                                "herb_ember_root" -> Color(0xFFFB923C)
                                "herb_glow_mushroom", "herb_frost_mint", "herb_crystal_flower" -> Color(0xFF7DD3FC)
                                "herb_purple_orchid", "herb_shadow_berries" -> Color(0xFFC084FC)
                                else -> Color(0xFF4ADE80)
                            }
                            Box(
                                modifier = Modifier
                                    .layout { measurable, constraints ->
                                        val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                                        layout(0, 0) {
                                            placeable.place(px - placeable.width / 2, py - placeable.height)
                                        }
                                    }
                                    .minimumInteractiveComponentSize()
                                    .clickable { onHarvestHerb() },
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Surface(
                                    color = Color(0xCC0D1B18),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, herbColor.copy(alpha = 0.78f))
                                ) {
                                    Text(
                                        text = hm.nameAr,
                                        color = herbColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 3f))
                                    )
                                }
                            }
                        }
                    }
                }

                // Nearby cave crystal/ore label only (no 2D stone PNG image stamped on top of the 3D crystal)
                snapshot.crystalMarkers.forEach { cm ->
                    if (cm.isNearby) {
                        key("crys_${cm.uid}") {
                            val px = (cm.screenX * fullW).roundToInt()
                            val py = (cm.screenY * fullH).roundToInt()
                            val oreTint = oreTintColor(cm.crystalId)
                            val labelText = when {
                                snapshot.isMining -> "طرق ${snapshot.miningHitsDone}/${snapshot.miningHitsTotal}"
                                !hasPickaxe -> "${cm.nameAr} (يتطلب فأس)"
                                !pickaxeReady -> "ركّب الفأس: ${cm.nameAr}"
                                else -> "${cm.nameAr} (م.${cm.requiredLevel})"
                            }
                            val labelColor = when {
                                !hasPickaxe -> Color(0xFFFBBF24)
                                !pickaxeReady -> Color(0xFFFDE047)
                                oreTint != null -> oreTint
                                else -> Color(0xFF7DD3FC)
                            }
                            Box(
                                modifier = Modifier
                                    .layout { measurable, constraints ->
                                        val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                                        layout(0, 0) {
                                            placeable.place(px - placeable.width / 2, py - placeable.height)
                                        }
                                    }
                                    .minimumInteractiveComponentSize()
                                    .clickable { onMineCrystal() },
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Surface(
                                    color = Color(0xCC0D1824),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, labelColor.copy(alpha = 0.72f))
                                ) {
                                    Text(
                                        text = labelText,
                                        color = labelColor,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 3f)),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Ground Monster Loot Drops (collectible only by player choice/tap)
                snapshot.lootMarkers.forEach { lm ->
                    val matIconRes = lm.dropMaterialId?.let { materialDrawableRes(it) }
                    val accentColor = when {
                        lm.dropMaterialId != null -> lm.rarity?.color ?: Color(0xFF4ADE80)
                        lm.rarity != null -> lm.rarity.color
                        else -> SunGoldBright
                    }
                    key("loot_${lm.uid}") {
                        val px = (lm.screenX * fullW).roundToInt()
                        val py = (lm.screenY * fullH).roundToInt()
                        Box(
                            modifier = Modifier
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                                    layout(0, 0) {
                                        placeable.place(px - placeable.width / 2, py - placeable.height)
                                    }
                                }
                                .minimumInteractiveComponentSize()
                                .clickable { onCollectLoot(lm.uid) }
                                .testTag("world_loot_${lm.uid}"),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Surface(
                                color = if (lm.isNearby) Color(0xEC2B1A0B) else Color(0xCC120D08),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    if (lm.isNearby) 1.5.dp else 1.dp,
                                    accentColor.copy(alpha = if (lm.isNearby) 0.95f else 0.72f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (matIconRes != null) {
                                        val matTint = lm.dropMaterialId?.let { oreTintColor(it) }
                                        Image(
                                            painter = painterResource(id = matIconRes),
                                            contentDescription = lm.labelAr,
                                            contentScale = ContentScale.Fit,
                                            colorFilter = matTint?.let { ColorFilter.tint(it, BlendMode.Modulate) },
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (lm.goldAmount > 0 && lm.rarity == null) {
                                                Icons.Default.Star
                                            } else {
                                                Icons.Default.ShoppingBag
                                            },
                                            contentDescription = lm.labelAr,
                                            tint = accentColor,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Text(
                                        text = lm.labelAr,
                                        color = accentColor,
                                        fontSize = if (lm.isNearby) 10.sp else 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 2f))
                                    )
                                }
                            }
                        }
                    }
                }

                snapshot.worldLabels.forEach { label ->
                    key(label.id) {
                        val px = (label.screenX * fullW).roundToInt()
                        val py = (label.screenY * fullH).roundToInt()
                        val isMonsterLabel = !label.isPortal && !label.isNpc && !label.isStair
                        val levelTextColor = when (label.levelDiffColorKind) {
                            3 -> Color(0xFFC62828) // Dark red: monster >= +10 levels
                            2 -> Color(0xFFFDE047) // Yellow: monster +1..+9 levels
                            1 -> Color(0xFF4ADE80) // Green: monster <= player level
                            else -> if (label.isBoss) SunGoldBright else TextPrimary
                        }
                        val labelShadow = Shadow(
                            color = Color(0xEE000000),
                            offset = Offset(1.5f, 2f),
                            blurRadius = 4f
                        )
                        Box(
                            modifier = Modifier.layout { measurable, constraints ->
                                val placeable = measurable.measure(
                                    constraints.copy(minWidth = 0, minHeight = 0)
                                )
                                layout(0, 0) {
                                    placeable.place(px - placeable.width / 2, py - placeable.height)
                                }
                            },
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (label.hasQuestMarker) {
                                        Text(
                                            text = if (label.isNpc) "!" else "★",
                                            color = SunGoldBright,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            style = TextStyle(shadow = labelShadow)
                                        )
                                    }
                                    if (isMonsterLabel) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            label.level?.let { lvl ->
                                                Text(
                                                    text = "Lv.$lvl",
                                                    color = levelTextColor,
                                                    fontSize = if (label.isBoss) 11.sp else 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    style = TextStyle(shadow = labelShadow)
                                                )
                                            }
                                            Text(
                                                text = if (label.isBoss && label.subText != null) "👑 ${label.text}" else label.text,
                                                color = levelTextColor,
                                                fontSize = if (label.isBoss) 12.sp else 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = TextStyle(shadow = labelShadow)
                                            )
                                        }
                                    } else {
                                        Surface(
                                            color = when {
                                                label.isPortal -> Color(0xCC0D4A68)
                                                label.isStair -> if (label.isBoss) Color(0xCC56181A) else Color(0xCC2E2418)
                                                else -> Color(0xCC4B3610)
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            border = when {
                                                label.isSelected -> BorderStroke(1.5.dp, SunGoldBright)
                                                label.isStair -> BorderStroke(1.dp, if (label.isBoss) Color(0xFFEF6C57) else SunGoldBright.copy(alpha = 0.72f))
                                                else -> null
                                            }
                                        ) {
                                            Text(
                                                text = label.text,
                                                color = when {
                                                    label.isPortal -> ArcaneCyan
                                                    label.isStair && label.isBoss -> Color(0xFFFFB4A2)
                                                    else -> SunGoldBright
                                                },
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    label.hpFraction?.let { frac ->
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .width(if (label.isBoss) 82.dp else 52.dp)
                                                .height(if (label.isBoss) 6.dp else 4.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xBB000000))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(frac.coerceIn(0f, 1f))
                                                    .height(6.dp)
                                                    .background(if (label.isBoss) SunGold else CrimsonHp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                snapshot.floatingTexts.forEach { pop ->
                    key(pop.id) {
                        val px = (pop.screenX * fullW).roundToInt()
                        val py = (pop.screenY * fullH).roundToInt()
                        Text(
                            text = pop.text,
                            color = Color(pop.color),
                            fontWeight = FontWeight.Bold,
                            fontSize = if (pop.isCrit) 19.sp else 14.sp,
                            modifier = Modifier
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(
                                        constraints.copy(minWidth = 0, minHeight = 0)
                                    )
                                    layout(0, 0) {
                                        placeable.place(px - placeable.width / 2, py - placeable.height / 2)
                                    }
                                }
                                .alpha(pop.alpha)
                        )
                    }
                }
            }
        }

        // 3. Safe-area HUD controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val isWideScreen = this@BoxWithConstraints.maxWidth >= 560.dp
            val isCompactLandscape = this@BoxWithConstraints.maxHeight < 520.dp
            val hudArtIconSize = if (isCompactLandscape) 46.dp else 54.dp

            // Top bar: Ornate Hero Status Bar + custom quick icons underneath (RIGHT in RTL) & Minimap Radar (LEFT in RTL)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Hero Status Bar + Shop/Bag/Quests/Mount icons directly underneath (Start = Right in RTL)
                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    OrnateHeroStatusBar(
                        hero = hero,
                        stats = stats,
                        heroClass = heroClass,
                        barWidth = when {
                            isCompactLandscape -> 222.dp
                            isWideScreen -> 264.dp
                            else -> 242.dp
                        }
                    )
                    // Custom fantasy icon bar underneath player status: Shop, Bag, Quests + Mount toggle
                    Row(
                        modifier = Modifier.padding(start = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HudArtIconButton(
                            drawableRes = R.drawable.ic_hud_shop,
                            label = stringResource(R.string.hud_shop),
                            tag = "btn_open_shop",
                            iconSize = hudArtIconSize,
                            onClick = { onOpenPanel(GamePanel.SHOP) }
                        )
                        Box(contentAlignment = Alignment.TopEnd) {
                            HudArtIconButton(
                                drawableRes = R.drawable.ic_hud_bag,
                                label = stringResource(R.string.hud_bag),
                                tag = "btn_open_bag",
                                iconSize = hudArtIconSize,
                                onClick = { onOpenPanel(GamePanel.INVENTORY) }
                            )
                            if (hero.skillPoints > 0) {
                                Surface(
                                    color = SunGoldBright,
                                    shape = CircleShape,
                                    border = BorderStroke(1.2.dp, HudNight),
                                    modifier = Modifier.size(18.dp)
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
                        HudArtIconButton(
                            drawableRes = R.drawable.ic_hud_quests,
                            label = stringResource(R.string.hud_quests),
                            tag = "btn_open_quests",
                            iconSize = hudArtIconSize,
                            onClick = { onOpenPanel(GamePanel.QUESTS) }
                        )
                        SideQuickButton(
                            icon = if (snapshot.isMounted) Icons.Default.Speed else Icons.Default.Pets,
                            label = stringResource(if (snapshot.isMounted) R.string.hud_dismount else R.string.hud_mount),
                            tint = if (snapshot.isMounted) EmeraldLife else SunGoldBright,
                            tag = "mount_toggle_button",
                            onClick = onToggleMount
                        )
                    }
                    // Active Alchemy Buffs & Poison Indicator
                    if (snapshot.isPoisoned || snapshot.activeBuffs.isNotEmpty()) {
                        Row(
                            modifier = Modifier.padding(start = 6.dp, top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (snapshot.isPoisoned) {
                                Surface(
                                    color = Color(0xDD14532D),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Color(0xFF4ADE80))
                                ) {
                                    Text(
                                        text = "مسموم!",
                                        color = Color(0xFF86EFAC),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            snapshot.activeBuffs.forEach { buff ->
                                val col = when (buff.effect) {
                                    com.example.game.PotionEffect.STRENGTH -> Color(0xFFFF9800)
                                    com.example.game.PotionEffect.AGILITY -> Color(0xFFFFEB3B)
                                    com.example.game.PotionEffect.SKILL -> Color(0xFFD946EF)
                                    else -> EmeraldLife
                                }
                                Surface(
                                    color = Color(0xCC121417),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, col)
                                ) {
                                    Text(
                                        text = if (buff.bonusPct > 0) "${buff.nameAr} +${buff.bonusPct}% (${buff.remainingSec.toInt()}ث)"
                                        else "${buff.nameAr} (${buff.remainingSec.toInt()}ث)",
                                        color = col,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Minimap Radar + utility icons (End = Left in RTL)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onToggleMute,
                            modifier = Modifier
                                .background(HudNightGlass, CircleShape)
                                .testTag("hud_mute_button")
                        ) {
                            Icon(
                                if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "الصوت",
                                tint = if (isMuted) TextSecondary else ArcaneCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onReturnToMenu,
                            modifier = Modifier
                                .background(HudNightGlass, CircleShape)
                                .testTag("hud_menu_button")
                        ) {
                            Icon(Icons.Default.Home, contentDescription = stringResource(R.string.hud_menu), tint = SunGold, modifier = Modifier.size(18.dp))
                        }
                    }
                    MinimapRadar(
                        zoneName = snapshot.currentZone.nameAr,
                        snapshot = snapshot,
                        frameWidth = if (isCompactLandscape) 104.dp else 118.dp,
                        onClick = { onOpenPanel(GamePanel.MAP) }
                    )
                }
            }

            // Target Monster HP bar (ornate dragon bronze frame centered at top)
            val targetBarWidth = if (isWideScreen) {
                (this@BoxWithConstraints.maxWidth - (if (isCompactLandscape) 356.dp else 412.dp)).coerceIn(216.dp, 316.dp)
            } else {
                286.dp
            }
            AnimatedVisibility(
                visible = snapshot.targetName != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (isWideScreen) 4.dp else 166.dp)
            ) {
                OrnateTargetMonsterBar(
                    name = snapshot.targetName ?: "",
                    level = snapshot.targetLevel,
                    hpFraction = snapshot.targetHpFraction,
                    hpText = snapshot.targetHpText,
                    isBoss = snapshot.targetIsBoss,
                    levelDiffColorKind = snapshot.targetLevelDiffColorKind,
                    barWidth = targetBarWidth
                )
            }

            // Right-edge compact 6-slot ornate shortcut bar (Start = visual RIGHT edge in RTL)
            HudQuickSlotsRail(
                quickSlots = quickSlots,
                inventory = inventory,
                isCompactLandscape = isCompactLandscape,
                onSlotClick = onQuickSlotClick,
                onSlotLongClick = onQuickSlotLongClick,
                modifier = if (isCompactLandscape) {
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 144.dp)
                } else {
                    Modifier.align(Alignment.CenterStart)
                }
            )

            // Toast notification banner
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (isWideScreen) 78.dp else 228.dp)
            ) {
                Surface(
                    color = Color(0xE611223E),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, SunGold)
                ) {
                    Text(
                        text = toastMessage ?: "",
                        color = SunGoldBright,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }

            // Contextual Interact / Gather Herb / Mine Crystal / Pick Loot / Portal / Ornate NPC Talk Bar
            val nearbyCrystalName = snapshot.nearbyCrystalName
            val nearbyCrystalReq = snapshot.nearbyCrystalReqLevel
            val nearbyHerbName = snapshot.nearbyHerbName
            val nearbyLootLabel = snapshot.nearbyLootLabel
            val nearbyLootUid = snapshot.nearbyLootUid
            val nearbyPortal = snapshot.nearbyPortal
            val nearbyNpc = snapshot.nearbyNpcName
            if (nearbyCrystalName != null || nearbyHerbName != null || nearbyLootLabel != null || nearbyPortal != null) {
                val (bgCol, borderCol, labelTxt, actionFn) = when {
                    nearbyCrystalName != null -> when {
                        snapshot.isMining -> QuadContext(
                            Color(0xE60B4A6E),
                            Color(0xFF7DD3FC),
                            "جاري التعدين (${snapshot.miningHitsDone}/${snapshot.miningHitsTotal}): $nearbyCrystalName",
                            onMineCrystal
                        )
                        !hasPickaxe -> QuadContext(
                            Color(0xE65C2D0C),
                            Color(0xFFF59E0B),
                            "يتطلب شراء فأس التعدين: $nearbyCrystalName",
                            onMineCrystal
                        )
                        !pickaxeReady -> QuadContext(
                            Color(0xE61E3A5F),
                            Color(0xFFFDE047),
                            "اضغط لتركيب الفأس: $nearbyCrystalName",
                            onMineCrystal
                        )
                        else -> QuadContext(
                            Color(0xE60C4A6E),
                            Color(0xFF38BDF8),
                            "تعدين بالفأس: $nearbyCrystalName (م.$nearbyCrystalReq)",
                            onMineCrystal
                        )
                    }
                    nearbyHerbName != null -> QuadContext(
                        Color(0xE614532D),
                        Color(0xFF4ADE80),
                        "جمع: $nearbyHerbName",
                        onHarvestHerb
                    )
                    nearbyLootLabel != null -> QuadContext(
                        Color(0xE64A2C0A),
                        SunGoldBright,
                        "التقاط: $nearbyLootLabel",
                        { onCollectLoot(nearbyLootUid) }
                    )
                    else -> QuadContext(
                        Color(0xE60B4F6C),
                        ArcaneCyan,
                        "انتقال: ${nearbyPortal!!.labelAr}",
                        onEnterPortal
                    )
                }
                val contextIcon = when {
                    nearbyCrystalName != null -> Icons.Default.Build
                    nearbyHerbName != null -> Icons.Default.AutoAwesome
                    nearbyLootLabel != null -> Icons.Default.ShoppingBag
                    else -> Icons.Default.Explore
                }
                Surface(
                    color = bgCol,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.5.dp, borderCol),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 148.dp)
                        .clickable { actionFn() }
                        .testTag("interact_context_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            contextIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = labelTxt,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            } else if (snapshot.nearbyFarmPlotIndex != null && snapshot.nearbyFarmPlotStage != null) {
                val stage = snapshot.nearbyFarmPlotStage
                val cropName = snapshot.nearbyFarmPlotCropName ?: "محصول"
                when (stage) {
                    FarmPlotStage.EMPTY -> {
                        Surface(
                            color = Color(0xE6452C14),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.5.dp, Color(0xFFF59E0B)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 148.dp)
                                .clickable { onTillFarmPlot() }
                                .testTag("farm_till_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Build, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(18.dp))
                                Text("حرث المربع", color = Color.White, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    FarmPlotStage.TILLED -> {
                        val ownedSeeds = remember(inventory) {
                            FarmCatalog.crops.filter { materialCountForId(inventory, it.seedId) > 0 }
                        }
                        if (ownedSeeds.isEmpty()) {
                            Surface(
                                color = Color(0xE62E2212),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.5.dp, SunGold),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 148.dp)
                                    .clickable { onOpenSeedShop() }
                                    .testTag("farm_buy_seeds_hint")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Storefront, contentDescription = null, tint = SunGoldBright, modifier = Modifier.size(18.dp))
                                    Text("لا توجد بذور • اشترِ من تاجر البذور", color = SunGoldBright, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        } else {
                            Surface(
                                color = Color(0xE6162611),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.4.dp, Color(0xFF84CC16)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 144.dp, start = 12.dp, end = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ownedSeeds.take(4).forEach { crop ->
                                        val qty = materialCountForId(inventory, crop.seedId)
                                        Surface(
                                            color = Color(0xFF28421B),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, crop.uiColor.copy(alpha = 0.8f)),
                                            modifier = Modifier
                                                .clickable { onPlantSeed(crop.seedId) }
                                                .testTag("farm_plant_${crop.seedId}")
                                        ) {
                                            Text(
                                                text = "ازرع ${crop.nameAr} ($qty)",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    FarmPlotStage.GROWING -> {
                        Surface(
                            color = Color(0xE6143318),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.4.dp, Color(0xFF4ADE80)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 148.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF86EFAC), modifier = Modifier.size(16.dp))
                                Text(
                                    text = "ينمو $cropName... ${snapshot.nearbyFarmPlotRemainingSec}ث",
                                    color = Color(0xFFDCFCE7),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                    FarmPlotStage.READY -> {
                        Surface(
                            color = Color(0xE64D3107),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.8.dp, SunGoldBright),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 148.dp)
                                .clickable { onHarvestFarmPlot() }
                                .testTag("farm_harvest_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = SunGoldBright, modifier = Modifier.size(18.dp))
                                Text("حصاد $cropName!", color = SunGoldBright, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else if (nearbyNpc != null) {
                // Exact ornate wooden & bronze NPC Talk Bar (hud_npc_talk_bar.png: 640x202)
                val barW = 248.dp
                val barH = barW / (640f / 202f)
                val talkRoleLabel = when (snapshot.nearbyNpcRole) {
                    NpcRole.BLACKSMITH -> "متجر"
                    NpcRole.SEED_MERCHANT -> "متجر البذور"
                    else -> "تحدث • قبول"
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 136.dp)
                            .width(barW)
                            .height(barH)
                            .clickable(onClick = onInteractNpc)
                            .testTag("interact_context_button")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.hud_npc_talk_bar),
                            contentDescription = "تحدث مع $nearbyNpc",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = barW * 0.145f, top = barH * 0.28f)
                                .width(barW * 0.54f)
                                .height(barH * 0.44f),
                            contentAlignment = Alignment.Center
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = talkRoleLabel,
                                        color = SunGoldBright,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 3f))
                                    )
                                    Text(
                                        text = nearbyNpc,
                                        color = Color(0xFFFFF7E2),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1.5f), 4f))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Controls: Virtual Joystick (visually on LEFT) + Arc Skill Combat Cluster (visually on RIGHT)
            val skills = GameCatalog.getSkillsForClass(heroClass)
            val skillMaxCooldowns = listOf(skills[0].cooldownSec, skills[1].cooldownSec, skills[2].cooldownSec)

            val autoBtn: @Composable () -> Unit = {
                MiniCircleAction(
                    icon = if (snapshot.isAutoHunt) Icons.Default.Stop else Icons.Default.PlayArrow,
                    tint = if (snapshot.isAutoHunt) EmeraldLife else SunGold,
                    badge = if (snapshot.isAutoHunt) "تلقائي" else "آلي",
                    tag = "btn_auto_hunt",
                    onClick = onToggleAutoHunt
                )
            }
            val targetBtn: @Composable () -> Unit = {
                MiniCircleAction(
                    icon = Icons.Default.CenterFocusStrong,
                    tint = ArcaneCyan,
                    badge = "هدف",
                    tag = "btn_cycle_target",
                    onClick = onCycleTarget
                )
            }
            val utilityButtons: @Composable () -> Unit = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    autoBtn()
                    targetBtn()
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Combat Arc Cluster (Start = RIGHT in RTL, natural thumb!)
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ArcCombatCluster(
                        skills = skills.map { it.nameAr },
                        skillCooldowns = snapshot.skillCooldowns.toList(),
                        skillMaxCooldowns = skillMaxCooldowns,
                        skillDrawables = listOf(
                            R.drawable.ic_skill_hammer,
                            R.drawable.ic_skill_tornado,
                            R.drawable.ic_skill_gauntlet
                        ),
                        isCompact = isCompactLandscape,
                        onAttackClick = onAttackClick,
                        onSkillClick = onSkillClick
                    )
                    if (isWideScreen) {
                        Box(modifier = Modifier.padding(bottom = 6.dp)) {
                            utilityButtons()
                        }
                    }
                }

                // Virtual Joystick (End = LEFT in RTL)
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isWideScreen) {
                        utilityButtons()
                    }
                    VirtualJoystick(
                        onMove = onJoystickMove,
                        modifier = Modifier.testTag("virtual_joystick")
                    )
                }
            }
        }

        // Death / Respawn Modal
        if (snapshot.isDead) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xC012070C)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = HudNightGlass,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(2.dp, CrimsonHp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.msg_respawn_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = CrimsonHp
                        )
                        Button(
                            onClick = onRespawn,
                            colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = HudNight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(52.dp).testTag("btn_respawn")
                        ) {
                            Text(stringResource(R.string.msg_respawn_btn), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
}

private val ArrowBarShape = GenericShape { size, _ ->
    val tip = (size.height * 0.48f).coerceAtMost(size.width * 0.2f)
    moveTo(0f, 0f)
    lineTo((size.width - tip).coerceAtLeast(0f), 0f)
    lineTo(size.width, size.height * 0.5f)
    lineTo((size.width - tip).coerceAtLeast(0f), size.height)
    lineTo(0f, size.height)
    close()
}

@Composable
private fun OrnateHeroStatusBar(
    hero: HeroSave,
    stats: ComputedStats,
    heroClass: HeroClass,
    barWidth: androidx.compose.ui.unit.Dp
) {
    val barHeight = barWidth * (275f / 640f)
    val hpFrac = (hero.currentHp.toFloat() / stats.totalMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
    val mpFrac = (hero.currentMp.toFloat() / stats.totalMaxMp.coerceAtLeast(1)).coerceIn(0f, 1f)
    val xpNeed = GameCatalog.getXpForNextLevel(hero.level).coerceAtLeast(1)
    val xpFrac = (hero.xp.toFloat() / xpNeed).coerceIn(0f, 1f)

    val animHp by animateFloatAsState(
        targetValue = hpFrac,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hero_hp_anim"
    )
    val animMp by animateFloatAsState(
        targetValue = mpFrac,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hero_mp_anim"
    )
    val animXp by animateFloatAsState(
        targetValue = xpFrac,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hero_xp_anim"
    )

    val textShadow = Shadow(
        color = Color(0xEE000000),
        offset = Offset(1f, 1.5f),
        blurRadius = 3f
    )

    // Frame art has portrait ring on LEFT and bars extending RIGHT; lock inner box to physical LTR
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = Modifier.size(width = barWidth, height = barHeight)) {
            // 1. Hero circular portrait placed BEHIND the transparent cutout in the bronze ring
            val portraitSize = barWidth * 0.256f
            val portraitLeft = barWidth * (0.208f - 0.128f)
            val portraitTop = barHeight * 0.494f - portraitSize / 2f
            Image(
                painter = painterResource(id = classPortraitRes(heroClass)),
                contentDescription = hero.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .padding(start = portraitLeft, top = portraitTop)
                    .size(portraitSize)
                    .clip(CircleShape)
            )

            // 2. Ornate bronze/steel frame artwork on TOP of the portrait edge
            Image(
                painter = painterResource(id = R.drawable.hud_hero_frame),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            // 3. Level number inside the diamond badge at bottom-left of portrait ring
            Box(
                modifier = Modifier
                    .padding(
                        start = barWidth * (0.090f - 0.048f),
                        top = barHeight * (0.756f - 0.105f)
                    )
                    .size(width = barWidth * 0.096f, height = barHeight * 0.21f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${hero.level}",
                    color = SunGoldBright,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    style = TextStyle(shadow = textShadow)
                )
            }

            // 4. Hero name + Gold inside the wooden nameplate band
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    modifier = Modifier
                        .padding(start = barWidth * 0.394f, top = barHeight * 0.194f)
                        .size(width = barWidth * 0.352f, height = barHeight * 0.130f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = hero.name,
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = textShadow),
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = SunGoldBright,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = "${hero.gold}",
                            color = SunGoldBright,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            style = TextStyle(shadow = textShadow)
                        )
                    }
                }
            }

            // 5. Live HP bar inside steel arrow-beveled channel
            Box(
                modifier = Modifier
                    .padding(start = barWidth * 0.382f, top = barHeight * 0.420f)
                    .size(width = barWidth * 0.562f, height = barHeight * 0.132f)
                    .clip(ArrowBarShape)
                    .background(Color(0xEE220D0F)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animHp)
                        .height(barHeight * 0.132f)
                        .align(Alignment.CenterStart)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFFF685B), Color(0xFFD62727), Color(0xFF8C1116))
                            )
                        )
                )
                Text(
                    text = "${hero.currentHp}/${stats.totalMaxHp}",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    style = TextStyle(shadow = textShadow)
                )
            }

            // 6. Live MP bar inside arcane steel arrow channel
            Box(
                modifier = Modifier
                    .padding(start = barWidth * 0.402f, top = barHeight * 0.626f)
                    .size(width = barWidth * 0.506f, height = barHeight * 0.072f)
                    .clip(ArrowBarShape)
                    .background(Color(0xEE0B1726)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animMp)
                        .height(barHeight * 0.072f)
                        .align(Alignment.CenterStart)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF7BE8FF), Color(0xFF2196F3), Color(0xFF0E4D8A))
                            )
                        )
                )
            }

            // 7. Live XP bar inside lower golden channel
            Box(
                modifier = Modifier
                    .padding(start = barWidth * 0.370f, top = barHeight * 0.764f)
                    .size(width = barWidth * 0.505f, height = barHeight * 0.048f)
                    .clip(ArrowBarShape)
                    .background(Color(0xEE1A140C))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animXp)
                        .height(barHeight * 0.048f)
                        .align(Alignment.CenterStart)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFC97B18), Color(0xFFFAD155), Color(0xFFFFEE9C))
                            )
                        )
                )
            }
        }
    }
}

private val TargetHexBarShape = GenericShape { size, _ ->
    val tip = (size.height * 0.48f).coerceAtMost(size.width * 0.08f)
    moveTo(tip, 0f)
    lineTo((size.width - tip).coerceAtLeast(tip), 0f)
    lineTo(size.width, size.height * 0.5f)
    lineTo((size.width - tip).coerceAtLeast(tip), size.height)
    lineTo(tip, size.height)
    lineTo(0f, size.height * 0.5f)
    close()
}

@Composable
private fun OrnateTargetMonsterBar(
    name: String,
    level: Int?,
    hpFraction: Float,
    hpText: String,
    isBoss: Boolean,
    levelDiffColorKind: Int,
    barWidth: androidx.compose.ui.unit.Dp
) {
    val frameAspect = 1088f / 287f
    val barHeight = barWidth / frameAspect
    val animHp by animateFloatAsState(
        targetValue = hpFraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "target_hp_anim"
    )
    val nameColor = when (levelDiffColorKind) {
        3 -> Color(0xFFFF7B7B)
        2 -> Color(0xFFFDE047)
        1 -> Color(0xFF86EFAC)
        else -> if (isBoss) SunGoldBright else Color(0xFFFFF3DC)
    }
    val textShadow = Shadow(
        color = Color(0xFF000000),
        offset = Offset(0f, 1.5f),
        blurRadius = 3f
    )
    val titleText = buildString {
        if (isBoss) append("👑 ")
        append(name)
        if (level != null) append("  Lv.$level")
    }

    // Artwork is symmetric, lock physical LTR coords for exact pixel alignment
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .width(barWidth)
                .height(barHeight)
                .testTag("target_monster_bar")
        ) {
            // 1. Ornate dragon-wing bronze & steel target bar frame
            Image(
                painter = painterResource(id = R.drawable.hud_target_monster_frame),
                contentDescription = name,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            // 2. Dynamic HP depletion & boss shimmer inside the exact hexagonal channel
            Box(
                modifier = Modifier
                    .absoluteOffset(x = barWidth * 0.1149f, y = barHeight * 0.5714f)
                    .size(width = barWidth * 0.7684f, height = barHeight * 0.1882f)
                    .clip(TargetHexBarShape),
                contentAlignment = Alignment.Center
            ) {
                if (isBoss && animHp > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animHp)
                            .height(barHeight * 0.1882f)
                            .align(Alignment.CenterStart)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0x66FFD54F), Color(0x33FF9800), Color(0x00FFD54F))
                                )
                            )
                    )
                }
                if (animHp < 1f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((1f - animHp).coerceIn(0f, 1f))
                            .height(barHeight * 0.1882f)
                            .align(Alignment.CenterEnd)
                            .background(Color(0xE212080A))
                    )
                }
                Text(
                    text = hpText,
                    color = Color(0xFFFFF8EC),
                    fontSize = (barWidth.value * 0.036f).coerceIn(8.5f, 11f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    style = TextStyle(shadow = textShadow)
                )
            }

            // 3. Monster Name & Level centered cleanly inside the wooden nameplate below the demon skull
            Box(
                modifier = Modifier
                    .absoluteOffset(x = barWidth * 0.332f, y = barHeight * 0.342f)
                    .size(width = barWidth * 0.336f, height = barHeight * 0.156f),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = titleText,
                        color = nameColor,
                        fontSize = (barWidth.value * 0.034f).coerceIn(8.5f, 10.5f).sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = textShadow),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HudArtIconButton(
    drawableRes: Int,
    label: String,
    tag: String,
    iconSize: androidx.compose.ui.unit.Dp = 54.dp,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "hud_icon_scale"
    )
    val shadow = Shadow(
        color = Color(0xFF000000),
        offset = Offset(1f, 1.5f),
        blurRadius = 3f
    )
    Box(
        modifier = Modifier
            .size(iconSize)
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.radialGradient(
                    listOf(Color(0xAA2A1F14), Color(0x88111827))
                )
            )
            .border(1.2.dp, SunGold.copy(alpha = 0.58f), RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = label,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 2.dp, end = 2.dp, top = 1.dp, bottom = 10.dp)
        )
        Text(
            text = label,
            color = SunGoldBright,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            style = TextStyle(shadow = shadow),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
        )
    }
}

@Composable
private fun MinimapRadar(
    zoneName: String,
    snapshot: HudSnapshot,
    frameWidth: androidx.compose.ui.unit.Dp = 116.dp,
    onClick: () -> Unit
) {
    val frameAspect = 512f / 523f
    val frameHeight = frameWidth / frameAspect
    // Slightly larger than inner cutout so radar edge tucks seamlessly behind the bronze inner bevel
    val radarDiameter = frameWidth * 0.65f
    val radarCenterX = frameWidth * 0.500f
    val radarCenterY = frameHeight * 0.486f

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .width(frameWidth)
                .height(frameHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
                .testTag("minimap_radar")
        ) {
            // Layer 1: Live circular radar tucked cleanly beneath the ornate bronze bezel
            Box(
                modifier = Modifier
                    .absoluteOffset(
                        x = radarCenterX - radarDiameter / 2f,
                        y = radarCenterY - radarDiameter / 2f
                    )
                    .size(radarDiameter)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xE6142A3E), Color(0xEE091420))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension * 0.45f
                    val cx = size.width / 2f
                    val cy = size.height / 2f

                    // Subtle compass crosshairs & range ring
                    drawCircle(
                        color = Color(0x2E38D4F5),
                        radius = r * 0.56f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawLine(
                        color = Color(0x22FFD780),
                        start = Offset(cx - r * 0.9f, cy),
                        end = Offset(cx + r * 0.9f, cy),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    drawLine(
                        color = Color(0x22FFD780),
                        start = Offset(cx, cy - r * 0.9f),
                        end = Offset(cx, cy + r * 0.9f),
                        strokeWidth = 0.8.dp.toPx()
                    )

                    // Entities
                    snapshot.minimapDots.forEach { dot ->
                        val dx = cx + dot.normX * r
                        val dy = cy + dot.normZ * r
                        val col = when (dot.kind) {
                            1 -> SunGoldBright // Boss
                            2 -> SunGold // NPC
                            3 -> ArcaneCyan // Portal
                            4 -> Color(0xFFFDE047) // Loot
                            5 -> Color(0xFF4ADE80) // Herb
                            6 -> Color(0xFF38BDF8) // Crystal Vein
                            else -> CrimsonHp // Monster
                        }
                        val dotRadius = when (dot.kind) {
                            1 -> 3.4.dp.toPx()
                            5 -> 2.0.dp.toPx()
                            6 -> 2.6.dp.toPx()
                            else -> 2.2.dp.toPx()
                        }
                        drawCircle(Color(0x99000000), radius = dotRadius + 0.8.dp.toPx(), center = Offset(dx, dy))
                        drawCircle(col, radius = dotRadius, center = Offset(dx, dy))
                    }

                    // Player directional arrow
                    val rad = Math.toRadians(snapshot.heroYaw.toDouble())
                    val tipLen = 5.5.dp.toPx()
                    val px = (sin(rad) * tipLen).toFloat()
                    val pz = (cos(rad) * tipLen).toFloat()
                    val arrow = Path().apply {
                        moveTo(cx + px, cy + pz)
                        lineTo(cx - pz * 0.58f, cy + px * 0.58f)
                        lineTo(cx + pz * 0.58f, cy - px * 0.58f)
                        close()
                    }
                    drawPath(arrow, color = Color(0xCC000000), style = Stroke(width = 1.6.dp.toPx()))
                    drawPath(arrow, color = Color.White)
                }
            }

            // Layer 2: Ornate circular bronze frame with amber gems & bottom wooden nameplate
            Image(
                painter = painterResource(id = R.drawable.hud_minimap_frame),
                contentDescription = zoneName,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            // Layer 3: Zone name centered inside the bottom dark wooden nameplate
            Box(
                modifier = Modifier
                    .absoluteOffset(x = frameWidth * 0.244f, y = frameHeight * 0.838f)
                    .width(frameWidth * 0.512f)
                    .height(frameHeight * 0.088f),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = zoneName,
                        style = TextStyle(
                            color = SunGoldBright,
                            fontSize = (frameWidth.value * 0.072f).coerceIn(7.5f, 9.5f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            shadow = Shadow(Color(0xEE000000), Offset(0f, 1f), 3f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SideQuickButton(icon: ImageVector, label: String, tint: Color, tag: String, onClick: () -> Unit) {
    Surface(
        color = HudNightGlass,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f)),
        modifier = Modifier
            .size(50.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Text(label, fontSize = 9.sp, color = TextPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun MiniCircleAction(icon: ImageVector, tint: Color, badge: String, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(HudNightGlass)
            .border(1.5.dp, tint.copy(alpha = 0.8f), CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = badge, tint = tint, modifier = Modifier.size(18.dp))
            Text(badge, color = TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ArcCombatCluster(
    skills: List<String>,
    skillCooldowns: List<Float>,
    skillMaxCooldowns: List<Float>,
    skillDrawables: List<Int>,
    isCompact: Boolean = false,
    onAttackClick: () -> Unit,
    onSkillClick: (Int) -> Unit
) {
    val attackSize = if (isCompact) 84.dp else 96.dp
    val skillSize = if (isCompact) 48.dp else 56.dp
    val arcRadius = if (isCompact) 74.dp else 86.dp
    // Anchor Attack center relative to bottom-right corner of this cluster (LTR physical coords)
    val anchorXFromRight = attackSize / 2f + 2.dp
    val anchorYFromBottom = attackSize / 2f + 2.dp
    // Cluster bounds snugly contain Attack + 3-skill sweeping arc (175° -> 132.5° -> 90°)
    val clusterW = anchorXFromRight + arcRadius + skillSize / 2f + 2.dp
    val clusterH = anchorYFromBottom + arcRadius + skillSize / 2f + 2.dp
    val skillAnglesDeg = listOf(175.0, 132.5, 90.0)

    val density = LocalDensity.current
    val attackInteraction = remember { MutableInteractionSource() }
    val attackPressed by attackInteraction.collectIsPressedAsState()
    val attackScale by animateFloatAsState(
        targetValue = if (attackPressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "attack_scale"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier.size(width = clusterW, height = clusterH),
            contentAlignment = Alignment.BottomEnd
        ) {
            // Subtle golden orbital arc track connecting the three surrounding skill medallions
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width - with(density) { anchorXFromRight.toPx() }
                val cy = size.height - with(density) { anchorYFromBottom.toPx() }
                val rPx = with(density) { arcRadius.toPx() }
                val attackHaloR = with(density) { (attackSize / 2f + 6.dp).toPx() }

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x55FFB938), Color(0x00FFB938)),
                        center = Offset(cx, cy),
                        radius = attackHaloR
                    ),
                    radius = attackHaloR,
                    center = Offset(cx, cy)
                )
                drawArc(
                    color = SunGoldBright.copy(alpha = 0.42f),
                    startAngle = 185f,
                    sweepAngle = 85f,
                    useCenter = false,
                    topLeft = Offset(cx - rPx, cy - rPx),
                    size = Size(rPx * 2f, rPx * 2f),
                    style = Stroke(width = with(density) { 2.5.dp.toPx() }, cap = StrokeCap.Round)
                )
            }

            // Three smaller skill medallions curving above/around the Attack button
            skillAnglesDeg.forEachIndexed { index, angleDeg ->
                val rad = Math.toRadians(angleDeg)
                val offsetXFromCenter = cos(rad).toFloat() * arcRadius.value
                val offsetYFromCenter = sin(rad).toFloat() * arcRadius.value
                val rightPad = (anchorXFromRight.value - offsetXFromCenter - skillSize.value / 2f).dp
                val bottomPad = (anchorYFromBottom.value + offsetYFromCenter - skillSize.value / 2f).dp

                SkillMedallionButton(
                    drawableRes = skillDrawables[index],
                    label = skills.getOrElse(index) { "مهارة" },
                    cooldown = skillCooldowns.getOrElse(index) { 0f },
                    maxCooldown = skillMaxCooldowns.getOrElse(index) { 1f },
                    size = skillSize,
                    tag = "btn_skill_${index + 1}",
                    onClick = { onSkillClick(index) },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = rightPad, bottom = bottomPad)
                )
            }

            // Large ornate Attack button anchored at the bottom-right corner
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 2.dp, bottom = 2.dp)
                    .size(attackSize)
                    .scale(attackScale)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = attackInteraction,
                        indication = null,
                        onClick = onAttackClick
                    )
                    .testTag("btn_basic_attack"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_combat_attack),
                    contentDescription = "هجوم",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun SkillMedallionButton(
    drawableRes: Int,
    label: String,
    cooldown: Float,
    maxCooldown: Float,
    size: androidx.compose.ui.unit.Dp,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val onCd = cooldown > 0f
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !onCd) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "skill_scale"
    )
    val cdFraction = if (maxCooldown > 0f) (cooldown / maxCooldown).coerceIn(0f, 1f) else 0f

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .clickable(
                enabled = !onCd,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = label,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (onCd) 0.62f else 1f)
        )
        if (onCd) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize(0.84f)
                    .clip(CircleShape)
            ) {
                drawArc(
                    color = Color(0xAA0A101D),
                    startAngle = -90f,
                    sweepAngle = 360f * cdFraction,
                    useCenter = true
                )
            }
            Text(
                text = "%.1f".format(cooldown),
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color(0xFF000000),
                        offset = Offset(1f, 1.5f),
                        blurRadius = 3f
                    )
                )
            )
        }
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val outerSize = 118.dp
    val maxRadiusPx = with(LocalDensity.current) { 38.dp.toPx() }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(outerSize)
            .clip(CircleShape)
            .background(Color(0x550E172A))
            .border(2.dp, HudBorder, CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val candidate = knobOffset + dragAmount
                    val len = sqrt(candidate.x * candidate.x + candidate.y * candidate.y)
                    val clamped = if (len > maxRadiusPx) candidate * (maxRadiusPx / len) else candidate
                    knobOffset = clamped
                    // Pass screen-relative X right (+1), Y up (+1)
                    onMove(clamped.x / maxRadiusPx, -clamped.y / maxRadiusPx)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .absoluteOffset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(48.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(ArcaneCyan, ArcaneBlue)))
                .border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape)
        )
    }
}

private data class QuadContext(
    val bg: Color,
    val border: Color,
    val label: String,
    val action: () -> Unit
)
