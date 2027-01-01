package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ClericAccent
import com.example.ui.theme.FighterAccent
import com.example.ui.theme.HunterAccent
import com.example.ui.theme.RarityCommon
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.RarityRare

enum class HeroClass(
    val id: String,
    val nameAr: String,
    val titleAr: String,
    val descAr: String,
    val baseHp: Int,
    val baseMp: Int,
    val baseAtk: Int,
    val baseDef: Int,
    val attackRange: Float,
    val moveSpeed: Float,
    val accentColor: Color
) {
    FIGHTER(
        id = "FIGHTER",
        nameAr = "مبارز",
        titleAr = "حامي رومينا",
        descAr = "درع منيع وهجمات سيف سريعة مع إعصار النصل القاتل",
        baseHp = 220,
        baseMp = 90,
        baseAtk = 26,
        baseDef = 12,
        attackRange = 3.2f,
        moveSpeed = 7.4f,
        accentColor = FighterAccent
    ),
    HUNTER(
        id = "HUNTER",
        nameAr = "صياد",
        titleAr = "سهم الغابة",
        descAr = "سهام بعيدة المدى وسرعة خاطفة مع وابل السهام المزدوج",
        baseHp = 165,
        baseMp = 115,
        baseAtk = 30,
        baseDef = 7,
        attackRange = 11.5f,
        moveSpeed = 8.4f,
        accentColor = HunterAccent
    ),
    CLERIC(
        id = "CLERIC",
        nameAr = "عطار",
        titleAr = "حكيم النور",
        descAr = "سحر سماوي بعيد المدى وقدرة شفاء نورانية للبقاء",
        baseHp = 175,
        baseMp = 165,
        baseAtk = 27,
        baseDef = 9,
        attackRange = 10.5f,
        moveSpeed = 7.8f,
        accentColor = ClericAccent
    );

    companion object {
        fun fromId(id: String): HeroClass = entries.firstOrNull { it.id == id } ?: FIGHTER
    }
}

enum class ZoneId(
    val id: String,
    val nameAr: String,
    val subtitleAr: String,
    val recommendedLevel: Int,
    val worldRadius: Float
) {
    ROMINA(
        id = "ROMINA",
        nameAr = "قرية رومينا",
        subtitleAr = "سهول البداية المشمسة",
        recommendedLevel = 1,
        worldRadius = 56f
    ),
    EMERALD_FOREST(
        id = "EMERALD_FOREST",
        nameAr = "غابة الزمرد",
        subtitleAr = "موطن الأرواح والبلورات",
        recommendedLevel = 6,
        worldRadius = 58f
    ),
    EMBER_CANYON(
        id = "EMBER_CANYON",
        nameAr = "وادي النار",
        subtitleAr = "معقل التنين القرمزي",
        recommendedLevel = 12,
        worldRadius = 58f
    ),
    SNOW_VILLAGE(
        id = "SNOW_VILLAGE",
        nameAr = "القرية الثلجية",
        subtitleAr = "أرض العجائب المتجمدة",
        recommendedLevel = 21,
        worldRadius = 38f
    ),
    WINTER_VILLAGE(
        id = "WINTER_VILLAGE",
        nameAr = "الضفة المتجمدة",
        subtitleAr = "الجزء الثاني للقرية الثلجية",
        recommendedLevel = 25,
        worldRadius = 38f
    ),
    VOLCANO_ISLAND(
        id = "VOLCANO_ISLAND",
        nameAr = "جزيرة البركان",
        subtitleAr = "تفرع وادي النار",
        recommendedLevel = 15,
        worldRadius = 34f
    ),
    EMERALD_CASTLE(
        id = "EMERALD_CASTLE",
        nameAr = "قلعة الزمرد",
        subtitleAr = "تفرع غابة الزمرد",
        recommendedLevel = 9,
        worldRadius = 48f
    ),
    ROMINA_DUNGEON(
        id = "ROMINA_DUNGEON",
        nameAr = "سرداب رومينا",
        subtitleAr = "7 طوابق متصلة بدرج صعود",
        recommendedLevel = 4,
        worldRadius = 155f
    ),
    ICE_CAVE(
        id = "ICE_CAVE",
        nameAr = "كهف الجليد",
        subtitleAr = "تفرع قرية رومينا — غني بالبلورات والمعادن",
        recommendedLevel = 12,
        worldRadius = 34f
    ),
    EMERALD_CAVE(
        id = "EMERALD_CAVE",
        nameAr = "كهف الزمرد",
        subtitleAr = "منجم غابة الزمرد — ذهب وفضة وحديد ونحاس وبلورات",
        recommendedLevel = 9,
        worldRadius = 34f
    ),
    FARM(
        id = "FARM",
        nameAr = "المزرعة",
        subtitleAr = "أرض زراعية خصبة — احرث وازرع واحصد",
        recommendedLevel = 1,
        worldRadius = 26f
    );

    val isRominaDungeon: Boolean
        get() = this == ROMINA_DUNGEON

    val isCave: Boolean
        get() = this == ROMINA_DUNGEON || this == ICE_CAVE || this == EMERALD_CAVE

    val isFarm: Boolean
        get() = this == FARM

    companion object {
        fun fromId(id: String): ZoneId = entries.firstOrNull { it.id == id } ?: ROMINA
    }
}

enum class EquipSlot(val id: String, val nameAr: String) {
    WEAPON("WEAPON", "سلاح"),
    ARMOR("ARMOR", "درع"),
    HELM("HELM", "خوذة"),
    RING("RING", "خاتم");

    companion object {
        fun fromId(id: String): EquipSlot = entries.firstOrNull { it.id == id } ?: WEAPON
    }
}

enum class ItemRarity(val id: String, val nameAr: String, val color: Color, val multiplier: Float) {
    COMMON("COMMON", "عادي", RarityCommon, 1.0f),
    RARE("RARE", "نادر", RarityRare, 1.35f),
    EPIC("EPIC", "ملحمي", RarityEpic, 1.75f),
    LEGENDARY("LEGENDARY", "أسطوري", RarityLegendary, 2.3f);

    companion object {
        fun fromId(id: String): ItemRarity = entries.firstOrNull { it.id == id } ?: COMMON
    }
}

enum class MonsterTier { WEAK, MEDIUM, STRONG, BOSS }

