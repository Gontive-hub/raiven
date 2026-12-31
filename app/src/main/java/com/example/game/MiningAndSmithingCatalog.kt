package com.example.game

enum class CrystalColor(val id: String, val nameAr: String) {
    BLUE("blue", "الياقوت الأزرق"),
    RED("red", "الياقوت الأحمر"),
    GREEN("green", "الزمرد الأخضر"),
    PURPLE("purple", "الجمشت البنفسجي")
}

enum class ForgeMaterialKind(val labelAr: String) {
    INGOT("سبيكة معدن"),
    SCROLL("لفافة تطوير"),
    HAMMER("مطرقة حدادة")
}

data class CrystalDef(
    val id: String,
    val nameAr: String,
    val color: CrystalColor,
    val tier: PotionTier,
    val requiredMiningLevel: Int,
    val xpReward: Int,
    val rarity: ItemRarity,
    val sellValue: Int
)

data class ForgeMaterialDef(
    val id: String,
    val nameAr: String,
    val kind: ForgeMaterialKind,
    val tier: PotionTier,
    val rarity: ItemRarity,
    val sellValue: Int,
    val shopPrice: Int? = null
)

data class ForgeIngredient(
    val itemId: String,
    val count: Int
)

data class ForgeRecipe(
    val outputMaterialId: String,
    val craftSkill: CraftSkillId,
    val requiredLevel: Int,
    val xpReward: Int,
    val goldCost: Int,
    val ingredients: List<ForgeIngredient>
)

data class EnhanceRequirements(
    val goldCost: Int,
    val ingotId: String,
    val ingotCount: Int,
    val scrollId: String,
    val scrollCount: Int,
    val hammerId: String,
    val hammerCount: Int,
    val requiredStoneCraftLevel: Int,
    val xpReward: Int
)

object MiningAndSmithingCatalog {
    // 12 Mineable Crystals (4 colors x Low / Medium / High) matching ic_crys_*.png
    val crystals: List<CrystalDef> = listOf(
        // Blue (Sapphire)
        CrystalDef("crys_blue_low", "شظية ياقوت أزرق", CrystalColor.BLUE, PotionTier.LOW, 1, 20, ItemRarity.COMMON, 16),
        CrystalDef("crys_blue_med", "بلورة ياقوت أزرق", CrystalColor.BLUE, PotionTier.MEDIUM, 3, 40, ItemRarity.RARE, 38),
        CrystalDef("crys_blue_high", "عنقود ياقوت أزرق نقي", CrystalColor.BLUE, PotionTier.HIGH, 5, 70, ItemRarity.EPIC, 75),
        // Red (Ruby)
        CrystalDef("crys_red_low", "شظية ياقوت أحمر", CrystalColor.RED, PotionTier.LOW, 1, 20, ItemRarity.COMMON, 16),
        CrystalDef("crys_red_med", "بلورة ياقوت أحمر", CrystalColor.RED, PotionTier.MEDIUM, 3, 40, ItemRarity.RARE, 38),
        CrystalDef("crys_red_high", "بلورة لهب أحمر أسطورية", CrystalColor.RED, PotionTier.HIGH, 5, 70, ItemRarity.EPIC, 75),
        // Green (Emerald)
        CrystalDef("crys_green_low", "شظية زمرد خضراء", CrystalColor.GREEN, PotionTier.LOW, 1, 20, ItemRarity.COMMON, 16),
        CrystalDef("crys_green_med", "بلورة زمرد مصقولة", CrystalColor.GREEN, PotionTier.MEDIUM, 3, 40, ItemRarity.RARE, 38),
        CrystalDef("crys_green_high", "عنقود زمرد مشع", CrystalColor.GREEN, PotionTier.HIGH, 5, 70, ItemRarity.EPIC, 75),
        // Purple (Amethyst)
        CrystalDef("crys_purple_low", "شظية جمشت بنفسجية", CrystalColor.PURPLE, PotionTier.LOW, 1, 20, ItemRarity.COMMON, 16),
        CrystalDef("crys_purple_med", "بلورة جمشت سحرية", CrystalColor.PURPLE, PotionTier.MEDIUM, 3, 40, ItemRarity.RARE, 38),
        CrystalDef("crys_purple_high", "نجمة جمشت ملكية", CrystalColor.PURPLE, PotionTier.HIGH, 5, 70, ItemRarity.EPIC, 75)
    )

