package com.example.game

import androidx.compose.ui.graphics.Color

enum class FarmPlotStage {
    EMPTY,
    TILLED,
    GROWING,
    READY
}

data class FarmCropDef(
    val id: String,
    val seedId: String,
    val nameAr: String,
    val seedNameAr: String,
    val requiredFarmingLevel: Int,
    val seedCost: Int,
    val cropSellValue: Int,
    val growDurationSec: Long,
    val harvestXp: Int,
    val rarity: ItemRarity,
    val tintR: Float,
    val tintG: Float,
    val tintB: Float,
    val uiColor: Color
)

data class FarmPlotSlot(
    val index: Int,
    val x: Float,
    val z: Float,
    val stage: FarmPlotStage = FarmPlotStage.EMPTY,
    val cropId: String? = null,
    val plantedAtMs: Long = 0L
) {
    fun remainingSec(nowMs: Long): Long {
        if (stage != FarmPlotStage.GROWING || cropId == null) return 0L
        val def = FarmCatalog.cropById(cropId) ?: return 0L
        val elapsedMs = (nowMs - plantedAtMs).coerceAtLeast(0L)
        val totalMs = def.growDurationSec * 1000L
        return ((totalMs - elapsedMs) + 999L) / 1000L
    }

    fun growthProgress(nowMs: Long): Float {
        val def = cropId?.let { FarmCatalog.cropById(it) } ?: return 0f
        if (stage == FarmPlotStage.READY) return 1f
        if (stage != FarmPlotStage.GROWING) return 0f
        val elapsed = (nowMs - plantedAtMs).coerceAtLeast(0L).toFloat()
        return (elapsed / (def.growDurationSec * 1000f)).coerceIn(0f, 1f)
    }
}

object FarmCatalog {
    const val PLOT_COLS = 4
    const val PLOT_ROWS = 4
    const val PLOT_COUNT = PLOT_COLS * PLOT_ROWS
    const val PLOT_SPACING = 2.25f
    const val PLOT_HALF_SIZE = 0.96f
    const val TILL_XP = 10
    const val PLANT_XP = 15

    // Centered neat 4x4 farm grid slightly north of the player spawn (z = 11)
    private const val GRID_CENTER_X = 0f
    private const val GRID_CENTER_Z = 0f

    val plotCoords: List<Pair<Float, Float>> = buildList {
        val startX = GRID_CENTER_X - (PLOT_COLS - 1) * PLOT_SPACING * 0.5f
        val startZ = GRID_CENTER_Z - (PLOT_ROWS - 1) * PLOT_SPACING * 0.5f
        for (r in 0 until PLOT_ROWS) {
            for (c in 0 until PLOT_COLS) {
                add((startX + c * PLOT_SPACING) to (startZ + r * PLOT_SPACING))
            }
        }
    }

    val crops: List<FarmCropDef> = listOf(
        FarmCropDef(
            id = "crop_cabbage",
            seedId = "seed_cabbage",
            nameAr = "ملفوف طازج",
            seedNameAr = "بذور الملفوف",
            requiredFarmingLevel = 1,
            seedCost = 15,
            cropSellValue = 32,
            growDurationSec = 25L,
            harvestXp = 25,
            rarity = ItemRarity.COMMON,
            tintR = 0.96f, tintG = 1.06f, tintB = 0.90f,
            uiColor = Color(0xFF4ADE80)
        ),
        FarmCropDef(
            id = "crop_wheat",
            seedId = "seed_wheat",
            nameAr = "قمح ذهبي",
            seedNameAr = "بذور القمح الذهبي",
            requiredFarmingLevel = 2,
            seedCost = 25,
            cropSellValue = 52,
            growDurationSec = 32L,
            harvestXp = 38,
            rarity = ItemRarity.COMMON,
            tintR = 1.28f, tintG = 1.12f, tintB = 0.52f,
            uiColor = Color(0xFFFACC15)
        ),
        FarmCropDef(
            id = "crop_carrot",
            seedId = "seed_carrot",
            nameAr = "جزر حلو",
            seedNameAr = "بذور الجزر",
            requiredFarmingLevel = 3,
            seedCost = 40,
            cropSellValue = 82,
            growDurationSec = 40L,
            harvestXp = 52,
            rarity = ItemRarity.RARE,
            tintR = 1.32f, tintG = 0.78f, tintB = 0.34f,
            uiColor = Color(0xFFFB923C)
        ),
        FarmCropDef(
            id = "crop_potato",
            seedId = "seed_potato",
            nameAr = "بطاطا الحقول",
            seedNameAr = "بذور البطاطا",
            requiredFarmingLevel = 4,
            seedCost = 60,
            cropSellValue = 122,
            growDurationSec = 48L,
            harvestXp = 68,
            rarity = ItemRarity.RARE,
            tintR = 1.12f, tintG = 0.92f, tintB = 0.62f,
            uiColor = Color(0xFFD6A25E)
        ),
        FarmCropDef(
            id = "crop_pumpkin",
            seedId = "seed_pumpkin",
            nameAr = "يقطين ذهبي",
            seedNameAr = "بذور اليقطين",
            requiredFarmingLevel = 5,
            seedCost = 90,
            cropSellValue = 185,
            growDurationSec = 60L,
            harvestXp = 90,
            rarity = ItemRarity.EPIC,
            tintR = 1.35f, tintG = 0.66f, tintB = 0.22f,
            uiColor = Color(0xFFF97316)
        ),
        FarmCropDef(
            id = "crop_melon",
            seedId = "seed_melon",
            nameAr = "بطيخ ملكي",
            seedNameAr = "بذور البطيخ الملكي",
            requiredFarmingLevel = 6,
            seedCost = 130,
            cropSellValue = 265,
            growDurationSec = 75L,
            harvestXp = 120,
            rarity = ItemRarity.EPIC,
            tintR = 1.24f, tintG = 0.56f, tintB = 0.64f,
            uiColor = Color(0xFFF43F5E)
        )
    )

    fun cropById(id: String): FarmCropDef? = crops.firstOrNull { it.id == id }
    fun cropBySeedId(seedId: String): FarmCropDef? = crops.firstOrNull { it.seedId == seedId }
    fun isFarmSeedId(id: String): Boolean = crops.any { it.seedId == id }
    fun isFarmCropId(id: String): Boolean = crops.any { it.id == id }
    fun isFarmItemId(id: String): Boolean = isFarmSeedId(id) || isFarmCropId(id)
}