enum class MonsterType(
    val id: String,
    val nameAr: String,
    val maxHp: Int,
    val attack: Int,
    val defense: Int,
    val xpReward: Int,
    val goldMin: Int,
    val goldMax: Int,
    val moveSpeed: Float,
    val aggroRange: Float,
    val attackRange: Float,
    val scale: Float,
    val tier: MonsterTier,
    val isBoss: Boolean = false
) {
    SHROOM(
        id = "SHROOM",
        nameAr = "فطر غاضب",
        maxHp = 115,
        attack = 12,
        defense = 4,
        xpReward = 52,
        goldMin = 20,
        goldMax = 35,
        moveSpeed = 3.2f,
        aggroRange = 9.0f,
        attackRange = 2.2f,
        scale = 1.05f,
        tier = MonsterTier.WEAK
    ),
    WOLF(
        id = "WOLF",
        nameAr = "ذئب السهل",
        maxHp = 165,
        attack = 18,
        defense = 6,
        xpReward = 78,
        goldMin = 30,
        goldMax = 55,
        moveSpeed = 5.4f,
        aggroRange = 11.5f,
        attackRange = 2.6f,
        scale = 1.1f,
        tier = MonsterTier.WEAK
    ),
    IMP(
        id = "IMP",
        nameAr = "خفاش الغابة",
        maxHp = 240,
        attack = 24,
        defense = 9,
        xpReward = 115,
        goldMin = 48,
        goldMax = 80,
        moveSpeed = 4.9f,
        aggroRange = 12.0f,
        attackRange = 6.5f,
        scale = 1.05f,
        tier = MonsterTier.MEDIUM
    ),
    TREANT(
        id = "TREANT",
        nameAr = "غول الكهف",
        maxHp = 540,
        attack = 36,
        defense = 14,
        xpReward = 260,
        goldMin = 120,
        goldMax = 190,
        moveSpeed = 3.6f,
        aggroRange = 13.0f,
        attackRange = 3.5f,
        scale = 1.65f,
        tier = MonsterTier.BOSS,
        isBoss = true
    ),
    ICE_MONSTER(
        id = "ICE_MONSTER",
        nameAr = "وحش الجليد",
        maxHp = 340,
        attack = 32,
        defense = 12,
        xpReward = 155,
        goldMin = 65,
        goldMax = 105,
        moveSpeed = 4.2f,
        aggroRange = 11.5f,
        attackRange = 3.0f,
        scale = 1.15f,
        tier = MonsterTier.MEDIUM
    ),
    LIZARD(
        id = "LIZARD",
        nameAr = "سلمندر اللهب",
        maxHp = 360,
        attack = 38,
        defense = 13,
        xpReward = 165,
        goldMin = 70,
        goldMax = 110,
        moveSpeed = 5.0f,
        aggroRange = 13.0f,
        attackRange = 3.0f,
        scale = 1.2f,
        tier = MonsterTier.STRONG
    ),
    EMBER_KNIGHT(
        id = "EMBER_KNIGHT",
        nameAr = "محارب الغوبلن",
        maxHp = 490,
        attack = 48,
        defense = 18,
        xpReward = 230,
        goldMin = 100,
        goldMax = 155,
        moveSpeed = 4.6f,
        aggroRange = 13.5f,
        attackRange = 3.4f,
        scale = 1.32f,
        tier = MonsterTier.STRONG
    ),
    VULKAROS(
        id = "VULKAROS",
        nameAr = "غول الجمر المدرع",
        maxHp = 560,
        attack = 56,
        defense = 21,
        xpReward = 260,
        goldMin = 115,
        goldMax = 175,
        moveSpeed = 4.3f,
        aggroRange = 13.8f,
        attackRange = 3.5f,
        scale = 1.42f,
        tier = MonsterTier.STRONG
    ),
    STONE_GOLEM(
        id = "STONE_GOLEM",
        nameAr = "عملاق الحجر",
        maxHp = 440,
        attack = 38,
        defense = 18,
        xpReward = 195,
        goldMin = 75,
        goldMax = 120,
        moveSpeed = 3.4f,
        aggroRange = 11.5f,
        attackRange = 3.1f,
        scale = 1.35f,
        tier = MonsterTier.STRONG
    ),
    MAGMA_HOUND(
        id = "MAGMA_HOUND",
        nameAr = "كلب الحمم",
        maxHp = 580,
        attack = 54,
        defense = 19,
        xpReward = 265,
        goldMin = 120,
        goldMax = 185,
        moveSpeed = 5.4f,
        aggroRange = 14.5f,
        attackRange = 3.2f,
        scale = 1.45f,
        tier = MonsterTier.STRONG
    ),
    DRAGON_BOSS(
        id = "DRAGON_BOSS",
        nameAr = "التنين القرمزي",
        maxHp = 1350,
        attack = 68,
        defense = 24,
        xpReward = 700,
        goldMin = 350,
        goldMax = 550,
        moveSpeed = 4.5f,
        aggroRange = 16.0f,
        attackRange = 5.0f,
        scale = 2.0f,
        tier = MonsterTier.BOSS,
        isBoss = true
    ),
    RUNE_GOLEM(
        id = "RUNE_GOLEM",
        nameAr = "غولم الرون",
        maxHp = 980,
        attack = 56,
        defense = 24,
        xpReward = 460,
        goldMin = 180,
        goldMax = 290,
        moveSpeed = 3.5f,
        aggroRange = 14.5f,
        attackRange = 3.8f,
        scale = 1.62f,
        tier = MonsterTier.BOSS,
        isBoss = true
    ),
    STONE_PLANT_GOLEM(
        id = "STONE_PLANT_GOLEM",
        nameAr = "غولم النبات الصخري",
        maxHp = 1180,
        attack = 64,
        defense = 28,
        xpReward = 560,
        goldMin = 220,
        goldMax = 350,
        moveSpeed = 3.4f,
        aggroRange = 14.5f,
        attackRange = 3.9f,
        scale = 1.68f,
        tier = MonsterTier.BOSS,
        isBoss = true
    ),
    ICE_GOLEM_BOSS(
        id = "ICE_GOLEM_BOSS",
        nameAr = "غولم الجليد",
        maxHp = 1420,
        attack = 72,
        defense = 32,
        xpReward = 680,
        goldMin = 280,
        goldMax = 430,
        moveSpeed = 3.6f,
        aggroRange = 15.0f,
        attackRange = 4.0f,
        scale = 1.72f,
        tier = MonsterTier.BOSS,
        isBoss = true
    ),
    MAGMA_GOLEM(
        id = "MAGMA_GOLEM",
        nameAr = "غولم الحمم",
        maxHp = 1780,
        attack = 84,
        defense = 36,
        xpReward = 920,
        goldMin = 380,
        goldMax = 620,
        moveSpeed = 3.8f,
        aggroRange = 16.0f,
        attackRange = 4.2f,
        scale = 1.82f,
        tier = MonsterTier.BOSS,
        isBoss = true
    )
}

