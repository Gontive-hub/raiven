package com.example.game

const val HERB_SLOT_ID = "HERB"
const val MATERIAL_SLOT_ID = "MATERIAL"

enum class PotionEffect(val labelAr: String) {
    HP("صحة"),
    MP("طاقة"),
    STRENGTH("قوة الهجوم"),
    AGILITY("الرشاقة والسرعة"),
    SKILL("قوة المهارات"),
    ANTIDOTE("معالجة السموم")
}

data class HerbDef(
    val id: String,
    val nameAr: String,
    val rarity: ItemRarity,
    val sellValue: Int
)

data class MonsterDropDef(
    val id: String,
    val nameAr: String,
    val tier: PotionTier,
    val rarity: ItemRarity,
    val sellValue: Int,
    val sourceMonsters: Set<MonsterType>,
    val managedByKillCounter: Boolean = false
)

data class AlchemyRecipe(
    val outputPotionId: String,
    val herb1Id: String,
    val herb1Count: Int,
    val dropId: String,
    val dropCount: Int,
    val herb2Id: String,
    val herb2Count: Int,
    val goldCost: Int,
    val requiredAlchemyLevel: Int,
    val xpReward: Int
)

data class ActiveBuff(
    val effect: PotionEffect,
    val nameAr: String,
    val bonusPct: Int,
    val remainingSec: Float,
    val totalSec: Float
)

object AlchemyCatalog {
    // 10 Fantasy Herbs matching ic_herb_*.png drawables
    val herbs: List<HerbDef> = listOf(
        HerbDef("herb_red_leaf", "أوراق اللهب الحمراء", ItemRarity.COMMON, 12),
        HerbDef("herb_golden_wheat", "سنابل الذهب", ItemRarity.COMMON, 12),
        HerbDef("herb_emerald_fern", "سرخس الزمرد", ItemRarity.RARE, 18),
        HerbDef("herb_glow_mushroom", "فطر التوهج", ItemRarity.RARE, 20),
        HerbDef("herb_fire_lotus", "لوتس النار", ItemRarity.RARE, 24),
        HerbDef("herb_ember_root", "جذور الجمر", ItemRarity.RARE, 24),
        HerbDef("herb_frost_mint", "نعناع الصقيع", ItemRarity.EPIC, 30),
        HerbDef("herb_crystal_flower", "زهرة البلور", ItemRarity.EPIC, 34),
        HerbDef("herb_purple_orchid", "أوركيد الظلال", ItemRarity.EPIC, 32),
        HerbDef("herb_shadow_berries", "توت العتمة", ItemRarity.EPIC, 34)
    )

    // Strictly 2 dedicated herbs per zone (every herb is collectible across the world!)
    fun herbsForZone(zone: ZoneId): Pair<HerbDef, HerbDef> = when (zone) {
        ZoneId.ROMINA -> herbById("herb_golden_wheat")!! to herbById("herb_red_leaf")!!
        ZoneId.EMERALD_FOREST -> herbById("herb_emerald_fern")!! to herbById("herb_glow_mushroom")!!
        ZoneId.EMBER_CANYON -> herbById("herb_fire_lotus")!! to herbById("herb_ember_root")!!
        ZoneId.SNOW_VILLAGE -> herbById("herb_frost_mint")!! to herbById("herb_crystal_flower")!!
        ZoneId.WINTER_VILLAGE -> herbById("herb_frost_mint")!! to herbById("herb_shadow_berries")!!
        ZoneId.VOLCANO_ISLAND -> herbById("herb_ember_root")!! to herbById("herb_fire_lotus")!!
        ZoneId.EMERALD_CASTLE -> herbById("herb_purple_orchid")!! to herbById("herb_emerald_fern")!!
        ZoneId.ROMINA_DUNGEON -> herbById("herb_glow_mushroom")!! to herbById("herb_shadow_berries")!!
        ZoneId.ICE_CAVE -> herbById("herb_frost_mint")!! to herbById("herb_crystal_flower")!!
        ZoneId.EMERALD_CAVE -> herbById("herb_emerald_fern")!! to herbById("herb_glow_mushroom")!!
        ZoneId.FARM -> herbById("herb_golden_wheat")!! to herbById("herb_emerald_fern")!!
    }