    // 9 Blacksmith Forging & Upgrade Materials matching ic_mat_*.png
    val materials: List<ForgeMaterialDef> = listOf(
        // Ingots (Low / Med / High)
        ForgeMaterialDef("mat_ingot_low", "سبيكة حديد", ForgeMaterialKind.INGOT, PotionTier.LOW, ItemRarity.COMMON, 22, shopPrice = 55),
        ForgeMaterialDef("mat_ingot_med", "سبيكة ميثريل فضية", ForgeMaterialKind.INGOT, PotionTier.MEDIUM, ItemRarity.RARE, 55),
        ForgeMaterialDef("mat_ingot_high", "سبيكة ذهب روني", ForgeMaterialKind.INGOT, PotionTier.HIGH, ItemRarity.EPIC, 110),
        // Upgrade Scrolls (Low / Med / High)
        ForgeMaterialDef("mat_scroll_low", "لفافة تطوير رونية", ForgeMaterialKind.SCROLL, PotionTier.LOW, ItemRarity.COMMON, 25, shopPrice = 65),
        ForgeMaterialDef("mat_scroll_med", "لفافة تطوير سحرية", ForgeMaterialKind.SCROLL, PotionTier.MEDIUM, ItemRarity.RARE, 62),
        ForgeMaterialDef("mat_scroll_high", "لفافة تطوير ملكية", ForgeMaterialKind.SCROLL, PotionTier.HIGH, ItemRarity.EPIC, 125),
        // Blacksmith Hammers (Low / Med / High)
        ForgeMaterialDef("mat_hammer_low", "مطرقة حداد متينة", ForgeMaterialKind.HAMMER, PotionTier.LOW, ItemRarity.COMMON, 30, shopPrice = 80),
        ForgeMaterialDef("mat_hammer_med", "مطرقة رونية زرقاء", ForgeMaterialKind.HAMMER, PotionTier.MEDIUM, ItemRarity.RARE, 70),
        ForgeMaterialDef("mat_hammer_high", "مطرقة الجحيم الأسطورية", ForgeMaterialKind.HAMMER, PotionTier.HIGH, ItemRarity.EPIC, 145)
    )

    // Recipes to craft materials using mined Crystals (and lower ingots for hammers)
    val recipes: List<ForgeRecipe> = listOf(
        // Ingots (Smithing)
        ForgeRecipe("mat_ingot_low", CraftSkillId.SMITHING, 1, 22, 15, listOf(ForgeIngredient("crys_blue_low", 2))),
        ForgeRecipe("mat_ingot_med", CraftSkillId.SMITHING, 3, 42, 40, listOf(ForgeIngredient("crys_blue_med", 2), ForgeIngredient("mat_ingot_low", 1))),
        ForgeRecipe("mat_ingot_high", CraftSkillId.SMITHING, 5, 72, 85, listOf(ForgeIngredient("crys_blue_high", 2), ForgeIngredient("mat_ingot_med", 1))),
        // Upgrade Scrolls (Stone Craft)
        ForgeRecipe("mat_scroll_low", CraftSkillId.STONE_CRAFT, 1, 24, 18, listOf(ForgeIngredient("crys_purple_low", 2))),
        ForgeRecipe("mat_scroll_med", CraftSkillId.STONE_CRAFT, 3, 45, 45, listOf(ForgeIngredient("crys_purple_med", 2), ForgeIngredient("crys_green_med", 1))),
        ForgeRecipe("mat_scroll_high", CraftSkillId.STONE_CRAFT, 5, 78, 95, listOf(ForgeIngredient("crys_purple_high", 2), ForgeIngredient("crys_red_high", 1))),
        // Hammers (Smithing)
        ForgeRecipe("mat_hammer_low", CraftSkillId.SMITHING, 1, 25, 22, listOf(ForgeIngredient("crys_red_low", 2), ForgeIngredient("mat_ingot_low", 1))),
        ForgeRecipe("mat_hammer_med", CraftSkillId.SMITHING, 3, 48, 55, listOf(ForgeIngredient("crys_red_med", 2), ForgeIngredient("mat_ingot_med", 1))),
        ForgeRecipe("mat_hammer_high", CraftSkillId.SMITHING, 5, 82, 115, listOf(ForgeIngredient("crys_red_high", 2), ForgeIngredient("mat_ingot_high", 1)))
    )