data class SkillDef(
    val index: Int,
    val nameAr: String,
    val descAr: String,
    val mpCost: Int,
    val cooldownSec: Float,
    val damageMultiplier: Float,
    val range: Float,
    val isHeal: Boolean = false,
    val isAoe: Boolean = false
)

data class QuestDef(
    val id: String,
    val titleAr: String,
    val descAr: String,
    val targetMonster: MonsterType,
    val requiredCount: Int,
    val xpReward: Int,
    val goldReward: Int,
    val rewardItemId: String? = null,
    val zoneHint: ZoneId
)

data class ItemTemplate(
    val id: String,
    val nameAr: String,
    val slot: EquipSlot,
    val rarity: ItemRarity,
    val atkBonus: Int,
    val defBonus: Int,
    val hpBonus: Int,
    val price: Int
)

const val POTION_SLOT_ID = "POTION"
const val QUICK_SLOT_COUNT = 6

enum class PotionTier(val labelAr: String, val rarity: ItemRarity) {
    LOW("قليلة", ItemRarity.COMMON),
    MEDIUM("متوسطة", ItemRarity.RARE),
    HIGH("عالية", ItemRarity.EPIC)
}

data class PotionDef(
    val id: String,
    val nameAr: String,
    val isMp: Boolean,
    val tier: PotionTier,
    val restoreAmount: Int,
    val price: Int,
    val starterCount: Int,
    val effect: PotionEffect = if (isMp) PotionEffect.MP else PotionEffect.HP,
    val buffPct: Int = 0,
    val durationSec: Float = 0f,
    val isCraftableOnly: Boolean = false
)

object PotionCatalog {
    val all: List<PotionDef> = listOf(
        // Classic tiered HP & MP potions (shop + starter)
        PotionDef("potion_hp_small", "جرعة صحة صغيرة", false, PotionTier.LOW, 95, 20, 8),
        PotionDef("potion_hp_medium", "جرعة صحة متوسطة", false, PotionTier.MEDIUM, 240, 45, 5),
        PotionDef("potion_hp_large", "جرعة صحة كبيرة", false, PotionTier.HIGH, 520, 95, 3),
        PotionDef("potion_mp_small", "جرعة طاقة صغيرة", true, PotionTier.LOW, 55, 20, 8),
        PotionDef("potion_mp_medium", "جرعة طاقة متوسطة", true, PotionTier.MEDIUM, 130, 45, 5),
        PotionDef("potion_mp_large", "جرعة طاقة كبيرة", true, PotionTier.HIGH, 280, 95, 3),
        // 12 Alchemy-crafted Buff & Antidote Potions (Strength, Agility, Skill, Antidote)
        PotionDef("potion_str_small", "جرعة قوة صغيرة", false, PotionTier.LOW, 0, 35, 0, PotionEffect.STRENGTH, 15, 45f, true),
        PotionDef("potion_str_medium", "جرعة قوة متوسطة", false, PotionTier.MEDIUM, 0, 80, 0, PotionEffect.STRENGTH, 28, 60f, true),
        PotionDef("potion_str_large", "جرعة قوة عالية", false, PotionTier.HIGH, 0, 160, 0, PotionEffect.STRENGTH, 45, 90f, true),
        PotionDef("potion_agi_small", "جرعة رشاقة صغيرة", false, PotionTier.LOW, 0, 35, 0, PotionEffect.AGILITY, 18, 45f, true),
        PotionDef("potion_agi_medium", "جرعة رشاقة متوسطة", false, PotionTier.MEDIUM, 0, 80, 0, PotionEffect.AGILITY, 30, 60f, true),
        PotionDef("potion_agi_large", "جرعة رشاقة عالية", false, PotionTier.HIGH, 0, 160, 0, PotionEffect.AGILITY, 45, 90f, true),
        PotionDef("potion_skl_small", "جرعة مهارة صغيرة", false, PotionTier.LOW, 0, 35, 0, PotionEffect.SKILL, 20, 45f, true),
        PotionDef("potion_skl_medium", "جرعة مهارة متوسطة", false, PotionTier.MEDIUM, 0, 80, 0, PotionEffect.SKILL, 35, 60f, true),
        PotionDef("potion_skl_large", "جرعة مهارة عالية", false, PotionTier.HIGH, 0, 160, 0, PotionEffect.SKILL, 55, 90f, true),
        PotionDef("potion_ant_small", "ترياق سموم صغير", false, PotionTier.LOW, 60, 30, 0, PotionEffect.ANTIDOTE, 0, 10f, true),
        PotionDef("potion_ant_medium", "ترياق سموم متوسط", false, PotionTier.MEDIUM, 160, 70, 0, PotionEffect.ANTIDOTE, 0, 20f, true),
        PotionDef("potion_ant_large", "ترياق سموم عالي", false, PotionTier.HIGH, 350, 140, 0, PotionEffect.ANTIDOTE, 0, 35f, true)
    )

    val shopPotions: List<PotionDef>
        get() = all.filter { !it.isCraftableOnly }

    val craftablePotions: List<PotionDef>
        get() = all.filter { it.isCraftableOnly }

    fun byId(id: String): PotionDef? = all.firstOrNull { it.id == id }
}

enum class NpcRole { QUEST_GUIDE, BLACKSMITH, SEED_MERCHANT }

enum class NpcAppearance { ADVENTURER, SWORDSMAN, SCHOOL_BOY }

data class NpcDef(
    val id: String,
    val nameAr: String,
    val titleAr: String,
    val role: NpcRole,
    val x: Float,
    val z: Float,
    val yaw: Float,
    val appearance: NpcAppearance = NpcAppearance.ADVENTURER
)

