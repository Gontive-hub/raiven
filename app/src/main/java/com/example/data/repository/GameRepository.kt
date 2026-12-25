package com.example.data.repository

import com.example.data.local.GameDao
import com.example.data.local.HeroSave
import com.example.data.local.InventoryItem
import com.example.data.local.QuestProgressEntity
import com.example.game.EquipSlot
import com.example.game.GameCatalog
import com.example.game.HeroClass
import com.example.game.ItemTemplate
import kotlinx.coroutines.flow.Flow

class GameRepository(private val dao: GameDao) {
    val allHeroes: Flow<List<HeroSave>> = dao.observeHeroes()

    fun observeHero(heroId: Long): Flow<HeroSave?> = dao.observeHero(heroId)
    fun observeInventory(heroId: Long): Flow<List<InventoryItem>> = dao.observeInventory(heroId)
    fun observeQuests(heroId: Long): Flow<List<QuestProgressEntity>> = dao.observeQuests(heroId)

    suspend fun getHeroById(heroId: Long): HeroSave? = dao.getHeroById(heroId)
    suspend fun getInventoryOnce(heroId: Long): List<InventoryItem> = dao.getInventoryOnce(heroId)
    suspend fun getQuestsOnce(heroId: Long): List<QuestProgressEntity> = dao.getAllQuestProgressOnce(heroId)

    suspend fun createHero(name: String, heroClass: HeroClass): HeroSave {
        val cleanName = name.trim().ifEmpty { "بطل ${heroClass.nameAr}" }.take(18)
        val save = HeroSave(
            name = cleanName,
            heroClassId = heroClass.id,
            level = 1,
            xp = 0,
            gold = 220,
            currentHp = heroClass.baseHp,
            currentMp = heroClass.baseMp,
            maxHp = heroClass.baseHp,
            maxMp = heroClass.baseMp,
            baseAtk = heroClass.baseAtk,
            baseDef = heroClass.baseDef,
            currentZoneId = "ROMINA",
            posX = 0f,
            posZ = 2f,
            skillPoints = 1,
            potionHpCount = 8,
            potionMpCount = 6,
            updatedAt = System.currentTimeMillis()
        )
        val heroId = dao.insertHero(save)

        // Starter weapon & armor
        GameCatalog.itemById("wpn_starter")?.let { template ->
            dao.insertItem(
                InventoryItem(
                    heroId = heroId,
                    templateId = template.id,
                    nameAr = GameCatalog.getWeaponDisplayName(heroClass, template),
                    slotId = template.slot.id,
                    rarityId = template.rarity.id,
                    atkBonus = template.atkBonus,
                    defBonus = template.defBonus,
                    hpBonus = template.hpBonus,
                    value = template.price / 2,
                    isEquipped = true
                )
            )
        }
        GameCatalog.itemById("arm_starter")?.let { template ->
            dao.insertItem(
                InventoryItem(
                    heroId = heroId,
                    templateId = template.id,
                    nameAr = template.nameAr,
                    slotId = template.slot.id,
                    rarityId = template.rarity.id,
                    atkBonus = template.atkBonus,
                    defBonus = template.defBonus,
                    hpBonus = template.hpBonus,
                    value = template.price / 2,
                    isEquipped = true
                )
            )
        }
        // Starter bag items ready to equip via tap or drag-and-drop onto the virtual body
        listOf("hlm_guardian_crest", "rng_azure_band").forEach { starterId ->
            GameCatalog.itemById(starterId)?.let { template ->
                dao.insertItem(
                    InventoryItem(
                        heroId = heroId,
                        templateId = template.id,
                        nameAr = template.nameAr,
                        slotId = template.slot.id,
                        rarityId = template.rarity.id,
                        atkBonus = template.atkBonus,
                        defBonus = template.defBonus,
                        hpBonus = template.hpBonus,
                        value = (template.price * 0.55f).toInt(),
                        isEquipped = false
                    )
                )
            }
        }

        // Seed quests (first quest auto-accepted so players have immediate direction!)
        GameCatalog.quests.forEachIndexed { idx, quest ->
            dao.insertQuestProgress(
                QuestProgressEntity(
                    heroId = heroId,
                    questId = quest.id,
                    currentCount = 0,
                    isAccepted = idx == 0,
                    isClaimed = false
                )
            )
        }

        return save.copy(id = heroId)
    }

    suspend fun saveHero(hero: HeroSave) {
        dao.updateHero(hero.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteHero(heroId: Long) {
        dao.deleteInventoryForHero(heroId)
        dao.deleteQuestsForHero(heroId)
        dao.deleteHero(heroId)
    }

    suspend fun addItemFromTemplate(heroId: Long, heroClass: HeroClass, template: ItemTemplate): InventoryItem {
        val displayName = if (template.slot == EquipSlot.WEAPON) {
            GameCatalog.getWeaponDisplayName(heroClass, template)
        } else {
            template.nameAr
        }
        val item = InventoryItem(
            heroId = heroId,
            templateId = template.id,
            nameAr = displayName,
            slotId = template.slot.id,
            rarityId = template.rarity.id,
            atkBonus = template.atkBonus,
            defBonus = template.defBonus,
            hpBonus = template.hpBonus,
            value = (template.price * 0.55f).toInt().coerceAtLeast(15),
            enhanceLevel = 0,
            isEquipped = false
        )
        val id = dao.insertItem(item)
        return item.copy(id = id)
    }

    suspend fun equipItem(heroId: Long, itemToEquip: InventoryItem) {
        val items = dao.getInventoryOnce(heroId)
        items.filter { it.slotId == itemToEquip.slotId && it.isEquipped }.forEach { old ->
            dao.updateItem(old.copy(isEquipped = false))
        }
        dao.updateItem(itemToEquip.copy(isEquipped = true))
    }

    suspend fun unequipItem(item: InventoryItem) {
        dao.updateItem(item.copy(isEquipped = false))
    }

    suspend fun updateItem(item: InventoryItem) {
        dao.updateItem(item)
    }

    suspend fun sellItem(item: InventoryItem) {
        dao.deleteItemById(item.id)
    }

    suspend fun upsertQuestProgress(progress: QuestProgressEntity) {
        if (progress.id == 0L) {
            val existing = dao.getQuestProgress(progress.heroId, progress.questId)
            if (existing != null) {
                dao.updateQuestProgress(progress.copy(id = existing.id))
            } else {
                dao.insertQuestProgress(progress)
            }
        } else {
            dao.updateQuestProgress(progress)
        }
    }
}
