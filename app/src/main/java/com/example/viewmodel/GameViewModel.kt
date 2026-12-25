package com.example.viewmodel

import android.app.Application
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
import com.example.game.EquipSlot
import com.example.game.GameCatalog
import com.example.game.GamePanel
import com.example.game.HeroClass
import com.example.game.HudSnapshot
import com.example.game.ItemRarity
import com.example.game.ItemTemplate
import com.example.game.MonsterType
import com.example.game.NpcRole
import com.example.game.PortalDef
import com.example.game.ZoneId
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
    val simulation = GameWorldSimulation(audio).also { it.callbacks = this }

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
        val zone = ZoneId.fromId(hero.currentZoneId)
        simulation.isPreviewMode = false
        simulation.isAutoHunt = false
        simulation.isMounted = false
        simulation.isMounted = false
        simulation.loadZone(zone, hero.posX, hero.posZ)
        _openPanel.value = GamePanel.NONE
        _screen.value = AppScreen.PLAYING

        heroJobs = viewModelScope.launch {
            val invList = repository.getInventoryOnce(hero.id)
            _inventory.value = invList
            val qList = repository.getQuestsOnce(hero.id)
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
        val weaponEnh = equipped.firstOrNull { it.slotId == EquipSlot.WEAPON.id }?.enhanceLevel ?: hero.weaponEnhancePlus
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

        val activeQuest = qList.firstOrNull { it.isAccepted && !it.isClaimed }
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
            activeQuestMonster = questMonster
        )
    }

    fun setPanel(panel: GamePanel) {
        _openPanel.value = if (_openPanel.value == panel) GamePanel.NONE else panel
    }

    fun closePanel() {
        _openPanel.value = GamePanel.NONE
    }

    fun interactWithNearbyNpc() {
        val role = _hudSnapshot.value.nearbyNpcRole ?: return
        _openPanel.value = when (role) {
            NpcRole.QUEST_GUIDE -> GamePanel.QUESTS
            NpcRole.BLACKSMITH -> GamePanel.SHOP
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

    fun useHpPotion() {
        val hero = _activeHero.value ?: return
        if (hero.potionHpCount <= 0) {
            showToast("لا توجد جرعات صحة! اشترِ المزيد من المتجر.")
            return
        }
        val maxHp = _stats.value.totalMaxHp
        if (hero.currentHp >= maxHp) return
        val heal = (maxHp * 0.45f).toInt().coerceAtLeast(60)
        val updated = hero.copy(
            currentHp = (hero.currentHp + heal).coerceAtMost(maxHp),
            potionHpCount = hero.potionHpCount - 1
        )
        audio.playHeal()
        simulation.triggerHealBurstVfx(heal, isMp = false)
        commitHeroUpdate(updated)
    }

    fun useMpPotion() {
        val hero = _activeHero.value ?: return
        if (hero.potionMpCount <= 0) {
            showToast("لا توجد جرعات طاقة!")
            return
        }
        val maxMp = _stats.value.totalMaxMp
        if (hero.currentMp >= maxMp) return
        val restore = (maxMp * 0.5f).toInt().coerceAtLeast(45)
        val updated = hero.copy(
            currentMp = (hero.currentMp + restore).coerceAtMost(maxMp),
            potionMpCount = hero.potionMpCount - 1
        )
        audio.playHeal()
        simulation.triggerHealBurstVfx(restore, isMp = true)
        commitHeroUpdate(updated)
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
            repository.sellItem(item)
            val inv = repository.getInventoryOnce(hero.id)
            _inventory.value = inv
            val updated = hero.copy(gold = hero.gold + item.value)
            commitHeroUpdate(updated)
            audio.playGold()
            showToast("تم البيع مقابل ${item.value} ذهب")
        }
    }

    fun buyPotion(isHp: Boolean) {
        val hero = _activeHero.value ?: return
        val price = 35
        if (hero.gold < price) {
            showToast("الذهب غير كافٍ!")
            return
        }
        val updated = if (isHp) {
            hero.copy(gold = hero.gold - price, potionHpCount = hero.potionHpCount + 3)
        } else {
            hero.copy(gold = hero.gold - price, potionMpCount = hero.potionMpCount + 3)
        }
        audio.playGold()
        commitHeroUpdate(updated)
        showToast(if (isHp) "حصلت على 3 جرعات صحة" else "حصلت على 3 جرعات طاقة")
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
        val hero = _activeHero.value ?: return
        val weapon = _inventory.value.firstOrNull { it.slotId == EquipSlot.WEAPON.id && it.isEquipped }
        if (weapon == null) {
            showToast("جهّز سلاحاً أولاً للتطوير!")
            return
        }
        if (weapon.enhanceLevel >= 10) {
            showToast("وصل سلاحك لأقصى تطوير +10!")
            return
        }
        val cost = GameCatalog.getEnhanceCost(weapon.enhanceLevel)
        if (hero.gold < cost) {
            showToast("تحتاج إلى $cost ذهب للتطوير!")
            return
        }
        viewModelScope.launch {
            val nextPlus = weapon.enhanceLevel + 1
            val updatedWeapon = weapon.copy(enhanceLevel = nextPlus)
            repository.updateItem(updatedWeapon)
            val inv = repository.getInventoryOnce(hero.id)
            _inventory.value = inv
            val updatedHero = hero.copy(gold = hero.gold - cost, weaponEnhancePlus = nextPlus)
            commitHeroUpdate(updatedHero)
            simulation.triggerEnhanceVfx()
            showToast("نجاح باهر! تم تطوير ${weapon.nameAr} إلى +$nextPlus")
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
            else -> 0f to 24f
        }
        simulation.isAutoHunt = false
        simulation.loadZone(zone, sx, sz)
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

    override fun onGoldLooted(amount: Int, hasBonusItem: Boolean) {
        viewModelScope.launch {
            val hero = _activeHero.value ?: return@launch
            var updated = hero.copy(gold = hero.gold + amount)
            if (hasBonusItem) {
                val pool = when (simulation.currentZone) {
                    ZoneId.ROMINA, ZoneId.SNOW_VILLAGE, ZoneId.WINTER_VILLAGE -> GameCatalog.itemTemplates.filter { it.rarity == ItemRarity.RARE }
                    ZoneId.EMERALD_FOREST -> GameCatalog.itemTemplates.filter { it.rarity == ItemRarity.RARE || it.rarity == ItemRarity.EPIC }
                    ZoneId.EMBER_CANYON, ZoneId.VOLCANO_ISLAND -> GameCatalog.itemTemplates.filter { it.rarity == ItemRarity.EPIC || it.rarity == ItemRarity.LEGENDARY }
                }
                val pick = pool[Random.nextInt(pool.size)]
                val added = repository.addItemFromTemplate(hero.id, HeroClass.fromId(hero.heroClassId), pick)
                val inv = repository.getInventoryOnce(hero.id)
                _inventory.value = inv
                showToast("غنيمة نادرة: ${added.nameAr}!")
                commitHeroUpdate(updated, inv)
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
