package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.GameDatabase
import com.example.data.local.HeroSave
import com.example.data.local.InventoryItem
import com.example.data.local.QuestProgressEntity
import com.example.data.repository.GameRepository
import com.example.engine3d.GameAudio
import com.example.engine3d.GameWorldSimulation
import com.example.engine3d.SimulationCallbacks
import com.example.game.AlchemyCatalog
import com.example.game.AlchemyRecipe
import com.example.game.CraftSkillId
import com.example.game.CraftSkillProgress
import com.example.game.EquipSlot
import com.example.game.FarmCatalog
import com.example.game.FarmPlotSlot
import com.example.game.FarmPlotStage
import com.example.game.ForgeMaterialDef
import com.example.game.ForgeRecipe
import com.example.game.GameCatalog
import com.example.game.GamePanel
import com.example.game.HERB_SLOT_ID
import com.example.game.HeroClass
import com.example.game.HudSnapshot
import com.example.game.ItemRarity
import com.example.game.ItemTemplate
import com.example.game.MATERIAL_SLOT_ID
import com.example.game.MiningAndSmithingCatalog
import com.example.game.MonsterTier
import com.example.game.MonsterType
import com.example.game.NpcRole
import com.example.game.POTION_SLOT_ID
import com.example.game.PortalDef
import com.example.game.PotionCatalog
import com.example.game.PotionDef
import com.example.game.PotionEffect
import com.example.game.QUICK_SLOT_COUNT
import com.example.game.ZoneId
import com.example.ui.hasMiningPickaxe
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AppScreen { MAIN_MENU, CREATE_HERO, PLAYING }

data class ComputedStats(
    val totalMaxHp: Int = 220,
    val totalMaxMp: Int = 90,
    val totalAtk: Int = 26,
    val totalDef: Int = 12
)

class GameViewModel(application: Application) : AndroidViewModel(application), SimulationCallbacks {

    private val repository = GameRepository(GameDatabase.getInstance(application).gameDao())
    val audio = GameAudio()
    private val dropPrefs = application.getSharedPreferences("loot_drop_tracker", Context.MODE_PRIVATE)
    private val quickSlotPrefs = application.getSharedPreferences("quick_slots_prefs", Context.MODE_PRIVATE)
    private val craftSkillsPrefs = application.getSharedPreferences("craft_skills_prefs", Context.MODE_PRIVATE)
    private val farmPrefs = application.getSharedPreferences("farm_plots_prefs", Context.MODE_PRIVATE)
    private val dropLock = Any()
    private var trackedHeroId = -1L
    private var weakCommonKills = 0
    private var weakCommonTarget = 5
    private var mediumRareKills = 0
    private var mediumRareTarget = 30
    private var strongRareKills = 0
    private var strongLegendaryKills = 0
    private var bossLegendaryKills = 0
    private var bossLegendaryTarget = 7
    private var wolfTotalKills = 0
    private var wolfFangCommonKills = 0
    private var wolfFangCommonTarget = 1
    private var wolfPeltCommonKills = 0
    private var wolfPeltCommonTarget = 2
    private var shroomTotalKills = 0
    private var shroomDustCommonKills = 0
    private var shroomDustCommonTarget = 1
    private var nitrateWeakKills = 0
    private var nitrateWeakTarget = 1
    private var nitrateMedKills = 0
    private var nitrateStrongKills = 0
    private var greyHornKills = 0
    private var greyHornTarget = 2
    private var magmaFangKills = 0
    private var magmaFangTarget = 2
    private var fireClawKills = 0
    private var fireClawTarget = 2
    private var frozenClawKills = 0
    private var frozenClawTarget = 2
    private var batWingsKills = 0
    private var batWingsTarget = 2

    val simulation = GameWorldSimulation(audio).also { sim ->
        sim.callbacks = this
        sim.lootDropResolver = { type -> rollTieredDropRarity(type) }
        sim.monsterMaterialDropsResolver = { type -> rollMonsterMaterialDrops(type) }
    }

    val allHeroes: StateFlow<List<HeroSave>> = repository.allHeroes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _screen = MutableStateFlow(AppScreen.MAIN_MENU)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _activeHero = MutableStateFlow<HeroSave?>(null)
    val activeHero: StateFlow<HeroSave?> = _activeHero.asStateFlow()

    private val _inventory = MutableStateFlow<List<InventoryItem>>(emptyList())
    val inventory: StateFlow<List<InventoryItem>> = _inventory.asStateFlow()

    private val _quests = MutableStateFlow<List<QuestProgressEntity>>(emptyList())
    val quests: StateFlow<List<QuestProgressEntity>> = _quests.asStateFlow()

    private val _stats = MutableStateFlow(ComputedStats())
    val stats: StateFlow<ComputedStats> = _stats.asStateFlow()

    private val _openPanel = MutableStateFlow(GamePanel.NONE)
    val openPanel: StateFlow<GamePanel> = _openPanel.asStateFlow()

    private val _hudSnapshot = MutableStateFlow(HudSnapshot())
    val hudSnapshot: StateFlow<HudSnapshot> = _hudSnapshot.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _quickSlots = MutableStateFlow<List<String?>>(List(QUICK_SLOT_COUNT) { null })
    val quickSlots: StateFlow<List<String?>> = _quickSlots.asStateFlow()

    private val _pendingAssignSlot = MutableStateFlow<Int?>(null)
    val pendingAssignSlot: StateFlow<Int?> = _pendingAssignSlot.asStateFlow()

    private val _isPickaxeEquipped = MutableStateFlow(false)
    val isPickaxeEquipped: StateFlow<Boolean> = _isPickaxeEquipped.asStateFlow()

    private val _craftSkills = MutableStateFlow<Map<CraftSkillId, CraftSkillProgress>>(
        CraftSkillId.entries.associateWith { CraftSkillProgress() }
    )
    val craftSkills: StateFlow<Map<CraftSkillId, CraftSkillProgress>> = _craftSkills.asStateFlow()

    private val _activeNpcQuestId = MutableStateFlow<String?>(null)
    val activeNpcQuestId: StateFlow<String?> = _activeNpcQuestId.asStateFlow()

    private val _activeNpcName = MutableStateFlow<String>("")
    val activeNpcName: StateFlow<String> = _activeNpcName.asStateFlow()

    private var heroJobs: Job? = null
    private var toastJob: Job? = null
    private var lastAutoSaveMs = 0L

    fun onHudSnapshotFromGl(snapshot: HudSnapshot) {
        _hudSnapshot.value = snapshot
    }

    fun openCreateHero() {
        _screen.value = AppScreen.CREATE_HERO
    }

    fun returnToMainMenu() {
        savePositionNow()
        simulation.isAutoHunt = false
        simulation.isMounted = false
        simulation.isPreviewMode = true
        simulation.loadZone(ZoneId.ROMINA, 0f, 4f)
        _openPanel.value = GamePanel.NONE
        _screen.value = AppScreen.MAIN_MENU
    }

    fun createAndPlayHero(name: String, heroClass: HeroClass) {
        viewModelScope.launch {
            val saved = repository.createHero(name, heroClass)
            enterGameWithHero(saved)
        }
    }

    fun continueHero(hero: HeroSave) {
        enterGameWithHero(hero)
    }

    fun deleteHero(heroId: Long) {
        viewModelScope.launch {
            repository.deleteHero(heroId)
            showToast("تم حذف البطل")
        }
    }

    private fun enterGameWithHero(hero: HeroSave) {
        heroJobs?.cancel()
        _activeHero.value = hero
        loadDropCountersForHero(hero.id)
        loadQuickSlotsForHero(hero.id)
        loadCraftSkillsForHero(hero.id)
        loadFarmPlotsForHero(hero.id)
        loadPickaxeEquipState(hero.id)
        _pendingAssignSlot.value = null
        val zone = ZoneId.fromId(hero.currentZoneId)
        simulation.isPreviewMode = false
        simulation.isAutoHunt = false
        simulation.isMounted = false
        simulation.isMounted = false
        simulation.loadZone(zone, hero.posX, hero.posZ)
        _openPanel.value = GamePanel.NONE
        _screen.value = AppScreen.PLAYING

        heroJobs = viewModelScope.launch {
            val seedKey = "potions_seeded_h${hero.id}"
            if (!quickSlotPrefs.getBoolean(seedKey, false)) {
                repository.seedTieredPotions(hero.id)
                quickSlotPrefs.edit().putBoolean(seedKey, true).apply()
            }
            val forgeSeedKey = "forge_seeded_h${hero.id}"
            if (!quickSlotPrefs.getBoolean(forgeSeedKey, false)) {
                repository.seedStarterForgePack(hero.id)
                quickSlotPrefs.edit().putBoolean(forgeSeedKey, true).apply()
            }
            val pickaxeSeedKey = "pickaxe_seeded_h${hero.id}"
            if (!quickSlotPrefs.getBoolean(pickaxeSeedKey, false)) {
                val existingNow = repository.getInventoryOnce(hero.id)
                if (existingNow.none { it.templateId == MiningAndSmithingCatalog.PICKAXE_TOOL_ID }) {
                    MiningAndSmithingCatalog.materialById(MiningAndSmithingCatalog.PICKAXE_TOOL_ID)?.let { pick ->
                        repository.adjustGenericMaterialStack(
                            heroId = hero.id,
                            itemId = pick.id,
                            nameAr = pick.nameAr,
                            rarity = pick.rarity,
                            sellValue = pick.sellValue,
                            delta = 1
                        )
                    }
                }
                quickSlotPrefs.edit().putBoolean(pickaxeSeedKey, true).apply()
            }
            val invList = repository.getInventoryOnce(hero.id)
            _inventory.value = invList
            var qList = repository.getQuestsOnce(hero.id)
            val hasCatalogAccepted = qList.any { qp ->
                qp.isAccepted && GameCatalog.quests.any { it.id == qp.questId }
            }
            if (!hasCatalogAccepted) {
                val shroomQuest = qList.firstOrNull { it.questId == "q_shroom" && !it.isClaimed }
                if (shroomQuest != null) {
                    repository.upsertQuestProgress(shroomQuest.copy(isAccepted = true))
                    qList = repository.getQuestsOnce(hero.id)
                }
            }
            _quests.value = qList
            recomputeAndSync(hero, invList, qList)
        }
    }