data class PortalDef(
    val id: String,
    val targetZone: ZoneId,
    val labelAr: String,
    val x: Float,
    val z: Float,
    val spawnX: Float,
    val spawnZ: Float
)

enum class GamePanel {
    NONE, INVENTORY, QUESTS, SKILLS, SHOP, MAP, NPC_QUEST, SEED_SHOP
}

data class FloatingText(
    val id: Int,
    val text: String,
    val screenX: Float,
    val screenY: Float,
    val color: Long,
    val isCrit: Boolean,
    val alpha: Float,
    val scale: Float
)

data class WorldLabel(
    val id: String,
    val text: String,
    val subText: String?,
    val screenX: Float,
    val screenY: Float,
    val hpFraction: Float?,
    val isBoss: Boolean,
    val isNpc: Boolean,
    val isSelected: Boolean,
    val isPortal: Boolean,
    val isStair: Boolean = false,
    val hasQuestMarker: Boolean = false,
    val level: Int? = null,
    val levelDiffColorKind: Int = 0 // 0 = neutral, 1 = green (<=0), 2 = yellow (+1..+9), 3 = dark red (>=+10)
)

data class WorldHerbMarker(
    val uid: Int,
    val herbId: String,
    val nameAr: String,
    val screenX: Float,
    val screenY: Float,
    val isNearby: Boolean,
    val scale: Float
)

data class WorldCrystalMarker(
    val uid: Int,
    val crystalId: String,
    val nameAr: String,
    val requiredLevel: Int,
    val screenX: Float,
    val screenY: Float,
    val isNearby: Boolean,
    val scale: Float
)

data class WorldLootMarker(
    val uid: Int,
    val labelAr: String,
    val goldAmount: Int,
    val rarity: ItemRarity?,
    val dropMaterialId: String?,
    val screenX: Float,
    val screenY: Float,
    val isNearby: Boolean,
    val scale: Float
)

data class MinimapDot(
    val normX: Float,
    val normZ: Float,
    val kind: Int // 0 = monster, 1 = boss, 2 = npc, 3 = portal, 4 = loot, 5 = herb, 6 = crystal vein
)

data class HudSnapshot(
    val heroX: Float = 0f,
    val heroZ: Float = 0f,
    val heroYaw: Float = 0f,
    val cameraYaw: Float = 0f,
    val currentZone: ZoneId = ZoneId.ROMINA,
    val currentDungeonFloor: Int = 1,
    val targetName: String? = null,
    val targetHpFraction: Float = 0f,
    val targetHpText: String = "",
    val targetIsBoss: Boolean = false,
    val targetLevel: Int? = null,
    val targetLevelDiffColorKind: Int = 0,
    val skillCooldowns: FloatArray = floatArrayOf(0f, 0f, 0f),
    val skillMaxCooldowns: FloatArray = floatArrayOf(4f, 6f, 10f),
    val nearbyNpcRole: NpcRole? = null,
    val nearbyNpcName: String? = null,
    val nearbyPortal: PortalDef? = null,
    val nearbyHerbUid: Int? = null,
    val nearbyHerbName: String? = null,
    val nearbyCrystalUid: Int? = null,
    val nearbyCrystalName: String? = null,
    val nearbyCrystalReqLevel: Int = 1,
    val nearbyLootUid: Int? = null,
    val nearbyLootLabel: String? = null,
    val nearbyFarmPlotIndex: Int? = null,
    val nearbyFarmPlotStage: FarmPlotStage? = null,
    val nearbyFarmPlotCropName: String? = null,
    val nearbyFarmPlotRemainingSec: Long = 0L,
    val floatingTexts: List<FloatingText> = emptyList(),
    val worldLabels: List<WorldLabel> = emptyList(),
    val herbMarkers: List<WorldHerbMarker> = emptyList(),
    val crystalMarkers: List<WorldCrystalMarker> = emptyList(),
    val lootMarkers: List<WorldLootMarker> = emptyList(),
    val minimapDots: List<MinimapDot> = emptyList(),
    val activeBuffs: List<ActiveBuff> = emptyList(),
    val isPoisoned: Boolean = false,
    val isAutoHunt: Boolean = false,
    val isMounted: Boolean = false,
    val isPickaxeEquipped: Boolean = false,
    val isMining: Boolean = false,
    val miningHitsDone: Int = 0,
    val miningHitsTotal: Int = 0,
    val isDead: Boolean = false,
    val activeToast: String? = null
)

object GameCatalog {
    fun getSkillsForClass(heroClass: HeroClass): List<SkillDef> = when (heroClass) {
        HeroClass.FIGHTER -> listOf(
            SkillDef(1, "ضربة اللهب", "قطعة سيف ملتهبة تسبب ضرراً عالياً", 18, 4.0f, 1.9f, 4.0f),
            SkillDef(2, "إعصار النصل", "دوران مدمر يصيب جميع الوحوش حولك", 26, 7.0f, 2.3f, 5.5f, isAoe = true),
            SkillDef(3, "صمود الفارس", "يستعيد صحة البطل ويطلق موجة حماية", 24, 11.0f, 1.5f, 4.5f, isHeal = true, isAoe = true)
        )
        HeroClass.HUNTER -> listOf(
            SkillDef(1, "سهم الرياح", "سهم خارق للسرعة يخترق دفاع الوحش", 16, 3.5f, 1.85f, 13.0f),
            SkillDef(2, "وابل السهام", "مطر من السهام يصيب الأعداء في النطاق", 28, 6.5f, 2.25f, 12.0f, isAoe = true),
            SkillDef(3, "بركة الغابة", "يجدد الحيوية ويطلق سهماً متفجراً", 24, 10.5f, 1.7f, 11.0f, isHeal = true, isAoe = true)
        )
        HeroClass.CLERIC -> listOf(
            SkillDef(1, "شعاع النور", "كرة ضوئية سريعة تسبب ضرراً سحرياً", 20, 3.8f, 2.0f, 12.0f),
            SkillDef(2, "انفجار السماء", "عاصفة نورانية تضرب كل وحش قريب", 32, 7.0f, 2.5f, 9.5f, isAoe = true),
            SkillDef(3, "نور الشفاء", "شفاء سماوي قوي يستعيد قدراً كبيراً من الصحة", 26, 9.5f, 0f, 0f, isHeal = true)
        )
    }