    // 2 dedicated mineable crystal veins per zone
    fun crystalsForZone(zone: ZoneId): Pair<CrystalDef, CrystalDef> = when (zone) {
        ZoneId.ROMINA -> crystalById("crys_blue_low")!! to crystalById("crys_green_low")!!
        ZoneId.EMERALD_FOREST -> crystalById("crys_green_low")!! to crystalById("crys_purple_low")!!
        ZoneId.EMBER_CANYON -> crystalById("crys_red_med")!! to crystalById("crys_purple_med")!!
        ZoneId.SNOW_VILLAGE -> crystalById("crys_blue_med")!! to crystalById("crys_green_med")!!
        ZoneId.WINTER_VILLAGE -> crystalById("crys_blue_med")!! to crystalById("crys_red_low")!!
        ZoneId.VOLCANO_ISLAND -> crystalById("crys_red_high")!! to crystalById("crys_purple_high")!!
        ZoneId.EMERALD_CASTLE -> crystalById("crys_green_high")!! to crystalById("crys_blue_high")!!
        ZoneId.ROMINA_DUNGEON -> crystalById("crys_purple_high")!! to crystalById("crys_red_high")!!
    }

    // Requirements to enhance ANY Weapon, Armor, Helm, or Ring by +1
    fun enhanceRequirements(currentPlus: Int): EnhanceRequirements = when {
        currentPlus < 3 -> EnhanceRequirements(
            goldCost = 70 + currentPlus * 35,
            ingotId = "mat_ingot_low", ingotCount = 1,
            scrollId = "mat_scroll_low", scrollCount = 1,
            hammerId = "mat_hammer_low", hammerCount = 1,
            requiredStoneCraftLevel = 1,
            xpReward = 26
        )
        currentPlus < 7 -> EnhanceRequirements(
            goldCost = 160 + (currentPlus - 3) * 55,
            ingotId = "mat_ingot_med", ingotCount = 1,
            scrollId = "mat_scroll_med", scrollCount = 1,
            hammerId = "mat_hammer_med", hammerCount = 1,
            requiredStoneCraftLevel = 3,
            xpReward = 48
        )
        else -> EnhanceRequirements(
            goldCost = 340 + (currentPlus - 7) * 90,
            ingotId = "mat_ingot_high", ingotCount = 1,
            scrollId = "mat_scroll_high", scrollCount = 1,
            hammerId = "mat_hammer_high", hammerCount = 1,
            requiredStoneCraftLevel = 5,
            xpReward = 80
        )
    }

    fun crystalById(id: String): CrystalDef? = crystals.firstOrNull { it.id == id }
    fun materialById(id: String): ForgeMaterialDef? = materials.firstOrNull { it.id == id }
    fun anyItemName(id: String): String = crystalById(id)?.nameAr ?: materialById(id)?.nameAr ?: AlchemyCatalog.herbById(id)?.nameAr ?: id
    fun anyItemSellValue(id: String): Int = crystalById(id)?.sellValue ?: materialById(id)?.sellValue ?: AlchemyCatalog.dropById(id)?.sellValue ?: 15
    fun anyItemRarity(id: String): ItemRarity = crystalById(id)?.rarity ?: materialById(id)?.rarity ?: AlchemyCatalog.dropById(id)?.rarity ?: ItemRarity.COMMON
    fun isCrystalId(id: String): Boolean = crystalById(id) != null
    fun isForgeMaterialId(id: String): Boolean = materialById(id) != null
}