    private fun recomputeAndSync(
        hero: HeroSave,
        items: List<InventoryItem> = _inventory.value,
        qList: List<QuestProgressEntity> = _quests.value
    ) {
        val heroClass = HeroClass.fromId(hero.heroClassId)
        val equipped = items.filter { it.isEquipped }
        val equippedWeapon = equipped.firstOrNull { it.slotId == EquipSlot.WEAPON.id }
        val weaponEnh = equippedWeapon?.enhanceLevel ?: hero.weaponEnhancePlus
        val equippedWeaponId = equippedWeapon?.templateId ?: "wpn_starter"
        val bonusAtk = equipped.sumOf { it.atkBonus + if (it.slotId == EquipSlot.WEAPON.id) it.enhanceLevel * 5 else it.enhanceLevel * 2 }
        val bonusDef = equipped.sumOf { it.defBonus + it.enhanceLevel * 2 }
        val bonusHp = equipped.sumOf { it.hpBonus + it.enhanceLevel * 12 }

        val computed = ComputedStats(
            totalMaxHp = hero.maxHp + bonusHp,
            totalMaxMp = hero.maxMp,
            totalAtk = hero.baseAtk + bonusAtk,
            totalDef = hero.baseDef + bonusDef
        )
        _stats.value = computed

        val activeQuest = qList.firstOrNull { qp ->
            qp.isAccepted && !qp.isClaimed && GameCatalog.quests.any { it.id == qp.questId }
        }
        val questMonster = activeQuest?.let { qp ->
            GameCatalog.quests.firstOrNull { it.id == qp.questId }?.targetMonster?.id
        }

        val clampedHp = hero.currentHp.coerceIn(0, computed.totalMaxHp)
        val clampedMp = hero.currentMp.coerceIn(0, computed.totalMaxMp)
        if (clampedHp != hero.currentHp || clampedMp != hero.currentMp) {
            _activeHero.value = hero.copy(currentHp = clampedHp, currentMp = clampedMp)
        }

        simulation.syncHeroStats(
            heroClass = heroClass,
            level = hero.level,
            hp = clampedHp,
            maxHp = computed.totalMaxHp,
            mp = clampedMp,
            maxMp = computed.totalMaxMp,
            atk = computed.totalAtk,
            def = computed.totalDef,
            weaponPlus = weaponEnh,
            s1 = hero.skill1Level,
            s2 = hero.skill2Level,
            s3 = hero.skill3Level,
            activeQuestMonster = questMonster,
            equippedWeaponId = equippedWeaponId
        )
    }

    fun setPanel(panel: GamePanel) {
        if (panel != GamePanel.INVENTORY) _pendingAssignSlot.value = null
        _openPanel.value = if (_openPanel.value == panel) GamePanel.NONE else panel
    }

    fun closePanel() {
        _pendingAssignSlot.value = null
        _openPanel.value = GamePanel.NONE
    }

    fun openQuickSlotPicker(slotIndex: Int) {
        _pendingAssignSlot.value = slotIndex.coerceIn(0, QUICK_SLOT_COUNT - 1)
        _openPanel.value = GamePanel.INVENTORY
        showToast("اختر جرعة أو اسحبها إلى الخانة ${slotIndex + 1}")
    }

    private fun loadQuickSlotsForHero(heroId: Long) {
        val loaded = List(QUICK_SLOT_COUNT) { idx ->
            quickSlotPrefs.getString("h${heroId}_slot_$idx", null)?.takeIf { it.isNotBlank() }
        }
        _quickSlots.value = loaded
    }

    fun assignQuickSlot(slotIndex: Int, templateId: String?) {
        val hero = _activeHero.value ?: return
        if (slotIndex !in 0 until QUICK_SLOT_COUNT) return
        val next = _quickSlots.value.toMutableList()
        next[slotIndex] = templateId
        _quickSlots.value = next
        _pendingAssignSlot.value = null
        val editor = quickSlotPrefs.edit()
        if (templateId == null) {
            editor.remove("h${hero.id}_slot_$slotIndex")
        } else {
            editor.putString("h${hero.id}_slot_$slotIndex", templateId)
        }
        editor.apply()
        audio.playGold()
        if (templateId != null) {
            val label = PotionCatalog.byId(templateId)?.nameAr ?: "غرض"
            showToast("تم إضافة $label في الاختصار ${slotIndex + 1}")
        } else {
            showToast("تم تفريغ خانة الاختصار ${slotIndex + 1}")
        }
    }

    fun clearQuickSlot(slotIndex: Int) {
        assignQuickSlot(slotIndex, null)
    }

    fun useQuickSlot(slotIndex: Int) {
        val id = _quickSlots.value.getOrNull(slotIndex)
        if (id == null) {
            openQuickSlotPicker(slotIndex)
            return
        }
        if (PotionCatalog.byId(id) != null) {
            usePotionByTemplateId(id)
        } else {
            val item = _inventory.value.firstOrNull { it.templateId == id && !it.isEquipped }
            if (item != null) {
                equipItem(item)
            } else {
                showToast("الغرض غير موجود في الحقيبة")
            }
        }
    }

    fun usePotionByTemplateId(templateId: String) {
        val hero = _activeHero.value ?: return
        val def = PotionCatalog.byId(templateId) ?: return
        val stackItem = _inventory.value.firstOrNull { it.slotId == POTION_SLOT_ID && it.templateId == templateId }
        if (stackItem == null || stackItem.atkBonus <= 0) {
            showToast("نفدت ${def.nameAr}!")
            return
        }
        when (def.effect) {
            PotionEffect.MP -> {
                val maxMp = _stats.value.totalMaxMp
                if (hero.currentMp >= maxMp) {
                    showToast("الطاقة ممتلئة بالفعل!")
                    return
                }
                val restore = def.restoreAmount
                viewModelScope.launch {
                    val inv = repository.adjustPotionStack(hero.id, def, -1)
                    _inventory.value = inv
                    val updated = hero.copy(currentMp = (hero.currentMp + restore).coerceAtMost(maxMp))
                    audio.playHeal()
                    simulation.triggerHealBurstVfx(restore, isMp = true)
                    commitHeroUpdate(updated, inv)
                }
            }
            PotionEffect.HP -> {
                val maxHp = _stats.value.totalMaxHp
                if (hero.currentHp >= maxHp) {
                    showToast("الصحة ممتلئة بالفعل!")
                    return
                }
                val heal = def.restoreAmount
                viewModelScope.launch {
                    val inv = repository.adjustPotionStack(hero.id, def, -1)
                    _inventory.value = inv
                    val updated = hero.copy(currentHp = (hero.currentHp + heal).coerceAtMost(maxHp))
                    audio.playHeal()
                    simulation.triggerHealBurstVfx(heal, isMp = false)
                    commitHeroUpdate(updated, inv)
                }
            }
            PotionEffect.STRENGTH, PotionEffect.AGILITY, PotionEffect.SKILL, PotionEffect.ANTIDOTE -> {
                val maxHp = _stats.value.totalMaxHp
                viewModelScope.launch {
                    val inv = repository.adjustPotionStack(hero.id, def, -1)
                    _inventory.value = inv
                    simulation.applyPotionBuff(def)
                    audio.playHeal()
                    val updated = if (def.effect == PotionEffect.ANTIDOTE && def.restoreAmount > 0) {
                        hero.copy(currentHp = (hero.currentHp + def.restoreAmount).coerceAtMost(maxHp))
                    } else hero
                    commitHeroUpdate(updated, inv)
                    showToast("تم تفعيل ${def.nameAr}!")
                }
            }
        }
    }

    fun harvestNearbyHerb() {
        simulation.harvestNearbyHerb()
    }

