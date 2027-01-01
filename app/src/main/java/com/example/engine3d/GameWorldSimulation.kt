package com.example.engine3d

import com.example.game.ActiveBuff
import com.example.game.AlchemyCatalog
import com.example.game.FarmCatalog
import com.example.game.FarmPlotSlot
import com.example.game.FarmPlotStage
import com.example.game.GameCatalog
import com.example.game.HeroClass
import com.example.game.ItemRarity
import com.example.game.MinimapDot
import com.example.game.MiningAndSmithingCatalog
import com.example.game.MonsterType
import com.example.game.NpcDef
import com.example.game.PortalDef
import com.example.game.PotionDef
import com.example.game.PotionEffect
import com.example.game.ZoneId
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class MonsterEntity(
    val uid: Int,
    val type: MonsterType,
    val spawnX: Float,
    val spawnZ: Float,
    val level: Int = 1,
    val attack: Int = type.attack,
    val defense: Int = type.defense,
    val xpReward: Int = type.xpReward,
    val goldMin: Int = type.goldMin,
    val goldMax: Int = type.goldMax,
    var x: Float = spawnX,
    var z: Float = spawnZ,
    var yaw: Float = 0f,
    var hp: Int = type.maxHp,
    var maxHp: Int = type.maxHp,
    var alive: Boolean = true,
    var provoked: Boolean = false,
    var respawnTimer: Float = 0f,
    var attackCooldown: Float = 0f,
    var patrolTimer: Float = Random.nextFloat() * 4f,
    var patrolTargetX: Float = spawnX,
    var patrolTargetZ: Float = spawnZ,
    var hitFlash: Float = 0f,
    var animPhase: Float = Random.nextFloat() * 6.28f,
    var isMoving: Boolean = false,
    var attackAnim: Float = 0f,
    var hitAnim: Float = 0f,
    var deathAnim: Float = 0f,
    var screamAnim: Float = 0f,
    var hasScreamed: Boolean = false,
    var attackClipName: String = "attack",
    var attackIndex: Int = 0,
    var runTime: Float = Random.nextFloat() * 0.8f,
    val dungeonFloor: Int = 0
)

class ProjectileEntity(
    var x: Float,
    var y: Float,
    var z: Float,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val targetUid: Int,
    val damage: Int,
    val isCrit: Boolean,
    val isEnemy: Boolean,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val isArrow: Boolean,
    var life: Float = 2.0f
)

class LootDropEntity(
    val uid: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    val goldAmount: Int,
    val hasItemDrop: Boolean,
    val isRare: Boolean,
    val droppedRarity: ItemRarity? = null,
    val dropMaterialId: String? = null,
    val labelAr: String = "",
    var life: Float = 45f,
    var bobPhase: Float = Random.nextFloat() * 6.28f
)

class ParticleEntity(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var size: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    var life: Float,
    val maxLife: Float
)

class ShockwaveRing(
    val x: Float,
    val y: Float,
    val z: Float,
    var radius: Float,
    val maxRadius: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    var life: Float,
    val maxLife: Float
)

class WorldFloatingPopup(
    val id: Int,
    val text: String,
    var worldX: Float,
    var worldY: Float,
    var worldZ: Float,
    val color: Long,
    val isCrit: Boolean,
    var life: Float = 1.15f,
    val maxLife: Float = 1.15f
)

class ZoneProp(
    val kind: PropKind,
    val x: Float,
    val y: Float,
    val z: Float,
    val yaw: Float,
    val scale: Float
)

enum class PropKind {
    OAK_TREE,
    PINE_TREE,
    PALM_TREE,
    BIRCH_TREE,
    MAPLE_TREE,
    BUSH,
    GRASS_TUFT,
    COTTAGE,
    MONUMENT,
    LAMP_POST,
    ROCK,
    CRYSTAL,
    VOLCANIC_ARCH,
    FLOWER,
    PROP_CRATE,
    PROP_BARREL,
    PROP_BARREL_DARK,
    PROP_CAMPFIRE,
    PROP_COOKING_SPIT,
    PROP_BUCKET,
    PROP_TUB,
    PROP_TROUGH,
    PROP_STOOL,
    PROP_SACK_OPEN,
    PROP_SACK_TIED,
    PROP_FIREWOOD,
    PROP_FENCE_SNOW,
    PROP_PICKET_SNOW,
    NATURE_FERN,
    NATURE_HOSTA,
    NATURE_SUCCULENT,
    NATURE_REED,
    NATURE_MUSHROOM,
    NATURE_MUSHROOM_LAVENDER
}

class WorldHerbNode(
    val uid: Int,
    val herbId: String,
    val nameAr: String,
    val x: Float,
    val z: Float,
    var available: Boolean = true,
    var respawnTimer: Float = 0f
)

class WorldCrystalNode(
    val uid: Int,
    val crystalId: String,
    val nameAr: String,
    val requiredLevel: Int,
    val x: Float,
    val z: Float,
    var available: Boolean = true,
    var respawnTimer: Float = 0f
)

interface SimulationCallbacks {
    fun onMonsterKilled(type: MonsterType, goldEarned: Int, xpEarned: Int, droppedItem: Boolean)
    fun onHeroDamaged(newHp: Int, isDead: Boolean)
    fun onMpUsed(newMp: Int)
    fun onGoldLooted(amount: Int, droppedRarity: ItemRarity?)
    fun onZonePortalEntered(portal: PortalDef)
    fun onShowToast(message: String)
    fun onHerbCollected(herbId: String) {}
    fun onCrystalMined(crystalId: String) {}
    fun onMaterialDropped(dropId: String) {}
    fun onFarmPlotTilled(plotIndex: Int) {}
    fun onFarmPlotPlanted(plotIndex: Int, cropId: String) {}
    fun onFarmPlotHarvested(plotIndex: Int, cropId: String) {}
}

/**
 * Thread-safe 3D RPG world simulation running inside the render loop with fixed clamped dt.
 */
class GameWorldSimulation(private val audio: GameAudio) {
    @Volatile var callbacks: SimulationCallbacks? = null
    @Volatile var lootDropResolver: ((MonsterType) -> ItemRarity?)? = null
    @Volatile var monsterMaterialDropsResolver: ((MonsterType) -> List<String>)? = null

    val lock = Any()

    // Hero state (mirrored from ViewModel / Room save)
    var heroClass: HeroClass = HeroClass.FIGHTER
    var heroLevel: Int = 1
    var heroHp: Int = 220
    var heroMaxHp: Int = 220
    var heroMp: Int = 90
    var heroMaxMp: Int = 90
    var heroAtk: Int = 26
    var heroDef: Int = 12
    var weaponEnhancePlus: Int = 0
    @Volatile var equippedWeaponId: String = "wpn_starter"
    var skillLevels: IntArray = intArrayOf(1, 1, 1)

    var currentZone: ZoneId = ZoneId.ROMINA
    var heroX: Float = 0f
    var heroZ: Float = 2f
    var heroYaw: Float = 180f // faces village monument & plaza on start
    var heroWalkCycle: Float = 0f
    var heroMoving: Boolean = false
    var heroAttackAnim: Float = 0f
    var heroSpinAnim: Float = 0f
    var heroHitFlash: Float = 0f
    var heroDead: Boolean = false

    // Camera orbit angles (user can drag to rotate around hero!)
    var cameraYaw: Float = 0f
    var cameraPitch: Float = 0.42f
    var cameraDistance: Float = 13.5f

    // Player inputs
    @Volatile var moveInputX: Float = 0f
    @Volatile var moveInputY: Float = 0f
    @Volatile var isAutoHunt: Boolean = false
    @Volatile var isMounted: Boolean = false
    var horseGallopPhase: Float = 0f
    @Volatile var isPickaxeEquipped: Boolean = false
    @Volatile var isMining: Boolean = false
    @Volatile var miningHitsDone: Int = 0
    @Volatile var miningHitsTotal: Int = 0
    private var miningTargetUid: Int = -1
    private var miningStrikeTimer: Float = 0f
    private val caveMonsterDeadUntilMs = HashMap<String, Long>()

    private fun caveMonsterKey(zone: ZoneId, type: MonsterType, x: Float, z: Float): String =
        "${zone.id}_${type.id}_${(x * 2f).toInt()}_${(z * 2f).toInt()}"

    private fun cancelMining() {
        isMining = false
        miningTargetUid = -1
        miningHitsDone = 0
        miningHitsTotal = 0
        miningStrikeTimer = 0f
    }
    @Volatile var isPreviewMode: Boolean = true // rotates camera around village when on main menu!

    // Combat timers
    var basicAttackCooldown: Float = 0f
    var skillCooldowns: FloatArray = floatArrayOf(0f, 0f, 0f)
    var selectedMonsterUid: Int = -1
    var activeQuestMonsterId: String? = null

    // World entities
    val monsters = ArrayList<MonsterEntity>()
    val npcs = ArrayList<NpcDef>()
    val portals = ArrayList<PortalDef>()
    val props = ArrayList<ZoneProp>()
    val projectiles = ArrayList<ProjectileEntity>()
    val lootDrops = ArrayList<LootDropEntity>()
    val particles = ArrayList<ParticleEntity>()
    val shockwaves = ArrayList<ShockwaveRing>()
    val popups = ArrayList<WorldFloatingPopup>()
    val herbNodes = ArrayList<WorldHerbNode>()
    val crystalNodes = ArrayList<WorldCrystalNode>()

    // Active Alchemy Potion Buffs & Poison state
    var strBuffPct: Int = 0
    var strBuffTimer: Float = 0f
    var strBuffTotal: Float = 0f
    var agiBuffPct: Int = 0
    var agiBuffTimer: Float = 0f
    var agiBuffTotal: Float = 0f
    var sklBuffPct: Int = 0
    var sklBuffTimer: Float = 0f
    var sklBuffTotal: Float = 0f
    var antidoteImmunityTimer: Float = 0f
    var antidoteImmunityTotal: Float = 0f
    var poisonTimer: Float = 0f
    private var poisonTickTimer: Float = 0f

    private var nextUid = 1
    private var nextPopupId = 1
    private var regenTimer = 0f
    private var lastStepHalfCycle = 0
    var elapsedTime = 0f

    var currentDungeonFloor: Int = 1
    private val spawnedDungeonFloorBosses = HashSet<Int>()
    var nearbyNpc: NpcDef? = null
    var nearbyPortal: PortalDef? = null
    var nearbyHerb: WorldHerbNode? = null
    var nearbyCrystal: WorldCrystalNode? = null
    var nearbyLoot: LootDropEntity? = null
    val farmPlots: MutableList<FarmPlotSlot> = FarmCatalog.plotCoords.mapIndexed { idx, (px, pz) ->
        FarmPlotSlot(index = idx, x = px, z = pz)
    }.toMutableList()
    var nearbyFarmPlot: FarmPlotSlot? = null
    private val tmpCollisionPos = FloatArray(2)

    init {
        loadZone(ZoneId.ROMINA, 0f, 4f)
    }

    fun syncHeroStats(
        heroClass: HeroClass,
        level: Int,
        hp: Int,
        maxHp: Int,
        mp: Int,
        maxMp: Int,
        atk: Int,
        def: Int,
        weaponPlus: Int,
        s1: Int,
        s2: Int,
        s3: Int,
        activeQuestMonster: String?,
        equippedWeaponId: String = "wpn_starter"
    ) {
        synchronized(lock) {
            this.heroClass = heroClass
            this.heroLevel = level
            this.heroHp = hp.coerceIn(0, maxHp)
            this.heroMaxHp = maxHp.coerceAtLeast(1)
            this.heroMp = mp.coerceIn(0, maxMp)
            this.heroMaxMp = maxMp.coerceAtLeast(1)
            this.heroAtk = atk
            this.heroDef = def
            this.weaponEnhancePlus = weaponPlus
            this.equippedWeaponId = equippedWeaponId
            this.skillLevels[0] = s1
            this.skillLevels[1] = s2
            this.skillLevels[2] = s3
            this.heroDead = hp <= 0
            this.activeQuestMonsterId = activeQuestMonster
        }
    }

    fun loadZone(zone: ZoneId, spawnX: Float, spawnZ: Float) {
        synchronized(lock) {
            currentZone = zone
            heroX = spawnX
            heroZ = spawnZ
            currentDungeonFloor = if (zone == ZoneId.ROMINA_DUNGEON) RominaDungeonLayout.floorAtZ(spawnZ) else 1
            selectedMonsterUid = -1
            projectiles.clear()
            lootDrops.clear()
            particles.clear()
            shockwaves.clear()
            popups.clear()
            monsters.clear()
            props.clear()

            npcs.clear()
            npcs.addAll(GameCatalog.getZoneNpcs(zone))
            portals.clear()
            portals.addAll(GameCatalog.getZonePortals(zone))
            herbNodes.clear()
            nearbyHerb = null
            crystalNodes.clear()
            nearbyCrystal = null
            nearbyLoot = null
            spawnedDungeonFloorBosses.clear()

            populateProps(zone)
            populateMonsters(zone)
            populateHerbNodes(zone)
            populateCrystalNodes(zone)
        }
    }

    private fun populateHerbNodes(zone: ZoneId) {
        val (herbA, herbB) = AlchemyCatalog.herbsForZone(zone)
        val spots: List<Pair<Float, Float>> = when (zone) {
            ZoneId.ROMINA -> listOf(
                -15f to 14f, -8f to 21f, 8f to 20f, 16f to 12f, -21f to -4f,
                19f to -2f, -18f to -19f, 15f to -19f, -10f to 10f, 11f to 8f
            )
            ZoneId.EMERALD_FOREST -> listOf(
                -12f to 15f, 11f to 14f, -18f to 4f, 17f to 3f, -11f to -14f,
                12f to -15f, -6f to -24f, 8f to -22f, -16f to -22f, 16f to -22f
            )
            ZoneId.EMBER_CANYON -> listOf(
                -13f to 16f, 12f to 16f, -19f to 4f, 19f to 4f, -14f to -8f,
                14f to -8f, -16f to -18f, 16f to -18f, -8f to 10f, 8f to 10f
            )
            ZoneId.SNOW_VILLAGE -> listOf(
                -10f to 14f, 10f to 14f, -15f to 2f, 15f to 2f, -12f to -10f,
                12f to -10f, -8f to -15f, 8f to -15f, -6f to 6f, 6f to 6f
            )
            ZoneId.WINTER_VILLAGE -> listOf(
                -11f to 12f, 10f to 12f, -14f to 2f, 14f to 2f, -10f to -8f,
                11f to -8f, -6f to -14f, 8f to -14f, 6f to 6f, 12f to -2f
            )
            ZoneId.VOLCANO_ISLAND -> listOf(
                -14f to 6f, -8f to -4f, 6f to -10f, 12f to -4f, 16f to 10f,
                8f to 16f, -2f to 14f, 12f to 18f, 4f to 4f, -10f to -14f
            )
            ZoneId.EMERALD_CASTLE -> listOf(
                -12f to 14f, 12f to 14f, -14f to 4f, 14f to 4f, -10f to -6f,
                10f to -6f, -12f to -16f, 12f to -16f, -6f to 22f, 6f to 22f
            )
            ZoneId.ROMINA_DUNGEON -> listOf(
                -4.5f to -6f, 4.5f to -6f,
                -5.0f to -24f, 5.0f to -24f,
                -5.0f to -42f, 5.0f to -42f,
                -5.0f to -60f, 5.0f to -60f,
                -5.0f to -78f, 5.0f to -78f
            )
            ZoneId.ICE_CAVE -> listOf(
                -9.5f to 10.5f, 9.5f to 10.5f,
                -15.5f to 2.0f, 15.5f to 2.0f,
                -14.0f to -8.0f, 14.0f to -8.0f,
                -9.0f to -15.5f, 9.0f to -15.5f,
                -5.0f to -18.5f, 5.0f to -18.5f
            )
            ZoneId.EMERALD_CAVE -> listOf(
                -8.5f to 12.5f, 8.5f to 12.5f,
                -14.5f to 3.5f, 14.5f to 3.5f,
                -13.5f to -6.5f, 13.5f to -6.5f,
                -8.8f to -14.5f, 8.8f to -14.5f,
                -4.8f to -18.0f, 4.8f to -18.0f
            )
            ZoneId.FARM -> listOf(
                -11.5f to 8.5f, 11.5f to 8.5f,
                -12.5f to 1.5f, 12.5f to 1.5f
            )
        }
        spots.forEachIndexed { idx, (x, z) ->
            val h = if (idx % 2 == 0) herbA else herbB
            herbNodes.add(WorldHerbNode(uid = nextUid++, herbId = h.id, nameAr = h.nameAr, x = x, z = z))
        }
    }

