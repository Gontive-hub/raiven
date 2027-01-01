package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.HeroSave
import com.example.data.local.InventoryItem
import com.example.data.local.QuestProgressEntity
import com.example.game.CraftSkillId
import com.example.game.CraftSkillProgress
import com.example.game.EquipSlot
import com.example.game.ForgeMaterialDef
import com.example.game.ForgeRecipe
import com.example.game.GameCatalog
import com.example.game.GamePanel
import com.example.game.HeroClass
import com.example.game.ItemRarity
import com.example.game.ItemTemplate
import com.example.game.PotionCatalog
import com.example.game.PotionDef
import com.example.game.QUICK_SLOT_COUNT
import com.example.game.ZoneId
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.CrimsonHp
import com.example.ui.theme.EmeraldLife
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudNight
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ComputedStats

@Composable
fun GamePanelOverlay(
    panel: GamePanel,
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
    onBuyShopItem: (ItemTemplate) -> Unit,
    onEnhanceWeapon: () -> Unit,
    onTravelToZone: (ZoneId) -> Unit,
    currentDungeonFloor: Int = 1,
    quickSlots: List<String?> = List(QUICK_SLOT_COUNT) { null },
    pendingAssignSlot: Int? = null,
    onAssignQuickSlot: (Int, String?) -> Unit = { _, _ -> },
    onUsePotion: (String) -> Unit = {},
    onBuyTieredPotion: (PotionDef) -> Unit = {},
    craftSkills: Map<CraftSkillId, CraftSkillProgress> = emptyMap(),
    onCraftAlchemyPotion: (com.example.game.AlchemyRecipe) -> Unit = {},
    onBuyForgeMaterial: (ForgeMaterialDef) -> Unit = {},
    onCraftForgeMaterial: (ForgeRecipe) -> Unit = {},
    onEnhanceEquippedItem: (InventoryItem) -> Unit = {},
    activeNpcQuestId: String? = null,
    activeNpcName: String = "",
    isPickaxeEquipped: Boolean = false,
    onToggleEquipPickaxe: () -> Unit = {},
    onBuySeed: (String, Int) -> Unit = { _, _ -> },
    onSellCrop: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = panel != GamePanel.NONE, onBack = onClose)

    if (panel == GamePanel.NPC_QUEST) {
        val questDef = GameCatalog.quests.firstOrNull { it.id == activeNpcQuestId }
            ?: GameCatalog.quests.firstOrNull()
        if (questDef != null) {
            val prog = quests.firstOrNull { it.questId == questDef.id }
            OrnateQuestOfferOverlay(
                quest = questDef,
                progress = prog,
                npcName = activeNpcName.ifBlank { "دليل المهام" },
                onAccept = {
                    onAcceptQuest(questDef.id)
                    onClose()
                },
                onClaim = {
                    onClaimQuest(questDef.id)
                    onClose()
                },
                onDecline = onClose,
                onTravel = { onTravelToZone(questDef.zoneHint) },
                modifier = modifier
            )
            return
        }
    }

    if (panel == GamePanel.INVENTORY || panel == GamePanel.SKILLS || panel == GamePanel.QUESTS) {
        val initialTab = when (panel) {
            GamePanel.SKILLS -> InventoryFrameTab.SKILLS
            GamePanel.QUESTS -> InventoryFrameTab.QUESTS
            else -> InventoryFrameTab.BAG
        }
        OrnateInventoryOverlay(
            initialTab = initialTab,
            hero = hero,
            stats = stats,
            inventory = inventory,
            quests = quests,
            onClose = onClose,
            onEquipItem = onEquipItem,
            onSellItem = onSellItem,
            onAcceptQuest = onAcceptQuest,
            onClaimQuest = onClaimQuest,
            onUpgradeSkill = onUpgradeSkill,
            onEnhanceWeapon = onEnhanceWeapon,
            onTravelToZone = onTravelToZone,
            quickSlots = quickSlots,
            pendingAssignSlot = pendingAssignSlot,
            onAssignQuickSlot = onAssignQuickSlot,
            onUsePotion = onUsePotion,
            craftSkills = craftSkills,
            onCraftAlchemyPotion = onCraftAlchemyPotion,
            isPickaxeEquipped = isPickaxeEquipped,
            onToggleEquipPickaxe = onToggleEquipPickaxe,
            modifier = modifier
        )
        return
    }

    if (panel == GamePanel.SHOP) {
        OrnateBlacksmithShopOverlay(
            hero = hero,
            inventory = inventory,
            craftSkills = craftSkills,
            initialTab = 3,
            onBuyShopItem = onBuyShopItem,
            onBuyTieredPotion = onBuyTieredPotion,
            onBuyForgeMaterial = onBuyForgeMaterial,
            onCraftForgeMaterial = onCraftForgeMaterial,
            onEnhanceEquippedItem = onEnhanceEquippedItem,
            onSellItem = onSellItem,
            onClose = onClose,
            modifier = modifier
        )
        return
    }

    if (panel == GamePanel.SEED_SHOP) {
        SeedShopOverlay(
            hero = hero,
            inventory = inventory,
            craftSkills = craftSkills,
            onBuySeed = onBuySeed,
            onSellCrop = onSellCrop,
            onClose = onClose,
            modifier = modifier
        )
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xA6080E1B))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = HudSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, HudBorder),
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .fillMaxHeight(0.84f)
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                val titleText = when (panel) {
                    GamePanel.SHOP -> stringResource(R.string.shop_title)
                    GamePanel.MAP -> stringResource(R.string.map_title)
                    else -> ""
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HudSurfaceElevated)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(titleText, style = MaterialTheme.typography.titleLarge, color = SunGoldBright)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = HudNight,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, SunGold.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = SunGold, modifier = Modifier.size(14.dp))
                                Text("${hero.gold}", color = SunGold, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        IconButton(onClick = onClose, modifier = Modifier.testTag("close_panel_button")) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.btn_close), tint = TextPrimary)
                        }
                    }
                }

                // Body
                Box(modifier = Modifier.weight(1f).padding(14.dp)) {
                    when (panel) {
                        GamePanel.SHOP -> ShopPanelBody(hero, inventory, onBuyTieredPotion, onBuyShopItem, onEnhanceWeapon)
                        GamePanel.MAP -> MapPanelBody(ZoneId.fromId(hero.currentZoneId), currentDungeonFloor, hero.level, onTravelToZone)
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestsPanelBody(
    quests: List<QuestProgressEntity>,
    onAcceptQuest: (String) -> Unit,
    onClaimQuest: (String) -> Unit,
    onTravelToZone: (ZoneId) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(GameCatalog.quests, key = { it.id }) { def ->
            val prog = quests.firstOrNull { it.questId == def.id }
            val count = prog?.currentCount ?: 0
            val accepted = prog?.isAccepted == true
            val claimed = prog?.isClaimed == true
            val ready = count >= def.requiredCount && !claimed

            Surface(
                color = when {
                    claimed -> Color(0xFF132234)
                    ready -> Color(0xFF1F362C)
                    else -> HudNight
                },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    when {
                        ready -> EmeraldLife
                        accepted -> SunGold.copy(alpha = 0.6f)
                        else -> Color(0x33FFFFFF)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                if (claimed) Icons.Default.CheckCircle else Icons.Default.TaskAlt,
                                contentDescription = null,
                                tint = if (claimed || ready) EmeraldLife else SunGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(def.titleAr, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Text(
                            text = def.zoneHint.nameAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcaneCyan,
                            modifier = Modifier.clickable { onTravelToZone(def.zoneHint) }
                        )
                    }
                    Text(def.descAr, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    LinearProgressIndicator(
                        progress = { (count.toFloat() / def.requiredCount.toFloat()).coerceIn(0f, 1f) },
                        color = if (ready || claimed) EmeraldLife else SunGold,
                        trackColor = HudSurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "التقدم: $count/${def.requiredCount}  •  +${def.xpReward} XP  •  +${def.goldReward} ذهب",
                            style = MaterialTheme.typography.labelMedium,
                            color = SunGold
                        )
                        when {
                            claimed -> Text(stringResource(R.string.quest_completed), color = EmeraldLife, fontWeight = FontWeight.Bold)
                            ready -> Button(
                                onClick = { onClaimQuest(def.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldLife, contentColor = HudNight),
                                modifier = Modifier.testTag("claim_quest_${def.id}")
                            ) {
                                Text(stringResource(R.string.quest_claim))
                            }
                            !accepted -> OutlinedButton(
                                onClick = { onAcceptQuest(def.id) },
                                border = BorderStroke(1.dp, SunGold),
                                modifier = Modifier.testTag("accept_quest_${def.id}")
                            ) {
                                Text(stringResource(R.string.quest_start), color = SunGold)
                            }
                            else -> Text(stringResource(R.string.quest_in_progress), color = ArcaneCyan)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillsPanelBody(hero: HeroSave, onUpgradeSkill: (Int) -> Unit) {
    val heroClass = HeroClass.fromId(hero.heroClassId)
    val skills = GameCatalog.getSkillsForClass(heroClass)
    val levels = listOf(hero.skill1Level, hero.skill2Level, hero.skill3Level)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            color = HudNight,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ArcaneCyan.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.skills_points_label), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("${hero.skillPoints}", style = MaterialTheme.typography.headlineMedium, color = SunGoldBright)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(skills.indices.toList()) { idx ->
                val skill = skills[idx]
                val lvl = levels[idx]
                Surface(
                    color = HudNight,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, heroClass.accentColor.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${skill.nameAr} (مستوى $lvl)",
                                style = MaterialTheme.typography.titleMedium,
                                color = heroClass.accentColor
                            )
                            Text(skill.descAr, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Text(
                                "استهلاك: ${skill.mpCost} MP  •  تهدئة: ${skill.cooldownSec} ث",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Button(
                            onClick = { onUpgradeSkill(idx) },
                            enabled = hero.skillPoints > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = HudNight),
                            modifier = Modifier.testTag("upgrade_skill_$idx")
                        ) {
                            Text(stringResource(R.string.skills_upgrade))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopPanelBody(
    hero: HeroSave,
    inventory: List<InventoryItem>,
    onBuyTieredPotion: (PotionDef) -> Unit,
    onBuyShopItem: (ItemTemplate) -> Unit,
    onEnhanceWeapon: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TabRow(selectedTabIndex = tab, containerColor = HudNight, contentColor = SunGold) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.shop_tab_items)) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.shop_tab_enhance)) })
        }

        if (tab == 0) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("جرعات الصحة والطاقة (3× لكل شراء)", style = MaterialTheme.typography.labelLarge, color = SunGoldBright)
                        PotionCatalog.shopPotions.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { def ->
                                    val owned = potionCountForTemplate(inventory, def.id)
                                    val res = potionDrawableRes(def.id)
                                    val accent = if (def.isMp) ArcaneCyan else CrimsonHp
                                    Surface(
                                        color = HudNight,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (res != null) {
                                                Image(
                                                    painter = painterResource(id = res),
                                                    contentDescription = def.nameAr,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.size(34.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(def.nameAr, color = accent, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                                Text("+${def.restoreAmount} • معك: $owned", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                                                Button(
                                                    onClick = { onBuyTieredPotion(def) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = HudNight),
                                                    modifier = Modifier.height(30.dp).padding(top = 2.dp).testTag("buy_${def.id}")
                                                ) {
                                                    Text("${def.price * 3}", fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                val shopTemplates = GameCatalog.itemTemplates.filter {
                    it.id != "wpn_starter" && it.id != "arm_starter" && it.id != "wpn_tenebra"
                }
                items(shopTemplates, key = { it.id }) { tpl ->
                    Surface(
                        color = HudNight,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, tpl.rarity.color.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.nameAr, style = MaterialTheme.typography.titleMedium, color = tpl.rarity.color)
                                val details = buildList {
                                    if (tpl.atkBonus > 0) add("+${tpl.atkBonus} هجوم")
                                    if (tpl.defBonus > 0) add("+${tpl.defBonus} دفاع")
                                    if (tpl.hpBonus > 0) add("+${tpl.hpBonus} صحة")
                                }.joinToString(" • ")
                                Text("${tpl.slot.nameAr} • ${tpl.rarity.nameAr} ($details)", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Button(
                                onClick = { onBuyShopItem(tpl) },
                                colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = HudNight),
                                modifier = Modifier.testTag("buy_item_${tpl.id}")
                            ) {
                                Text("${tpl.price}")
                            }
                        }
                    }
                }
            }
        } else {
            val weapon = inventory.firstOrNull { it.slotId == EquipSlot.WEAPON.id && it.isEquipped }
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    color = HudNight,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.5.dp, SunGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = SunGoldBright, modifier = Modifier.size(48.dp))
                        if (weapon == null) {
                            Text("جهّز سلاحاً من الحقيبة لتطويره لدى الحداد رامي!", color = TextSecondary)
                        } else {
                            val cost = GameCatalog.getEnhanceCost(weapon.enhanceLevel)
                            Text(
                                text = "${weapon.nameAr} +${weapon.enhanceLevel}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = SunGoldBright
                            )
                            Text(
                                text = "كل تطوير يزيد قوة الهجوم بمقدار +5 ويضيف توهجاً سحرياً لسلاحك ثلاثي الأبعاد! (فتح أجنحة النور عند +4)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            LinearProgressIndicator(
                                progress = { weapon.enhanceLevel / 10f },
                                color = SunGold,
                                trackColor = HudSurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                            Button(
                                onClick = onEnhanceWeapon,
                                enabled = weapon.enhanceLevel < 10 && hero.gold >= cost,
                                colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = HudNight),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("enhance_weapon_button")
                            ) {
                                Text(
                                    if (weapon.enhanceLevel >= 10) "الحد الأقصى +10!" else "تطوير إلى +${weapon.enhanceLevel + 1} ($cost ذهب)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapPanelBody(
    currentZone: ZoneId,
    currentDungeonFloor: Int,
    heroLevel: Int,
    onTravelToZone: (ZoneId) -> Unit
) {
    val mapZones = remember { ZoneId.entries }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(mapZones) { zone ->
            val isDungeonCard = zone == ZoneId.ROMINA_DUNGEON
            val isHere = zone == currentZone
            val zoneColor = when {
                zone == ZoneId.ROMINA -> EmeraldLife
                zone == ZoneId.EMERALD_FOREST -> ArcaneCyan
                zone == ZoneId.EMERALD_CASTLE -> EmeraldLife
                zone == ZoneId.EMBER_CANYON || zone == ZoneId.VOLCANO_ISLAND -> CrimsonHp
                zone == ZoneId.SNOW_VILLAGE || zone == ZoneId.WINTER_VILLAGE -> ArcaneCyan
                zone == ZoneId.ICE_CAVE -> Color(0xFF38BDF8)
                zone == ZoneId.EMERALD_CAVE -> Color(0xFF10B981)
                zone == ZoneId.FARM -> Color(0xFF84CC16)
                zone.isRominaDungeon -> SunGold
                else -> ArcaneCyan
            }
            val title = if (isDungeonCard) "سرداب رومينا (7 طوابق)" else zone.nameAr
            val subtitle = if (isDungeonCard) {
                if (currentZone == ZoneId.ROMINA_DUNGEON) {
                    val spec = com.example.engine3d.RominaDungeonLayout.floorSpec(currentDungeonFloor)
                    "موقعك الحالي: الطابق $currentDungeonFloor / 7 — ${spec.subtitleAr}"
                } else "7 طوابق متصلة بدرج صعود متواصل وقاعة الزعيم في الطابق السابع"
            } else zone.subtitleAr
            Surface(
                color = if (isHere) HudSurfaceElevated else HudNight,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(if (isHere) 2.dp else 1.dp, zoneColor.copy(alpha = 0.75f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Explore, contentDescription = null, tint = zoneColor, modifier = Modifier.size(34.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleLarge, color = zoneColor)
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text(
                            "المستوى المقترح: ${zone.recommendedLevel}+",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (heroLevel >= zone.recommendedLevel) EmeraldLife else SunGold
                        )
                    }
                    Button(
                        onClick = { onTravelToZone(zone) },
                        enabled = !isHere,
                        colors = ButtonDefaults.buttonColors(containerColor = zoneColor, contentColor = HudNight),
                        modifier = Modifier.testTag("travel_${zone.id}")
                    ) {
                        Text(if (isHere) stringResource(R.string.map_current) else stringResource(R.string.map_travel))
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}