    private fun loadPickaxeEquipState(heroId: Long) {
        val equipped = craftSkillsPrefs.getBoolean("h${heroId}_pickaxe_equipped", false)
        _isPickaxeEquipped.value = equipped
        simulation.isPickaxeEquipped = equipped
    }

    fun toggleEquipPickaxe() {
        val hero = _activeHero.value ?: return
        if (!hasMiningPickaxe(_inventory.value)) {
            showToast("اشترِ فأس التعدين أولاً من الحداد أو تاجر الكهف!")
            return
        }
        val next = !_isPickaxeEquipped.value
        _isPickaxeEquipped.value = next
        simulation.isPickaxeEquipped = next
        craftSkillsPrefs.edit().putBoolean("h${hero.id}_pickaxe_equipped", next).apply()
        showToast(if (next) "تم تركيب فأس التعدين في يدك!" else "تمت إزالة فأس التعدين والعودة للسلاح")
    }

    fun mineNearbyCrystal() {
        val miningLevel = _craftSkills.value[CraftSkillId.MINING]?.level ?: 1
        val hasPickaxe = hasMiningPickaxe(_inventory.value)
        if (!hasPickaxe) {
            simulation.mineNearbyCrystal(miningLevel, hasPickaxe = false, isEquipped = false)
            return
        }
        if (!_isPickaxeEquipped.value) {
            // Smooth UX: tapping the mining action while owning the pickaxe equips it automatically on first tap or warns
            toggleEquipPickaxe()
            return
        }
        simulation.mineNearbyCrystal(miningLevel, hasPickaxe = true, isEquipped = true)
    }

    fun collectLootDrop(uid: Int? = null) {
        simulation.collectLootDrop(uid)
    }

    private fun loadCraftSkillsForHero(heroId: Long) {
        val loaded = CraftSkillId.entries.associateWith { skill ->
            val lvl = craftSkillsPrefs.getInt("h${heroId}_${skill.id}_lvl", 1).coerceIn(1, CraftSkillId.MAX_LEVEL)
            val xp = craftSkillsPrefs.getInt("h${heroId}_${skill.id}_xp", 0).coerceAtLeast(0)
            CraftSkillProgress(level = lvl, xp = xp)
        }
        _craftSkills.value = loaded
    }

    fun addCraftSkillXp(skill: CraftSkillId, xpGain: Int): Boolean {
        val hero = _activeHero.value ?: return false
        if (xpGain <= 0) return false
        val currentMap = _craftSkills.value.toMutableMap()
        val prev = currentMap[skill] ?: CraftSkillProgress()
        var lvl = prev.level
        var xp = prev.xp + xpGain
        var leveledUp = false

        while (lvl < CraftSkillId.MAX_LEVEL && xp >= CraftSkillId.xpForNextLevel(lvl)) {
            xp -= CraftSkillId.xpForNextLevel(lvl)
            lvl += 1
            leveledUp = true
        }
        if (lvl >= CraftSkillId.MAX_LEVEL) xp = 0

        currentMap[skill] = CraftSkillProgress(level = lvl, xp = xp)
        _craftSkills.value = currentMap
        craftSkillsPrefs.edit()
            .putInt("h${hero.id}_${skill.id}_lvl", lvl)
            .putInt("h${hero.id}_${skill.id}_xp", xp)
            .apply()

        if (leveledUp) {
            audio.playLevelUp()
            simulation.triggerLevelUpVfx()
        }
        return leveledUp
    }

    fun craftAlchemyPotion(recipe: AlchemyRecipe) {
        val hero = _activeHero.value ?: return
        val outputDef = PotionCatalog.byId(recipe.outputPotionId) ?: return
        val herb1 = AlchemyCatalog.herbById(recipe.herb1Id) ?: return
        val herb2 = AlchemyCatalog.herbById(recipe.herb2Id) ?: return
        val drop = AlchemyCatalog.dropById(recipe.dropId) ?: return

        val alchemyLevel = _craftSkills.value[CraftSkillId.ALCHEMY]?.level ?: 1
        if (alchemyLevel < recipe.requiredAlchemyLevel) {
            showToast("يتطلب مستوى الكيميائي ${recipe.requiredAlchemyLevel} لصناعة ${outputDef.nameAr}")
            return
        }

        val invNow = _inventory.value
        val haveH1 = invNow.firstOrNull { it.slotId == HERB_SLOT_ID && it.templateId == herb1.id }?.atkBonus ?: 0
        val haveH2 = invNow.firstOrNull { it.slotId == HERB_SLOT_ID && it.templateId == herb2.id }?.atkBonus ?: 0
        val haveDrop = invNow.firstOrNull { it.slotId == MATERIAL_SLOT_ID && it.templateId == drop.id }?.atkBonus ?: 0

        if (herb1.id == herb2.id && haveH1 < recipe.herb1Count + recipe.herb2Count) {
            showToast("تحتاج إلى ${recipe.herb1Count + recipe.herb2Count}× ${herb1.nameAr}")
            return
        }
        if (haveH1 < recipe.herb1Count) {
            showToast("تحتاج إلى ${recipe.herb1Count}× ${herb1.nameAr}")
            return
        }
        if (haveH2 < recipe.herb2Count) {
            showToast("تحتاج إلى ${recipe.herb2Count}× ${herb2.nameAr}")
            return
        }
        if (haveDrop < recipe.dropCount) {
            showToast("تحتاج إلى ${recipe.dropCount}× ${drop.nameAr}")
            return
        }
        if (hero.gold < recipe.goldCost) {
            showToast("تحتاج إلى ${recipe.goldCost} ذهب لتقطير الجرعة")
            return
        }

        viewModelScope.launch {
            repository.adjustHerbStack(hero.id, herb1, -recipe.herb1Count)
            repository.adjustHerbStack(hero.id, herb2, -recipe.herb2Count)
            repository.adjustMaterialStack(hero.id, drop, -recipe.dropCount)
            val inv = repository.adjustPotionStack(hero.id, outputDef, 1)
            _inventory.value = inv
            val updated = hero.copy(gold = hero.gold - recipe.goldCost)
            audio.playEnhanceSuccess()
            commitHeroUpdate(updated, inv)
            val leveledUp = addCraftSkillXp(CraftSkillId.ALCHEMY, recipe.xpReward)
            if (leveledUp) {
                val newLvl = _craftSkills.value[CraftSkillId.ALCHEMY]?.level ?: 1
                showToast("مبروك! ارتقى مستوى الكيميائي إلى المستوى $newLvl")
            } else {
                showToast("تم إنتاج ${outputDef.nameAr} (+${recipe.xpReward} خبرة كيميائي)")
            }
        }
    }

    fun buyTieredPotion(def: PotionDef, quantity: Int = 3) {
        val hero = _activeHero.value ?: return
        val totalCost = def.price * quantity
        if (hero.gold < totalCost) {
            showToast("تحتاج إلى $totalCost ذهب لشراء ${def.nameAr}")
            return
        }
        viewModelScope.launch {
            val inv = repository.adjustPotionStack(hero.id, def, quantity)
            _inventory.value = inv
            val updated = hero.copy(gold = hero.gold - totalCost)
            audio.playGold()
            commitHeroUpdate(updated, inv)
            showToast("تم شراء $quantity× ${def.nameAr}")
        }
    }

    fun buyForgeMaterial(def: ForgeMaterialDef, quantity: Int = 1) {
        val hero = _activeHero.value ?: return
        val unitPrice = def.shopPrice ?: run {
            showToast("هذه المادة تُصنع عند الحداد من البلورات!")
            return
        }
        val totalCost = unitPrice * quantity
        if (hero.gold < totalCost) {
            showToast("تحتاج إلى $totalCost ذهب لشراء ${def.nameAr}")
            return
        }
        viewModelScope.launch {
            val inv = repository.adjustGenericMaterialStack(
                heroId = hero.id,
                itemId = def.id,
                nameAr = def.nameAr,
                rarity = def.rarity,
                sellValue = def.sellValue,
                delta = quantity
            )
            _inventory.value = inv
            val updated = hero.copy(gold = hero.gold - totalCost)
            audio.playGold()
            commitHeroUpdate(updated, inv)
            showToast("تم شراء $quantity× ${def.nameAr}")
        }
    }