    val quests: List<QuestDef> = listOf(
        QuestDef(
            id = "q_shroom",
            titleAr = "خطر الفطر الغاضب",
            descAr = "اقضِ على 4 من الفطر الغاضب لحماية بساتين القرية",
            targetMonster = MonsterType.SHROOM,
            requiredCount = 4,
            xpReward = 210,
            goldReward = 160,
            rewardItemId = "arm_meadow_mail",
            zoneHint = ZoneId.ROMINA
        ),
        QuestDef(
            id = "q_wolf",
            titleAr = "صيد ذئاب السهل",
            descAr = "أبعد خطر 3 ذئاب شرسة عن طريق الغابة",
            targetMonster = MonsterType.WOLF,
            requiredCount = 3,
            xpReward = 310,
            goldReward = 240,
            rewardItemId = "hlm_guardian_crest",
            zoneHint = ZoneId.ROMINA
        ),
        QuestDef(
            id = "q_imp",
            titleAr = "خفافيش غابة الزمرد",
            descAr = "تخلص من 5 من خفافيش الغابة في غابة الزمرد",
            targetMonster = MonsterType.IMP,
            requiredCount = 5,
            xpReward = 480,
            goldReward = 340,
            rewardItemId = "wpn_emerald_relic",
            zoneHint = ZoneId.EMERALD_FOREST
        ),
        QuestDef(
            id = "q_treant",
            titleAr = "تحدي غول الكهف",
            descAr = "اهزم الزعيم غول الكهف في عمق غابة الزمرد",
            targetMonster = MonsterType.TREANT,
            requiredCount = 1,
            xpReward = 650,
            goldReward = 480,
            rewardItemId = "rng_emerald_heart",
            zoneHint = ZoneId.EMERALD_FOREST
        ),
        QuestDef(
            id = "q_dragon",
            titleAr = "أسطورة التنين القرمزي",
            descAr = "انتصر على التنين القرمزي في قلب وادي النار",
            targetMonster = MonsterType.DRAGON_BOSS,
            requiredCount = 1,
            xpReward = 1400,
            goldReward = 1200,
            rewardItemId = "wpn_dragon_legend",
            zoneHint = ZoneId.EMBER_CANYON
        ),
        QuestDef(
            id = "q_ice",
            titleAr = "عمالقة الجليد",
            descAr = "اهزم 4 من وحوش الجليد في القرية الثلجية",
            targetMonster = MonsterType.ICE_MONSTER,
            requiredCount = 4,
            xpReward = 440,
            goldReward = 320,
            rewardItemId = "arm_starlight_plate",
            zoneHint = ZoneId.SNOW_VILLAGE
        )
    )

    val itemTemplates: List<ItemTemplate> = listOf(
        // Starter & common
        ItemTemplate("wpn_starter", "سلاح المتدرب", EquipSlot.WEAPON, ItemRarity.COMMON, 8, 0, 0, 40),
        ItemTemplate("arm_starter", "رداء البداية", EquipSlot.ARMOR, ItemRarity.COMMON, 0, 6, 30, 40),
        // Rare shop & quest items
        ItemTemplate("wpn_silver_blade", "نصل رومينا الفضي", EquipSlot.WEAPON, ItemRarity.RARE, 20, 2, 15, 180),
        ItemTemplate("arm_meadow_mail", "درع السهول اللامع", EquipSlot.ARMOR, ItemRarity.RARE, 2, 16, 80, 175),
        ItemTemplate("hlm_guardian_crest", "خوذة حارس القرية", EquipSlot.HELM, ItemRarity.RARE, 5, 12, 60, 160),
        ItemTemplate("rng_azure_band", "خاتم النور الأزرق", EquipSlot.RING, ItemRarity.RARE, 11, 5, 45, 195),
        // Epic drops & shop
        ItemTemplate("wpn_emerald_relic", "سلاح الزمرد السحري", EquipSlot.WEAPON, ItemRarity.EPIC, 38, 4, 30, 420),
        ItemTemplate("arm_starlight_plate", "درع ضوء النجوم", EquipSlot.ARMOR, ItemRarity.EPIC, 6, 28, 150, 410),
        ItemTemplate("hlm_royal_crown", "تاج الفجر الملكي", EquipSlot.HELM, ItemRarity.EPIC, 10, 20, 110, 360),
        ItemTemplate("rng_emerald_heart", "خاتم قلب الزمرد", EquipSlot.RING, ItemRarity.EPIC, 22, 10, 95, 390),
        // Legendary
        ItemTemplate("wpn_dragon_legend", "أسطورة التنين القرمزي", EquipSlot.WEAPON, ItemRarity.LEGENDARY, 66, 10, 90, 980),
        ItemTemplate("arm_phoenix_aegis", "درع العنقاء الخالد", EquipSlot.ARMOR, ItemRarity.LEGENDARY, 12, 46, 260, 920),
        // Ultra-rare monster drop
        ItemTemplate("wpn_tenebra", "نصل تينيبرا الجحيمي", EquipSlot.WEAPON, ItemRarity.LEGENDARY, 78, 14, 135, 1600)
    )

    fun itemById(id: String): ItemTemplate? = itemTemplates.firstOrNull { it.id == id }

    fun getWeaponDisplayName(heroClass: HeroClass, template: ItemTemplate): String = when (template.id) {
        "wpn_starter" -> when (heroClass) {
            HeroClass.FIGHTER -> "سيف رومينا المبتدئ"
            HeroClass.HUNTER -> "قوس الصياد المبتدئ"
            HeroClass.CLERIC -> "عصا النور المبتدئة"
        }
        "wpn_silver_blade" -> when (heroClass) {
            HeroClass.FIGHTER -> "سيف رومينا الفضي"
            HeroClass.HUNTER -> "قوس الرياح الفضي"
            HeroClass.CLERIC -> "صولجان الفجر الفضي"
        }
        "wpn_emerald_relic" -> when (heroClass) {
            HeroClass.FIGHTER -> "سيف الزمرد العتيق"
            HeroClass.HUNTER -> "قوس الزمرد المسحور"
            HeroClass.CLERIC -> "عصا بلورات الزمرد"
        }
        "wpn_dragon_legend" -> when (heroClass) {
            HeroClass.FIGHTER -> "نصل التنين الأسطوري"
            HeroClass.HUNTER -> "قوس اللهب الأسطوري"
            HeroClass.CLERIC -> "صولجان التنين القرمزي"
        }
        "wpn_tenebra" -> when (heroClass) {
            HeroClass.FIGHTER -> "سيف تينيبرا الأسطوري"
            HeroClass.HUNTER -> "نصل تينيبرا الأسطوري"
            HeroClass.CLERIC -> "صولجان تينيبرا الأسطوري"
        }
        else -> template.nameAr
    }