    private fun populateCrystalNodes(zone: ZoneId) {
        // Minerals & crystals spawn ONLY inside caves/dungeons (collected with an equipped Pickaxe)
        if (!zone.isCave) return
        if (zone == ZoneId.ICE_CAVE) {
            val crystals = MiningAndSmithingCatalog.iceCaveVeinCrystals()
            val spots = listOf(
                -13.8f to 10.2f, 13.8f to 10.2f,
                -17.8f to 1.8f, 17.8f to 1.8f,
                -17.2f to -6.8f, 17.2f to -6.8f,
                -12.6f to -14.8f, 12.6f to -14.8f,
                -6.8f to -19.2f, 6.8f to -19.2f,
                -9.2f to 13.2f, 9.2f to 13.2f,
                -14.5f to -1.5f, 14.5f to -1.5f
            )
            spots.forEachIndexed { idx, (x, z) ->
                val crys = crystals[idx % crystals.size]
                crystalNodes.add(
                    WorldCrystalNode(
                        uid = nextUid++,
                        crystalId = crys.id,
                        nameAr = crys.nameAr,
                        requiredLevel = crys.requiredMiningLevel,
                        x = x,
                        z = z
                    )
                )
            }
            return
        }
        if (zone == ZoneId.EMERALD_CAVE) {
            val minerals = MiningAndSmithingCatalog.emeraldCaveVeinCrystals()
            val spots = listOf(
                -12.8f to 11.8f, 12.8f to 11.8f,
                -16.8f to 6.0f, 16.8f to 6.0f,
                -18.0f to -0.5f, 18.0f to -0.5f,
                -16.8f to -7.8f, 16.8f to -7.8f,
                -13.5f to -14.2f, 13.5f to -14.2f,
                -8.0f to -18.5f, 8.0f to -18.5f,
                -4.2f to -10.5f, 4.2f to -10.5f,
                -7.2f to 12.8f, 7.2f to 12.8f
            )
            spots.forEachIndexed { idx, (x, z) ->
                val crys = minerals[idx % minerals.size]
                crystalNodes.add(
                    WorldCrystalNode(
                        uid = nextUid++,
                        crystalId = crys.id,
                        nameAr = crys.nameAr,
                        requiredLevel = crys.requiredMiningLevel,
                        x = x,
                        z = z
                    )
                )
            }
            return
        }
        RominaDungeonLayout.floors.forEach { fl ->
            val (crysA, crysB) = MiningAndSmithingCatalog.crystalsForCaveFloor(fl.number)
            val leftX = fl.xMinM + 2.4f
            val rightX = fl.xMaxM - 2.4f
            val cz = fl.centerZM
            crystalNodes.add(
                WorldCrystalNode(
                    uid = nextUid++,
                    crystalId = crysA.id,
                    nameAr = crysA.nameAr,
                    requiredLevel = crysA.requiredMiningLevel,
                    x = leftX,
                    z = cz
                )
            )
            crystalNodes.add(
                WorldCrystalNode(
                    uid = nextUid++,
                    crystalId = crysB.id,
                    nameAr = crysB.nameAr,
                    requiredLevel = crysB.requiredMiningLevel,
                    x = rightX,
                    z = cz
                )
            )
        }
    }

