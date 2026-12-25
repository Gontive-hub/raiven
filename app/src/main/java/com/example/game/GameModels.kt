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
        recommendedLevel = 4,
        worldRadius = 58f
    ),
    EMBER_CANYON(
        id = "EMBER_CANYON",
        nameAr = "وادي النار",
        subtitleAr = "معقل التنين القرمزي",
        recommendedLevel = 8,
        worldRadius = 58f
    ),
    SNOW_VILLAGE(
        id = "SNOW_VILLAGE",
        nameAr = "القرية الثلجية",
        subtitleAr = "أرض العجائب المتجمدة",
        recommendedLevel = 1,
        worldRadius = 38f
    ),
    WINTER_VILLAGE(
        id = "WINTER_VILLAGE",
        nameAr = "الضفة المتجمدة",
        subtitleAr = "الجزء الثاني للقرية الثلجية",
        recommendedLevel = 1,
        worldRadius = 38f
    ),
    VOLCANO_ISLAND(
        id = "VOLCANO_ISLAND",
        nameAr = "جزيرة البركان",
        subtitleAr = "تفرع وادي النار",
        recommendedLevel = 9,
        worldRadius = 34f
    );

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
    val isBoss: Boolean = false
) {
    SLIME(
        id = "SLIME",
        nameAr = "هلام أخضر",
        maxHp = 75,
        attack = 8,
        defense = 2,
        xpReward = 35,
        goldMin = 12,
        goldMax = 24,
        moveSpeed = 3.0f,
        aggroRange = 8.5f,
        attackRange = 2.0f,
        scale = 0.95f
    ),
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
        scale = 1.05f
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
        scale = 1.1f
    ),
    IMP(
        id = "IMP",
        nameAr = "عفريت الغابة",
        maxHp = 240,
        attack = 24,
        defense = 9,
        xpReward = 115,
        goldMin = 48,
        goldMax = 80,
        moveSpeed = 4.9f,
        aggroRange = 12.0f,
        attackRange = 6.5f,
        scale = 1.05f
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
        isBoss = true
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
        scale = 1.2f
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
        scale = 1.32f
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
        scale = 1.45f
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

enum class NpcRole { QUEST_GUIDE, BLACKSMITH }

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
    NONE, INVENTORY, QUESTS, SKILLS, SHOP, MAP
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
    val hasQuestMarker: Boolean = false
)

data class MinimapDot(
    val normX: Float,
    val normZ: Float,
    val kind: Int // 0 = monster, 1 = boss, 2 = npc, 3 = portal, 4 = loot
)

data class HudSnapshot(
    val heroX: Float = 0f,
    val heroZ: Float = 0f,
    val heroYaw: Float = 0f,
    val cameraYaw: Float = 0f,
    val currentZone: ZoneId = ZoneId.ROMINA,
    val targetName: String? = null,
    val targetHpFraction: Float = 0f,
    val targetHpText: String = "",
    val targetIsBoss: Boolean = false,
    val skillCooldowns: FloatArray = floatArrayOf(0f, 0f, 0f),
    val skillMaxCooldowns: FloatArray = floatArrayOf(4f, 6f, 10f),
    val nearbyNpcRole: NpcRole? = null,
    val nearbyNpcName: String? = null,
    val nearbyPortal: PortalDef? = null,
    val floatingTexts: List<FloatingText> = emptyList(),
    val worldLabels: List<WorldLabel> = emptyList(),
    val minimapDots: List<MinimapDot> = emptyList(),
    val isAutoHunt: Boolean = false,
    val isMounted: Boolean = false,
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
            id = "q_slime",
            titleAr = "تطهير سهول رومينا",
            descAr = "اهزم 4 من وحوش الهلام الأخضر حول قرية رومينا",
            targetMonster = MonsterType.SLIME,
            requiredCount = 4,
            xpReward = 140,
            goldReward = 110,
            rewardItemId = "wpn_silver_blade",
            zoneHint = ZoneId.ROMINA
        ),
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
            titleAr = "أرواح غابة الزمرد",
            descAr = "تخلص من 5 من عفاريت الغابة في غابة الزمرد",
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
        ItemTemplate("arm_phoenix_aegis", "درع العنقاء الخالد", EquipSlot.ARMOR, ItemRarity.LEGENDARY, 12, 46, 260, 920)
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
    }

    fun getZonePortals(zone: ZoneId): List<PortalDef> = when (zone) {
        ZoneId.ROMINA -> listOf(
            PortalDef("p_to_forest", ZoneId.EMERALD_FOREST, "بوابة غابة الزمرد", 0f, -30f, 0f, 20f),
            PortalDef("p_to_canyon", ZoneId.EMBER_CANYON, "بوابة وادي النار", 30f, -14f, 0f, 24f),
            PortalDef("p_to_snow", ZoneId.SNOW_VILLAGE, "بوابة القرية الثلجية", -30f, -14f, 0f, 16f)
        )
        ZoneId.EMERALD_FOREST -> listOf(
            PortalDef("p_f_to_romina", ZoneId.ROMINA, "العودة إلى رومينا", 0f, 26f, 0f, -24f),
            PortalDef("p_f_to_canyon", ZoneId.EMBER_CANYON, "بوابة وادي النار", 0f, -30f, 0f, 24f)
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
    }

    fun getXpForNextLevel(level: Int): Int = 100 + (level - 1) * 85 + (level - 1) * (level - 1) * 20

    fun getEnhanceCost(currentPlus: Int): Int = 75 + currentPlus * 65 + currentPlus * currentPlus * 25
}
