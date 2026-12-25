package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "hero_saves")
data class HeroSave(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val heroClassId: String,
    val level: Int = 1,
    val xp: Int = 0,
    val gold: Int = 180,
    val currentHp: Int = 220,
    val currentMp: Int = 90,
    val maxHp: Int = 220,
    val maxMp: Int = 90,
    val baseAtk: Int = 26,
    val baseDef: Int = 12,
    val currentZoneId: String = "ROMINA",
    val posX: Float = 0f,
    val posZ: Float = 2f,
    val skillPoints: Int = 1,
    val skill1Level: Int = 1,
    val skill2Level: Int = 1,
    val skill3Level: Int = 1,
    val potionHpCount: Int = 8,
    val potionMpCount: Int = 6,
    val weaponEnhancePlus: Int = 0,
    val monstersSlain: Int = 0,
    val questsCompleted: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "inventory_items")
data class InventoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val heroId: Long,
    val templateId: String,
    val nameAr: String,
    val slotId: String,
    val rarityId: String,
    val atkBonus: Int,
    val defBonus: Int,
    val hpBonus: Int,
    val value: Int,
    val enhanceLevel: Int = 0,
    val isEquipped: Boolean = false
)

@Entity(tableName = "quest_progress")
data class QuestProgressEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val heroId: Long,
    val questId: String,
    val currentCount: Int = 0,
    val isAccepted: Boolean = false,
    val isClaimed: Boolean = false
)