    fun craftForgeMaterial(recipe: ForgeRecipe) {
        val hero = _activeHero.value ?: return
        val outDef = MiningAndSmithingCatalog.materialById(recipe.outputMaterialId) ?: return
        val skillLvl = _craftSkills.value[recipe.craftSkill]?.level ?: 1
        if (skillLvl < recipe.requiredLevel) {
            showToast("يتطلب مستوى ${recipe.craftSkill.nameAr} ${recipe.requiredLevel} لصناعة ${outDef.nameAr}")
            return
        }
        val invNow = _inventory.value
        for (ing in recipe.ingredients) {
            val have = invNow.firstOrNull { it.slotId == MATERIAL_SLOT_ID && it.templateId == ing.itemId }?.atkBonus ?: 0
            if (have < ing.count) {
                showToast("تحتاج إلى ${ing.count}× ${MiningAndSmithingCatalog.anyItemName(ing.itemId)}")
                return
            }
        }
        if (hero.gold < recipe.goldCost) {
            showToast("تحتاج إلى ${recipe.goldCost} ذهب لصناعة ${outDef.nameAr}")
            return
        }
        viewModelScope.launch {
            for (ing in recipe.ingredients) {
                repository.adjustGenericMaterialStack(
                    heroId = hero.id,
                    itemId = ing.itemId,
                    nameAr = MiningAndSmithingCatalog.anyItemName(ing.itemId),
                    rarity = MiningAndSmithingCatalog.anyItemRarity(ing.itemId),
                    sellValue = MiningAndSmithingCatalog.anyItemSellValue(ing.itemId),
                    delta = -ing.count
                )
            }
            val inv = repository.adjustGenericMaterialStack(
                heroId = hero.id,
                itemId = outDef.id,
                nameAr = outDef.nameAr,
                rarity = outDef.rarity,
                sellValue = outDef.sellValue,
                delta = 1
            )
            _inventory.value = inv
            val updated = hero.copy(gold = hero.gold - recipe.goldCost)
            audio.playEnhanceSuccess()
            commitHeroUpdate(updated, inv)
            val leveledUp = addCraftSkillXp(recipe.craftSkill, recipe.xpReward)
            if (leveledUp) {
                val newLvl = _craftSkills.value[recipe.craftSkill]?.level ?: 1
                showToast("مبروك! ارتقى مستوى ${recipe.craftSkill.nameAr} إلى المستوى $newLvl")
            } else {
                showToast("تم صناعة ${outDef.nameAr} (+${recipe.xpReward} خبرة ${recipe.craftSkill.nameAr})")
            }
        }
    }

    fun interactWithNearbyNpc() {
        val snap = _hudSnapshot.value
        val role = snap.nearbyNpcRole ?: return
        if (role == NpcRole.BLACKSMITH) {
            _openPanel.value = GamePanel.SHOP
            return
        }
        if (role == NpcRole.SEED_MERCHANT) {
            _openPanel.value = GamePanel.SEED_SHOP
            return
        }
        val npcName = snap.nearbyNpcName ?: "دليل المهام"
        val qList = _quests.value
        val currentZone = snap.currentZone
        val pick = GameCatalog.quests.firstOrNull { def ->
            val prog = qList.firstOrNull { it.questId == def.id }
            prog != null && !prog.isClaimed && prog.currentCount >= def.requiredCount
        } ?: GameCatalog.quests.firstOrNull { def ->
            val prog = qList.firstOrNull { it.questId == def.id }
            def.zoneHint == currentZone && (prog == null || (!prog.isAccepted && !prog.isClaimed))
        } ?: GameCatalog.quests.firstOrNull { def ->
            val prog = qList.firstOrNull { it.questId == def.id }
            prog == null || (!prog.isAccepted && !prog.isClaimed)
        } ?: GameCatalog.quests.firstOrNull { def ->
            val prog = qList.firstOrNull { it.questId == def.id }
            prog != null && prog.isAccepted && !prog.isClaimed
        } ?: GameCatalog.quests.firstOrNull()

        if (pick != null) {
            _activeNpcQuestId.value = pick.id
            _activeNpcName.value = npcName
            _openPanel.value = GamePanel.NPC_QUEST
        } else {
            _openPanel.value = GamePanel.QUESTS
        }
    }

    fun toggleAutoHunt() {
        simulation.isAutoHunt = !simulation.isAutoHunt
        showToast(if (simulation.isAutoHunt) "تم تفعيل القتال التلقائي" else "تم إيقاف القتال التلقائي")
    }