    // Tiered Monster Drops (matching ic_drop_*.png 2D icons + legacy alchemy ingredients)
    val monsterDrops: List<MonsterDropDef> = listOf(
        // Wolf Fangs (Plains Wolf — Common: 1-2 kills, Medium: 5 kills, Rare: 10 kills)
        MonsterDropDef(
            id = "drop_wolf_fang",
            nameAr = "ناب الذئب",
            tier = PotionTier.LOW,
            rarity = ItemRarity.COMMON,
            sellValue = 18,
            sourceMonsters = setOf(MonsterType.WOLF),
            managedByKillCounter = true
        ),
        MonsterDropDef(
            id = "drop_wolf_fang_med",
            nameAr = "ناب الذئب المصقول",
            tier = PotionTier.MEDIUM,
            rarity = ItemRarity.RARE,
            sellValue = 40,
            sourceMonsters = setOf(MonsterType.WOLF),
            managedByKillCounter = true
        ),
        MonsterDropDef(
            id = "drop_wolf_fang_rare",
            nameAr = "ناب الذئب الأثري",
            tier = PotionTier.HIGH,
            rarity = ItemRarity.EPIC,
            sellValue = 85,
            sourceMonsters = setOf(MonsterType.WOLF),
            managedByKillCounter = true
        ),
        // Wolf Pelts (Plains Wolf — Common: 1-2 kills, Medium: 5 kills, Rare: 10 kills)
        MonsterDropDef(
            id = "drop_wolf_pelt_low",
            nameAr = "جلد الذئب",
            tier = PotionTier.LOW,
            rarity = ItemRarity.COMMON,
            sellValue = 20,
            sourceMonsters = setOf(MonsterType.WOLF),
            managedByKillCounter = true
        ),
        MonsterDropDef(
            id = "drop_wolf_pelt_med",
            nameAr = "فرو الذئب الرمادي",
            tier = PotionTier.MEDIUM,
            rarity = ItemRarity.RARE,
            sellValue = 44,
            sourceMonsters = setOf(MonsterType.WOLF),
            managedByKillCounter = true
        ),
        MonsterDropDef(
            id = "drop_wolf_pelt_rare",
            nameAr = "فرو الذئب الذهبي",
            tier = PotionTier.HIGH,
            rarity = ItemRarity.EPIC,
            sellValue = 90,
            sourceMonsters = setOf(MonsterType.WOLF),
            managedByKillCounter = true
        ),
        // Mushroom Dust (Mushroom Monster — Common: 1-2 kills, Medium: 5 kills, Rare: 10 kills)
        MonsterDropDef(
            id = "drop_shroom_dust_low",
            nameAr = "غبار الفطر",
            tier = PotionTier.LOW,
            rarity = ItemRarity.COMMON,
            sellValue = 16,
            sourceMonsters = setOf(MonsterType.SHROOM),
            managedByKillCounter = true
        ),
        MonsterDropDef(
            id = "drop_shroom_dust_med",
            nameAr = "غبار الفطر المضيء",
            tier = PotionTier.MEDIUM,
            rarity = ItemRarity.RARE,
            sellValue = 38,
            sourceMonsters = setOf(MonsterType.SHROOM),
            managedByKillCounter = true
        ),
        MonsterDropDef(
            id = "drop_shroom_dust_rare",
            nameAr = "غبار الفطر الأرجواني",
            tier = PotionTier.HIGH,
            rarity = ItemRarity.EPIC,
            sellValue = 82,
            sourceMonsters = setOf(MonsterType.SHROOM),
            managedByKillCounter = true
        ),
        // Nitrates (ALL monsters — tier depends on monster strength)
        MonsterDropDef(
            id = "drop_nitrate_low",
            nameAr = "نترات خام",
            tier = PotionTier.LOW,
            rarity = ItemRarity.COMMON,
            sellValue = 22,
            sourceMonsters = MonsterType.entries.filter { it.tier == MonsterTier.WEAK }.toSet(),
            managedByKillCounter = true
        ),
        MonsterDropDef(
            id = "drop_nitrate_med",
            nameAr = "بلور النترات",
            tier = PotionTier.MEDIUM,
            rarity = ItemRarity.RARE,
            sellValue = 50,
            sourceMonsters = MonsterType.entries.filter { it.tier == MonsterTier.MEDIUM }.toSet(),
            managedByKillCounter = true
        ),
        MonsterDropDef(
            id = "drop_nitrate_rare",
            nameAr = "نترات الشمس النادرة",
            tier = PotionTier.HIGH,
            rarity = ItemRarity.EPIC,
            sellValue = 110,
            sourceMonsters = MonsterType.entries.filter { it.tier == MonsterTier.STRONG || it.tier == MonsterTier.BOSS }.toSet(),
            managedByKillCounter = true
        ),
        // Exclusive single-monster drops (each drops ONLY from its assigned monster!)
        MonsterDropDef(
            id = "drop_grey_horn",
            nameAr = "القرن الرمادي",
            tier = PotionTier.MEDIUM,
            rarity = ItemRarity.RARE,
            sellValue = 48,
            sourceMonsters = setOf(MonsterType.EMBER_KNIGHT),
            managedByKillCounter = true
        ),
        MonsterDropDef(
            id = "drop_magma_fang",
            nameAr = "الناب الناري",
            tier = PotionTier.MEDIUM,
            rarity = ItemRarity.RARE,
            sellValue = 52,
            sourceMonsters = setOf(MonsterType.MAGMA_HOUND),
            managedByKillCounter = true
        ),
        MonsterDropDef(
            id = "drop_fire_claw",
            nameAr = "المخلب الناري",
            tier = PotionTier.HIGH,
            rarity = ItemRarity.EPIC,
            sellValue = 78,
            sourceMonsters = setOf(MonsterType.VULKAROS),
            managedByKillCounter = true
        ),
        MonsterDropDef(
            id = "drop_frozen_claw",
            nameAr = "المخلب المتجمد",
            tier = PotionTier.MEDIUM,
            rarity = ItemRarity.RARE,
            sellValue = 56,
            sourceMonsters = setOf(MonsterType.ICE_MONSTER),
            managedByKillCounter = true
        ),
        MonsterDropDef(
            id = "drop_bat_wings",
            nameAr = "أجنحة الخفاش",
            tier = PotionTier.MEDIUM,
            rarity = ItemRarity.RARE,
            sellValue = 42,
            sourceMonsters = setOf(MonsterType.IMP),
            managedByKillCounter = true
        ),
        MonsterDropDef(
            id = "drop_ice_crystal",
            nameAr = "جليد الوحش",
            tier = PotionTier.HIGH,
            rarity = ItemRarity.EPIC,
            sellValue = 68,
            sourceMonsters = setOf(MonsterType.ICE_MONSTER, MonsterType.DRAGON_BOSS)
        )
    )