    fun getZoneNpcs(zone: ZoneId): List<NpcDef> = when (zone) {
        ZoneId.ROMINA -> listOf(
            NpcDef("npc_lyla", "المرشدة ليلى", "دليلة المهام", NpcRole.QUEST_GUIDE, -5.5f, -5.0f, 35f, NpcAppearance.ADVENTURER),
            NpcDef("npc_haru", "الطالب هارو", "مساعد المهام", NpcRole.QUEST_GUIDE, 0.0f, -4.2f, 0f, NpcAppearance.SCHOOL_BOY),
            NpcDef("npc_rami", "الحداد رامي", "المتجر وتطوير الأسلحة", NpcRole.BLACKSMITH, 6.0f, -4.5f, -35f, NpcAppearance.SWORDSMAN)
        )
        ZoneId.EMERALD_FOREST -> listOf(
            NpcDef("npc_rami_f", "الحداد المتنقل", "تجارة وتطوير", NpcRole.BLACKSMITH, -4.0f, 18.0f, 180f, NpcAppearance.SCHOOL_BOY)
        )
        ZoneId.EMBER_CANYON -> listOf(
            NpcDef("npc_rami_c", "تاجر الوادي", "جرعات وتطوير", NpcRole.BLACKSMITH, -4.5f, 22.0f, 180f, NpcAppearance.SWORDSMAN)
        )
        ZoneId.SNOW_VILLAGE -> listOf(
            NpcDef("npc_snow_guide", "دليل الثلج", "دليل المهام", NpcRole.QUEST_GUIDE, -3.2f, 8.2f, 45f, NpcAppearance.ADVENTURER),
            NpcDef("npc_snow_shop", "تاجر الثلج", "متجر وهدايا الشتاء", NpcRole.BLACKSMITH, 3.2f, 8.2f, -45f, NpcAppearance.SCHOOL_BOY)
        )
        ZoneId.WINTER_VILLAGE -> listOf(
            NpcDef("npc_winter_watch", "حارس البحيرة", "حارس الضفة المتجمدة", NpcRole.QUEST_GUIDE, -4.5f, 6.0f, 80f, NpcAppearance.SWORDSMAN),
            NpcDef("npc_winter_trader", "تاجر الجليد", "مستلزمات الشتاء", NpcRole.BLACKSMITH, -4.5f, -4.0f, 95f, NpcAppearance.ADVENTURER)
        )
        ZoneId.VOLCANO_ISLAND -> listOf(
            NpcDef("npc_island_scout", "مستكشف البركان", "دليل الجزيرة البركانية", NpcRole.QUEST_GUIDE, -20.0f, 4.0f, 110f, NpcAppearance.ADVENTURER)
        )
        ZoneId.EMERALD_CASTLE -> listOf(
            NpcDef("npc_castle_smith", "حداد القلعة", "إمدادات وتطوير العتاد", NpcRole.BLACKSMITH, -4.6f, 20.5f, 35f, NpcAppearance.SWORDSMAN)
        )
        ZoneId.ROMINA_DUNGEON -> listOf(
            // Floor 1 scholar near entrance
            NpcDef("npc_dungeon_scholar", "العالم سليم", "باحث الآثار والمهام", NpcRole.QUEST_GUIDE, -6.2f, -2.6f, 120f, NpcAppearance.SCHOOL_BOY),
            // Floor 4 checkpoint merchant on the South-West corner of Floor 4 (y = 11.88m)
            NpcDef("npc_dungeon_smith", "تاجر السرداب", "إمدادات وتطوير منتصف السرداب", NpcRole.BLACKSMITH, -6.8f, -57.5f, 130f, NpcAppearance.SWORDSMAN)
        )
        ZoneId.ICE_CAVE -> listOf(
            NpcDef("npc_ice_cave_trader", "تاجر الكهف", "فأس التعدين ومستلزمات الجليد", NpcRole.BLACKSMITH, -4.8f, 17.5f, 130f, NpcAppearance.ADVENTURER)
        )
        ZoneId.EMERALD_CAVE -> listOf(
            NpcDef("npc_emerald_cave_trader", "تاجر المنجم", "فأس التعدين وصهر المعادن", NpcRole.BLACKSMITH, 4.8f, 17.5f, -135f, NpcAppearance.SWORDSMAN)
        )
        ZoneId.FARM -> listOf(
            NpcDef("npc_farm_merchant", "تاجر البذور", "بذور الزراعة ومستلزمات المزرعة", NpcRole.SEED_MERCHANT, 7.6f, 2.2f, -110f, NpcAppearance.SCHOOL_BOY)
        )
    }

