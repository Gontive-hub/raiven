package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM hero_saves ORDER BY updatedAt DESC")
    fun observeHeroes(): Flow<List<HeroSave>>

    @Query("SELECT * FROM hero_saves WHERE id = :heroId LIMIT 1")
    fun observeHero(heroId: Long): Flow<HeroSave?>

    @Query("SELECT * FROM hero_saves WHERE id = :heroId LIMIT 1")
    suspend fun getHeroById(heroId: Long): HeroSave?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHero(hero: HeroSave): Long

    @Update
    suspend fun updateHero(hero: HeroSave)

    @Query("DELETE FROM hero_saves WHERE id = :heroId")
    suspend fun deleteHero(heroId: Long)

    // Inventory
    @Query("SELECT * FROM inventory_items WHERE heroId = :heroId ORDER BY isEquipped DESC, id DESC")
    fun observeInventory(heroId: Long): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE heroId = :heroId")
    suspend fun getInventoryOnce(heroId: Long): List<InventoryItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: InventoryItem): Long

    @Update
    suspend fun updateItem(item: InventoryItem)

    @Query("DELETE FROM inventory_items WHERE id = :itemId")
    suspend fun deleteItemById(itemId: Long)

    @Query("DELETE FROM inventory_items WHERE heroId = :heroId")
    suspend fun deleteInventoryForHero(heroId: Long)

    // Quests
    @Query("SELECT * FROM quest_progress WHERE heroId = :heroId ORDER BY id ASC")
    fun observeQuests(heroId: Long): Flow<List<QuestProgressEntity>>

    @Query("SELECT * FROM quest_progress WHERE heroId = :heroId AND questId = :questId LIMIT 1")
    suspend fun getQuestProgress(heroId: Long, questId: String): QuestProgressEntity?

    @Query("SELECT * FROM quest_progress WHERE heroId = :heroId")
    suspend fun getAllQuestProgressOnce(heroId: Long): List<QuestProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestProgress(progress: QuestProgressEntity): Long

    @Update
    suspend fun updateQuestProgress(progress: QuestProgressEntity)

    @Query("DELETE FROM quest_progress WHERE heroId = :heroId")
    suspend fun deleteQuestsForHero(heroId: Long)
}