    private fun populateProps(zone: ZoneId) {
        fun addProp(kind: PropKind, x: Float, z: Float, yaw: Float = 0f, scale: Float = 1f) {
            val y = TerrainMath.getHeight(zone, x, z)
            props.add(ZoneProp(kind, x, y, z, yaw, scale))
        }

        when (zone) {
            ZoneId.ROMINA -> {
                // Iconic Golden Sun-Crystal Fountain Plaza centerpiece
                addProp(PropKind.MONUMENT, 0f, -9f, 0f, 1.0f)
                // Cozy blue-roofed medieval cottages flanking plaza
                addProp(PropKind.COTTAGE, -12.5f, -7.5f, 52f, 1.0f)
                addProp(PropKind.COTTAGE, 12.5f, -7.5f, -52f, 1.0f)
                addProp(PropKind.COTTAGE, -11.5f, 7.5f, 120f, 0.95f)
                addProp(PropKind.COTTAGE, 11.5f, 7.5f, -120f, 0.95f)
                // Warm street lamp posts around plaza
                addProp(PropKind.LAMP_POST, -4.5f, -13f, 20f, 1f)
                addProp(PropKind.LAMP_POST, 4.5f, -13f, -20f, 1f)
                addProp(PropKind.LAMP_POST, -6.5f, 0.5f, 90f, 1f)
                addProp(PropKind.LAMP_POST, 6.5f, 0.5f, -90f, 1f)
                // Medieval village decoration clusters (non-blocking, cozy RPG ambiance)
                // Blacksmith corner near Rami (6.0, -4.5)
                addProp(PropKind.PROP_CRATE, 7.6f, -5.0f, 18f, 1.55f)
                addProp(PropKind.PROP_BARREL, 8.2f, -3.9f, 40f, 1.70f)
                addProp(PropKind.PROP_BARREL_DARK, 7.3f, -3.2f, -25f, 1.65f)
                addProp(PropKind.PROP_BUCKET, 6.8f, -5.8f, 12f, 1.80f)
                addProp(PropKind.PROP_FIREWOOD, 8.6f, -6.1f, 35f, 1.75f)
                addProp(PropKind.PROP_TROUGH, 9.6f, -4.6f, 52f, 1.45f)
                // Quest guide corner near Lyla (-5.5, -5.0)
                addProp(PropKind.PROP_CRATE, -7.2f, -4.7f, -16f, 1.55f)
                addProp(PropKind.PROP_SACK_OPEN, -6.6f, -3.5f, 28f, 1.85f)
                addProp(PropKind.PROP_SACK_TIED, -7.4f, -3.2f, -35f, 1.85f)
                addProp(PropKind.PROP_BARREL, -8.1f, -5.5f, 10f, 1.70f)
                addProp(PropKind.PROP_STOOL, -6.4f, -5.9f, 40f, 1.65f)
                // Cozy campfire & cooking nook by lower-left cottage
                addProp(PropKind.PROP_CAMPFIRE, -7.8f, 5.2f, 0f, 1.85f)
                addProp(PropKind.PROP_COOKING_SPIT, -7.8f, 5.2f, 35f, 1.65f)
                addProp(PropKind.PROP_FIREWOOD, -9.0f, 4.1f, 22f, 1.80f)
                addProp(PropKind.PROP_STOOL, -6.6f, 4.5f, -50f, 1.65f)
                addProp(PropKind.PROP_BUCKET, -6.9f, 6.2f, 15f, 1.75f)
                // Market & wash nook by lower-right cottage
                addProp(PropKind.PROP_TUB, 7.6f, 5.2f, 0f, 1.85f)
                addProp(PropKind.PROP_BUCKET, 8.6f, 4.4f, 60f, 1.80f)
                addProp(PropKind.PROP_BARREL, 8.8f, 5.6f, 15f, 1.70f)
                addProp(PropKind.PROP_BARREL_DARK, 7.9f, 6.6f, -20f, 1.68f)
                addProp(PropKind.PROP_CRATE, 9.2f, 6.5f, 28f, 1.50f)
                addProp(PropKind.PROP_SACK_OPEN, 7.0f, 6.2f, 110f, 1.85f)
                addProp(PropKind.PROP_SACK_TIED, 6.6f, 5.4f, -18f, 1.80f)
                // Around central sun fountain (0, -9)
                addProp(PropKind.PROP_BUCKET, 3.8f, -7.1f, 24f, 1.75f)
                addProp(PropKind.PROP_TUB, -3.9f, -7.3f, 0f, 1.80f)
                addProp(PropKind.PROP_BARREL_DARK, 3.6f, -11.4f, 18f, 1.65f)
                addProp(PropKind.PROP_FIREWOOD, -9.8f, -6.4f, -38f, 1.75f)
                addProp(PropKind.PROP_TROUGH, 9.8f, -6.5f, -45f, 1.40f)
                // Iconic swaying palm trees using the user's uploaded PalmTree_Leaves.png texture!
                addProp(PropKind.PALM_TREE, -7.8f, -13.5f, 25f, 1.15f)
                addProp(PropKind.PALM_TREE, 7.8f, -13.5f, 160f, 1.12f)
                addProp(PropKind.PALM_TREE, -8.5f, 13.0f, 80f, 1.08f)
                addProp(PropKind.PALM_TREE, 8.8f, 13.2f, 240f, 1.10f)
                addProp(PropKind.PALM_TREE, 18.5f, -9.0f, 300f, 1.22f)
                addProp(PropKind.PALM_TREE, -18.5f, 12.5f, 115f, 1.18f)
                // Lush meadow oak, pine, golden birch & autumn maple trees ringing the hunting fields
                val ring = Random(42)
                for (i in 0 until 44) {
                    val a = (i / 44f) * 2f * PI.toFloat() + ring.nextFloat() * 0.1f
                    val dist = 19f + ring.nextFloat() * 28f
                    val x = cos(a) * dist
                    val z = sin(a) * dist
                    // Keep roads and portals clear
                    if (kotlin.math.abs(x) < 4.5f && z < -8f && z > -35f) continue
                    if (kotlin.math.abs(x) < 5.5f && z > 10f && z < 34f) continue
                    if (sqrt((x - 30f) * (x - 30f) + (z + 14f) * (z + 14f)) < 6.5f) continue
                    if (sqrt((x + 22f) * (x + 22f) + (z - 16f) * (z - 16f)) < 6.8f) continue
                    val kind = when (i % 5) {
                        0 -> PropKind.PINE_TREE
                        1 -> PropKind.BIRCH_TREE
                        2 -> PropKind.MAPLE_TREE
                        else -> PropKind.OAK_TREE
                    }
                    addProp(kind, x, z, ring.nextFloat() * 360f, 0.92f + ring.nextFloat() * 0.42f)
                }
                // Accent Birch & Maple framing Romina village plaza
                addProp(PropKind.BIRCH_TREE, -15.5f, -2.5f, 35f, 1.12f)
                addProp(PropKind.MAPLE_TREE, 15.5f, -2.0f, 145f, 1.08f)
                addProp(PropKind.MAPLE_TREE, -14.8f, 14.2f, 210f, 1.05f)
                addProp(PropKind.BIRCH_TREE, 15.2f, 13.5f, 80f, 1.10f)

                // Low bushes tucking around cottages and paths
                for (i in 0 until 20) {
                    val a = ring.nextFloat() * 2f * PI.toFloat()
                    val dist = 10.5f + ring.nextFloat() * 26f
                    val bx = cos(a) * dist
                    val bz = sin(a) * dist
                    if (kotlin.math.abs(bx) < 3.6f && bz < -5f && bz > -30f) continue
                    if (sqrt((bx + 22f) * (bx + 22f) + (bz - 16f) * (bz - 16f)) < 6.2f) continue
                    addProp(PropKind.BUSH, bx, bz, ring.nextFloat() * 360f, 0.9f + ring.nextFloat() * 0.5f)
                }
                // Colorful wildflowers from existing & uploaded low-poly flora pack
                for (i in 0 until 46) {
                    val a = ring.nextFloat() * 2f * PI.toFloat()
                    val dist = 8.5f + ring.nextFloat() * 29f
                    val fx = cos(a) * dist
                    val fz = sin(a) * dist
                    if (sqrt((fx + 22f) * (fx + 22f) + (fz - 16f) * (fz - 16f)) < 5.6f) continue
                    addProp(PropKind.FLOWER, fx, fz, ring.nextFloat() * 360f, 0.92f + ring.nextFloat() * 0.48f)
                }
                // Swaying grass tufts across Romina meadows
                for (i in 0 until 48) {
                    val a = ring.nextFloat() * 2f * PI.toFloat()
                    val dist = 8.0f + ring.nextFloat() * 32f
                    val gx = cos(a) * dist
                    val gz = sin(a) * dist
                    if (sqrt(gx * gx + (gz + 9f) * (gz + 9f)) < 7.8f) continue
                    if (sqrt((gx + 22f) * (gx + 22f) + (gz - 16f) * (gz - 16f)) < 5.6f) continue
                    addProp(PropKind.GRASS_TUFT, gx, gz, ring.nextFloat() * 360f, 0.85f + ring.nextFloat() * 0.55f)
                }
                // Low-poly granite & river boulders
                for (i in 0 until 12) {
                    val a = ring.nextFloat() * 2f * PI.toFloat()
                    val dist = 20f + ring.nextFloat() * 26f
                    val rx = cos(a) * dist
                    val rz = sin(a) * dist
                    if (sqrt((rx + 22f) * (rx + 22f) + (rz - 16f) * (rz - 16f)) < 6.5f) continue
                    addProp(PropKind.ROCK, rx, rz, ring.nextFloat() * 360f, 0.85f + ring.nextFloat() * 0.85f)
                }
                // Ferns, hostas, reeds & woodland mushrooms around outer meadow and tree ring
                for (i in 0 until 14) {
                    val a = ring.nextFloat() * 2f * PI.toFloat()
                    val dist = 13.5f + ring.nextFloat() * 25f
                    val px = cos(a) * dist
                    val pz = sin(a) * dist
                    if (kotlin.math.abs(px) < 4.2f && pz < -6f && pz > -34f) continue
                    addProp(PropKind.NATURE_FERN, px, pz, ring.nextFloat() * 360f, 0.90f + ring.nextFloat() * 0.45f)
                }
                for (i in 0 until 10) {
                    val a = ring.nextFloat() * 2f * PI.toFloat()
                    val dist = 12.5f + ring.nextFloat() * 23f
                    val px = cos(a) * dist
                    val pz = sin(a) * dist
                    if (kotlin.math.abs(px) < 4.2f && pz < -6f && pz > -34f) continue
                    addProp(PropKind.NATURE_HOSTA, px, pz, ring.nextFloat() * 360f, 0.85f + ring.nextFloat() * 0.40f)
                }
                for (i in 0 until 10) {
                    val a = ring.nextFloat() * 2f * PI.toFloat()
                    val dist = 18.0f + ring.nextFloat() * 22f
                    val px = cos(a) * dist
                    val pz = sin(a) * dist
                    if (kotlin.math.abs(px) < 4.2f && pz < -6f && pz > -34f) continue
                    addProp(PropKind.NATURE_REED, px, pz, ring.nextFloat() * 360f, 0.95f + ring.nextFloat() * 0.45f)
                }
                for (i in 0 until 20) {
                    val a = ring.nextFloat() * 2f * PI.toFloat()
                    val dist = 14.0f + ring.nextFloat() * 26f
                    val px = cos(a) * dist
                    val pz = sin(a) * dist
                    if (kotlin.math.abs(px) < 4.2f && pz < -6f && pz > -34f) continue
                    addProp(PropKind.NATURE_MUSHROOM, px, pz, ring.nextFloat() * 360f, 0.85f + ring.nextFloat() * 0.48f)
                }
            }
            ZoneId.EMERALD_FOREST -> {
                val r = Random(99)
                for (i in 0 until 52) {
                    val a = (i / 52f) * 2f * PI.toFloat() + r.nextFloat() * 0.12f
                    val dist = 12f + r.nextFloat() * 36f
                    val x = cos(a) * dist
                    val z = sin(a) * dist
                    if (kotlin.math.abs(x) < 5.0f && z in -33f..28f) continue
                    if (sqrt((x - 22f) * (x - 22f) + (z + 14f) * (z + 14f)) < 6.5f) continue
                    if (sqrt((x + 22f) * (x + 22f) + (z + 12f) * (z + 12f)) < 7.0f) continue
                    val kind = when (i % 6) {
                        0 -> PropKind.OAK_TREE
                        1 -> PropKind.BIRCH_TREE
                        2 -> PropKind.MAPLE_TREE
                        else -> PropKind.PINE_TREE
                    }
                    addProp(kind, x, z, r.nextFloat() * 360f, 1.08f + r.nextFloat() * 0.55f)
                }
                for (i in 0 until 26) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 7.5f + r.nextFloat() * 30f
                    addProp(PropKind.BUSH, cos(a) * dist, sin(a) * dist, r.nextFloat() * 360f, 0.95f + r.nextFloat() * 0.6f)
                }
                for (i in 0 until 44) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 5.5f + r.nextFloat() * 30f
                    addProp(PropKind.GRASS_TUFT, cos(a) * dist, sin(a) * dist, r.nextFloat() * 360f, 0.9f + r.nextFloat() * 0.6f)
                }
                for (i in 0 until 36) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 6.5f + r.nextFloat() * 29f
                    addProp(PropKind.FLOWER, cos(a) * dist, sin(a) * dist, r.nextFloat() * 360f, 0.96f + r.nextFloat() * 0.48f)
                }
                for (i in 0 until 10) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 16f + r.nextFloat() * 24f
                    addProp(PropKind.ROCK, cos(a) * dist, sin(a) * dist, r.nextFloat() * 360f, 0.9f + r.nextFloat() * 0.8f)
                }
                for (i in 0 until 16) {
                    val a = (i / 16f) * 2f * PI.toFloat()
                    val dist = 9f + (i % 3) * 10f
                    addProp(PropKind.CRYSTAL, cos(a) * dist, sin(a) * dist, r.nextFloat() * 360f, 0.9f + r.nextFloat() * 0.5f)
                }
                // Lush woodland floor: ferns, hostas, reeds, classic & glowing lavender mushrooms
                for (i in 0 until 18) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 7.5f + r.nextFloat() * 29f
                    addProp(PropKind.NATURE_FERN, cos(a) * dist, sin(a) * dist, r.nextFloat() * 360f, 0.95f + r.nextFloat() * 0.55f)
                }
                for (i in 0 until 12) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 8.0f + r.nextFloat() * 28f
                    addProp(PropKind.NATURE_HOSTA, cos(a) * dist, sin(a) * dist, r.nextFloat() * 360f, 0.90f + r.nextFloat() * 0.45f)
                }
                for (i in 0 until 12) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 11.0f + r.nextFloat() * 26f
                    addProp(PropKind.NATURE_REED, cos(a) * dist, sin(a) * dist, r.nextFloat() * 360f, 1.0f + r.nextFloat() * 0.50f)
                }
                for (i in 0 until 24) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 8.0f + r.nextFloat() * 28f
                    addProp(PropKind.NATURE_MUSHROOM, cos(a) * dist, sin(a) * dist, r.nextFloat() * 360f, 0.88f + r.nextFloat() * 0.52f)
                }
                for (i in 0 until 12) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 9.0f + r.nextFloat() * 26f
                    addProp(PropKind.NATURE_MUSHROOM_LAVENDER, cos(a) * dist, sin(a) * dist, r.nextFloat() * 360f, 0.95f + r.nextFloat() * 0.55f)
                }
                addProp(PropKind.LAMP_POST, -3.6f, 20f, 90f, 1f)
                addProp(PropKind.LAMP_POST, 3.6f, 20f, -90f, 1f)
            }
            ZoneId.EMBER_CANYON -> {
                val r = Random(2026)
                addProp(PropKind.VOLCANIC_ARCH, 0f, 12f, 0f, 1.2f)
                addProp(PropKind.VOLCANIC_ARCH, -14f, -4f, 45f, 1.1f)
                addProp(PropKind.VOLCANIC_ARCH, 14f, -4f, -45f, 1.1f)
                // Dramatic crimson/orange maple trees ringing canyon entrance
                addProp(PropKind.MAPLE_TREE, -9.5f, 18.5f, 35f, 1.15f)
                addProp(PropKind.MAPLE_TREE, 9.5f, 18.5f, 160f, 1.12f)
                addProp(PropKind.MAPLE_TREE, -19.5f, 8.5f, 220f, 1.20f)
                addProp(PropKind.MAPLE_TREE, 19.5f, 8.5f, 75f, 1.18f)
                for (i in 0 until 28) {
                    val a = (i / 28f) * 2f * PI.toFloat() + r.nextFloat() * 0.18f
                    val dist = 17f + r.nextFloat() * 29f
                    val x = cos(a) * dist
                    val z = sin(a) * dist
                    if (z > 20f && kotlin.math.abs(x) < 7f) continue
                    addProp(PropKind.ROCK, x, z, r.nextFloat() * 360f, 1.35f + r.nextFloat() * 1.15f)
                }
                for (i in 0 until 10) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 15f + r.nextFloat() * 20f
                    addProp(PropKind.CRYSTAL, cos(a) * dist, sin(a) * dist, r.nextFloat() * 360f, 1.0f + r.nextFloat() * 0.4f)
                }
                // Arid canyon succulents & dry grass tufts around volcanic rocks
                for (i in 0 until 14) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 15.5f + r.nextFloat() * 25f
                    val sx = cos(a) * dist
                    val sz = sin(a) * dist
                    if (sz > 18f && kotlin.math.abs(sx) < 6.5f) continue
                    addProp(PropKind.NATURE_SUCCULENT, sx, sz, r.nextFloat() * 360f, 0.95f + r.nextFloat() * 0.55f)
                }
                for (i in 0 until 18) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 14.0f + r.nextFloat() * 26f
                    val gx = cos(a) * dist
                    val gz = sin(a) * dist
                    if (gz > 18f && kotlin.math.abs(gx) < 6.5f) continue
                    addProp(PropKind.GRASS_TUFT, gx, gz, r.nextFloat() * 360f, 0.95f + r.nextFloat() * 0.55f)
                }
            }
            ZoneId.SNOW_VILLAGE -> {
                // Uses the full imported Gingerbread Wonderland snowy village scene (snow_village.bin)
                // Cozy campfire gathering near village square (verified walkable coordinates)
                addProp(PropKind.PROP_CAMPFIRE, -4.6f, 11.4f, 0f, 1.90f)
                addProp(PropKind.PROP_COOKING_SPIT, -4.6f, 11.4f, 25f, 1.70f)
                addProp(PropKind.PROP_FIREWOOD, -5.8f, 10.6f, 38f, 1.85f)
                addProp(PropKind.PROP_STOOL, -3.6f, 11.9f, -40f, 1.65f)
                // Shop / trader corner near npc_snow_shop (3.2, 8.2)
                addProp(PropKind.PROP_CRATE, 4.9f, 8.5f, 16f, 1.60f)
                addProp(PropKind.PROP_BARREL, 5.7f, 7.6f, 30f, 1.72f)
                addProp(PropKind.PROP_BARREL_DARK, 4.8f, 7.0f, -18f, 1.68f)
                addProp(PropKind.PROP_SACK_OPEN, 4.3f, 9.5f, 45f, 1.85f)
                addProp(PropKind.PROP_SACK_TIED, 5.3f, 9.6f, -22f, 1.85f)
                addProp(PropKind.PROP_BUCKET, 6.1f, 8.9f, 10f, 1.80f)
                // Guide corner near npc_snow_guide (-3.2, 8.2)
                addProp(PropKind.PROP_BARREL, -5.4f, 7.8f, 12f, 1.70f)
                addProp(PropKind.PROP_CRATE, -6.2f, 7.0f, -28f, 1.55f)
                addProp(PropKind.PROP_TUB, -5.0f, 6.7f, 0f, 1.82f)
                addProp(PropKind.PROP_FIREWOOD, -6.8f, 8.4f, 65f, 1.80f)
                // Snowy wooden fences framing the plaza entrance
                addProp(PropKind.PROP_FENCE_SNOW, -5.8f, 14.2f, 90f, 1.80f)
                addProp(PropKind.PROP_PICKET_SNOW, -5.8f, 16.5f, 90f, 1.80f)
                addProp(PropKind.PROP_FENCE_SNOW, 5.8f, 14.2f, 90f, 1.80f)
                addProp(PropKind.PROP_PICKET_SNOW, 5.8f, 16.5f, 90f, 1.80f)
                // Side troughs & barrels
                addProp(PropKind.PROP_TROUGH, 7.0f, 3.0f, 15f, 1.45f)
                addProp(PropKind.PROP_TROUGH, -7.0f, 3.0f, -15f, 1.45f)
            }
            ZoneId.WINTER_VILLAGE -> {
                // Uses the full imported Low Poly Winter Village lakeside scene (winter_village.bin)
                // Warm campfire nook near npc_winter_watch (-4.5, 6.0)
                addProp(PropKind.PROP_CAMPFIRE, -2.2f, 3.5f, 0f, 1.90f)
                addProp(PropKind.PROP_COOKING_SPIT, -2.2f, 3.5f, -30f, 1.70f)
                addProp(PropKind.PROP_FIREWOOD, -3.4f, 2.7f, 45f, 1.80f)
                addProp(PropKind.PROP_STOOL, -1.6f, 4.4f, 35f, 1.65f)
                // Trader cluster near npc_winter_trader (-4.5, -4.0)
                addProp(PropKind.PROP_CRATE, -6.1f, -3.6f, 22f, 1.58f)
                addProp(PropKind.PROP_BARREL, -6.1f, -4.8f, -12f, 1.70f)
                addProp(PropKind.PROP_BARREL_DARK, -5.8f, -2.5f, 40f, 1.68f)
                addProp(PropKind.PROP_SACK_OPEN, -5.4f, -5.6f, 18f, 1.85f)
                addProp(PropKind.PROP_SACK_TIED, -6.2f, -5.8f, -35f, 1.82f)
                addProp(PropKind.PROP_BUCKET, -5.1f, -2.8f, 0f, 1.80f)
                addProp(PropKind.PROP_TUB, -6.2f, 7.2f, 0f, 1.80f)
                // Snowy fence accents & lakeside troughs
                addProp(PropKind.PROP_FENCE_SNOW, -5.5f, 13.0f, 90f, 1.80f)
                addProp(PropKind.PROP_PICKET_SNOW, 1.0f, 13.0f, 90f, 1.80f)
                addProp(PropKind.PROP_TROUGH, 1.6f, 2.5f, 85f, 1.45f)
                addProp(PropKind.PROP_FIREWOOD, 1.6f, -3.8f, -15f, 1.78f)
            }
            ZoneId.VOLCANO_ISLAND -> {
                // Uses the full imported Volcano Island scene (volcano_island.glb)
            }
            ZoneId.EMERALD_CASTLE -> {
                val r = Random(314)
                // Dense emerald forest framing the castle plateau outside walls & approach road
                for (i in 0 until 54) {
                    val a = (i / 54f) * 2f * PI.toFloat() + r.nextFloat() * 0.12f
                    val dist = 23f + r.nextFloat() * 24f
                    val x = cos(a) * dist
                    val z = sin(a) * dist
                    if (kotlin.math.abs(x) < 19.5f && z in -19.5f..19.5f) continue
                    if (kotlin.math.abs(x) < 5.8f && z in 14f..35f) continue
                    val kind = when (i % 6) {
                        0 -> PropKind.OAK_TREE
                        1 -> PropKind.BIRCH_TREE
                        2 -> PropKind.MAPLE_TREE
                        else -> PropKind.PINE_TREE
                    }
                    addProp(kind, x, z, r.nextFloat() * 360f, 1.05f + r.nextFloat() * 0.50f)
                }
                for (i in 0 until 24) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 21f + r.nextFloat() * 22f
                    val x = cos(a) * dist
                    val z = sin(a) * dist
                    if (kotlin.math.abs(x) < 19.5f && z in -19.5f..19.5f) continue
                    if (kotlin.math.abs(x) < 5.5f && z in 14f..34f) continue
                    addProp(PropKind.BUSH, x, z, r.nextFloat() * 360f, 0.95f + r.nextFloat() * 0.55f)
                }
                for (i in 0 until 32) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 20f + r.nextFloat() * 22f
                    val x = cos(a) * dist
                    val z = sin(a) * dist
                    if (kotlin.math.abs(x) < 19.5f && z in -19.5f..19.5f) continue
                    if (kotlin.math.abs(x) < 5.5f && z in 14f..34f) continue
                    addProp(PropKind.GRASS_TUFT, x, z, r.nextFloat() * 360f, 0.9f + r.nextFloat() * 0.55f)
                }
                for (i in 0 until 18) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 20f + r.nextFloat() * 20f
                    val x = cos(a) * dist
                    val z = sin(a) * dist
                    if (kotlin.math.abs(x) < 19.5f && z in -19.5f..19.5f) continue
                    if (kotlin.math.abs(x) < 5.5f && z in 14f..34f) continue
                    addProp(PropKind.FLOWER, x, z, r.nextFloat() * 360f, 1.0f + r.nextFloat() * 0.45f)
                }
                for (i in 0 until 12) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 22f + r.nextFloat() * 20f
                    val x = cos(a) * dist
                    val z = sin(a) * dist
                    if (kotlin.math.abs(x) < 19.5f && z in -19.5f..19.5f) continue
                    if (kotlin.math.abs(x) < 5.5f && z in 14f..34f) continue
                    addProp(PropKind.ROCK, x, z, r.nextFloat() * 360f, 0.95f + r.nextFloat() * 0.75f)
                }
                for (i in 0 until 14) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 20.5f + r.nextFloat() * 20f
                    val x = cos(a) * dist
                    val z = sin(a) * dist
                    if (kotlin.math.abs(x) < 19.5f && z in -19.5f..19.5f) continue
                    if (kotlin.math.abs(x) < 5.5f && z in 14f..34f) continue
                    addProp(PropKind.NATURE_FERN, x, z, r.nextFloat() * 360f, 0.95f + r.nextFloat() * 0.50f)
                }
                for (i in 0 until 14) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 21f + r.nextFloat() * 19f
                    val x = cos(a) * dist
                    val z = sin(a) * dist
                    if (kotlin.math.abs(x) < 19.5f && z in -19.5f..19.5f) continue
                    if (kotlin.math.abs(x) < 5.5f && z in 14f..34f) continue
                    addProp(PropKind.NATURE_MUSHROOM_LAVENDER, x, z, r.nextFloat() * 360f, 0.95f + r.nextFloat() * 0.50f)
                }
                for (i in 0 until 16) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 20.5f + r.nextFloat() * 21f
                    val x = cos(a) * dist
                    val z = sin(a) * dist
                    if (kotlin.math.abs(x) < 19.5f && z in -19.5f..19.5f) continue
                    if (kotlin.math.abs(x) < 5.5f && z in 14f..34f) continue
                    addProp(PropKind.NATURE_MUSHROOM, x, z, r.nextFloat() * 360f, 0.90f + r.nextFloat() * 0.48f)
                }
                // Warm lamp posts flanking the cobblestone approach road near spawn
                addProp(PropKind.LAMP_POST, -3.5f, 23f, 90f, 1f)
                addProp(PropKind.LAMP_POST, 3.5f, 23f, -90f, 1f)
            }
            ZoneId.ROMINA_DUNGEON -> {
                // Uses the continuous 7-floor Dungeon_Ruins GLB architecture rendered in GameRenderer
            }
            ZoneId.ICE_CAVE -> {
                // Uses the full LowPolyIceCave GLB cavern architecture rendered in GameRenderer
            }
            ZoneId.EMERALD_CAVE -> {
                // Uses the modular MinesPack GLB cavern & crystal veins rendered in GameRenderer
            }
            ZoneId.FARM -> {
                // Uses the Farm Harvest GLB farmstead & interactive 4x4 plot grid rendered in GameRenderer
            }
        }
    }

    private fun populateMonsters(zone: ZoneId) {
        fun spawn(
            type: MonsterType,
            x: Float,
            z: Float,
            dungeonFloor: Int = 0,
            levelRangeOverride: IntRange? = null
        ) {
            val range = levelRangeOverride ?: GameCatalog.getMonsterLevelRange(zone, type)
            val level = if (range.first == range.last) range.first else Random.nextInt(range.first, range.last + 1)
            val stats = GameCatalog.computeMonsterStats(type, level)
            val deadUntil = if (zone.isCave) caveMonsterDeadUntilMs[caveMonsterKey(zone, type, x, z)] ?: 0L else 0L
            val remainSec = ((deadUntil - System.currentTimeMillis()) / 1000f).coerceAtLeast(0f)
            val startAlive = remainSec <= 0f
            monsters.add(
                MonsterEntity(
                    uid = nextUid++,
                    type = type,
                    spawnX = x,
                    spawnZ = z,
                    level = level,
                    attack = stats.attack,
                    defense = stats.defense,
                    xpReward = stats.xpReward,
                    goldMin = stats.goldMin,
                    goldMax = stats.goldMax,
                    hp = if (startAlive) stats.maxHp else 0,
                    maxHp = stats.maxHp,
                    alive = startAlive,
                    respawnTimer = if (startAlive) 0f else remainSec,
                    dungeonFloor = dungeonFloor
                )
            )
        }
        when (zone) {
            ZoneId.ROMINA -> {
                // Friendly hunting fields surrounding the plaza
                spawn(MonsterType.SHROOM, -10f, 17f)
                spawn(MonsterType.SHROOM, -4f, 22f)
                spawn(MonsterType.SHROOM, 5f, 21f)
                spawn(MonsterType.SHROOM, 11f, 16f)
                spawn(MonsterType.SHROOM, -16f, 23f)

                spawn(MonsterType.SHROOM, -22f, 2f)
                spawn(MonsterType.SHROOM, -24f, -10f)
                spawn(MonsterType.SHROOM, 20f, 4f)
                spawn(MonsterType.SHROOM, 22f, 14f)

                spawn(MonsterType.WOLF, -14f, -24f)
                spawn(MonsterType.WOLF, 12f, -24f)
                spawn(MonsterType.WOLF, -26f, -22f)
                spawn(MonsterType.WOLF, 18f, -26f)
                spawn(MonsterType.WOLF, 8.5f, 12.5f)
                spawn(MonsterType.WOLF, -9.5f, 12.0f)
            }
            ZoneId.EMERALD_FOREST -> {
                spawn(MonsterType.IMP, -10f, 8f)
                spawn(MonsterType.IMP, 10f, 9f)
                spawn(MonsterType.IMP, -14f, -6f)
                spawn(MonsterType.IMP, 13f, -8f)
                spawn(MonsterType.IMP, 0f, -10f)
                spawn(MonsterType.EMBER_KNIGHT, -20f, 0f)
                spawn(MonsterType.EMBER_KNIGHT, 20f, 2f)
                spawn(MonsterType.SHROOM, -18f, -18f)
                spawn(MonsterType.SHROOM, 18f, -18f)
                // Forest Mini-Boss!
                spawn(MonsterType.TREANT, 0f, -20f)
            }
            ZoneId.EMBER_CANYON -> {
                spawn(MonsterType.MAGMA_HOUND, -12f, 8f)
                spawn(MonsterType.MAGMA_HOUND, 12f, 8f)
                spawn(MonsterType.MAGMA_HOUND, -18f, -2f)
                spawn(MonsterType.MAGMA_HOUND, 18f, -2f)
                spawn(MonsterType.VULKAROS, -10f, -12f)
                spawn(MonsterType.VULKAROS, 10f, -12f)
                spawn(MonsterType.VULKAROS, 0f, -2f)
                // Infernal Magma Hounds guarding the Dragon's Lair!
                spawn(MonsterType.MAGMA_HOUND, -7.5f, -17.5f)
                spawn(MonsterType.MAGMA_HOUND, 7.5f, -17.5f)
                spawn(MonsterType.MAGMA_HOUND, -11.5f, -24.5f)
                spawn(MonsterType.MAGMA_HOUND, 11.5f, -24.5f)
                // Iconic Crimson Dragon Boss in the volcanic center!
                spawn(MonsterType.DRAGON_BOSS, 0f, -20f)
            }
            ZoneId.SNOW_VILLAGE -> {
                spawn(MonsterType.ICE_MONSTER, 8f, 4f)
                spawn(MonsterType.ICE_MONSTER, -14f, 4f)
                spawn(MonsterType.ICE_MONSTER, 14f, 4f)
                spawn(MonsterType.ICE_MONSTER, -14f, -6f)
                spawn(MonsterType.ICE_MONSTER, 14f, -6f)
            }
            ZoneId.WINTER_VILLAGE -> {
                spawn(MonsterType.ICE_MONSTER, 8f, 4f)
                spawn(MonsterType.ICE_MONSTER, 12f, -2f)
                spawn(MonsterType.ICE_MONSTER, 10f, -14f)
                spawn(MonsterType.ICE_MONSTER, 0f, -10f)
            }
            ZoneId.VOLCANO_ISLAND -> {
                // Volcanic island branch guardians (shares Magma Hound & Vulkaros with Ember Canyon!)
                spawn(MonsterType.MAGMA_HOUND, -12f, 2f)
                spawn(MonsterType.MAGMA_HOUND, -6f, -12f)
                spawn(MonsterType.MAGMA_HOUND, 14f, -12f)
                spawn(MonsterType.VULKAROS, 8f, 22f)
                spawn(MonsterType.VULKAROS, 18f, 2f)
            }
            ZoneId.EMERALD_CASTLE -> {
                // Castle courtyard guards & central Treant boss
                spawn(MonsterType.EMBER_KNIGHT, -5.5f, 4.5f)
                spawn(MonsterType.EMBER_KNIGHT, 5.5f, 4.5f)
                spawn(MonsterType.EMBER_KNIGHT, -8.0f, -3.5f)
                spawn(MonsterType.EMBER_KNIGHT, 8.0f, -3.5f)
                spawn(MonsterType.IMP, -6.5f, 9.0f)
                spawn(MonsterType.IMP, 6.5f, 9.0f)
                spawn(MonsterType.IMP, 0f, 2.0f)
                spawn(MonsterType.TREANT, 0f, -7.0f)
            }
            ZoneId.ROMINA_DUNGEON -> {
                // Populate all 7 connected physical floors simultaneously (defeated monsters stay dead until exit)
                val f1 = RominaDungeonLayout.floorSpec(1)
                spawn(MonsterType.SHROOM, -2.5f, f1.centerZM + 1.5f, 1, 3..5)
                spawn(MonsterType.SHROOM, 2.5f, f1.centerZM + 1.5f, 1, 3..5)
                spawn(MonsterType.IMP, -4.5f, f1.centerZM - 2.6f, 1, 4..5)
                spawn(MonsterType.IMP, 0f, f1.centerZM - 2.4f, 1, 4..6)
                spawn(MonsterType.WOLF, 5.2f, f1.centerZM - 1.5f, 1, 4..6)

                val f2 = RominaDungeonLayout.floorSpec(2)
                spawn(MonsterType.IMP, -3.5f, f2.centerZM + 2.5f, 2, 6..7)
                spawn(MonsterType.WOLF, 3.5f, f2.centerZM + 2.2f, 2, 6..7)
                spawn(MonsterType.IMP, 0f, f2.centerZM - 2.0f, 2, 6..8)
                spawn(MonsterType.EMBER_KNIGHT, -5.5f, f2.centerZM - 2.5f, 2, 7..8)

                val f3 = RominaDungeonLayout.floorSpec(3)
                spawn(MonsterType.WOLF, -2.0f, f3.centerZM + 2.8f, 3, 8..9)
                spawn(MonsterType.IMP, 2.0f, f3.centerZM + 2.8f, 3, 8..9)
                spawn(MonsterType.IMP, 0f, f3.centerZM - 0.5f, 3, 8..10)
                spawn(MonsterType.EMBER_KNIGHT, -2.5f, f3.centerZM - 3.6f, 3, 9..10)
                spawn(MonsterType.EMBER_KNIGHT, 2.5f, f3.centerZM - 3.6f, 3, 9..10)

                val f4 = RominaDungeonLayout.floorSpec(4)
                // Checkpoint floor with mid-dungeon Merchant on South-West corner
                spawn(MonsterType.IMP, 1.5f, f4.centerZM + 1.8f, 4, 10..11)
                spawn(MonsterType.EMBER_KNIGHT, 5.5f, f4.centerZM - 2.0f, 4, 10..12)
                spawn(MonsterType.TREANT, 0f, f4.centerZM - 3.4f, 4, 12..12) // Mid-dungeon guardian

                val f5 = RominaDungeonLayout.floorSpec(5)
                spawn(MonsterType.WOLF, -4.2f, f5.centerZM + 2.8f, 5, 12..13)
                spawn(MonsterType.IMP, 4.2f, f5.centerZM + 2.8f, 5, 12..14)
                spawn(MonsterType.EMBER_KNIGHT, 0f, f5.centerZM, 5, 13..14)
                spawn(MonsterType.EMBER_KNIGHT, -3.5f, f5.centerZM - 3.6f, 5, 13..15)
                spawn(MonsterType.EMBER_KNIGHT, 3.5f, f5.centerZM - 3.6f, 5, 13..15)

                val f6 = RominaDungeonLayout.floorSpec(6)
                spawn(MonsterType.EMBER_KNIGHT, -1.5f, f6.centerZM + 2.8f, 6, 14..15)
                spawn(MonsterType.EMBER_KNIGHT, 1.5f, f6.centerZM + 2.8f, 6, 14..15)
                spawn(MonsterType.EMBER_KNIGHT, 0f, f6.centerZM - 0.8f, 6, 15..16)
                spawn(MonsterType.TREANT, 0f, f6.centerZM - 3.8f, 6, 16..16) // Gatekeeper guardian

                val f7 = RominaDungeonLayout.floorSpec(7)
                // Floor 7: Grand Boss Sanctum ("عرش الظلال") — wide open central arena ready for future bosses!
                spawn(MonsterType.EMBER_KNIGHT, -6.5f, f7.centerZM + 2.5f, 7, 16..17)
                spawn(MonsterType.EMBER_KNIGHT, 6.5f, f7.centerZM + 2.5f, 7, 16..17)
                spawn(MonsterType.EMBER_KNIGHT, -6.2f, f7.centerZM - 4.2f, 7, 16..17)
                spawn(MonsterType.EMBER_KNIGHT, 6.2f, f7.centerZM - 4.2f, 7, 16..17)
                spawn(MonsterType.TREANT, 0f, f7.centerZM - 1.2f, 7, 18..18)
            }
            ZoneId.ICE_CAVE -> {
                // Guardians patrolling around the frozen pond & northern crystal sanctum
                spawn(MonsterType.ICE_MONSTER, -8.2f, 7.6f)
                spawn(MonsterType.ICE_MONSTER, 8.2f, 7.6f)
                spawn(MonsterType.ICE_MONSTER, -10.5f, -3.2f)
                spawn(MonsterType.ICE_MONSTER, 10.5f, -3.2f)
                spawn(MonsterType.ICE_MONSTER, -6.2f, -12.6f)
                spawn(MonsterType.ICE_MONSTER, 6.2f, -12.6f)
                spawn(MonsterType.ICE_MONSTER, 0f, -16.8f)
            }
            ZoneId.EMERALD_CAVE -> {
                // Stone Golem guardians & shadow imps protecting the emerald mine veins
                spawn(MonsterType.STONE_GOLEM, -7.8f, 6.2f)
                spawn(MonsterType.STONE_GOLEM, 7.8f, 6.2f)
                spawn(MonsterType.IMP, -9.8f, -2.5f)
                spawn(MonsterType.IMP, 9.8f, -2.5f)
                spawn(MonsterType.STONE_GOLEM, -6.5f, -12.8f)
                spawn(MonsterType.STONE_GOLEM, 6.5f, -12.8f)
                spawn(MonsterType.STONE_GOLEM, 0f, -16.2f)
            }
            ZoneId.FARM -> {
                // Peaceful farmland sanctuary — no hostile monsters!
            }
        }
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        synchronized(lock) {
            elapsedTime += dt
            if (isPreviewMode) {
                cameraYaw += dt * 0.22f
                updateMonstersIdleOnly(dt)
                updateParticles(dt)
                return
            }

            // Cooldowns & animations (expressive ~0.48s attack arc so wind-up -> slash -> recovery reads clearly)
            if (basicAttackCooldown > 0f) basicAttackCooldown = (basicAttackCooldown - dt).coerceAtLeast(0f)
            for (i in 0..2) if (skillCooldowns[i] > 0f) skillCooldowns[i] = (skillCooldowns[i] - dt).coerceAtLeast(0f)
            if (heroAttackAnim > 0f) heroAttackAnim = (heroAttackAnim - dt * 2.15f).coerceAtLeast(0f)
            if (heroSpinAnim > 0f) heroSpinAnim = (heroSpinAnim - dt * 1.75f).coerceAtLeast(0f)
            if (heroHitFlash > 0f) heroHitFlash = (heroHitFlash - dt * 4.0f).coerceAtLeast(0f)

            // Passive HP/MP regen when out of combat
            if (!heroDead) {
                regenTimer += dt
                if (regenTimer >= 2.0f) {
                    regenTimer = 0f
                    var changed = false
                    if (heroMp < heroMaxMp) {
                        heroMp = (heroMp + (heroMaxMp * 0.05f).toInt().coerceAtLeast(4)).coerceAtMost(heroMaxMp)
                        changed = true
                    }
                    if (heroHp < heroMaxHp && monsters.none { it.alive && dist(it.x, it.z, heroX, heroZ) < 6f }) {
                        heroHp = (heroHp + (heroMaxHp * 0.03f).toInt().coerceAtLeast(4)).coerceAtMost(heroMaxHp)
                        changed = true
                    }
                    if (changed) {
                        callbacks?.onMpUsed(heroMp)
                        callbacks?.onHeroDamaged(heroHp, false)
                    }
                }
            }

            updateBuffsAndHerbs(dt)
            updateMining(dt)
            updateHeroMovement(dt)
            updateProximity()
            updateMonsters(dt)
            updateProjectiles(dt)
            updateLootDrops(dt)
            updateParticles(dt)
            updatePopups(dt)
        }
    }

    private fun updateBuffsAndHerbs(dt: Float) {
        if (strBuffTimer > 0f) {
            strBuffTimer = (strBuffTimer - dt).coerceAtLeast(0f)
            if (strBuffTimer <= 0f) strBuffPct = 0
        }
        if (agiBuffTimer > 0f) {
            agiBuffTimer = (agiBuffTimer - dt).coerceAtLeast(0f)
            if (agiBuffTimer <= 0f) agiBuffPct = 0
        }
        if (sklBuffTimer > 0f) {
            sklBuffTimer = (sklBuffTimer - dt).coerceAtLeast(0f)
            if (sklBuffTimer <= 0f) sklBuffPct = 0
        }
        if (antidoteImmunityTimer > 0f) {
            antidoteImmunityTimer = (antidoteImmunityTimer - dt).coerceAtLeast(0f)
        }
        if (!heroDead && poisonTimer > 0f) {
            poisonTimer = (poisonTimer - dt).coerceAtLeast(0f)
            poisonTickTimer += dt
            if (poisonTickTimer >= 1.8f) {
                poisonTickTimer = 0f
                val pDmg = (heroMaxHp * 0.035f).toInt().coerceAtLeast(4)
                damageHero(pDmg, isPoisonTick = true)
            }
        }
        for (h in herbNodes) {
            if (!h.available) {
                h.respawnTimer -= dt
                if (h.respawnTimer <= 0f) {
                    h.available = true
                }
            }
        }
        for (c in crystalNodes) {
            if (!c.available) {
                c.respawnTimer -= dt
                if (c.respawnTimer <= 0f) {
                    c.available = true
                }
            }
        }
    }

    private fun updateMonstersIdleOnly(dt: Float) {
        for (m in monsters) {
            if (!m.alive) continue
            m.animPhase += dt * 3.0f
            m.yaw += dt * 12f
        }
    }

    private fun updateHeroMovement(dt: Float) {
        if (heroDead) {
            heroMoving = false
            return
        }

        val inputLen = sqrt(moveInputX * moveInputX + moveInputY * moveInputY)
        var moveX = 0f
        var moveZ = 0f

        if (inputLen > 0.08f) {
            // Manual joystick overrides auto-hunt movement smoothly
            val normX = moveInputX / inputLen.coerceAtLeast(1f)
            val normY = moveInputY / inputLen.coerceAtLeast(1f)
            val sinC = sin(cameraYaw)
            val cosC = cos(cameraYaw)
            // Forward is (-sinC, -cosC) relative to camera orbiting behind player
            moveX = normX * cosC - normY * sinC
            moveZ = -normX * sinC - normY * cosC
        } else if (isAutoHunt) {
            val target = ensureValidTarget() ?: findNearestAliveMonster(45f)
            if (target != null) {
                selectedMonsterUid = target.uid
                val d = dist(heroX, heroZ, target.x, target.z)
                if (d > heroClass.attackRange * 0.85f) {
                    moveX = (target.x - heroX) / d
                    moveZ = (target.z - heroZ) / d
                } else {
                    // In range! Auto face & fire skills/attacks
                    heroYaw = Math.toDegrees(atan2((target.x - heroX).toDouble(), (target.z - heroZ).toDouble())).toFloat()
                    if (heroHp < heroMaxHp * 0.55f && skillCooldowns[2] <= 0f && heroMp >= 24 && (heroClass == HeroClass.CLERIC || basicAttackCooldown <= 0f)) {
                        triggerSkillInternal(2)
                    } else if (skillCooldowns[0] <= 0f && heroMp >= 18 && basicAttackCooldown <= 0f) {
                        triggerSkillInternal(0)
                    } else if (basicAttackCooldown <= 0f) {
                        triggerBasicAttackInternal()
                    }
                }
            }
        }

        val mLen = sqrt(moveX * moveX + moveZ * moveZ)
        if (mLen > 0.05f) {
            val agiMult = 1.0f + agiBuffPct / 100f
            val speed = heroClass.moveSpeed * (if (isMounted) 1.78f else 1.0f) * agiMult
            val nx = moveX / mLen
            val nz = moveZ / mLen
            heroX += nx * speed * dt
            heroZ += nz * speed * dt
            resolveWorldCollisions(heroX, heroZ, if (isMounted) 0.62f else 0.50f, tmpCollisionPos)
            heroX = tmpCollisionPos[0]
            heroZ = tmpCollisionPos[1]
            // Clamp to zone arena radius (Romina Dungeon uses exact per-floor & staircase walls)
            if (currentZone != ZoneId.ROMINA_DUNGEON) {
                val maxR = currentZone.worldRadius - 5f
                val r = sqrt(heroX * heroX + heroZ * heroZ)
                if (r > maxR) {
                    heroX = heroX / r * maxR
                    heroZ = heroZ / r * maxR
                }
            }
            heroYaw = Math.toDegrees(atan2(nx.toDouble(), nz.toDouble())).toFloat()
            heroWalkCycle += dt * (if (isMounted) 14f else 11f)
            if (isMounted) horseGallopPhase += dt * 13.5f
            heroMoving = true
            // Realistic footstep / hoof dust puffs on every stride!
            val halfCycle = (heroWalkCycle / PI.toFloat()).toInt()
            if (halfCycle != lastStepHalfCycle) {
                lastStepHalfCycle = halfCycle
                val hy = TerrainMath.getHeight(currentZone, heroX, heroZ) + 0.08f
                val dustR = when (currentZone) {
                    ZoneId.EMBER_CANYON, ZoneId.VOLCANO_ISLAND -> 0.52f
                    ZoneId.SNOW_VILLAGE, ZoneId.WINTER_VILLAGE, ZoneId.ICE_CAVE -> 0.90f
                    else -> 0.86f
                }
                val dustG = when (currentZone) {
                    ZoneId.EMBER_CANYON, ZoneId.VOLCANO_ISLAND -> 0.34f
                    ZoneId.SNOW_VILLAGE, ZoneId.WINTER_VILLAGE, ZoneId.ICE_CAVE -> 0.95f
                    else -> 0.82f
                }
                val dustB = when (currentZone) {
                    ZoneId.EMBER_CANYON, ZoneId.VOLCANO_ISLAND -> 0.28f
                    ZoneId.SNOW_VILLAGE, ZoneId.WINTER_VILLAGE, ZoneId.ICE_CAVE -> 1.00f
                    else -> 0.72f
                }
                val puffCnt = if (isMounted) 4 else 2
                spawnDustPuff(heroX - nx * (if (isMounted) 0.78f else 0.22f), hy, heroZ - nz * (if (isMounted) 0.78f else 0.22f), puffCnt, dustR, dustG, dustB)
            }
        } else {
            heroMoving = false
            if (isMounted) horseGallopPhase += dt * 2.2f
        }
    }

    fun toggleMount(): Boolean {
        synchronized(lock) {
            if (heroDead) return false
            isMounted = !isMounted
            val hy = TerrainMath.getHeight(currentZone, heroX, heroZ) + 0.15f
            if (isMounted) {
                spawnShockwave(heroX, hy, heroZ, 2.8f, 1.0f, 0.86f, 0.36f)
                spawnDustPuff(heroX, hy + 0.1f, heroZ, 10, 1.0f, 0.92f, 0.58f)
            } else {
                spawnDustPuff(heroX, hy + 0.05f, heroZ, 6, 0.86f, 0.82f, 0.72f)
            }
            return isMounted
        }
    }

    private fun updateProximity() {
        nearbyNpc = npcs.minByOrNull { dist(heroX, heroZ, it.x, it.z) }
            ?.takeIf { dist(heroX, heroZ, it.x, it.z) < 4.8f }
        nearbyPortal = portals.minByOrNull { dist(heroX, heroZ, it.x, it.z) }
            ?.takeIf { dist(heroX, heroZ, it.x, it.z) < 4.2f }
        nearbyHerb = herbNodes.filter { it.available }
            .minByOrNull { dist(heroX, heroZ, it.x, it.z) }
            ?.takeIf { dist(heroX, heroZ, it.x, it.z) < 3.4f }
        nearbyCrystal = crystalNodes.filter { it.available }
            .minByOrNull { dist(heroX, heroZ, it.x, it.z) }
            ?.takeIf { dist(heroX, heroZ, it.x, it.z) < 3.6f }
        nearbyLoot = lootDrops
            .minByOrNull { dist(heroX, heroZ, it.x, it.z) }
            ?.takeIf { dist(heroX, heroZ, it.x, it.z) < 4.5f }
        if (currentZone.isFarm) {
            val nowMs = System.currentTimeMillis()
            for (i in farmPlots.indices) {
                val p = farmPlots[i]
                if (p.stage == FarmPlotStage.GROWING && p.remainingSec(nowMs) <= 0L) {
                    farmPlots[i] = p.copy(stage = FarmPlotStage.READY)
                    val py = TerrainMath.getHeight(currentZone, p.x, p.z)
                    spawnBurst(p.x, py + 0.45f, p.z, 10, 1.0f, 0.90f, 0.30f)
                }
            }
            nearbyFarmPlot = farmPlots
                .minByOrNull { dist(heroX, heroZ, it.x, it.z) }
                ?.takeIf { dist(heroX, heroZ, it.x, it.z) < 2.2f }
        } else {
            nearbyFarmPlot = null
        }

        // Purely informational floor indicator as the player physically walks up/down the stairs
        if (currentZone == ZoneId.ROMINA_DUNGEON) {
            val newFloor = RominaDungeonLayout.floorAtZ(heroZ)
            if (newFloor != currentDungeonFloor) {
                currentDungeonFloor = newFloor
                val spec = RominaDungeonLayout.floorSpec(newFloor)
                callbacks?.onShowToast("الطابق $newFloor / 7 — ${spec.subtitleAr}")
            }
        }
    }

    fun collectLootDrop(targetUid: Int? = null): Boolean {
        val collected = synchronized(lock) {
            val drop = if (targetUid != null) {
                lootDrops.firstOrNull { it.uid == targetUid }
            } else {
                nearbyLoot ?: lootDrops.minByOrNull { dist(heroX, heroZ, it.x, it.z) }
            } ?: return@synchronized null

            val d = dist(heroX, heroZ, drop.x, drop.z)
            if (d > 7.5f) {
                callbacks?.onShowToast("اقترب أكثر لالتقاط الغنيمة!")
                return@synchronized null
            }
            lootDrops.remove(drop)
            if (nearbyLoot?.uid == drop.uid) nearbyLoot = null
            if (drop.dropMaterialId != null) {
                spawnPopup("+1 ${drop.labelAr}", drop.x, drop.y + 1.1f, drop.z, 0xFFFDE047, false)
            } else {
                spawnPopup("+${drop.goldAmount} ذهب", drop.x, drop.y + 1.1f, drop.z, 0xFFF5C451, false)
            }
            spawnBurst(drop.x, drop.y + 0.3f, drop.z, 10, 1.0f, 0.88f, 0.35f)
            drop
        } ?: return false

        audio.playGold()
        if (collected.dropMaterialId != null) {
            callbacks?.onMaterialDropped(collected.dropMaterialId)
        } else {
            callbacks?.onGoldLooted(collected.goldAmount, collected.droppedRarity)
        }
        return true
    }

    fun harvestNearbyHerb(): String? {
        val herbId = synchronized(lock) {
            val node = nearbyHerb ?: return@synchronized null
            if (!node.available) return@synchronized null
            node.available = false
            node.respawnTimer = 35f
            val hy = TerrainMath.getHeight(currentZone, node.x, node.z) + 0.5f
            spawnBurst(node.x, hy, node.z, 14, 0.35f, 1.0f, 0.52f)
            spawnPopup("+1 ${node.nameAr}", node.x, hy + 1.2f, node.z, 0xFF86EFAC, false)
            nearbyHerb = null
            node.herbId
        }
        if (herbId != null) {
            audio.playHeal()
            callbacks?.onHerbCollected(herbId)
        }
        return herbId
    }

    fun setFarmPlots(plots: List<FarmPlotSlot>) {
        synchronized(lock) {
            val nowMs = System.currentTimeMillis()
            for (p in plots) {
                if (p.index in farmPlots.indices) {
                    val stage = if (p.stage == FarmPlotStage.GROWING && p.remainingSec(nowMs) <= 0L) {
                        FarmPlotStage.READY
                    } else {
                        p.stage
                    }
                    farmPlots[p.index] = p.copy(stage = stage)
                }
            }
        }
    }

    fun tillFarmPlot(plotIndex: Int? = null): Boolean {
        val idx = synchronized(lock) {
            val target = if (plotIndex != null) farmPlots.getOrNull(plotIndex) else nearbyFarmPlot
            if (target == null || target.stage != FarmPlotStage.EMPTY) return@synchronized -1
            farmPlots[target.index] = target.copy(stage = FarmPlotStage.TILLED, cropId = null, plantedAtMs = 0L)
            nearbyFarmPlot = farmPlots[target.index]
            heroYaw = Math.toDegrees(atan2((target.x - heroX).toDouble(), (target.z - heroZ).toDouble())).toFloat()
            heroAttackAnim = 0.85f
            val py = TerrainMath.getHeight(currentZone, target.x, target.z) + 0.15f
            spawnDustPuff(target.x, py, target.z, 10, 0.54f, 0.36f, 0.20f)
            spawnPopup("تم الحرث! +${FarmCatalog.TILL_XP} زراعة", target.x, py + 1.0f, target.z, 0xFFFDE68A, false)
            target.index
        }
        if (idx >= 0) {
            audio.playSlash()
            callbacks?.onFarmPlotTilled(idx)
            return true
        }
        return false
    }

    fun plantSeedOnFarmPlot(seedId: String, plotIndex: Int? = null): Boolean {
        val crop = FarmCatalog.cropBySeedId(seedId) ?: return false
        val idx = synchronized(lock) {
            val target = if (plotIndex != null) farmPlots.getOrNull(plotIndex) else nearbyFarmPlot
            if (target == null || target.stage != FarmPlotStage.TILLED) return@synchronized -1
            val nowMs = System.currentTimeMillis()
            farmPlots[target.index] = target.copy(
                stage = FarmPlotStage.GROWING,
                cropId = crop.id,
                plantedAtMs = nowMs
            )
            nearbyFarmPlot = farmPlots[target.index]
            heroYaw = Math.toDegrees(atan2((target.x - heroX).toDouble(), (target.z - heroZ).toDouble())).toFloat()
            heroAttackAnim = 0.72f
            val py = TerrainMath.getHeight(currentZone, target.x, target.z) + 0.2f
            spawnBurst(target.x, py, target.z, 12, 0.45f, 0.96f, 0.42f)
            spawnPopup("زراعة ${crop.nameAr}!", target.x, py + 1.05f, target.z, 0xFF86EFAC, false)
            target.index
        }
        if (idx >= 0) {
            audio.playHeal()
            callbacks?.onFarmPlotPlanted(idx, crop.id)
            return true
        }
        return false
    }

    fun harvestFarmPlot(plotIndex: Int? = null): Boolean {
        val harvested = synchronized(lock) {
            val target = if (plotIndex != null) farmPlots.getOrNull(plotIndex) else nearbyFarmPlot
            if (target == null || target.stage != FarmPlotStage.READY) return@synchronized null
            val cropId = target.cropId ?: return@synchronized null
            val crop = FarmCatalog.cropById(cropId) ?: return@synchronized null
            farmPlots[target.index] = target.copy(stage = FarmPlotStage.TILLED, cropId = null, plantedAtMs = 0L)
            nearbyFarmPlot = farmPlots[target.index]
            heroYaw = Math.toDegrees(atan2((target.x - heroX).toDouble(), (target.z - heroZ).toDouble())).toFloat()
            heroAttackAnim = 0.8f
            val py = TerrainMath.getHeight(currentZone, target.x, target.z) + 0.35f
            spawnBurst(target.x, py, target.z, 16, 1.0f, 0.88f, 0.28f)
            spawnPopup("+1 ${crop.nameAr}!", target.x, py + 1.15f, target.z, 0xFFFACC15, false)
            target.index to cropId
        } ?: return false
        audio.playGold()
        callbacks?.onFarmPlotHarvested(harvested.first, harvested.second)
        return true
    }

    private fun emitMiningStrikeFx(node: WorldCrystalNode, hitNum: Int, totalHits: Int) {
        heroYaw = Math.toDegrees(atan2((node.x - heroX).toDouble(), (node.z - heroZ).toDouble())).toFloat()
        heroAttackAnim = 1.0f
        val cy = TerrainMath.getHeight(currentZone, node.x, node.z) + 0.45f
        val isOre = MiningAndSmithingCatalog.isOreId(node.crystalId)
        if (isOre) {
            spawnBurst(node.x, cy, node.z, 12, 1.0f, 0.80f, 0.28f)
        } else {
            spawnBurst(node.x, cy, node.z, 12, 0.35f, 0.92f, 1.0f)
        }
        audio.playSlash()
        spawnPopup("طرق $hitNum/$totalHits", node.x, cy + 1.05f, node.z, if (isOre) 0xFFFDE047 else 0xFF7DD3FC, false)
    }

    private fun updateMining(dt: Float) {
        if (!isMining) return
        if (heroDead || !isPickaxeEquipped) {
            cancelMining()
            return
        }
        val node = crystalNodes.firstOrNull { it.uid == miningTargetUid && it.available }
        if (node == null || dist(heroX, heroZ, node.x, node.z) > 4.2f) {
            cancelMining()
            return
        }
        miningStrikeTimer -= dt
        if (miningStrikeTimer > 0f) return

        miningHitsDone += 1
        if (miningHitsDone < miningHitsTotal) {
            emitMiningStrikeFx(node, miningHitsDone, miningHitsTotal)
            miningStrikeTimer = 0.52f
        } else {
            // Final strike: collect stone/ore & hide crystal for 60 seconds!
            val crystalId = node.crystalId
            val nodeName = node.nameAr
            val cy = TerrainMath.getHeight(currentZone, node.x, node.z) + 0.55f
            val isOre = MiningAndSmithingCatalog.isOreId(crystalId)
            heroYaw = Math.toDegrees(atan2((node.x - heroX).toDouble(), (node.z - heroZ).toDouble())).toFloat()
            heroAttackAnim = 1.0f
            node.available = false
            node.respawnTimer = 60f
            if (isOre) {
                spawnBurst(node.x, cy, node.z, 22, 1.0f, 0.82f, 0.28f)
            } else {
                spawnBurst(node.x, cy, node.z, 22, 0.30f, 0.94f, 1.0f)
            }
            spawnPopup("+1 $nodeName", node.x, cy + 1.25f, node.z, if (isOre) 0xFFFACC15 else 0xFF38BDF8, true)
            if (nearbyCrystal?.uid == node.uid) nearbyCrystal = null
            cancelMining()
            audio.playGold()
            callbacks?.onCrystalMined(crystalId)
        }
    }

    fun mineNearbyCrystal(miningLevel: Int, hasPickaxe: Boolean, isEquipped: Boolean = isPickaxeEquipped): String? {
        synchronized(lock) {
            val node = nearbyCrystal ?: return null
            if (!node.available) return null
            if (!hasPickaxe) {
                callbacks?.onShowToast("اشترِ فأس التعدين من الحداد (تبويب الأسلحة أو المستلزمات)!")
                return null
            }
            if (!isEquipped) {
                callbacks?.onShowToast("قم بتركيب فأس التعدين في يدك أولاً من الحقيبة!")
                return null
            }
            if (miningLevel < node.requiredLevel) {
                callbacks?.onShowToast("يتطلب مستوى التعدين ${node.requiredLevel} لجمع ${node.nameAr}")
                return null
            }
            if (isMining && miningTargetUid == node.uid) {
                return null
            }
            if (isMounted) isMounted = false
            val totalHits = MiningAndSmithingCatalog.hitsRequiredForMineral(node.crystalId)
            isMining = true
            miningTargetUid = node.uid
            miningHitsTotal = totalHits
            miningHitsDone = 1
            miningStrikeTimer = 0.52f
            emitMiningStrikeFx(node, 1, totalHits)
        }
        return null
    }

    fun applyPotionBuff(def: PotionDef) {
        synchronized(lock) {
            val hy = TerrainMath.getHeight(currentZone, heroX, heroZ) + 0.4f
            when (def.effect) {
                PotionEffect.STRENGTH -> {
                    strBuffPct = def.buffPct
                    strBuffTimer = def.durationSec
                    strBuffTotal = def.durationSec
                    spawnPopup("قوة +${def.buffPct}%", heroX, hy + 2.3f, heroZ, 0xFFFF9800, true)
                    spawnBurst(heroX, hy + 0.9f, heroZ, 16, 1.0f, 0.52f, 0.16f)
                }
                PotionEffect.AGILITY -> {
                    agiBuffPct = def.buffPct
                    agiBuffTimer = def.durationSec
                    agiBuffTotal = def.durationSec
                    spawnPopup("رشاقة +${def.buffPct}%", heroX, hy + 2.3f, heroZ, 0xFFFFEB3B, true)
                    spawnBurst(heroX, hy + 0.9f, heroZ, 16, 1.0f, 0.92f, 0.25f)
                }
                PotionEffect.SKILL -> {
                    sklBuffPct = def.buffPct
                    sklBuffTimer = def.durationSec
                    sklBuffTotal = def.durationSec
                    spawnPopup("مهارة +${def.buffPct}%", heroX, hy + 2.3f, heroZ, 0xFFD946EF, true)
                    spawnBurst(heroX, hy + 0.9f, heroZ, 16, 0.85f, 0.28f, 0.96f)
                }
                PotionEffect.ANTIDOTE -> {
                    poisonTimer = 0f
                    poisonTickTimer = 0f
                    antidoteImmunityTimer = def.durationSec
                    antidoteImmunityTotal = def.durationSec
                    if (def.restoreAmount > 0) {
                        heroHp = (heroHp + def.restoreAmount).coerceAtMost(heroMaxHp)
                    }
                    spawnPopup("تم تطهير السم!", heroX, hy + 2.3f, heroZ, 0xFF4ADE80, true)
                    spawnBurst(heroX, hy + 0.9f, heroZ, 18, 0.28f, 0.96f, 0.52f)
                }
                else -> {}
            }
        }
    }

    fun getActiveBuffsSnapshot(): List<ActiveBuff> {
        val list = ArrayList<ActiveBuff>(4)
        if (strBuffTimer > 0f) list.add(ActiveBuff(PotionEffect.STRENGTH, "قوة", strBuffPct, strBuffTimer, strBuffTotal))
        if (agiBuffTimer > 0f) list.add(ActiveBuff(PotionEffect.AGILITY, "رشاقة", agiBuffPct, agiBuffTimer, agiBuffTotal))
        if (sklBuffTimer > 0f) list.add(ActiveBuff(PotionEffect.SKILL, "مهارة", sklBuffPct, sklBuffTimer, sklBuffTotal))
        if (antidoteImmunityTimer > 0f) list.add(ActiveBuff(PotionEffect.ANTIDOTE, "مناعة", 0, antidoteImmunityTimer, antidoteImmunityTotal))
        return list
    }

    fun enterNearbyPortal() {
        val portal = synchronized(lock) { nearbyPortal } ?: return
        callbacks?.onZonePortalEntered(portal)
    }

    fun triggerBasicAttack() {
        synchronized(lock) {
            triggerBasicAttackInternal()
        }
    }

    private fun triggerBasicAttackInternal() {
        if (heroDead || basicAttackCooldown > 0f) return
        if (isMining) cancelMining()
        if (isMounted) isMounted = false
        val rangeLimit = heroClass.attackRange + 5f
        val target = ensureValidTarget(rangeLimit) ?: findNearestAliveMonster(rangeLimit)
        if (target != null) {
            selectedMonsterUid = target.uid
            val dx = target.x - heroX
            val dz = target.z - heroZ
            heroYaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
        }
        heroAttackAnim = 1.0f
        basicAttackCooldown = when (heroClass) {
            HeroClass.FIGHTER -> 0.50f
            HeroClass.HUNTER -> 0.50f
            HeroClass.CLERIC -> 0.55f
        }

        val hy = TerrainMath.getHeight(currentZone, heroX, heroZ) + 1.15f
        val (dmg, isCrit) = computeDamage(heroAtk, target?.defense ?: 0, 1.0f)

        when (heroClass) {
            HeroClass.FIGHTER -> {
                audio.playSlash()
                spawnShockwave(heroX, hy - 0.8f, heroZ, 2.8f, 1.0f, 0.80f, 0.25f)
                spawnBurst(heroX + sin(Math.toRadians(heroYaw.toDouble())).toFloat() * 1.4f, hy,
                    heroZ + cos(Math.toRadians(heroYaw.toDouble())).toFloat() * 1.4f, 8, 1f, 0.84f, 0.3f)
                if (target != null && dist(heroX, heroZ, target.x, target.z) <= heroClass.attackRange + 1.6f) {
                    applyDamageToMonster(target, dmg, isCrit)
                }
            }
            HeroClass.HUNTER -> {
                audio.playArrow()
                fireProjectile(target, dmg, isCrit, 0.45f, 1.0f, 0.45f, isArrow = true)
            }
            HeroClass.CLERIC -> {
                audio.playMagic()
                fireProjectile(target, dmg, isCrit, 0.28f, 0.88f, 1.0f, isArrow = false)
            }
        }
    }

    fun triggerSkill(skillIndex: Int) {
        synchronized(lock) {
            triggerSkillInternal(skillIndex)
        }
    }

    private fun triggerSkillInternal(skillIndex: Int) {
        if (heroDead || skillIndex !in 0..2) return
        if (isMining) cancelMining()
        val skill = GameCatalog.getSkillsForClass(heroClass)[skillIndex]
        if (skillCooldowns[skillIndex] > 0f) return
        if (skill.damageMultiplier > 0f && basicAttackCooldown > 0f) return
        if (heroMp < skill.mpCost) {
            callbacks?.onShowToast("الطاقة (MP) غير كافية!")
            return
        }
        if (isMounted) isMounted = false
        heroMp -= skill.mpCost
        callbacks?.onMpUsed(heroMp)
        val lvlBoost = 1f + (skillLevels[skillIndex] - 1) * 0.22f
        skillCooldowns[skillIndex] = skill.cooldownSec
        if (skill.damageMultiplier > 0f) {
            basicAttackCooldown = maxOf(basicAttackCooldown, 0.50f)
        }
        heroAttackAnim = 1.0f

        val hy = TerrainMath.getHeight(currentZone, heroX, heroZ) + 0.3f

        if (skill.isHeal) {
            audio.playHeal()
            val healAmt = (heroMaxHp * (if (heroClass == HeroClass.CLERIC) 0.45f else 0.28f) * lvlBoost).toInt()
            heroHp = (heroHp + healAmt).coerceAtMost(heroMaxHp)
            callbacks?.onHeroDamaged(heroHp, false)
            spawnPopup("+$healAmt شفاء", heroX, hy + 2.4f, heroZ, 0xFF4ADE80, false)
            spawnShockwave(heroX, hy, heroZ, 4.2f, 0.25f, 1.0f, 0.56f)
            spawnBurst(heroX, hy + 1.0f, heroZ, 18, 0.35f, 1.0f, 0.65f)
        }

        if (skill.damageMultiplier > 0f) {
            if (skill.isAoe) {
                heroSpinAnim = 1.0f
                if (heroClass == HeroClass.FIGHTER) audio.playSlash()
                else if (heroClass == HeroClass.HUNTER) audio.playArrow()
                else audio.playMagic()

                val rColor = when (heroClass) {
                    HeroClass.FIGHTER -> Triple(1.0f, 0.45f, 0.16f)
                    HeroClass.HUNTER -> Triple(0.35f, 1.0f, 0.45f)
                    HeroClass.CLERIC -> Triple(0.32f, 0.86f, 1.0f)
                }
                spawnShockwave(heroX, hy, heroZ, skill.range, rColor.first, rColor.second, rColor.third)
                spawnBurst(heroX, hy + 1.0f, heroZ, 26, rColor.first, rColor.second, rColor.third)

                val sklMult = 1f + sklBuffPct / 100f
                monsters.filter { it.alive && dist(heroX, heroZ, it.x, it.z) <= skill.range }.forEach { m ->
                    val (dmg, isCrit) = computeDamage(heroAtk, m.defense, skill.damageMultiplier * lvlBoost * sklMult)
                    applyDamageToMonster(m, dmg, isCrit)
                }
            } else {
                val rangeLimit = skill.range + 4f
                val target = ensureValidTarget(rangeLimit) ?: findNearestAliveMonster(rangeLimit)
                if (target != null) {
                    val sklMult = 1f + sklBuffPct / 100f
                    selectedMonsterUid = target.uid
                    heroYaw = Math.toDegrees(atan2((target.x - heroX).toDouble(), (target.z - heroZ).toDouble())).toFloat()
                    val (dmg, isCrit) = computeDamage(heroAtk, target.defense, skill.damageMultiplier * lvlBoost * sklMult)
                    if (heroClass == HeroClass.FIGHTER) {
                        audio.playSlash()
                        spawnShockwave(target.x, TerrainMath.getHeight(currentZone, target.x, target.z) + 0.3f, target.z, 3.2f, 1.0f, 0.38f, 0.14f)
                        applyDamageToMonster(target, dmg, isCrit)
                    } else {
                        if (heroClass == HeroClass.HUNTER) audio.playArrow() else audio.playMagic()
                        val isArrow = heroClass == HeroClass.HUNTER
                        fireProjectile(target, dmg, isCrit, if (isArrow) 0.35f else 0.2f, if (isArrow) 1f else 0.9f, if (isArrow) 0.8f else 1f, isArrow)
                    }
                }
            }
        }
    }

    fun triggerHealBurstVfx(amount: Int, isMp: Boolean = false) {
        synchronized(lock) {
            val hy = TerrainMath.getHeight(currentZone, heroX, heroZ) + 0.3f
            if (isMp) {
                spawnPopup("+$amount MP", heroX, hy + 2.3f, heroZ, 0xFF38D4F5, false)
                spawnBurst(heroX, hy + 1.0f, heroZ, 12, 0.28f, 0.84f, 1.0f)
            } else {
                spawnPopup("+$amount HP", heroX, hy + 2.3f, heroZ, 0xFF4ADE80, false)
                spawnBurst(heroX, hy + 1.0f, heroZ, 12, 0.32f, 1.0f, 0.56f)
            }
        }
    }

    fun triggerLevelUpVfx() {
        audio.playLevelUp()
        synchronized(lock) {
            val hy = TerrainMath.getHeight(currentZone, heroX, heroZ) + 0.2f
            spawnShockwave(heroX, hy, heroZ, 6.5f, 1.0f, 0.86f, 0.25f)
            spawnBurst(heroX, hy + 1.1f, heroZ, 34, 1.0f, 0.88f, 0.32f)
            spawnPopup("ارتقاء مستوى!", heroX, hy + 3.0f, heroZ, 0xFFFFDE7D, true)
        }
    }

    fun triggerEnhanceVfx() {
        audio.playEnhanceSuccess()
        synchronized(lock) {
            val hy = TerrainMath.getHeight(currentZone, heroX, heroZ) + 0.3f
            spawnShockwave(heroX, hy, heroZ, 4.5f, 0.35f, 0.92f, 1.0f)
            spawnBurst(heroX, hy + 1.3f, heroZ, 28, 1.0f, 0.85f, 0.25f)
        }
    }

    fun cycleTarget() {
        synchronized(lock) {
            val aliveNear = monsters.filter { it.alive && dist(heroX, heroZ, it.x, it.z) < 28f }
                .sortedBy { dist(heroX, heroZ, it.x, it.z) }
            if (aliveNear.isEmpty()) {
                selectedMonsterUid = -1
                return
            }
            val currentIdx = aliveNear.indexOfFirst { it.uid == selectedMonsterUid }
            selectedMonsterUid = aliveNear[(currentIdx + 1) % aliveNear.size].uid
        }
    }

    private fun fireProjectile(
        target: MonsterEntity?,
        dmg: Int,
        isCrit: Boolean,
        r: Float,
        g: Float,
        b: Float,
        isArrow: Boolean
    ) {
        val hy = TerrainMath.getHeight(currentZone, heroX, heroZ) + 1.2f
        val yawRad = Math.toRadians(heroYaw.toDouble())
        var dirX = sin(yawRad).toFloat()
        var dirZ = cos(yawRad).toFloat()
        var dirY = 0f
        if (target != null) {
            val ty = TerrainMath.getHeight(currentZone, target.x, target.z) + 0.85f * target.type.scale
            val dx = target.x - heroX
            val dy = ty - hy
            val dz = target.z - heroZ
            val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
            dirX = dx / len; dirY = dy / len; dirZ = dz / len
        }
        val speed = if (isArrow) 24f else 19f
        projectiles.add(
            ProjectileEntity(
                x = heroX + dirX * 0.6f,
                y = hy,
                z = heroZ + dirZ * 0.6f,
                vx = dirX * speed,
                vy = dirY * speed,
                vz = dirZ * speed,
                targetUid = target?.uid ?: -1,
                damage = dmg,
                isCrit = isCrit,
                isEnemy = false,
                colorR = r,
                colorG = g,
                colorB = b,
                isArrow = isArrow
            )
        )
    }

    private fun computeDamage(atk: Int, def: Int, mult: Float): Pair<Int, Boolean> {
        val isCrit = Random.nextFloat() < 0.22f
        val variance = 0.90f + Random.nextFloat() * 0.22f
        val strBoost = 1f + strBuffPct / 100f
        val raw = (atk * strBoost * mult * variance) - (def * 0.45f)
        val dmg = raw.coerceAtLeast(4f).let { if (isCrit) it * 1.65f else it }.toInt()
        return dmg to isCrit
    }

    private fun applyDamageToMonster(m: MonsterEntity, dmg: Int, isCrit: Boolean) {
        if (!m.alive) return
        if (selectedMonsterUid < 0 || ensureValidTarget(26f) == null) {
            selectedMonsterUid = m.uid
        }
        m.provoked = true
        m.hp -= dmg
        m.hitFlash = 1.0f
        if (m.attackAnim < 0.2f) m.hitAnim = 1.0f
        audio.playHit()
        val my = TerrainMath.getHeight(currentZone, m.x, m.z) + 1.5f * m.type.scale
        spawnPopup(
            text = if (isCrit) "حرج $dmg!" else "$dmg",
            x = m.x + (Random.nextFloat() - 0.5f) * 0.5f,
            y = my,
            z = m.z,
            color = if (isCrit) 0xFFFFDE59 else 0xFFFFFFFF,
            isCrit = isCrit
        )
        spawnBurst(m.x, my - 0.6f, m.z, if (isCrit) 12 else 6, 1.0f, if (isCrit) 0.78f else 0.95f, 0.35f)

        if (m.hp <= 0) {
            m.hp = 0
            m.alive = false
            m.provoked = false
            m.deathAnim = 1.0f
            m.hitAnim = 0f
            m.attackAnim = 0f
            m.screamAnim = 0f
            m.isMoving = false
            if (currentZone.isCave) {
                // Cave monsters take 15 minutes (900 seconds) to respawn even across zone exit/re-entry
                m.respawnTimer = 900f
                caveMonsterDeadUntilMs[caveMonsterKey(currentZone, m.type, m.spawnX, m.spawnZ)] =
                    System.currentTimeMillis() + 900_000L
            } else {
                m.respawnTimer = if (m.type.isBoss) 22f else 9f
            }
            if (selectedMonsterUid == m.uid) selectedMonsterUid = -1
            val gold = Random.nextInt(m.goldMin, m.goldMax + 1)
            val xp = m.xpReward
            val droppedRarity = lootDropResolver?.invoke(m.type)
            val droppedItem = droppedRarity != null
            val isHighTier = droppedRarity != null && droppedRarity != ItemRarity.COMMON
            val gLabel = if (droppedRarity != null) "غنيمة ${droppedRarity.nameAr} (+$gold)" else "$gold ذهب"
            val gx = m.x + (Random.nextFloat() - 0.5f) * 0.9f
            val gz = m.z + (Random.nextFloat() - 0.5f) * 0.9f
            lootDrops.add(
                LootDropEntity(
                    uid = nextUid++,
                    x = gx,
                    y = TerrainMath.getHeight(currentZone, gx, gz),
                    z = gz,
                    goldAmount = gold,
                    hasItemDrop = droppedItem,
                    isRare = isHighTier,
                    droppedRarity = droppedRarity,
                    labelAr = gLabel
                )
            )
            spawnShockwave(m.x, TerrainMath.getHeight(currentZone, m.x, m.z) + 0.15f, m.z, 2.8f, 1f, 0.85f, 0.2f)
            // Kill-counter tiered monster drops (Wolf Fang, Wolf Pelt, Mushroom Dust, Nitrates)
            val counterDrops = monsterMaterialDropsResolver?.invoke(m.type).orEmpty()
            val spawnedDropIds = HashSet<String>()
            val dropTotal = counterDrops.size
            counterDrops.forEachIndexed { idx, dropId ->
                val def = AlchemyCatalog.dropById(dropId) ?: return@forEachIndexed
                spawnedDropIds.add(dropId)
                val angle = (idx.toFloat() / maxOf(1, dropTotal)) * 6.283185f + Random.nextFloat() * 0.6f
                val radius = if (dropTotal == 1) 0.95f else 1.25f + (idx % 2) * 0.35f
                val mx = m.x + kotlin.math.cos(angle) * radius
                val mz = m.z + kotlin.math.sin(angle) * radius
                lootDrops.add(
                    LootDropEntity(
                        uid = nextUid++,
                        x = mx,
                        y = TerrainMath.getHeight(currentZone, mx, mz),
                        z = mz,
                        goldAmount = 0,
                        hasItemDrop = true,
                        isRare = def.rarity != ItemRarity.COMMON,
                        droppedRarity = def.rarity,
                        dropMaterialId = def.id,
                        labelAr = def.nameAr
                    )
                )
            }
            // Existing random alchemy ingredient drops (magma fang / ice crystal) remain obtainable
            val eligibleLegacyDrops = AlchemyCatalog.dropsForMonster(m.type)
                .filter { !it.managedByKillCounter && it.id !in spawnedDropIds }
            if (eligibleLegacyDrops.isNotEmpty() && (m.type.isBoss || Random.nextFloat() < 0.48f)) {
                val chosenDrop = eligibleLegacyDrops.random()
                val mx = m.x + (Random.nextFloat() - 0.5f) * 1.6f
                val mz = m.z + (Random.nextFloat() - 0.5f) * 1.6f
                lootDrops.add(
                    LootDropEntity(
                        uid = nextUid++,
                        x = mx,
                        y = TerrainMath.getHeight(currentZone, mx, mz),
                        z = mz,
                        goldAmount = 0,
                        hasItemDrop = true,
                        isRare = chosenDrop.rarity != ItemRarity.COMMON,
                        droppedRarity = chosenDrop.rarity,
                        dropMaterialId = chosenDrop.id,
                        labelAr = chosenDrop.nameAr
                    )
                )
            }
            callbacks?.onMonsterKilled(m.type, 0, xp, false) // loot stays at ground level until player collects it!

            // Spawn the floor's Golem Boss once ALL non-boss monsters on floors 4..7 are defeated
            if (currentZone == ZoneId.ROMINA_DUNGEON && m.dungeonFloor in 4..7 && !m.type.isBoss) {
                val floorCleared = monsters.none {
                    it.dungeonFloor == m.dungeonFloor && !it.type.isBoss && it.alive
                }
                if (floorCleared && spawnedDungeonFloorBosses.add(m.dungeonFloor)) {
                    spawnDungeonFloorBoss(m.dungeonFloor)
                }
            }
        }
    }

    private fun spawnDungeonFloorBoss(floor: Int) {
        val (bossType, bossLevel, rgb, msgAr) = when (floor) {
            4 -> BossSpawnSpec(
                MonsterType.RUNE_GOLEM, 13,
                Triple(0.32f, 0.80f, 1.0f),
                "ظهر زعيم الطابق الرابع: غولم الرون!"
            )
            5 -> BossSpawnSpec(
                MonsterType.STONE_PLANT_GOLEM, 15,
                Triple(0.32f, 0.96f, 0.45f),
                "ظهر زعيم الطابق الخامس: غولم النبات الصخري!"
            )
            6 -> BossSpawnSpec(
                MonsterType.ICE_GOLEM_BOSS, 17,
                Triple(0.56f, 0.92f, 1.0f),
                "ظهر زعيم الطابق السادس: غولم الجليد!"
            )
            else -> BossSpawnSpec(
                MonsterType.MAGMA_GOLEM, 20,
                Triple(1.0f, 0.42f, 0.14f),
                "ظهر الزعيم الأخير للطابق السابع: غولم الحمم!"
            )
        }
        val spec = RominaDungeonLayout.floorSpec(floor)
        val bx = 0f
        val bz = spec.centerZM - 1.2f
        val by = TerrainMath.getHeight(ZoneId.ROMINA_DUNGEON, bx, bz)
        val stats = GameCatalog.computeMonsterStats(bossType, bossLevel)
        val boss = MonsterEntity(
            uid = nextUid++,
            type = bossType,
            spawnX = bx,
            spawnZ = bz,
            level = bossLevel,
            attack = stats.attack,
            defense = stats.defense,
            xpReward = stats.xpReward,
            goldMin = stats.goldMin,
            goldMax = stats.goldMax,
            hp = stats.maxHp,
            maxHp = stats.maxHp,
            alive = true,
            respawnTimer = 0f,
            dungeonFloor = floor,
            provoked = true,
            screamAnim = 1.0f
        )
        monsters.add(boss)
        selectedMonsterUid = boss.uid
        audio.playLevelUp()
        spawnShockwave(bx, by + 0.2f, bz, 6.2f, rgb.first, rgb.second, rgb.third)
        spawnBurst(bx, by + 1.8f, bz, 36, rgb.first, rgb.second, rgb.third)
        spawnPopup("ظهر ${bossType.nameAr}!", bx, by + 3.6f, bz, 0xFFFFDE7D, true)
        callbacks?.onShowToast(msgAr)
    }

    private data class BossSpawnSpec(
        val type: MonsterType,
        val level: Int,
        val rgb: Triple<Float, Float, Float>,
        val messageAr: String
    )

    private fun updateMonsters(dt: Float) {
        for (m in monsters) {
            if (!m.alive) {
                if (m.deathAnim > 0f) m.deathAnim = (m.deathAnim - dt * 0.62f).coerceAtLeast(0f)
                // Respawn after timer completes (15 minutes = 900s in caves, short in overworld)
                m.respawnTimer -= dt
                if (m.respawnTimer <= 0f) {
                    if (currentZone.isCave) {
                        caveMonsterDeadUntilMs.remove(caveMonsterKey(currentZone, m.type, m.spawnX, m.spawnZ))
                    }
                    m.alive = true
                    m.provoked = false
                    m.hp = m.maxHp
                    m.x = m.spawnX
                    m.z = m.spawnZ
                    m.hitFlash = 0f
                    m.deathAnim = 0f
                    m.hitAnim = 0f
                    m.attackAnim = 0f
                    m.screamAnim = 0f
                    m.hasScreamed = false
                }
                continue
            }
            m.animPhase += dt * 3.4f
            if (m.hitFlash > 0f) m.hitFlash = (m.hitFlash - dt * 4f).coerceAtLeast(0f)
            if (m.attackCooldown > 0f) m.attackCooldown = (m.attackCooldown - dt).coerceAtLeast(0f)
            if (m.attackAnim > 0f) m.attackAnim = (m.attackAnim - dt * 0.80f).coerceAtLeast(0f)
            if (m.hitAnim > 0f) m.hitAnim = (m.hitAnim - dt * 1.45f).coerceAtLeast(0f)
            if (m.screamAnim > 0f) m.screamAnim = (m.screamAnim - dt * 0.92f).coerceAtLeast(0f)
            m.isMoving = false

            val dToHero = dist(m.x, m.z, heroX, heroZ)
            val dToSpawn = dist(m.x, m.z, m.spawnX, m.spawnZ)
            val onSameElevation = if (currentZone == ZoneId.ROMINA_DUNGEON) {
                val hy = TerrainMath.getHeight(currentZone, heroX, heroZ)
                val my = TerrainMath.getHeight(currentZone, m.x, m.z)
                kotlin.math.abs(my - hy) <= 2.6f
            } else true
            val isLowLevelPassive = (heroLevel - m.level) >= 5
            if (heroDead || !onSameElevation || dToSpawn >= 24f || dToHero > 24f) {
                m.provoked = false
            }
            val shouldAggro = !heroDead && onSameElevation && dToSpawn < 24f && (
                m.provoked || (!isLowLevelPassive && dToHero < m.type.aggroRange)
            )

            if (shouldAggro) {
                val dx = heroX - m.x
                val dz = heroZ - m.z
                m.yaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
                if (!m.hasScreamed) {
                    m.hasScreamed = true
                    m.screamAnim = 1.0f
                }
                if (dToHero > m.type.attackRange && m.screamAnim < 0.25f) {
                    val stepDist = m.type.moveSpeed * dt
                    m.x += (dx / dToHero) * stepDist
                    m.z += (dz / dToHero) * stepDist
                    m.isMoving = true
                    m.runTime += dt * 1.15f
                } else if (dToHero <= m.type.attackRange && m.attackCooldown <= 0f) {
                    m.attackCooldown = if (m.type.isBoss) 1.55f else 1.45f
                    m.attackAnim = 1.0f
                    m.hitAnim = 0f
                    m.attackClipName = when (m.attackIndex % 4) {
                        0 -> "overhead_slam"
                        1 -> "attack"
                        2 -> "punch"
                        else -> "mutant_punch"
                    }
                    m.attackIndex++
                    if (m.type == MonsterType.IMP) {
                        val my = TerrainMath.getHeight(currentZone, m.x, m.z) + 1.1f
                        val hy = TerrainMath.getHeight(currentZone, heroX, heroZ) + 1.0f
                        val len = sqrt(dx * dx + (hy - my) * (hy - my) + dz * dz).coerceAtLeast(0.1f)
                        projectiles.add(
                            ProjectileEntity(
                                m.x, my, m.z,
                                dx / len * 12f, (hy - my) / len * 12f, dz / len * 12f,
                                -1, (m.attack - heroDef * 0.45f).toInt().coerceAtLeast(2),
                                isCrit = false, isEnemy = true,
                                colorR = 0.55f, colorG = 0.25f, colorB = 1.0f, isArrow = false
                            )
                        )
                    } else {
                        val dmg = (m.attack - heroDef * 0.45f).toInt().coerceAtLeast(2)
                        damageHero(dmg)
                        if (antidoteImmunityTimer <= 0f && poisonTimer <= 0f &&
                            (m.type == MonsterType.SHROOM || m.type == MonsterType.TREANT || m.type == MonsterType.LIZARD) &&
                            Random.nextFloat() < 0.22f
                        ) {
                            poisonTimer = 10f
                            poisonTickTimer = 0f
                            val hy = TerrainMath.getHeight(currentZone, heroX, heroZ) + 2.4f
                            spawnPopup("تسمّمت!", heroX, hy, heroZ, 0xFF4ADE80, false)
                            callbacks?.onShowToast("تسمّمت! استخدم ترياق السموم لعلاجه")
                        }
                    }
                }
            } else {
                m.hasScreamed = false
                // Peaceful patrol near spawn point
                m.patrolTimer -= dt
                if (m.patrolTimer <= 0f) {
                    m.patrolTimer = 2.8f + Random.nextFloat() * 3.5f
                    val a = Random.nextFloat() * 2f * PI.toFloat()
                    val r = 2.0f + Random.nextFloat() * 5.0f
                    m.patrolTargetX = m.spawnX + cos(a) * r
                    m.patrolTargetZ = m.spawnZ + sin(a) * r
                }
                val pd = dist(m.x, m.z, m.patrolTargetX, m.patrolTargetZ)
                if (pd > 0.35f) {
                    val dx = m.patrolTargetX - m.x
                    val dz = m.patrolTargetZ - m.z
                    m.x += dx / pd * (m.type.moveSpeed * 0.45f) * dt
                    m.z += dz / pd * (m.type.moveSpeed * 0.45f) * dt
                    m.yaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
                    m.isMoving = true
                    m.runTime += dt * 0.62f
                }
            }
            if (m.isMoving) {
                val mobR = (0.45f * m.type.scale).coerceIn(0.42f, 0.85f)
                if (currentZone == ZoneId.ROMINA_DUNGEON && m.dungeonFloor in 1..7) {
                    tmpCollisionPos[0] = m.x
                    tmpCollisionPos[1] = m.z
                    RominaDungeonLayout.resolveMonsterCollision(tmpCollisionPos, mobR, m.dungeonFloor)
                    m.x = tmpCollisionPos[0]
                    m.z = tmpCollisionPos[1]
                } else {
                    resolveWorldCollisions(m.x, m.z, mobR, tmpCollisionPos)
                    m.x = tmpCollisionPos[0]
                    m.z = tmpCollisionPos[1]
                }
            }
        }
    }

    private fun resolveWorldCollisions(inX: Float, inZ: Float, radius: Float, outPos: FloatArray) {
        var x = inX
        var z = inZ

        fun pushOutCircle(cx: Float, cz: Float, obstacleRadius: Float) {
            val minR = obstacleRadius + radius
            val dx = x - cx
            val dz = z - cz
            val d2 = dx * dx + dz * dz
            if (d2 < minR * minR) {
                if (d2 > 1e-6f) {
                    val d = sqrt(d2)
                    val scale = minR / d
                    x = cx + dx * scale
                    z = cz + dz * scale
                } else {
                    z = cz + minR
                }
            }
        }

        fun pushOutObb(cx: Float, cz: Float, yawDeg: Float, hx: Float, hz: Float) {
            val rad = Math.toRadians(yawDeg.toDouble())
            val c = cos(rad).toFloat()
            val s = sin(rad).toFloat()
            val dx = x - cx
            val dz = z - cz
            // Transform world delta into prop-local XZ coordinates
            val lx = dx * c - dz * s
            val lz = dx * s + dz * c

            if (lx > -hx && lx < hx && lz > -hz && lz < hz) {
                val penX = hx - kotlin.math.abs(lx)
                val penZ = hz - kotlin.math.abs(lz)
                val newLx: Float
                val newLz: Float
                if (penX < penZ) {
                    newLx = if (lx >= 0f) hx + radius else -hx - radius
                    newLz = lz
                } else {
                    newLx = lx
                    newLz = if (lz >= 0f) hz + radius else -hz - radius
                }
                x = cx + newLx * c + newLz * s
                z = cz - newLx * s + newLz * c
            } else {
                val clampedX = lx.coerceIn(-hx, hx)
                val clampedZ = lz.coerceIn(-hz, hz)
                val ox = lx - clampedX
                val oz = lz - clampedZ
                val d2 = ox * ox + oz * oz
                if (d2 > 1e-6f && d2 < radius * radius) {
                    val d = sqrt(d2)
                    val push = radius - d
                    val dlx = (ox / d) * push
                    val dlz = (oz / d) * push
                    x += dlx * c + dlz * s
                    z += -dlx * s + dlz * c
                }
            }
        }

        for (iter in 0 until 2) {
            for (prop in props) {
                when (prop.kind) {
                    PropKind.COTTAGE -> pushOutObb(
                        prop.x, prop.z, prop.yaw,
                        2.52f * prop.scale, 2.12f * prop.scale
                    )
                    PropKind.MONUMENT -> pushOutCircle(prop.x, prop.z, 3.95f * prop.scale)
                    PropKind.VOLCANIC_ARCH -> {
                        val rad = Math.toRadians(prop.yaw.toDouble())
                        val c = cos(rad).toFloat()
                        val s = sin(rad).toFloat()
                        val off = 1.85f * prop.scale
                        val pr = 0.78f * prop.scale
                        pushOutCircle(prop.x - off * c, prop.z + off * s, pr)
                        pushOutCircle(prop.x + off * c, prop.z - off * s, pr)
                    }
                    PropKind.ROCK -> pushOutCircle(prop.x, prop.z, 0.92f * prop.scale)
                    PropKind.OAK_TREE,
                    PropKind.PINE_TREE,
                    PropKind.BIRCH_TREE,
                    PropKind.MAPLE_TREE,
                    PropKind.PALM_TREE,
                    PropKind.CRYSTAL,
                    PropKind.LAMP_POST,
                    PropKind.BUSH,
                    PropKind.GRASS_TUFT,
                    PropKind.FLOWER,
                    PropKind.PROP_CRATE,
                    PropKind.PROP_BARREL,
                    PropKind.PROP_BARREL_DARK,
                    PropKind.PROP_CAMPFIRE,
                    PropKind.PROP_COOKING_SPIT,
                    PropKind.PROP_BUCKET,
                    PropKind.PROP_TUB,
                    PropKind.PROP_TROUGH,
                    PropKind.PROP_STOOL,
                    PropKind.PROP_SACK_OPEN,
                    PropKind.PROP_SACK_TIED,
                    PropKind.PROP_FIREWOOD,
                    PropKind.PROP_FENCE_SNOW,
                    PropKind.PROP_PICKET_SNOW,
                    PropKind.NATURE_FERN,
                    PropKind.NATURE_HOSTA,
                    PropKind.NATURE_SUCCULENT,
                    PropKind.NATURE_REED,
                    PropKind.NATURE_MUSHROOM,
                    PropKind.NATURE_MUSHROOM_LAVENDER -> Unit
                }
            }
            outPos[0] = x
            outPos[1] = z
            TerrainMath.resolveWallGridCollision(currentZone, outPos, radius)
            x = outPos[0]
            z = outPos[1]
        }
        outPos[0] = x
        outPos[1] = z
    }

    private fun damageHero(dmg: Int, isPoisonTick: Boolean = false) {
        if (heroDead) return
        heroHp = (heroHp - dmg).coerceAtLeast(0)
        heroHitFlash = 1.0f
        val hy = TerrainMath.getHeight(currentZone, heroX, heroZ) + 2.0f
        spawnPopup("-$dmg", heroX, hy, heroZ, 0xFFFF5E6C, false)
        if (heroHp <= 0) {
            heroDead = true
            isAutoHunt = false
            isMounted = false
            callbacks?.onHeroDamaged(0, true)
        } else {
            callbacks?.onHeroDamaged(heroHp, false)
        }
    }

    private fun updateProjectiles(dt: Float) {
        val it = projectiles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.life -= dt
            var remove = p.life <= 0f
            if (!remove) {
                if (p.isEnemy) {
                    if (dist(p.x, p.z, heroX, heroZ) < 1.0f) {
                        damageHero(p.damage)
                        remove = true
                    }
                } else {
                    val hit = monsters.firstOrNull { m ->
                        m.alive && dist(p.x, p.z, m.x, m.z) < 1.15f * m.type.scale
                    }
                    if (hit != null) {
                        applyDamageToMonster(hit, p.damage, p.isCrit)
                        remove = true
                    }
                }
            }
            if (remove) it.remove()
        }
    }

    private fun updateLootDrops(dt: Float) {
        val it = lootDrops.iterator()
        while (it.hasNext()) {
            val drop = it.next()
            drop.bobPhase += dt * 2.2f
            drop.life -= dt
            if (drop.life <= 0f) {
                if (nearbyLoot?.uid == drop.uid) nearbyLoot = null
                it.remove()
            }
        }
    }

    private fun updateParticles(dt: Float) {
        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.vy -= 4.2f * dt
            p.life -= dt
            if (p.life <= 0f) pIt.remove()
        }
        val rIt = shockwaves.iterator()
        while (rIt.hasNext()) {
            val sw = rIt.next()
            sw.life -= dt
            val t = 1f - (sw.life / sw.maxLife).coerceIn(0f, 1f)
            sw.radius = sw.maxRadius * t
            if (sw.life <= 0f) rIt.remove()
        }
    }

    private fun updatePopups(dt: Float) {
        val it = popups.iterator()
        while (it.hasNext()) {
            val pop = it.next()
            pop.worldY += dt * 1.45f
            pop.life -= dt
            if (pop.life <= 0f) it.remove()
        }
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        for (i in 0 until count) {
            if (particles.size > 140) particles.removeAt(0)
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 1.8f + Random.nextFloat() * 4.0f
            val life = 0.35f + Random.nextFloat() * 0.45f
            particles.add(
                ParticleEntity(
                    x = x, y = y, z = z,
                    vx = cos(a) * spd,
                    vy = 2.0f + Random.nextFloat() * 3.5f,
                    vz = sin(a) * spd,
                    size = 0.14f + Random.nextFloat() * 0.14f,
                    r = r, g = g, b = b,
                    life = life, maxLife = life
                )
            )
        }
    }

    private fun spawnDustPuff(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        for (i in 0 until count) {
            if (particles.size > 140) particles.removeAt(0)
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 0.55f + Random.nextFloat() * 0.85f
            val life = 0.28f + Random.nextFloat() * 0.22f
            particles.add(
                ParticleEntity(
                    x = x + cos(a) * 0.16f, y = y, z = z + sin(a) * 0.16f,
                    vx = cos(a) * spd,
                    vy = 0.45f + Random.nextFloat() * 0.65f,
                    vz = sin(a) * spd,
                    size = 0.13f + Random.nextFloat() * 0.08f,
                    r = r, g = g, b = b,
                    life = life, maxLife = life
                )
            )
        }
    }

    private fun spawnShockwave(x: Float, y: Float, z: Float, maxR: Float, r: Float, g: Float, b: Float) {
        shockwaves.add(ShockwaveRing(x, y, z, 0.3f, maxR, r, g, b, 0.42f, 0.42f))
    }

    private fun spawnPopup(text: String, x: Float, y: Float, z: Float, color: Long, isCrit: Boolean) {
        if (popups.size > 20) popups.removeAt(0)
        popups.add(WorldFloatingPopup(nextPopupId++, text, x, y, z, color, isCrit))
    }

    private fun ensureValidTarget(maxDist: Float = 26f): MonsterEntity? {
        return monsters.firstOrNull {
            it.uid == selectedMonsterUid && it.alive && dist(heroX, heroZ, it.x, it.z) <= maxDist
        }
    }

    private fun findNearestAliveMonster(maxDist: Float): MonsterEntity? {
        return monsters.filter {
            it.alive && (currentZone != ZoneId.ROMINA_DUNGEON || it.dungeonFloor == currentDungeonFloor)
        }
            .minByOrNull { dist(heroX, heroZ, it.x, it.z) }
            ?.takeIf { dist(heroX, heroZ, it.x, it.z) <= maxDist }
    }

    fun getMinimapDots(): List<MinimapDot> {
        val range = 36f
        val list = ArrayList<MinimapDot>(24)
        for (m in monsters) {
            if (!m.alive) continue
            val nx = ((m.x - heroX) / range).coerceIn(-0.95f, 0.95f)
            val nz = ((m.z - heroZ) / range).coerceIn(-0.95f, 0.95f)
            list.add(MinimapDot(nx, nz, if (m.type.isBoss) 1 else 0))
        }
        for (n in npcs) {
            val nx = ((n.x - heroX) / range).coerceIn(-0.95f, 0.95f)
            val nz = ((n.z - heroZ) / range).coerceIn(-0.95f, 0.95f)
            list.add(MinimapDot(nx, nz, 2))
        }
        for (p in portals) {
            val nx = ((p.x - heroX) / range).coerceIn(-0.95f, 0.95f)
            val nz = ((p.z - heroZ) / range).coerceIn(-0.95f, 0.95f)
            list.add(MinimapDot(nx, nz, 3))
        }
        for (d in lootDrops) {
            val nx = ((d.x - heroX) / range).coerceIn(-0.95f, 0.95f)
            val nz = ((d.z - heroZ) / range).coerceIn(-0.95f, 0.95f)
            list.add(MinimapDot(nx, nz, 4))
        }
        for (h in herbNodes) {
            if (!h.available) continue
            val nx = ((h.x - heroX) / range).coerceIn(-0.95f, 0.95f)
            val nz = ((h.z - heroZ) / range).coerceIn(-0.95f, 0.95f)
            list.add(MinimapDot(nx, nz, 5))
        }
        for (c in crystalNodes) {
            if (!c.available) continue
            val nx = ((c.x - heroX) / range).coerceIn(-0.95f, 0.95f)
            val nz = ((c.z - heroZ) / range).coerceIn(-0.95f, 0.95f)
            list.add(MinimapDot(nx, nz, 6))
        }
        return list
    }

    companion object {
        fun dist(x1: Float, z1: Float, x2: Float, z2: Float): Float {
            val dx = x2 - x1
            val dz = z2 - z1
            return sqrt(dx * dx + dz * dz)
        }
    }
}
