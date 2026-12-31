package com.example.engine3d

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.FloatingText
import com.example.game.GameCatalog
import com.example.game.HeroClass
import com.example.game.HudSnapshot
import com.example.game.ItemRarity
import com.example.game.MonsterType
import com.example.game.NpcAppearance
import com.example.game.NpcRole
import com.example.game.WorldCrystalMarker
import com.example.game.WorldHerbMarker
import com.example.game.WorldLabel
import com.example.game.ZoneId
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

class GameRenderer(
    private val context: Context,
    private val simulation: GameWorldSimulation,
    private val onHudSnapshot: (HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    private lateinit var worldShader: ShaderProgram
    private lateinit var outlineShader: ShaderProgram
    private lateinit var skyShader: ShaderProgram
    private lateinit var texturedShader: ShaderProgram
    private lateinit var glbShader: ShaderProgram
    private lateinit var meshes: GameMeshes
    private var heroGlbModel: GlbModel? = null
    private var medievalSwordModel: GlbModel? = null
    private var tenebraSwordModel: GlbModel? = null
    private var medievalShieldModel: GlbModel? = null
    private var wolfGlbModel: GlbModel? = null
    private var horseGlbModel: GlbModel? = null
    private var dragonGlbModel: GlbModel? = null
    private var magmaHoundGlbModel: GlbModel? = null
    private var npcGlbModel: GlbModel? = null
    private var npcSwordsmanGlbModel: GlbModel? = null
    private var npcSchoolBoyGlbModel: GlbModel? = null
    private var goblinGlbModel: GlbModel? = null
    private var vulkarosGlbModel: GlbModel? = null
    private var caveTrollGlbModel: GlbModel? = null
    private var iceMonsterGlbModel: GlbModel? = null
    private var snowVillageMesh: SnowVillageMesh? = null
    private var winterVillageMesh: SnowVillageMesh? = null
    private var volcanoIslandGlbModel: GlbModel? = null
    private var shroomGlbModel: GlbModel? = null
    private var portalGlbModel: GlbModel? = null
    private var portalSwirlTex = 0
    private lateinit var portalSwirlShader: ShaderProgram
    private var psUMvp = 0
    private var psUTexture = 0
    private var psUColor = 0
    private var psUAlpha = 0
    private var psUPulse = 0
    private var psAPos = 0
    private var psAUv = 0
    private val portalQuadBuf = java.nio.ByteBuffer.allocateDirect(6 * 5 * 4)
        .order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(floatArrayOf(
                -1f, -1f, 0f, 0f, 1f,
                 1f, -1f, 0f, 1f, 1f,
                 1f,  1f, 0f, 1f, 0f,
                -1f, -1f, 0f, 0f, 1f,
                 1f,  1f, 0f, 1f, 0f,
                -1f,  1f, 0f, 0f, 0f
            ))
            position(0)
        }
    private val oakNatureMeshes = arrayOfNulls<SnowVillageMesh>(3)
    private val birchNatureMeshes = arrayOfNulls<SnowVillageMesh>(2)
    private val spruceNatureMeshes = arrayOfNulls<SnowVillageMesh>(3)
    private val sakuraNatureMeshes = arrayOfNulls<SnowVillageMesh>(2)
    private val shrubNatureMeshes = arrayOfNulls<SnowVillageMesh>(3)
    private val meadowRockMeshes = arrayOfNulls<SnowVillageMesh>(3)
    private val volcanicRockMeshes = arrayOfNulls<SnowVillageMesh>(3)
    private val flowerNatureMeshes = arrayOfNulls<SnowVillageMesh>(3)
    private val grassNatureMeshes = arrayOfNulls<SnowVillageMesh>(2)
    private val reedNatureMesh = arrayOfNulls<SnowVillageMesh>(1)
    private val fernNatureMesh = arrayOfNulls<SnowVillageMesh>(1)
    private val hostaNatureMesh = arrayOfNulls<SnowVillageMesh>(1)
    private val succulentNatureMesh = arrayOfNulls<SnowVillageMesh>(1)
    private val mushroomNatureMeshes = arrayOfNulls<SnowVillageMesh>(2)
    private val lavenderMushroomMesh = arrayOfNulls<SnowVillageMesh>(1)
    private val villagePropModels = HashMap<PropKind, GlbModel>()
    private val villagePropAssets: List<Pair<PropKind, String>> = listOf(
        PropKind.PROP_CRATE to "models/props/prop_crate.glb",
        PropKind.PROP_BARREL to "models/props/prop_barrel.glb",
        PropKind.PROP_BARREL_DARK to "models/props/prop_barrel_dark.glb",
        PropKind.PROP_CAMPFIRE to "models/props/prop_campfire.glb",
        PropKind.PROP_COOKING_SPIT to "models/props/prop_cooking_spit.glb",
        PropKind.PROP_BUCKET to "models/props/prop_bucket.glb",
        PropKind.PROP_TUB to "models/props/prop_tub.glb",
        PropKind.PROP_TROUGH to "models/props/prop_trough.glb",
        PropKind.PROP_STOOL to "models/props/prop_stool.glb",
        PropKind.PROP_SACK_OPEN to "models/props/prop_sack_open.glb",
        PropKind.PROP_SACK_TIED to "models/props/prop_sack_tied.glb",
        PropKind.PROP_FIREWOOD to "models/props/prop_firewood.glb",
        PropKind.PROP_FENCE_SNOW to "models/props/prop_fence_snow.glb",
        PropKind.PROP_PICKET_SNOW to "models/props/prop_picket_snow.glb"
    )
    private val castleModels = HashMap<String, GlbModel>()
    private val castleAssets: List<Pair<String, String>> = listOf(
        "curtain" to "models/castle/mdvl_castle_curtain_01.glb",
        "slit" to "models/castle/mdvl_castle_curtain_slit_01.glb",
        "corner" to "models/castle/mdvl_castle_curtain_corner_01.glb",
        "gate" to "models/castle/mdvl_castle_curtain_gate_01.glb",
        "stair" to "models/castle/mdvl_castle_curtain_stair_01.glb",
        "portcullis" to "models/castle/mdvl_castle_portcullis_01.glb",
        "tower_base" to "models/castle/mdvl_castle_tower_round_base_01.glb",
        "tower_door" to "models/castle/mdvl_castle_tower_round_door_01.glb",
        "tower_mid" to "models/castle/mdvl_castle_tower_round_mid_01.glb",
        "tower_top" to "models/castle/mdvl_castle_tower_round_top_01.glb",
        "tower_roof" to "models/castle/mdvl_castle_tower_round_roof_01.glb",
        "brazier" to "models/castle/mdvl_castle_brazier_01.glb",
        "banner" to "models/castle/mdvl_castle_banner_01.glb"
    )
    private val dungeonModels = HashMap<String, GlbModel>()
    private val dungeonAssets: List<Pair<String, String>> = listOf(
        "floor" to "models/dungeon/mdvl_dungeon_floor_01.glb",
        "wall" to "models/dungeon/mdvl_dungeon_wall_01.glb",
        "wall_torch" to "models/dungeon/mdvl_dungeon_wall_torch_01.glb",
        "arch" to "models/dungeon/mdvl_dungeon_arch_01.glb",
        "bars" to "models/dungeon/mdvl_dungeon_bars_01.glb",
        "door_cell" to "models/dungeon/mdvl_dungeon_door_cell_01.glb",
        "corner" to "models/dungeon/mdvl_dungeon_corner_01.glb",
        "pillar" to "models/dungeon/mdvl_dungeon_pillar_01.glb",
        "stair" to "models/dungeon/mdvl_dungeon_stair_01.glb",
        "vault_end" to "models/dungeon/mdvl_dungeon_vault_end_01.glb",
        "chest" to "models/dungeon/mdvl_dungeon_chest_01.glb",
        "rubble" to "models/dungeon/mdvl_dungeon_rubble_01.glb",
        "skull" to "models/dungeon/mdvl_dungeon_skull_01.glb",
        "flame" to "models/dungeon/mdvl_dungeon_flame_01.glb",
        "web" to "models/dungeon/mdvl_dungeon_web_01.glb"
    )
    private var heroAnimator: HeroAnimator? = null
    private var monsterAnimator: MonsterAnimator? = null
    private var dragonAnimator: DragonAnimator? = null
    private var magmaHoundAnimator: DragonAnimator? = null
    private var shroomAnimator: DragonAnimator? = null
    private val monsterRotMats = FloatArray(MonsterAnimator.BONE_COUNT * 16)
    private val monsterPivots = Array(MonsterAnimator.BONE_COUNT) { FloatArray(3) }
    private val monsterTmpVec = FloatArray(3)
    private val wolfBoneMatricesFlat = FloatArray(GlbModel.MAX_SHADER_BONES * 16)
    private val wolfBoneRot = FloatArray(GlbModel.MAX_SHADER_BONES * 16)
    private val wolfLocalRot = FloatArray(16)
    private val wolfPivots = Array(GlbModel.MAX_SHADER_BONES) { FloatArray(3) }
    private val npcBoneMatricesFlat = FloatArray(GlbModel.MAX_SHADER_BONES * 16).apply {
        for (i in 0 until GlbModel.MAX_SHADER_BONES) {
            Matrix.setIdentityM(this, i * 16)
        }
    }
    private val npcBoneRot = FloatArray(GlbModel.MAX_SHADER_BONES * 16)
    private val npcLocalRot = FloatArray(16)
    private val npcPivots = Array(GlbModel.MAX_SHADER_BONES) { FloatArray(3) }
    private val heroBonesFlat = FloatArray(GlbModel.MAX_SHADER_BONES * 16).apply {
        for (i in 0 until GlbModel.MAX_SHADER_BONES) {
            Matrix.setIdentityM(this, i * 16)
        }
    }
    private val socketTempMatrix = FloatArray(16)
    private val identityBonesFlat = FloatArray(GlbModel.MAX_SHADER_BONES * 16).apply {
        for (i in 0 until GlbModel.MAX_SHADER_BONES) {
            Matrix.setIdentityM(this, i * 16)
        }
    }
    // Uploaded Quaternius nature texture handles
    private var palmLeavesTex = 0
    private var palmTrunkTex = 0
    private var oakLeavesTex = 0
    private var oakBarkTex = 0
    private var pineLeavesTex = 0
    private var pineBarkTex = 0
    private var birchLeavesTex = 0
    private var birchBarkTex = 0
    private var mapleLeavesTex = 0
    private var mapleBarkTex = 0
    private var flowersTex = 0
    private var grassTex = 0
    private var rocksTex = 0
    private var initStep = 0
    private var engineReady = false
    private var coreLoadStep = 0
    private var activeAssetZone: ZoneId? = null
    private val zoneLoadQueue = ArrayDeque<() -> Unit>()

    private var loadedTerrainZone: ZoneId? = null
    private var terrainMesh: Mesh? = null

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val childMatrix = FloatArray(16)
    private val projVecIn = FloatArray(4)
    private val projVecOut = FloatArray(4)

    // World shader locations
    private var uMvp = 0
    private var uModel = 0
    private var uSunDir = 0
    private var uSunColor = 0
    private var uSkyAmb = 0
    private var uGroundAmb = 0
    private var uFogColor = 0
    private var uFogDensity = 0
    private var uCameraPos = 0
    private var uTint = 0
    private var uEmissive = 0
    private var uAlpha = 0
    private var uDetailMode = 0
    private var uTime = 0
    private var uCutawayFocus = 0
    private var uCutawayRadius = 0
    private var aPos = 0
    private var aNormal = 0
    private var aColor = 0

    // Outline shader locations
    private var outUMvp = 0
    private var outUThickness = 0
    private var outUColor = 0
    private var outAPos = 0
    private var outANormal = 0

    // Sky shader locations
    private var skyUMvp = 0
    private var skyAPos = 0
    private var skyUTop = 0
    private var skyUHorizon = 0
    private var skyUBottom = 0
    private var skyUSunDir = 0
    private var skyUSunCol = 0
    private var skyUTime = 0

    // Textured alpha-cutout foliage shader locations
    private var texUMvp = 0
    private var texUModel = 0
    private var texUTime = 0
    private var texUWind = 0
    private var texUTexture = 0
    private var texUSunDir = 0
    private var texUSunCol = 0
    private var texUSkyAmb = 0
    private var texUGroundAmb = 0
    private var texUFogColor = 0
    private var texUFogDensity = 0
    private var texUCameraPos = 0
    private var texUAlpha = 0
    private var texAPos = 0
    private var texANormal = 0
    private var texAUv = 0

    // GLB imported 3D hero shader locations
    private var glbUMvp = 0
    private var glbUModel = 0
    private var glbUTexture = 0
    private var glbUHasTex = 0
    private var glbUBaseColor = 0
    private var glbUSunDir = 0
    private var glbUSunCol = 0
    private var glbUSkyAmb = 0
    private var glbUGroundAmb = 0
    private var glbUFogColor = 0
    private var glbUFogDensity = 0
    private var glbUCameraPos = 0
    private var glbUHitFlash = 0
    private var glbUClassTint = 0
    private var glbUCutawayFocus = 0
    private var glbUCutawayRadius = 0
    private var glbUAlpha = 0
    private var glbAPos = 0
    private var glbANormal = 0
    private var glbAUv = 0
    private var glbASkinWeights = 0
    private var glbUBones = 0

    private var viewWidth = 1
    private var viewHeight = 1
    private var lastFrameNs = System.nanoTime()
    private var hudEmitAccum = 0f

    private class ZoneAtmosphere(
        val top: FloatArray,
        val horizon: FloatArray,
        val bottom: FloatArray,
        val sunDir: FloatArray,
        val sunCol: FloatArray,
        val skyAmb: FloatArray,
        val groundAmb: FloatArray,
        val fogDensity: Float,
        val moteColor: FloatArray
    )

    private val rominaAtm = ZoneAtmosphere(
        top = floatArrayOf(0.14f, 0.54f, 0.96f),
        horizon = floatArrayOf(0.76f, 0.92f, 1.0f),
        bottom = floatArrayOf(0.55f, 0.78f, 0.62f),
        sunDir = floatArrayOf(0.52f, 0.78f, 0.42f),
        sunCol = floatArrayOf(1.0f, 0.97f, 0.85f),
        skyAmb = floatArrayOf(0.58f, 0.70f, 0.84f),
        groundAmb = floatArrayOf(0.32f, 0.40f, 0.28f),
        fogDensity = 0.0105f,
        moteColor = floatArrayOf(1.0f, 0.94f, 0.62f)
    )
    private val forestAtm = ZoneAtmosphere(
        top = floatArrayOf(0.06f, 0.28f, 0.44f),
        horizon = floatArrayOf(0.32f, 0.68f, 0.66f),
        bottom = floatArrayOf(0.14f, 0.34f, 0.28f),
        sunDir = floatArrayOf(-0.35f, 0.72f, 0.52f),
        sunCol = floatArrayOf(0.80f, 1.0f, 0.92f),
        skyAmb = floatArrayOf(0.34f, 0.58f, 0.60f),
        groundAmb = floatArrayOf(0.16f, 0.28f, 0.22f),
        fogDensity = 0.0145f,
        moteColor = floatArrayOf(0.38f, 1.0f, 0.90f)
    )
    private val canyonAtm = ZoneAtmosphere(
        top = floatArrayOf(0.24f, 0.08f, 0.14f),
        horizon = floatArrayOf(0.84f, 0.36f, 0.20f),
        bottom = floatArrayOf(0.38f, 0.14f, 0.10f),
        sunDir = floatArrayOf(0.45f, 0.55f, -0.60f),
        sunCol = floatArrayOf(1.0f, 0.72f, 0.42f),
        skyAmb = floatArrayOf(0.54f, 0.32f, 0.28f),
        groundAmb = floatArrayOf(0.36f, 0.16f, 0.12f),
        fogDensity = 0.0135f,
        moteColor = floatArrayOf(1.0f, 0.58f, 0.18f)
    )
    private val snowAtm = ZoneAtmosphere(
        top = floatArrayOf(0.18f, 0.42f, 0.78f),
        horizon = floatArrayOf(0.82f, 0.91f, 1.0f),
        bottom = floatArrayOf(0.66f, 0.78f, 0.92f),
        sunDir = floatArrayOf(0.38f, 0.68f, 0.55f),
        sunCol = floatArrayOf(1.0f, 0.98f, 0.95f),
        skyAmb = floatArrayOf(0.68f, 0.78f, 0.94f),
        groundAmb = floatArrayOf(0.48f, 0.56f, 0.68f),
        fogDensity = 0.0085f,
        moteColor = floatArrayOf(0.95f, 0.98f, 1.0f)
    )
    private val dungeonAtms: Array<ZoneAtmosphere> = arrayOf(
        // Floor 1: dusty violet-slate
        ZoneAtmosphere(
            top = floatArrayOf(0.06f, 0.05f, 0.11f), horizon = floatArrayOf(0.16f, 0.13f, 0.22f),
            bottom = floatArrayOf(0.08f, 0.07f, 0.11f), sunDir = floatArrayOf(0.25f, 0.85f, 0.40f),
            sunCol = floatArrayOf(1.0f, 0.84f, 0.62f), skyAmb = floatArrayOf(0.38f, 0.39f, 0.54f),
            groundAmb = floatArrayOf(0.24f, 0.19f, 0.17f), fogDensity = 0.0155f, moteColor = floatArrayOf(1.0f, 0.68f, 0.26f)
        ),
        // Floor 2: cool sapphire mist
        ZoneAtmosphere(
            top = floatArrayOf(0.04f, 0.07f, 0.14f), horizon = floatArrayOf(0.11f, 0.16f, 0.26f),
            bottom = floatArrayOf(0.06f, 0.09f, 0.14f), sunDir = floatArrayOf(0.22f, 0.86f, 0.42f),
            sunCol = floatArrayOf(0.92f, 0.88f, 0.72f), skyAmb = floatArrayOf(0.34f, 0.42f, 0.58f),
            groundAmb = floatArrayOf(0.18f, 0.20f, 0.24f), fogDensity = 0.0160f, moteColor = floatArrayOf(0.46f, 0.78f, 1.0f)
        ),
        // Floor 3: emerald-moss gloom
        ZoneAtmosphere(
            top = floatArrayOf(0.04f, 0.09f, 0.08f), horizon = floatArrayOf(0.11f, 0.20f, 0.18f),
            bottom = floatArrayOf(0.06f, 0.10f, 0.09f), sunDir = floatArrayOf(0.26f, 0.84f, 0.38f),
            sunCol = floatArrayOf(0.96f, 0.88f, 0.64f), skyAmb = floatArrayOf(0.32f, 0.48f, 0.44f),
            groundAmb = floatArrayOf(0.18f, 0.24f, 0.20f), fogDensity = 0.0165f, moteColor = floatArrayOf(0.38f, 0.96f, 0.64f)
        ),
        // Floor 4: warm amber-bronze checkpoint
        ZoneAtmosphere(
            top = floatArrayOf(0.09f, 0.06f, 0.05f), horizon = floatArrayOf(0.22f, 0.15f, 0.11f),
            bottom = floatArrayOf(0.11f, 0.08f, 0.06f), sunDir = floatArrayOf(0.28f, 0.82f, 0.42f),
            sunCol = floatArrayOf(1.0f, 0.82f, 0.54f), skyAmb = floatArrayOf(0.48f, 0.40f, 0.36f),
            groundAmb = floatArrayOf(0.28f, 0.20f, 0.15f), fogDensity = 0.0145f, moteColor = floatArrayOf(1.0f, 0.78f, 0.30f)
        ),
        // Floor 5: crimson-amber treasure vault
        ZoneAtmosphere(
            top = floatArrayOf(0.11f, 0.05f, 0.07f), horizon = floatArrayOf(0.25f, 0.13f, 0.14f),
            bottom = floatArrayOf(0.12f, 0.06f, 0.06f), sunDir = floatArrayOf(0.24f, 0.84f, 0.44f),
            sunCol = floatArrayOf(1.0f, 0.80f, 0.48f), skyAmb = floatArrayOf(0.48f, 0.34f, 0.36f),
            groundAmb = floatArrayOf(0.30f, 0.18f, 0.15f), fogDensity = 0.0155f, moteColor = floatArrayOf(1.0f, 0.58f, 0.22f)
        ),
        // Floor 6: deep obsidian-violet gauntlet
        ZoneAtmosphere(
            top = floatArrayOf(0.05f, 0.03f, 0.09f), horizon = floatArrayOf(0.15f, 0.09f, 0.20f),
            bottom = floatArrayOf(0.07f, 0.05f, 0.09f), sunDir = floatArrayOf(0.20f, 0.86f, 0.38f),
            sunCol = floatArrayOf(1.0f, 0.72f, 0.56f), skyAmb = floatArrayOf(0.36f, 0.30f, 0.46f),
            groundAmb = floatArrayOf(0.22f, 0.14f, 0.18f), fogDensity = 0.0170f, moteColor = floatArrayOf(0.86f, 0.42f, 1.0f)
        ),
        // Floor 7: Grand Boss Sanctum (obsidian-crimson)
        ZoneAtmosphere(
            top = floatArrayOf(0.09f, 0.02f, 0.05f), horizon = floatArrayOf(0.24f, 0.07f, 0.12f),
            bottom = floatArrayOf(0.10f, 0.04f, 0.06f), sunDir = floatArrayOf(0.18f, 0.88f, 0.36f),
            sunCol = floatArrayOf(1.0f, 0.66f, 0.46f), skyAmb = floatArrayOf(0.46f, 0.26f, 0.30f),
            groundAmb = floatArrayOf(0.28f, 0.12f, 0.14f), fogDensity = 0.0140f, moteColor = floatArrayOf(1.0f, 0.34f, 0.26f)
        )
    )

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glClearColor(rominaAtm.horizon[0], rominaAtm.horizon[1], rominaAtm.horizon[2], 1f)

        heroGlbModel?.release(); heroGlbModel = null
        medievalSwordModel?.release(); medievalSwordModel = null
        tenebraSwordModel?.release(); tenebraSwordModel = null
        medievalShieldModel?.release(); medievalShieldModel = null
        wolfGlbModel?.release(); wolfGlbModel = null
        horseGlbModel?.release(); horseGlbModel = null
        dragonGlbModel?.release(); dragonGlbModel = null
        magmaHoundGlbModel?.release(); magmaHoundGlbModel = null
        npcGlbModel?.release(); npcGlbModel = null
        npcSwordsmanGlbModel?.release(); npcSwordsmanGlbModel = null
        npcSchoolBoyGlbModel?.release(); npcSchoolBoyGlbModel = null
        goblinGlbModel?.release(); goblinGlbModel = null
        vulkarosGlbModel?.release(); vulkarosGlbModel = null
        caveTrollGlbModel?.release(); caveTrollGlbModel = null
        iceMonsterGlbModel?.release(); iceMonsterGlbModel = null
        snowVillageMesh?.release(); snowVillageMesh = null
        winterVillageMesh?.release(); winterVillageMesh = null
        volcanoIslandGlbModel?.release(); volcanoIslandGlbModel = null
        shroomGlbModel?.release(); shroomGlbModel = null; shroomAnimator = null
        portalGlbModel?.release(); portalGlbModel = null
        portalSwirlTex = 0
        releaseNatureArray(oakNatureMeshes)
        releaseNatureArray(birchNatureMeshes)
        releaseNatureArray(spruceNatureMeshes)
        releaseNatureArray(sakuraNatureMeshes)
        releaseNatureArray(shrubNatureMeshes)
        releaseNatureArray(meadowRockMeshes)
        releaseNatureArray(volcanicRockMeshes)
        releaseNatureArray(flowerNatureMeshes)
        releaseNatureArray(grassNatureMeshes)
        releaseNatureArray(reedNatureMesh)
        releaseNatureArray(fernNatureMesh)
        releaseNatureArray(hostaNatureMesh)
        releaseNatureArray(succulentNatureMesh)
        releaseNatureArray(mushroomNatureMeshes)
        releaseNatureArray(lavenderMushroomMesh)
        villagePropModels.values.forEach { it.release() }
        villagePropModels.clear()
        castleModels.values.forEach { it.release() }
        castleModels.clear()
        dungeonModels.values.forEach { it.release() }
        dungeonModels.clear()
        palmLeavesTex = 0; oakLeavesTex = 0; pineLeavesTex = 0
        birchLeavesTex = 0; mapleLeavesTex = 0; flowersTex = 0; grassTex = 0
        palmTrunkTex = 0; oakBarkTex = 0; pineBarkTex = 0
        birchBarkTex = 0; mapleBarkTex = 0; rocksTex = 0
        TerrainMath.releaseWinterHeightMap()
        TerrainMath.releaseVolcanoHeightMap()
        TerrainMath.releaseSnowWalls()
        TerrainMath.releaseWinterWalls()
        TerrainMath.releaseVolcanoWalls()
        initStep = 0
        engineReady = false
        coreLoadStep = 0
        activeAssetZone = null
        zoneLoadQueue.clear()
        terrainMesh = null
        loadedTerrainZone = null
        lastFrameNs = System.nanoTime()
    }

    private fun advanceEngineInit() {
        when (initStep) {
            0 -> {
                // Frame 0: present immediately with zero blocking shader/mesh work
                initStep = 1
            }
            1 -> {
                worldShader = ShaderProgram(ShaderProgram.WORLD_VERTEX_SHADER, ShaderProgram.WORLD_FRAGMENT_SHADER)
                outlineShader = ShaderProgram(ShaderProgram.OUTLINE_VERTEX_SHADER, ShaderProgram.OUTLINE_FRAGMENT_SHADER)
                skyShader = ShaderProgram(ShaderProgram.SKY_VERTEX_SHADER, ShaderProgram.SKY_FRAGMENT_SHADER)

                uMvp = worldShader.uniform("uMvpMatrix")
                uModel = worldShader.uniform("uModelMatrix")
                uSunDir = worldShader.uniform("uSunDir")
                uSunColor = worldShader.uniform("uSunColor")
                uSkyAmb = worldShader.uniform("uSkyAmbient")
                uGroundAmb = worldShader.uniform("uGroundAmbient")
                uFogColor = worldShader.uniform("uFogColor")
                uFogDensity = worldShader.uniform("uFogDensity")
                uCameraPos = worldShader.uniform("uCameraPos")
                uTint = worldShader.uniform("uTint")
                uEmissive = worldShader.uniform("uEmissive")
                uAlpha = worldShader.uniform("uAlpha")
                uDetailMode = worldShader.uniform("uDetailMode")
                uTime = worldShader.uniform("uTime")
                uCutawayFocus = worldShader.uniform("uCutawayFocus")
                uCutawayRadius = worldShader.uniform("uCutawayRadius")
                aPos = worldShader.attrib("aPosition")
                aNormal = worldShader.attrib("aNormal")
                aColor = worldShader.attrib("aColor")

                outUMvp = outlineShader.uniform("uMvpMatrix")
                outUThickness = outlineShader.uniform("uOutlineThickness")
                outUColor = outlineShader.uniform("uOutlineColor")
                outAPos = outlineShader.attrib("aPosition")
                outANormal = outlineShader.attrib("aNormal")

                skyUMvp = skyShader.uniform("uMvpMatrix")
                skyAPos = skyShader.attrib("aPosition")
                skyUTop = skyShader.uniform("uTopColor")
                skyUHorizon = skyShader.uniform("uHorizonColor")
                skyUBottom = skyShader.uniform("uBottomColor")
                skyUSunDir = skyShader.uniform("uSunDir")
                skyUSunCol = skyShader.uniform("uSunColor")
                skyUTime = skyShader.uniform("uTime")
                initStep = 2
            }
            2 -> {
                texturedShader = ShaderProgram(ShaderProgram.TEXTURED_VERTEX_SHADER, ShaderProgram.TEXTURED_FRAGMENT_SHADER)
                glbShader = ShaderProgram(ShaderProgram.GLB_VERTEX_SHADER, ShaderProgram.GLB_FRAGMENT_SHADER)

                texUMvp = texturedShader.uniform("uMvpMatrix")
                texUModel = texturedShader.uniform("uModelMatrix")
                texUTime = texturedShader.uniform("uTime")
                texUWind = texturedShader.uniform("uWindStrength")
                texUTexture = texturedShader.uniform("uTexture")
                texUSunDir = texturedShader.uniform("uSunDir")
                texUSunCol = texturedShader.uniform("uSunColor")
                texUSkyAmb = texturedShader.uniform("uSkyAmbient")
                texUGroundAmb = texturedShader.uniform("uGroundAmbient")
                texUFogColor = texturedShader.uniform("uFogColor")
                texUFogDensity = texturedShader.uniform("uFogDensity")
                texUCameraPos = texturedShader.uniform("uCameraPos")
                texUAlpha = texturedShader.uniform("uAlpha")
                texAPos = texturedShader.attrib("aPosition")
                texANormal = texturedShader.attrib("aNormal")
                texAUv = texturedShader.attrib("aUv")

                glbUMvp = glbShader.uniform("uMvpMatrix")
                glbUModel = glbShader.uniform("uModelMatrix")
                glbUTexture = glbShader.uniform("uTexture")
                glbUHasTex = glbShader.uniform("uHasTexture")
                glbUBaseColor = glbShader.uniform("uBaseColor")
                glbUSunDir = glbShader.uniform("uSunDir")
                glbUSunCol = glbShader.uniform("uSunColor")
                glbUSkyAmb = glbShader.uniform("uSkyAmbient")
                glbUGroundAmb = glbShader.uniform("uGroundAmbient")
                glbUFogColor = glbShader.uniform("uFogColor")
                glbUFogDensity = glbShader.uniform("uFogDensity")
                glbUCameraPos = glbShader.uniform("uCameraPos")
                glbUHitFlash = glbShader.uniform("uHitFlash")
                glbUClassTint = glbShader.uniform("uClassTint")
                glbUCutawayFocus = glbShader.uniform("uCutawayFocus")
                glbUCutawayRadius = glbShader.uniform("uCutawayRadius")
                glbUAlpha = glbShader.uniform("uAlpha")
                glbAPos = glbShader.attrib("aPosition")
                glbANormal = glbShader.attrib("aNormal")
                glbAUv = glbShader.attrib("aUv")
                glbASkinWeights = glbShader.attrib("aSkinWeights")
                glbUBones = glbShader.uniform("uBones[0]")
                if (glbUBones < 0) glbUBones = glbShader.uniform("uBones")
                glbShader.use()
                GLES20.glUniform1f(glbUCutawayRadius, 0f)
                GLES20.glUniform1f(glbUAlpha, 1f)

                portalSwirlShader = ShaderProgram(
                    ShaderProgram.PORTAL_SWIRL_VERTEX_SHADER,
                    ShaderProgram.PORTAL_SWIRL_FRAGMENT_SHADER
                )
                psUMvp = portalSwirlShader.uniform("uMvpMatrix")
                psUTexture = portalSwirlShader.uniform("uTexture")
                psUColor = portalSwirlShader.uniform("uColor")
                psUAlpha = portalSwirlShader.uniform("uAlpha")
                psUPulse = portalSwirlShader.uniform("uPulse")
                psAPos = portalSwirlShader.attrib("aPosition")
                psAUv = portalSwirlShader.attrib("aUv")
                initStep = 3
            }
            3 -> {
                meshes = GameMeshes()
                initStep = 4
            }
            4 -> {
                val zone = synchronized(simulation.lock) { simulation.currentZone }
                if (zone != ZoneId.WINTER_VILLAGE && zone != ZoneId.VOLCANO_ISLAND && zone != ZoneId.ROMINA_DUNGEON) {
                    terrainMesh = TerrainMath.buildTerrainMesh(zone)
                    loadedTerrainZone = zone
                } else {
                    terrainMesh = null
                    loadedTerrainZone = null
                }
                engineReady = true
                initStep = 5
            }
        }
    }

    private fun deleteTex(id: Int): Int {
        if (id != 0) GLES20.glDeleteTextures(1, intArrayOf(id), 0)
        return 0
    }

    /**
     * Frees every GLB model, baked village mesh, animator, and OpenGL texture not used by [zone].
     * Shared assets that are still required by the new zone stay resident to avoid reload stutter.
     */
    private fun unloadUnusedZoneAssets(zone: ZoneId) {
        val needWolf = zone == ZoneId.ROMINA || zone.isRominaDungeon
        val needShroom = zone == ZoneId.ROMINA || zone == ZoneId.EMERALD_FOREST || zone == ZoneId.ROMINA_DUNGEON
        val needDragon = zone == ZoneId.EMBER_CANYON
        val needVolcanoMobs = zone == ZoneId.EMBER_CANYON || zone == ZoneId.VOLCANO_ISLAND
        val needGoblin = zone == ZoneId.EMERALD_FOREST || zone == ZoneId.EMERALD_CASTLE || zone.isRominaDungeon
        val needTroll = zone == ZoneId.EMERALD_FOREST || zone == ZoneId.EMERALD_CASTLE || zone.isRominaDungeon
        val needIceMonster = zone == ZoneId.SNOW_VILLAGE || zone == ZoneId.WINTER_VILLAGE
        val needNpcAdv = zone == ZoneId.ROMINA || zone == ZoneId.SNOW_VILLAGE || zone == ZoneId.WINTER_VILLAGE || zone == ZoneId.VOLCANO_ISLAND
        val needNpcSword = zone == ZoneId.ROMINA || zone == ZoneId.EMBER_CANYON || zone == ZoneId.WINTER_VILLAGE || zone == ZoneId.EMERALD_CASTLE || zone == ZoneId.ROMINA_DUNGEON
        val needNpcBoy = zone == ZoneId.ROMINA || zone == ZoneId.EMERALD_FOREST || zone == ZoneId.SNOW_VILLAGE || zone == ZoneId.ROMINA_DUNGEON
        val needSnowVillage = zone == ZoneId.SNOW_VILLAGE
        val needWinterVillage = zone == ZoneId.WINTER_VILLAGE
        val needVolcanoIsland = zone == ZoneId.VOLCANO_ISLAND
        val needCastle = zone == ZoneId.EMERALD_CASTLE
        val needDungeon = zone.isRominaDungeon

        if (!needWolf) { wolfGlbModel?.release(); wolfGlbModel = null }
        if (!needShroom) { shroomGlbModel?.release(); shroomGlbModel = null; shroomAnimator = null }
        if (!needDragon) { dragonGlbModel?.release(); dragonGlbModel = null; dragonAnimator = null }
        if (!needVolcanoMobs) {
            magmaHoundGlbModel?.release(); magmaHoundGlbModel = null; magmaHoundAnimator = null
            vulkarosGlbModel?.release(); vulkarosGlbModel = null
        }
        if (!needGoblin) { goblinGlbModel?.release(); goblinGlbModel = null }
        if (!needTroll) { caveTrollGlbModel?.release(); caveTrollGlbModel = null }
        if (!needIceMonster) { iceMonsterGlbModel?.release(); iceMonsterGlbModel = null }
        if (!needNpcAdv) { npcGlbModel?.release(); npcGlbModel = null }
        if (!needNpcSword) { npcSwordsmanGlbModel?.release(); npcSwordsmanGlbModel = null }
        if (!needNpcBoy) { npcSchoolBoyGlbModel?.release(); npcSchoolBoyGlbModel = null }
        if (!needSnowVillage) {
            snowVillageMesh?.release(); snowVillageMesh = null
            TerrainMath.releaseSnowWalls()
        }
        if (!needWinterVillage) {
            winterVillageMesh?.release(); winterVillageMesh = null
            TerrainMath.releaseWinterHeightMap()
            TerrainMath.releaseWinterWalls()
        }
        if (!needVolcanoIsland) {
            volcanoIslandGlbModel?.release(); volcanoIslandGlbModel = null
            TerrainMath.releaseVolcanoHeightMap()
            TerrainMath.releaseVolcanoWalls()
        }
        if (!needCastle) {
            castleModels.values.forEach { it.release() }
            castleModels.clear()
        }
        if (!needDungeon) {
            dungeonModels.values.forEach { it.release() }
            dungeonModels.clear()
        }
        if (needWinterVillage || needVolcanoIsland) {
            // Custom sculpted GLB/SVLG zones supply their own ground, lake/ocean, and hills
            terrainMesh = null
            loadedTerrainZone = null
        }

        val needPalm = zone == ZoneId.ROMINA
        val needForestFlora = zone == ZoneId.ROMINA || zone == ZoneId.EMERALD_FOREST || zone == ZoneId.EMERALD_CASTLE
        val needMapleAndRocks = needForestFlora || zone == ZoneId.EMBER_CANYON

        if (!needPalm) {
            palmLeavesTex = deleteTex(palmLeavesTex)
            palmTrunkTex = deleteTex(palmTrunkTex)
        }
        if (!needForestFlora) {
            oakLeavesTex = deleteTex(oakLeavesTex)
            oakBarkTex = deleteTex(oakBarkTex)
            pineLeavesTex = deleteTex(pineLeavesTex)
            pineBarkTex = deleteTex(pineBarkTex)
            birchLeavesTex = deleteTex(birchLeavesTex)
            birchBarkTex = deleteTex(birchBarkTex)
            flowersTex = deleteTex(flowersTex)
            grassTex = deleteTex(grassTex)
            releaseNatureArray(oakNatureMeshes)
            releaseNatureArray(birchNatureMeshes)
            releaseNatureArray(spruceNatureMeshes)
            releaseNatureArray(shrubNatureMeshes)
            releaseNatureArray(meadowRockMeshes)
            releaseNatureArray(flowerNatureMeshes)
            releaseNatureArray(reedNatureMesh)
            releaseNatureArray(fernNatureMesh)
            releaseNatureArray(hostaNatureMesh)
            releaseNatureArray(mushroomNatureMeshes)
            releaseNatureArray(lavenderMushroomMesh)
        }
        if (!needMapleAndRocks) {
            mapleLeavesTex = deleteTex(mapleLeavesTex)
            mapleBarkTex = deleteTex(mapleBarkTex)
            rocksTex = deleteTex(rocksTex)
            releaseNatureArray(sakuraNatureMeshes)
            releaseNatureArray(volcanicRockMeshes)
            releaseNatureArray(grassNatureMeshes)
            releaseNatureArray(succulentNatureMesh)
        }
    }

    /**
     * Streams only the models & textures required by [zone], one small slice per frame.
     */
    private fun enqueueZoneAssets(zone: ZoneId) {
        zoneLoadQueue.clear()
        // Priority 1: Villages so the new scene geometry pops in immediately
        if (zone == ZoneId.SNOW_VILLAGE) {
            TerrainMath.loadSnowWalls(context, "models/snow_village_walls.bin")
            if (snowVillageMesh == null) {
                zoneLoadQueue.add { snowVillageMesh = SnowVillageMesh.loadFromAssets(context, "models/snow_village.bin") }
            }
        }
        if (zone == ZoneId.WINTER_VILLAGE) {
            TerrainMath.loadWinterHeightMap(context, "models/winter_village_heights.bin")
            TerrainMath.loadWinterWalls(context, "models/winter_village_walls.bin")
            if (winterVillageMesh == null) {
                zoneLoadQueue.add { winterVillageMesh = SnowVillageMesh.loadFromAssets(context, "models/winter_village.bin") }
            }
        }
        if (zone == ZoneId.VOLCANO_ISLAND) {
            TerrainMath.loadVolcanoHeightMap(context, "models/volcano_island_heights.bin")
            TerrainMath.loadVolcanoWalls(context, "models/volcano_island_walls.bin")
            if (volcanoIslandGlbModel == null) {
                zoneLoadQueue.add {
                    volcanoIslandGlbModel = GlbModel.loadFromAssets(
                        context = context, assetPath = "models/volcano_island.glb",
                        useEmbeddedSkinWeights = false, preserveOrigin = true, maxTexDim = 512
                    )
                }
            }
        }

        if (zone == ZoneId.EMERALD_CASTLE) {
            for ((key, path) in castleAssets) {
                if (!castleModels.containsKey(key)) {
                    zoneLoadQueue.add {
                        GlbModel.loadFromAssets(
                            context = context, assetPath = path,
                            preserveOrigin = true, maxTexDim = 256
                        )?.let { castleModels[key] = it }
                    }
                }
            }
        }
        if (zone.isRominaDungeon) {
            for ((key, path) in dungeonAssets) {
                if (!dungeonModels.containsKey(key)) {
                    zoneLoadQueue.add {
                        GlbModel.loadFromAssets(
                            context = context, assetPath = path,
                            preserveOrigin = true, maxTexDim = 256
                        )?.let { dungeonModels[key] = it }
                    }
                }
            }
        }
        if (zone == ZoneId.ROMINA || zone == ZoneId.SNOW_VILLAGE || zone == ZoneId.WINTER_VILLAGE) {
            for ((kind, path) in villagePropAssets) {
                if (!villagePropModels.containsKey(kind)) {
                    zoneLoadQueue.add {
                        GlbModel.loadFromAssets(
                            context = context, assetPath = path,
                            preserveOrigin = true, maxTexDim = 256
                        )?.let { villagePropModels[kind] = it }
                    }
                }
            }
        }
        // Priority 2: NPCs visible in this zone
        if ((zone == ZoneId.ROMINA || zone == ZoneId.SNOW_VILLAGE || zone == ZoneId.WINTER_VILLAGE || zone == ZoneId.VOLCANO_ISLAND) && npcGlbModel == null) {
            zoneLoadQueue.add {
                npcGlbModel = GlbModel.loadFromAssets(
                    context = context, assetPath = "models/npc_adventurer.glb",
                    targetHeight = 1.98f, enableNpcRig = true, npcRigVariant = 0,
                    useEmbeddedSkinWeights = true, preserveOrigin = false, maxTexDim = 512
                )
            }
        }
        if ((zone == ZoneId.ROMINA || zone == ZoneId.EMBER_CANYON || zone == ZoneId.WINTER_VILLAGE || zone == ZoneId.EMERALD_CASTLE || zone == ZoneId.ROMINA_DUNGEON) && npcSwordsmanGlbModel == null) {
            zoneLoadQueue.add {
                npcSwordsmanGlbModel = GlbModel.loadFromAssets(
                    context = context, assetPath = "models/npc_swordsman.glb",
                    targetHeight = 2.04f, enableNpcRig = true, npcRigVariant = 1,
                    useEmbeddedSkinWeights = true, preserveOrigin = false, maxTexDim = 512
                )
            }
        }
        if ((zone == ZoneId.ROMINA || zone == ZoneId.EMERALD_FOREST || zone == ZoneId.SNOW_VILLAGE || zone == ZoneId.ROMINA_DUNGEON) && npcSchoolBoyGlbModel == null) {
            zoneLoadQueue.add {
                npcSchoolBoyGlbModel = GlbModel.loadFromAssets(
                    context = context, assetPath = "models/npc_schoolboy.glb",
                    targetHeight = 2.00f, enableNpcRig = true, npcRigVariant = 2,
                    useEmbeddedSkinWeights = true, preserveOrigin = false, maxTexDim = 512
                )
            }
        }

        // Priority 3: Monsters & bosses in this zone only
        if (zone == ZoneId.ROMINA || zone == ZoneId.EMERALD_FOREST || zone.isRominaDungeon) {
            if (wolfGlbModel == null) {
                zoneLoadQueue.add {
                    wolfGlbModel = GlbModel.loadFromAssets(
                        context = context, assetPath = "models/wolf_monster.glb",
                        targetHeight = 2.35f, enableHeroRig = false, enableWolfRig = true, maxTexDim = 512
                    )
                }
            }
            if (shroomAnimator == null) {
                zoneLoadQueue.add { shroomAnimator = DragonAnimator.loadFromAssets(context, "animations/mushroom_anims.bin") }
            }
            if (shroomGlbModel == null) {
                zoneLoadQueue.add {
                    shroomGlbModel = GlbModel.loadFromAssets(
                        context = context, assetPath = "models/mushroom_monster.glb",
                        useEmbeddedSkinWeights = true, preserveOrigin = true, maxTexDim = 512
                    )
                }
            }
        }
        if (zone == ZoneId.EMERALD_FOREST || zone == ZoneId.EMERALD_CASTLE || zone.isRominaDungeon) {
            if (caveTrollGlbModel == null) {
                zoneLoadQueue.add {
                    caveTrollGlbModel = GlbModel.loadFromAssets(
                        context = context, assetPath = "models/cave_troll.glb",
                        targetHeight = 2.95f, enableNpcRig = true, npcRigVariant = 4,
                        useEmbeddedSkinWeights = true, preserveOrigin = false, maxTexDim = 512
                    )
                }
            }
            if (goblinGlbModel == null) {
                zoneLoadQueue.add {
                    goblinGlbModel = GlbModel.loadFromAssets(
                        context = context, assetPath = "models/goblin_warrior.glb",
                        targetHeight = 2.08f, enableNpcRig = true, npcRigVariant = 3,
                        useEmbeddedSkinWeights = true, preserveOrigin = false, maxTexDim = 512
                    )
                }
            }
        }
        if (zone == ZoneId.EMBER_CANYON) {
            if (dragonAnimator == null) {
                zoneLoadQueue.add { dragonAnimator = DragonAnimator.loadFromAssets(context, "animations/dragon_anims.bin") }
            }
            if (dragonGlbModel == null) {
                zoneLoadQueue.add {
                    dragonGlbModel = GlbModel.loadFromAssets(
                        context = context, assetPath = "models/dragon_boss.glb",
                        useEmbeddedSkinWeights = true, preserveOrigin = true, maxTexDim = 512
                    )
                }
            }
        }
        if (zone == ZoneId.EMBER_CANYON || zone == ZoneId.VOLCANO_ISLAND) {
            if (magmaHoundAnimator == null) {
                zoneLoadQueue.add { magmaHoundAnimator = DragonAnimator.loadFromAssets(context, "animations/magma_hound_anims.bin") }
            }
            if (magmaHoundGlbModel == null) {
                zoneLoadQueue.add {
                    magmaHoundGlbModel = GlbModel.loadFromAssets(
                        context = context, assetPath = "models/magma_hound.glb",
                        useEmbeddedSkinWeights = true, preserveOrigin = true, maxTexDim = 512
                    )
                }
            }
            if (vulkarosGlbModel == null) {
                zoneLoadQueue.add {
                    vulkarosGlbModel = GlbModel.loadFromAssets(
                        context = context, assetPath = "models/vulkaros.glb",
                        targetHeight = 1.90f, enableNpcRig = true, npcRigVariant = 6,
                        useEmbeddedSkinWeights = true, preserveOrigin = true, maxTexDim = 512
                    )
                }
            }
        }
        if ((zone == ZoneId.SNOW_VILLAGE || zone == ZoneId.WINTER_VILLAGE) && iceMonsterGlbModel == null) {
            zoneLoadQueue.add {
                iceMonsterGlbModel = GlbModel.loadFromAssets(
                    context = context, assetPath = "models/ice_monster.glb",
                    targetHeight = 2.45f, enableNpcRig = true, npcRigVariant = 5,
                    useEmbeddedSkinWeights = true, preserveOrigin = false, maxTexDim = 512
                )
            }
        }

        // Priority 4: Nature textures actually rendered in this zone
        if (zone == ZoneId.ROMINA && (palmLeavesTex == 0 || palmTrunkTex == 0)) {
            zoneLoadQueue.add {
                if (palmLeavesTex == 0) palmLeavesTex = TexturedMesh.loadTextureFromAssets(context, "textures/palm_leaves.png", repeat = false, maxDim = 512)
                if (palmTrunkTex == 0) palmTrunkTex = TexturedMesh.loadTextureFromAssets(context, "textures/palm_trunk.jpg", repeat = true, maxDim = 512)
            }
        }
        if (zone == ZoneId.ROMINA || zone == ZoneId.EMERALD_FOREST || zone == ZoneId.EMERALD_CASTLE) {
            if (oakNatureMeshes[0] == null) {
                zoneLoadQueue.add {
                    oakNatureMeshes[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/oak_1.bin")
                    oakNatureMeshes[1] = SnowVillageMesh.loadFromAssets(context, "models/nature/oak_2.bin")
                    oakNatureMeshes[2] = SnowVillageMesh.loadFromAssets(context, "models/nature/oak_3.bin")
                }
            }
            if (spruceNatureMeshes[0] == null) {
                zoneLoadQueue.add {
                    spruceNatureMeshes[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/spruce_1.bin")
                    spruceNatureMeshes[1] = SnowVillageMesh.loadFromAssets(context, "models/nature/spruce_2.bin")
                    spruceNatureMeshes[2] = SnowVillageMesh.loadFromAssets(context, "models/nature/spruce_3.bin")
                }
            }
            if (birchNatureMeshes[0] == null || shrubNatureMeshes[0] == null) {
                zoneLoadQueue.add {
                    if (birchNatureMeshes[0] == null) {
                        birchNatureMeshes[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/birch_1.bin")
                        birchNatureMeshes[1] = SnowVillageMesh.loadFromAssets(context, "models/nature/birch_2.bin")
                    }
                    if (shrubNatureMeshes[0] == null) {
                        shrubNatureMeshes[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/shrub_boxwood.bin")
                        shrubNatureMeshes[1] = SnowVillageMesh.loadFromAssets(context, "models/nature/shrub_juniper.bin")
                        shrubNatureMeshes[2] = SnowVillageMesh.loadFromAssets(context, "models/nature/shrub_azalea.bin")
                    }
                }
            }
            if (meadowRockMeshes[0] == null || flowerNatureMeshes[0] == null) {
                zoneLoadQueue.add {
                    if (meadowRockMeshes[0] == null) {
                        meadowRockMeshes[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/rock_granite_1.bin")
                        meadowRockMeshes[1] = SnowVillageMesh.loadFromAssets(context, "models/nature/rock_granite_2.bin")
                        meadowRockMeshes[2] = SnowVillageMesh.loadFromAssets(context, "models/nature/rock_river_1.bin")
                    }
                    if (flowerNatureMeshes[0] == null) {
                        flowerNatureMeshes[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/flower_daisy.bin")
                        flowerNatureMeshes[1] = SnowVillageMesh.loadFromAssets(context, "models/nature/flower_tulip.bin")
                        flowerNatureMeshes[2] = SnowVillageMesh.loadFromAssets(context, "models/nature/flower_lavender.bin")
                    }
                }
            }
            if (fernNatureMesh[0] == null || mushroomNatureMeshes[0] == null) {
                zoneLoadQueue.add {
                    if (fernNatureMesh[0] == null) {
                        fernNatureMesh[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/foliage_fern.bin")
                        hostaNatureMesh[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/foliage_hosta.bin")
                        reedNatureMesh[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/grass_reed.bin")
                    }
                    if (mushroomNatureMeshes[0] == null) {
                        mushroomNatureMeshes[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/mushroom_agaric.bin")
                        mushroomNatureMeshes[1] = SnowVillageMesh.loadFromAssets(context, "models/nature/mushroom_forest.bin")
                        lavenderMushroomMesh[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/mushroom_lavender.bin")
                    }
                }
            }
        }
        if (zone == ZoneId.ROMINA || zone == ZoneId.EMERALD_FOREST || zone == ZoneId.EMERALD_CASTLE || zone == ZoneId.EMBER_CANYON) {
            if (sakuraNatureMeshes[0] == null) {
                zoneLoadQueue.add {
                    sakuraNatureMeshes[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/sakura_1.bin")
                    sakuraNatureMeshes[1] = SnowVillageMesh.loadFromAssets(context, "models/nature/sakura_2.bin")
                }
            }
            if (volcanicRockMeshes[0] == null || grassNatureMeshes[0] == null) {
                zoneLoadQueue.add {
                    if (volcanicRockMeshes[0] == null) {
                        volcanicRockMeshes[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/rock_sandstone_1.bin")
                        volcanicRockMeshes[1] = SnowVillageMesh.loadFromAssets(context, "models/nature/rock_slate_1.bin")
                        volcanicRockMeshes[2] = SnowVillageMesh.loadFromAssets(context, "models/nature/rock_slate_2.bin")
                    }
                    if (grassNatureMeshes[0] == null) {
                        grassNatureMeshes[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/grass_meadow.bin")
                        grassNatureMeshes[1] = SnowVillageMesh.loadFromAssets(context, "models/nature/grass_dry.bin")
                    }
                    if (succulentNatureMesh[0] == null) {
                        succulentNatureMesh[0] = SnowVillageMesh.loadFromAssets(context, "models/nature/foliage_succulent.bin")
                    }
                }
            }
        }
    }

    /**
     * Loads core hero assets once (1 small slice per frame), then streams only the active zone's
     * assets on demand and unloads everything from inactive zones to keep RAM/VRAM low.
     */
    private fun loadNextAssetSlice(zone: ZoneId) {
        if (coreLoadStep < 6) {
            when (coreLoadStep) {
                0 -> coreLoadStep = 1
                1 -> {
                    heroAnimator = HeroAnimator.loadFromAssets(context, "animations/hero_anims.bin")
                    monsterAnimator = MonsterAnimator.loadFromAssets(context, "animations/monster_anims.bin")
                    coreLoadStep = 2
                }
                2 -> {
                    heroGlbModel = GlbModel.loadFromAssets(
                        context = context, assetPath = "models/rpg_anime_hero.glb",
                        targetHeight = 2.02f, enableHeroRig = true, maxTexDim = 512
                    )
                    coreLoadStep = 3
                }
                3 -> {
                    medievalSwordModel = GlbModel.loadFromAssets(
                        context = context, assetPath = "models/medieval_sword.glb",
                        preserveOrigin = true, maxTexDim = 512
                    )
                    medievalShieldModel = GlbModel.loadFromAssets(
                        context = context, assetPath = "models/medieval_shield.glb",
                        preserveOrigin = true, maxTexDim = 512
                    )
                    coreLoadStep = 4
                }
                4 -> {
                    horseGlbModel = GlbModel.loadFromAssets(
                        context = context, assetPath = "models/horse_mount.glb",
                        preserveOrigin = true, maxTexDim = 512
                    )
                    coreLoadStep = 5
                }
                5 -> {
                    portalGlbModel = GlbModel.loadFromAssets(
                        context = context, assetPath = "models/portal.glb",
                        preserveOrigin = true, maxTexDim = 512, repeatTextures = true
                    )
                    portalSwirlTex = TexturedMesh.loadTextureFromAssets(
                        context, "textures/portal_swirl.png", repeat = false, maxDim = 256
                    )
                    coreLoadStep = 6
                }
            }
            return
        }

        if (simulation.equippedWeaponId == "wpn_tenebra" && tenebraSwordModel == null) {
            tenebraSwordModel = GlbModel.loadFromAssets(
                context = context, assetPath = "models/tenebra_mh3.glb",
                preserveOrigin = true, maxTexDim = 512
            )
        }

        if (activeAssetZone != zone) {
            unloadUnusedZoneAssets(zone)
            enqueueZoneAssets(zone)
            activeAssetZone = zone
        }

        if (zoneLoadQueue.isNotEmpty()) {
            zoneLoadQueue.removeFirst().invoke()
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
        val aspect = viewWidth.toFloat() / viewHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 50f, aspect, 0.5f, 240f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        if (!engineReady) {
            GLES20.glClearColor(rominaAtm.horizon[0], rominaAtm.horizon[1], rominaAtm.horizon[2], 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            advanceEngineInit()
            return
        }

        simulation.step(dt)
        val zone = synchronized(simulation.lock) { simulation.currentZone }
        loadNextAssetSlice(zone)
        if (zone != ZoneId.WINTER_VILLAGE && zone != ZoneId.VOLCANO_ISLAND && zone != ZoneId.ROMINA_DUNGEON && (loadedTerrainZone != zone || terrainMesh == null)) {
            terrainMesh = TerrainMath.buildTerrainMesh(zone)
            loadedTerrainZone = zone
        }

        val liveDungeonFloor = if (zone == ZoneId.ROMINA_DUNGEON) {
            synchronized(simulation.lock) { simulation.currentDungeonFloor }
        } else 1
        val atm = when (zone) {
            ZoneId.ROMINA -> rominaAtm
            ZoneId.EMERALD_FOREST, ZoneId.EMERALD_CASTLE -> forestAtm
            ZoneId.EMBER_CANYON, ZoneId.VOLCANO_ISLAND -> canyonAtm
            ZoneId.SNOW_VILLAGE, ZoneId.WINTER_VILLAGE -> snowAtm
            ZoneId.ROMINA_DUNGEON -> dungeonAtms[(liveDungeonFloor - 1).coerceIn(0, dungeonAtms.lastIndex)]
        }

        GLES20.glClearColor(atm.horizon[0], atm.horizon[1], atm.horizon[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val camPos: FloatArray
        val camTarget: FloatArray
        val heroX: Float
        val heroZ: Float
        val heroY: Float
        val preview: Boolean
        val time: Float

        synchronized(simulation.lock) {
            preview = simulation.isPreviewMode
            time = simulation.elapsedTime
            heroX = simulation.heroX
            heroZ = simulation.heroZ
            heroY = TerrainMath.getHeight(zone, heroX, heroZ)
            val dist = if (preview) 19.5f else simulation.cameraDistance
            val pitch = if (preview) 0.34f else simulation.cameraPitch.coerceIn(0.18f, 0.90f)
            val yaw = simulation.cameraYaw

            val focusX = if (preview) 0f else heroX
            val focusZ = if (preview) -7f else heroZ
            val focusY = if (preview) 2.5f else heroY + 1.55f

            val horiz = cos(pitch) * dist
            val cx = focusX + sin(yaw) * horiz
            val cz = focusZ + cos(yaw) * horiz
            val cy = (focusY + sin(pitch) * dist).coerceAtLeast(TerrainMath.getHeight(zone, cx, cz) + 1.6f)

            camPos = floatArrayOf(cx, cy, cz)
            camTarget = floatArrayOf(focusX, focusY, focusZ)
        }

        Matrix.setLookAtM(viewMatrix, 0, camPos[0], camPos[1], camPos[2], camTarget[0], camTarget[1], camTarget[2], 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 1. Sky dome with animated wispy anime clouds
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        skyShader.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camPos[0], camPos[1], camPos[2])
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(skyUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform3fv(skyUTop, 1, atm.top, 0)
        GLES20.glUniform3fv(skyUHorizon, 1, atm.horizon, 0)
        GLES20.glUniform3fv(skyUBottom, 1, atm.bottom, 0)
        GLES20.glUniform3fv(skyUSunDir, 1, atm.sunDir, 0)
        GLES20.glUniform3fv(skyUSunCol, 1, atm.sunCol, 0)
        GLES20.glUniform1f(skyUTime, time)
        meshes.skyDome.draw(skyAPos, -1, -1)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        // 2. Activate stylized cel-shaded world shader
        activateWorldShader(atm, camPos, time)

        // Distant floating fantasy islands for epic Arafesta horizon silhouette
        if (zone == ZoneId.ROMINA) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, -28f, 22f + sin(time * 0.6f) * 1.1f, -58f)
            Matrix.rotateM(modelMatrix, 0, time * 2f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 1.55f, 1.55f, 1.55f)
            drawMesh(meshes.floatingIsland, modelMatrix, 1f, 1f, 1f, 1f, 0.08f, 0f)

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 38f, 26f + cos(time * 0.5f) * 1.3f, -50f)
            Matrix.scaleM(modelMatrix, 0, 1.15f, 1.15f, 1.15f)
            drawMesh(meshes.floatingIsland, modelMatrix, 1f, 1f, 1f, 1f, 0.08f, 0f)
        }

        val isHeroMounted = synchronized(simulation.lock) { simulation.isMounted && horseGlbModel != null }
        val cutawayFocusY = heroY + if (isHeroMounted) 1.85f else 1.25f

        // High-res Terrain (skip in custom-terrain / multi-floor dungeon zones so slopes, stairs & lower floors show unobstructed)
        if (zone != ZoneId.WINTER_VILLAGE && zone != ZoneId.VOLCANO_ISLAND && zone != ZoneId.ROMINA_DUNGEON) {
            Matrix.setIdentityM(modelMatrix, 0)
            if (zone == ZoneId.SNOW_VILLAGE) {
                // Lower base plane slightly so the village's own snowy ground & roads never z-fight
                Matrix.translateM(modelMatrix, 0, 0f, -0.24f, 0f)
            }
            if (!preview) {
                GLES20.glUniform3f(uCutawayFocus, heroX, cutawayFocusY, heroZ)
                GLES20.glUniform1f(uCutawayRadius, 2.05f)
            } else {
                GLES20.glUniform1f(uCutawayRadius, 0f)
            }
            drawMesh(terrainMesh!!, modelMatrix, 1f, 1f, 1f, 1f, 0f, 1f)
            GLES20.glUniform1f(uCutawayRadius, 0f)
        }

        // Optimized baked Snowy Village 3D scenes (1 GPU draw call each, double-sided for thin roofs)
        if (zone == ZoneId.SNOW_VILLAGE || zone == ZoneId.WINTER_VILLAGE) {
            val villageMesh = if (zone == ZoneId.SNOW_VILLAGE) snowVillageMesh else winterVillageMesh
            villageMesh?.let { village ->
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
                GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
                GLES20.glUniform4f(uTint, 1f, 1f, 1f, 1f)
                GLES20.glUniform1f(uAlpha, 1f)
                GLES20.glUniform1f(uEmissive, if (zone == ZoneId.WINTER_VILLAGE) 0.08f else 0.06f)
                GLES20.glUniform1f(uDetailMode, 0f)
                if (!preview) {
                    GLES20.glUniform3f(uCutawayFocus, heroX, cutawayFocusY, heroZ)
                    GLES20.glUniform1f(uCutawayRadius, 2.15f)
                } else {
                    GLES20.glUniform1f(uCutawayRadius, 0f)
                }
                GLES20.glDisable(GLES20.GL_CULL_FACE)
                village.draw(aPos, aNormal, aColor)
                GLES20.glEnable(GLES20.GL_CULL_FACE)
                GLES20.glUniform1f(uCutawayRadius, 0f)
            }
        }

        // Streamed Volcano Island GLB scene (scaled cm -> m and aligned to ocean level Y = 0)
        if (zone == ZoneId.VOLCANO_ISLAND) {
            volcanoIslandGlbModel?.let { island ->
                glbShader.use()
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, 0f, 1.179f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.004f, 0.004f, 0.004f)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(glbUMvp, 1, false, mvpMatrix, 0)
                GLES20.glUniformMatrix4fv(glbUModel, 1, false, modelMatrix, 0)
                GLES20.glUniform3fv(glbUSunDir, 1, atm.sunDir, 0)
                GLES20.glUniform3fv(glbUSunCol, 1, atm.sunCol, 0)
                GLES20.glUniform3fv(glbUSkyAmb, 1, atm.skyAmb, 0)
                GLES20.glUniform3fv(glbUGroundAmb, 1, atm.groundAmb, 0)
                GLES20.glUniform3fv(glbUFogColor, 1, atm.horizon, 0)
                GLES20.glUniform1f(glbUFogDensity, atm.fogDensity * 0.65f)
                GLES20.glUniform3fv(glbUCameraPos, 1, camPos, 0)
                GLES20.glUniform1f(glbUHitFlash, 0f)
                GLES20.glUniform3f(glbUClassTint, 1f, 1f, 1f)
                GLES20.glUniform1f(glbUAlpha, 1f)
                if (!preview) {
                    GLES20.glUniform3f(glbUCutawayFocus, heroX, cutawayFocusY, heroZ)
                    GLES20.glUniform1f(glbUCutawayRadius, 2.15f)
                } else {
                    GLES20.glUniform1f(glbUCutawayRadius, 0f)
                }
                if (glbUBones >= 0) {
                    GLES20.glUniformMatrix4fv(glbUBones, GlbModel.MAX_SHADER_BONES, false, identityBonesFlat, 0)
                }
                GLES20.glDisable(GLES20.GL_CULL_FACE)
                island.draw(glbAPos, glbANormal, glbAUv, glbASkinWeights, glbUHasTex, glbUBaseColor, glbUTexture)
                GLES20.glEnable(GLES20.GL_CULL_FACE)
                GLES20.glUniform1f(glbUCutawayRadius, 0f)
                activateWorldShader(atm, camPos, time)
            }
        }

        // Modular medieval Emerald Castle scene (with smooth sightline cutaway dithering)
        if (zone == ZoneId.EMERALD_CASTLE && castleModels.isNotEmpty()) {
            drawEmeraldCastle(atm, camPos, time, heroX, cutawayFocusY, heroZ, preview)
        }

        // Continuous physical 7-floor Romina Dungeon (no teleports; render nearby floors & connecting stairs)
        if (zone == ZoneId.ROMINA_DUNGEON && dungeonModels.isNotEmpty()) {
            drawRominaDungeon(liveDungeonFloor, atm, camPos, time, heroX, cutawayFocusY, heroZ, preview)
        }

        synchronized(simulation.lock) {
            // Partition props into opaque props vs obstacles blocking camera->hero sightline
            val oakProps = ArrayList<ZoneProp>()
            val pineProps = ArrayList<ZoneProp>()
            val palmProps = ArrayList<ZoneProp>()
            val birchProps = ArrayList<ZoneProp>()
            val mapleProps = ArrayList<ZoneProp>()
            val bushProps = ArrayList<ZoneProp>()
            val flowerProps = ArrayList<ZoneProp>()
            val grassProps = ArrayList<ZoneProp>()
            val rockProps = ArrayList<ZoneProp>()
            val fernProps = ArrayList<ZoneProp>()
            val hostaProps = ArrayList<ZoneProp>()
            val succulentProps = ArrayList<ZoneProp>()
            val reedProps = ArrayList<ZoneProp>()
            val mushroomProps = ArrayList<ZoneProp>()
            val lavenderMushroomProps = ArrayList<ZoneProp>()

            val occlUntextured = ArrayList<Pair<ZoneProp, Float>>()
            val occlOakProps = ArrayList<Pair<ZoneProp, Float>>()
            val occlPineProps = ArrayList<Pair<ZoneProp, Float>>()
            val occlPalmProps = ArrayList<Pair<ZoneProp, Float>>()
            val occlBirchProps = ArrayList<Pair<ZoneProp, Float>>()
            val occlMapleProps = ArrayList<Pair<ZoneProp, Float>>()
            val occlBushProps = ArrayList<Pair<ZoneProp, Float>>()
            val occlRockProps = ArrayList<Pair<ZoneProp, Float>>()
            val occlFernProps = ArrayList<Pair<ZoneProp, Float>>()
            val occlReedProps = ArrayList<Pair<ZoneProp, Float>>()
            val occlVillageGlbProps = ArrayList<Pair<ZoneProp, Float>>()
            val occlPortals = ArrayList<Pair<com.example.game.PortalDef, Float>>()
            val villageGlbProps = ArrayList<ZoneProp>()

            for (prop in simulation.props) {
                val occAlpha = propOcclusionAlpha(prop, camPos, heroX, cutawayFocusY, heroZ, preview)
                val blocking = occAlpha < 0.99f
                when (prop.kind) {
                    PropKind.OAK_TREE -> {
                        if (oakNatureMeshes[0] != null) {
                            if (blocking) occlOakProps.add(prop to occAlpha) else oakProps.add(prop)
                        } else if (blocking) occlUntextured.add(prop to occAlpha) else drawUntexturedProp(prop, meshes.oakTree, 0f, 0f)
                    }
                    PropKind.PINE_TREE -> {
                        if (spruceNatureMeshes[0] != null) {
                            if (blocking) occlPineProps.add(prop to occAlpha) else pineProps.add(prop)
                        } else if (blocking) occlUntextured.add(prop to occAlpha) else drawUntexturedProp(prop, meshes.pineTree, 0f, 0f)
                    }
                    PropKind.PALM_TREE -> {
                        if (palmTrunkTex != 0 && palmLeavesTex != 0) {
                            if (blocking) occlPalmProps.add(prop to occAlpha) else palmProps.add(prop)
                        } else if (blocking) occlUntextured.add(prop to occAlpha) else drawUntexturedProp(prop, meshes.palmTrunk, 0f, 0f)
                    }
                    PropKind.BIRCH_TREE -> {
                        if (birchNatureMeshes[0] != null) {
                            if (blocking) occlBirchProps.add(prop to occAlpha) else birchProps.add(prop)
                        } else if (blocking) occlUntextured.add(prop to occAlpha) else drawUntexturedProp(prop, meshes.oakTree, 0f, 0f)
                    }
                    PropKind.MAPLE_TREE -> {
                        if (sakuraNatureMeshes[0] != null) {
                            if (blocking) occlMapleProps.add(prop to occAlpha) else mapleProps.add(prop)
                        } else if (blocking) occlUntextured.add(prop to occAlpha) else drawUntexturedProp(prop, meshes.oakTree, 0f, 0f)
                    }
                    PropKind.BUSH -> if (blocking) occlBushProps.add(prop to occAlpha) else bushProps.add(prop)
                    PropKind.GRASS_TUFT -> grassProps.add(prop)
                    PropKind.FLOWER -> flowerProps.add(prop)
                    PropKind.ROCK -> {
                        val hasRockPack = (zone == ZoneId.EMBER_CANYON && volcanicRockMeshes[0] != null) ||
                            (zone != ZoneId.EMBER_CANYON && meadowRockMeshes[0] != null)
                        if (hasRockPack) {
                            if (blocking) occlRockProps.add(prop to occAlpha) else rockProps.add(prop)
                        } else if (blocking) {
                            occlUntextured.add(prop to occAlpha)
                        } else {
                            drawUntexturedProp(prop, meshes.rock, 0f, 1f)
                        }
                    }
                    PropKind.NATURE_FERN -> if (blocking) occlFernProps.add(prop to occAlpha) else fernProps.add(prop)
                    PropKind.NATURE_HOSTA -> hostaProps.add(prop)
                    PropKind.NATURE_SUCCULENT -> succulentProps.add(prop)
                    PropKind.NATURE_REED -> if (blocking) occlReedProps.add(prop to occAlpha) else reedProps.add(prop)
                    PropKind.NATURE_MUSHROOM -> mushroomProps.add(prop)
                    PropKind.NATURE_MUSHROOM_LAVENDER -> lavenderMushroomProps.add(prop)
                    PropKind.COTTAGE -> if (blocking) occlUntextured.add(prop to occAlpha) else drawUntexturedProp(prop, meshes.cottage, 0f, 0f)
                    PropKind.MONUMENT -> {
                        if (blocking) {
                            occlUntextured.add(prop to occAlpha)
                        } else {
                            drawUntexturedProp(prop, meshes.monument, 0.22f, 2f)
                            GLES20.glDepthMask(false)
                            Matrix.setIdentityM(childMatrix, 0)
                            Matrix.translateM(childMatrix, 0, prop.x, prop.y + 0.94f, prop.z)
                            Matrix.rotateM(childMatrix, 0, time * 26f, 0f, 1f, 0f)
                            Matrix.scaleM(childMatrix, 0, 2.35f, 1f, 2.35f)
                            drawMesh(meshes.auraRuneRing, childMatrix, 0.45f, 0.94f, 1.0f, 0.65f, 0.85f, 0f)
                            GLES20.glDepthMask(true)
                        }
                    }
                    PropKind.LAMP_POST -> if (blocking) occlUntextured.add(prop to occAlpha) else drawUntexturedProp(prop, meshes.lampPost, 0.16f, 0f)
                    PropKind.CRYSTAL -> if (blocking) occlUntextured.add(prop to occAlpha) else drawUntexturedProp(prop, meshes.crystalShard, 0.72f, 2f)
                    PropKind.VOLCANIC_ARCH -> if (blocking) occlUntextured.add(prop to occAlpha) else drawUntexturedProp(prop, meshes.volcanicArch, 0.10f, 0f)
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
                    PropKind.PROP_PICKET_SNOW -> {
                        if (blocking) occlVillageGlbProps.add(prop to occAlpha) else villageGlbProps.add(prop)
                    }
                }
            }

            // Ground shadows for both opaque & camera-blocking trees/rocks/shrubs/props
            for (prop in oakProps) drawShadow(prop.x, prop.y, prop.z, 2.05f * prop.scale)
            for ((prop, _) in occlOakProps) drawShadow(prop.x, prop.y, prop.z, 2.05f * prop.scale)
            for (prop in birchProps) drawShadow(prop.x, prop.y, prop.z, 1.95f * prop.scale)
            for ((prop, _) in occlBirchProps) drawShadow(prop.x, prop.y, prop.z, 1.95f * prop.scale)
            for (prop in pineProps) drawShadow(prop.x, prop.y, prop.z, 1.45f * prop.scale)
            for ((prop, _) in occlPineProps) drawShadow(prop.x, prop.y, prop.z, 1.45f * prop.scale)
            for (prop in mapleProps) drawShadow(prop.x, prop.y, prop.z, 2.00f * prop.scale)
            for ((prop, _) in occlMapleProps) drawShadow(prop.x, prop.y, prop.z, 2.00f * prop.scale)
            for (prop in bushProps) drawShadow(prop.x, prop.y, prop.z, 0.85f * prop.scale)
            for ((prop, _) in occlBushProps) drawShadow(prop.x, prop.y, prop.z, 0.85f * prop.scale)
            for (prop in rockProps) drawShadow(prop.x, prop.y, prop.z, 1.05f * prop.scale)
            for ((prop, _) in occlRockProps) drawShadow(prop.x, prop.y, prop.z, 1.05f * prop.scale)
            for (prop in mushroomProps) drawShadow(prop.x, prop.y, prop.z, 0.42f * prop.scale)
            for (prop in lavenderMushroomProps) drawShadow(prop.x, prop.y, prop.z, 0.44f * prop.scale)

            // Batch-draw stylized low-poly nature pack assets (trees, shrubs, rocks, flowers, grass, reeds, foliage, mushrooms)
            val hasNewNature = oakProps.isNotEmpty() || pineProps.isNotEmpty() ||
                birchProps.isNotEmpty() || mapleProps.isNotEmpty() || bushProps.isNotEmpty() ||
                rockProps.isNotEmpty() || flowerProps.isNotEmpty() || grassProps.isNotEmpty() ||
                fernProps.isNotEmpty() || hostaProps.isNotEmpty() || succulentProps.isNotEmpty() ||
                reedProps.isNotEmpty() || mushroomProps.isNotEmpty() || lavenderMushroomProps.isNotEmpty()
            val isVolcanic = zone == ZoneId.EMBER_CANYON
            if (hasNewNature) {
                GLES20.glDisable(GLES20.GL_CULL_FACE)
                for (prop in oakProps) pickNatureMesh(oakNatureMeshes, prop)?.let { drawNatureMesh(it, prop) }
                for (prop in birchProps) pickNatureMesh(birchNatureMeshes, prop)?.let { drawNatureMesh(it, prop) }
                for (prop in pineProps) pickNatureMesh(spruceNatureMeshes, prop)?.let { drawNatureMesh(it, prop) }
                for (prop in mapleProps) pickNatureMesh(sakuraNatureMeshes, prop)?.let {
                    if (isVolcanic) drawNatureMesh(it, prop, 1f, 1.18f, 0.68f, 0.50f)
                    else drawNatureMesh(it, prop)
                }
                for (prop in bushProps) pickNatureMesh(shrubNatureMeshes, prop)?.let { drawNatureMesh(it, prop) }

                val rockSet = if (isVolcanic) volcanicRockMeshes else meadowRockMeshes
                for (prop in rockProps) {
                    val mesh = pickNatureMesh(rockSet, prop)
                    if (mesh != null) {
                        if (isVolcanic) drawNatureMesh(mesh, prop, 1f, 0.92f, 0.72f, 0.66f)
                        else drawNatureMesh(mesh, prop)
                    } else {
                        drawUntexturedProp(prop, meshes.rock, 0f, 1f)
                    }
                }
                for (prop in flowerProps) {
                    val mesh = pickNatureMesh(flowerNatureMeshes, prop)
                    if (mesh != null) drawNatureMesh(mesh, prop)
                    else drawUntexturedProp(prop, meshes.flowerPatch, 0.08f, 0f)
                }
                for (prop in grassProps) {
                    val grassMesh = when {
                        isVolcanic -> grassNatureMeshes[1] ?: grassNatureMeshes[0]
                        zone == ZoneId.ROMINA -> pickNatureMesh(grassNatureMeshes, prop)
                        else -> grassNatureMeshes[0]
                    }
                    if (grassMesh != null) drawNatureMesh(grassMesh, prop)
                }
                fernNatureMesh[0]?.let { fm -> for (prop in fernProps) drawNatureMesh(fm, prop) }
                hostaNatureMesh[0]?.let { hm -> for (prop in hostaProps) drawNatureMesh(hm, prop) }
                succulentNatureMesh[0]?.let { sm -> for (prop in succulentProps) drawNatureMesh(sm, prop) }
                reedNatureMesh[0]?.let { rm -> for (prop in reedProps) drawNatureMesh(rm, prop) }
                for (prop in mushroomProps) pickNatureMesh(mushroomNatureMeshes, prop)?.let { drawNatureMesh(it, prop) }
                lavenderMushroomMesh[0]?.let { lm ->
                    for (prop in lavenderMushroomProps) drawNatureMesh(lm, prop, 1f, 1.08f, 0.96f, 1.18f, 0.36f)
                }
                GLES20.glEnable(GLES20.GL_CULL_FACE)
            }

            // Batch-draw remaining textured nature props (Romina palms)
            if (palmProps.isNotEmpty()) {
                texturedShader.use()
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glUniform1i(texUTexture, 0)
                GLES20.glUniform1f(texUTime, time)
                GLES20.glUniform3fv(texUSunDir, 1, atm.sunDir, 0)
                GLES20.glUniform3fv(texUSunCol, 1, atm.sunCol, 0)
                GLES20.glUniform3fv(texUSkyAmb, 1, atm.skyAmb, 0)
                GLES20.glUniform3fv(texUGroundAmb, 1, atm.groundAmb, 0)
                GLES20.glUniform3fv(texUFogColor, 1, atm.horizon, 0)
                GLES20.glUniform1f(texUFogDensity, atm.fogDensity)
                GLES20.glUniform3fv(texUCameraPos, 1, camPos, 0)
                GLES20.glUniform1f(texUAlpha, 1.0f)

                // Pass A: Rigid solid palm trunks (wind = 0, backface culling ON)
                GLES20.glEnable(GLES20.GL_CULL_FACE)
                GLES20.glUniform1f(texUWind, 0f)
                drawTexturedBatch(palmTrunkTex, palmProps, meshes.palmTrunkTextured)

                // Pass B: Double-sided breeze-swaying palm fronds
                GLES20.glDisable(GLES20.GL_CULL_FACE)
                GLES20.glUniform1f(texUWind, 0.14f)
                drawTexturedBatch(palmLeavesTex, palmProps, meshes.palmCrown, 0.54f, 4.25f, 0f)

                GLES20.glEnable(GLES20.GL_CULL_FACE)
                activateWorldShader(atm, camPos, time)
            }

            // Render decorative medieval village GLB props (crates, barrels, campfires, sacks, snowy fences, etc.)
            for ((prop, _) in occlVillageGlbProps) {
                val shadowR = when (prop.kind) {
                    PropKind.PROP_CAMPFIRE, PropKind.PROP_COOKING_SPIT -> 0.85f
                    PropKind.PROP_TROUGH, PropKind.PROP_FENCE_SNOW, PropKind.PROP_PICKET_SNOW -> 0.95f
                    else -> 0.55f
                }
                drawShadow(prop.x, prop.y, prop.z, shadowR)
            }
            if (villageGlbProps.isNotEmpty()) {
                for (prop in villageGlbProps) {
                    val model = villagePropModels[prop.kind] ?: continue
                    val shadowR = when (prop.kind) {
                        PropKind.PROP_CAMPFIRE, PropKind.PROP_COOKING_SPIT -> 0.85f
                        PropKind.PROP_TROUGH, PropKind.PROP_FENCE_SNOW, PropKind.PROP_PICKET_SNOW -> 0.95f
                        else -> 0.55f
                    }
                    drawShadow(prop.x, prop.y, prop.z, shadowR)
                    // Subtle warm ember flicker for campfires
                    val glow = if (prop.kind == PropKind.PROP_CAMPFIRE || prop.kind == PropKind.PROP_COOKING_SPIT) {
                        0.18f + sin(time * 9f + prop.x) * 0.08f
                    } else 0f
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, prop.x, prop.y, prop.z)
                    Matrix.rotateM(modelMatrix, 0, prop.yaw, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, prop.scale, prop.scale, prop.scale)
                    drawStaticGlb(model, modelMatrix, atm, camPos, 1f, 1f, 1f, glow)
                }
                activateWorldShader(atm, camPos, time)
            }

            // Glowing Zone Portals (ornate textured GLB arch + animated tinted energy vortex)
            val portalModel = portalGlbModel
            for (portal in simulation.portals) {
                val py = TerrainMath.getHeight(zone, portal.x, portal.z)
                drawShadow(portal.x, py, portal.z, 3.1f)
                val portalOccAlpha = portalOcclusionAlpha(portal.x, py, portal.z, camPos, heroX, cutawayFocusY, heroZ, preview)
                if (portalOccAlpha < 0.99f) {
                    occlPortals.add(portal to portalOccAlpha)
                    continue
                }
                drawSinglePortal(portal, py, portalModel, atm, camPos, time, 1f)
            }
            if (portalModel != null) activateWorldShader(atm, camPos, time)

            // NPCs (3 distinct rigged anime GLB models distributed across town & zones!)
            for (npc in simulation.npcs) {
                val ny = TerrainMath.getHeight(zone, npc.x, npc.z)
                drawShadow(npc.x, ny, npc.z, 0.72f)
                val loadedNpc = when (npc.appearance) {
                    NpcAppearance.ADVENTURER -> npcGlbModel
                    NpcAppearance.SWORDSMAN -> npcSwordsmanGlbModel ?: npcGlbModel
                    NpcAppearance.SCHOOL_BOY -> npcSchoolBoyGlbModel ?: npcGlbModel
                }
                if (loadedNpc != null) {
                    val effectiveAppearance = when {
                        loadedNpc === npcSwordsmanGlbModel -> NpcAppearance.SWORDSMAN
                        loadedNpc === npcSchoolBoyGlbModel -> NpcAppearance.SCHOOL_BOY
                        else -> NpcAppearance.ADVENTURER
                    }
                    drawGlbNpc(
                        npcGlb = loadedNpc,
                        role = npc.role,
                        appearance = effectiveAppearance,
                        x = npc.x,
                        y = ny,
                        z = npc.z,
                        yaw = npc.yaw,
                        atm = atm,
                        camPos = camPos,
                        time = time
                    )
                } else {
                    drawCharacter(
                        atm, camPos, time,
                        x = npc.x, y = ny, z = npc.z, yaw = npc.yaw,
                        isHero = false,
                        heroClass = if (npc.role == NpcRole.QUEST_GUIDE) HeroClass.CLERIC else HeroClass.FIGHTER,
                        walkCycle = 0f, isMoving = false, attackAnim = 0f, spinAnim = 0f,
                        hitFlash = 0f, weaponPlus = 0, heroLevel = 1,
                        bodyColor = if (npc.role == NpcRole.QUEST_GUIDE) floatArrayOf(0.96f, 0.76f, 0.26f) else floatArrayOf(0.45f, 0.30f, 0.22f)
                    )
                }
            }

            // Hero Character (and Horse Mount when summoned!)
            if (!simulation.heroDead) {
                val isMounted = simulation.isMounted && horseGlbModel != null
                drawShadow(heroX, heroY, heroZ, if (isMounted) 1.15f else 0.80f)
                if (simulation.weaponEnhancePlus >= 3 || simulation.heroLevel >= 3) {
                    GLES20.glDepthMask(false)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, heroX, heroY + 0.04f, heroZ)
                    Matrix.rotateM(modelMatrix, 0, time * 42f, 0f, 1f, 0f)
                    val ringScale = if (isMounted) 1.48f else 1.15f
                    Matrix.scaleM(modelMatrix, 0, ringScale, 1f, ringScale)
                    val ac = simulation.heroClass
                    drawMesh(
                        meshes.auraRuneRing, modelMatrix,
                        when (ac) {
                            HeroClass.FIGHTER -> 1f
                            HeroClass.HUNTER -> 0.38f
                            HeroClass.CLERIC -> 0.35f
                        },
                        when (ac) {
                            HeroClass.FIGHTER -> 0.78f
                            HeroClass.HUNTER -> 1f
                            HeroClass.CLERIC -> 0.92f
                        },
                        when (ac) {
                            HeroClass.FIGHTER -> 0.32f
                            HeroClass.HUNTER -> 0.56f
                            HeroClass.CLERIC -> 1f
                        },
                        0.68f, 0.90f, 0f
                    )
                    GLES20.glDepthMask(true)
                }

                var riderX = heroX
                var riderY = heroY
                var riderZ = heroZ
                val horseGlb = horseGlbModel
                if (isMounted && horseGlb != null) {
                    val gallopPhase = simulation.horseGallopPhase
                    val isGalloping = simulation.heroMoving
                    val gallopBob = if (isGalloping) kotlin.math.abs(sin(gallopPhase)) * 0.14f else sin(time * 2.0f) * 0.02f
                    val gallopPitch = if (isGalloping) sin(gallopPhase) * 9.5f else sin(time * 2.0f) * 1.1f
                    val gallopRoll = if (isGalloping) sin(gallopPhase * 0.5f) * 2.2f else 0f

                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, heroX, heroY + gallopBob, heroZ)
                    Matrix.rotateM(modelMatrix, 0, simulation.heroYaw, 0f, 1f, 0f)
                    Matrix.rotateM(modelMatrix, 0, gallopPitch, 1f, 0f, 0f)
                    Matrix.rotateM(modelMatrix, 0, gallopRoll, 0f, 0f, 1f)
                    drawStaticGlb(horseGlb, modelMatrix, atm, camPos, 1f, 1f, 1f, 0f, simulation.heroHitFlash * 0.45f)
                    activateWorldShader(atm, camPos, time)

                    // Seat hero's anchored pelvis directly onto the horse's saddle (Y = 1.666m, slightly behind center)
                    val yawRad = Math.toRadians(simulation.heroYaw.toDouble())
                    riderX = heroX - sin(yawRad).toFloat() * 0.08f
                    riderY = heroY + 1.69f + gallopBob * 0.92f
                    riderZ = heroZ - cos(yawRad).toFloat() * 0.08f
                }

                val heroColor = when (simulation.heroClass) {
                    HeroClass.FIGHTER -> floatArrayOf(0.95f, 0.42f, 0.36f)
                    HeroClass.HUNTER -> floatArrayOf(0.45f, 0.94f, 0.60f)
                    HeroClass.CLERIC -> floatArrayOf(0.55f, 0.80f, 1.0f)
                }
                val loadedHero = heroGlbModel
                val animPlayer = heroAnimator
                if (loadedHero != null && animPlayer != null) {
                    drawGlbHero(
                        model = loadedHero,
                        animator = animPlayer,
                        dt = dt,
                        atm = atm,
                        camPos = camPos,
                        time = time,
                        x = riderX,
                        y = riderY,
                        z = riderZ,
                        yaw = simulation.heroYaw,
                        heroClass = simulation.heroClass,
                        isMoving = simulation.heroMoving,
                        attackAnim = simulation.heroAttackAnim,
                        spinAnim = simulation.heroSpinAnim,
                        hitFlash = simulation.heroHitFlash,
                        isDead = simulation.heroHp <= 0,
                        weaponPlus = simulation.weaponEnhancePlus,
                        equippedWeaponId = simulation.equippedWeaponId,
                        heroLevel = simulation.heroLevel,
                        classTint = heroColor,
                        isMounted = isMounted
                    )
                } else {
                    drawCharacter(
                        atm, camPos, time,
                        x = riderX, y = if (isMounted) riderY - 0.55f else riderY, z = riderZ, yaw = simulation.heroYaw,
                        isHero = true,
                        heroClass = simulation.heroClass,
                        walkCycle = simulation.heroWalkCycle,
                        isMoving = simulation.heroMoving,
                        attackAnim = simulation.heroAttackAnim,
                        spinAnim = simulation.heroSpinAnim,
                        hitFlash = simulation.heroHitFlash,
                        weaponPlus = simulation.weaponEnhancePlus,
                        heroLevel = simulation.heroLevel,
                        bodyColor = when (simulation.heroClass) {
                            HeroClass.FIGHTER -> floatArrayOf(0.88f, 0.22f, 0.24f)
                            HeroClass.HUNTER -> floatArrayOf(0.18f, 0.66f, 0.34f)
                            HeroClass.CLERIC -> floatArrayOf(0.18f, 0.44f, 0.90f)
                        }
                    )
                }
            }

            // Monsters (with anime ink outlines, dying collapse animations & Boss rune halos!)
            for (m in simulation.monsters) {
                if (!m.alive && m.deathAnim <= 0.01f) continue
                val my = TerrainMath.getHeight(zone, m.x, m.z)
                val sc = m.type.scale * (if (!m.alive) (0.78f + m.deathAnim * 0.22f) else 1f)
                drawShadow(m.x, my, m.z, 0.74f * sc)
                if (m.alive && m.type.isBoss) {
                    GLES20.glDepthMask(false)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, m.x, my + 0.06f, m.z)
                    Matrix.rotateM(modelMatrix, 0, -time * 32f, 0f, 1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, sc * 1.4f, 1f, sc * 1.4f)
                    drawMesh(meshes.auraRuneRing, modelMatrix, 1f, 0.42f, 0.16f, 0.8f, 0.9f, 0f)
                    GLES20.glDepthMask(true)
                }
                if (m.alive && m.uid == simulation.selectedMonsterUid) {
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, m.x, my + 0.08f, m.z)
                    val pulse = 1.0f + sin(time * 6f) * 0.08f
                    Matrix.scaleM(modelMatrix, 0, sc * 1.22f * pulse, 1f, sc * 1.22f * pulse)
                    drawMesh(meshes.ringFlat, modelMatrix, 1f, 0.28f, 0.30f, 0.92f, 0.9f, 0f)
                }

                Matrix.setIdentityM(modelMatrix, 0)
                val bob = when (m.type) {
                    MonsterType.IMP -> 0.28f + sin(m.animPhase) * 0.22f
                    MonsterType.DRAGON_BOSS -> 0.18f + sin(m.animPhase * 0.8f) * 0.14f
                    else -> 0f
                }
                Matrix.translateM(modelMatrix, 0, m.x, my + bob, m.z)
                Matrix.rotateM(modelMatrix, 0, m.yaw, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, sc, sc, sc)

                val flash = m.hitFlash
                val tr = 1f; val tg = 1f - flash * 0.55f; val tb = 1f - flash * 0.55f
                val wolfGlb = wolfGlbModel
                val shroomGlb = shroomGlbModel
                val shAnim = shroomAnimator
                val dragonGlb = dragonGlbModel
                val dAnim = dragonAnimator
                val houndGlb = magmaHoundGlbModel
                val hAnim = magmaHoundAnimator
                val mAnim = monsterAnimator
                val goblinGlb = goblinGlbModel
                val vulkarosGlb = vulkarosGlbModel
                val trollGlb = caveTrollGlbModel
                val iceGlb = iceMonsterGlbModel
                if (m.type == MonsterType.WOLF && wolfGlb != null) {
                    drawAnimatedWolf(
                        wolfGlb = wolfGlb,
                        animator = mAnim,
                        m = m,
                        my = my,
                        sc = sc,
                        flash = flash,
                        atm = atm,
                        camPos = camPos,
                        time = time
                    )
                } else if (m.type == MonsterType.SHROOM && shroomGlb != null && shAnim != null) {
                    drawGlbMushroom(
                        shroomGlb = shroomGlb,
                        animator = shAnim,
                        m = m,
                        my = my,
                        sc = sc,
                        flash = flash,
                        atm = atm,
                        camPos = camPos,
                        time = time
                    )
                } else if ((m.type == MonsterType.MAGMA_HOUND || m.type == MonsterType.LIZARD) && houndGlb != null && hAnim != null) {
                    drawGlbMagmaHound(
                        houndGlb = houndGlb,
                        animator = hAnim,
                        m = m,
                        my = my,
                        sc = sc,
                        flash = flash,
                        atm = atm,
                        camPos = camPos,
                        time = time
                    )
                } else if (m.type == MonsterType.DRAGON_BOSS && dragonGlb != null && dAnim != null) {
                    drawGlbDragon(
                        dragonGlb = dragonGlb,
                        animator = dAnim,
                        m = m,
                        my = my,
                        sc = sc,
                        flash = flash,
                        atm = atm,
                        camPos = camPos,
                        time = time
                    )
                } else if (m.type == MonsterType.EMBER_KNIGHT && goblinGlb != null) {
                    drawGlbBipedMonster(
                        model = goblinGlb,
                        isTroll = false,
                        m = m,
                        my = my,
                        sc = sc,
                        flash = flash,
                        atm = atm,
                        camPos = camPos,
                        time = time
                    )
                } else if (m.type == MonsterType.VULKAROS && vulkarosGlb != null) {
                    drawGlbVulkaros(
                        model = vulkarosGlb,
                        animator = mAnim,
                        m = m,
                        my = my,
                        sc = sc,
                        flash = flash,
                        atm = atm,
                        camPos = camPos,
                        time = time
                    )
                } else if (m.type == MonsterType.TREANT && trollGlb != null) {
                    drawGlbBipedMonster(
                        model = trollGlb,
                        isTroll = true,
                        m = m,
                        my = my,
                        sc = sc,
                        flash = flash,
                        atm = atm,
                        camPos = camPos,
                        time = time
                    )
                } else if (m.type == MonsterType.ICE_MONSTER && iceGlb != null) {
                    drawGlbIceMonster(
                        model = iceGlb,
                        m = m,
                        my = my,
                        sc = sc,
                        flash = flash,
                        atm = atm,
                        camPos = camPos,
                        time = time
                    )
                } else if (mAnim != null && (m.type == MonsterType.EMBER_KNIGHT || m.type == MonsterType.TREANT)) {
                    drawArticulatedHumanoidMonster(
                        animator = mAnim,
                        m = m,
                        my = my,
                        sc = sc,
                        tr = tr, tg = tg, tb = tb,
                        flash = flash,
                        atm = atm,
                        camPos = camPos,
                        time = time
                    )
                } else if (mAnim != null && m.type == MonsterType.IMP) {
                    drawArticulatedImp(mAnim, m, my, bob, sc, tr, tg, tb, flash, atm, camPos, time)
                } else if (mAnim != null && m.type == MonsterType.DRAGON_BOSS) {
                    drawArticulatedDragon(mAnim, m, my, bob, sc, tr, tg, tb, flash, atm, camPos, time)
                } else {
                    val mesh = when (m.type) {
                        MonsterType.SHROOM -> meshes.shroomMesh
                        MonsterType.WOLF, MonsterType.MAGMA_HOUND, MonsterType.LIZARD -> meshes.wolfMesh
                        MonsterType.IMP -> meshes.impMesh
                        MonsterType.TREANT, MonsterType.ICE_MONSTER -> meshes.treantMesh
                        MonsterType.EMBER_KNIGHT, MonsterType.VULKAROS -> meshes.emberKnightMesh
                        MonsterType.DRAGON_BOSS -> meshes.dragonBodyMesh
                    }
                    drawMesh(mesh, modelMatrix, tr, tg, tb, 1f, flash * 0.7f, 2f)
                    drawOutline(mesh, modelMatrix, 0.032f)
                    activateWorldShader(atm, camPos, time)
                }
            }

            // Loot Drops
            for (drop in simulation.lootDrops) {
                val bob = sin(drop.bobPhase) * 0.25f
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, drop.x, drop.y + 0.35f + bob, drop.z)
                Matrix.rotateM(modelMatrix, 0, time * 120f, 0f, 1f, 0f)
                when (drop.droppedRarity) {
                    ItemRarity.LEGENDARY -> {
                        Matrix.scaleM(modelMatrix, 0, 1.65f, 1.65f, 1.65f)
                        drawMesh(meshes.lootCoin, modelMatrix, 1.0f, 0.45f, 0.95f, 1f, 0.96f, 2f)
                    }
                    ItemRarity.EPIC -> {
                        Matrix.scaleM(modelMatrix, 0, 1.48f, 1.48f, 1.48f)
                        drawMesh(meshes.lootCoin, modelMatrix, 0.78f, 0.48f, 1.0f, 1f, 0.92f, 2f)
                    }
                    ItemRarity.RARE -> {
                        Matrix.scaleM(modelMatrix, 0, 1.35f, 1.35f, 1.35f)
                        drawMesh(meshes.lootCoin, modelMatrix, 0.45f, 0.94f, 1.0f, 1f, 0.88f, 2f)
                    }
                    ItemRarity.COMMON -> {
                        Matrix.scaleM(modelMatrix, 0, 1.15f, 1.15f, 1.15f)
                        drawMesh(meshes.lootCoin, modelMatrix, 0.92f, 0.96f, 1.0f, 1f, 0.78f, 2f)
                    }
                    null -> {
                        drawMesh(meshes.lootCoin, modelMatrix, 1f, 0.86f, 0.25f, 1f, 0.80f, 2f)
                    }
                }
            }

            // Projectiles
            for (p in simulation.projectiles) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
                val yaw = Math.toDegrees(kotlin.math.atan2(p.vx.toDouble(), p.vz.toDouble())).toFloat()
                Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
                if (p.isArrow) {
                    drawMesh(meshes.arrowMesh, modelMatrix, p.colorR, p.colorG, p.colorB, 1f, 0.80f, 2f)
                } else {
                    Matrix.scaleM(modelMatrix, 0, 0.32f, 0.32f, 0.32f)
                    drawMesh(meshes.unitSphere, modelMatrix, p.colorR, p.colorG, p.colorB, 1f, 0.95f, 0f)
                }
            }

            // Ghosted translucent pass for ANY obstacle (trees, rocks, shrubs, buildings, monuments, crystals, village props, portals) blocking camera -> hero sightline
            val hasOccludingNature = occlOakProps.isNotEmpty() || occlPineProps.isNotEmpty() ||
                occlBirchProps.isNotEmpty() || occlMapleProps.isNotEmpty() ||
                occlBushProps.isNotEmpty() || occlRockProps.isNotEmpty() ||
                occlFernProps.isNotEmpty() || occlReedProps.isNotEmpty()
            val hasOccludingTextured = occlPalmProps.isNotEmpty()
            val hasOccludingGlb = occlVillageGlbProps.isNotEmpty() || occlPortals.isNotEmpty()
            if (occlUntextured.isNotEmpty() || hasOccludingNature || hasOccludingTextured || hasOccludingGlb) {
                GLES20.glDepthMask(false)
                if (occlUntextured.isNotEmpty()) {
                    for ((prop, occAlpha) in occlUntextured) {
                        val aMesh = kotlin.math.sqrt(occAlpha.coerceIn(0.24f, 0.95f))
                        when (prop.kind) {
                            PropKind.OAK_TREE -> drawUntexturedProp(prop, meshes.oakTree, 0f, 0f, aMesh)
                            PropKind.PINE_TREE -> drawUntexturedProp(prop, meshes.pineTree, 0f, 0f, aMesh)
                            PropKind.PALM_TREE -> drawUntexturedProp(prop, meshes.palmTrunk, 0f, 0f, aMesh)
                            PropKind.ROCK -> drawUntexturedProp(prop, meshes.rock, 0f, 1f, aMesh)
                            PropKind.COTTAGE -> drawUntexturedProp(prop, meshes.cottage, 0f, 0f, aMesh)
                            PropKind.MONUMENT -> {
                                drawUntexturedProp(prop, meshes.monument, 0.22f, 2f, aMesh)
                                Matrix.setIdentityM(childMatrix, 0)
                                Matrix.translateM(childMatrix, 0, prop.x, prop.y + 0.94f, prop.z)
                                Matrix.rotateM(childMatrix, 0, time * 26f, 0f, 1f, 0f)
                                Matrix.scaleM(childMatrix, 0, 2.35f, 1f, 2.35f)
                                drawMesh(meshes.auraRuneRing, childMatrix, 0.45f, 0.94f, 1.0f, 0.65f * aMesh, 0.85f, 0f)
                            }
                            PropKind.LAMP_POST -> drawUntexturedProp(prop, meshes.lampPost, 0.16f, 0f, aMesh)
                            PropKind.CRYSTAL -> drawUntexturedProp(prop, meshes.crystalShard, 0.72f, 2f, aMesh)
                            PropKind.VOLCANIC_ARCH -> drawUntexturedProp(prop, meshes.volcanicArch, 0.10f, 0f, aMesh)
                            else -> Unit
                        }
                    }
                }
                if (hasOccludingNature) {
                    GLES20.glDisable(GLES20.GL_CULL_FACE)
                    for ((prop, a) in occlOakProps) pickNatureMesh(oakNatureMeshes, prop)?.let { drawNatureMesh(it, prop, a) }
                    for ((prop, a) in occlBirchProps) pickNatureMesh(birchNatureMeshes, prop)?.let { drawNatureMesh(it, prop, a) }
                    for ((prop, a) in occlPineProps) pickNatureMesh(spruceNatureMeshes, prop)?.let { drawNatureMesh(it, prop, a) }
                    for ((prop, a) in occlMapleProps) pickNatureMesh(sakuraNatureMeshes, prop)?.let {
                        if (isVolcanic) drawNatureMesh(it, prop, a, 1.18f, 0.68f, 0.50f)
                        else drawNatureMesh(it, prop, a)
                    }
                    for ((prop, a) in occlBushProps) pickNatureMesh(shrubNatureMeshes, prop)?.let { drawNatureMesh(it, prop, a) }
                    val rockSet = if (isVolcanic) volcanicRockMeshes else meadowRockMeshes
                    for ((prop, a) in occlRockProps) {
                        val mesh = pickNatureMesh(rockSet, prop)
                        if (mesh != null) {
                            if (isVolcanic) drawNatureMesh(mesh, prop, a, 0.92f, 0.72f, 0.66f)
                            else drawNatureMesh(mesh, prop, a)
                        } else {
                            drawUntexturedProp(prop, meshes.rock, 0f, 1f, kotlin.math.sqrt(a.coerceIn(0.24f, 0.95f)))
                        }
                    }
                    fernNatureMesh[0]?.let { fm -> for ((prop, a) in occlFernProps) drawNatureMesh(fm, prop, a) }
                    reedNatureMesh[0]?.let { rm -> for ((prop, a) in occlReedProps) drawNatureMesh(rm, prop, a) }
                    GLES20.glEnable(GLES20.GL_CULL_FACE)
                }
                if (hasOccludingTextured) {
                    texturedShader.use()
                    GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                    GLES20.glUniform1i(texUTexture, 0)
                    GLES20.glUniform1f(texUTime, time)
                    GLES20.glUniform3fv(texUSunDir, 1, atm.sunDir, 0)
                    GLES20.glUniform3fv(texUSunCol, 1, atm.sunCol, 0)
                    GLES20.glUniform3fv(texUSkyAmb, 1, atm.skyAmb, 0)
                    GLES20.glUniform3fv(texUGroundAmb, 1, atm.groundAmb, 0)
                    GLES20.glUniform3fv(texUFogColor, 1, atm.horizon, 0)
                    GLES20.glUniform1f(texUFogDensity, atm.fogDensity)
                    GLES20.glUniform3fv(texUCameraPos, 1, camPos, 0)

                    for ((prop, a) in occlPalmProps) {
                        GLES20.glUniform1f(texUAlpha, a)
                        val singleList = listOf(prop)
                        GLES20.glEnable(GLES20.GL_CULL_FACE)
                        GLES20.glUniform1f(texUWind, 0f)
                        drawTexturedBatch(palmTrunkTex, singleList, meshes.palmTrunkTextured)

                        GLES20.glDisable(GLES20.GL_CULL_FACE)
                        GLES20.glUniform1f(texUWind, 0.14f)
                        drawTexturedBatch(palmLeavesTex, singleList, meshes.palmCrown, 0.54f, 4.25f, 0f)
                    }

                    GLES20.glUniform1f(texUAlpha, 1.0f)
                    GLES20.glEnable(GLES20.GL_CULL_FACE)
                    activateWorldShader(atm, camPos, time)
                }
                if (occlVillageGlbProps.isNotEmpty()) {
                    for ((prop, a) in occlVillageGlbProps) {
                        val model = villagePropModels[prop.kind] ?: continue
                        val glow = if (prop.kind == PropKind.PROP_CAMPFIRE || prop.kind == PropKind.PROP_COOKING_SPIT) {
                            0.18f + sin(time * 9f + prop.x) * 0.08f
                        } else 0f
                        Matrix.setIdentityM(modelMatrix, 0)
                        Matrix.translateM(modelMatrix, 0, prop.x, prop.y, prop.z)
                        Matrix.rotateM(modelMatrix, 0, prop.yaw, 0f, 1f, 0f)
                        Matrix.scaleM(modelMatrix, 0, prop.scale, prop.scale, prop.scale)
                        drawStaticGlb(model, modelMatrix, atm, camPos, 1f, 1f, 1f, glow, 0f, a, true)
                    }
                    activateWorldShader(atm, camPos, time)
                }
                if (occlPortals.isNotEmpty()) {
                    for ((portal, a) in occlPortals) {
                        val py = TerrainMath.getHeight(zone, portal.x, portal.z)
                        drawSinglePortal(portal, py, portalModel, atm, camPos, time, a)
                    }
                    activateWorldShader(atm, camPos, time)
                }
                GLES20.glDepthMask(true)
            }

            // Ambient drifting fantasy motes / fireflies / embers / falling snow
            GLES20.glDepthMask(false)
            if (zone == ZoneId.SNOW_VILLAGE || zone == ZoneId.WINTER_VILLAGE) {
                for (i in 0 until 48) {
                    val baseAngle = i * 2.39996f
                    val radius = 2.0f + ((i * 7) % 19) * 0.95f
                    val sway = sin(time * (0.9f + (i % 4) * 0.25f) + i) * 0.85f
                    val mx = heroX + cos(baseAngle) * radius + sway
                    val mz = heroZ + sin(baseAngle) * radius + cos(time * 0.7f + i * 1.3f) * 0.65f
                    val fallSpeed = 1.05f + (i % 5) * 0.26f
                    val dropH = ((time * fallSpeed + i * 0.73f) % 9.0f)
                    val my = heroY + 9.0f - dropH
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, mx, my, mz)
                    val s = 0.055f + (i % 3) * 0.018f
                    Matrix.scaleM(modelMatrix, 0, s, s, s)
                    drawMesh(meshes.unitSphere, modelMatrix, atm.moteColor[0], atm.moteColor[1], atm.moteColor[2], 0.86f, 0.92f, 0f)
                }
            } else {
                for (i in 0 until 18) {
                    val angle = i * 0.78f + time * (0.14f + (i % 3) * 0.04f)
                    val radius = 5f + (i % 5) * 3.2f
                    val mx = heroX + cos(angle) * radius
                    val mz = heroZ + sin(angle) * radius
                    val my = heroY + 1.2f + ((time * (0.5f + (i % 4) * 0.15f) + i * 1.7f) % 5.5f)
                    Matrix.setIdentityM(modelMatrix, 0)
                    Matrix.translateM(modelMatrix, 0, mx, my, mz)
                    val s = 0.06f + (sin(time * 3f + i) * 0.025f)
                    Matrix.scaleM(modelMatrix, 0, s, s, s)
                    drawMesh(meshes.unitSphere, modelMatrix, atm.moteColor[0], atm.moteColor[1], atm.moteColor[2], 0.72f, 1f, 0f)
                }
            }

            // VFX Shockwaves & Particles
            for (sw in simulation.shockwaves) {
                val alpha = (sw.life / sw.maxLife).coerceIn(0f, 1f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sw.x, sw.y, sw.z)
                Matrix.scaleM(modelMatrix, 0, sw.radius, 1f, sw.radius)
                drawMesh(meshes.ringFlat, modelMatrix, sw.r, sw.g, sw.b, alpha * 0.92f, 0.95f, 0f)
            }
            for (pt in simulation.particles) {
                val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, pt.x, pt.y, pt.z)
                val s = pt.size * (0.4f + alpha * 0.6f)
                Matrix.scaleM(modelMatrix, 0, s, s, s)
                drawMesh(meshes.unitSphere, modelMatrix, pt.r, pt.g, pt.b, alpha, 0.95f, 0f)
            }
            GLES20.glDepthMask(true)
        }

        hudEmitAccum = 0f
        emitHudSnapshot()
    }

    private fun activateWorldShader(atm: ZoneAtmosphere, camPos: FloatArray, time: Float) {
        worldShader.use()
        GLES20.glUniform3fv(uSunDir, 1, atm.sunDir, 0)
        GLES20.glUniform3fv(uSunColor, 1, atm.sunCol, 0)
        GLES20.glUniform3fv(uSkyAmb, 1, atm.skyAmb, 0)
        GLES20.glUniform3fv(uGroundAmb, 1, atm.groundAmb, 0)
        GLES20.glUniform3fv(uFogColor, 1, atm.horizon, 0)
        GLES20.glUniform1f(uFogDensity, atm.fogDensity)
        GLES20.glUniform3fv(uCameraPos, 1, camPos, 0)
        GLES20.glUniform1f(uTime, time)
        GLES20.glUniform1f(uCutawayRadius, 0f)
    }

    private fun drawOutline(mesh: Mesh, model: FloatArray, thickness: Float) {
        outlineShader.use()
        GLES20.glCullFace(GLES20.GL_FRONT)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
        GLES20.glUniformMatrix4fv(outUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform1f(outUThickness, thickness)
        // Rich dark anime ink instead of harsh black
        GLES20.glUniform3f(outUColor, 0.09f, 0.10f, 0.18f)
        mesh.draw(outAPos, outANormal, -1)
        GLES20.glCullFace(GLES20.GL_BACK)
    }

    private fun drawShadow(x: Float, y: Float, z: Float, radius: Float) {
        GLES20.glDepthMask(false)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y + 0.02f, z)
        Matrix.scaleM(modelMatrix, 0, radius, 1f, radius)
        drawMesh(meshes.shadowDisc, modelMatrix, 1f, 1f, 1f, 0.65f, 0.1f, 0f)
        GLES20.glDepthMask(true)
    }

    private fun rotVec3(m: FloatArray, off: Int, x: Float, y: Float, z: Float, out: FloatArray) {
        out[0] = m[off + 0] * x + m[off + 4] * y + m[off + 8] * z
        out[1] = m[off + 1] * x + m[off + 5] * y + m[off + 9] * z
        out[2] = m[off + 2] * x + m[off + 6] * y + m[off + 10] * z
    }

    /** Picks the active Mixamo clip name & timestamp across all 8 monster animations. */
    private fun sampleMonsterClip(animator: MonsterAnimator, m: MonsterEntity): Float {
        val clipName: String
        val clipTime: Float
        when {
            !m.alive && m.deathAnim > 0f -> {
                clipName = "death"
                clipTime = (1f - m.deathAnim).coerceIn(0f, 1f) * animator.getDuration("death")
            }
            m.attackAnim > 0.02f -> {
                val p = (1f - m.attackAnim).coerceIn(0f, 1f)
                clipName = if (m.attackClipName == "overhead_slam") "mutant_punch" else m.attackClipName
                val shaped = if (m.attackClipName == "overhead_slam") {
                    if (p < 0.58f) (p / 0.58f) * 0.42f else 0.42f + ((p - 0.58f) / 0.42f) * 0.58f
                } else p
                clipTime = shaped * animator.getDuration(clipName)
            }
            m.hitAnim > 0.02f -> {
                clipName = "hit"
                clipTime = (1f - m.hitAnim).coerceIn(0f, 1f) * animator.getDuration("hit")
            }
            m.screamAnim > 0.02f -> {
                clipName = "scream"
                clipTime = (1f - m.screamAnim).coerceIn(0f, 1f) * animator.getDuration("scream")
            }
            m.isMoving -> {
                clipName = "run"
                clipTime = m.runTime
            }
            else -> {
                clipName = "idle"
                clipTime = m.animPhase * 0.45f
            }
        }
        return animator.sampleRotMatrices(clipName, clipTime, monsterRotMats)
    }

    /**
     * Renders the Plains Wolf (wolf_monster.glb) with FULL hierarchical 13-bone GPU Linear Blend Skinning:
     * hips, spine/chest, snarling head/eyes, left & right shoulders + bending elbows/claws,
     * left & right hips + digitigrade knees (auto-grounded feet), and a 2-segment whippy tail!
     */
    private fun drawAnimatedWolf(
        wolfGlb: GlbModel,
        animator: MonsterAnimator?,
        m: MonsterEntity,
        my: Float,
        sc: Float,
        flash: Float,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float
    ) {
        val isDead = !m.alive
        val isAtk = m.attackAnim > 0.02f
        val isHit = m.hitAnim > 0.02f
        val isScream = m.screamAnim > 0.02f
        val isMoving = m.isMoving

        // Local bone angles (degrees, OpenGL right-handed: +Y up, +Z forward, +X left, -X right)
        // Pitch +X tilts top forward (head/spine down) and hanging limbs backward (-Z);
        // Pitch -X tilts head/spine UP and swings hanging arms/legs FORWARD (+Z).
        var hipPitchX = 0f
        var hipYawY = 0f
        var hipRollZ = 0f
        var hipBobY = 0f

        var spinePitchX = 0f
        var spineYawY = 0f
        var spineRollZ = 0f

        var headPitchX = 0f
        var headYawY = 0f
        var headRollZ = 0f

        // Asymmetric rest pose offsets (model's right arm/leg are swept back, left arm/leg forward)
        var rArmPitchX = -22f
        var rArmRollZ = -6f
        var rElbowPitchX = -18f

        var lArmPitchX = 16f
        var lArmRollZ = 6f
        var lElbowPitchX = -14f

        var rThighPitchX = -16f
        var rKneePitchX = 8f
        var lThighPitchX = 16f
        var lKneePitchX = 8f

        var tailYawY = 0f
        var tailTipYawY = 0f
        var tailPitchX = 0f

        var lungeFwd = 0f
        var deathTiltZ = 0f
        var deathDropY = 0f

        var spineFwd = 0f
        var spineSide = 0f
        if (animator != null) {
            sampleMonsterClip(animator, m)
            val spOff = MonsterAnimator.BONE_SPINE * 16
            spineFwd = monsterRotMats[spOff + 6]
            spineSide = monsterRotMats[spOff + 4]
        }

        when {
            isDead -> {
                val p = (1f - m.deathAnim).coerceIn(0f, 1f)
                val ease = p * p
                deathTiltZ = ease * 88f
                deathDropY = -ease * 0.44f
                spinePitchX = -ease * 12f
                headPitchX = ease * 26f
                headYawY = ease * 18f
                rArmPitchX = -24f - ease * 36f
                rArmRollZ = -ease * 28f
                rElbowPitchX = -ease * 25f
                lArmPitchX = 18f + ease * 22f
                lArmRollZ = ease * 26f
                lElbowPitchX = -ease * 18f
                rThighPitchX = -14f - ease * 28f
                rKneePitchX = 12f + ease * 34f
                lThighPitchX = 14f + ease * 22f
                lKneePitchX = 10f + ease * 28f
                tailPitchX = ease * 18f
            }
            isAtk -> {
                val p = (1f - m.attackAnim).coerceIn(0f, 1f)
                val windup = sin((p * 1.4f).coerceAtMost(1f) * Math.PI).toFloat()
                val slam = sin(p * Math.PI).toFloat()
                when (m.attackClipName) {
                    "overhead_slam" -> {
                        // Dramatic 4-phase attack: raise claw HIGH overhead -> tense pause -> ULTRA-FAST slam -> heavy follow-through!
                        when {
                            p < 0.50f -> {
                                // Phase 1: Raise right hand straight up high above the head while rearing tall
                                val t = p / 0.50f
                                val u = 1f - (1f - t) * (1f - t)
                                hipBobY = 0.30f * u
                                hipPitchX = -16f * u
                                spinePitchX = -26f * u + spineFwd * 8f
                                spineYawY = -28f * u
                                headPitchX = -18f * u
                                headYawY = 20f * u
                                rArmPitchX = -22f - 148f * u
                                rArmRollZ = -6f - 16f * u
                                rElbowPitchX = -18f - 20f * u
                                lArmPitchX = 16f + 24f * u
                                lElbowPitchX = -14f - 18f * u
                                lungeFwd = -0.18f * u
                            }
                            p < 0.60f -> {
                                // Phase 2: Brief menacing hold at peak height with subtle anticipation tremor
                                val tremor = sin(p * 120f) * 3.5f
                                hipBobY = 0.30f
                                hipPitchX = -16f
                                spinePitchX = -26f + spineFwd * 8f
                                spineYawY = -28f
                                headPitchX = -18f
                                headYawY = 20f
                                rArmPitchX = -170f + tremor
                                rArmRollZ = -22f
                                rElbowPitchX = -38f
                                lArmPitchX = 40f
                                lElbowPitchX = -32f
                                lungeFwd = -0.18f
                            }
                            p < 0.74f -> {
                                // Phase 3: Lightning-fast cubic downward strike (~0.17s!) smashing forward & low
                                val t = (p - 0.60f) / 0.14f
                                val snap = t * t * t
                                hipBobY = 0.30f + (-0.14f - 0.30f) * snap
                                hipPitchX = -16f + (20f + 16f) * snap
                                spinePitchX = -26f + (36f + 26f) * snap + spineFwd * 12f
                                spineYawY = -28f + (42f + 28f) * snap
                                headPitchX = -18f + (26f + 18f) * snap
                                headYawY = 20f + (-24f - 20f) * snap
                                rArmPitchX = -170f + (-18f + 170f) * snap
                                rArmRollZ = -22f + (-6f + 22f) * snap
                                rElbowPitchX = -38f + (-6f + 38f) * snap
                                lArmPitchX = 40f + (16f - 40f) * snap
                                lElbowPitchX = -32f + (-14f + 32f) * snap
                                lungeFwd = -0.18f + (0.85f + 0.18f) * snap
                            }
                            else -> {
                                // Phase 4: Smooth impact recoil & recovery back to fighting stance
                                val t = (p - 0.74f) / 0.26f
                                val rec = 1f - (1f - t) * (1f - t)
                                hipBobY = -0.14f * (1f - rec)
                                hipPitchX = 20f * (1f - rec)
                                spinePitchX = 36f * (1f - rec) + spineFwd * 10f
                                spineYawY = 42f * (1f - rec)
                                headPitchX = 26f * (1f - rec)
                                headYawY = -24f * (1f - rec)
                                rArmPitchX = -18f + (-22f + 18f) * rec
                                rArmRollZ = -6f
                                rElbowPitchX = -6f + (-18f + 6f) * rec
                                lArmPitchX = 16f
                                lElbowPitchX = -14f
                                lungeFwd = 0.85f * (1f - rec)
                            }
                        }
                    }
                    "mutant_punch" -> {
                        // Brutal overhead right-claw smash!
                        val strike = if (p < 0.42f) -(p / 0.42f) else sin(((p - 0.42f) / 0.58f) * Math.PI).toFloat()
                        hipPitchX = strike * 16f
                        hipBobY = if (p < 0.42f) (p / 0.42f) * 0.20f else (1f - p) * 0.08f
                        spinePitchX = strike * 26f + spineFwd * 12f
                        spineYawY = if (p < 0.42f) -26f * (p / 0.42f) else 34f * sin(((p - 0.42f) / 0.58f) * Math.PI).toFloat()
                        headPitchX = -16f * (1f - strike.coerceAtLeast(0f)) + 20f * strike.coerceAtLeast(0f)
                        headYawY = -spineYawY * 0.55f
                        rArmPitchX = if (p < 0.42f) -135f * (p / 0.42f) else -135f + 108f * ((p - 0.42f) / 0.58f)
                        rArmRollZ = -18f - 14f * windup
                        rElbowPitchX = if (p < 0.42f) -55f * (p / 0.42f) else -22f
                        lArmPitchX = 28f + 22f * slam
                        lElbowPitchX = -32f
                        lungeFwd = if (p > 0.38f) sin(((p - 0.38f) / 0.62f) * Math.PI).toFloat() * 0.68f else -0.15f * (p / 0.38f)
                    }
                    "punch" -> {
                        // Wide savage left-claw hook!
                        val swingPhase = sin(p * Math.PI).toFloat()
                        hipBobY = swingPhase * 0.14f
                        spinePitchX = 14f + swingPhase * 18f
                        spineYawY = if (p < 0.35f) 32f * (p / 0.35f) else -38f * sin(((p - 0.35f) / 0.65f) * Math.PI).toFloat()
                        headYawY = -spineYawY * 0.6f
                        headPitchX = 14f * swingPhase
                        lArmPitchX = if (p < 0.35f) 36f * (p / 0.35f) else -58f * sin(((p - 0.35f) / 0.65f) * Math.PI).toFloat()
                        lArmRollZ = 34f * swingPhase
                        lElbowPitchX = -46f * swingPhase
                        rArmPitchX = -38f + 28f * swingPhase
                        rElbowPitchX = -28f
                        lungeFwd = swingPhase * 0.55f
                    }
                    else -> {
                        // Double-claw leap & biting lunge!
                        hipBobY = if (p < 0.45f) (p / 0.45f) * 0.24f else ((1f - p) / 0.55f) * 0.24f
                        hipPitchX = -10f + slam * 26f
                        spinePitchX = -14f + slam * 34f + spineFwd * 14f
                        spineYawY = sin(p * Math.PI * 2.0).toFloat() * 14f
                        headPitchX = -18f + slam * 38f
                        rArmPitchX = -88f * slam - 20f
                        rArmRollZ = -22f * slam
                        rElbowPitchX = -48f * slam - 12f
                        lArmPitchX = -48f * slam + 14f
                        lArmRollZ = 22f * slam
                        lElbowPitchX = -46f * slam - 12f
                        lungeFwd = slam * 0.62f
                    }
                }
                rThighPitchX = -18f - slam * 26f
                lThighPitchX = 18f + slam * 24f
                rKneePitchX = 12f + slam * 28f
                lKneePitchX = 12f + slam * 24f
                tailYawY = sin(p * Math.PI * 3.0).toFloat() * 32f
                tailTipYawY = sin(p * Math.PI * 3.0 - 0.8).toFloat() * 38f
                tailPitchX = -14f * slam
            }
            isHit -> {
                val p = (1f - m.hitAnim).coerceIn(0f, 1f)
                val recoil = sin(p * Math.PI).toFloat()
                spinePitchX = -24f * recoil + spineFwd * 10f
                spineRollZ = spineSide * 18f + recoil * 10f
                headPitchX = -16f * recoil
                headYawY = 24f * recoil
                rArmPitchX = -18f - 28f * recoil
                rArmRollZ = -28f * recoil
                lArmPitchX = 14f + 26f * recoil
                lArmRollZ = 28f * recoil
                rElbowPitchX = -24f * recoil
                lElbowPitchX = -24f * recoil
                rKneePitchX = 14f + recoil * 24f
                lKneePitchX = 14f + recoil * 24f
                lungeFwd = -0.32f * recoil
                tailPitchX = 22f * recoil
            }
            isScream -> {
                val p = (1f - m.screamAnim).coerceIn(0f, 1f)
                val howl = sin(p * Math.PI).toFloat()
                val shake = sin(p * Math.PI * 6.0).toFloat()
                hipBobY = howl * 0.14f
                spinePitchX = -28f * howl + spineFwd * 10f
                spineYawY = shake * 8f
                headPitchX = -32f * howl
                headYawY = shake * 12f
                rArmPitchX = -10f + 28f * howl
                rArmRollZ = -38f * howl
                rElbowPitchX = -36f * howl
                lArmPitchX = 28f + 22f * howl
                lArmRollZ = 38f * howl
                lElbowPitchX = -36f * howl
                rKneePitchX = 18f * howl
                lKneePitchX = 18f * howl
                tailYawY = sin(p * Math.PI * 4.0).toFloat() * 26f
                tailTipYawY = sin(p * Math.PI * 4.0 - 0.8).toFloat() * 34f
                tailPitchX = -18f * howl
            }
            isMoving -> {
                // Full-body aggressive bipedal werewolf hunting lope!
                val phase = m.runTime * 9.4f
                val swing = sin(phase)
                val liftR = kotlin.math.max(0f, cos(phase))
                val liftL = kotlin.math.max(0f, -cos(phase))

                // Bounce & lean hips into the chase
                hipBobY = kotlin.math.abs(cos(phase)) * 0.22f
                hipPitchX = 8f + kotlin.math.abs(swing) * 4f
                hipYawY = -swing * 10f
                hipRollZ = swing * 5f

                // Predatory hunched chest twisting in opposition to hips
                spinePitchX = 10f + spineFwd * 12f + kotlin.math.abs(swing) * 5f
                spineYawY = swing * 18f
                spineRollZ = spineSide * 14f - swing * 6f

                // Head counter-stabilizes toward the player & bobs fiercely
                headPitchX = -12f + cos(phase * 2f) * 6f
                headYawY = -swing * 10f
                headRollZ = -spineRollZ * 0.4f

                // Legs: neutralize asymmetric rest pose (-16/+16) then drive full ±42° stride + high knee bend!
                rThighPitchX = -18f + swing * 42f
                lThighPitchX = 18f - swing * 42f
                rKneePitchX = 8f + liftR * 52f
                lKneePitchX = 8f + liftL * 52f

                // Arms pump OPPOSITE to legs with menacing bent claw elbows!
                rArmPitchX = -32f - swing * 46f
                lArmPitchX = 16f + swing * 46f
                rArmRollZ = -10f - liftL * 10f
                lArmRollZ = 10f + liftR * 10f
                rElbowPitchX = -26f - kotlin.math.max(0f, -swing) * 28f
                lElbowPitchX = -26f - kotlin.math.max(0f, swing) * 28f

                // Lively 2-segment whippy tail S-wave
                tailPitchX = -8f + cos(phase) * 10f
                tailYawY = swing * 28f
                tailTipYawY = sin(phase - 0.9f) * 38f
            }
            else -> {
                // Alive prowling idle: breathing chest heave, scanning head, gentle claw sway & lazy tail wag
                val br = sin(m.animPhase * 1.4f)
                val scan = sin(m.animPhase * 0.65f)
                hipBobY = br * 0.035f
                spinePitchX = 4f + br * 4.5f + spineFwd * 6f
                spineYawY = scan * 6f
                spineRollZ = spineSide * 6f + sin(m.animPhase * 0.9f) * 2.5f
                headPitchX = -4f - br * 4f
                headYawY = scan * 16f
                rArmPitchX = -24f + br * 7f
                lArmPitchX = 16f - br * 7f
                rElbowPitchX = -20f - kotlin.math.abs(br) * 8f
                lElbowPitchX = -16f - kotlin.math.abs(br) * 8f
                rKneePitchX = 8f + br * 4f
                lKneePitchX = 8f - br * 4f
                tailYawY = sin(m.animPhase * 1.6f) * 18f
                tailTipYawY = sin(m.animPhase * 1.6f - 0.85f) * 24f
            }
        }

        // Compose hierarchical bone world rotations in wolf-local space: parentRot * localEulerYXZ
        fun setLocalEuler(out: FloatArray, off: Int, pitchX: Float, yawY: Float, rollZ: Float) {
            Matrix.setIdentityM(out, off)
            if (yawY != 0f) Matrix.rotateM(out, off, yawY, 0f, 1f, 0f)
            if (pitchX != 0f) Matrix.rotateM(out, off, pitchX, 1f, 0f, 0f)
            if (rollZ != 0f) Matrix.rotateM(out, off, rollZ, 0f, 0f, 1f)
        }
        fun composeBone(child: Int, parent: Int, pitchX: Float, yawY: Float, rollZ: Float) {
            setLocalEuler(wolfLocalRot, 0, pitchX, yawY, rollZ)
            Matrix.multiplyMM(wolfBoneRot, child * 16, wolfBoneRot, parent * 16, wolfLocalRot, 0)
        }

        setLocalEuler(wolfBoneRot, HeroAnimator.BONE_HIPS * 16, hipPitchX, hipYawY, hipRollZ)
        composeBone(HeroAnimator.BONE_SPINE, HeroAnimator.BONE_HIPS, spinePitchX, spineYawY, spineRollZ)
        composeBone(HeroAnimator.BONE_HEAD, HeroAnimator.BONE_SPINE, headPitchX, headYawY, headRollZ)
        composeBone(HeroAnimator.BONE_R_ARM, HeroAnimator.BONE_SPINE, rArmPitchX, 0f, rArmRollZ)
        composeBone(HeroAnimator.BONE_R_FOREARM, HeroAnimator.BONE_R_ARM, rElbowPitchX, 0f, 0f)
        composeBone(HeroAnimator.BONE_L_ARM, HeroAnimator.BONE_SPINE, lArmPitchX, 0f, lArmRollZ)
        composeBone(HeroAnimator.BONE_L_FOREARM, HeroAnimator.BONE_L_ARM, lElbowPitchX, 0f, 0f)
        composeBone(HeroAnimator.BONE_R_UPLEG, HeroAnimator.BONE_HIPS, rThighPitchX, 0f, 0f)
        composeBone(HeroAnimator.BONE_R_LEG, HeroAnimator.BONE_R_UPLEG, rKneePitchX, 0f, 0f)
        composeBone(HeroAnimator.BONE_L_UPLEG, HeroAnimator.BONE_HIPS, lThighPitchX, 0f, 0f)
        composeBone(HeroAnimator.BONE_L_LEG, HeroAnimator.BONE_L_UPLEG, lKneePitchX, 0f, 0f)
        composeBone(GlbModel.BONE_TAIL, HeroAnimator.BONE_HIPS, tailPitchX, tailYawY, 0f)
        composeBone(GlbModel.BONE_TAIL_TIP, GlbModel.BONE_TAIL, 0f, tailTipYawY, 0f)

        val rest = wolfGlb.bonePivots
        for (b in 0 until GlbModel.MAX_SHADER_BONES) {
            wolfPivots[b][0] = rest[b][0]
            wolfPivots[b][1] = rest[b][1] + hipBobY
            wolfPivots[b][2] = rest[b][2]
        }

        // Hierarchical FK joint positions for ALL 13 bones so limbs never tear or detach
        fun placeWolfChild(child: Int, parent: Int) {
            rotVec3(
                wolfBoneRot, parent * 16,
                rest[child][0] - rest[parent][0],
                rest[child][1] - rest[parent][1],
                rest[child][2] - rest[parent][2],
                monsterTmpVec
            )
            wolfPivots[child][0] = wolfPivots[parent][0] + monsterTmpVec[0]
            wolfPivots[child][1] = wolfPivots[parent][1] + monsterTmpVec[1]
            wolfPivots[child][2] = wolfPivots[parent][2] + monsterTmpVec[2]
        }
        placeWolfChild(HeroAnimator.BONE_SPINE, HeroAnimator.BONE_HIPS)
        placeWolfChild(HeroAnimator.BONE_HEAD, HeroAnimator.BONE_SPINE)
        placeWolfChild(HeroAnimator.BONE_R_ARM, HeroAnimator.BONE_SPINE)
        placeWolfChild(HeroAnimator.BONE_R_FOREARM, HeroAnimator.BONE_R_ARM)
        placeWolfChild(HeroAnimator.BONE_L_ARM, HeroAnimator.BONE_SPINE)
        placeWolfChild(HeroAnimator.BONE_L_FOREARM, HeroAnimator.BONE_L_ARM)
        placeWolfChild(HeroAnimator.BONE_R_UPLEG, HeroAnimator.BONE_HIPS)
        placeWolfChild(HeroAnimator.BONE_R_LEG, HeroAnimator.BONE_R_UPLEG)
        placeWolfChild(HeroAnimator.BONE_L_UPLEG, HeroAnimator.BONE_HIPS)
        placeWolfChild(HeroAnimator.BONE_L_LEG, HeroAnimator.BONE_L_UPLEG)
        placeWolfChild(GlbModel.BONE_TAIL, HeroAnimator.BONE_HIPS)
        placeWolfChild(GlbModel.BONE_TAIL_TIP, GlbModel.BONE_TAIL)

        // Auto-ground lowest wolf foot so paws push cleanly off the grass!
        rotVec3(
            wolfBoneRot, HeroAnimator.BONE_R_LEG * 16,
            wolfGlb.rAnklePos[0] - rest[HeroAnimator.BONE_R_LEG][0],
            wolfGlb.rAnklePos[1] - rest[HeroAnimator.BONE_R_LEG][1],
            wolfGlb.rAnklePos[2] - rest[HeroAnimator.BONE_R_LEG][2],
            monsterTmpVec
        )
        val rFootY = wolfPivots[HeroAnimator.BONE_R_LEG][1] + monsterTmpVec[1]
        rotVec3(
            wolfBoneRot, HeroAnimator.BONE_L_LEG * 16,
            wolfGlb.lAnklePos[0] - rest[HeroAnimator.BONE_L_LEG][0],
            wolfGlb.lAnklePos[1] - rest[HeroAnimator.BONE_L_LEG][1],
            wolfGlb.lAnklePos[2] - rest[HeroAnimator.BONE_L_LEG][2],
            monsterTmpVec
        )
        val lFootY = wolfPivots[HeroAnimator.BONE_L_LEG][1] + monsterTmpVec[1]
        val rawGroundShift = (-kotlin.math.min(rFootY, lFootY)).coerceIn(-0.48f, 0.48f)
        val groundShift = if (isDead) rawGroundShift * m.deathAnim else rawGroundShift
        for (b in 0 until GlbModel.MAX_SHADER_BONES) {
            wolfPivots[b][1] += groundShift
        }

        // Pack 13 GPU Linear Blend Skinning matrices: S(b) = T(P_posed) * R * T(-P_rest)
        for (b in 0 until GlbModel.MAX_SHADER_BONES) {
            val mOff = b * 16
            val pr = rest[b]
            val pp = wolfPivots[b]
            val r00 = wolfBoneRot[mOff]; val r01 = wolfBoneRot[mOff + 4]; val r02 = wolfBoneRot[mOff + 8]
            val r10 = wolfBoneRot[mOff + 1]; val r11 = wolfBoneRot[mOff + 5]; val r12 = wolfBoneRot[mOff + 9]
            val r20 = wolfBoneRot[mOff + 2]; val r21 = wolfBoneRot[mOff + 6]; val r22 = wolfBoneRot[mOff + 10]
            System.arraycopy(wolfBoneRot, mOff, wolfBoneMatricesFlat, mOff, 16)
            wolfBoneMatricesFlat[mOff + 12] = pp[0] - (r00 * pr[0] + r01 * pr[1] + r02 * pr[2])
            wolfBoneMatricesFlat[mOff + 13] = pp[1] - (r10 * pr[0] + r11 * pr[1] + r12 * pr[2])
            wolfBoneMatricesFlat[mOff + 14] = pp[2] - (r20 * pr[0] + r21 * pr[1] + r22 * pr[2])
            wolfBoneMatricesFlat[mOff + 15] = 1f
        }

        val yawRad = Math.toRadians(m.yaw.toDouble())
        val lx = sin(yawRad).toFloat() * lungeFwd
        val lz = cos(yawRad).toFloat() * lungeFwd

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, m.x + lx, my + deathDropY, m.z + lz)
        Matrix.rotateM(modelMatrix, 0, m.yaw, 0f, 1f, 0f)
        if (deathTiltZ > 0.1f) Matrix.rotateM(modelMatrix, 0, deathTiltZ, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sc * 0.95f, sc * 0.95f, sc * 0.95f)

        // Render skinned 13-bone wolf via GPU LBS shader!
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        glbShader.use()
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3fv(glbUSunDir, 1, atm.sunDir, 0)
        GLES20.glUniform3fv(glbUSunCol, 1, atm.sunCol, 0)
        GLES20.glUniform3fv(glbUSkyAmb, 1, atm.skyAmb, 0)
        GLES20.glUniform3fv(glbUGroundAmb, 1, atm.groundAmb, 0)
        GLES20.glUniform3fv(glbUFogColor, 1, atm.horizon, 0)
        GLES20.glUniform1f(glbUFogDensity, atm.fogDensity)
        GLES20.glUniform3fv(glbUCameraPos, 1, camPos, 0)
        GLES20.glUniform1f(glbUHitFlash, flash)
        GLES20.glUniform3f(glbUClassTint, 1f, 1f, 1f)
        GLES20.glUniform1f(glbUAlpha, 1f)
        if (glbUBones >= 0) {
            GLES20.glUniformMatrix4fv(glbUBones, GlbModel.MAX_SHADER_BONES, false, wolfBoneMatricesFlat, 0)
        }
        wolfGlb.draw(glbAPos, glbANormal, glbAUv, glbASkinWeights, glbUHasTex, glbUBaseColor, glbUTexture)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        activateWorldShader(atm, camPos, time)
    }

    /** Articulated winged IMP whose arms raise/slam directly from Mixamo Zombie Running & Attack curves. */
    private fun drawArticulatedImp(
        animator: MonsterAnimator,
        m: MonsterEntity,
        my: Float,
        bob: Float,
        sc: Float,
        tr: Float, tg: Float, tb: Float,
        flash: Float,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float
    ) {
        val isAtk = m.attackAnim > 0.02f
        sampleMonsterClip(animator, m)
        val lungeFwd = if (isAtk) sin((1f - m.attackAnim) * Math.PI).toFloat() * 0.36f else 0f
        val deathDrop = if (!m.alive) (1f - m.deathAnim) * 0.85f else 0f
        val yawRad = Math.toRadians(m.yaw.toDouble())

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(
            modelMatrix, 0,
            m.x + sin(yawRad).toFloat() * lungeFwd,
            my + bob + 0.72f - deathDrop,
            m.z + cos(yawRad).toFloat() * lungeFwd
        )
        Matrix.rotateM(modelMatrix, 0, m.yaw, 0f, 1f, 0f)
        if (!m.alive) Matrix.rotateM(modelMatrix, 0, (1f - m.deathAnim) * 85f, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, sc, sc, sc)

        // Torso tilted with live Mixamo spine rotation
        System.arraycopy(monsterRotMats, MonsterAnimator.BONE_SPINE * 16, socketTempMatrix, 0, 16)
        Matrix.multiplyMM(childMatrix, 0, modelMatrix, 0, socketTempMatrix, 0)
        drawMesh(meshes.impTorsoMesh, childMatrix, tr, tg, tb, 1f, flash * 0.7f, 2f)
        drawOutline(meshes.impTorsoMesh, childMatrix, 0.026f)
        activateWorldShader(atm, camPos, time)

        // Left & Right clawed arms driven directly by Mixamo R_Arm / L_Arm!
        for ((bone, sx) in listOf(MonsterAnimator.BONE_R_ARM to -0.44f, MonsterAnimator.BONE_L_ARM to 0.44f)) {
            rotVec3(monsterRotMats, MonsterAnimator.BONE_SPINE * 16, sx, 0.32f, 0.08f, monsterTmpVec)
            System.arraycopy(monsterRotMats, bone * 16, socketTempMatrix, 0, 16)
            socketTempMatrix[12] = monsterTmpVec[0]
            socketTempMatrix[13] = monsterTmpVec[1]
            socketTempMatrix[14] = monsterTmpVec[2]
            socketTempMatrix[15] = 1f
            Matrix.multiplyMM(childMatrix, 0, modelMatrix, 0, socketTempMatrix, 0)
            drawMesh(meshes.impArmMesh, childMatrix, tr, tg, tb, 1f, flash * 0.7f, 2f)
            drawOutline(meshes.impArmMesh, childMatrix, 0.022f)
            activateWorldShader(atm, camPos, time)
        }

        // Flapping wings on back
        val flap = sin(time * (if (m.isMoving || isAtk) 12f else 6.5f)) * 32f
        for (side in listOf(-1f, 1f)) {
            rotVec3(monsterRotMats, MonsterAnimator.BONE_SPINE * 16, side * 0.34f, 0.38f, -0.24f, monsterTmpVec)
            System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
            Matrix.translateM(childMatrix, 0, monsterTmpVec[0], monsterTmpVec[1], monsterTmpVec[2])
            if (side < 0f) Matrix.scaleM(childMatrix, 0, -1f, 1f, 1f)
            Matrix.rotateM(childMatrix, 0, flap, 0f, 0f, 1f)
            drawMesh(meshes.impWingMesh, childMatrix, tr, tg, tb, 1f, flash * 0.5f, 2f)
            drawOutline(meshes.impWingMesh, childMatrix, 0.020f)
            activateWorldShader(atm, camPos, time)
        }
    }

    /** Articulated 4-legged LIZARD driven by Mixamo running leg gait & attack lunge curves. */
    private fun drawArticulatedLizard(
        animator: MonsterAnimator,
        m: MonsterEntity,
        my: Float,
        sc: Float,
        tr: Float, tg: Float, tb: Float,
        flash: Float,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float
    ) {
        val isAtk = m.attackAnim > 0.02f
        val hipDy = sampleMonsterClip(animator, m)
        val rLegFwd = monsterRotMats[MonsterAnimator.BONE_R_UPLEG * 16 + 6] // Z component
        val lLegFwd = monsterRotMats[MonsterAnimator.BONE_L_UPLEG * 16 + 6]
        val lungeFwd = if (isAtk) sin((1f - m.attackAnim) * Math.PI).toFloat() * 0.45f else 0f
        val bodyPitch = if (!m.alive) (1f - m.deathAnim) * 90f else if (isAtk) monsterRotMats[MonsterAnimator.BONE_SPINE * 16 + 6] * 26f else if (m.isMoving) 5f else 0f
        val bob = if (m.isMoving) kotlin.math.abs(hipDy) * 0.28f else sin(m.animPhase) * 0.02f
        val yawRad = Math.toRadians(m.yaw.toDouble())

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(
            modelMatrix, 0,
            m.x + sin(yawRad).toFloat() * lungeFwd,
            my + bob,
            m.z + cos(yawRad).toFloat() * lungeFwd
        )
        Matrix.rotateM(modelMatrix, 0, m.yaw, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, bodyPitch, if (!m.alive) 0f else 1f, 0f, if (!m.alive) 1f else 0f)
        Matrix.scaleM(modelMatrix, 0, sc, sc, sc)

        drawMesh(meshes.lizardBodyMesh, modelMatrix, tr, tg, tb, 1f, flash * 0.7f, 2f)
        drawOutline(meshes.lizardBodyMesh, modelMatrix, 0.030f)
        activateWorldShader(atm, camPos, time)

        // 4 diagonal-gait striding legs synced to Mixamo thigh swing angles!
        val strideA = if (m.isMoving) rLegFwd * 48f else if (isAtk) -32f * sin((1f - m.attackAnim) * Math.PI).toFloat() else 0f
        val strideB = if (m.isMoving) lLegFwd * 48f else if (isAtk) 24f * sin((1f - m.attackAnim) * Math.PI).toFloat() else 0f
        val legs = arrayOf(
            Triple(-0.34f, 0.42f, strideA),
            Triple(0.34f, 0.42f, strideB),
            Triple(-0.34f, -0.42f, strideB),
            Triple(0.34f, -0.42f, strideA)
        )
        for ((lx, lz, deg) in legs) {
            System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
            Matrix.translateM(childMatrix, 0, lx, 0.36f, lz)
            Matrix.rotateM(childMatrix, 0, deg, 1f, 0f, 0f)
            drawMesh(meshes.lizardLegMesh, childMatrix, tr, tg, tb, 1f, flash * 0.7f, 2f)
            drawOutline(meshes.lizardLegMesh, childMatrix, 0.024f)
            activateWorldShader(atm, camPos, time)
        }
    }

    /**
     * Renders the rigged Armored Goblin Warrior (goblin_warrior.glb) or LOTR Cave Troll
     * (cave_troll.glb) with full 11-bone locomotion, roar, hit recoil, death collapse,
     * punch combos, and the dramatic 4-phase overhead slam attack!
     */
    private fun drawGlbBipedMonster(
        model: GlbModel,
        isTroll: Boolean,
        m: MonsterEntity,
        my: Float,
        sc: Float,
        flash: Float,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float
    ) {
        val isDead = !m.alive
        val isAtk = m.attackAnim > 0.02f
        val isHit = m.hitAnim > 0.02f
        val isScream = m.screamAnim > 0.02f
        val isMoving = m.isMoving

        val restArmZ = if (isTroll) 38f else 34f
        val strideFreq = if (isTroll) 6.0f else 10.5f
        val phase = if (isMoving) m.runTime * strideFreq else time * (if (isTroll) 1.8f else 2.6f) + m.uid
        val breath = sin(phase)

        var liftY = 0f
        var lungeFwd = 0f
        var deathTiltZ = 0f
        var hipsPitch = 0f
        var spinePitch = 0f
        var spineYaw = 0f
        var headPitch = 0f
        var headYaw = 0f
        var rArmX = -8f; var rArmY = 6f; var rArmZ = restArmZ
        var rForeX = -16f; var rForeY = 14f; var rForeZ = 0f
        var lArmX = -8f; var lArmY = -6f; var lArmZ = -restArmZ
        var lForeX = -16f; var lForeY = -14f; var lForeZ = 0f
        var rUpX = 0f; var rLegX = 4f
        var lUpX = 0f; var lLegX = 4f

        when {
            isDead -> {
                val p = (1f - m.deathAnim).coerceIn(0f, 1f)
                val ease = p * p
                deathTiltZ = ease * 88f
                liftY = -ease * (if (isTroll) 0.55f else 0.35f)
                spinePitch = 18f * ease
                headPitch = 20f * ease
                rArmZ = restArmZ - 26f * ease
                lArmZ = -restArmZ + 26f * ease
            }
            isAtk -> {
                val p = (1f - m.attackAnim).coerceIn(0f, 1f)
                if (m.attackClipName == "overhead_slam") {
                    // 4-phase dramatic overhead slam: slow high raise -> tremor pause -> fast cubic smash -> follow-through
                    when {
                        p < 0.48f -> {
                            val u = 1f - (1f - p / 0.48f) * (1f - p / 0.48f)
                            spinePitch = -22f * u
                            headPitch = -16f * u
                            rArmZ = restArmZ - (restArmZ + 96f) * u
                            rArmY = 18f * u
                            rForeX = -28f * u
                            if (isTroll) {
                                lArmZ = -restArmZ + (restArmZ + 92f) * u
                                lArmY = -18f * u
                                lForeX = -28f * u
                            } else {
                                lArmZ = -restArmZ + 28f * u
                                lArmY = -14f * u
                            }
                            rUpX = -10f * u; lUpX = 12f * u
                            liftY = (if (isTroll) 0.14f else 0.22f) * u
                        }
                        p < 0.60f -> {
                            val shake = sin(time * 48f) * 3.5f
                            spinePitch = -22f + shake
                            headPitch = -16f
                            rArmZ = -96f + shake
                            rArmY = 18f
                            rForeX = -28f
                            if (isTroll) {
                                lArmZ = 92f - shake
                                lArmY = -18f
                                lForeX = -28f
                            }
                            liftY = if (isTroll) 0.14f else 0.22f
                        }
                        p < 0.74f -> {
                            val t = (p - 0.60f) / 0.14f
                            val snap = t * t * t
                            spinePitch = -22f + 56f * snap
                            headPitch = -16f + 34f * snap
                            rArmZ = -96f + (96f + 22f) * snap
                            rArmY = 18f + 44f * snap
                            rForeX = -28f + 16f * snap
                            if (isTroll) {
                                lArmZ = 92f - (92f + 22f) * snap
                                lArmY = -18f - 44f * snap
                                lForeX = -28f + 16f * snap
                            }
                            lungeFwd = (if (isTroll) 0.85f else 0.68f) * snap
                            liftY = (if (isTroll) 0.14f else 0.22f) * (1f - snap)
                            rUpX = -18f * snap; rLegX = 24f * snap
                        }
                        else -> {
                            val rec = (p - 0.74f) / 0.26f
                            val e = 1f - (1f - rec) * (1f - rec)
                            spinePitch = 34f * (1f - e)
                            headPitch = 18f * (1f - e)
                            rArmZ = 22f + (restArmZ - 22f) * e
                            rArmY = 62f * (1f - e)
                            if (isTroll) {
                                lArmZ = -22f - (restArmZ - 22f) * e
                                lArmY = -62f * (1f - e)
                            }
                            lungeFwd = (if (isTroll) 0.85f else 0.68f) * (1f - e)
                            rUpX = -18f * (1f - e); rLegX = 24f * (1f - e)
                        }
                    }
                } else {
                    // Fierce right/left hook swing
                    val swing = sin(p * Math.PI).toFloat()
                    val useRight = (m.attackIndex % 2) == 0
                    spineYaw = (if (useRight) 32f else -32f) * swing
                    spinePitch = 18f * swing
                    headYaw = -spineYaw * 0.5f
                    lungeFwd = swing * (if (isTroll) 0.65f else 0.55f)
                    if (useRight) {
                        rArmZ = restArmZ - 58f * swing
                        rArmY = 58f * swing
                        rForeY = 38f * swing
                        lArmY = -18f * swing
                    } else {
                        lArmZ = -restArmZ + 58f * swing
                        lArmY = -58f * swing
                        lForeY = -38f * swing
                        rArmY = 18f * swing
                    }
                    rUpX = -16f * swing; lUpX = 16f * swing
                }
            }
            isScream -> {
                val p = (1f - m.screamAnim).coerceIn(0f, 1f)
                val roar = sin(p * Math.PI).toFloat()
                spinePitch = -20f * roar
                headPitch = -22f * roar
                rArmZ = restArmZ - 48f * roar
                lArmZ = -restArmZ + 48f * roar
                rArmY = -18f * roar
                lArmY = 18f * roar
                rForeX = -32f * roar
                lForeX = -32f * roar
            }
            isHit -> {
                val p = (1f - m.hitAnim).coerceIn(0f, 1f)
                val recoil = sin(p * Math.PI).toFloat()
                spinePitch = -16f * recoil
                headPitch = -18f * recoil
                lungeFwd = -0.35f * recoil
                rArmZ = restArmZ - 18f * recoil
                lArmZ = -restArmZ + 18f * recoil
            }
            isMoving -> {
                val s = sin(phase)
                val stomp = kotlin.math.abs(s)
                val legSwing = if (isTroll) 34f else 42f
                val kneeBend = if (isTroll) 30f else 40f
                val armSwing = if (isTroll) 28f else 36f
                liftY = stomp * (if (isTroll) 0.14f else 0.10f)
                hipsPitch = if (isTroll) 6f else 10f
                spinePitch = (if (isTroll) 12f else 14f) + stomp * 3f
                spineYaw = -s * 8f
                headPitch = -8f
                headYaw = s * 5f

                // Alternating thigh & knee stride (forward = negative X for -Y legs)
                rUpX = -s * legSwing
                rLegX = kotlin.math.max(0f, s) * kneeBend + 6f
                lUpX = s * legSwing
                lLegX = kotlin.math.max(0f, -s) * kneeBend + 6f

                // Counter-swinging arms
                rArmY = -s * armSwing
                rForeY = 20f + kotlin.math.max(0f, -s) * 18f
                lArmY = -s * armSwing
                lForeY = -20f - kotlin.math.max(0f, s) * 18f
            }
            else -> {
                spinePitch = (if (isTroll) 6f else 2f) + breath * 2.5f
                headYaw = sin(time * 0.7f + m.uid) * 10f
                headPitch = breath * 2.0f
                rArmZ = restArmZ + breath * 2.5f
                lArmZ = -restArmZ - breath * 2.5f
                rForeX = -18f - breath * 3f
                lForeX = -18f - breath * 3f
            }
        }

        fun setBoneEuler(b: Int, rx: Float, ry: Float, rz: Float) {
            val off = b * 16
            Matrix.setIdentityM(npcBoneRot, off)
            if (ry != 0f) Matrix.rotateM(npcBoneRot, off, ry, 0f, 1f, 0f)
            if (rx != 0f) Matrix.rotateM(npcBoneRot, off, rx, 1f, 0f, 0f)
            if (rz != 0f) Matrix.rotateM(npcBoneRot, off, rz, 0f, 0f, 1f)
        }

        fun setChildEuler(b: Int, parent: Int, rx: Float, ry: Float, rz: Float) {
            Matrix.setIdentityM(npcLocalRot, 0)
            if (ry != 0f) Matrix.rotateM(npcLocalRot, 0, ry, 0f, 1f, 0f)
            if (rx != 0f) Matrix.rotateM(npcLocalRot, 0, rx, 1f, 0f, 0f)
            if (rz != 0f) Matrix.rotateM(npcLocalRot, 0, rz, 0f, 0f, 1f)
            Matrix.multiplyMM(npcBoneRot, b * 16, npcBoneRot, parent * 16, npcLocalRot, 0)
        }

        setBoneEuler(HeroAnimator.BONE_HIPS, hipsPitch, 0f, 0f)
        setChildEuler(HeroAnimator.BONE_SPINE, HeroAnimator.BONE_HIPS, spinePitch, spineYaw, 0f)
        setChildEuler(HeroAnimator.BONE_HEAD, HeroAnimator.BONE_SPINE, headPitch, headYaw, 0f)
        setChildEuler(HeroAnimator.BONE_R_ARM, HeroAnimator.BONE_SPINE, rArmX, rArmY, rArmZ)
        setChildEuler(HeroAnimator.BONE_R_FOREARM, HeroAnimator.BONE_R_ARM, rForeX, rForeY, rForeZ)
        setChildEuler(HeroAnimator.BONE_L_ARM, HeroAnimator.BONE_SPINE, lArmX, lArmY, lArmZ)
        setChildEuler(HeroAnimator.BONE_L_FOREARM, HeroAnimator.BONE_L_ARM, lForeX, lForeY, lForeZ)
        setChildEuler(HeroAnimator.BONE_R_UPLEG, HeroAnimator.BONE_HIPS, rUpX, 0f, 0f)
        setChildEuler(HeroAnimator.BONE_R_LEG, HeroAnimator.BONE_R_UPLEG, rLegX, 0f, 0f)
        setChildEuler(HeroAnimator.BONE_L_UPLEG, HeroAnimator.BONE_HIPS, lUpX, 0f, 0f)
        setChildEuler(HeroAnimator.BONE_L_LEG, HeroAnimator.BONE_L_UPLEG, lLegX, 0f, 0f)

        val rest = model.bonePivots
        npcPivots[0][0] = rest[0][0]
        npcPivots[0][1] = rest[0][1] + (if (!isDead) breath * 0.02f else 0f)
        npcPivots[0][2] = rest[0][2]

        for (b in 1..HeroAnimator.BONE_L_LEG) {
            val p = when (b) {
                HeroAnimator.BONE_SPINE, HeroAnimator.BONE_R_UPLEG, HeroAnimator.BONE_L_UPLEG -> HeroAnimator.BONE_HIPS
                HeroAnimator.BONE_HEAD, HeroAnimator.BONE_R_ARM, HeroAnimator.BONE_L_ARM -> HeroAnimator.BONE_SPINE
                HeroAnimator.BONE_R_FOREARM -> HeroAnimator.BONE_R_ARM
                HeroAnimator.BONE_L_FOREARM -> HeroAnimator.BONE_L_ARM
                HeroAnimator.BONE_R_LEG -> HeroAnimator.BONE_R_UPLEG
                else -> HeroAnimator.BONE_L_UPLEG
            }
            rotVec3(
                npcBoneRot, p * 16,
                rest[b][0] - rest[p][0],
                rest[b][1] - rest[p][1],
                rest[b][2] - rest[p][2],
                monsterTmpVec
            )
            npcPivots[b][0] = npcPivots[p][0] + monsterTmpVec[0]
            npcPivots[b][1] = npcPivots[p][1] + monsterTmpVec[1]
            npcPivots[b][2] = npcPivots[p][2] + monsterTmpVec[2]
        }

        for (b in 0..HeroAnimator.BONE_L_LEG) {
            val off = b * 16
            val pr = rest[b]
            val pp = npcPivots[b]
            val r00 = npcBoneRot[off]; val r01 = npcBoneRot[off + 4]; val r02 = npcBoneRot[off + 8]
            val r10 = npcBoneRot[off + 1]; val r11 = npcBoneRot[off + 5]; val r12 = npcBoneRot[off + 9]
            val r20 = npcBoneRot[off + 2]; val r21 = npcBoneRot[off + 6]; val r22 = npcBoneRot[off + 10]
            System.arraycopy(npcBoneRot, off, npcBoneMatricesFlat, off, 16)
            npcBoneMatricesFlat[off + 12] = pp[0] - (r00 * pr[0] + r01 * pr[1] + r02 * pr[2])
            npcBoneMatricesFlat[off + 13] = pp[1] - (r10 * pr[0] + r11 * pr[1] + r12 * pr[2])
            npcBoneMatricesFlat[off + 14] = pp[2] - (r20 * pr[0] + r21 * pr[1] + r22 * pr[2])
            npcBoneMatricesFlat[off + 15] = 1f
        }

        val yawRad = Math.toRadians(m.yaw.toDouble())
        val lx = sin(yawRad).toFloat() * lungeFwd
        val lz = cos(yawRad).toFloat() * lungeFwd
        val finalScale = sc * (if (isTroll) 0.90f else 0.96f)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, m.x + lx, my + liftY, m.z + lz)
        Matrix.rotateM(modelMatrix, 0, m.yaw, 0f, 1f, 0f)
        if (deathTiltZ > 0.1f) Matrix.rotateM(modelMatrix, 0, deathTiltZ, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, finalScale, finalScale, finalScale)

        GLES20.glDisable(GLES20.GL_CULL_FACE)
        glbShader.use()
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3fv(glbUSunDir, 1, atm.sunDir, 0)
        GLES20.glUniform3fv(glbUSunCol, 1, atm.sunCol, 0)
        GLES20.glUniform3fv(glbUSkyAmb, 1, atm.skyAmb, 0)
        GLES20.glUniform3fv(glbUGroundAmb, 1, atm.groundAmb, 0)
        GLES20.glUniform3fv(glbUFogColor, 1, atm.horizon, 0)
        GLES20.glUniform1f(glbUFogDensity, atm.fogDensity)
        GLES20.glUniform3fv(glbUCameraPos, 1, camPos, 0)
        GLES20.glUniform1f(glbUHitFlash, flash)
        GLES20.glUniform3f(glbUClassTint, 1f, 1f, 1f)
        GLES20.glUniform1f(glbUAlpha, 1f)
        if (glbUBones >= 0) {
            GLES20.glUniformMatrix4fv(glbUBones, GlbModel.MAX_SHADER_BONES, false, npcBoneMatricesFlat, 0)
        }
        model.draw(glbAPos, glbANormal, glbAUv, glbASkinWeights, glbUHasTex, glbUBaseColor, glbUTexture)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        activateWorldShader(atm, camPos, time)
    }

    /**
     * Renders ice_monster.glb with GPU Linear Blend Skinning tailored to its sculpted asymmetric
     * icy stance (restArmZ = 0f so the raised right ice-crystal arm and lowered left claw animate
     * naturally without twisting inward).
     */
    private fun drawGlbIceMonster(
        model: GlbModel,
        m: MonsterEntity,
        my: Float,
        sc: Float,
        flash: Float,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float
    ) {
        val isDead = !m.alive
        val isAtk = m.attackAnim > 0.02f
        val isHit = m.hitAnim > 0.02f
        val isScream = m.screamAnim > 0.02f
        val isMoving = m.isMoving

        val phase = if (isMoving) m.runTime * 7.2f else time * 2.1f + m.uid
        val breath = sin(phase)

        var liftY = 0f
        var lungeFwd = 0f
        var deathTiltZ = 0f
        var hipsPitch = 0f
        var spinePitch = 0f
        var spineYaw = 0f
        var headPitch = 0f
        var headYaw = 0f
        var rArmX = 0f; var rArmY = 0f; var rArmZ = 0f
        var rForeX = 0f; var rForeY = 0f; var rForeZ = 0f
        var lArmX = 0f; var lArmY = 0f; var lArmZ = 0f
        var lForeX = 0f; var lForeY = 0f; var lForeZ = 0f
        var rUpX = 0f; var rLegX = 3f
        var lUpX = 0f; var lLegX = 3f

        when {
            isDead -> {
                val p = (1f - m.deathAnim).coerceIn(0f, 1f)
                val ease = p * p
                deathTiltZ = ease * 88f
                liftY = -ease * 0.45f
                spinePitch = 16f * ease
                headPitch = 18f * ease
                rArmZ = 22f * ease
                lArmZ = -18f * ease
            }
            isAtk -> {
                val p = (1f - m.attackAnim).coerceIn(0f, 1f)
                if (m.attackClipName == "overhead_slam") {
                    when {
                        p < 0.48f -> {
                            val u = 1f - (1f - p / 0.48f) * (1f - p / 0.48f)
                            spinePitch = -20f * u
                            headPitch = -16f * u
                            rArmZ = -48f * u
                            rArmX = -16f * u
                            rForeX = -14f * u
                            lArmZ = 42f * u
                            lArmX = -26f * u
                            rUpX = -10f * u; lUpX = 12f * u
                            liftY = 0.16f * u
                        }
                        p < 0.60f -> {
                            val shake = sin(time * 48f) * 3.5f
                            spinePitch = -20f + shake
                            headPitch = -16f
                            rArmZ = -48f + shake
                            rArmX = -16f
                            rForeX = -14f
                            lArmZ = 42f - shake
                            lArmX = -26f
                            liftY = 0.16f
                        }
                        p < 0.74f -> {
                            val t = (p - 0.60f) / 0.14f
                            val snap = t * t * t
                            spinePitch = -20f + 54f * snap
                            headPitch = -16f + 34f * snap
                            rArmZ = -48f + 98f * snap
                            rArmX = -16f + 54f * snap
                            rForeX = -14f + 22f * snap
                            lArmZ = 42f - 58f * snap
                            lArmX = -26f - 28f * snap
                            lungeFwd = 0.72f * snap
                            liftY = 0.16f * (1f - snap)
                            rUpX = -16f * snap; rLegX = 22f * snap
                        }
                        else -> {
                            val rec = (p - 0.74f) / 0.26f
                            val e = 1f - (1f - rec) * (1f - rec)
                            spinePitch = 34f * (1f - e)
                            headPitch = 18f * (1f - e)
                            rArmZ = 50f * (1f - e)
                            rArmX = 38f * (1f - e)
                            rForeX = 8f * (1f - e)
                            lArmZ = -16f * (1f - e)
                            lArmX = -54f * (1f - e)
                            lungeFwd = 0.72f * (1f - e)
                            rUpX = -16f * (1f - e); rLegX = 22f * (1f - e)
                        }
                    }
                } else {
                    val swing = sin(p * Math.PI).toFloat()
                    val useRight = (m.attackIndex % 2) == 0
                    spineYaw = (if (useRight) 30f else -30f) * swing
                    spinePitch = 16f * swing
                    headYaw = -spineYaw * 0.5f
                    lungeFwd = swing * 0.56f
                    if (useRight) {
                        rArmZ = 42f * swing
                        rArmX = 34f * swing
                        rArmY = 38f * swing
                        rForeX = 18f * swing
                        lArmX = 16f * swing
                    } else {
                        lArmX = -58f * swing
                        lArmZ = -22f * swing
                        lArmY = -36f * swing
                        lForeX = -28f * swing
                        rArmX = -14f * swing
                    }
                    rUpX = -14f * swing; lUpX = 14f * swing
                }
            }
            isScream -> {
                val p = (1f - m.screamAnim).coerceIn(0f, 1f)
                val roar = sin(p * Math.PI).toFloat()
                spinePitch = -18f * roar
                headPitch = -22f * roar
                rArmZ = -34f * roar
                lArmZ = 38f * roar
                lArmX = -18f * roar
            }
            isHit -> {
                val p = (1f - m.hitAnim).coerceIn(0f, 1f)
                val recoil = sin(p * Math.PI).toFloat()
                spinePitch = -16f * recoil
                headPitch = -18f * recoil
                lungeFwd = -0.32f * recoil
                rArmZ = -14f * recoil
                lArmZ = 14f * recoil
            }
            isMoving -> {
                val s = sin(phase)
                val stomp = kotlin.math.abs(s)
                liftY = stomp * 0.12f
                hipsPitch = 5f
                spinePitch = 10f + stomp * 3f
                spineYaw = -s * 8f
                headPitch = -6f
                headYaw = s * 5f

                rUpX = -s * 34f
                rLegX = kotlin.math.max(0f, s) * 30f + 5f
                lUpX = s * 34f
                lLegX = kotlin.math.max(0f, -s) * 30f + 5f

                rArmX = s * 16f
                rArmZ = s * 8f
                rForeX = -8f
                lArmX = -s * 24f
                lArmZ = -s * 6f
                lForeX = -10f - kotlin.math.max(0f, s) * 14f
            }
            else -> {
                spinePitch = 2f + breath * 2.5f
                headYaw = sin(time * 0.7f + m.uid) * 11f
                headPitch = breath * 2.2f
                rArmZ = breath * 3.0f
                lArmZ = -breath * 3.0f
                rArmX = breath * 2.0f
                lArmX = -breath * 2.0f
            }
        }

        fun setBoneEuler(b: Int, rx: Float, ry: Float, rz: Float) {
            val off = b * 16
            Matrix.setIdentityM(npcBoneRot, off)
            if (ry != 0f) Matrix.rotateM(npcBoneRot, off, ry, 0f, 1f, 0f)
            if (rx != 0f) Matrix.rotateM(npcBoneRot, off, rx, 1f, 0f, 0f)
            if (rz != 0f) Matrix.rotateM(npcBoneRot, off, rz, 0f, 0f, 1f)
        }

        fun setChildEuler(b: Int, parent: Int, rx: Float, ry: Float, rz: Float) {
            Matrix.setIdentityM(npcLocalRot, 0)
            if (ry != 0f) Matrix.rotateM(npcLocalRot, 0, ry, 0f, 1f, 0f)
            if (rx != 0f) Matrix.rotateM(npcLocalRot, 0, rx, 1f, 0f, 0f)
            if (rz != 0f) Matrix.rotateM(npcLocalRot, 0, rz, 0f, 0f, 1f)
            Matrix.multiplyMM(npcBoneRot, b * 16, npcBoneRot, parent * 16, npcLocalRot, 0)
        }

        setBoneEuler(HeroAnimator.BONE_HIPS, hipsPitch, 0f, 0f)
        setChildEuler(HeroAnimator.BONE_SPINE, HeroAnimator.BONE_HIPS, spinePitch, spineYaw, 0f)
        setChildEuler(HeroAnimator.BONE_HEAD, HeroAnimator.BONE_SPINE, headPitch, headYaw, 0f)
        setChildEuler(HeroAnimator.BONE_R_ARM, HeroAnimator.BONE_SPINE, rArmX, rArmY, rArmZ)
        setChildEuler(HeroAnimator.BONE_R_FOREARM, HeroAnimator.BONE_R_ARM, rForeX, rForeY, rForeZ)
        setChildEuler(HeroAnimator.BONE_L_ARM, HeroAnimator.BONE_SPINE, lArmX, lArmY, lArmZ)
        setChildEuler(HeroAnimator.BONE_L_FOREARM, HeroAnimator.BONE_L_ARM, lForeX, lForeY, lForeZ)
        setChildEuler(HeroAnimator.BONE_R_UPLEG, HeroAnimator.BONE_HIPS, rUpX, 0f, 0f)
        setChildEuler(HeroAnimator.BONE_R_LEG, HeroAnimator.BONE_R_UPLEG, rLegX, 0f, 0f)
        setChildEuler(HeroAnimator.BONE_L_UPLEG, HeroAnimator.BONE_HIPS, lUpX, 0f, 0f)
        setChildEuler(HeroAnimator.BONE_L_LEG, HeroAnimator.BONE_L_UPLEG, lLegX, 0f, 0f)

        val rest = model.bonePivots
        npcPivots[0][0] = rest[0][0]
        npcPivots[0][1] = rest[0][1] + (if (!isDead) breath * 0.02f else 0f)
        npcPivots[0][2] = rest[0][2]

        for (b in 1..HeroAnimator.BONE_L_LEG) {
            val p = when (b) {
                HeroAnimator.BONE_SPINE, HeroAnimator.BONE_R_UPLEG, HeroAnimator.BONE_L_UPLEG -> HeroAnimator.BONE_HIPS
                HeroAnimator.BONE_HEAD, HeroAnimator.BONE_R_ARM, HeroAnimator.BONE_L_ARM -> HeroAnimator.BONE_SPINE
                HeroAnimator.BONE_R_FOREARM -> HeroAnimator.BONE_R_ARM
                HeroAnimator.BONE_L_FOREARM -> HeroAnimator.BONE_L_ARM
                HeroAnimator.BONE_R_LEG -> HeroAnimator.BONE_R_UPLEG
                else -> HeroAnimator.BONE_L_UPLEG
            }
            rotVec3(
                npcBoneRot, p * 16,
                rest[b][0] - rest[p][0],
                rest[b][1] - rest[p][1],
                rest[b][2] - rest[p][2],
                monsterTmpVec
            )
            npcPivots[b][0] = npcPivots[p][0] + monsterTmpVec[0]
            npcPivots[b][1] = npcPivots[p][1] + monsterTmpVec[1]
            npcPivots[b][2] = npcPivots[p][2] + monsterTmpVec[2]
        }

        for (b in 0..HeroAnimator.BONE_L_LEG) {
            val off = b * 16
            val pr = rest[b]
            val pp = npcPivots[b]
            val r00 = npcBoneRot[off]; val r01 = npcBoneRot[off + 4]; val r02 = npcBoneRot[off + 8]
            val r10 = npcBoneRot[off + 1]; val r11 = npcBoneRot[off + 5]; val r12 = npcBoneRot[off + 9]
            val r20 = npcBoneRot[off + 2]; val r21 = npcBoneRot[off + 6]; val r22 = npcBoneRot[off + 10]
            System.arraycopy(npcBoneRot, off, npcBoneMatricesFlat, off, 16)
            npcBoneMatricesFlat[off + 12] = pp[0] - (r00 * pr[0] + r01 * pr[1] + r02 * pr[2])
            npcBoneMatricesFlat[off + 13] = pp[1] - (r10 * pr[0] + r11 * pr[1] + r12 * pr[2])
            npcBoneMatricesFlat[off + 14] = pp[2] - (r20 * pr[0] + r21 * pr[1] + r22 * pr[2])
            npcBoneMatricesFlat[off + 15] = 1f
        }

        val yawRad = Math.toRadians(m.yaw.toDouble())
        val lx = sin(yawRad).toFloat() * lungeFwd
        val lz = cos(yawRad).toFloat() * lungeFwd
        val finalScale = sc * 0.94f

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, m.x + lx, my + liftY, m.z + lz)
        Matrix.rotateM(modelMatrix, 0, m.yaw, 0f, 1f, 0f)
        if (deathTiltZ > 0.1f) Matrix.rotateM(modelMatrix, 0, deathTiltZ, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, finalScale, finalScale, finalScale)

        GLES20.glDisable(GLES20.GL_CULL_FACE)
        glbShader.use()
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3fv(glbUSunDir, 1, atm.sunDir, 0)
        GLES20.glUniform3fv(glbUSunCol, 1, atm.sunCol, 0)
        GLES20.glUniform3fv(glbUSkyAmb, 1, atm.skyAmb, 0)
        GLES20.glUniform3fv(glbUGroundAmb, 1, atm.groundAmb, 0)
        GLES20.glUniform3fv(glbUFogColor, 1, atm.horizon, 0)
        GLES20.glUniform1f(glbUFogDensity, atm.fogDensity)
        GLES20.glUniform3fv(glbUCameraPos, 1, camPos, 0)
        GLES20.glUniform1f(glbUHitFlash, flash)
        GLES20.glUniform3f(glbUClassTint, 1f, 1f, 1f)
        GLES20.glUniform1f(glbUAlpha, 1f)
        if (glbUBones >= 0) {
            GLES20.glUniformMatrix4fv(glbUBones, GlbModel.MAX_SHADER_BONES, false, npcBoneMatricesFlat, 0)
        }
        model.draw(glbAPos, glbANormal, glbAUv, glbASkinWeights, glbUHasTex, glbUBaseColor, glbUTexture)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        activateWorldShader(atm, camPos, time)
    }

    /**
     * Renders one of the 3 rigged anime NPC models (ADVENTURER / SWORDSMAN T-pose or
     * SCHOOL_BOY A-pose) with natural relaxed arms, breathing, and personality gestures.
     */
    private fun drawGlbNpc(
        npcGlb: GlbModel,
        role: NpcRole,
        appearance: NpcAppearance,
        x: Float,
        y: Float,
        z: Float,
        yaw: Float,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float
    ) {
        val isQuestGuide = role == NpcRole.QUEST_GUIDE
        val isAPose = appearance == NpcAppearance.SCHOOL_BOY
        val phase = when (appearance) {
            NpcAppearance.ADVENTURER -> 0f
            NpcAppearance.SWORDSMAN -> 1.9f
            NpcAppearance.SCHOOL_BOY -> 3.4f
        }
        val breath = sin(time * 2.1f + phase)

        val spinePitch = breath * 2.2f
        val spineYaw = sin(time * 0.65f + phase) * (if (isQuestGuide) 3.8f else 2.4f)
        val headYaw = sin(time * 0.85f + phase) * (if (isQuestGuide) 13f else 7.5f)
        val headPitch = if (appearance == NpcAppearance.SCHOOL_BOY) {
            // Friendly periodic nod for the school boy
            val nodCycle = time % 4.6f
            val nod = if (nodCycle < 0.9f) sin((nodCycle / 0.9f) * Math.PI).toFloat() * 10f else 0f
            sin(time * 1.15f + phase) * 2.5f + nod
        } else {
            sin(time * 1.1f + phase) * 3.5f + (if (isQuestGuide) 0f else 2f)
        }

        // Friendly periodic wave for the Adventurer quest guide!
        val waveCycle = (time % 5.2f)
        val waveBlend = if (appearance == NpcAppearance.ADVENTURER && isQuestGuide && waveCycle < 1.6f) {
            sin((waveCycle / 1.6f) * Math.PI).toFloat()
        } else 0f
        val waveOsc = sin(time * 9.5f) * waveBlend

        // Adapt rest-pose arm lowering for T-pose (ADVENTURER / SWORDSMAN) vs A-pose (SCHOOL_BOY)
        val rArmX: Float
        val rArmY: Float
        val rArmZ: Float
        val rForeX: Float
        val rForeY: Float
        val rForeZ: Float
        val lArmX: Float
        val lArmY: Float
        val lArmZ: Float
        val lForeX: Float
        val lForeY: Float

        if (isAPose) {
            // SchoolBoy already slopes ~44° down; gentle ±30° Z relaxes arms naturally at sides
            rArmZ = 30f + breath * 1.4f
            rArmY = 6f
            rArmX = -4f
            rForeX = -15f
            rForeY = 8f
            rForeZ = 0f

            lArmZ = -30f - breath * 1.4f
            lArmY = -6f
            lArmX = -4f
            lForeX = -15f
            lForeY = -8f
        } else {
            // T-pose (ADVENTURER & SWORDSMAN): ±73° Z lowers horizontal ±X arms down to sides
            rArmZ = (73f - waveBlend * 101f) + breath * 1.4f
            rArmY = 10f + waveBlend * 8f
            rArmX = 0f
            rForeX = 0f
            rForeZ = -waveBlend * 78f + waveOsc * 20f
            rForeY = 22f - waveBlend * 10f

            lArmZ = -73f - breath * 1.4f
            lArmY = if (appearance == NpcAppearance.SWORDSMAN) -14f else -10f
            lArmX = 0f
            lForeX = 0f
            lForeY = if (appearance == NpcAppearance.SWORDSMAN) -30f else -22f
        }

        fun setBoneEuler(b: Int, rx: Float, ry: Float, rz: Float) {
            val off = b * 16
            Matrix.setIdentityM(npcBoneRot, off)
            if (ry != 0f) Matrix.rotateM(npcBoneRot, off, ry, 0f, 1f, 0f)
            if (rx != 0f) Matrix.rotateM(npcBoneRot, off, rx, 1f, 0f, 0f)
            if (rz != 0f) Matrix.rotateM(npcBoneRot, off, rz, 0f, 0f, 1f)
        }

        fun setChildEuler(b: Int, parent: Int, rx: Float, ry: Float, rz: Float) {
            Matrix.setIdentityM(npcLocalRot, 0)
            if (ry != 0f) Matrix.rotateM(npcLocalRot, 0, ry, 0f, 1f, 0f)
            if (rx != 0f) Matrix.rotateM(npcLocalRot, 0, rx, 1f, 0f, 0f)
            if (rz != 0f) Matrix.rotateM(npcLocalRot, 0, rz, 0f, 0f, 1f)
            Matrix.multiplyMM(npcBoneRot, b * 16, npcBoneRot, parent * 16, npcLocalRot, 0)
        }

        // Hierarchical world rotations
        setBoneEuler(HeroAnimator.BONE_HIPS, 0f, 0f, 0f)
        setChildEuler(HeroAnimator.BONE_SPINE, HeroAnimator.BONE_HIPS, spinePitch, spineYaw, 0f)
        setChildEuler(HeroAnimator.BONE_HEAD, HeroAnimator.BONE_SPINE, headPitch, headYaw, 0f)
        setChildEuler(HeroAnimator.BONE_R_ARM, HeroAnimator.BONE_SPINE, rArmX, rArmY, rArmZ)
        setChildEuler(HeroAnimator.BONE_R_FOREARM, HeroAnimator.BONE_R_ARM, rForeX, rForeY, rForeZ)
        setChildEuler(HeroAnimator.BONE_L_ARM, HeroAnimator.BONE_SPINE, lArmX, lArmY, lArmZ)
        setChildEuler(HeroAnimator.BONE_L_FOREARM, HeroAnimator.BONE_L_ARM, lForeX, lForeY, 0f)
        setChildEuler(HeroAnimator.BONE_R_UPLEG, HeroAnimator.BONE_HIPS, -2f, 4f, -3f)
        setChildEuler(HeroAnimator.BONE_R_LEG, HeroAnimator.BONE_R_UPLEG, 4f, 0f, 0f)
        setChildEuler(HeroAnimator.BONE_L_UPLEG, HeroAnimator.BONE_HIPS, 2f, -4f, 3f)
        setChildEuler(HeroAnimator.BONE_L_LEG, HeroAnimator.BONE_L_UPLEG, 3f, 0f, 0f)

        val rest = npcGlb.bonePivots
        npcPivots[0][0] = rest[0][0]
        npcPivots[0][1] = rest[0][1] + breath * 0.012f
        npcPivots[0][2] = rest[0][2]

        for (b in 1..HeroAnimator.BONE_L_LEG) {
            val p = when (b) {
                HeroAnimator.BONE_SPINE, HeroAnimator.BONE_R_UPLEG, HeroAnimator.BONE_L_UPLEG -> HeroAnimator.BONE_HIPS
                HeroAnimator.BONE_HEAD, HeroAnimator.BONE_R_ARM, HeroAnimator.BONE_L_ARM -> HeroAnimator.BONE_SPINE
                HeroAnimator.BONE_R_FOREARM -> HeroAnimator.BONE_R_ARM
                HeroAnimator.BONE_L_FOREARM -> HeroAnimator.BONE_L_ARM
                HeroAnimator.BONE_R_LEG -> HeroAnimator.BONE_R_UPLEG
                else -> HeroAnimator.BONE_L_UPLEG
            }
            rotVec3(
                npcBoneRot, p * 16,
                rest[b][0] - rest[p][0],
                rest[b][1] - rest[p][1],
                rest[b][2] - rest[p][2],
                monsterTmpVec
            )
            npcPivots[b][0] = npcPivots[p][0] + monsterTmpVec[0]
            npcPivots[b][1] = npcPivots[p][1] + monsterTmpVec[1]
            npcPivots[b][2] = npcPivots[p][2] + monsterTmpVec[2]
        }

        // LBS skinning matrices: S(b) = T(P_posed) * R_world * T(-P_rest)
        for (b in 0..HeroAnimator.BONE_L_LEG) {
            val off = b * 16
            val pr = rest[b]
            val pp = npcPivots[b]
            val r00 = npcBoneRot[off]; val r01 = npcBoneRot[off + 4]; val r02 = npcBoneRot[off + 8]
            val r10 = npcBoneRot[off + 1]; val r11 = npcBoneRot[off + 5]; val r12 = npcBoneRot[off + 9]
            val r20 = npcBoneRot[off + 2]; val r21 = npcBoneRot[off + 6]; val r22 = npcBoneRot[off + 10]
            System.arraycopy(npcBoneRot, off, npcBoneMatricesFlat, off, 16)
            npcBoneMatricesFlat[off + 12] = pp[0] - (r00 * pr[0] + r01 * pr[1] + r02 * pr[2])
            npcBoneMatricesFlat[off + 13] = pp[1] - (r10 * pr[0] + r11 * pr[1] + r12 * pr[2])
            npcBoneMatricesFlat[off + 14] = pp[2] - (r20 * pr[0] + r21 * pr[1] + r22 * pr[2])
            npcBoneMatricesFlat[off + 15] = 1f
        }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)

        GLES20.glDisable(GLES20.GL_CULL_FACE)
        glbShader.use()
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3fv(glbUSunDir, 1, atm.sunDir, 0)
        GLES20.glUniform3fv(glbUSunCol, 1, atm.sunCol, 0)
        GLES20.glUniform3fv(glbUSkyAmb, 1, atm.skyAmb, 0)
        GLES20.glUniform3fv(glbUGroundAmb, 1, atm.groundAmb, 0)
        GLES20.glUniform3fv(glbUFogColor, 1, atm.horizon, 0)
        GLES20.glUniform1f(glbUFogDensity, atm.fogDensity)
        GLES20.glUniform3fv(glbUCameraPos, 1, camPos, 0)
        GLES20.glUniform1f(glbUHitFlash, 0f)
        if (isQuestGuide) {
            GLES20.glUniform3f(glbUClassTint, 1.06f, 1.02f, 0.94f)
        } else {
            GLES20.glUniform3f(glbUClassTint, 1.00f, 0.95f, 0.90f)
        }
        GLES20.glUniform1f(glbUAlpha, 1f)
        if (glbUBones >= 0) {
            GLES20.glUniformMatrix4fv(glbUBones, GlbModel.MAX_SHADER_BONES, false, npcBoneMatricesFlat, 0)
        }
        npcGlb.draw(glbAPos, glbANormal, glbAUv, glbASkinWeights, glbUHasTex, glbUBaseColor, glbUTexture)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        activateWorldShader(atm, camPos, time)
    }

    /**
     * Renders the animated Mushroom Monster (mushroom_monster.glb) with its
     * 7-bone Idle & Walk animations plus combat lunge choreography.
     */
    private fun drawGlbMushroom(
        shroomGlb: GlbModel,
        animator: DragonAnimator,
        m: MonsterEntity,
        my: Float,
        sc: Float,
        flash: Float,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float
    ) {
        val isDead = !m.alive
        val isAtk = m.attackAnim > 0.02f
        val isHit = m.hitAnim > 0.02f
        val isScream = m.screamAnim > 0.02f

        val clipName: String
        val clipTime: Float
        var pitchX = 0f
        var liftY = 0f
        var lungeFwd = 0f
        var deathTiltZ = 0f
        var squashY = 1f

        when {
            isDead -> {
                clipName = "idle"
                clipTime = 0f
                val p = (1f - m.deathAnim).coerceIn(0f, 1f)
                val ease = p * p
                deathTiltZ = ease * 92f
                liftY = -ease * 0.25f
                squashY = 1f - ease * 0.18f
            }
            isAtk -> {
                val p = (1f - m.attackAnim).coerceIn(0f, 1f)
                clipName = "walk"
                clipTime = p * animator.getDuration("walk") * 0.8f
                val leap = sin(p * Math.PI).toFloat()
                // Headbutt lunge forward with playful cap squash
                pitchX = if (p < 0.45f) -18f * (p / 0.45f) else 28f * sin(((p - 0.45f) / 0.55f) * Math.PI).toFloat()
                liftY = leap * 0.28f
                lungeFwd = leap * 0.62f
                squashY = 1f + leap * 0.10f
            }
            isScream -> {
                val p = (1f - m.screamAnim).coerceIn(0f, 1f)
                val hop = sin(p * Math.PI).toFloat()
                clipName = "idle"
                clipTime = p * animator.getDuration("idle") * 1.4f
                liftY = hop * 0.34f
                squashY = 1f + hop * 0.12f
            }
            isHit -> {
                val p = (1f - m.hitAnim).coerceIn(0f, 1f)
                val recoil = sin(p * Math.PI).toFloat()
                clipName = "idle"
                clipTime = m.animPhase * 0.4f
                pitchX = -16f * recoil
                lungeFwd = -0.26f * recoil
                squashY = 1f - recoil * 0.16f
            }
            m.isMoving -> {
                clipName = "walk"
                clipTime = m.runTime * (if (m.hasScreamed) 1.65f else 1.15f)
                liftY = kotlin.math.abs(sin(m.runTime * 7.5f)) * 0.12f
            }
            else -> {
                clipName = "idle"
                clipTime = m.animPhase * 0.55f
            }
        }

        animator.sample(clipName, clipTime)

        val yawRad = Math.toRadians(m.yaw.toDouble())
        val lx = sin(yawRad).toFloat() * lungeFwd
        val lz = cos(yawRad).toFloat() * lungeFwd
        val mushScale = sc * 0.34f
        val xzScale = mushScale / kotlin.math.sqrt(squashY.coerceAtLeast(0.5f))
        val yScale = mushScale * squashY

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, m.x + lx, my + liftY, m.z + lz)
        Matrix.rotateM(modelMatrix, 0, m.yaw, 0f, 1f, 0f)
        if (pitchX != 0f) Matrix.rotateM(modelMatrix, 0, pitchX, 1f, 0f, 0f)
        if (deathTiltZ > 0.1f) Matrix.rotateM(modelMatrix, 0, deathTiltZ, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, xzScale, yScale, xzScale)
        // GlbModel already bakes Sketchfab_model's -90 X rotation, so vertices are Y-up (+Z forward) with feet at Y = 0.152
        Matrix.translateM(modelMatrix, 0, 0f, -0.152f, 0f)

        glbShader.use()
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3fv(glbUSunDir, 1, atm.sunDir, 0)
        GLES20.glUniform3fv(glbUSunCol, 1, atm.sunCol, 0)
        GLES20.glUniform3fv(glbUSkyAmb, 1, atm.skyAmb, 0)
        GLES20.glUniform3fv(glbUGroundAmb, 1, atm.groundAmb, 0)
        GLES20.glUniform3fv(glbUFogColor, 1, atm.horizon, 0)
        GLES20.glUniform1f(glbUFogDensity, atm.fogDensity)
        GLES20.glUniform3fv(glbUCameraPos, 1, camPos, 0)
        GLES20.glUniform1f(glbUHitFlash, flash)
        GLES20.glUniform3f(glbUClassTint, 1f, 1f, 1f)
        GLES20.glUniform1f(glbUAlpha, 1f)
        if (glbUBones >= 0) {
            GLES20.glUniformMatrix4fv(glbUBones, GlbModel.MAX_SHADER_BONES, false, animator.boneMatricesFlat, 0)
        }
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        shroomGlb.draw(glbAPos, glbANormal, glbAUv, glbASkinWeights, glbUHasTex, glbUBaseColor, glbUTexture)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        activateWorldShader(atm, camPos, time)
    }

    private fun drawGlbMagmaHound(
        houndGlb: GlbModel,
        animator: DragonAnimator,
        m: MonsterEntity,
        my: Float,
        sc: Float,
        flash: Float,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float
    ) {
        val isDead = !m.alive
        val isAtk = m.attackAnim > 0.02f
        val isHit = m.hitAnim > 0.02f
        val isScream = m.screamAnim > 0.02f

        val clipName: String
        val clipTime: Float
        var pitchX = 0f
        var liftY = 0f
        var lungeFwd = 0f
        var deathTiltZ = 0f

        when {
            isDead -> {
                clipName = "idle"
                clipTime = 0f
                val p = (1f - m.deathAnim).coerceIn(0f, 1f)
                val ease = p * p
                deathTiltZ = ease * 88f
                liftY = -ease * 0.36f
            }
            isAtk -> {
                val p = (1f - m.attackAnim).coerceIn(0f, 1f)
                clipName = "walk"
                clipTime = p * animator.getDuration("walk") * 1.6f
                if (m.attackClipName == "overhead_slam") {
                    // Crouch low, rear high, then pounce-slam down fast!
                    when {
                        p < 0.48f -> {
                            val u = 1f - (1f - p / 0.48f) * (1f - p / 0.48f)
                            liftY = 0.48f * u
                            pitchX = -26f * u
                            lungeFwd = -0.22f * u
                        }
                        p < 0.58f -> {
                            liftY = 0.48f
                            pitchX = -26f
                            lungeFwd = -0.22f
                        }
                        p < 0.72f -> {
                            val t = (p - 0.58f) / 0.14f
                            val snap = t * t * t
                            liftY = 0.48f * (1f - snap)
                            pitchX = -26f + 46f * snap
                            lungeFwd = -0.22f + 1.12f * snap
                        }
                        else -> {
                            val rec = (p - 0.72f) / 0.28f
                            val e = 1f - (1f - rec) * (1f - rec)
                            pitchX = 20f * (1f - e)
                            lungeFwd = 0.90f * (1f - e)
                        }
                    }
                } else {
                    val leap = sin(p * Math.PI).toFloat()
                    liftY = leap * 0.32f
                    pitchX = -10f + leap * 24f
                    lungeFwd = leap * 0.78f
                }
            }
            isScream -> {
                val p = (1f - m.screamAnim).coerceIn(0f, 1f)
                val howl = sin(p * Math.PI).toFloat()
                clipName = "idle"
                clipTime = p * animator.getDuration("idle")
                pitchX = -24f * howl
                liftY = howl * 0.16f
            }
            isHit -> {
                val p = (1f - m.hitAnim).coerceIn(0f, 1f)
                val recoil = sin(p * Math.PI).toFloat()
                clipName = "idle"
                clipTime = m.animPhase * 0.4f
                pitchX = -12f * recoil
                lungeFwd = -0.32f * recoil
            }
            m.isMoving -> {
                clipName = "walk"
                clipTime = m.runTime * (if (m.hasScreamed) 1.75f else 1.0f)
            }
            else -> {
                clipName = "idle"
                clipTime = m.animPhase * 0.45f
            }
        }

        animator.sample(clipName, clipTime)

        val yawRad = Math.toRadians(m.yaw.toDouble())
        val lx = sin(yawRad).toFloat() * lungeFwd
        val lz = cos(yawRad).toFloat() * lungeFwd
        val houndScale = sc * 1.15f
        val lavaPulse = 1.08f + sin(time * 4.2f + m.uid) * 0.08f

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, m.x + lx, my + liftY, m.z + lz)
        Matrix.rotateM(modelMatrix, 0, m.yaw, 0f, 1f, 0f)
        if (pitchX != 0f) Matrix.rotateM(modelMatrix, 0, pitchX, 1f, 0f, 0f)
        if (deathTiltZ > 0.1f) Matrix.rotateM(modelMatrix, 0, deathTiltZ, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, houndScale, houndScale, houndScale)

        GLES20.glDisable(GLES20.GL_CULL_FACE)
        glbShader.use()
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3fv(glbUSunDir, 1, atm.sunDir, 0)
        GLES20.glUniform3fv(glbUSunCol, 1, atm.sunCol, 0)
        GLES20.glUniform3fv(glbUSkyAmb, 1, atm.skyAmb, 0)
        GLES20.glUniform3fv(glbUGroundAmb, 1, atm.groundAmb, 0)
        GLES20.glUniform3fv(glbUFogColor, 1, atm.horizon, 0)
        GLES20.glUniform1f(glbUFogDensity, atm.fogDensity)
        GLES20.glUniform3fv(glbUCameraPos, 1, camPos, 0)
        GLES20.glUniform1f(glbUHitFlash, flash)
        GLES20.glUniform3f(glbUClassTint, lavaPulse * 1.08f, lavaPulse * 0.94f, lavaPulse * 0.86f)
        GLES20.glUniform1f(glbUAlpha, 1f)
        if (glbUBones >= 0) {
            GLES20.glUniformMatrix4fv(glbUBones, GlbModel.MAX_SHADER_BONES, false, animator.boneMatricesFlat, 0)
        }
        houndGlb.draw(glbAPos, glbANormal, glbAUv, glbASkinWeights, glbUHasTex, glbUBaseColor, glbUTexture)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        activateWorldShader(atm, camPos, time)
    }

    /**
     * Renders the real imported european_dragon.glb (dragon_boss.glb) with its artist-authored
     * 13-bone Rigify animations (Idle Stand, Walk, Run, Fly) plus boss combat choreography!
     */
    private fun drawGlbDragon(
        dragonGlb: GlbModel,
        animator: DragonAnimator,
        m: MonsterEntity,
        my: Float,
        sc: Float,
        flash: Float,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float
    ) {
        val isDead = !m.alive
        val isAtk = m.attackAnim > 0.02f
        val isHit = m.hitAnim > 0.02f
        val isScream = m.screamAnim > 0.02f

        val clipName: String
        val clipTime: Float
        var pitchX = 0f
        var liftY = 0f
        var lungeFwd = 0f
        var deathTiltZ = 0f

        when {
            isDead -> {
                clipName = "idle"
                clipTime = 0f
                val p = (1f - m.deathAnim).coerceIn(0f, 1f)
                val ease = p * p
                deathTiltZ = ease * 84f
                liftY = -ease * 0.65f
            }
            isAtk -> {
                val p = (1f - m.attackAnim).coerceIn(0f, 1f)
                clipName = "fly"
                clipTime = p * animator.getDuration("fly")
                if (m.attackClipName == "overhead_slam") {
                    // Soar/rear up high, hold menacingly, then slam down fast!
                    when {
                        p < 0.50f -> {
                            val u = 1f - (1f - p / 0.50f) * (1f - p / 0.50f)
                            liftY = 1.15f * u
                            pitchX = -22f * u
                            lungeFwd = -0.35f * u
                        }
                        p < 0.60f -> {
                            liftY = 1.15f
                            pitchX = -22f
                            lungeFwd = -0.35f
                        }
                        p < 0.75f -> {
                            val t = (p - 0.60f) / 0.15f
                            val snap = t * t * t
                            liftY = 1.15f * (1f - snap)
                            pitchX = -22f + 44f * snap
                            lungeFwd = -0.35f + 1.85f * snap
                        }
                        else -> {
                            val rec = (p - 0.75f) / 0.25f
                            val e = 1f - (1f - rec) * (1f - rec)
                            pitchX = 22f * (1f - e)
                            lungeFwd = 1.50f * (1f - e)
                        }
                    }
                } else {
                    val slam = sin(p * Math.PI).toFloat()
                    liftY = slam * 0.55f
                    pitchX = -12f + slam * 26f
                    lungeFwd = slam * 1.15f
                }
            }
            isScream -> {
                val p = (1f - m.screamAnim).coerceIn(0f, 1f)
                val roar = sin(p * Math.PI).toFloat()
                clipName = "fly"
                clipTime = p * animator.getDuration("fly")
                liftY = roar * 0.85f
                pitchX = -26f * roar
            }
            isHit -> {
                val p = (1f - m.hitAnim).coerceIn(0f, 1f)
                val recoil = sin(p * Math.PI).toFloat()
                clipName = "idle"
                clipTime = m.animPhase * 0.35f
                pitchX = -14f * recoil
                lungeFwd = -0.45f * recoil
            }
            m.isMoving -> {
                clipName = if (m.hasScreamed) "run" else "walk"
                clipTime = m.runTime * (if (m.hasScreamed) 1.05f else 0.78f)
            }
            else -> {
                clipName = "idle"
                clipTime = m.animPhase * 0.42f
            }
        }

        animator.sample(clipName, clipTime)

        val yawRad = Math.toRadians(m.yaw.toDouble())
        val lx = sin(yawRad).toFloat() * lungeFwd
        val lz = cos(yawRad).toFloat() * lungeFwd
        val dragonScale = sc * 2.55f

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, m.x + lx, my + liftY, m.z + lz)
        Matrix.rotateM(modelMatrix, 0, m.yaw, 0f, 1f, 0f)
        if (pitchX != 0f) Matrix.rotateM(modelMatrix, 0, pitchX, 1f, 0f, 0f)
        if (deathTiltZ > 0.1f) Matrix.rotateM(modelMatrix, 0, deathTiltZ, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, dragonScale, dragonScale, dragonScale)

        GLES20.glDisable(GLES20.GL_CULL_FACE)
        glbShader.use()
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3fv(glbUSunDir, 1, atm.sunDir, 0)
        GLES20.glUniform3fv(glbUSunCol, 1, atm.sunCol, 0)
        GLES20.glUniform3fv(glbUSkyAmb, 1, atm.skyAmb, 0)
        GLES20.glUniform3fv(glbUGroundAmb, 1, atm.groundAmb, 0)
        GLES20.glUniform3fv(glbUFogColor, 1, atm.horizon, 0)
        GLES20.glUniform1f(glbUFogDensity, atm.fogDensity)
        GLES20.glUniform3fv(glbUCameraPos, 1, camPos, 0)
        GLES20.glUniform1f(glbUHitFlash, flash)
        // Subtle warm crimson-gold lift to fit the Crimson Dragon boss while preserving baked textures
        GLES20.glUniform3f(glbUClassTint, 1.06f, 0.96f, 0.92f)
        GLES20.glUniform1f(glbUAlpha, 1f)
        if (glbUBones >= 0) {
            GLES20.glUniformMatrix4fv(glbUBones, GlbModel.MAX_SHADER_BONES, false, animator.boneMatricesFlat, 0)
        }
        dragonGlb.draw(glbAPos, glbANormal, glbAUv, glbASkinWeights, glbUHasTex, glbUBaseColor, glbUTexture)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        activateWorldShader(atm, camPos, time)
    }

    /** Articulated DRAGON_BOSS with animated wings, 4 striding legs, and Mixamo-driven rear-up slam! */
    private fun drawArticulatedDragon(
        animator: MonsterAnimator,
        m: MonsterEntity,
        my: Float,
        bob: Float,
        sc: Float,
        tr: Float, tg: Float, tb: Float,
        flash: Float,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float
    ) {
        val isAtk = m.attackAnim > 0.02f
        sampleMonsterClip(animator, m)
        val rLegFwd = monsterRotMats[MonsterAnimator.BONE_R_UPLEG * 16 + 6]
        val lLegFwd = monsterRotMats[MonsterAnimator.BONE_L_UPLEG * 16 + 6]
        val rearPitch = if (!m.alive) (1f - m.deathAnim) * 78f else if (isAtk) monsterRotMats[MonsterAnimator.BONE_SPINE * 16 + 6] * 24f else if (m.screamAnim > 0.02f) -22f * sin((1f - m.screamAnim) * Math.PI).toFloat() else 0f
        val lungeFwd = if (isAtk) sin((1f - m.attackAnim) * Math.PI).toFloat() * 0.65f else 0f
        val yawRad = Math.toRadians(m.yaw.toDouble())

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(
            modelMatrix, 0,
            m.x + sin(yawRad).toFloat() * lungeFwd,
            my + bob,
            m.z + cos(yawRad).toFloat() * lungeFwd
        )
        Matrix.rotateM(modelMatrix, 0, m.yaw, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, rearPitch, if (!m.alive) 0f else 1f, 0f, if (!m.alive) 1f else 0f)
        Matrix.scaleM(modelMatrix, 0, sc, sc, sc)

        drawMesh(meshes.dragonCoreMesh, modelMatrix, tr, tg, tb, 1f, flash * 0.7f, 2f)
        drawOutline(meshes.dragonCoreMesh, modelMatrix, 0.032f)
        activateWorldShader(atm, camPos, time)

        // 4 articulated dragon legs
        val strideA = if (m.isMoving) rLegFwd * 38f else if (isAtk) -26f * sin((1f - m.attackAnim) * Math.PI).toFloat() else 0f
        val strideB = if (m.isMoving) lLegFwd * 38f else if (isAtk) 18f * sin((1f - m.attackAnim) * Math.PI).toFloat() else 0f
        val legs = arrayOf(
            Triple(-0.62f, 0.62f, strideA),
            Triple(0.62f, 0.62f, strideB),
            Triple(-0.62f, -0.72f, strideB),
            Triple(0.62f, -0.72f, strideA)
        )
        for ((lx, lz, deg) in legs) {
            System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
            Matrix.translateM(childMatrix, 0, lx, 0.84f, lz)
            Matrix.rotateM(childMatrix, 0, deg, 1f, 0f, 0f)
            drawMesh(meshes.dragonLegMesh, childMatrix, tr, tg, tb, 1f, flash * 0.7f, 2f)
            drawOutline(meshes.dragonLegMesh, childMatrix, 0.025f)
            activateWorldShader(atm, camPos, time)
        }

        // Flapping wings (faster & wider during attack!)
        val flap = sin(time * (if (isAtk) 9.5f else 4.5f)) * (if (isAtk) 42f else 28f)
        System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
        Matrix.translateM(childMatrix, 0, 0.72f, 1.55f, -0.1f)
        Matrix.rotateM(childMatrix, 0, flap, 0f, 0f, 1f)
        drawMesh(meshes.dragonWingMesh, childMatrix, tr, tg, tb, 1f, flash * 0.5f, 2f)
        drawOutline(meshes.dragonWingMesh, childMatrix, 0.025f)
        activateWorldShader(atm, camPos, time)

        System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
        Matrix.translateM(childMatrix, 0, -0.72f, 1.55f, -0.1f)
        Matrix.scaleM(childMatrix, 0, -1f, 1f, 1f)
        Matrix.rotateM(childMatrix, 0, flap, 0f, 0f, 1f)
        drawMesh(meshes.dragonWingMesh, childMatrix, tr, tg, tb, 1f, flash * 0.5f, 2f)
        drawOutline(meshes.dragonWingMesh, childMatrix, 0.025f)
        activateWorldShader(atm, camPos, time)
    }

    /**
     * Renders humanoid monsters (EMBER_KNIGHT & TREANT) using live hierarchical FK bone rotations
     * extracted from the user's Mixamo Zombie Running.fbx & Zombie Attack.fbx mocap clips.
     */
    private fun drawArticulatedHumanoidMonster(
        animator: MonsterAnimator,
        m: MonsterEntity,
        my: Float,
        sc: Float,
        tr: Float, tg: Float, tb: Float,
        flash: Float,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float
    ) {
        val hipDy = sampleMonsterClip(animator, m)
        val isTreant = m.type == MonsterType.TREANT

        val hipHalfX = if (isTreant) 0.36f else 0.19f
        val spineLen = if (isTreant) 0.96f else 0.68f
        val shoulderX = if (isTreant) 0.78f else 0.48f
        val upperArmLen = if (isTreant) 0.58f else 0.36f
        val foreArmLen = if (isTreant) 0.58f else 0.34f
        val thighLen = if (isTreant) 0.44f else 0.44f
        val shinLen = if (isTreant) 0.46f else 0.42f
        val baseHipY = thighLen + shinLen

        // Compute hierarchical joint pivots in monster-local space
        monsterPivots[MonsterAnimator.BONE_HIPS][0] = 0f
        monsterPivots[MonsterAnimator.BONE_HIPS][1] = baseHipY + hipDy * 0.85f
        monsterPivots[MonsterAnimator.BONE_HIPS][2] = 0f

        fun placeChild(child: Int, parent: Int, lx: Float, ly: Float, lz: Float) {
            rotVec3(monsterRotMats, parent * 16, lx, ly, lz, monsterTmpVec)
            monsterPivots[child][0] = monsterPivots[parent][0] + monsterTmpVec[0]
            monsterPivots[child][1] = monsterPivots[parent][1] + monsterTmpVec[1]
            monsterPivots[child][2] = monsterPivots[parent][2] + monsterTmpVec[2]
        }

        placeChild(MonsterAnimator.BONE_SPINE, MonsterAnimator.BONE_HIPS, 0f, 0.12f, 0f)
        placeChild(MonsterAnimator.BONE_HEAD, MonsterAnimator.BONE_SPINE, 0f, spineLen, 0f)
        placeChild(MonsterAnimator.BONE_R_ARM, MonsterAnimator.BONE_SPINE, -shoulderX, spineLen * 0.88f, 0f)
        placeChild(MonsterAnimator.BONE_R_FOREARM, MonsterAnimator.BONE_R_ARM, 0f, -upperArmLen, 0f)
        placeChild(MonsterAnimator.BONE_L_ARM, MonsterAnimator.BONE_SPINE, shoulderX, spineLen * 0.88f, 0f)
        placeChild(MonsterAnimator.BONE_L_FOREARM, MonsterAnimator.BONE_L_ARM, 0f, -upperArmLen, 0f)
        placeChild(MonsterAnimator.BONE_R_UPLEG, MonsterAnimator.BONE_HIPS, -hipHalfX, 0f, 0f)
        placeChild(MonsterAnimator.BONE_R_LEG, MonsterAnimator.BONE_R_UPLEG, 0f, -thighLen, 0f)
        placeChild(MonsterAnimator.BONE_L_UPLEG, MonsterAnimator.BONE_HIPS, hipHalfX, 0f, 0f)
        placeChild(MonsterAnimator.BONE_L_LEG, MonsterAnimator.BONE_L_UPLEG, 0f, -thighLen, 0f)

        // Auto-ground lowest foot so monster never floats or sinks!
        rotVec3(monsterRotMats, MonsterAnimator.BONE_R_LEG * 16, 0f, -shinLen, 0f, monsterTmpVec)
        val rFootY = monsterPivots[MonsterAnimator.BONE_R_LEG][1] + monsterTmpVec[1]
        rotVec3(monsterRotMats, MonsterAnimator.BONE_L_LEG * 16, 0f, -shinLen, 0f, monsterTmpVec)
        val lFootY = monsterPivots[MonsterAnimator.BONE_L_LEG][1] + monsterTmpVec[1]
        val groundShift = (-kotlin.math.min(rFootY, lFootY)).coerceIn(-0.45f, 0.45f)
        for (b in 0 until MonsterAnimator.BONE_COUNT) {
            monsterPivots[b][1] += groundShift
        }

        // Root matrix
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, m.x, my, m.z)
        Matrix.rotateM(modelMatrix, 0, m.yaw, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sc, sc, sc)

        fun drawBonePart(bone: Int, mesh: Mesh) {
            System.arraycopy(monsterRotMats, bone * 16, socketTempMatrix, 0, 16)
            socketTempMatrix[12] = monsterPivots[bone][0]
            socketTempMatrix[13] = monsterPivots[bone][1]
            socketTempMatrix[14] = monsterPivots[bone][2]
            socketTempMatrix[15] = 1f
            Matrix.multiplyMM(childMatrix, 0, modelMatrix, 0, socketTempMatrix, 0)
            drawMesh(mesh, childMatrix, tr, tg, tb, 1f, flash * 0.7f, 2f)
            drawOutline(mesh, childMatrix, 0.028f)
            activateWorldShader(atm, camPos, time)
        }

        if (isTreant) {
            drawBonePart(MonsterAnimator.BONE_SPINE, meshes.treantTorsoMesh)
            drawBonePart(MonsterAnimator.BONE_HEAD, meshes.treantHeadMesh)
            drawBonePart(MonsterAnimator.BONE_R_ARM, meshes.treantUpperArmMesh)
            drawBonePart(MonsterAnimator.BONE_R_FOREARM, meshes.treantForeArmMesh)
            drawBonePart(MonsterAnimator.BONE_L_ARM, meshes.treantUpperArmMesh)
            drawBonePart(MonsterAnimator.BONE_L_FOREARM, meshes.treantForeArmMesh)
            drawBonePart(MonsterAnimator.BONE_R_UPLEG, meshes.treantThighMesh)
            drawBonePart(MonsterAnimator.BONE_R_LEG, meshes.treantShinMesh)
            drawBonePart(MonsterAnimator.BONE_L_UPLEG, meshes.treantThighMesh)
            drawBonePart(MonsterAnimator.BONE_L_LEG, meshes.treantShinMesh)
        } else {
            drawBonePart(MonsterAnimator.BONE_SPINE, meshes.emberTorsoMesh)
            drawBonePart(MonsterAnimator.BONE_HEAD, meshes.emberHeadMesh)
            drawBonePart(MonsterAnimator.BONE_R_ARM, meshes.emberUpperArmMesh)
            drawBonePart(MonsterAnimator.BONE_R_FOREARM, meshes.emberForeArmMesh)
            drawBonePart(MonsterAnimator.BONE_L_ARM, meshes.emberUpperArmMesh)
            drawBonePart(MonsterAnimator.BONE_L_FOREARM, meshes.emberForeArmMesh)
            drawBonePart(MonsterAnimator.BONE_R_UPLEG, meshes.emberThighMesh)
            drawBonePart(MonsterAnimator.BONE_R_LEG, meshes.emberShinMesh)
            drawBonePart(MonsterAnimator.BONE_L_UPLEG, meshes.emberThighMesh)
            drawBonePart(MonsterAnimator.BONE_L_LEG, meshes.emberShinMesh)

            // Attach flaming greatsword locked directly to RightForeArm fist!
            rotVec3(monsterRotMats, MonsterAnimator.BONE_R_FOREARM * 16, 0f, -foreArmLen, 0f, monsterTmpVec)
            System.arraycopy(monsterRotMats, MonsterAnimator.BONE_R_FOREARM * 16, socketTempMatrix, 0, 16)
            socketTempMatrix[12] = monsterPivots[MonsterAnimator.BONE_R_FOREARM][0] + monsterTmpVec[0]
            socketTempMatrix[13] = monsterPivots[MonsterAnimator.BONE_R_FOREARM][1] + monsterTmpVec[1]
            socketTempMatrix[14] = monsterPivots[MonsterAnimator.BONE_R_FOREARM][2] + monsterTmpVec[2]
            socketTempMatrix[15] = 1f
            Matrix.multiplyMM(childMatrix, 0, modelMatrix, 0, socketTempMatrix, 0)
            Matrix.rotateM(childMatrix, 0, 90f, 1f, 0f, 0f)
            drawMesh(meshes.emberSwordMesh, childMatrix, tr, tg, tb, 1f, 0.35f + flash * 0.55f, 2f)
            drawOutline(meshes.emberSwordMesh, childMatrix, 0.022f)
            activateWorldShader(atm, camPos, time)
        }
    }

    private fun drawGlbHero(
        model: GlbModel,
        animator: HeroAnimator,
        dt: Float,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float,
        x: Float, y: Float, z: Float, yaw: Float,
        heroClass: HeroClass,
        isMoving: Boolean,
        attackAnim: Float,
        spinAnim: Float,
        hitFlash: Float,
        isDead: Boolean,
        weaponPlus: Int,
        equippedWeaponId: String,
        heroLevel: Int,
        classTint: FloatArray,
        isMounted: Boolean = false
    ) {
        animator.update(
            dt = dt,
            model = model,
            isMoving = isMoving,
            attackAnim = attackAnim,
            spinAnim = spinAnim,
            hitFlash = hitFlash,
            isDead = isDead,
            heroClass = heroClass,
            isMounted = isMounted
        )

        val yawRad = Math.toRadians(yaw.toDouble())
        val atkLungeFwd = if (heroClass == HeroClass.FIGHTER && attackAnim > 0f) {
            sin((1f - attackAnim).coerceIn(0f, 1f) * Math.PI).toFloat() * 0.24f
        } else 0f
        val lungeX = sin(yawRad).toFloat() * atkLungeFwd
        val lungeZ = cos(yawRad).toFloat() * atkLungeFwd

        // Root matrix stays upright & grounded; all hip bob, crouch, lean, twist & limb motion comes from Mixamo mocap!
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x + lungeX, y, z + lungeZ)
        Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)

        // 1. Render imported 3D anime hero model with 11-bone GPU Linear Blend Skinning!
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        glbShader.use()
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3fv(glbUSunDir, 1, atm.sunDir, 0)
        GLES20.glUniform3fv(glbUSunCol, 1, atm.sunCol, 0)
        GLES20.glUniform3fv(glbUSkyAmb, 1, atm.skyAmb, 0)
        GLES20.glUniform3fv(glbUGroundAmb, 1, atm.groundAmb, 0)
        GLES20.glUniform3fv(glbUFogColor, 1, atm.horizon, 0)
        GLES20.glUniform1f(glbUFogDensity, atm.fogDensity)
        GLES20.glUniform3fv(glbUCameraPos, 1, camPos, 0)
        GLES20.glUniform1f(glbUHitFlash, hitFlash)
        GLES20.glUniform3f(glbUClassTint, classTint[0], classTint[1], classTint[2])
        GLES20.glUniform1f(glbUAlpha, 1f)
        if (glbUBones >= 0) {
            System.arraycopy(animator.boneMatricesFlat, 0, heroBonesFlat, 0, HeroAnimator.BONE_COUNT * 16)
            GLES20.glUniformMatrix4fv(glbUBones, GlbModel.MAX_SHADER_BONES, false, heroBonesFlat, 0)
        }
        model.draw(glbAPos, glbANormal, glbAUv, glbASkinWeights, glbUHasTex, glbUBaseColor, glbUTexture)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        // 2. Switch back to world shader for hero weapons, shield, slash trail & angel wings
        activateWorldShader(atm, camPos, time)

        val glow = (weaponPlus * 0.11f).coerceIn(0f, 0.88f)
        val wr = if (weaponPlus >= 6) 1f else 0.96f
        val wg = if (weaponPlus >= 3) 0.90f else 0.97f
        val wb = if (weaponPlus >= 6) 0.34f else 1f

        // Right-hand weapon locked directly to animated Mixamo RightForeArm socket!
        Matrix.multiplyMM(socketTempMatrix, 0, modelMatrix, 0, animator.rightHandSocketMatrix, 0)
        System.arraycopy(socketTempMatrix, 0, childMatrix, 0, 16)
        Matrix.rotateM(childMatrix, 0, 90f, 1f, 0f, 0f)
        val tenebraGlb = if (equippedWeaponId == "wpn_tenebra") tenebraSwordModel else null
        if (tenebraGlb != null) {
            drawStaticGlb(
                tenebraGlb, childMatrix, atm, camPos,
                1f, 1f, 1f,
                (0.14f + weaponPlus * 0.05f).coerceIn(0.14f, 0.45f)
            )
            activateWorldShader(atm, camPos, time)
        } else {
            when (heroClass) {
                HeroClass.FIGHTER -> {
                    val swordGlb = medievalSwordModel
                    if (swordGlb != null) {
                        drawStaticGlb(
                            swordGlb, childMatrix, atm, camPos,
                            if (weaponPlus >= 6) 1.0f else wr,
                            if (weaponPlus >= 6) 0.85f else wg,
                            if (weaponPlus >= 6) 0.35f else wb,
                            (weaponPlus * 0.08f).coerceIn(0f, 0.45f)
                        )
                    } else {
                        Matrix.scaleM(childMatrix, 0, 0.50f, 0.50f, 0.50f)
                        drawMesh(meshes.swordMesh, childMatrix, wr, wg, wb, 1f, glow, 2f)
                        drawOutline(meshes.swordMesh, childMatrix, 0.022f)
                    }
                    activateWorldShader(atm, camPos, time)
                }
                HeroClass.HUNTER -> {
                    Matrix.scaleM(childMatrix, 0, 0.66f, 0.66f, 0.66f)
                    drawMesh(meshes.bowMesh, childMatrix, wr, wg, wb, 1f, glow, 2f)
                    drawOutline(meshes.bowMesh, childMatrix, 0.018f)
                    activateWorldShader(atm, camPos, time)
                }
                HeroClass.CLERIC -> {
                    Matrix.scaleM(childMatrix, 0, 0.70f, 0.70f, 0.70f)
                    drawMesh(meshes.staffMesh, childMatrix, 1f, 1f, 1f, 1f, 0.08f, 2f)
                    drawOutline(meshes.staffMesh, childMatrix, 0.016f)
                    activateWorldShader(atm, camPos, time)
                    drawMesh(meshes.staffOrb, childMatrix, 0.4f, 0.96f, 1f, 1f, 0.88f + glow * 0.12f, 2f)
                }
            }
        }

        // Compact textured medieval shield locked directly to animated Mixamo LeftForeArm socket!
        if (heroClass == HeroClass.FIGHTER) {
            Matrix.multiplyMM(socketTempMatrix, 0, modelMatrix, 0, animator.leftHandSocketMatrix, 0)
            System.arraycopy(socketTempMatrix, 0, childMatrix, 0, 16)
            Matrix.translateM(childMatrix, 0, -0.02f, 0f, 0.06f)
            Matrix.rotateM(childMatrix, 0, 22f, 0f, 1f, 0f)
            val shieldGlb = medievalShieldModel
            if (shieldGlb != null) {
                drawStaticGlb(shieldGlb, childMatrix, atm, camPos, 1f, 1f, 1f, 0f)
            } else {
                Matrix.scaleM(childMatrix, 0, 0.54f, 0.54f, 0.54f)
                drawMesh(meshes.shieldMesh, childMatrix, 1f, 1f, 1f, 1f, 0f, 2f)
                drawOutline(meshes.shieldMesh, childMatrix, 0.022f)
            }
            activateWorldShader(atm, camPos, time)
        }

        // Glowing sweeping 3D crescent slash trail ribbon synchronized with Mixamo sword cleave!
        val slashArcProgress = animator.slashArcProgress
        if (slashArcProgress >= 0f && slashArcProgress <= 1.65f) {
            val arcFade = if (slashArcProgress <= 1f) 0.92f else ((1.65f - slashArcProgress) / 0.65f).coerceIn(0f, 1f) * 0.92f
            val sweepDeg = 55f - slashArcProgress.coerceIn(0f, 1.3f) * 95f
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            GLES20.glDepthMask(false)
            Matrix.setIdentityM(childMatrix, 0)
            Matrix.translateM(childMatrix, 0, x + lungeX, y + 1.15f, z + lungeZ)
            Matrix.rotateM(childMatrix, 0, yaw + sweepDeg * 0.45f, 0f, 1f, 0f)
            Matrix.rotateM(childMatrix, 0, -26f, 0f, 0f, 1f)
            Matrix.rotateM(childMatrix, 0, 12f, 1f, 0f, 0f)
            val sScale = 0.92f + slashArcProgress.coerceIn(0f, 1f) * 0.25f
            Matrix.scaleM(childMatrix, 0, sScale, 1f, sScale)
            if (equippedWeaponId == "wpn_tenebra") {
                drawMesh(meshes.slashArcMesh, childMatrix, 0.58f, 0.72f, 1.0f, arcFade, 1.0f, 0f)
            } else {
                drawMesh(meshes.slashArcMesh, childMatrix, 1.0f, 0.86f, 0.36f, arcFade, 0.98f, 0f)
            }
            GLES20.glDepthMask(true)
            GLES20.glEnable(GLES20.GL_CULL_FACE)
        }

        // Radiant angel wings at level 5 or +4 weapon locked directly to live Mixamo Spine socket!
        if (heroLevel >= 5 || weaponPlus >= 4) {
            val wingFlap = sin(time * 3.8f) * 14f
            Matrix.multiplyMM(socketTempMatrix, 0, modelMatrix, 0, animator.spineSocketMatrix, 0)

            System.arraycopy(socketTempMatrix, 0, childMatrix, 0, 16)
            Matrix.translateM(childMatrix, 0, 0.18f, 0.26f, -0.22f)
            Matrix.rotateM(childMatrix, 0, -20f + wingFlap, 0f, 1f, 0f)
            drawMesh(meshes.wingMesh, childMatrix, 1f, 0.95f, 0.72f, 0.95f, 0.72f, 2f)

            System.arraycopy(socketTempMatrix, 0, childMatrix, 0, 16)
            Matrix.translateM(childMatrix, 0, -0.18f, 0.26f, -0.22f)
            Matrix.scaleM(childMatrix, 0, -1f, 1f, 1f)
            Matrix.rotateM(childMatrix, 0, -20f + wingFlap, 0f, 1f, 0f)
            drawMesh(meshes.wingMesh, childMatrix, 1f, 0.95f, 0.72f, 0.95f, 0.72f, 2f)
        }
    }

    private fun drawStaticGlb(
        model: GlbModel,
        matrix: FloatArray,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        tintR: Float,
        tintG: Float,
        tintB: Float,
        enhanceGlow: Float,
        hitFlash: Float = 0f,
        alpha: Float = 1f,
        cullBack: Boolean = false
    ) {
        if (cullBack) {
            GLES20.glEnable(GLES20.GL_CULL_FACE)
            GLES20.glCullFace(GLES20.GL_BACK)
        } else {
            GLES20.glDisable(GLES20.GL_CULL_FACE)
        }
        glbShader.use()
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, matrix, 0)
        GLES20.glUniformMatrix4fv(glbUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUModel, 1, false, matrix, 0)
        GLES20.glUniform3fv(glbUSunDir, 1, atm.sunDir, 0)
        GLES20.glUniform3fv(glbUSunCol, 1, atm.sunCol, 0)
        GLES20.glUniform3fv(glbUSkyAmb, 1, atm.skyAmb, 0)
        GLES20.glUniform3fv(glbUGroundAmb, 1, atm.groundAmb, 0)
        GLES20.glUniform3fv(glbUFogColor, 1, atm.horizon, 0)
        GLES20.glUniform1f(glbUFogDensity, atm.fogDensity)
        GLES20.glUniform3fv(glbUCameraPos, 1, camPos, 0)
        GLES20.glUniform1f(glbUHitFlash, hitFlash)
        // Subtle warm golden lift as weapon enhancement increases without tinting red
        val boost = 1f + enhanceGlow * 0.45f
        GLES20.glUniform3f(glbUClassTint, tintR * boost, tintG * boost, tintB * boost)
        GLES20.glUniform1f(glbUAlpha, alpha)
        if (glbUBones >= 0) {
            GLES20.glUniformMatrix4fv(glbUBones, GlbModel.MAX_SHADER_BONES, false, identityBonesFlat, 0)
        }
        model.draw(glbAPos, glbANormal, glbAUv, glbASkinWeights, glbUHasTex, glbUBaseColor, glbUTexture)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    /**
     * Renders the modular Avramania Castle & Siege courtyard fortress for [ZoneId.EMERALD_CASTLE]
     * with exact 1:1 metre offsets scaled by 1.45x, open gate archway with raised portcullis,
     * 4 corner round towers, central North Keep tower, courtyard stair, hanging banners,
     * flickering braziers, and smooth sightline cutaway transparency behind walls/towers.
     */
    private fun drawEmeraldCastle(
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float,
        heroX: Float,
        cutawayFocusY: Float,
        heroZ: Float,
        preview: Boolean
    ) {
        val s = 1.45f
        glbShader.use()
        GLES20.glUniform3fv(glbUSunDir, 1, atm.sunDir, 0)
        GLES20.glUniform3fv(glbUSunCol, 1, atm.sunCol, 0)
        GLES20.glUniform3fv(glbUSkyAmb, 1, atm.skyAmb, 0)
        GLES20.glUniform3fv(glbUGroundAmb, 1, atm.groundAmb, 0)
        GLES20.glUniform3fv(glbUFogColor, 1, atm.horizon, 0)
        GLES20.glUniform1f(glbUFogDensity, atm.fogDensity)
        GLES20.glUniform3fv(glbUCameraPos, 1, camPos, 0)
        GLES20.glUniform1f(glbUHitFlash, 0f)
        GLES20.glUniform1f(glbUAlpha, 1f)
        if (!preview) {
            GLES20.glUniform3f(glbUCutawayFocus, heroX, cutawayFocusY, heroZ)
            GLES20.glUniform1f(glbUCutawayRadius, 2.65f)
        } else {
            GLES20.glUniform1f(glbUCutawayRadius, 0f)
        }
        if (glbUBones >= 0) {
            GLES20.glUniformMatrix4fv(glbUBones, GlbModel.MAX_SHADER_BONES, false, identityBonesFlat, 0)
        }
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        fun drawPiece(key: String, cx: Float, cy: Float, cz: Float, yawDeg: Float, glowBoost: Float = 1f) {
            val model = castleModels[key] ?: return
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, cx * s, cy * s, cz * s)
            if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, s, s, s)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(glbUMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(glbUModel, 1, false, modelMatrix, 0)
            GLES20.glUniform3f(glbUClassTint, glowBoost, glowBoost, glowBoost)
            model.draw(glbAPos, glbANormal, glbAUv, glbASkinWeights, glbUHasTex, glbUBaseColor, glbUTexture)
        }

        // South wall (z = +10, yaw = 0°) with open gatehouse centered at x = 0
        drawPiece("curtain", -8f, 0f, 10f, 0f)
        drawPiece("slit", -6f, 0f, 10f, 0f)
        drawPiece("curtain", -4f, 0f, 10f, 0f)
        drawPiece("gate", -2f, 0f, 10f, 0f)
        drawPiece("portcullis", 0f, 2.25f, 10f, 0f)
        drawPiece("curtain", 2f, 0f, 10f, 0f)
        drawPiece("slit", 4f, 0f, 10f, 0f)
        drawPiece("curtain", 6f, 0f, 10f, 0f)
        // Courtyard stairs hugging inner South wall
        drawPiece("stair", -8f, 0f, 10f, 0f)

        // North wall (z = -10, yaw = 180°)
        val northBays = intArrayOf(-6, -4, -2, 0, 2, 4, 6, 8)
        for (i in northBays.indices) {
            drawPiece(if (i % 2 == 1) "slit" else "curtain", northBays[i].toFloat(), 0f, -10f, 180f)
        }

        // East wall (x = +10, yaw = +90°)
        val eastBays = intArrayOf(-6, -4, -2, 0, 2, 4, 6, 8)
        for (i in eastBays.indices) {
            drawPiece(if (i % 2 == 1) "slit" else "curtain", 10f, 0f, eastBays[i].toFloat(), 90f)
        }

        // West wall (x = -10, yaw = -90°)
        val westBays = intArrayOf(-8, -6, -4, -2, 0, 2, 4, 6)
        for (i in westBays.indices) {
            drawPiece(if (i % 2 == 1) "slit" else "curtain", -10f, 0f, westBays[i].toFloat(), -90f)
        }

        // 4 Corner Round Towers
        val corners = arrayOf(
            -10f to -10f,
             10f to -10f,
            -10f to  10f,
             10f to  10f
        )
        for ((tx, tz) in corners) {
            drawPiece("tower_base", tx, 0f, tz, 0f)
            drawPiece("tower_mid", tx, 2.4f, tz, 0f)
            drawPiece("tower_mid", tx, 4.8f, tz, 0f)
            drawPiece("tower_top", tx, 7.2f, tz, 0f)
            drawPiece("tower_roof", tx, 9.2f, tz, 0f)
        }

        // Central North Keep Tower (door section has height 4.80 -> top at y = 7.2)
        drawPiece("tower_base", 0f, 0f, -10.5f, 0f)
        drawPiece("tower_door", 0f, 2.4f, -10.5f, 0f)
        drawPiece("tower_top", 0f, 7.2f, -10.5f, 0f)
        drawPiece("tower_roof", 0f, 9.2f, -10.5f, 0f)

        // Hanging Banners (local geometry hangs downward from y = 0)
        drawPiece("banner", -1.45f, 5.8f, 10.48f, 0f)
        drawPiece("banner", 1.45f, 5.8f, 10.48f, 0f)
        drawPiece("banner", -3.5f, 4.4f, -8.35f, 0f)
        drawPiece("banner", 3.5f, 4.4f, -8.35f, 0f)
        drawPiece("banner", -8.35f, 4.4f, 0f, 90f)
        drawPiece("banner", 8.35f, 4.4f, 0f, -90f)

        // Lit Braziers
        val braziers = arrayOf(
            -2.7f to 11.4f,
             2.7f to 11.4f,
            -2.4f to  7.2f,
             2.4f to  7.2f,
            -5.5f to -4.5f,
             5.5f to -4.5f,
            -5.5f to  2.8f,
             5.5f to  2.8f
        )
        for ((bx, bz) in braziers) {
            val flicker = 1f + (0.24f + sin(time * 9f + bx) * 0.10f) * 0.45f
            drawPiece("brazier", bx, 0f, bz, 0f, flicker)
        }

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glUniform1f(glbUCutawayRadius, 0f)
        activateWorldShader(atm, camPos, time)

        // Warm flickering flame cores inside each brazier bowl
        for ((bx, bz) in braziers) {
            val pulse = 0.85f + 0.18f * sin(time * 11f + bx * 1.7f + bz)
            val fw = 0.24f * s * pulse
            val fh = 0.34f * s * (0.9f + 0.2f * cos(time * 13f + bx))
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, bx * s, 1.18f * s + fh * 0.32f, bz * s)
            Matrix.scaleM(modelMatrix, 0, fw, fh, fw)
            drawMesh(meshes.unitSphere, modelMatrix, 1.0f, 0.62f, 0.16f, 0.92f, 0.95f, 0f)
        }
    }

    /**
     * Renders the modular Avramania Dungeon & Ruins underground hall for [ZoneId.ROMINA_DUNGEON]
     * scaled 1.65x: tiled stone floor, perimeter walls with rhythmic torches & flickering flames,
     * vaulted North crown arches, iron prison cells with ajar doors, central colonnade pillars,
     * treasure chests, rubble, skulls, cobwebs, and smooth sightline cutaway transparency.
     */
    private fun drawRominaDungeon(
        currentFloor: Int,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float,
        heroX: Float,
        cutawayFocusY: Float,
        heroZ: Float,
        preview: Boolean
    ) {
        val s = RominaDungeonLayout.SCALE
        val minDrawFloor = (currentFloor - 1).coerceAtLeast(1)
        val maxDrawFloor = (currentFloor + 1).coerceAtMost(7)

        glbShader.use()
        GLES20.glUniform3fv(glbUSunDir, 1, atm.sunDir, 0)
        GLES20.glUniform3fv(glbUSunCol, 1, atm.sunCol, 0)
        GLES20.glUniform3fv(glbUSkyAmb, 1, atm.skyAmb, 0)
        GLES20.glUniform3fv(glbUGroundAmb, 1, atm.groundAmb, 0)
        GLES20.glUniform3fv(glbUFogColor, 1, atm.horizon, 0)
        GLES20.glUniform1f(glbUFogDensity, atm.fogDensity)
        GLES20.glUniform3fv(glbUCameraPos, 1, camPos, 0)
        GLES20.glUniform1f(glbUHitFlash, 0f)
        GLES20.glUniform1f(glbUAlpha, 1f)
        if (glbUBones >= 0) {
            GLES20.glUniformMatrix4fv(glbUBones, GlbModel.MAX_SHADER_BONES, false, identityBonesFlat, 0)
        }
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        fun drawPiece(key: String, cx: Float, cy: Float, cz: Float, yawDeg: Float, glowBoost: Float = 1f) {
            val model = dungeonModels[key] ?: return
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, cx * s, cy * s, cz * s)
            if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, s, s, s)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(glbUMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(glbUModel, 1, false, modelMatrix, 0)
            GLES20.glUniform3f(glbUClassTint, glowBoost, glowBoost, glowBoost)
            model.draw(glbAPos, glbANormal, glbAUv, glbASkinWeights, glbUHasTex, glbUBaseColor, glbUTexture)
        }

        val torchGlowCoords = ArrayList<FloatArray>(48)
        fun drawWallTorch(bx: Float, bz: Float, yawDeg: Float, baseY: Float) {
            drawPiece("wall_torch", bx, baseY, bz, yawDeg)
            val rad = Math.toRadians(yawDeg.toDouble())
            val cosR = cos(rad).toFloat()
            val sinR = sin(rad).toFloat()
            val lx = 1.0f
            val lz = 0.33f
            val wx = bx + lx * cosR + lz * sinR
            val wz = bz - lx * sinR + lz * cosR
            val flicker = 1.25f + 0.22f * sin(time * 10f + wx * 1.3f + wz)
            drawPiece("flame", wx, baseY + 1.56f, wz, yawDeg, flicker)
            torchGlowCoords.add(floatArrayOf(wx, baseY + 1.72f, wz))
        }

        // 1. Opaque stone floor tiles for nearby floors + seamless connecting staircases
        GLES20.glUniform1f(glbUCutawayRadius, 0f)
        for (floorNum in minDrawFloor..maxDrawFloor) {
            val f = RominaDungeonLayout.floorSpec(floorNum)
            var gx = f.xMinUnit
            while (gx < f.xMaxUnit - 0.1f) {
                var gz = f.zNearUnit
                while (gz > f.zFarUnit + 0.1f) {
                    drawPiece("floor", gx, f.baseYUnit, gz, 0f)
                    gz -= 2f
                }
                gx += 2f
            }
        }
        for (st in RominaDungeonLayout.stairs) {
            if (st.fromFloor in minDrawFloor..maxDrawFloor || st.toFloor in minDrawFloor..maxDrawFloor) {
                // Single physical staircase used both to climb UP and walk back DOWN
                drawPiece("stair", st.x0Unit, st.baseYUnit, st.zNearUnit, 0f)
            }
        }

        // 2. Smooth sightline cutaway dithering for walls, arches, pillars & props
        if (!preview) {
            GLES20.glUniform3f(glbUCutawayFocus, heroX, cutawayFocusY, heroZ)
            GLES20.glUniform1f(glbUCutawayRadius, 2.65f)
        }

        for (floorNum in minDrawFloor..maxDrawFloor) {
            val f = RominaDungeonLayout.floorSpec(floorNum)
            val y = f.baseYUnit
            val zNear = f.zNearUnit
            val zFar = f.zFarUnit

            // North wall (z = zFar, yaw = 0°) with open arch to UP stair
            var bx = f.xMinUnit
            while (bx < f.xMaxUnit - 0.1f) {
                val isUpArch = f.upStairX0Unit != null && kotlin.math.abs(bx - f.upStairX0Unit) < 0.1f
                val isTorchBay = !isUpArch && ((bx - f.xMinUnit).toInt() % 4 == 0)
                when {
                    isUpArch -> drawPiece("arch", bx, y, zFar, 0f)
                    isTorchBay -> drawWallTorch(bx, zFar, 0f, y)
                    else -> drawPiece("wall", bx, y, zFar, 0f)
                }
                bx += 2f
            }

            // South wall (z = zNear, yaw = 180°) with open arch to DOWN stair (same staircase!)
            bx = f.xMinUnit
            while (bx < f.xMaxUnit - 0.1f) {
                val isDownArch = f.downStairX0Unit != null && kotlin.math.abs(bx - f.downStairX0Unit) < 0.1f
                val isTorchBay = !isDownArch && ((bx - f.xMinUnit).toInt() % 4 == 2)
                when {
                    isDownArch -> drawPiece("arch", bx + 2f, y, zNear, 180f)
                    isTorchBay -> drawWallTorch(bx + 2f, zNear, 180f, y)
                    else -> drawPiece("wall", bx + 2f, y, zNear, 180f)
                }
                bx += 2f
            }

            // West wall (x = xMin, yaw = +90°)
            var bz = zNear
            while (bz > zFar + 0.1f) {
                if ((zNear - bz).toInt() % 4 == 2) drawWallTorch(f.xMinUnit, bz, 90f, y)
                else drawPiece("wall", f.xMinUnit, y, bz, 90f)
                bz -= 2f
            }

            // East wall (x = xMax, yaw = -90°)
            bz = zNear
            while (bz > zFar + 0.1f) {
                if ((zNear - bz).toInt() % 4 == 2) drawWallTorch(f.xMaxUnit, bz - 2f, -90f, y)
                else drawPiece("wall", f.xMaxUnit, y, bz - 2f, -90f)
                bz -= 2f
            }

            // Corner trim blocks
            drawPiece("corner", f.xMinUnit, y, zFar, 0f)
            drawPiece("corner", f.xMaxUnit, y, zFar, -90f)
            drawPiece("corner", f.xMinUnit, y, zNear, 90f)
            drawPiece("corner", f.xMaxUnit, y, zNear, 180f)

            // 3. Per-floor interior architecture (exact match with RominaDungeonLayout collision!)
            val midZ = zNear - 4f
            when (floorNum) {
                1 -> {
                    drawPiece("pillar", -3f, y, midZ, 0f)
                    drawPiece("pillar", 3f, y, midZ, 0f)
                    drawPiece("chest", -5.0f, y, zFar + 0.9f, 35f)
                    drawPiece("rubble", -5.2f, y, zNear - 0.9f, 25f)
                    drawPiece("skull", -4.4f, y, zFar + 1.4f, 30f)
                }
                2 -> {
                    drawPiece("pillar", -2.5f, y, midZ, 0f)
                    drawPiece("pillar", 2.5f, y, midZ, 0f)
                    drawPiece("chest", 5.0f, y, zFar + 0.9f, -35f)
                    drawPiece("rubble", 5.0f, y, zNear - 1.0f, 120f)
                    drawPiece("skull", 4.2f, y, zFar + 1.4f, -40f)
                }
                3 -> {
                    for (px in floatArrayOf(-3.2f, 3.2f)) {
                        drawPiece("pillar", px, y, zNear - 2.6f, 0f)
                        drawPiece("pillar", px, y, zNear - 5.6f, 0f)
                    }
                    drawPiece("chest", -5.0f, y, zFar + 0.9f, 35f)
                    drawPiece("bars", -5.8f, y, midZ, 90f)
                    drawPiece("bars", 5.8f, y, midZ, -90f)
                    drawPiece("skull", -4.4f, y, zFar + 1.4f, 22f)
                }
                4 -> {
                    // Checkpoint Hall (with Merchant NPC)
                    drawPiece("pillar", -3f, y, midZ, 0f)
                    drawPiece("pillar", 3f, y, midZ, 0f)
                    drawPiece("rubble", 5.2f, y, zFar + 1.0f, 95f)
                }
                5 -> {
                    // Vault of Treasures: twin side chests & central pillars
                    drawPiece("pillar", -2.5f, y, midZ, 0f)
                    drawPiece("pillar", 2.5f, y, midZ, 0f)
                    for (cz in floatArrayOf(zNear - 2.5f, zNear - 5.5f)) {
                        drawPiece("chest", -5.0f, y, cz, 90f)
                        drawPiece("chest", 5.0f, y, cz, -90f)
                    }
                }
                6 -> {
                    // Sanctum Gauntlet leading to Boss Sanctum
                    for (pz in floatArrayOf(zNear - 2.6f, zNear - 5.4f)) {
                        drawPiece("pillar", -2.6f, y, pz, 0f)
                        drawPiece("pillar", 2.6f, y, pz, 0f)
                    }
                    drawPiece("rubble", -5.0f, y, zFar + 1.0f, 45f)
                    drawPiece("rubble", 5.0f, y, zFar + 1.0f, -45f)
                }
                7 -> {
                    // Grand Boss Sanctum: wide open arena with 6 royal chests along outer walls
                    for (cz in floatArrayOf(zNear - 3.0f, zNear - 6.0f, zNear - 9.0f)) {
                        drawPiece("chest", -6.9f, y, cz, 90f)
                        drawPiece("chest", 6.9f, y, cz, -90f)
                    }
                }
            }

            drawPiece("web", f.xMinUnit + 0.15f, y + 2.38f, zFar + 0.15f, -90f)
            drawPiece("web", f.xMaxUnit - 0.15f, y + 2.38f, zFar + 0.15f, 0f)
        }

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glUniform1f(glbUCutawayRadius, 0f)
        activateWorldShader(atm, camPos, time)

        // Glowing embers around wall torch flames (crimson-amber on Floor 7 Boss Sanctum)
        val emberG = if (currentFloor == 7) 0.36f else 0.64f
        val emberB = if (currentFloor == 7) 0.22f else 0.18f
        for (tc in torchGlowCoords) {
            val pulse = 0.85f + 0.20f * sin(time * 12f + tc[0] * 1.9f + tc[2])
            val r = 0.14f * s * pulse
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, tc[0] * s, tc[1] * s, tc[2] * s)
            Matrix.scaleM(modelMatrix, 0, r, r * 1.35f, r)
            drawMesh(meshes.unitSphere, modelMatrix, 1.0f, emberG, emberB, 0.78f, 0.96f, 0f)
        }

        // Dramatic crimson boss arena ring painted on Floor 7 center
        if (7 in minDrawFloor..maxDrawFloor) {
            val f7 = RominaDungeonLayout.floorSpec(7)
            val pulse = 0.55f + 0.25f * sin(time * 2.4f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 0f, f7.baseYM + 0.12f, f7.centerZM - 1.2f)
            Matrix.scaleM(modelMatrix, 0, 5.4f, 1.0f, 5.4f)
            drawMesh(meshes.auraRuneRing, modelMatrix, 1.0f, 0.22f, 0.24f, pulse, 0.92f, 0f)
        }
    }

    /**
     * Renders Vulkaros the Emberforged Juggernaut with FULL 11-bone GPU Linear Blend Skinning
     * driven by the Mixamo zombie/mutant mocap clips (idle, run, scream, hit, death, attack,
     * punch, mutant_punch / overhead_slam) from monster_anims.bin, auto-grounded feet, and a
     * pulsing molten magma glow.
     */
    private fun drawGlbVulkaros(
        model: GlbModel,
        animator: MonsterAnimator?,
        m: MonsterEntity,
        my: Float,
        sc: Float,
        flash: Float,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float
    ) {
        val isDead = !m.alive
        val isAtk = m.attackAnim > 0.02f
        val isScream = m.screamAnim > 0.02f
        val isHit = m.hitAnim > 0.02f

        var lungeFwd = 0f
        if (isAtk) {
            val p = (1f - m.attackAnim).coerceIn(0f, 1f)
            lungeFwd = when (m.attackClipName) {
                "overhead_slam" -> when {
                    p < 0.56f -> -0.14f * (p / 0.56f)
                    p < 0.74f -> -0.14f + 0.78f * ((p - 0.56f) / 0.18f)
                    else -> 0.64f * (1f - (p - 0.74f) / 0.26f)
                }
                else -> sin(p * Math.PI).toFloat() * 0.48f
            }
        } else if (isHit) {
            lungeFwd = -sin(m.hitAnim * Math.PI.toFloat()) * 0.22f
        }

        val yawRad = Math.toRadians(m.yaw.toDouble())
        val dx = (sin(yawRad) * lungeFwd).toFloat()
        val dz = (cos(yawRad) * lungeFwd).toFloat()

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, m.x + dx, my, m.z + dz)
        Matrix.rotateM(modelMatrix, 0, m.yaw, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sc, sc, sc)

        val magmaPulse = 0.18f + 0.12f * sin(time * 3.4f + m.uid) +
            (if (isAtk) 0.28f else 0f) + (if (isScream) 0.22f else 0f)
        val boost = 1f + magmaPulse * 0.45f

        if (animator == null) {
            drawStaticGlb(
                model = model,
                matrix = modelMatrix,
                atm = atm,
                camPos = camPos,
                tintR = 1.06f,
                tintG = 0.98f,
                tintB = 0.94f,
                enhanceGlow = magmaPulse,
                hitFlash = flash * 0.65f
            )
            activateWorldShader(atm, camPos, time)
            return
        }

        val hipDy = sampleMonsterClip(animator, m)
        val rest = model.bonePivots

        npcPivots[MonsterAnimator.BONE_HIPS][0] = rest[0][0]
        npcPivots[MonsterAnimator.BONE_HIPS][1] = rest[0][1] + hipDy * 0.72f
        npcPivots[MonsterAnimator.BONE_HIPS][2] = rest[0][2]

        for (b in 1 until MonsterAnimator.BONE_COUNT) {
            val p = when (b) {
                MonsterAnimator.BONE_SPINE, MonsterAnimator.BONE_R_UPLEG, MonsterAnimator.BONE_L_UPLEG -> MonsterAnimator.BONE_HIPS
                MonsterAnimator.BONE_HEAD, MonsterAnimator.BONE_R_ARM, MonsterAnimator.BONE_L_ARM -> MonsterAnimator.BONE_SPINE
                MonsterAnimator.BONE_R_FOREARM -> MonsterAnimator.BONE_R_ARM
                MonsterAnimator.BONE_L_FOREARM -> MonsterAnimator.BONE_L_ARM
                MonsterAnimator.BONE_R_LEG -> MonsterAnimator.BONE_R_UPLEG
                else -> MonsterAnimator.BONE_L_UPLEG
            }
            rotVec3(
                monsterRotMats, p * 16,
                rest[b][0] - rest[p][0],
                rest[b][1] - rest[p][1],
                rest[b][2] - rest[p][2],
                monsterTmpVec
            )
            npcPivots[b][0] = npcPivots[p][0] + monsterTmpVec[0]
            npcPivots[b][1] = npcPivots[p][1] + monsterTmpVec[1]
            npcPivots[b][2] = npcPivots[p][2] + monsterTmpVec[2]
        }

        // Auto-ground lowest foot so Vulkaros never floats or sinks across zombie mocap clips
        if (!isDead) {
            rotVec3(monsterRotMats, MonsterAnimator.BONE_R_LEG * 16, 0f, -rest[MonsterAnimator.BONE_R_LEG][1], 0f, monsterTmpVec)
            val rFootY = npcPivots[MonsterAnimator.BONE_R_LEG][1] + monsterTmpVec[1]
            rotVec3(monsterRotMats, MonsterAnimator.BONE_L_LEG * 16, 0f, -rest[MonsterAnimator.BONE_L_LEG][1], 0f, monsterTmpVec)
            val lFootY = npcPivots[MonsterAnimator.BONE_L_LEG][1] + monsterTmpVec[1]
            val groundShift = (-kotlin.math.min(rFootY, lFootY)).coerceIn(-0.42f, 0.42f)
            for (b in 0 until MonsterAnimator.BONE_COUNT) {
                npcPivots[b][1] += groundShift
            }
        } else {
            val p = (1f - m.deathAnim).coerceIn(0f, 1f)
            val groundSink = -0.10f * p * p
            for (b in 0 until MonsterAnimator.BONE_COUNT) {
                npcPivots[b][1] += groundSink
            }
        }

        for (b in 0 until MonsterAnimator.BONE_COUNT) {
            val off = b * 16
            val pr = rest[b]
            val pp = npcPivots[b]
            val r00 = monsterRotMats[off]; val r01 = monsterRotMats[off + 4]; val r02 = monsterRotMats[off + 8]
            val r10 = monsterRotMats[off + 1]; val r11 = monsterRotMats[off + 5]; val r12 = monsterRotMats[off + 9]
            val r20 = monsterRotMats[off + 2]; val r21 = monsterRotMats[off + 6]; val r22 = monsterRotMats[off + 10]
            System.arraycopy(monsterRotMats, off, npcBoneMatricesFlat, off, 16)
            npcBoneMatricesFlat[off + 12] = pp[0] - (r00 * pr[0] + r01 * pr[1] + r02 * pr[2])
            npcBoneMatricesFlat[off + 13] = pp[1] - (r10 * pr[0] + r11 * pr[1] + r12 * pr[2])
            npcBoneMatricesFlat[off + 14] = pp[2] - (r20 * pr[0] + r21 * pr[1] + r22 * pr[2])
            npcBoneMatricesFlat[off + 15] = 1f
        }

        GLES20.glDisable(GLES20.GL_CULL_FACE)
        glbShader.use()
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(glbUModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3fv(glbUSunDir, 1, atm.sunDir, 0)
        GLES20.glUniform3fv(glbUSunCol, 1, atm.sunCol, 0)
        GLES20.glUniform3fv(glbUSkyAmb, 1, atm.skyAmb, 0)
        GLES20.glUniform3fv(glbUGroundAmb, 1, atm.groundAmb, 0)
        GLES20.glUniform3fv(glbUFogColor, 1, atm.horizon, 0)
        GLES20.glUniform1f(glbUFogDensity, atm.fogDensity)
        GLES20.glUniform3fv(glbUCameraPos, 1, camPos, 0)
        GLES20.glUniform1f(glbUHitFlash, flash * 0.65f)
        GLES20.glUniform3f(glbUClassTint, 1.06f * boost, 0.98f * boost, 0.94f * boost)
        GLES20.glUniform1f(glbUAlpha, 1f)
        if (glbUBones >= 0) {
            GLES20.glUniformMatrix4fv(glbUBones, GlbModel.MAX_SHADER_BONES, false, npcBoneMatricesFlat, 0)
        }
        model.draw(glbAPos, glbANormal, glbAUv, glbASkinWeights, glbUHasTex, glbUBaseColor, glbUTexture)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        activateWorldShader(atm, camPos, time)
    }

    private fun drawCharacter(
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float,
        x: Float, y: Float, z: Float, yaw: Float,
        isHero: Boolean,
        heroClass: HeroClass,
        walkCycle: Float,
        isMoving: Boolean,
        attackAnim: Float,
        spinAnim: Float,
        hitFlash: Float,
        weaponPlus: Int,
        heroLevel: Int,
        bodyColor: FloatArray
    ) {
        val swing = if (isMoving) sin(walkCycle) * 32f else 0f
        val bob = if (isMoving) kotlin.math.abs(sin(walkCycle)) * 0.08f else sin(time * 2.5f) * 0.03f
        val spinAngle = if (spinAnim > 0f) (1f - spinAnim) * 720f else 0f

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y + bob, z)
        Matrix.rotateM(modelMatrix, 0, yaw + spinAngle, 0f, 1f, 0f)

        val f = hitFlash
        val tr = 1f; val tg = 1f - f * 0.5f; val tb = 1f - f * 0.5f

        fun drawPart(mesh: Mesh, m: FloatArray, r: Float, g: Float, b: Float, em: Float, outline: Float = 0.024f) {
            drawMesh(mesh, m, r, g, b, 1f, em, 2f)
            drawOutline(mesh, m, outline)
            activateWorldShader(atm, camPos, time)
        }

        // Legs
        System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
        Matrix.translateM(childMatrix, 0, -0.17f, 0.58f, 0f)
        Matrix.rotateM(childMatrix, 0, swing, 1f, 0f, 0f)
        drawPart(meshes.heroLimb, childMatrix, 0.24f * tr, 0.26f * tg, 0.34f * tb, f * 0.5f)

        System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
        Matrix.translateM(childMatrix, 0, 0.17f, 0.58f, 0f)
        Matrix.rotateM(childMatrix, 0, -swing, 1f, 0f, 0f)
        drawPart(meshes.heroLimb, childMatrix, 0.24f * tr, 0.26f * tg, 0.34f * tb, f * 0.5f)

        // Torso armor
        System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
        Matrix.translateM(childMatrix, 0, 0f, 0.58f, 0f)
        drawPart(meshes.heroTorso, childMatrix, bodyColor[0] * tr, bodyColor[1] * tg, bodyColor[2] * tb, f * 0.5f)

        // Shoulder Pauldrons for heroic MMORPG silhouette
        for (sx in listOf(-0.41f, 0.41f)) {
            System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
            Matrix.translateM(childMatrix, 0, sx, 1.24f, 0f)
            drawPart(meshes.heroShoulder, childMatrix, 0.98f * tr, 0.84f * tg, 0.36f * tb, f * 0.4f, 0.02f)
        }

        if (isHero) {
            // Fluttering hero cape
            System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
            Matrix.translateM(childMatrix, 0, 0f, 1.24f, -0.22f)
            Matrix.rotateM(childMatrix, 0, if (isMoving) 26f + sin(walkCycle) * 10f else 10f, 1f, 0f, 0f)
            drawPart(meshes.heroCape, childMatrix, bodyColor[0] * 0.85f, bodyColor[1] * 0.85f, bodyColor[2] * 0.9f, 0f, 0.018f)

            // Radiant angel wings at level 5 or +4 weapon!
            if (heroLevel >= 5 || weaponPlus >= 4) {
                val wingFlap = sin(time * 3.8f) * 14f
                System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
                Matrix.translateM(childMatrix, 0, 0.18f, 1.15f, -0.26f)
                Matrix.rotateM(childMatrix, 0, -20f + wingFlap, 0f, 1f, 0f)
                drawMesh(meshes.wingMesh, childMatrix, 1f, 0.95f, 0.72f, 0.95f, 0.72f, 2f)

                System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
                Matrix.translateM(childMatrix, 0, -0.18f, 1.15f, -0.26f)
                Matrix.scaleM(childMatrix, 0, -1f, 1f, 1f)
                Matrix.rotateM(childMatrix, 0, -20f + wingFlap, 0f, 1f, 0f)
                drawMesh(meshes.wingMesh, childMatrix, 1f, 0.95f, 0.72f, 0.95f, 0.72f, 2f)
            }
        }

        // Head + class hair/hood
        System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
        Matrix.translateM(childMatrix, 0, 0f, 1.28f, 0f)
        drawPart(meshes.heroHead, childMatrix, tr, tg, tb, f * 0.4f, 0.022f)
        val hatMesh = when (heroClass) {
            HeroClass.FIGHTER -> meshes.fighterHair
            HeroClass.HUNTER -> meshes.hunterHood
            HeroClass.CLERIC -> meshes.clericHat
        }
        drawPart(hatMesh, childMatrix, tr, tg, tb, f * 0.4f, 0.020f)

        // Weapon arm + swing animation
        val atkRot = if (attackAnim > 0f) -sin(attackAnim * Math.PI).toFloat() * 88f else 0f
        System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
        Matrix.translateM(childMatrix, 0, 0.43f, 1.22f, 0f)
        Matrix.rotateM(childMatrix, 0, -swing * 0.75f + atkRot, 1f, 0f, 0f)
        drawPart(meshes.heroLimb, childMatrix, bodyColor[0], bodyColor[1], bodyColor[2], 0f)

        if (isHero) {
            val glow = (weaponPlus * 0.11f).coerceIn(0f, 0.88f)
            val wr = if (weaponPlus >= 6) 1f else 0.96f
            val wg = if (weaponPlus >= 3) 0.90f else 0.97f
            val wb = if (weaponPlus >= 6) 0.34f else 1f
            Matrix.translateM(childMatrix, 0, 0f, -0.45f, 0.18f)
            Matrix.rotateM(childMatrix, 0, 58f, 1f, 0f, 0f)
            when (heroClass) {
                HeroClass.FIGHTER -> drawPart(meshes.swordMesh, childMatrix, wr, wg, wb, glow, 0.015f)
                HeroClass.HUNTER -> drawPart(meshes.bowMesh, childMatrix, wr, wg, wb, glow, 0.015f)
                HeroClass.CLERIC -> {
                    drawPart(meshes.staffMesh, childMatrix, 1f, 1f, 1f, 0.08f, 0.014f)
                    drawMesh(meshes.staffOrb, childMatrix, 0.4f, 0.96f, 1f, 1f, 0.88f + glow * 0.12f, 2f)
                }
            }
        }

        // Left arm + Fighter Shield
        System.arraycopy(modelMatrix, 0, childMatrix, 0, 16)
        Matrix.translateM(childMatrix, 0, -0.43f, 1.22f, 0f)
        Matrix.rotateM(childMatrix, 0, swing * 0.75f, 1f, 0f, 0f)
        drawPart(meshes.heroLimb, childMatrix, bodyColor[0], bodyColor[1], bodyColor[2], 0f)
        if (isHero && heroClass == HeroClass.FIGHTER) {
            Matrix.translateM(childMatrix, 0, -0.14f, -0.35f, 0.24f)
            drawPart(meshes.shieldMesh, childMatrix, 1f, 1f, 1f, 0f, 0.016f)
        }
    }

    private fun drawSinglePortal(
        portal: com.example.game.PortalDef,
        py: Float,
        portalModel: GlbModel?,
        atm: ZoneAtmosphere,
        camPos: FloatArray,
        time: Float,
        alpha: Float
    ) {
        val faceYaw = when {
            portal.id == "p_to_snow" -> 65f
            portal.id == "p_f_to_castle" -> -55f
            portal.id == "p_to_dungeon" -> 180f
            portal.z < 0 -> 0f
            else -> 180f
        }
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, portal.x, py, portal.z)
        Matrix.rotateM(modelMatrix, 0, faceYaw, 0f, 1f, 0f)
        if (portalModel != null) {
            drawStaticGlb(portalModel, modelMatrix, atm, camPos, 1f, 1f, 1f, 0.08f, 0f, alpha, alpha < 0.99f)
        } else {
            drawMesh(meshes.portalArch, modelMatrix, 1f, 1f, 1f, kotlin.math.sqrt(alpha), 0.12f, 2f)
        }

        val ringR: Float
        val ringG: Float
        val ringB: Float
        when {
            portal.id == "p_d_to_romina" -> { ringR = 0.22f; ringG = 0.96f; ringB = 0.72f }
            portal.targetZone == ZoneId.EMERALD_CASTLE -> { ringR = 0.18f; ringG = 0.96f; ringB = 0.56f }
            portal.targetZone.isRominaDungeon -> { ringR = 0.72f; ringG = 0.36f; ringB = 1.0f }
            portal.targetZone == ZoneId.EMBER_CANYON -> { ringR = 1.0f; ringG = 0.48f; ringB = 0.18f }
            portal.targetZone == ZoneId.VOLCANO_ISLAND -> { ringR = 1.0f; ringG = 0.28f; ringB = 0.10f }
            portal.targetZone == ZoneId.SNOW_VILLAGE -> { ringR = 0.45f; ringG = 0.86f; ringB = 1.0f }
            portal.targetZone == ZoneId.WINTER_VILLAGE -> { ringR = 0.36f; ringG = 0.74f; ringB = 1.0f }
            else -> { ringR = 0.28f; ringG = 1.0f; ringB = 0.86f }
        }

        if (portalSwirlTex != 0) {
            val pulse = 0.5f + 0.5f * sin(time * 3.1f + portal.x)
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            GLES20.glDepthMask(false)
            portalSwirlShader.use()
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, portalSwirlTex)
            GLES20.glUniform1i(psUTexture, 0)
            GLES20.glUniform3f(psUColor, ringR, ringG, ringB)
            GLES20.glUniform1f(psUPulse, pulse)
            GLES20.glEnableVertexAttribArray(psAPos)
            GLES20.glEnableVertexAttribArray(psAUv)
            portalQuadBuf.position(0)
            GLES20.glVertexAttribPointer(psAPos, 3, GLES20.GL_FLOAT, false, 20, portalQuadBuf)
            portalQuadBuf.position(3)
            GLES20.glVertexAttribPointer(psAUv, 2, GLES20.GL_FLOAT, false, 20, portalQuadBuf)

            Matrix.setIdentityM(childMatrix, 0)
            Matrix.translateM(childMatrix, 0, portal.x, py, portal.z)
            Matrix.rotateM(childMatrix, 0, faceYaw, 0f, 1f, 0f)
            Matrix.translateM(childMatrix, 0, 0f, 2.535f, -0.03f)
            Matrix.rotateM(childMatrix, 0, time * 52f, 0f, 0f, 1f)
            val s1 = 1.06f + pulse * 0.03f
            Matrix.scaleM(childMatrix, 0, s1, s1, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, childMatrix, 0)
            GLES20.glUniformMatrix4fv(psUMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform1f(psUAlpha, 0.92f * alpha)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)

            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
            Matrix.setIdentityM(childMatrix, 0)
            Matrix.translateM(childMatrix, 0, portal.x, py, portal.z)
            Matrix.rotateM(childMatrix, 0, faceYaw, 0f, 1f, 0f)
            Matrix.translateM(childMatrix, 0, 0f, 2.535f, -0.015f)
            Matrix.rotateM(childMatrix, 0, -time * 78f, 0f, 0f, 1f)
            val s2 = 0.88f + (1f - pulse) * 0.06f
            Matrix.scaleM(childMatrix, 0, s2, s2, 1f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, childMatrix, 0)
            GLES20.glUniformMatrix4fv(psUMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform1f(psUAlpha, 0.58f * alpha)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)

            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDisableVertexAttribArray(psAPos)
            GLES20.glDisableVertexAttribArray(psAUv)
            if (alpha >= 0.99f) GLES20.glDepthMask(true)
            GLES20.glEnable(GLES20.GL_CULL_FACE)
            activateWorldShader(atm, camPos, time)
        } else {
            activateWorldShader(atm, camPos, time)
            Matrix.translateM(modelMatrix, 0, 0f, 2.535f, 0f)
            Matrix.rotateM(modelMatrix, 0, time * 60f, 0f, 0f, 1f)
            Matrix.translateM(modelMatrix, 0, 0f, -2.535f, 0f)
            drawMesh(
                meshes.portalRing, modelMatrix,
                ringR, ringG, ringB,
                0.95f * kotlin.math.sqrt(alpha), 0.90f, 2f
            )
        }
    }

    private fun computeObstacleAlpha(
        ox: Float,
        oy: Float,
        oz: Float,
        blockRadius: Float,
        minOffsetY: Float,
        maxOffsetY: Float,
        camPos: FloatArray,
        heroX: Float,
        focusY: Float,
        heroZ: Float,
        preview: Boolean
    ): Float {
        if (preview) return 1f
        val rx = heroX - camPos[0]
        val ry = focusY - camPos[1]
        val rz = heroZ - camPos[2]
        val lenXZ2 = rx * rx + rz * rz
        if (lenXZ2 < 0.25f) return 1f

        val t = (((ox - camPos[0]) * rx + (oz - camPos[2]) * rz) / lenXZ2)
        if (t <= 0.02f || t >= 0.97f) return 1f

        val closestX = camPos[0] + rx * t
        val closestY = camPos[1] + ry * t
        val closestZ = camPos[2] + rz * t

        val minY = oy + minOffsetY - 1.15f
        val maxY = oy + maxOffsetY + 0.85f
        if (closestY !in minY..maxY) return 1f

        val dx = ox - closestX
        val dz = oz - closestZ
        val d2 = dx * dx + dz * dz
        if (d2 >= blockRadius * blockRadius) return 1f

        val u = (kotlin.math.sqrt(d2) / blockRadius).coerceIn(0f, 1f)
        if (u <= 0.62f) return 0.26f
        val s = ((u - 0.62f) / 0.38f).coerceIn(0f, 1f)
        val smooth = s * s * (3f - 2f * s)
        return 0.26f + smooth * (0.98f - 0.26f)
    }

    private fun portalOcclusionAlpha(
        px: Float,
        py: Float,
        pz: Float,
        camPos: FloatArray,
        heroX: Float,
        focusY: Float,
        heroZ: Float,
        preview: Boolean
    ): Float = computeObstacleAlpha(px, py, pz, 3.55f, -0.4f, 6.7f, camPos, heroX, focusY, heroZ, preview)

    private fun propOcclusionAlpha(
        prop: ZoneProp,
        camPos: FloatArray,
        heroX: Float,
        focusY: Float,
        heroZ: Float,
        preview: Boolean
    ): Float {
        if (preview) return 1f
        val blockRadius: Float
        val minOffsetY: Float
        val maxOffsetY: Float
        when (prop.kind) {
            PropKind.OAK_TREE, PropKind.BIRCH_TREE, PropKind.MAPLE_TREE -> {
                blockRadius = 2.85f * prop.scale; minOffsetY = -0.5f; maxOffsetY = 7.4f * prop.scale
            }
            PropKind.PINE_TREE -> {
                blockRadius = 2.35f * prop.scale; minOffsetY = -0.5f; maxOffsetY = 7.8f * prop.scale
            }
            PropKind.PALM_TREE -> {
                blockRadius = 2.60f * prop.scale; minOffsetY = -0.5f; maxOffsetY = 7.0f * prop.scale
            }
            PropKind.COTTAGE -> {
                blockRadius = 3.85f * prop.scale; minOffsetY = -0.5f; maxOffsetY = 5.8f * prop.scale
            }
            PropKind.MONUMENT -> {
                blockRadius = 4.25f * prop.scale; minOffsetY = -0.5f; maxOffsetY = 6.5f * prop.scale
            }
            PropKind.VOLCANIC_ARCH -> {
                blockRadius = 3.70f * prop.scale; minOffsetY = -0.5f; maxOffsetY = 5.6f * prop.scale
            }
            PropKind.ROCK -> {
                blockRadius = 1.65f * prop.scale; minOffsetY = -0.5f; maxOffsetY = 2.9f * prop.scale
            }
            PropKind.CRYSTAL -> {
                blockRadius = 1.40f * prop.scale; minOffsetY = -0.4f; maxOffsetY = 3.6f * prop.scale
            }
            PropKind.LAMP_POST -> {
                blockRadius = 0.95f * prop.scale; minOffsetY = -0.4f; maxOffsetY = 4.4f * prop.scale
            }
            PropKind.BUSH -> {
                blockRadius = 1.35f * prop.scale; minOffsetY = -0.4f; maxOffsetY = 2.2f * prop.scale
            }
            PropKind.NATURE_REED, PropKind.NATURE_FERN -> {
                blockRadius = 0.95f * prop.scale; minOffsetY = -0.3f; maxOffsetY = 1.5f * prop.scale
            }
            PropKind.PROP_FENCE_SNOW, PropKind.PROP_PICKET_SNOW, PropKind.PROP_TROUGH -> {
                blockRadius = 1.45f * prop.scale; minOffsetY = -0.4f; maxOffsetY = 2.2f * prop.scale
            }
            PropKind.PROP_CRATE, PropKind.PROP_BARREL, PropKind.PROP_BARREL_DARK,
            PropKind.PROP_CAMPFIRE, PropKind.PROP_COOKING_SPIT, PropKind.PROP_BUCKET,
            PropKind.PROP_TUB, PropKind.PROP_STOOL, PropKind.PROP_SACK_OPEN,
            PropKind.PROP_SACK_TIED, PropKind.PROP_FIREWOOD -> {
                blockRadius = 1.05f * prop.scale; minOffsetY = -0.4f; maxOffsetY = 1.8f * prop.scale
            }
            PropKind.GRASS_TUFT, PropKind.FLOWER, PropKind.NATURE_HOSTA,
            PropKind.NATURE_SUCCULENT, PropKind.NATURE_MUSHROOM, PropKind.NATURE_MUSHROOM_LAVENDER -> return 1f
        }
        return computeObstacleAlpha(prop.x, prop.y, prop.z, blockRadius, minOffsetY, maxOffsetY, camPos, heroX, focusY, heroZ, false)
    }

    private fun drawUntexturedProp(prop: ZoneProp, mesh: Mesh, em: Float, detail: Float, alpha: Float = 1f) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, prop.x, prop.y, prop.z)
        Matrix.rotateM(modelMatrix, 0, prop.yaw, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, prop.scale, prop.scale, prop.scale)
        drawMesh(mesh, modelMatrix, 1f, 1f, 1f, alpha, em, detail)
    }

    private fun releaseNatureArray(arr: Array<SnowVillageMesh?>) {
        for (i in arr.indices) {
            arr[i]?.release()
            arr[i] = null
        }
    }

    private fun pickNatureMesh(arr: Array<SnowVillageMesh?>, prop: ZoneProp): SnowVillageMesh? {
        if (arr.isEmpty()) return null
        val idx = kotlin.math.abs((prop.x * 73f + prop.z * 37f).toInt()) % arr.size
        return arr[idx] ?: arr[0]
    }

    private fun drawNatureMesh(
        mesh: SnowVillageMesh,
        prop: ZoneProp,
        alpha: Float = 1f,
        tintR: Float = 1f,
        tintG: Float = 1f,
        tintB: Float = 1f,
        emissive: Float = 0.08f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, prop.x, prop.y, prop.z)
        Matrix.rotateM(modelMatrix, 0, prop.yaw, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, prop.scale, prop.scale, prop.scale)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(uTint, tintR, tintG, tintB, 1f)
        GLES20.glUniform1f(uAlpha, alpha)
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform1f(uDetailMode, 0f)
        mesh.draw(aPos, aNormal, aColor)
    }

    private fun drawTexturedBatch(
        texId: Int,
        props: List<ZoneProp>,
        mesh: TexturedMesh,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
        offsetZ: Float = 0f
    ) {
        if (texId == 0 || props.isEmpty()) return
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        for (prop in props) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, prop.x, prop.y, prop.z)
            Matrix.rotateM(modelMatrix, 0, prop.yaw, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, prop.scale, prop.scale, prop.scale)
            if (offsetX != 0f || offsetY != 0f || offsetZ != 0f) {
                Matrix.translateM(modelMatrix, 0, offsetX, offsetY, offsetZ)
            }
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(texUMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniformMatrix4fv(texUModel, 1, false, modelMatrix, 0)
            mesh.draw(texAPos, texANormal, texAUv)
        }
    }

    private fun drawMesh(
        mesh: Mesh, model: FloatArray,
        r: Float, g: Float, b: Float, a: Float,
        emissive: Float, detailMode: Float
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0)
        GLES20.glUniform4f(uTint, r, g, b, a)
        GLES20.glUniform1f(uAlpha, a)
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform1f(uDetailMode, detailMode)
        mesh.draw(aPos, aNormal, aColor)
    }

    private fun projectToScreen(wx: Float, wy: Float, wz: Float): Pair<Float, Float>? {
        projVecIn[0] = wx; projVecIn[1] = wy; projVecIn[2] = wz; projVecIn[3] = 1f
        Matrix.multiplyMV(projVecOut, 0, vpMatrix, 0, projVecIn, 0)
        val w = projVecOut[3]
        if (w <= 0.1f) return null
        val ndcX = projVecOut[0] / w
        val ndcY = projVecOut[1] / w
        if (ndcX < -1.1f || ndcX > 1.1f || ndcY < -1.1f || ndcY > 1.1f) return null
        val sx = (ndcX + 1f) * 0.5f
        val sy = (1f - ndcY) * 0.5f
        return sx to sy
    }

    private fun emitHudSnapshot() {
        val snapshot = synchronized(simulation.lock) {
            val zone = simulation.currentZone
            val labels = ArrayList<WorldLabel>()
            val popupsOut = ArrayList<FloatingText>()

            if (!simulation.isPreviewMode) {
                for (npc in simulation.npcs) {
                    val ny = TerrainMath.getHeight(zone, npc.x, npc.z) + 2.45f
                    if (GameWorldSimulation.dist(simulation.heroX, simulation.heroZ, npc.x, npc.z) < 26f) {
                        projectToScreen(npc.x, ny, npc.z)?.let { (sx, sy) ->
                            labels.add(
                                WorldLabel(
                                    id = npc.id, text = npc.nameAr, subText = npc.titleAr,
                                    screenX = sx, screenY = sy, hpFraction = null,
                                    isBoss = false, isNpc = true, isSelected = false,
                                    isPortal = false, hasQuestMarker = npc.role == NpcRole.QUEST_GUIDE
                                )
                            )
                        }
                    }
                }
                for (portal in simulation.portals) {
                    val py = TerrainMath.getHeight(zone, portal.x, portal.z) + 5.5f
                    if (GameWorldSimulation.dist(simulation.heroX, simulation.heroZ, portal.x, portal.z) < 32f) {
                        projectToScreen(portal.x, py, portal.z)?.let { (sx, sy) ->
                            labels.add(
                                WorldLabel(
                                    id = portal.id, text = portal.labelAr, subText = null,
                                    screenX = sx, screenY = sy, hpFraction = null,
                                    isBoss = false, isNpc = false, isSelected = false, isPortal = true
                                )
                            )
                        }
                    }
                }
                if (zone == ZoneId.ROMINA_DUNGEON) {
                    val curFloor = simulation.currentDungeonFloor
                    for (st in RominaDungeonLayout.stairs) {
                        if (st.fromFloor in (curFloor - 1)..(curFloor + 1)) {
                            if (GameWorldSimulation.dist(simulation.heroX, simulation.heroZ, st.centerXM, st.zNearM) < 28f) {
                                projectToScreen(st.centerXM, st.baseYM + 4.4f, st.zNearM)?.let { (sx, sy) ->
                                    labels.add(
                                        WorldLabel(
                                            id = "stair_up_${st.fromFloor}",
                                            text = if (st.toFloor == 7) "▲ قاعة الزعيم (ط7)" else "▲ الطابق ${st.toFloor}",
                                            subText = null, screenX = sx, screenY = sy, hpFraction = null,
                                            isBoss = st.toFloor == 7, isNpc = false, isSelected = false,
                                            isPortal = false, isStair = true
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                for (m in simulation.monsters) {
                    if (!m.alive) continue
                    val d = GameWorldSimulation.dist(simulation.heroX, simulation.heroZ, m.x, m.z)
                    if (d < 24f || m.type.isBoss || m.uid == simulation.selectedMonsterUid) {
                        val bob = when (m.type) {
                            MonsterType.IMP -> 0.28f + sin(m.animPhase) * 0.22f
                            MonsterType.DRAGON_BOSS -> 0.18f + sin(m.animPhase * 0.8f) * 0.14f
                            else -> 0f
                        }
                        val heightOffset = when (m.type) {
                            MonsterType.DRAGON_BOSS -> 3.7f * m.type.scale * 0.72f
                            MonsterType.TREANT -> 2.15f * m.type.scale
                            MonsterType.VULKAROS -> 2.18f * m.type.scale
                            MonsterType.ICE_MONSTER -> 2.05f * m.type.scale
                            MonsterType.EMBER_KNIGHT -> 2.0f * m.type.scale
                            else -> 1.85f * m.type.scale
                        }
                        val my = TerrainMath.getHeight(zone, m.x, m.z) + bob + heightOffset
                        projectToScreen(m.x, my, m.z)?.let { (sx, sy) ->
                            labels.add(
                                WorldLabel(
                                    id = "m_${m.uid}", text = m.type.nameAr,
                                    subText = if (m.type.isBoss) "زعيم" else null,
                                    screenX = sx, screenY = sy,
                                    hpFraction = m.hp.toFloat() / m.maxHp.toFloat(),
                                    isBoss = m.type.isBoss, isNpc = false,
                                    isSelected = m.uid == simulation.selectedMonsterUid,
                                    isPortal = false, hasQuestMarker = m.type.id == simulation.activeQuestMonsterId,
                                    level = m.level,
                                    levelDiffColorKind = GameCatalog.getLevelDiffColorKind(m.level, simulation.heroLevel)
                                )
                            )
                        }
                    }
                }
                for (pop in simulation.popups) {
                    projectToScreen(pop.worldX, pop.worldY, pop.worldZ)?.let { (sx, sy) ->
                        val t = (pop.life / pop.maxLife).coerceIn(0f, 1f)
                        popupsOut.add(
                            FloatingText(
                                id = pop.id, text = pop.text,
                                screenX = sx, screenY = sy,
                                color = pop.color, isCrit = pop.isCrit,
                                alpha = t, scale = if (pop.isCrit) 1.25f else 1.0f
                            )
                        )
                    }
                }
            }

            val herbMarkers = ArrayList<WorldHerbMarker>()
            val crystalMarkers = ArrayList<WorldCrystalMarker>()
            if (!simulation.isPreviewMode) {
                for (h in simulation.herbNodes) {
                    if (!h.available) continue
                    val d = GameWorldSimulation.dist(simulation.heroX, simulation.heroZ, h.x, h.z)
                    if (d < 28f) {
                        val bob = sin(simulation.elapsedTime * 2.6f + h.uid * 1.3f) * 0.12f
                        val hy = TerrainMath.getHeight(zone, h.x, h.z) + 0.72f + bob
                        projectToScreen(h.x, hy, h.z)?.let { (sx, sy) ->
                            val scale = (14f / (d + 7f)).coerceIn(0.42f, 1.35f)
                            herbMarkers.add(
                                WorldHerbMarker(
                                    uid = h.uid,
                                    herbId = h.herbId,
                                    nameAr = h.nameAr,
                                    screenX = sx,
                                    screenY = sy,
                                    isNearby = simulation.nearbyHerb?.uid == h.uid,
                                    scale = scale
                                )
                            )
                        }
                    }
                }
                for (c in simulation.crystalNodes) {
                    if (!c.available) continue
                    val d = GameWorldSimulation.dist(simulation.heroX, simulation.heroZ, c.x, c.z)
                    if (d < 30f) {
                        val bob = sin(simulation.elapsedTime * 2.1f + c.uid * 1.7f) * 0.10f
                        val cy = TerrainMath.getHeight(zone, c.x, c.z) + 0.85f + bob
                        projectToScreen(c.x, cy, c.z)?.let { (sx, sy) ->
                            val scale = (15f / (d + 7f)).coerceIn(0.44f, 1.40f)
                            crystalMarkers.add(
                                WorldCrystalMarker(
                                    uid = c.uid,
                                    crystalId = c.crystalId,
                                    nameAr = c.nameAr,
                                    requiredLevel = c.requiredLevel,
                                    screenX = sx,
                                    screenY = sy,
                                    isNearby = simulation.nearbyCrystal?.uid == c.uid,
                                    scale = scale
                                )
                            )
                        }
                    }
                }
            }

            val selected = simulation.monsters.firstOrNull { it.uid == simulation.selectedMonsterUid && it.alive }
            val skills = GameCatalog.getSkillsForClass(simulation.heroClass)

            HudSnapshot(
                heroX = simulation.heroX,
                heroZ = simulation.heroZ,
                heroYaw = simulation.heroYaw,
                cameraYaw = simulation.cameraYaw,
                currentZone = zone,
                currentDungeonFloor = simulation.currentDungeonFloor,
                targetName = selected?.type?.nameAr,
                targetHpFraction = selected?.let { it.hp.toFloat() / it.maxHp.toFloat() } ?: 0f,
                targetHpText = selected?.let { "${it.hp}/${it.maxHp}" } ?: "",
                targetIsBoss = selected?.type?.isBoss ?: false,
                targetLevel = selected?.level,
                targetLevelDiffColorKind = selected?.let { GameCatalog.getLevelDiffColorKind(it.level, simulation.heroLevel) } ?: 0,
                skillCooldowns = simulation.skillCooldowns.copyOf(),
                skillMaxCooldowns = floatArrayOf(skills[0].cooldownSec, skills[1].cooldownSec, skills[2].cooldownSec),
                nearbyNpcRole = simulation.nearbyNpc?.role,
                nearbyNpcName = simulation.nearbyNpc?.nameAr,
                nearbyPortal = simulation.nearbyPortal,
                nearbyHerbUid = simulation.nearbyHerb?.uid,
                nearbyHerbName = simulation.nearbyHerb?.nameAr,
                nearbyCrystalUid = simulation.nearbyCrystal?.uid,
                nearbyCrystalName = simulation.nearbyCrystal?.nameAr,
                nearbyCrystalReqLevel = simulation.nearbyCrystal?.requiredLevel ?: 1,
                floatingTexts = popupsOut,
                worldLabels = labels,
                herbMarkers = herbMarkers,
                crystalMarkers = crystalMarkers,
                minimapDots = simulation.getMinimapDots(),
                activeBuffs = simulation.getActiveBuffsSnapshot(),
                isPoisoned = simulation.poisonTimer > 0f,
                isAutoHunt = simulation.isAutoHunt,
                isDead = simulation.heroDead,
                isMounted = simulation.isMounted
            )
        }
        onHudSnapshot(snapshot)
    }
}
