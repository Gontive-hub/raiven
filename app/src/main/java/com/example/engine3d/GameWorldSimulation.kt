package com.example.engine3d

import com.example.game.GameCatalog
import com.example.game.HeroClass
import com.example.game.MinimapDot
import com.example.game.MonsterType
import com.example.game.NpcDef
import com.example.game.PortalDef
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
    var x: Float = spawnX,
    var z: Float = spawnZ,
    var yaw: Float = 0f,
    var hp: Int = type.maxHp,
    var maxHp: Int = type.maxHp,
    var alive: Boolean = true,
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
    var runTime: Float = Random.nextFloat() * 0.8f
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
    var life: Float = 28f,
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
    FLOWER
}

interface SimulationCallbacks {
    fun onMonsterKilled(type: MonsterType, goldEarned: Int, xpEarned: Int, droppedItem: Boolean)
    fun onHeroDamaged(newHp: Int, isDead: Boolean)
    fun onMpUsed(newMp: Int)
    fun onGoldLooted(amount: Int, hasBonusItem: Boolean)
    fun onZonePortalEntered(portal: PortalDef)
    fun onShowToast(message: String)
}

/**
 * Thread-safe 3D RPG world simulation running inside the render loop with fixed clamped dt.
 */
class GameWorldSimulation(private val audio: GameAudio) {
    @Volatile var callbacks: SimulationCallbacks? = null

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

    private var nextUid = 1
    private var nextPopupId = 1
    private var regenTimer = 0f
    private var lastStepHalfCycle = 0
    var elapsedTime = 0f

    var nearbyNpc: NpcDef? = null
    var nearbyPortal: PortalDef? = null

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
        activeQuestMonster: String?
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

