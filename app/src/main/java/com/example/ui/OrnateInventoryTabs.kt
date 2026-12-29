package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.HeroSave
import com.example.data.local.InventoryItem
import com.example.data.local.QuestProgressEntity
import com.example.game.EquipSlot
import com.example.game.GameCatalog
import com.example.game.HeroClass
import com.example.game.ItemRarity
import com.example.game.ZoneId
import com.example.ui.theme.ArcaneBlue
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.CrimsonHp
import com.example.ui.theme.EmeraldLife
import com.example.ui.theme.HudNight
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ComputedStats

internal val StoneCardDark = Color(0xD81B1916)
internal val StoneCardElevated = Color(0xE824201C)
internal val BronzeBorder = Color(0xFF9C7644)
internal val BronzeBorderBright = Color(0xFFD6A85E)
internal val BronzeText = Color(0xFFEBD2A4)

@Composable
internal fun OrnateCombatTopSection(
    hero: HeroSave,
    stats: ComputedStats,
    modifier: Modifier = Modifier
) {
    val heroClass = HeroClass.fromId(hero.heroClassId)
    val xpNeed = GameCatalog.getXpForNextLevel(hero.level).coerceAtLeast(1)
    val xpFrac = (hero.xp.toFloat() / xpNeed).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.inv_tab_combat),
            color = SunGoldBright,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StoneCardDark)
                .border(1.dp, BronzeBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .padding(8.dp),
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
                        .border(1.5.dp, BronzeBorderBright, CircleShape)
                )
                Surface(color = BronzeBorderBright, shape = RoundedCornerShape(4.dp)) {
                    Text(
                        text = "${hero.level}",
                        color = HudNight,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = hero.name,
                    color = BronzeText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${heroClass.nameAr} • ${heroClass.titleAr}",
                    color = heroClass.accentColor,
                    fontSize = 10.sp
                )
                LinearProgressIndicator(
                    progress = { xpFrac },
                    color = SunGold,
                    trackColor = Color(0xFF0E0D0B),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Text(
                    text = "XP: ${hero.xp} / $xpNeed",
                    color = TextMuted,
                    fontSize = 9.sp
                )
            }
        }

        // 2x3 Ornate Stat Tiles
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                OrnateStatTile(stringResource(R.string.hud_atk), "${stats.totalAtk}", SunGoldBright, Modifier.weight(1f))
                OrnateStatTile(stringResource(R.string.hud_def), "${stats.totalDef}", EmeraldLife, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                OrnateStatTile(stringResource(R.string.inv_stats_hp), "${stats.totalMaxHp}", CrimsonHp, Modifier.weight(1f))
                OrnateStatTile(stringResource(R.string.inv_stats_mp), "${stats.totalMaxMp}", ArcaneCyan, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                OrnateStatTile(stringResource(R.string.inv_stats_slain), "${hero.monstersSlain}", Color(0xFFFFA940), Modifier.weight(1f))
                OrnateStatTile(stringResource(R.string.inv_stats_quests), "${hero.questsCompleted}", BronzeText, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun OrnateStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(StoneCardDark)
            .border(1.dp, BronzeBorder.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(value, color = accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = TextSecondary, fontSize = 9.sp, maxLines = 1)
    }
}

@Composable
internal fun OrnateCombatBottomSection(
    hero: HeroSave,
    inventory: List<InventoryItem>,
    onEnhanceWeapon: () -> Unit,
    modifier: Modifier = Modifier
) {
    val weapon = inventory.firstOrNull { it.slotId == EquipSlot.WEAPON.id && it.isEquipped }
    val equippedItems = inventory.filter { it.isEquipped }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.inv_forge_title),
            color = SunGoldBright,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StoneCardDark)
                .border(1.2.dp, BronzeBorderBright.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Default.Build, contentDescription = null, tint = SunGoldBright, modifier = Modifier.size(22.dp))
            if (weapon == null) {
                Text(
                    text = stringResource(R.string.inv_forge_empty),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                val cost = GameCatalog.getEnhanceCost(weapon.enhanceLevel)
                val rarity = ItemRarity.fromId(weapon.rarityId)
                Text(
                    text = "${weapon.nameAr} +${weapon.enhanceLevel}",
                    color = rarity.color,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                LinearProgressIndicator(
                    progress = { (weapon.enhanceLevel / 10f).coerceIn(0f, 1f) },
                    color = SunGold,
                    trackColor = Color(0xFF0E0D0B),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Text(
                    text = "+5 هجوم لكل تطوير • أجنحة النور عند +4",
                    color = TextMuted,
                    fontSize = 9.sp,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onEnhanceWeapon,
                    enabled = weapon.enhanceLevel < 10 && hero.gold >= cost,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BronzeBorderBright,
                        contentColor = HudNight,
                        disabledContainerColor = Color(0xFF3A342E),
                        disabledContentColor = TextMuted
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .testTag("ornate_enhance_weapon_button")
                ) {
                    Text(
                        text = if (weapon.enhanceLevel >= 10) "الحد الأقصى +10" else "تطوير +${weapon.enhanceLevel + 1} ($cost ذهب)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Equipped Gear Mini Summary
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(equippedItems, key = { it.id }) { item ->
                val slot = EquipSlot.fromId(item.slotId)
                val rarity = ItemRarity.fromId(item.rarityId)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(StoneCardDark)
                        .border(0.8.dp, rarity.color.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${slot.nameAr}: ${item.nameAr}",
                        color = rarity.color,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.enhanceLevel > 0) {
                        Text("+${item.enhanceLevel}", color = SunGoldBright, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun OrnateSkillsTopSection(
    hero: HeroSave,
    modifier: Modifier = Modifier
) {
    val heroClass = HeroClass.fromId(hero.heroClassId)
    val skills = GameCatalog.getSkillsForClass(heroClass)
    val levels = listOf(hero.skill1Level, hero.skill2Level, hero.skill3Level)
    val skillIcons = listOf(Icons.Default.Bolt, Icons.Default.FlashOn, Icons.Default.AutoAwesome)
    val skillColors = listOf(heroClass.accentColor, SunGoldBright, EmeraldLife)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.inv_tab_skills),
            color = SunGoldBright,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )

        // Glowing Skill Points Crest
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF332718), Color(0xFF1B1612))
                    )
                )
                .border(1.4.dp, if (hero.skillPoints > 0) SunGoldBright else BronzeBorder, RoundedCornerShape(12.dp))
                .padding(vertical = 8.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.Shield,
                    contentDescription = null,
                    tint = if (hero.skillPoints > 0) SunGoldBright else BronzeBorder,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = "${hero.skillPoints}",
                    color = if (hero.skillPoints > 0) SunGoldBright else BronzeText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = stringResource(R.string.skills_points_label),
                    color = TextSecondary,
                    fontSize = 10.sp
                )
            }
        }

        // Active 3-Skill Loadout Preview Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            skills.forEachIndexed { idx, skill ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(StoneCardDark)
                        .border(1.dp, skillColors[idx].copy(alpha = 0.6f), RoundedCornerShape(9.dp))
                        .padding(vertical = 6.dp, horizontal = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(skillIcons[idx], contentDescription = skill.nameAr, tint = skillColors[idx], modifier = Modifier.size(18.dp))
                    Text(
                        text = skill.nameAr,
                        color = BronzeText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Lv.${levels[idx]}",
                        color = SunGoldBright,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
internal fun OrnateSkillsBottomSection(
    hero: HeroSave,
    onUpgradeSkill: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val heroClass = HeroClass.fromId(hero.heroClassId)
    val skills = GameCatalog.getSkillsForClass(heroClass)
    val levels = listOf(hero.skill1Level, hero.skill2Level, hero.skill3Level)
    val skillIcons = listOf(Icons.Default.Bolt, Icons.Default.FlashOn, Icons.Default.AutoAwesome)
    val skillColors = listOf(heroClass.accentColor, SunGoldBright, EmeraldLife)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 7.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(skills.indices.toList()) { idx ->
            val skill = skills[idx]
            val lvl = levels[idx]
            val color = skillColors[idx]
            val multPct = ((skill.damageMultiplier + (lvl - 1) * 0.22f) * 100f).toInt()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StoneCardDark)
                    .border(1.1.dp, color.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    .padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFF12100D))
                            .border(1.dp, color, RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(skillIcons[idx], contentDescription = skill.nameAr, tint = color, modifier = Modifier.size(16.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${skill.nameAr} (م$lvl)",
                            color = color,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${skill.mpCost} MP • ${skill.cooldownSec}ث" + if (skill.damageMultiplier > 0f) " • $multPct%" else " • شفاء",
                            color = TextMuted,
                            fontSize = 8.5.sp,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = { onUpgradeSkill(idx) },
                        enabled = hero.skillPoints > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SunGold,
                            contentColor = HudNight,
                            disabledContainerColor = Color(0xFF3A342E),
                            disabledContentColor = TextMuted
                        ),
                        shape = RoundedCornerShape(7.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("upgrade_skill_$idx")
                    ) {
                        Text(stringResource(R.string.skills_upgrade), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = skill.descAr,
                    color = TextSecondary,
                    fontSize = 9.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun OrnateQuestsTopSection(
    hero: HeroSave,
    quests: List<QuestProgressEntity>,
    modifier: Modifier = Modifier
) {
    val total = GameCatalog.quests.size.coerceAtLeast(1)
    val claimedCount = GameCatalog.quests.count { def -> quests.firstOrNull { it.questId == def.id }?.isClaimed == true }
    val activeQuest = GameCatalog.quests.firstOrNull { def ->
        val p = quests.firstOrNull { it.questId == def.id }
        p?.isAccepted == true && p.isClaimed != true
    }
    val activeProg = activeQuest?.let { q -> quests.firstOrNull { it.questId == q.id } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.inv_tab_quests),
            color = SunGoldBright,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StoneCardDark)
                .border(1.dp, BronzeBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Default.TaskAlt, contentDescription = null, tint = EmeraldLife, modifier = Modifier.size(22.dp))
            Text(
                text = "$claimedCount / $total",
                color = SunGoldBright,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            LinearProgressIndicator(
                progress = { (claimedCount.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
                color = EmeraldLife,
                trackColor = Color(0xFF0E0D0B),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            Text(
                text = stringResource(R.string.inv_stats_quests),
                color = TextSecondary,
                fontSize = 9.5.sp
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StoneCardDark)
                .border(1.dp, BronzeBorder.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                .padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val currentZone = ZoneId.fromId(hero.currentZoneId)
            Text(
                text = "الموقع: ${currentZone.nameAr}",
                color = ArcaneCyan,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            )
            if (activeQuest != null) {
                val count = activeProg?.currentCount ?: 0
                Text(
                    text = activeQuest.titleAr,
                    color = BronzeText,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "التقدم: $count / ${activeQuest.requiredCount}",
                    color = SunGold,
                    fontSize = 9.5.sp
                )
            } else {
                Text(
                    text = "لا توجد مهمة نشطة حالياً",
                    color = TextMuted,
                    fontSize = 9.5.sp
                )
            }
        }
    }
}

@Composable
internal fun OrnateQuestsBottomSection(
    quests: List<QuestProgressEntity>,
    onAcceptQuest: (String) -> Unit,
    onClaimQuest: (String) -> Unit,
    onTravelToZone: (ZoneId) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(GameCatalog.quests, key = { it.id }) { def ->
            val prog = quests.firstOrNull { it.questId == def.id }
            val count = prog?.currentCount ?: 0
            val accepted = prog?.isAccepted == true
            val claimed = prog?.isClaimed == true
            val ready = count >= def.requiredCount && !claimed

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        when {
                            ready -> Color(0xE61B2A20)
                            claimed -> Color(0xC8161716)
                            else -> StoneCardDark
                        }
                    )
                    .border(
                        1.dp,
                        when {
                            ready -> EmeraldLife
                            accepted -> BronzeBorderBright
                            else -> BronzeBorder.copy(alpha = 0.45f)
                        },
                        RoundedCornerShape(9.dp)
                    )
                    .padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            if (claimed) Icons.Default.CheckCircle else Icons.Default.TaskAlt,
                            contentDescription = null,
                            tint = if (claimed || ready) EmeraldLife else SunGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = def.titleAr,
                            color = BronzeText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .clickable { onTravelToZone(def.zoneHint) }
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    ) {
                        Icon(Icons.Default.Explore, contentDescription = null, tint = ArcaneCyan, modifier = Modifier.size(11.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(def.zoneHint.nameAr, color = ArcaneCyan, fontSize = 8.5.sp, maxLines = 1)
                    }
                }
                Text(
                    text = def.descAr,
                    color = TextSecondary,
                    fontSize = 9.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                LinearProgressIndicator(
                    progress = { (count.toFloat() / def.requiredCount.toFloat()).coerceIn(0f, 1f) },
                    color = if (ready || claimed) EmeraldLife else SunGold,
                    trackColor = Color(0xFF0E0D0B),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$count/${def.requiredCount} • +${def.goldReward} ذهب",
                        color = SunGold,
                        fontSize = 9.sp
                    )
                    when {
                        claimed -> Text(
                            text = stringResource(R.string.quest_completed),
                            color = EmeraldLife,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        ready -> Button(
                            onClick = { onClaimQuest(def.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldLife, contentColor = HudNight),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 1.dp),
                            modifier = Modifier.height(26.dp).testTag("claim_quest_${def.id}")
                        ) {
                            Text(stringResource(R.string.quest_claim), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        !accepted -> OutlinedButton(
                            onClick = { onAcceptQuest(def.id) },
                            border = BorderStroke(1.dp, BronzeBorderBright),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 1.dp),
                            modifier = Modifier.height(26.dp).testTag("accept_quest_${def.id}")
                        ) {
                            Text(stringResource(R.string.quest_start), color = BronzeText, fontSize = 9.sp)
                        }
                        else -> Text(
                            text = stringResource(R.string.quest_in_progress),
                            color = ArcaneCyan,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }
    }
}