    fun toggleMount() {
        val mounted = simulation.toggleMount()
        audio.playGold()
        showToast(if (mounted) "تم استدعاء الحصان! (السرعة +78%)" else "تم النزول عن الحصان")
    }

    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        audio.isMuted = next
    }

    fun equipItem(item: InventoryItem) {
        val hero = _activeHero.value ?: return
        viewModelScope.launch {
            if (item.isEquipped) {
                repository.unequipItem(item)
            } else {
                repository.equipItem(hero.id, item)
            }
            val inv = repository.getInventoryOnce(hero.id)
            _inventory.value = inv
            recomputeAndSync(hero, inv)
            audio.playGold()
            showToast(if (item.isEquipped) "تم خلع ${item.nameAr}" else "تم تجهيز ${item.nameAr}")
        }
    }

    fun sellItem(item: InventoryItem) {
        val hero = _activeHero.value ?: return
        if (item.isEquipped) {
            showToast("اخلع الغرض أولاً قبل بيعه")
            return
        }
        viewModelScope.launch {
            val potionDef = if (item.slotId == POTION_SLOT_ID) PotionCatalog.byId(item.templateId) else null
            val herbDef = if (item.slotId == HERB_SLOT_ID) AlchemyCatalog.herbById(item.templateId) else null
            val dropDef = if (item.slotId == MATERIAL_SLOT_ID) AlchemyCatalog.dropById(item.templateId) else null
            val isGenericForgeOrCrystal = item.slotId == MATERIAL_SLOT_ID &&
                (MiningAndSmithingCatalog.isCrystalId(item.templateId) ||
                    MiningAndSmithingCatalog.isForgeMaterialId(item.templateId) ||
                    FarmCatalog.isFarmItemId(item.templateId))
            val inv = when {
                potionDef != null && item.atkBonus > 1 -> repository.adjustPotionStack(hero.id, potionDef, -1)
                herbDef != null && item.atkBonus > 1 -> repository.adjustHerbStack(hero.id, herbDef, -1)
                dropDef != null && item.atkBonus > 1 -> repository.adjustMaterialStack(hero.id, dropDef, -1)
                isGenericForgeOrCrystal && item.atkBonus > 1 -> repository.adjustGenericMaterialStack(
                    heroId = hero.id,
                    itemId = item.templateId,
                    nameAr = item.nameAr,
                    rarity = ItemRarity.fromId(item.rarityId),
                    sellValue = item.value,
                    delta = -1
                )
                else -> {
                    repository.sellItem(item)
                    repository.getInventoryOnce(hero.id)
                }
            }
            _inventory.value = inv
            val updated = hero.copy(gold = hero.gold + item.value)
            commitHeroUpdate(updated, inv)
            audio.playGold()
            showToast("تم البيع مقابل ${item.value} ذهب")
        }
    }

    fun buyShopItem(template: ItemTemplate) {
        val hero = _activeHero.value ?: return
        if (hero.gold < template.price) {
            showToast("الذهب غير كافٍ لشراء ${template.nameAr}")
            return
        }
        viewModelScope.launch {
            val heroClass = HeroClass.fromId(hero.heroClassId)
            val added = repository.addItemFromTemplate(hero.id, heroClass, template)
            val inv = repository.getInventoryOnce(hero.id)
            _inventory.value = inv
            val updated = hero.copy(gold = hero.gold - template.price)
            commitHeroUpdate(updated)
            audio.playGold()
            showToast("تم شراء ${added.nameAr}")
        }
    }

    fun enhanceEquippedWeapon() {
        val weapon = _inventory.value.firstOrNull { it.slotId == EquipSlot.WEAPON.id && it.isEquipped }
        if (weapon == null) {
            showToast("جهّز سلاحاً أولاً للتطوير!")
            return
        }
        enhanceEquippedItem(weapon)
    }

    fun enhanceEquippedItem(item: InventoryItem) {
        val hero = _activeHero.value ?: return
        val liveItem = _inventory.value.firstOrNull { it.id == item.id } ?: item
        if (liveItem.slotId == POTION_SLOT_ID || liveItem.slotId == HERB_SLOT_ID || liveItem.slotId == MATERIAL_SLOT_ID) {
            return
        }
        if (liveItem.enhanceLevel >= 10) {
            showToast("وصل ${liveItem.nameAr} لأقصى تطوير +10!")
            return
        }
        val req = MiningAndSmithingCatalog.enhanceRequirements(liveItem.enhanceLevel)
        val stoneCraftLevel = _craftSkills.value[CraftSkillId.STONE_CRAFT]?.level ?: 1
        if (stoneCraftLevel < req.requiredStoneCraftLevel) {
            showToast("يتطلب مستوى صنعة الأحجار ${req.requiredStoneCraftLevel} لتطوير +${liveItem.enhanceLevel + 1}")
            return
        }
        val invNow = _inventory.value
        val neededMats = listOf(
            req.ingotId to req.ingotCount,
            req.scrollId to req.scrollCount,
            req.hammerId to req.hammerCount
        )
        for ((matId, count) in neededMats) {
            val have = invNow.firstOrNull { it.slotId == MATERIAL_SLOT_ID && it.templateId == matId }?.atkBonus ?: 0
            if (have < count) {
                showToast("تحتاج إلى $count× ${MiningAndSmithingCatalog.anyItemName(matId)}")
                return
            }
        }
        if (hero.gold < req.goldCost) {
            showToast("تحتاج إلى ${req.goldCost} ذهب للتطوير!")
            return
        }
        viewModelScope.launch {
            for ((matId, count) in neededMats) {
                repository.adjustGenericMaterialStack(
                    heroId = hero.id,
                    itemId = matId,
                    nameAr = MiningAndSmithingCatalog.anyItemName(matId),
                    rarity = MiningAndSmithingCatalog.anyItemRarity(matId),
                    sellValue = MiningAndSmithingCatalog.anyItemSellValue(matId),
                    delta = -count
                )
            }
            val nextPlus = liveItem.enhanceLevel + 1
            repository.updateItem(liveItem.copy(enhanceLevel = nextPlus))
            val inv = repository.getInventoryOnce(hero.id)
            _inventory.value = inv
            val isWeapon = liveItem.slotId == EquipSlot.WEAPON.id
            val updatedHero = hero.copy(
                gold = hero.gold - req.goldCost,
                weaponEnhancePlus = if (isWeapon) nextPlus else hero.weaponEnhancePlus
            )
            commitHeroUpdate(updatedHero, inv)
            simulation.triggerEnhanceVfx()
            audio.playEnhanceSuccess()
            val leveledUp = addCraftSkillXp(CraftSkillId.STONE_CRAFT, req.xpReward)
            if (leveledUp) {
                val newLvl = _craftSkills.value[CraftSkillId.STONE_CRAFT]?.level ?: 1
                showToast("نجح تطوير ${liveItem.nameAr} إلى +$nextPlus وارتقت صنعة الأحجار للمستوى $newLvl!")
            } else {
                showToast("نجاح باهر! تم تطوير ${liveItem.nameAr} إلى +$nextPlus (+${req.xpReward} خبرة أحجار)")
            }
        }
    }

    fun upgradeSkill(skillIndex: Int) {
        val hero = _activeHero.value ?: return
        if (hero.skillPoints <= 0) {
            showToast("لا توجد نقاط مهارة متاحة!")
            return
        }
        val updated = when (skillIndex) {
            0 -> hero.copy(skillPoints = hero.skillPoints - 1, skill1Level = hero.skill1Level + 1)
            1 -> hero.copy(skillPoints = hero.skillPoints - 1, skill2Level = hero.skill2Level + 1)
            else -> hero.copy(skillPoints = hero.skillPoints - 1, skill3Level = hero.skill3Level + 1)
        }
        audio.playEnhanceSuccess()
        commitHeroUpdate(updated)
        showToast("تم تطوير المهارة بنجاح!")
    }

    fun acceptQuest(questId: String) {
        val hero = _activeHero.value ?: return
        viewModelScope.launch {
            val existing = _quests.value.firstOrNull { it.questId == questId }
            val updated = existing?.copy(isAccepted = true)
                ?: QuestProgressEntity(heroId = hero.id, questId = questId, isAccepted = true)
            repository.upsertQuestProgress(updated)
            val list = repository.getQuestsOnce(hero.id)
            _quests.value = list
            recomputeAndSync(hero, _inventory.value, list)
            showToast("تم قبول المهمة!")
        }
    }

    fun claimQuest(questId: String) {
        val hero = _activeHero.value ?: return
        val def = GameCatalog.quests.firstOrNull { it.id == questId } ?: return
        val prog = _quests.value.firstOrNull { it.questId == questId } ?: return
        if (prog.isClaimed || prog.currentCount < def.requiredCount) return

        viewModelScope.launch {
            repository.upsertQuestProgress(prog.copy(isClaimed = true))
            val list = repository.getQuestsOnce(hero.id).toMutableList()
            // Auto-accept next unaccepted quest for silky MMORPG flow
            val nextQuest = list.firstOrNull { !it.isAccepted && !it.isClaimed }
            if (nextQuest != null) {
                repository.upsertQuestProgress(nextQuest.copy(isAccepted = true))
            }
            val refreshedQuests = repository.getQuestsOnce(hero.id)
            _quests.value = refreshedQuests

            var updatedHero = hero.copy(
                gold = hero.gold + def.goldReward,
                questsCompleted = hero.questsCompleted + 1
            )
            updatedHero = applyXpAndLevelUps(updatedHero, def.xpReward)

            var bonusMsg = ""
            def.rewardItemId?.let { tid ->
                GameCatalog.itemById(tid)?.let { tpl ->
                    val added = repository.addItemFromTemplate(hero.id, HeroClass.fromId(hero.heroClassId), tpl)
                    bonusMsg = " + ${added.nameAr}"
                }
            }
            val inv = repository.getInventoryOnce(hero.id)
            _inventory.value = inv
            commitHeroUpdate(updatedHero, inv, refreshedQuests)
            audio.playLevelUp()
            showToast("مكافأة: +${def.goldReward} ذهب و +${def.xpReward} XP$bonusMsg")
        }
    }

    fun travelToZone(zone: ZoneId, spawnX: Float? = null, spawnZ: Float? = null) {
        val hero = _activeHero.value ?: return
        val (sx, sz) = when {
            spawnX != null && spawnZ != null -> spawnX to spawnZ
            zone == ZoneId.ROMINA -> 0f to 4f
            zone == ZoneId.EMERALD_FOREST -> 0f to 20f
            zone == ZoneId.SNOW_VILLAGE -> 0f to 16f
            zone == ZoneId.WINTER_VILLAGE -> -2.5f to 10f
            zone == ZoneId.VOLCANO_ISLAND -> -16f to 10f
            zone == ZoneId.EMERALD_CASTLE -> 0f to 24f
            zone == ZoneId.ROMINA_DUNGEON -> 0f to -2.5f
            zone == ZoneId.ICE_CAVE -> 0f to 18f
            zone == ZoneId.EMERALD_CAVE -> 0f to 18f
            zone == ZoneId.FARM -> 0f to 11.5f
            else -> 0f to 24f
        }
        simulation.isAutoHunt = false
        simulation.loadZone(zone, sx, sz)
        if (zone == ZoneId.ROMINA_DUNGEON || zone == ZoneId.ICE_CAVE || zone == ZoneId.EMERALD_CAVE) simulation.heroYaw = 180f
        val updated = hero.copy(currentZoneId = zone.id, posX = sx, posZ = sz)
        commitHeroUpdate(updated)
        _openPanel.value = GamePanel.NONE
        showToast("وصلت إلى ${zone.nameAr}")
    }

    fun respawnHero() {
        val hero = _activeHero.value ?: return
        val maxHp = _stats.value.totalMaxHp
        val maxMp = _stats.value.totalMaxMp
        simulation.isAutoHunt = false
        simulation.isMounted = false
        simulation.loadZone(ZoneId.ROMINA, 0f, 3f)
        val updated = hero.copy(
            currentZoneId = ZoneId.ROMINA.id,
            posX = 0f,
            posZ = 3f,
            currentHp = maxHp,
            currentMp = maxMp
        )
        commitHeroUpdate(updated)
        showToast("عدت إلى قرية رومينا بكامل طاقتك!")
    }

    private fun applyXpAndLevelUps(hero: HeroSave, gainedXp: Int): HeroSave {
        var lvl = hero.level
        var xp = hero.xp + gainedXp
        var maxHp = hero.maxHp
        var maxMp = hero.maxMp
        var atk = hero.baseAtk
        var def = hero.baseDef
        var sp = hero.skillPoints
        var leveledUp = false

        while (xp >= GameCatalog.getXpForNextLevel(lvl)) {
            xp -= GameCatalog.getXpForNextLevel(lvl)
            lvl += 1
            maxHp += 38
            maxMp += 18
            atk += 5
            def += 3
            sp += 1
            leveledUp = true
        }

        if (leveledUp) {
            simulation.triggerLevelUpVfx()
            showToast("مبروك! ارتقيت إلى المستوى $lvl")
        }

        return hero.copy(
            level = lvl,
            xp = xp,
            maxHp = maxHp,
            maxMp = maxMp,
            baseAtk = atk,
            baseDef = def,
            skillPoints = sp,
            currentHp = if (leveledUp) maxHp + _inventory.value.filter { it.isEquipped }.sumOf { it.hpBonus + it.enhanceLevel * 12 } else hero.currentHp,
            currentMp = if (leveledUp) maxMp else hero.currentMp
        )
    }

    private fun commitHeroUpdate(
        updated: HeroSave,
        items: List<InventoryItem> = _inventory.value,
        qList: List<QuestProgressEntity> = _quests.value,
        forcePersist: Boolean = true
    ) {
        val withPos = updated.copy(posX = simulation.heroX, posZ = simulation.heroZ)
        _activeHero.value = withPos
        recomputeAndSync(withPos, items, qList)
        val now = System.currentTimeMillis()
        if (forcePersist || now - lastAutoSaveMs > 2500L) {
            lastAutoSaveMs = now
            viewModelScope.launch { repository.saveHero(withPos) }
        }
    }

    fun savePositionNow() {
        val hero = _activeHero.value ?: return
        val updated = hero.copy(
            posX = simulation.heroX,
            posZ = simulation.heroZ,
            currentZoneId = simulation.currentZone.id,
            currentHp = simulation.heroHp,
            currentMp = simulation.heroMp
        )
        _activeHero.value = updated
        viewModelScope.launch { repository.saveHero(updated) }
    }

    // --- SimulationCallbacks ---

    override fun onMonsterKilled(type: MonsterType, goldEarned: Int, xpEarned: Int, droppedItem: Boolean) {
        viewModelScope.launch {
            val hero = _activeHero.value ?: return@launch
            var updated = hero.copy(monstersSlain = hero.monstersSlain + 1)
            updated = applyXpAndLevelUps(updated, xpEarned)

            // Update matching accepted quests
            val qList = _quests.value
            var questChanged = false
            for (qp in qList) {
                if (qp.isAccepted && !qp.isClaimed) {
                    val def = GameCatalog.quests.firstOrNull { it.id == qp.questId }
                    if (def != null && def.targetMonster == type && qp.currentCount < def.requiredCount) {
                        val nextCount = (qp.currentCount + 1).coerceAtMost(def.requiredCount)
                        repository.upsertQuestProgress(qp.copy(currentCount = nextCount))
                        questChanged = true
                        if (nextCount == def.requiredCount) {
                            showToast("اكتملت مهمة: ${def.titleAr}! استلم جائزتك")
                        }
                    }
                }
            }
            val refreshedQuests = if (questChanged) repository.getQuestsOnce(hero.id) else qList
            _quests.value = refreshedQuests
            commitHeroUpdate(updated, _inventory.value, refreshedQuests)
        }
    }

    override fun onHeroDamaged(newHp: Int, isDead: Boolean) {
        val hero = _activeHero.value ?: return
        if (hero.currentHp == newHp && !isDead) return
        val updated = hero.copy(currentHp = newHp)
        _activeHero.value = updated
        if (isDead) {
            viewModelScope.launch { repository.saveHero(updated) }
        }
    }

    override fun onMpUsed(newMp: Int) {
        val hero = _activeHero.value ?: return
        if (hero.currentMp == newMp) return
        _activeHero.value = hero.copy(currentMp = newMp)
    }

    private fun loadDropCountersForHero(heroId: Long) {
        synchronized(dropLock) {
            trackedHeroId = heroId
            val p = "h${heroId}_"
            weakCommonKills = dropPrefs.getInt("${p}weak_k", 0)
            weakCommonTarget = dropPrefs.getInt("${p}weak_t", Random.nextInt(4, 7)).coerceIn(4, 6)
            mediumRareKills = dropPrefs.getInt("${p}med_k", 0)
            mediumRareTarget = dropPrefs.getInt("${p}med_t", Random.nextInt(20, 41)).coerceIn(20, 40)
            strongRareKills = dropPrefs.getInt("${p}str_r", 0)
            strongLegendaryKills = dropPrefs.getInt("${p}str_l", 0)
            bossLegendaryKills = dropPrefs.getInt("${p}boss_k", 0)
            bossLegendaryTarget = dropPrefs.getInt("${p}boss_t", Random.nextInt(5, 11)).coerceIn(5, 10)
            wolfTotalKills = dropPrefs.getInt("${p}wolf_tot", 0)
            wolfFangCommonKills = dropPrefs.getInt("${p}wf_ck", 0)
            wolfFangCommonTarget = dropPrefs.getInt("${p}wf_ct", Random.nextInt(1, 3)).coerceIn(1, 2)
            wolfPeltCommonKills = dropPrefs.getInt("${p}wp_ck", 0)
            wolfPeltCommonTarget = dropPrefs.getInt("${p}wp_ct", Random.nextInt(1, 3)).coerceIn(1, 2)
            shroomTotalKills = dropPrefs.getInt("${p}shroom_tot", 0)
            shroomDustCommonKills = dropPrefs.getInt("${p}sd_ck", 0)
            shroomDustCommonTarget = dropPrefs.getInt("${p}sd_ct", Random.nextInt(1, 3)).coerceIn(1, 2)
            nitrateWeakKills = dropPrefs.getInt("${p}nit_wk", 0)
            nitrateWeakTarget = dropPrefs.getInt("${p}nit_wt", Random.nextInt(1, 3)).coerceIn(1, 2)
            nitrateMedKills = dropPrefs.getInt("${p}nit_mk", 0)
            nitrateStrongKills = dropPrefs.getInt("${p}nit_sk", 0)
            greyHornKills = dropPrefs.getInt("${p}gh_k", 0)
            greyHornTarget = dropPrefs.getInt("${p}gh_t", Random.nextInt(1, 3)).coerceIn(1, 2)
            magmaFangKills = dropPrefs.getInt("${p}mf_k", 0)
            magmaFangTarget = dropPrefs.getInt("${p}mf_t", Random.nextInt(1, 3)).coerceIn(1, 2)
            fireClawKills = dropPrefs.getInt("${p}fc_k", 0)
            fireClawTarget = dropPrefs.getInt("${p}fc_t", Random.nextInt(1, 3)).coerceIn(1, 2)
            frozenClawKills = dropPrefs.getInt("${p}frz_k", 0)
            frozenClawTarget = dropPrefs.getInt("${p}frz_t", Random.nextInt(1, 3)).coerceIn(1, 2)
            batWingsKills = dropPrefs.getInt("${p}bw_k", 0)
            batWingsTarget = dropPrefs.getInt("${p}bw_t", Random.nextInt(1, 3)).coerceIn(1, 2)
        }
    }

    private fun saveDropCountersLocked() {
        if (trackedHeroId < 0L) return
        val p = "h${trackedHeroId}_"
        dropPrefs.edit()
            .putInt("${p}weak_k", weakCommonKills)
            .putInt("${p}weak_t", weakCommonTarget)
            .putInt("${p}med_k", mediumRareKills)
            .putInt("${p}med_t", mediumRareTarget)
            .putInt("${p}str_r", strongRareKills)
            .putInt("${p}str_l", strongLegendaryKills)
            .putInt("${p}boss_k", bossLegendaryKills)
            .putInt("${p}boss_t", bossLegendaryTarget)
            .putInt("${p}wolf_tot", wolfTotalKills)
            .putInt("${p}wf_ck", wolfFangCommonKills)
            .putInt("${p}wf_ct", wolfFangCommonTarget)
            .putInt("${p}wp_ck", wolfPeltCommonKills)
            .putInt("${p}wp_ct", wolfPeltCommonTarget)
            .putInt("${p}shroom_tot", shroomTotalKills)
            .putInt("${p}sd_ck", shroomDustCommonKills)
            .putInt("${p}sd_ct", shroomDustCommonTarget)
            .putInt("${p}nit_wk", nitrateWeakKills)
            .putInt("${p}nit_wt", nitrateWeakTarget)
            .putInt("${p}nit_mk", nitrateMedKills)
            .putInt("${p}nit_sk", nitrateStrongKills)
            .putInt("${p}gh_k", greyHornKills)
            .putInt("${p}gh_t", greyHornTarget)
            .putInt("${p}mf_k", magmaFangKills)
            .putInt("${p}mf_t", magmaFangTarget)
            .putInt("${p}fc_k", fireClawKills)
            .putInt("${p}fc_t", fireClawTarget)
            .putInt("${p}frz_k", frozenClawKills)
            .putInt("${p}frz_t", frozenClawTarget)
            .putInt("${p}bw_k", batWingsKills)
            .putInt("${p}bw_t", batWingsTarget)
            .apply()
    }

    /**
     * Exact kill-based drop rates per monster tier:
     * - WEAK: COMMON only, ~1 every 5 kills (4..6). Never drops rare/epic/legendary.
     * - MEDIUM: RARE once every 20..40 kills. Never drops epic/legendary.
     * - STRONG: RARE once every 10 kills; LEGENDARY once every 100 kills.
     * - BOSS: LEGENDARY once every 5..10 kills.
     */
    private fun rollTieredDropRarity(type: MonsterType): ItemRarity? {
        synchronized(dropLock) {
            val result: ItemRarity? = when (type.tier) {
                MonsterTier.WEAK -> {
                    weakCommonKills += 1
                    if (weakCommonKills >= weakCommonTarget) {
                        weakCommonKills = 0
                        weakCommonTarget = Random.nextInt(4, 7)
                        ItemRarity.COMMON
                    } else null
                }
                MonsterTier.MEDIUM -> {
                    mediumRareKills += 1
                    if (mediumRareKills >= mediumRareTarget) {
                        mediumRareKills = 0
                        mediumRareTarget = Random.nextInt(20, 41)
                        ItemRarity.RARE
                    } else null
                }
                MonsterTier.STRONG -> {
                    strongRareKills += 1
                    strongLegendaryKills += 1
                    when {
                        strongLegendaryKills >= 100 -> {
                            strongLegendaryKills = 0
                            strongRareKills = 0
                            ItemRarity.LEGENDARY
                        }
                        strongRareKills >= 10 -> {
                            strongRareKills = 0
                            ItemRarity.RARE
                        }
                        else -> null
                    }
                }
                MonsterTier.BOSS -> {
                    bossLegendaryKills += 1
                    if (bossLegendaryKills >= bossLegendaryTarget) {
                        bossLegendaryKills = 0
                        bossLegendaryTarget = Random.nextInt(5, 11)
                        ItemRarity.LEGENDARY
                    } else null
                }
            }
            saveDropCountersLocked()
            return result
        }
    }

    /**
     * Exact kill-based drop rules for 2D monster drop materials:
     * - Common tier: every 1..2 kills.
     * - Medium tier: once every 5 kills.
     * - Rare tier: once every 10 kills.
     * - Wolf Fang & Wolf Pelt drop from WOLF (Plains Wolf).
     * - Mushroom Dust drops from SHROOM (Mushroom monster).
     * - Nitrates drop from ALL monsters, matched to monster strength tier:
     *   WEAK -> low nitrate (1..2 kills), MEDIUM -> medium nitrate (5 kills), STRONG/BOSS -> rare nitrate (10 kills).
     */
    private fun rollMonsterMaterialDrops(type: MonsterType): List<String> {
        synchronized(dropLock) {
            val drops = ArrayList<String>(4)
            when (type) {
                MonsterType.WOLF -> {
                    wolfTotalKills += 1
                    wolfFangCommonKills += 1
                    if (wolfFangCommonKills >= wolfFangCommonTarget) {
                        wolfFangCommonKills = 0
                        wolfFangCommonTarget = Random.nextInt(1, 3)
                        drops.add("drop_wolf_fang")
                    }
                    wolfPeltCommonKills += 1
                    if (wolfPeltCommonKills >= wolfPeltCommonTarget) {
                        wolfPeltCommonKills = 0
                        wolfPeltCommonTarget = Random.nextInt(1, 3)
                        drops.add("drop_wolf_pelt_low")
                    }
                    if (wolfTotalKills % 5 == 0) {
                        drops.add("drop_wolf_fang_med")
                        drops.add("drop_wolf_pelt_med")
                    }
                    if (wolfTotalKills % 10 == 0) {
                        drops.add("drop_wolf_fang_rare")
                        drops.add("drop_wolf_pelt_rare")
                    }
                }
                MonsterType.SHROOM -> {
                    shroomTotalKills += 1
                    shroomDustCommonKills += 1
                    if (shroomDustCommonKills >= shroomDustCommonTarget) {
                        shroomDustCommonKills = 0
                        shroomDustCommonTarget = Random.nextInt(1, 3)
                        drops.add("drop_shroom_dust_low")
                    }
                    if (shroomTotalKills % 5 == 0) {
                        drops.add("drop_shroom_dust_med")
                    }
                    if (shroomTotalKills % 10 == 0) {
                        drops.add("drop_shroom_dust_rare")
                    }
                }
                MonsterType.EMBER_KNIGHT -> {
                    greyHornKills += 1
                    if (greyHornKills >= greyHornTarget) {
                        greyHornKills = 0
                        greyHornTarget = Random.nextInt(1, 3)
                        drops.add("drop_grey_horn")
                    }
                }
                MonsterType.MAGMA_HOUND -> {
                    magmaFangKills += 1
                    if (magmaFangKills >= magmaFangTarget) {
                        magmaFangKills = 0
                        magmaFangTarget = Random.nextInt(1, 3)
                        drops.add("drop_magma_fang")
                    }
                }
                MonsterType.VULKAROS -> {
                    fireClawKills += 1
                    if (fireClawKills >= fireClawTarget) {
                        fireClawKills = 0
                        fireClawTarget = Random.nextInt(1, 3)
                        drops.add("drop_fire_claw")
                    }
                }
                MonsterType.ICE_MONSTER -> {
                    frozenClawKills += 1
                    if (frozenClawKills >= frozenClawTarget) {
                        frozenClawKills = 0
                        frozenClawTarget = Random.nextInt(1, 3)
                        drops.add("drop_frozen_claw")
                    }
                }
                MonsterType.IMP -> {
                    batWingsKills += 1
                    if (batWingsKills >= batWingsTarget) {
                        batWingsKills = 0
                        batWingsTarget = Random.nextInt(1, 3)
                        drops.add("drop_bat_wings")
                    }
                }
                else -> Unit
            }

            // Nitrates drop from ALL monsters scaled by strength tier
            when (type.tier) {
                MonsterTier.WEAK -> {
                    nitrateWeakKills += 1
                    if (nitrateWeakKills >= nitrateWeakTarget) {
                        nitrateWeakKills = 0
                        nitrateWeakTarget = Random.nextInt(1, 3)
                        drops.add("drop_nitrate_low")
                    }
                }
                MonsterTier.MEDIUM -> {
                    nitrateMedKills += 1
                    if (nitrateMedKills >= 5) {
                        nitrateMedKills = 0
                        drops.add("drop_nitrate_med")
                    }
                }
                MonsterTier.STRONG, MonsterTier.BOSS -> {
                    nitrateStrongKills += 1
                    if (nitrateStrongKills >= 10) {
                        nitrateStrongKills = 0
                        drops.add("drop_nitrate_rare")
                    }
                }
            }
            saveDropCountersLocked()
            return drops
        }
    }

    override fun onGoldLooted(amount: Int, droppedRarity: ItemRarity?) {
        viewModelScope.launch {
            val hero = _activeHero.value ?: return@launch
            val updated = hero.copy(gold = hero.gold + amount)
            if (droppedRarity != null) {
                val pick: ItemTemplate? = if (droppedRarity == ItemRarity.LEGENDARY) {
                    val regularLegendaries = GameCatalog.itemTemplates.filter {
                        it.rarity == ItemRarity.LEGENDARY && it.id != "wpn_tenebra"
                    }
                    if (Random.nextFloat() < 0.20f) {
                        GameCatalog.itemById("wpn_tenebra") ?: regularLegendaries.randomOrNull()
                    } else {
                        regularLegendaries.randomOrNull()
                    }
                } else {
                    GameCatalog.itemTemplates.filter { it.rarity == droppedRarity }.randomOrNull()
                }
                if (pick != null) {
                    val added = repository.addItemFromTemplate(hero.id, HeroClass.fromId(hero.heroClassId), pick)
                    val inv = repository.getInventoryOnce(hero.id)
                    _inventory.value = inv
                    when {
                        pick.id == "wpn_tenebra" -> {
                            audio.playLevelUp()
                            showToast("سقوط نادر جداً! حصلت على ${added.nameAr}!")
                        }
                        droppedRarity == ItemRarity.LEGENDARY -> {
                            audio.playLevelUp()
                            showToast("سقوط أسطوري! حصلت على ${added.nameAr}!")
                        }
                        droppedRarity == ItemRarity.RARE -> showToast("غنيمة نادرة: ${added.nameAr}!")
                        else -> showToast("غنيمة عادية: ${added.nameAr}")
                    }
                    commitHeroUpdate(updated, inv)
                } else {
                    commitHeroUpdate(updated)
                }
            } else {
                commitHeroUpdate(updated)
            }
        }
    }

    override fun onZonePortalEntered(portal: PortalDef) {
        travelToZone(portal.targetZone, portal.spawnX, portal.spawnZ)
    }

    override fun onShowToast(message: String) {
        showToast(message)
    }

    override fun onHerbCollected(herbId: String) {
        val hero = _activeHero.value ?: return
        val def = AlchemyCatalog.herbById(herbId) ?: return
        viewModelScope.launch {
            val inv = repository.adjustHerbStack(hero.id, def, 1)
            _inventory.value = inv
            showToast("تم جمع +1 ${def.nameAr}")
        }
    }

    override fun onMaterialDropped(dropId: String) {
        val hero = _activeHero.value ?: return
        val def = AlchemyCatalog.dropById(dropId) ?: return
        viewModelScope.launch {
            val inv = repository.adjustMaterialStack(hero.id, def, 1)
            _inventory.value = inv
            when (def.rarity) {
                ItemRarity.EPIC, ItemRarity.LEGENDARY -> {
                    audio.playLevelUp()
                    showToast("إسقاط نادر! +1 ${def.nameAr}")
                }
                ItemRarity.RARE -> showToast("إسقاط متوسط: +1 ${def.nameAr}!")
                else -> showToast("تم جمع +1 ${def.nameAr}")
            }
        }
    }

    override fun onCrystalMined(crystalId: String) {
        val hero = _activeHero.value ?: return
        val def = MiningAndSmithingCatalog.crystalById(crystalId) ?: return
        viewModelScope.launch {
            val inv = repository.adjustGenericMaterialStack(
                heroId = hero.id,
                itemId = def.id,
                nameAr = def.nameAr,
                rarity = def.rarity,
                sellValue = def.sellValue,
                delta = 1
            )
            _inventory.value = inv
            audio.playGold()
            val leveledUp = addCraftSkillXp(CraftSkillId.MINING, def.xpReward)
            if (leveledUp) {
                val newLvl = _craftSkills.value[CraftSkillId.MINING]?.level ?: 1
                showToast("مبروك! +1 ${def.nameAr} وارتقى مستوى التعدين إلى $newLvl")
            } else {
                showToast("تم تعدين +1 ${def.nameAr} (+${def.xpReward} خبرة تعدين)")
            }
        }
    }

    // --- Farming System ---

    private fun loadFarmPlotsForHero(heroId: Long) {
        val nowMs = System.currentTimeMillis()
        val loaded = FarmCatalog.plotCoords.mapIndexed { idx, (px, pz) ->
            val prefix = "h${heroId}_p${idx}_"
            val stageName = farmPrefs.getString("${prefix}stage", FarmPlotStage.EMPTY.name)
            val rawStage = runCatching { FarmPlotStage.valueOf(stageName ?: FarmPlotStage.EMPTY.name) }
                .getOrDefault(FarmPlotStage.EMPTY)
            val cropId = farmPrefs.getString("${prefix}crop", null)?.takeIf { FarmCatalog.cropById(it) != null }
            val plantedAtMs = farmPrefs.getLong("${prefix}atMs", 0L)
            val slot = FarmPlotSlot(
                index = idx,
                x = px,
                z = pz,
                stage = if ((rawStage == FarmPlotStage.GROWING || rawStage == FarmPlotStage.READY) && cropId == null) {
                    FarmPlotStage.TILLED
                } else rawStage,
                cropId = if (rawStage == FarmPlotStage.GROWING || rawStage == FarmPlotStage.READY) cropId else null,
                plantedAtMs = if (rawStage == FarmPlotStage.GROWING || rawStage == FarmPlotStage.READY) plantedAtMs else 0L
            )
            if (slot.stage == FarmPlotStage.GROWING && slot.remainingSec(nowMs) <= 0L) {
                slot.copy(stage = FarmPlotStage.READY)
            } else slot
        }
        simulation.setFarmPlots(loaded)
    }

    private fun persistFarmPlot(heroId: Long, plotIndex: Int, stage: FarmPlotStage, cropId: String?, plantedAtMs: Long) {
        val prefix = "h${heroId}_p${plotIndex}_"
        farmPrefs.edit()
            .putString("${prefix}stage", stage.name)
            .apply {
                if (cropId != null) putString("${prefix}crop", cropId) else remove("${prefix}crop")
            }
            .putLong("${prefix}atMs", plantedAtMs)
            .apply()
    }

    fun tillFarmPlot() {
        simulation.tillFarmPlot()
    }

    fun plantSeed(seedId: String) {
        val crop = FarmCatalog.cropBySeedId(seedId) ?: return
        val farmingLvl = _craftSkills.value[CraftSkillId.FARMING]?.level ?: 1
        if (farmingLvl < crop.requiredFarmingLevel) {
            showToast("يتطلب مستوى زراعة ${crop.requiredFarmingLevel} لزراعة ${crop.nameAr}")
            return
        }
        val have = _inventory.value.firstOrNull { it.slotId == MATERIAL_SLOT_ID && it.templateId == seedId }?.atkBonus ?: 0
        if (have <= 0) {
            showToast("لا تملك ${crop.seedNameAr}! اشترها من تاجر البذور")
            return
        }
        simulation.plantSeedOnFarmPlot(seedId)
    }

    fun harvestFarmPlot() {
        simulation.harvestFarmPlot()
    }

    fun buySeed(seedId: String, quantity: Int = 1) {
        val hero = _activeHero.value ?: return
        val crop = FarmCatalog.cropBySeedId(seedId) ?: return
        val farmingLvl = _craftSkills.value[CraftSkillId.FARMING]?.level ?: 1
        if (farmingLvl < crop.requiredFarmingLevel) {
            showToast("افتح ${crop.seedNameAr} عند مستوى زراعة ${crop.requiredFarmingLevel}")
            return
        }
        val qty = quantity.coerceAtLeast(1)
        val totalCost = crop.seedCost * qty
        if (hero.gold < totalCost) {
            showToast("تحتاج إلى $totalCost ذهب لشراء $qty× ${crop.seedNameAr}")
            return
        }
        viewModelScope.launch {
            val inv = repository.adjustGenericMaterialStack(
                heroId = hero.id,
                itemId = crop.seedId,
                nameAr = crop.seedNameAr,
                rarity = crop.rarity,
                sellValue = (crop.seedCost / 2).coerceAtLeast(1),
                delta = qty
            )
            _inventory.value = inv
            val updated = hero.copy(gold = hero.gold - totalCost)
            audio.playGold()
            commitHeroUpdate(updated, inv)
            showToast("تم شراء $qty× ${crop.seedNameAr}")
        }
    }

    fun sellFarmCrop(cropId: String, sellAll: Boolean = true) {
        val hero = _activeHero.value ?: return
        val crop = FarmCatalog.cropById(cropId) ?: return
        val have = _inventory.value.firstOrNull { it.slotId == MATERIAL_SLOT_ID && it.templateId == cropId }?.atkBonus ?: 0
        if (have <= 0) {
            showToast("لا تملك ${crop.nameAr} للبيع")
            return
        }
        val qty = if (sellAll) have else 1
        val earned = qty * crop.cropSellValue
        viewModelScope.launch {
            val inv = repository.adjustGenericMaterialStack(
                heroId = hero.id,
                itemId = crop.id,
                nameAr = crop.nameAr,
                rarity = crop.rarity,
                sellValue = crop.cropSellValue,
                delta = -qty
            )
            _inventory.value = inv
            val updated = hero.copy(gold = hero.gold + earned)
            audio.playGold()
            commitHeroUpdate(updated, inv)
            showToast("تم بيع $qty× ${crop.nameAr} مقابل $earned ذهب")
        }
    }

    private fun farmLevelUpMessage(newLevel: Int): String {
        val unlocked = FarmCatalog.crops.firstOrNull { it.requiredFarmingLevel == newLevel }
        return if (unlocked != null) {
            "مبروك! ارتقى مستوى الزراعة إلى $newLevel • فُتحت ${unlocked.seedNameAr}!"
        } else {
            "مبروك! ارتقى مستوى الزراعة إلى $newLevel"
        }
    }

    override fun onFarmPlotTilled(plotIndex: Int) {
        val hero = _activeHero.value ?: return
        persistFarmPlot(hero.id, plotIndex, FarmPlotStage.TILLED, null, 0L)
        val leveledUp = addCraftSkillXp(CraftSkillId.FARMING, FarmCatalog.TILL_XP)
        if (leveledUp) {
            val newLvl = _craftSkills.value[CraftSkillId.FARMING]?.level ?: 1
            showToast(farmLevelUpMessage(newLvl))
        } else {
            showToast("تم حرث المربع (+${FarmCatalog.TILL_XP} خبرة زراعة)")
        }
    }

    override fun onFarmPlotPlanted(plotIndex: Int, cropId: String) {
        val hero = _activeHero.value ?: return
        val crop = FarmCatalog.cropById(cropId) ?: return
        val nowMs = System.currentTimeMillis()
        persistFarmPlot(hero.id, plotIndex, FarmPlotStage.GROWING, crop.id, nowMs)
        viewModelScope.launch {
            val inv = repository.adjustGenericMaterialStack(
                heroId = hero.id,
                itemId = crop.seedId,
                nameAr = crop.seedNameAr,
                rarity = crop.rarity,
                sellValue = (crop.seedCost / 2).coerceAtLeast(1),
                delta = -1
            )
            _inventory.value = inv
            val leveledUp = addCraftSkillXp(CraftSkillId.FARMING, FarmCatalog.PLANT_XP)
            if (leveledUp) {
                val newLvl = _craftSkills.value[CraftSkillId.FARMING]?.level ?: 1
                showToast(farmLevelUpMessage(newLvl))
            } else {
                showToast("تمت زراعة ${crop.nameAr} (+${FarmCatalog.PLANT_XP} خبرة زراعة)")
            }
        }
    }

    override fun onFarmPlotHarvested(plotIndex: Int, cropId: String) {
        val hero = _activeHero.value ?: return
        val crop = FarmCatalog.cropById(cropId) ?: return
        persistFarmPlot(hero.id, plotIndex, FarmPlotStage.TILLED, null, 0L)
        viewModelScope.launch {
            val inv = repository.adjustGenericMaterialStack(
                heroId = hero.id,
                itemId = crop.id,
                nameAr = crop.nameAr,
                rarity = crop.rarity,
                sellValue = crop.cropSellValue,
                delta = 1
            )
            _inventory.value = inv
            val leveledUp = addCraftSkillXp(CraftSkillId.FARMING, crop.harvestXp)
            if (leveledUp) {
                val newLvl = _craftSkills.value[CraftSkillId.FARMING]?.level ?: 1
                showToast(farmLevelUpMessage(newLvl))
            } else {
                showToast("تم حصاد +1 ${crop.nameAr} (+${crop.harvestXp} خبرة زراعة)")
            }
        }
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(2800L)
            _toastMessage.value = null
        }
    }

    override fun onCleared() {
        savePositionNow()
        audio.release()
        super.onCleared()
    }
}