            populateProps(zone)
            populateMonsters(zone)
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
                    if (sqrt((x - 30f) * (x - 30f) + (z + 14f) * (z + 14f)) < 6.5f) continue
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
                    addProp(PropKind.BUSH, bx, bz, ring.nextFloat() * 360f, 0.9f + ring.nextFloat() * 0.5f)
                }
                // Colorful wildflowers from Flowers.png atlas
                for (i in 0 until 32) {
                    val a = ring.nextFloat() * 2f * PI.toFloat()
                    val dist = 8.5f + ring.nextFloat() * 28f
                    addProp(PropKind.FLOWER, cos(a) * dist, sin(a) * dist, ring.nextFloat() * 360f, 0.95f + ring.nextFloat() * 0.45f)
                }
                // Swaying grass tufts across Romina meadows
                for (i in 0 until 48) {
                    val a = ring.nextFloat() * 2f * PI.toFloat()
                    val dist = 8.0f + ring.nextFloat() * 32f
                    val gx = cos(a) * dist
                    val gz = sin(a) * dist
                    if (sqrt(gx * gx + (gz + 9f) * (gz + 9f)) < 7.8f) continue
                    addProp(PropKind.GRASS_TUFT, gx, gz, ring.nextFloat() * 360f, 0.85f + ring.nextFloat() * 0.55f)
                }
                // Mossy boulders using Rocks.jpg
                for (i in 0 until 12) {
                    val a = ring.nextFloat() * 2f * PI.toFloat()
                    val dist = 20f + ring.nextFloat() * 26f
                    addProp(PropKind.ROCK, cos(a) * dist, sin(a) * dist, ring.nextFloat() * 360f, 0.85f + ring.nextFloat() * 0.85f)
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
                for (i in 0 until 22) {
                    val a = r.nextFloat() * 2f * PI.toFloat()
                    val dist = 6.5f + r.nextFloat() * 28f
                    addProp(PropKind.FLOWER, cos(a) * dist, sin(a) * dist, r.nextFloat() * 360f, 1.0f + r.nextFloat() * 0.45f)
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
            }
            ZoneId.SNOW_VILLAGE -> {
                // Uses the full imported Gingerbread Wonderland snowy village scene (snow_village.bin)
            }
            ZoneId.WINTER_VILLAGE -> {
                // Uses the full imported Low Poly Winter Village lakeside scene (winter_village.bin)
            }
            ZoneId.VOLCANO_ISLAND -> {
                // Uses the full imported Volcano Island scene (volcano_island.glb)
            }
        }
    }

    private fun populateMonsters(zone: ZoneId) {
        fun spawn(type: MonsterType, x: Float, z: Float) {
            monsters.add(MonsterEntity(uid = nextUid++, type = type, spawnX = x, spawnZ = z))
        }
        when (zone) {
            ZoneId.ROMINA -> {
                // Friendly hunting fields surrounding the plaza
                spawn(MonsterType.SLIME, -10f, 17f)
                spawn(MonsterType.SLIME, -4f, 22f)
                spawn(MonsterType.SLIME, 5f, 21f)
                spawn(MonsterType.SLIME, 11f, 16f)
                spawn(MonsterType.SLIME, -16f, 23f)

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
                spawn(MonsterType.WOLF, -20f, 0f)
                spawn(MonsterType.WOLF, 20f, 2f)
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
                spawn(MonsterType.EMBER_KNIGHT, -10f, -12f)
                spawn(MonsterType.EMBER_KNIGHT, 10f, -12f)
                spawn(MonsterType.EMBER_KNIGHT, 0f, -2f)
                // Infernal Magma Hounds guarding the Dragon's Lair!
                spawn(MonsterType.MAGMA_HOUND, -7.5f, -17.5f)
                spawn(MonsterType.MAGMA_HOUND, 7.5f, -17.5f)
                spawn(MonsterType.MAGMA_HOUND, -11.5f, -24.5f)
                spawn(MonsterType.MAGMA_HOUND, 11.5f, -24.5f)
                // Iconic Crimson Dragon Boss in the volcanic center!
                spawn(MonsterType.DRAGON_BOSS, 0f, -20f)
            }
            ZoneId.SNOW_VILLAGE, ZoneId.WINTER_VILLAGE -> {
                // Peaceful cozy snowy sanctuary villages!
            }
            ZoneId.VOLCANO_ISLAND -> {
                // Volcanic island branch guardians (shares Magma Hound & Goblin Warrior with Ember Canyon!)
                spawn(MonsterType.MAGMA_HOUND, -12f, 2f)
                spawn(MonsterType.MAGMA_HOUND, -6f, -12f)
                spawn(MonsterType.MAGMA_HOUND, 14f, -12f)
                spawn(MonsterType.EMBER_KNIGHT, 8f, 22f)
                spawn(MonsterType.EMBER_KNIGHT, 18f, 2f)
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

            updateHeroMovement(dt)
            updateProximity()
            updateMonsters(dt)
            updateProjectiles(dt)
            updateLootDrops(dt)
            updateParticles(dt)
            updatePopups(dt)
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
                    if (heroHp < heroMaxHp * 0.55f && skillCooldowns[2] <= 0f && heroMp >= 24) {
                        triggerSkillInternal(2)
                    } else if (skillCooldowns[0] <= 0f && heroMp >= 18) {
                        triggerSkillInternal(0)
                    } else if (basicAttackCooldown <= 0f) {
                        triggerBasicAttackInternal()
                    }
                }
            }
        }

        val mLen = sqrt(moveX * moveX + moveZ * moveZ)
        if (mLen > 0.05f) {
            val speed = heroClass.moveSpeed * (if (isMounted) 1.78f else 1.0f)
            val nx = moveX / mLen
            val nz = moveZ / mLen
            heroX += nx * speed * dt
            heroZ += nz * speed * dt
            // Clamp to zone arena radius
            val maxR = currentZone.worldRadius - 5f
            val r = sqrt(heroX * heroX + heroZ * heroZ)
            if (r > maxR) {
                heroX = heroX / r * maxR
                heroZ = heroZ / r * maxR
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
                    ZoneId.SNOW_VILLAGE, ZoneId.WINTER_VILLAGE -> 0.90f
                    else -> 0.86f
                }
                val dustG = when (currentZone) {
                    ZoneId.EMBER_CANYON, ZoneId.VOLCANO_ISLAND -> 0.34f
                    ZoneId.SNOW_VILLAGE, ZoneId.WINTER_VILLAGE -> 0.95f
                    else -> 0.82f
                }
                val dustB = when (currentZone) {
                    ZoneId.EMBER_CANYON, ZoneId.VOLCANO_ISLAND -> 0.28f
                    ZoneId.SNOW_VILLAGE, ZoneId.WINTER_VILLAGE -> 1.00f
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
        if (isMounted) isMounted = false
        val target = ensureValidTarget() ?: findNearestAliveMonster(heroClass.attackRange + 5f)
        if (target != null) {
            selectedMonsterUid = target.uid
            val dx = target.x - heroX
            val dz = target.z - heroZ
            heroYaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
        }
        heroAttackAnim = 1.0f
        basicAttackCooldown = when (heroClass) {
            HeroClass.FIGHTER -> 0.45f
            HeroClass.HUNTER -> 0.42f
            HeroClass.CLERIC -> 0.52f
        }

        val hy = TerrainMath.getHeight(currentZone, heroX, heroZ) + 1.15f
        val (dmg, isCrit) = computeDamage(heroAtk, target?.type?.defense ?: 0, 1.0f)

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
        if (isMounted) isMounted = false
        val skill = GameCatalog.getSkillsForClass(heroClass)[skillIndex]
        if (skillCooldowns[skillIndex] > 0f) return
        if (heroMp < skill.mpCost) {
            callbacks?.onShowToast("الطاقة (MP) غير كافية!")
            return
        }
        heroMp -= skill.mpCost
        callbacks?.onMpUsed(heroMp)
        val lvlBoost = 1f + (skillLevels[skillIndex] - 1) * 0.22f
        skillCooldowns[skillIndex] = skill.cooldownSec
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

                monsters.filter { it.alive && dist(heroX, heroZ, it.x, it.z) <= skill.range }.forEach { m ->
                    val (dmg, isCrit) = computeDamage(heroAtk, m.type.defense, skill.damageMultiplier * lvlBoost)
                    applyDamageToMonster(m, dmg, isCrit)
                }
            } else {
                val target = ensureValidTarget() ?: findNearestAliveMonster(skill.range + 4f)
                if (target != null) {
                    selectedMonsterUid = target.uid
                    heroYaw = Math.toDegrees(atan2((target.x - heroX).toDouble(), (target.z - heroZ).toDouble())).toFloat()
                    val (dmg, isCrit) = computeDamage(heroAtk, target.type.defense, skill.damageMultiplier * lvlBoost)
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
        val raw = (atk * mult * variance) - (def * 0.45f)
        val dmg = raw.coerceAtLeast(4f).let { if (isCrit) it * 1.65f else it }.toInt()
        return dmg to isCrit
    }

    private fun applyDamageToMonster(m: MonsterEntity, dmg: Int, isCrit: Boolean) {
        if (!m.alive) return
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
            m.deathAnim = 1.0f
            m.hitAnim = 0f
            m.attackAnim = 0f
            m.screamAnim = 0f
            m.isMoving = false
            m.respawnTimer = if (m.type.isBoss) 22f else 9f
            if (selectedMonsterUid == m.uid) selectedMonsterUid = -1
            val gold = Random.nextInt(m.type.goldMin, m.type.goldMax + 1)
            val xp = m.type.xpReward
            val dropChance = if (m.type.isBoss) 1.0f else 0.34f
            val droppedItem = Random.nextFloat() < dropChance
            lootDrops.add(
                LootDropEntity(
                    uid = nextUid++,
                    x = m.x,
                    y = TerrainMath.getHeight(currentZone, m.x, m.z),
                    z = m.z,
                    goldAmount = gold,
                    hasItemDrop = droppedItem,
                    isRare = m.type.isBoss || droppedItem
                )
            )
            spawnShockwave(m.x, TerrainMath.getHeight(currentZone, m.x, m.z) + 0.15f, m.z, 2.8f, 1f, 0.85f, 0.2f)
            callbacks?.onMonsterKilled(m.type, 0, xp, false) // gold awarded on orb pickup or auto-vacuum!
        }
    }

    private fun updateMonsters(dt: Float) {
        for (m in monsters) {
            if (!m.alive) {
                if (m.deathAnim > 0f) m.deathAnim = (m.deathAnim - dt * 0.62f).coerceAtLeast(0f)
                m.respawnTimer -= dt
                if (m.respawnTimer <= 0f) {
                    m.alive = true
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
            m.animPhase += dt * (if (m.type == MonsterType.SLIME) 4.2f else 3.4f)
            if (m.hitFlash > 0f) m.hitFlash = (m.hitFlash - dt * 4f).coerceAtLeast(0f)
            if (m.attackCooldown > 0f) m.attackCooldown = (m.attackCooldown - dt).coerceAtLeast(0f)
            if (m.attackAnim > 0f) m.attackAnim = (m.attackAnim - dt * 0.80f).coerceAtLeast(0f)
            if (m.hitAnim > 0f) m.hitAnim = (m.hitAnim - dt * 1.45f).coerceAtLeast(0f)
            if (m.screamAnim > 0f) m.screamAnim = (m.screamAnim - dt * 0.92f).coerceAtLeast(0f)
            m.isMoving = false

            val dToHero = dist(m.x, m.z, heroX, heroZ)
            val dToSpawn = dist(m.x, m.z, m.spawnX, m.spawnZ)

            if (!heroDead && dToHero < m.type.aggroRange && dToSpawn < 24f) {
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
                                -1, (m.type.attack - heroDef * 0.45f).toInt().coerceAtLeast(2),
                                isCrit = false, isEnemy = true,
                                colorR = 0.55f, colorG = 0.25f, colorB = 1.0f, isArrow = false
                            )
                        )
                    } else {
                        val dmg = (m.type.attack - heroDef * 0.45f).toInt().coerceAtLeast(2)
                        damageHero(dmg)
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
        }
    }

    private fun damageHero(dmg: Int) {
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
            drop.bobPhase += dt * 4.0f
            drop.life -= dt
            val d = dist(heroX, heroZ, drop.x, drop.z)
            // Smooth loot magnetism so players never miss gold!
            if (d < 6.5f) {
                val pull = 9.0f * dt
                drop.x += (heroX - drop.x) / d.coerceAtLeast(0.1f) * pull
                drop.z += (heroZ - drop.z) / d.coerceAtLeast(0.1f) * pull
            }
            if (d < 1.25f || drop.life <= 0f) {
                if (d < 1.25f) {
                    audio.playGold()
                    spawnPopup("+${drop.goldAmount} ذهب", drop.x, drop.y + 1.8f, drop.z, 0xFFF5C451, false)
                    callbacks?.onGoldLooted(drop.goldAmount, drop.hasItemDrop)
                }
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

    private fun ensureValidTarget(): MonsterEntity? {
        return monsters.firstOrNull { it.uid == selectedMonsterUid && it.alive }
    }

    private fun findNearestAliveMonster(maxDist: Float): MonsterEntity? {
        return monsters.filter { it.alive }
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