    fun getZonePortals(zone: ZoneId): List<PortalDef> = when (zone) {
        ZoneId.ROMINA -> listOf(
            PortalDef("p_to_forest", ZoneId.EMERALD_FOREST, "بوابة غابة الزمرد", 0f, -30f, 0f, 20f),
            PortalDef("p_to_canyon", ZoneId.EMBER_CANYON, "بوابة وادي النار", 30f, -14f, 0f, 24f),
            PortalDef("p_to_snow", ZoneId.SNOW_VILLAGE, "بوابة القرية الثلجية", -30f, -14f, 0f, 16f),
            PortalDef("p_to_dungeon", ZoneId.ROMINA_DUNGEON, "بوابة سرداب رومينا", 0f, 25f, 0f, -2.5f),
            PortalDef("p_to_ice_cave", ZoneId.ICE_CAVE, "حفرة كهف الجليد", -22f, 16f, 0f, 18f)
        )
        ZoneId.EMERALD_FOREST -> listOf(
            PortalDef("p_f_to_romina", ZoneId.ROMINA, "العودة إلى رومينا", 0f, 26f, 0f, -24f),
            PortalDef("p_f_to_canyon", ZoneId.EMBER_CANYON, "بوابة وادي النار", 0f, -30f, 0f, 24f),
            PortalDef("p_f_to_castle", ZoneId.EMERALD_CASTLE, "بوابة قلعة الزمرد", 22f, -14f, 0f, 24f),
            PortalDef("p_f_to_emerald_cave", ZoneId.EMERALD_CAVE, "كهف منجم الزمرد", -22f, -12f, 0f, 18f)
        )
        ZoneId.EMBER_CANYON -> listOf(
            PortalDef("p_c_to_romina", ZoneId.ROMINA, "العودة إلى رومينا", 0f, 30f, 23f, -14f),
            PortalDef("p_c_to_forest", ZoneId.EMERALD_FOREST, "بوابة غابة الزمرد", -22f, 22f, 0f, -24f),
            PortalDef("p_c_to_island", ZoneId.VOLCANO_ISLAND, "بوابة جزيرة البركان", 22f, 18f, -16f, 10f)
        )
        ZoneId.SNOW_VILLAGE -> listOf(
            PortalDef("p_s_to_romina", ZoneId.ROMINA, "العودة إلى رومينا", 0f, 22f, -23f, -14f),
            PortalDef("p_s_to_winter", ZoneId.WINTER_VILLAGE, "الجزء الثاني: الضفة المتجمدة", -4.0f, -8.0f, -2.5f, 10f)
        )
        ZoneId.WINTER_VILLAGE -> listOf(
            PortalDef("p_w_to_snow", ZoneId.SNOW_VILLAGE, "العودة للقرية الثلجية", -2.5f, 18f, -4.0f, -4.0f)
        )
        ZoneId.VOLCANO_ISLAND -> listOf(
            PortalDef("p_vi_to_canyon", ZoneId.EMBER_CANYON, "العودة لوادي النار", -16f, 16f, 16f, 16f)
        )
        ZoneId.EMERALD_CASTLE -> listOf(
            PortalDef("p_ca_to_forest", ZoneId.EMERALD_FOREST, "العودة لغابة الزمرد", 0f, 30f, 18f, -14f)
        )
        ZoneId.ROMINA_DUNGEON -> listOf(
            PortalDef("p_d_to_romina", ZoneId.ROMINA, "العودة إلى رومينا", 6.2f, -2.2f, 0f, 20.5f)
        )
        ZoneId.ICE_CAVE -> listOf(
            PortalDef("p_ic_to_romina", ZoneId.ROMINA, "الصعود إلى رومينا", 0f, 22.0f, -17.8f, 15.2f)
        )
        ZoneId.EMERALD_CAVE -> listOf(
            PortalDef("p_ec_to_forest", ZoneId.EMERALD_FOREST, "الخروج لغابة الزمرد", 0f, 22.0f, -17.8f, -10.5f)
        )
        ZoneId.FARM -> listOf(
            PortalDef("p_farm_to_romina", ZoneId.ROMINA, "العودة إلى رومينا", 0f, 15.5f, 0f, 6f)
        )
    }

    fun getXpForNextLevel(level: Int): Int = 100 + (level - 1) * 85 + (level - 1) * (level - 1) * 20

    fun getEnhanceCost(currentPlus: Int): Int = 75 + currentPlus * 65 + currentPlus * currentPlus * 25

    data class MonsterScaledStats(
        val maxHp: Int,
        val attack: Int,
        val defense: Int,
        val xpReward: Int,
        val goldMin: Int,
        val goldMax: Int
    )

    fun getMonsterLevelRange(zone: ZoneId, type: MonsterType): IntRange = when (zone) {
        ZoneId.FARM -> 1..1
        ZoneId.ROMINA -> when (type) {
            MonsterType.SHROOM -> 1..3
            MonsterType.WOLF -> 2..5
            else -> 1..4
        }
        ZoneId.EMERALD_FOREST -> when (type) {
            MonsterType.SHROOM -> 5..7
            MonsterType.WOLF -> 6..8
            MonsterType.IMP -> 7..10
            MonsterType.EMBER_KNIGHT -> 8..10
            MonsterType.TREANT -> 8..8
            else -> 6..10
        }
        ZoneId.EMBER_CANYON -> when (type) {
            MonsterType.MAGMA_HOUND -> 12..15
            MonsterType.LIZARD -> 12..15
            MonsterType.VULKAROS -> 14..18
            MonsterType.EMBER_KNIGHT -> 14..18
            MonsterType.DRAGON_BOSS -> 18..18
            else -> 12..17
        }
        ZoneId.VOLCANO_ISLAND -> when (type) {
            MonsterType.MAGMA_HOUND -> 15..19
            MonsterType.LIZARD -> 14..18
            MonsterType.VULKAROS -> 16..20
            MonsterType.EMBER_KNIGHT -> 16..20
            else -> 15..19
        }
        ZoneId.SNOW_VILLAGE -> when (type) {
            MonsterType.ICE_MONSTER -> 21..26
            else -> 21..26
        }
        ZoneId.WINTER_VILLAGE -> when (type) {
            MonsterType.ICE_MONSTER -> 25..30
            else -> 25..30
        }
        ZoneId.EMERALD_CASTLE -> when (type) {
            MonsterType.IMP -> 9..11
            MonsterType.EMBER_KNIGHT -> 10..12
            MonsterType.TREANT -> 12..12
            else -> 9..12
        }
        ZoneId.ROMINA_DUNGEON -> when (type) {
            MonsterType.SHROOM -> 3..5
            MonsterType.WOLF -> 4..6
            MonsterType.IMP -> 4..8
            MonsterType.EMBER_KNIGHT -> 6..12
            MonsterType.TREANT -> 12..18
            MonsterType.RUNE_GOLEM -> 13..13
            MonsterType.STONE_PLANT_GOLEM -> 15..15
            MonsterType.ICE_GOLEM_BOSS -> 17..17
            MonsterType.MAGMA_GOLEM -> 20..20
            else -> 4..10
        }
        ZoneId.ICE_CAVE -> when (type) {
            MonsterType.ICE_MONSTER -> 11..15
            else -> 11..15
        }
        ZoneId.EMERALD_CAVE -> when (type) {
            MonsterType.STONE_GOLEM -> 8..12
            MonsterType.IMP -> 7..10
            else -> 8..12
        }
    }

