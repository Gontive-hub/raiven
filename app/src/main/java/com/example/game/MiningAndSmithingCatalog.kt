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
    HAMMER("مطرقة حدادة"),
    TOOL("أداة تعدين")
}

data class CrystalDef(
    val id: String,
    val nameAr: String,
    val color: CrystalColor,
    val tier: PotionTier,
    val requiredMiningLevel: Int,
    val xpReward: Int,
    val rarity: ItemRarity,
    val sellValue: Int,
    val isOre: Boolean = false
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
    const val PICKAXE_TOOL_ID = "tool_pickaxe"
    const val ORE_COPPER_ID = "ore_copper"
    const val ORE_IRON_ID = "ore_iron"
    const val ORE_SILVER_ID = "ore_silver"
    const val ORE_GOLD_ID = "ore_gold"

    // 12 Mineable Crystals (4 colors x Low / Medium / High) + 4 Metallic Ores (Copper, Iron, Silver, Gold)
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
        CrystalDef("crys_purple_high", "نجمة جمشت ملكية", CrystalColor.PURPLE, PotionTier.HIGH, 5, 70, ItemRarity.EPIC, 75),
        // Metallic Ores (Copper, Iron, Silver, Gold)
        CrystalDef(ORE_COPPER_ID, "معدن النحاس", CrystalColor.RED, PotionTier.LOW, 1, 18, ItemRarity.COMMON, 18, isOre = true),
        CrystalDef(ORE_IRON_ID, "معدن الحديد", CrystalColor.BLUE, PotionTier.LOW, 1, 24, ItemRarity.COMMON, 26, isOre = true),
        CrystalDef(ORE_SILVER_ID, "معدن الفضة", CrystalColor.BLUE, PotionTier.MEDIUM, 2, 42, ItemRarity.RARE, 48, isOre = true),
        CrystalDef(ORE_GOLD_ID, "معدن الذهب", CrystalColor.GREEN, PotionTier.HIGH, 4, 68, ItemRarity.EPIC, 88, isOre = true)
    )

    // 9 Blacksmith Forging & Upgrade Materials matching ic_mat_*.png + Mining Pickaxe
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
        ForgeMaterialDef("mat_hammer_high", "مطرقة الجحيم الأسطورية", ForgeMaterialKind.HAMMER, PotionTier.HIGH, ItemRarity.EPIC, 145),
        // Mining Pickaxe Tool (required & equippable to mine minerals/crystals in caves)
        ForgeMaterialDef(PICKAXE_TOOL_ID, "فأس التعدين", ForgeMaterialKind.TOOL, PotionTier.LOW, ItemRarity.RARE, 25, shopPrice = 50)
    )

    // Recipes to craft materials using mined Crystals & Ores
    val recipes: List<ForgeRecipe> = listOf(
        // Ingots smelted from mined metallic ores
        ForgeRecipe("mat_ingot_low", CraftSkillId.SMITHING, 1, 20, 12, listOf(ForgeIngredient(ORE_IRON_ID, 1), ForgeIngredient(ORE_COPPER_ID, 1))),
        ForgeRecipe("mat_ingot_med", CraftSkillId.SMITHING, 2, 38, 32, listOf(ForgeIngredient(ORE_SILVER_ID, 2), ForgeIngredient("mat_ingot_low", 1))),
        ForgeRecipe("mat_ingot_high", CraftSkillId.SMITHING, 4, 68, 70, listOf(ForgeIngredient(ORE_GOLD_ID, 2), ForgeIngredient("mat_ingot_med", 1))),
        // Ingots refined from crystals (alternative path)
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

    // Crystal & Ore veins ONLY spawn inside caves/dungeons (by floor depth)
    fun crystalsForCaveFloor(floor: Int): Pair<CrystalDef, CrystalDef> = when (floor) {
        1 -> crystalById(ORE_COPPER_ID)!! to crystalById("crys_blue_low")!!
        2 -> crystalById(ORE_IRON_ID)!! to crystalById("crys_green_low")!!
        3 -> crystalById("crys_red_low")!! to crystalById("crys_purple_low")!!
        4 -> crystalById(ORE_SILVER_ID)!! to crystalById("crys_blue_med")!!
        5 -> crystalById("crys_green_med")!! to crystalById("crys_purple_med")!!
        6 -> crystalById(ORE_GOLD_ID)!! to crystalById("crys_red_high")!!
        else -> crystalById(ORE_GOLD_ID)!! to crystalById("crys_purple_high")!!
    }

    fun crystalsForZone(zone: ZoneId): List<CrystalDef> = if (zone.isCave) {
        crystals
    } else {
        emptyList()
    }

    fun iceCaveVeinCrystals(): List<CrystalDef> = listOf(
        crystalById("crys_blue_low")!!,
        crystalById("crys_red_low")!!,
        crystalById(ORE_COPPER_ID)!!,
        crystalById("crys_blue_med")!!,
        crystalById("crys_green_low")!!,
        crystalById(ORE_IRON_ID)!!,
        crystalById("crys_purple_low")!!,
        crystalById("crys_purple_med")!!,
        crystalById(ORE_SILVER_ID)!!,
        crystalById("crys_blue_high")!!,
        crystalById("crys_red_med")!!,
        crystalById("crys_purple_high")!!,
        crystalById(ORE_GOLD_ID)!!,
        crystalById("crys_green_med")!!
    )

    fun emeraldCaveVeinCrystals(): List<CrystalDef> = listOf(
        // All 4 colors x 3 sizes (Low/Med/High) + Copper/Iron/Silver/Gold ores
        crystalById("crys_green_low")!!,
        crystalById("crys_blue_low")!!,
        crystalById(ORE_COPPER_ID)!!,
        crystalById("crys_red_low")!!,
        crystalById("crys_purple_low")!!,
        crystalById(ORE_IRON_ID)!!,
        crystalById("crys_green_med")!!,
        crystalById("crys_blue_med")!!,
        crystalById(ORE_SILVER_ID)!!,
        crystalById("crys_red_med")!!,
        crystalById("crys_purple_med")!!,
        crystalById(ORE_GOLD_ID)!!,
        crystalById("crys_green_high")!!,
        crystalById("crys_blue_high")!!,
        crystalById("crys_red_high")!!,
        crystalById("crys_purple_high")!!
    )

    fun hitsRequiredForMineral(crystalId: String): Int {
        val def = crystalById(crystalId) ?: return 2
        return when (def.tier) {
            PotionTier.LOW -> 2
            PotionTier.MEDIUM, PotionTier.HIGH -> 3
        }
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
    fun anyItemSellValue(id: String): Int =
        crystalById(id)?.sellValue
            ?: materialById(id)?.sellValue
            ?: AlchemyCatalog.dropById(id)?.sellValue
            ?: FarmCatalog.cropById(id)?.cropSellValue
            ?: FarmCatalog.cropBySeedId(id)?.let { (it.seedCost / 2).coerceAtLeast(1) }
            ?: 15

    fun anyItemRarity(id: String): ItemRarity =
        crystalById(id)?.rarity
            ?: materialById(id)?.rarity
            ?: AlchemyCatalog.dropById(id)?.rarity
            ?: FarmCatalog.cropById(id)?.rarity
            ?: FarmCatalog.cropBySeedId(id)?.rarity
            ?: ItemRarity.COMMON
    fun isCrystalId(id: String): Boolean = crystalById(id) != null
    fun isOreId(id: String): Boolean = crystalById(id)?.isOre == true
    fun isForgeMaterialId(id: String): Boolean = materialById(id) != null
}