    // 12 Craftable Buff & Antidote Recipes (Strength, Agility, Skill, Antidote x Low/Med/High)
    // Low requires Alchemy Lv 1 (+20 XP), Medium Lv 3 (+40 XP), High Lv 5 (+70 XP)
    val recipes: List<AlchemyRecipe> = listOf(
        // Strength (Orange)
        AlchemyRecipe("potion_str_small", "herb_red_leaf", 2, "drop_wolf_fang", 1, "herb_golden_wheat", 1, 15, requiredAlchemyLevel = 1, xpReward = 20),
        AlchemyRecipe("potion_str_medium", "herb_fire_lotus", 2, "drop_magma_fang", 1, "herb_ember_root", 2, 40, requiredAlchemyLevel = 3, xpReward = 40),
        AlchemyRecipe("potion_str_large", "herb_fire_lotus", 3, "drop_ice_crystal", 1, "herb_ember_root", 2, 85, requiredAlchemyLevel = 5, xpReward = 70),
        // Agility (Yellow)
        AlchemyRecipe("potion_agi_small", "herb_golden_wheat", 2, "drop_wolf_fang", 1, "herb_emerald_fern", 1, 15, requiredAlchemyLevel = 1, xpReward = 20),
        AlchemyRecipe("potion_agi_medium", "herb_emerald_fern", 2, "drop_magma_fang", 1, "herb_crystal_flower", 1, 40, requiredAlchemyLevel = 3, xpReward = 40),
        AlchemyRecipe("potion_agi_large", "herb_crystal_flower", 2, "drop_ice_crystal", 1, "herb_frost_mint", 2, 85, requiredAlchemyLevel = 5, xpReward = 70),
        // Skill (Purple)
        AlchemyRecipe("potion_skl_small", "herb_glow_mushroom", 2, "drop_wolf_fang", 1, "herb_red_leaf", 1, 15, requiredAlchemyLevel = 1, xpReward = 20),
        AlchemyRecipe("potion_skl_medium", "herb_purple_orchid", 2, "drop_magma_fang", 1, "herb_glow_mushroom", 2, 40, requiredAlchemyLevel = 3, xpReward = 40),
        AlchemyRecipe("potion_skl_large", "herb_purple_orchid", 3, "drop_ice_crystal", 1, "herb_shadow_berries", 2, 85, requiredAlchemyLevel = 5, xpReward = 70),
        // Antidote (Green)
        AlchemyRecipe("potion_ant_small", "herb_emerald_fern", 2, "drop_wolf_fang", 1, "herb_red_leaf", 1, 12, requiredAlchemyLevel = 1, xpReward = 20),
        AlchemyRecipe("potion_ant_medium", "herb_frost_mint", 2, "drop_magma_fang", 1, "herb_emerald_fern", 2, 35, requiredAlchemyLevel = 3, xpReward = 40),
        AlchemyRecipe("potion_ant_large", "herb_frost_mint", 3, "drop_ice_crystal", 1, "herb_crystal_flower", 2, 75, requiredAlchemyLevel = 5, xpReward = 70)
    )

    fun herbById(id: String): HerbDef? = herbs.firstOrNull { it.id == id }
    fun dropById(id: String): MonsterDropDef? = monsterDrops.firstOrNull { it.id == id }
    fun dropsForMonster(type: MonsterType): List<MonsterDropDef> = monsterDrops.filter { type in it.sourceMonsters }
    fun recipeForPotion(potionId: String): AlchemyRecipe? = recipes.firstOrNull { it.outputPotionId == potionId }
}