    fun computeMonsterStats(type: MonsterType, level: Int): MonsterScaledStats {
        val lvl = level.coerceAtLeast(1)
        val curveHp = 105f + (lvl - 1) * 44f
        val curveAtk = 11f + (lvl - 1) * 3.8f
        val curveDef = 3.5f + (lvl - 1) * 1.8f
        val curveXp = 48f + (lvl - 1) * 26f
        val curveGoldMin = 18f + (lvl - 1) * 9f
        val curveGoldMax = 32f + (lvl - 1) * 14f

        if (type.isBoss) {
            return when (type) {
                MonsterType.DRAGON_BOSS -> MonsterScaledStats(
                    maxHp = maxOf((curveHp * 3.25f).toInt(), 2200),
                    attack = maxOf((curveAtk * 1.90f).toInt(), 96),
                    defense = maxOf((curveDef * 1.95f).toInt(), 36),
                    xpReward = maxOf((curveXp * 3.5f).toInt(), 850),
                    goldMin = maxOf((curveGoldMin * 3.2f).toInt(), 380),
                    goldMax = maxOf((curveGoldMax * 3.2f).toInt(), 620)
                )
                MonsterType.MAGMA_GOLEM -> MonsterScaledStats(
                    maxHp = maxOf((curveHp * 3.15f).toInt(), 2100),
                    attack = maxOf((curveAtk * 1.85f).toInt(), 90),
                    defense = maxOf((curveDef * 1.90f).toInt(), 36),
                    xpReward = maxOf((curveXp * 3.4f).toInt(), 920),
                    goldMin = maxOf((curveGoldMin * 3.1f).toInt(), 380),
                    goldMax = maxOf((curveGoldMax * 3.1f).toInt(), 620)
                )
                MonsterType.ICE_GOLEM_BOSS -> MonsterScaledStats(
                    maxHp = maxOf((curveHp * 2.85f).toInt(), 1650),
                    attack = maxOf((curveAtk * 1.72f).toInt(), 76),
                    defense = maxOf((curveDef * 1.82f).toInt(), 32),
                    xpReward = maxOf((curveXp * 2.9f).toInt(), 680),
                    goldMin = maxOf((curveGoldMin * 2.6f).toInt(), 280),
                    goldMax = maxOf((curveGoldMax * 2.6f).toInt(), 430)
                )
                MonsterType.STONE_PLANT_GOLEM -> MonsterScaledStats(
                    maxHp = maxOf((curveHp * 2.65f).toInt(), 1380),
                    attack = maxOf((curveAtk * 1.66f).toInt(), 66),
                    defense = maxOf((curveDef * 1.78f).toInt(), 28),
                    xpReward = maxOf((curveXp * 2.7f).toInt(), 560),
                    goldMin = maxOf((curveGoldMin * 2.4f).toInt(), 220),
                    goldMax = maxOf((curveGoldMax * 2.4f).toInt(), 350)
                )
                MonsterType.RUNE_GOLEM -> MonsterScaledStats(
                    maxHp = maxOf((curveHp * 2.45f).toInt(), 1120),
                    attack = maxOf((curveAtk * 1.58f).toInt(), 58),
                    defense = maxOf((curveDef * 1.72f).toInt(), 24),
                    xpReward = maxOf((curveXp * 2.5f).toInt(), 460),
                    goldMin = maxOf((curveGoldMin * 2.2f).toInt(), 180),
                    goldMax = maxOf((curveGoldMax * 2.2f).toInt(), 290)
                )
                else -> MonsterScaledStats(
                    maxHp = maxOf((curveHp * 2.75f).toInt(), 980),
                    attack = maxOf((curveAtk * 1.65f).toInt(), 56),
                    defense = maxOf((curveDef * 1.75f).toInt(), 20),
                    xpReward = maxOf((curveXp * 2.6f).toInt(), 320),
                    goldMin = maxOf((curveGoldMin * 2.4f).toInt(), 140),
                    goldMax = maxOf((curveGoldMax * 2.4f).toInt(), 230)
                )
            }
        }

        val hpMult: Float
        val atkMult: Float
        val defMult: Float
        val rewardMult: Float
        when (type) {
            MonsterType.SHROOM -> { hpMult = 0.90f; atkMult = 0.90f; defMult = 0.85f; rewardMult = 0.95f }
            MonsterType.WOLF -> { hpMult = 1.05f; atkMult = 1.00f; defMult = 0.95f; rewardMult = 1.05f }
            MonsterType.IMP -> { hpMult = 1.05f; atkMult = 1.05f; defMult = 1.00f; rewardMult = 1.08f }
            MonsterType.ICE_MONSTER -> { hpMult = 1.12f; atkMult = 1.10f; defMult = 1.08f; rewardMult = 1.15f }
            MonsterType.LIZARD -> { hpMult = 1.15f; atkMult = 1.10f; defMult = 1.05f; rewardMult = 1.15f }
            MonsterType.EMBER_KNIGHT -> { hpMult = 1.25f; atkMult = 1.18f; defMult = 1.15f; rewardMult = 1.25f }
            MonsterType.VULKAROS -> { hpMult = 1.32f; atkMult = 1.24f; defMult = 1.22f; rewardMult = 1.30f }
            MonsterType.STONE_GOLEM -> { hpMult = 1.26f; atkMult = 1.16f; defMult = 1.28f; rewardMult = 1.24f }
            MonsterType.MAGMA_HOUND -> { hpMult = 1.20f; atkMult = 1.15f; defMult = 1.10f; rewardMult = 1.20f }
            else -> { hpMult = 1.0f; atkMult = 1.0f; defMult = 1.0f; rewardMult = 1.0f }
        }
        return MonsterScaledStats(
            maxHp = (curveHp * hpMult).toInt().coerceAtLeast(60),
            attack = (curveAtk * atkMult).toInt().coerceAtLeast(8),
            defense = (curveDef * defMult).toInt().coerceAtLeast(2),
            xpReward = (curveXp * rewardMult).toInt().coerceAtLeast(30),
            goldMin = (curveGoldMin * rewardMult).toInt().coerceAtLeast(12),
            goldMax = (curveGoldMax * rewardMult).toInt().coerceAtLeast(24)
        )
    }

    /** 1 = green (monster <= hero), 2 = yellow (monster +1..+9), 3 = dark red (monster >= +10). */
    fun getLevelDiffColorKind(monsterLevel: Int, heroLevel: Int): Int {
        val diff = monsterLevel - heroLevel
        return when {
            diff >= 10 -> 3
            diff > 0 -> 2
            else -> 1
        }
    }
}
