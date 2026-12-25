package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalDrink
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.HeroSave
import com.example.game.GameCatalog
import com.example.game.GamePanel
import com.example.game.HeroClass
import com.example.game.HudSnapshot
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
    onUseHpPotion: () -> Unit,
    onUseMpPotion: () -> Unit,
    onOpenPanel: (GamePanel) -> Unit,
    onInteractNpc: () -> Unit,
    onEnterPortal: () -> Unit,
    onToggleMute: () -> Unit,
    onReturnToMenu: () -> Unit,
    onRespawn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val heroClass = HeroClass.fromId(hero.heroClassId)
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullW = constraints.maxWidth.toFloat()
        val fullH = constraints.maxHeight.toFloat()

        // 1. World-space projected monster/NPC/portal tags
        snapshot.worldLabels.forEach { label ->
            val px = (label.screenX * fullW).roundToInt()
            val py = (label.screenY * fullH).roundToInt()
            Box(
                modifier = Modifier
                    .absoluteOffset { IntOffset(px - with(density) { 64.dp.roundToPx() }, py - with(density) { 26.dp.roundToPx() }) }
                    .width(128.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (label.hasQuestMarker) {
                        Text(
                            text = if (label.isNpc) "!" else "★",
                            color = SunGoldBright,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    Surface(
                        color = when {
                            label.isPortal -> Color(0xCC0D4A68)
                            label.isNpc -> Color(0xCC4B3610)
                            label.isBoss -> Color(0xCC5B111C)
                            else -> Color(0xAA0E172A)
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = if (label.isSelected || label.isBoss) BorderStroke(1.dp, SunGold) else null
                    ) {
                        Text(
                            text = label.text,
                            color = when {
                                label.isPortal -> ArcaneCyan
                                label.isNpc -> SunGoldBright
                                label.isBoss -> SunGoldBright
                                else -> TextPrimary
                            },
                            fontSize = if (label.isBoss) 12.sp else 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    label.hpFraction?.let { frac ->
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .width(if (label.isBoss) 78.dp else 46.dp)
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

        // 2. Floating damage/gold/heal popups
        snapshot.floatingTexts.forEach { pop ->
            val px = (pop.screenX * fullW).roundToInt()
            val py = (pop.screenY * fullH).roundToInt()
            Text(
                text = pop.text,
                color = Color(pop.color),
                fontWeight = FontWeight.Bold,
                fontSize = if (pop.isCrit) 19.sp else 14.sp,
                modifier = Modifier
                    .absoluteOffset { IntOffset(px - with(density) { 40.dp.roundToPx() }, py) }
                    .alpha(pop.alpha)
            )
        }

        // 3. Safe-area HUD controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Top bar: Hero status + Target HP + Minimap Radar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Hero Status Card (Start = Right in RTL)
                Surface(
                    color = HudNightGlass,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HudBorder),
                    modifier = Modifier.width(218.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(contentAlignment = Alignment.BottomCenter) {
                            Image(
                                painter = painterResource(id = classPortraitRes(heroClass)),
                                contentDescription = hero.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, heroClass.accentColor, CircleShape)
                            )
                            Surface(
                                color = SunGold,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${hero.level}",
                                    color = HudNight,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = hero.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = SunGold, modifier = Modifier.size(12.dp))
                                    Text("${hero.gold}", color = SunGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            HudBar(
                                fraction = hero.currentHp.toFloat() / stats.totalMaxHp.coerceAtLeast(1),
                                color = CrimsonHp,
                                label = "${hero.currentHp}/${stats.totalMaxHp}"
                            )
                            HudBar(
                                fraction = hero.currentMp.toFloat() / stats.totalMaxMp.coerceAtLeast(1),
                                color = ArcaneBlue,
                                label = "${hero.currentMp}"
                            )
                            val xpNeed = GameCatalog.getXpForNextLevel(hero.level).coerceAtLeast(1)
                            LinearProgressIndicator(
                                progress = { (hero.xp.toFloat() / xpNeed).coerceIn(0f, 1f) },
                                color = XpAmber,
                                trackColor = Color(0x55000000),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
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
                        onClick = { onOpenPanel(GamePanel.MAP) }
                    )
                }
            }

            // Target Monster HP bar (centered below top bar)
            AnimatedVisibility(
                visible = snapshot.targetName != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 86.dp)
            ) {
                Surface(
                    color = HudNightGlass,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (snapshot.targetIsBoss) SunGold else CrimsonHp),
                    modifier = Modifier.width(190.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (snapshot.targetIsBoss) "👑 ${snapshot.targetName ?: ""}" else snapshot.targetName ?: "",
                            color = if (snapshot.targetIsBoss) SunGoldBright else TextPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                        HudBar(
                            fraction = snapshot.targetHpFraction,
                            color = if (snapshot.targetIsBoss) SunGold else CrimsonHp,
                            label = snapshot.targetHpText
                        )
                    }
                }
            }

            // Quick Feature Buttons vertical strip on the Start (right) edge
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SideQuickButton(Icons.Default.ShoppingBag, stringResource(R.string.hud_bag), SunGold, "btn_open_bag") {
                    onOpenPanel(GamePanel.INVENTORY)
                }
                SideQuickButton(Icons.Default.TaskAlt, stringResource(R.string.hud_quests), EmeraldLife, "btn_open_quests") {
                    onOpenPanel(GamePanel.QUESTS)
                }
                SideQuickButton(Icons.Default.AutoAwesome, stringResource(R.string.hud_skills), ArcaneCyan, "btn_open_skills") {
                    onOpenPanel(GamePanel.SKILLS)
                }
                SideQuickButton(Icons.Default.Storefront, stringResource(R.string.hud_shop), Color(0xFFFFA940), "btn_open_shop") {
                    onOpenPanel(GamePanel.SHOP)
                }
                SideQuickButton(
                    icon = if (snapshot.isMounted) Icons.Default.Speed else Icons.Default.Pets,
                    label = stringResource(if (snapshot.isMounted) R.string.hud_dismount else R.string.hud_mount),
                    tint = if (snapshot.isMounted) EmeraldLife else SunGoldBright,
                    tag = "mount_toggle_button",
                    onClick = onToggleMount
                )
            }

            // Toast notification banner
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 148.dp)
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

            // Contextual Interact / Portal Button
            val nearbyPortal = snapshot.nearbyPortal
            val nearbyNpc = snapshot.nearbyNpcName
            if (nearbyPortal != null || nearbyNpc != null) {
                Surface(
                    color = if (nearbyPortal != null) Color(0xE60B4F6C) else Color(0xE664440E),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.5.dp, if (nearbyPortal != null) ArcaneCyan else SunGoldBright),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 148.dp)
                        .clickable {
                            if (nearbyPortal != null) onEnterPortal() else onInteractNpc()
                        }
                        .testTag("interact_context_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            if (nearbyPortal != null) Icons.Default.Explore else Icons.Default.Storefront,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (nearbyPortal != null) "انتقال: ${nearbyPortal.labelAr}" else "تحدث مع $nearbyNpc",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Bottom Controls: Virtual Joystick (visually on LEFT) + Skill Action Cluster (visually on RIGHT)
            // Note: because theme is RTL, use Alignment.BottomEnd for LEFT visually or keep explicit Arrangement
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Combat Action Cluster (Start = RIGHT in RTL, natural thumb!)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Potion + Auto + Target row
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        MiniCircleAction(
                            icon = if (snapshot.isAutoHunt) Icons.Default.Stop else Icons.Default.PlayArrow,
                            tint = if (snapshot.isAutoHunt) EmeraldLife else SunGold,
                            badge = if (snapshot.isAutoHunt) "تلقائي" else "آلي",
                            tag = "btn_auto_hunt",
                            onClick = onToggleAutoHunt
                        )
                        MiniCircleAction(
                            icon = Icons.Default.CenterFocusStrong,
                            tint = ArcaneCyan,
                            badge = "هدف",
                            tag = "btn_cycle_target",
                            onClick = onCycleTarget
                        )
                        MiniCircleAction(
                            icon = Icons.Default.LocalDrink,
                            tint = CrimsonHp,
                            badge = "${hero.potionHpCount}",
                            tag = "btn_hp_potion",
                            onClick = onUseHpPotion
                        )
                        MiniCircleAction(
                            icon = Icons.Default.LocalDrink,
                            tint = ArcaneBlue,
                            badge = "${hero.potionMpCount}",
                            tag = "btn_mp_potion",
                            onClick = onUseMpPotion
                        )
                    }
                    // Skills + Main Attack button
                    val skills = GameCatalog.getSkillsForClass(heroClass)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                        SkillCircleButton(
                            icon = Icons.Default.Bolt,
                            label = skills[0].nameAr.take(6),
                            cooldown = snapshot.skillCooldowns[0],
                            color = heroClass.accentColor,
                            tag = "btn_skill_1",
                            onClick = { onSkillClick(0) }
                        )
                        SkillCircleButton(
                            icon = Icons.Default.FlashOn,
                            label = skills[1].nameAr.take(6),
                            cooldown = snapshot.skillCooldowns[1],
                            color = SunGold,
                            tag = "btn_skill_2",
                            onClick = { onSkillClick(1) }
                        )
                        SkillCircleButton(
                            icon = Icons.Default.AutoAwesome,
                            label = skills[2].nameAr.take(6),
                            cooldown = snapshot.skillCooldowns[2],
                            color = EmeraldLife,
                            tag = "btn_skill_3",
                            onClick = { onSkillClick(2) }
                        )
                        // Big Attack Button
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(3.dp, SunGoldBright),
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(listOf(SunGoldBright, SunGold, Color(0xFFB5720C)))
                                )
                                .clickable(onClick = onAttackClick)
                                .testTag("btn_basic_attack")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Default.Bolt,
                                    contentDescription = "هجوم",
                                    tint = HudNight,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text("هجوم", color = HudNight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Virtual Joystick (End = LEFT in RTL)
                VirtualJoystick(
                    onMove = onJoystickMove,
                    modifier = Modifier.testTag("virtual_joystick")
                )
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

@Composable
private fun HudBar(fraction: Float, color: Color, label: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xAA000000)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(12.dp)
                .align(Alignment.CenterStart)
                .background(color)
        )
        Text(
            text = label,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MinimapRadar(zoneName: String, snapshot: HudSnapshot, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .size(78.dp)
                .clip(CircleShape)
                .background(Color(0xCC0D1B2A))
                .border(2.dp, HudBorder, CircleShape)
                .clickable(onClick = onClick)
                .testTag("minimap_radar"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.45f
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawCircle(Color(0x2838D4F5), radius = r * 0.55f, center = Offset(cx, cy))
                // Entities
                snapshot.minimapDots.forEach { dot ->
                    val dx = cx + dot.normX * r
                    val dy = cy + dot.normZ * r
                    val col = when (dot.kind) {
                        1 -> SunGoldBright // Boss
                        2 -> SunGold // NPC
                        3 -> ArcaneCyan // Portal
                        4 -> Color(0xFFFDE047) // Loot
                        else -> CrimsonHp // Monster
                    }
                    drawCircle(col, radius = if (dot.kind == 1) 4.5f else 3f, center = Offset(dx, dy))
                }
                // Player directional arrow
                val rad = Math.toRadians(snapshot.heroYaw.toDouble())
                val px = (sin(rad) * 7f).toFloat()
                val pz = (cos(rad) * 7f).toFloat()
                val arrow = Path().apply {
                    moveTo(cx + px, cy + pz)
                    lineTo(cx - pz * 0.55f, cy + px * 0.55f)
                    lineTo(cx + pz * 0.55f, cy - px * 0.55f)
                    close()
                }
                drawPath(arrow, color = Color.White)
            }
        }
        Surface(
            color = HudNightGlass,
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = zoneName,
                color = SunGold,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
            )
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
private fun SkillCircleButton(
    icon: ImageVector,
    label: String,
    cooldown: Float,
    color: Color,
    tag: String,
    onClick: () -> Unit
) {
    val onCd = cooldown > 0f
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(if (onCd) Color(0xAA1E293B) else Color(0xCC111C34))
            .border(2.dp, if (onCd) Color(0x6694A3B8) else color, CircleShape)
            .clickable(enabled = !onCd, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        if (onCd) {
            Text(
                text = "%.1f".format(cooldown),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
                Text(label, color = TextPrimary, fontSize = 8.sp, maxLines = 1)
            }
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
