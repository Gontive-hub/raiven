package com.example.engine3d

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-detail stylized anime fantasy 3D mesh library inspired by Arafesta / Fiesta Online.
 */
class GameMeshes {
    // Shared primitives
    val skyDome: Mesh = buildSkyDome()
    val unitSphere: Mesh = MeshBuilder().apply { addSphere(0f, 0f, 0f, 1f, 1f, 1f, 10, 14, 1f, 1f, 1f) }.build()
    val cubeMesh: Mesh = MeshBuilder().apply { addBox(0f, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f) }.build()
    val shadowDisc: Mesh = MeshBuilder().apply { addDisc(0f, 0.04f, 0f, 1f, 22, 0.05f, 0.08f, 0.14f, 0.42f) }.build()
    val ringFlat: Mesh = MeshBuilder().apply { addRing(0f, 0.06f, 0f, 0.72f, 1.0f, 32, 1f, 1f, 1f, 0.9f) }.build()
    val auraRuneRing: Mesh = buildAuraRuneRing()
    val portalRing: Mesh = buildPortalRing()
    val pitVoidDisc: Mesh = buildPitVoidDisc()
    val pitCraterRim: Mesh = buildPitCraterRim()
    val crystalShard: Mesh = buildCrystalCluster()
    val floatingIsland: Mesh = buildFloatingIsland()

    // Environment props (higher-poly geometry + real uploaded UV-mapped textures!)
    val oakTree: Mesh = buildOakTree()
    val pineTree: Mesh = buildPineTree()
    val palmTrunk: Mesh = buildPalmTrunk()
    val palmCrown: TexturedMesh = TexturedMesh.buildPalmCrownMesh()
    val palmTrunkTextured: TexturedMesh = TexturedMesh.buildCurvedPalmTrunkMesh()
    val oakTrunkTextured: TexturedMesh = TexturedMesh.buildTreeTrunkMesh(
        baseR = 0.42f, topR = 0.24f, height = 3.35f, leanX = 0.14f, curveAmount = 0.12f,
        radialSegs = 8, heightSegs = 5, uRepeat = 1f, vRepeat = 2.4f, withBranches = true
    )
    val oakCanopyTextured: TexturedMesh = TexturedMesh.buildLeafCanopyMesh(
        centerY = 3.85f, radiusX = 2.05f, radiusY = 1.48f, cardCount = 16, cardSize = 2.05f, seed = 101
    )
    val pineTrunkTextured: TexturedMesh = TexturedMesh.buildTreeTrunkMesh(
        baseR = 0.32f, topR = 0.10f, height = 5.25f,
        radialSegs = 8, heightSegs = 5, uRepeat = 1f, vRepeat = 3.0f
    )
    val pineCanopyTextured: TexturedMesh = TexturedMesh.buildPineCanopyMesh()
    val birchTrunkTextured: TexturedMesh = TexturedMesh.buildTreeTrunkMesh(
        baseR = 0.24f, topR = 0.11f, height = 4.35f, leanX = -0.18f, curveAmount = 0.18f,
        radialSegs = 8, heightSegs = 6, uRepeat = 1f, vRepeat = 3.4f, withBranches = true
    )
    val birchCanopyTextured: TexturedMesh = TexturedMesh.buildLeafCanopyMesh(
        centerY = 4.45f, radiusX = 1.65f, radiusY = 1.85f, cardCount = 15, cardSize = 1.85f, seed = 202
    )
    val mapleTrunkTextured: TexturedMesh = TexturedMesh.buildTreeTrunkMesh(
        baseR = 0.38f, topR = 0.20f, height = 3.55f, leanX = 0.22f, curveAmount = -0.15f,
        radialSegs = 8, heightSegs = 5, uRepeat = 1f, vRepeat = 2.5f, withBranches = true
    )
    val mapleCanopyTextured: TexturedMesh = TexturedMesh.buildLeafCanopyMesh(
        centerY = 4.0f, radiusX = 2.20f, radiusY = 1.55f, cardCount = 17, cardSize = 2.15f, seed = 303
    )
    val bushTextured: TexturedMesh = TexturedMesh.buildLeafCanopyMesh(
        centerY = 0.42f, radiusX = 0.72f, radiusY = 0.48f, cardCount = 9, cardSize = 0.92f, seed = 404
    )
    val flowerPatchTextured: TexturedMesh = TexturedMesh.buildFlowerPatchMesh()
    val grassTuftTextured: TexturedMesh = TexturedMesh.buildGrassTuftMesh()
    val rockTextured: TexturedMesh = TexturedMesh.buildTexturedRockMesh()

    val cottage: Mesh = buildCottage()
    val monument: Mesh = buildSunMonument()
    val lampPost: Mesh = buildLampPost()
    val rock: Mesh = buildRock()
    val volcanicArch: Mesh = buildVolcanicArch()
    val flowerPatch: Mesh = buildFlowerPatch()
    val portalArch: Mesh = buildPortalArch()
    val lootCoin: Mesh = buildLootOrb()

    // Articulated Anime Character parts
    val heroHead: Mesh = buildHeroHead()
    val heroTorso: Mesh = buildHeroTorso()
    val heroShoulder: Mesh = MeshBuilder().apply { addSphere(0f, 0f, 0f, 0.22f, 0.17f, 0.22f, 7, 10, 1f, 0.88f, 0.42f) }.build()
    val heroLimb: Mesh = buildHeroLimb()
    val heroCape: Mesh = MeshBuilder().apply {
        addBox(0f, -0.36f, -0.02f, 0.60f, 0.80f, 0.06f, 1f, 1f, 1f)
        addBox(0f, -0.78f, -0.03f, 0.68f, 0.10f, 0.07f, 0.98f, 0.80f, 0.28f)
    }.build()
    val fighterHair: Mesh = buildFighterHair()
    val hunterHood: Mesh = buildHunterHood()
    val clericHat: Mesh = buildClericHood()

    // Ornate Class Weapons
    val swordMesh: Mesh = buildSword()
    val shieldMesh: Mesh = buildShield()
    val bowMesh: Mesh = buildBow()
    val staffMesh: Mesh = buildStaff()
    val staffOrb: Mesh = MeshBuilder().apply {
        addSphere(0f, 1.42f, 0f, 0.22f, 0.27f, 0.22f, 8, 12, 0.35f, 0.94f, 1.0f)
        addRing(0f, 1.42f, 0f, 0.30f, 0.36f, 16, 0.98f, 0.86f, 0.36f)
    }.build()
    val arrowMesh: Mesh = buildArrow()
    val slashArcMesh: Mesh = buildSlashArc()
    val wingMesh: Mesh = buildWing()

    // High-detail Monster meshes
    val shroomMesh: Mesh = buildShroom()
    val wolfMesh: Mesh = buildWolf()
    val impMesh: Mesh = buildImp()
    val treantMesh: Mesh = buildTreant()
    val lizardMesh: Mesh = buildLizard()
    val emberKnightMesh: Mesh = buildEmberKnight()
    val dragonBodyMesh: Mesh = buildDragonBody()
    val dragonWingMesh: Mesh = buildDragonWing()

    // Articulated humanoid monster parts (pivot at 0,0,0; limbs hang down along -Y)
    val emberTorsoMesh: Mesh = buildEmberTorso()
    val emberHeadMesh: Mesh = buildEmberHead()
    val emberUpperArmMesh: Mesh = buildEmberUpperArm()
    val emberForeArmMesh: Mesh = buildEmberForeArm()
    val emberThighMesh: Mesh = buildEmberThigh()
    val emberShinMesh: Mesh = buildEmberShin()
    val emberSwordMesh: Mesh = buildEmberSword()

    val treantTorsoMesh: Mesh = buildTreantTorso()
    val treantHeadMesh: Mesh = buildTreantHead()
    val treantUpperArmMesh: Mesh = buildTreantUpperArm()
    val treantForeArmMesh: Mesh = buildTreantForeArm()
    val treantThighMesh: Mesh = buildTreantThigh()
    val treantShinMesh: Mesh = buildTreantShin()

    // Articulated Imp (arms + wings driven by Mixamo Zombie Running & Attack!)
    val impTorsoMesh: Mesh = buildImpTorso()
    val impArmMesh: Mesh = buildImpArm()
    val impWingMesh: Mesh = buildImpWing()

    // Articulated Lizard (4 striding legs + lunging torso/head)
    val lizardBodyMesh: Mesh = buildLizardBody()
    val lizardLegMesh: Mesh = buildLizardLeg()

    // Articulated Dragon Boss (rear-up torso + 4 striding legs + flapping wings)
    val dragonCoreMesh: Mesh = buildDragonCore()
    val dragonLegMesh: Mesh = buildDragonLeg()

    private fun buildSkyDome(): Mesh {
        val b = MeshBuilder()
        val r = 148f
        val lat = 16
        val lon = 28
        for (i in 0 until lat) {
            val t0 = PI * i / lat
            val t1 = PI * (i + 1) / lat
            for (j in 0 until lon) {
                val p0 = 2.0 * PI * j / lon
                val p1 = 2.0 * PI * (j + 1) / lon
                fun v(t: Double, p: Double) {
                    val x = (sin(t) * cos(p) * r).toFloat()
                    val y = (cos(t) * r).toFloat()
                    val z = (sin(t) * sin(p) * r).toFloat()
                    b.vertex(x, y, z, 0f, 1f, 0f, 1f, 1f, 1f)
                }
                v(t0, p0); v(t1, p1); v(t1, p0)
                v(t0, p0); v(t0, p1); v(t1, p1)
            }
        }
        return b.build()
    }

    private fun buildFloatingIsland(): Mesh = MeshBuilder().apply {
        // Tapered rocky underside
        addCylinder(0f, -2.6f, 0f, 0.35f, 3.8f, 2.8f, 10, 0.54f, 0.50f, 0.46f)
        // Lush emerald floating top
        addCylinder(0f, 0.2f, 0f, 3.8f, 4.1f, 0.7f, 12, 0.24f, 0.74f, 0.30f)
        // Tiny castle tower spire
        addCylinder(0f, 0.9f, 0f, 0.9f, 0.7f, 2.8f, 8, 0.94f, 0.92f, 0.86f)
        addCone(0f, 3.7f, 0f, 1.05f, 2.2f, 8, 0.20f, 0.54f, 0.90f)
        // Small side pine
        addCone(-1.9f, 0.9f, 0.8f, 0.95f, 2.1f, 7, 0.16f, 0.62f, 0.36f)
    }.build()

    private fun buildAuraRuneRing(): Mesh = MeshBuilder().apply {
        addRing(0f, 0.08f, 0f, 0.86f, 0.98f, 32, 1f, 1f, 1f, 0.9f)
        for (i in 0 until 8) {
            val a = i * (PI / 4.0)
            val rx = cos(a).toFloat() * 0.92f
            val rz = sin(a).toFloat() * 0.92f
            addBox(rx, 0.10f, rz, 0.16f, 0.04f, 0.16f, 1f, 0.96f, 0.72f)
        }
    }.build()

    private fun buildOakTree(): Mesh = MeshBuilder().apply {
        addCylinder(0f, 0f, 0f, 0.40f, 0.23f, 2.4f, 9, 0.46f, 0.28f, 0.14f)
        addSphere(0f, 3.0f, 0f, 1.60f, 1.32f, 1.55f, 8, 12, 0.20f, 0.72f, 0.26f)
        addSphere(0.75f, 2.60f, 0.45f, 1.05f, 0.90f, 1.02f, 7, 10, 0.29f, 0.80f, 0.29f)
        addSphere(-0.68f, 2.68f, -0.42f, 0.98f, 0.88f, 0.98f, 7, 10, 0.16f, 0.64f, 0.25f)
        addSphere(0.15f, 3.65f, 0.15f, 0.90f, 0.72f, 0.88f, 6, 9, 0.36f, 0.86f, 0.32f)
    }.build()

    private fun buildPineTree(): Mesh = MeshBuilder().apply {
        addCylinder(0f, 0f, 0f, 0.36f, 0.22f, 1.9f, 9, 0.38f, 0.24f, 0.15f)
        addCone(0f, 1.35f, 0f, 1.85f, 2.1f, 10, 0.10f, 0.48f, 0.34f)
        addCone(0f, 2.65f, 0f, 1.42f, 1.95f, 10, 0.14f, 0.58f, 0.40f)
        addCone(0f, 3.85f, 0f, 0.96f, 1.65f, 10, 0.20f, 0.68f, 0.46f)
    }.build()

    private fun buildPalmTrunk(): Mesh = MeshBuilder().apply {
        // Segmented curved golden-brown palm trunk with coconuts at top
        var cx = 0f
        var y = 0f
        val segs = 6
        val segH = 0.72f
        for (i in 0 until segs) {
            val r0 = 0.34f - i * 0.032f
            val r1 = 0.34f - (i + 1) * 0.032f
            val shade = if (i % 2 == 0) 1.0f else 0.88f
            addCylinder(cx, y, 0f, r0, r1, segH, 9, 0.62f * shade, 0.44f * shade, 0.24f * shade)
            cx += 0.09f
            y += segH
        }
        // Cluster of stylized coconuts tucked beneath the fronds
        addSphere(cx + 0.14f, y - 0.15f, 0.12f, 0.18f, 0.16f, 0.18f, 5, 7, 0.42f, 0.26f, 0.12f)
        addSphere(cx - 0.14f, y - 0.18f, 0.10f, 0.17f, 0.15f, 0.17f, 5, 7, 0.38f, 0.24f, 0.11f)
        addSphere(cx, y - 0.14f, -0.16f, 0.18f, 0.16f, 0.18f, 5, 7, 0.45f, 0.29f, 0.13f)
    }.build()

    private fun buildCottage(): Mesh = MeshBuilder().apply {
        addBox(0f, 0.25f, 0f, 5.0f, 0.5f, 4.2f, 0.62f, 0.60f, 0.56f)
        addBox(0f, 1.72f, 0f, 4.6f, 2.45f, 3.8f, 0.97f, 0.93f, 0.83f)
        for (sx in listOf(-2.26f, 2.26f)) {
            for (sz in listOf(-1.86f, 1.86f)) {
                addBox(sx, 1.72f, sz, 0.26f, 2.55f, 0.26f, 0.45f, 0.28f, 0.15f)
            }
        }
        // Horizontal decorative timber crossbeam
        addBox(0f, 2.55f, 1.92f, 4.6f, 0.18f, 0.14f, 0.45f, 0.28f, 0.15f)
        // Door & arch frame
        addBox(0f, 1.15f, 1.92f, 1.05f, 1.65f, 0.14f, 0.44f, 0.26f, 0.13f)
        addBox(0f, 2.02f, 1.96f, 1.25f, 0.18f, 0.22f, 0.68f, 0.66f, 0.62f)
        // Glowing warm leaded windows with sills
        for (wx in listOf(-1.35f, 1.35f)) {
            addBox(wx, 1.68f, 1.92f, 0.76f, 0.76f, 0.12f, 1.0f, 0.86f, 0.44f)
            addBox(wx, 1.28f, 1.98f, 0.92f, 0.12f, 0.24f, 0.45f, 0.28f, 0.15f)
            addBox(wx, 1.68f, 1.99f, 0.06f, 0.74f, 0.04f, 0.45f, 0.28f, 0.15f)
            addBox(wx, 1.68f, 1.99f, 0.74f, 0.06f, 0.04f, 0.45f, 0.28f, 0.15f)
        }
        // Iconic blue Arafesta roof with overhanging eaves
        addRoofGable(0f, 2.90f, 0f, 5.7f, 2.25f, 4.7f, 0.16f, 0.46f, 0.84f)
        addBox(1.35f, 4.35f, -0.7f, 0.68f, 1.65f, 0.68f, 0.58f, 0.54f, 0.52f)
    }.build()

    private fun buildSunMonument(): Mesh = MeshBuilder().apply {
        addCylinder(0f, 0f, 0f, 4.0f, 3.6f, 0.45f, 18, 0.88f, 0.86f, 0.80f)
        addCylinder(0f, 0.45f, 0f, 2.8f, 2.5f, 0.42f, 16, 0.92f, 0.90f, 0.84f)
        addDisc(0f, 0.90f, 0f, 2.38f, 18, 0.22f, 0.84f, 0.98f, 0.90f)
        addCylinder(0f, 0.8f, 0f, 0.98f, 0.56f, 1.6f, 8, 0.96f, 0.76f, 0.24f)
        addCone(0f, 2.4f, 0f, 0.90f, 4.6f, 8, 1.0f, 0.90f, 0.36f)
        for (i in 0 until 4) {
            val a = i * (PI / 2.0) + PI / 4.0
            addCone(cos(a).toFloat() * 1.25f, 0.85f, sin(a).toFloat() * 1.25f, 0.40f, 2.4f, 6, 1.0f, 0.82f, 0.30f)
        }
    }.build()

    private fun buildLampPost(): Mesh = MeshBuilder().apply {
        addCylinder(0f, 0f, 0f, 0.16f, 0.11f, 3.15f, 8, 0.32f, 0.25f, 0.20f)
        addBox(0f, 3.08f, 0.34f, 0.12f, 0.12f, 0.74f, 0.32f, 0.25f, 0.20f)
        addBox(0f, 2.75f, 0.62f, 0.38f, 0.46f, 0.38f, 1.0f, 0.88f, 0.46f)
        addCone(0f, 2.98f, 0.62f, 0.32f, 0.24f, 6, 0.26f, 0.20f, 0.16f)
    }.build()

    private fun buildRock(): Mesh = MeshBuilder().apply {
        addSphere(0f, 0.38f, 0f, 0.95f, 0.62f, 0.82f, 6, 9, 0.54f, 0.56f, 0.60f)
        addSphere(0.55f, 0.28f, 0.25f, 0.54f, 0.42f, 0.56f, 5, 8, 0.46f, 0.48f, 0.52f)
    }.build()

    private fun buildCrystalCluster(): Mesh = MeshBuilder().apply {
        addCone(0f, 0f, 0f, 0.50f, 2.75f, 6, 0.22f, 0.94f, 0.98f)
        addCone(0.46f, 0f, 0.25f, 0.34f, 1.75f, 6, 0.34f, 0.98f, 0.90f)
        addCone(-0.42f, 0f, -0.22f, 0.30f, 1.45f, 6, 0.18f, 0.80f, 1.0f)
    }.build()

    private fun buildVolcanicArch(): Mesh = MeshBuilder().apply {
        addCylinder(-1.85f, 0f, 0f, 0.72f, 0.50f, 4.3f, 8, 0.24f, 0.16f, 0.15f)
        addCylinder(1.85f, 0f, 0f, 0.72f, 0.50f, 4.3f, 8, 0.24f, 0.16f, 0.15f)
        addBox(0f, 4.2f, 0f, 4.8f, 0.88f, 1.05f, 0.28f, 0.17f, 0.15f)
        addCone(-1.85f, 4.25f, 0f, 0.50f, 1.25f, 6, 1.0f, 0.40f, 0.12f)
        addCone(1.85f, 4.25f, 0f, 0.50f, 1.25f, 6, 1.0f, 0.40f, 0.12f)
    }.build()

    private fun buildFlowerPatch(): Mesh = MeshBuilder().apply {
        val colors = arrayOf(
            floatArrayOf(1.0f, 0.85f, 0.25f),
            floatArrayOf(0.98f, 0.45f, 0.62f),
            floatArrayOf(0.42f, 0.84f, 1.0f)
        )
        for (i in 0 until 6) {
            val a = i * (2f * PI.toFloat() / 6f)
            val dist = 0.24f + (i % 2) * 0.36f
            val c = colors[i % colors.size]
            addSphere(cos(a) * dist, 0.16f, sin(a) * dist, 0.17f, 0.15f, 0.17f, 4, 7, c[0], c[1], c[2])
        }
    }.build()

    private fun buildPortalArch(): Mesh = MeshBuilder().apply {
        addCylinder(-2.25f, 0f, 0f, 0.54f, 0.42f, 4.5f, 10, 0.84f, 0.84f, 0.90f)
        addCylinder(2.25f, 0f, 0f, 0.54f, 0.42f, 4.5f, 10, 0.84f, 0.84f, 0.90f)
        addBox(0f, 4.55f, 0f, 5.6f, 0.68f, 1.0f, 0.94f, 0.80f, 0.38f)
        addCone(0f, 4.88f, 0f, 0.58f, 1.5f, 8, 0.28f, 0.94f, 1.0f)
    }.build()

    private fun buildPortalRing(): Mesh = MeshBuilder().apply {
        val segs = 28
        val r = 1.98f
        for (i in 0 until segs) {
            val a = 2.0 * PI * i / segs
            addBox(cos(a).toFloat() * r, 2.35f + sin(a).toFloat() * r, 0f, 0.26f, 0.26f, 0.18f, 0.28f, 0.96f, 1.0f)
        }
    }.build()

    private fun buildPitVoidDisc(): Mesh = MeshBuilder().apply {
        // Solid opaque abyssal hole floor so terrain never bleeds through the pit center
        addDisc(0f, 0.06f, 0f, 2.15f, 32, 0.01f, 0.02f, 0.06f, 1.0f)
        addDisc(0f, 0.075f, 0f, 1.65f, 28, 0.005f, 0.01f, 0.03f, 1.0f)
    }.build()

    private fun buildPitCraterRim(): Mesh = MeshBuilder().apply {
        val segs = 28
        for (i in 0 until segs) {
            val a0 = 2.0 * PI * i / segs
            val a1 = 2.0 * PI * (i + 1) / segs
            val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()

            // Natural rocky rim height modulation
            val h0 = 0.50f + 0.11f * sin(a0 * 3.0 + 0.4).toFloat() + 0.06f * cos(a0 * 7.0).toFloat()
            val h1 = 0.50f + 0.11f * sin(a1 * 3.0 + 0.4).toFloat() + 0.06f * cos(a1 * 7.0).toFloat()

            val rOuter = 3.55f
            val rCrestOut = 2.48f
            val rCrestIn = 2.08f
            val rBottom = 1.68f

            // Outer frosty slate crater slope (rising from ground y=-0.04 to rim crest h)
            vertex(c0 * rOuter, -0.04f, s0 * rOuter, c0 * 0.4f, 0.9f, s0 * 0.4f, 0.36f, 0.44f, 0.52f, 1f)
            vertex(c0 * rCrestOut, h0, s0 * rCrestOut, c0 * 0.3f, 0.95f, s0 * 0.3f, 0.64f, 0.78f, 0.90f, 1f)
            vertex(c1 * rCrestOut, h1, s1 * rCrestOut, c1 * 0.3f, 0.95f, s1 * 0.3f, 0.64f, 0.78f, 0.90f, 1f)

            vertex(c0 * rOuter, -0.04f, s0 * rOuter, c0 * 0.4f, 0.9f, s0 * 0.4f, 0.36f, 0.44f, 0.52f, 1f)
            vertex(c1 * rCrestOut, h1, s1 * rCrestOut, c1 * 0.3f, 0.95f, s1 * 0.3f, 0.64f, 0.78f, 0.90f, 1f)
            vertex(c1 * rOuter, -0.04f, s1 * rOuter, c1 * 0.4f, 0.9f, s1 * 0.4f, 0.36f, 0.44f, 0.52f, 1f)

            // Frosted rim lip crest
            vertex(c0 * rCrestOut, h0, s0 * rCrestOut, 0f, 1f, 0f, 0.78f, 0.90f, 0.98f, 1f)
            vertex(c0 * rCrestIn, h0 - 0.05f, s0 * rCrestIn, -c0 * 0.25f, 0.95f, -s0 * 0.25f, 0.24f, 0.36f, 0.48f, 1f)
            vertex(c1 * rCrestIn, h1 - 0.05f, s1 * rCrestIn, -c1 * 0.25f, 0.95f, -s1 * 0.25f, 0.24f, 0.36f, 0.48f, 1f)

            vertex(c0 * rCrestOut, h0, s0 * rCrestOut, 0f, 1f, 0f, 0.78f, 0.90f, 0.98f, 1f)
            vertex(c1 * rCrestIn, h1 - 0.05f, s1 * rCrestIn, -c1 * 0.25f, 0.95f, -s1 * 0.25f, 0.24f, 0.36f, 0.48f, 1f)
            vertex(c1 * rCrestOut, h1, s1 * rCrestOut, 0f, 1f, 0f, 0.78f, 0.90f, 0.98f, 1f)

            // Steep dark inward pit wall descending into the abyssal hole
            vertex(c0 * rCrestIn, h0 - 0.05f, s0 * rCrestIn, -c0 * 0.85f, 0.5f, -s0 * 0.85f, 0.08f, 0.14f, 0.24f, 1f)
            vertex(c0 * rBottom, 0.05f, s0 * rBottom, -c0 * 0.9f, 0.4f, -s0 * 0.9f, 0.01f, 0.02f, 0.06f, 1f)
            vertex(c1 * rBottom, 0.05f, s1 * rBottom, -c1 * 0.9f, 0.4f, -s1 * 0.9f, 0.01f, 0.02f, 0.06f, 1f)

            vertex(c0 * rCrestIn, h0 - 0.05f, s0 * rCrestIn, -c0 * 0.85f, 0.5f, -s0 * 0.85f, 0.08f, 0.14f, 0.24f, 1f)
            vertex(c1 * rBottom, 0.05f, s1 * rBottom, -c1 * 0.9f, 0.4f, -s1 * 0.9f, 0.01f, 0.02f, 0.06f, 1f)
            vertex(c1 * rCrestIn, h1 - 0.05f, s1 * rCrestIn, -c1 * 0.85f, 0.5f, -s1 * 0.85f, 0.08f, 0.14f, 0.24f, 1f)
        }
    }.build()

    private fun buildLootOrb(): Mesh = MeshBuilder().apply {
        addSphere(0f, 0.45f, 0f, 0.30f, 0.30f, 0.30f, 7, 10, 1.0f, 0.86f, 0.24f)
        addRing(0f, 0.45f, 0f, 0.36f, 0.50f, 16, 1.0f, 0.96f, 0.58f)
    }.build()

    private fun buildHeroHead(): Mesh = MeshBuilder().apply {
        addSphere(0f, 0.28f, 0f, 0.32f, 0.32f, 0.31f, 9, 14, 1.0f, 0.86f, 0.75f)
        // Larger expressive anime eyes
        addBox(-0.12f, 0.28f, 0.28f, 0.09f, 0.13f, 0.05f, 0.10f, 0.14f, 0.26f)
        addBox(0.12f, 0.28f, 0.28f, 0.09f, 0.13f, 0.05f, 0.10f, 0.14f, 0.26f)
        // Eye highlights
        addBox(-0.13f, 0.32f, 0.308f, 0.035f, 0.035f, 0.02f, 1f, 1f, 1f)
        addBox(0.11f, 0.32f, 0.308f, 0.035f, 0.035f, 0.02f, 1f, 1f, 1f)
        // Subtle rosy anime blush
        addBox(-0.19f, 0.19f, 0.26f, 0.08f, 0.04f, 0.04f, 0.98f, 0.62f, 0.62f)
        addBox(0.19f, 0.19f, 0.26f, 0.08f, 0.04f, 0.04f, 0.98f, 0.62f, 0.62f)
    }.build()

    private fun buildHeroTorso(): Mesh = MeshBuilder().apply {
        addBox(0f, 0.38f, 0f, 0.62f, 0.70f, 0.38f, 1f, 1f, 1f)
        // Golden chest trim & belt
        addBox(0f, 0.08f, 0f, 0.65f, 0.11f, 0.41f, 0.98f, 0.80f, 0.26f)
        addBox(0f, 0.08f, 0.22f, 0.18f, 0.15f, 0.06f, 1.0f, 0.92f, 0.48f)
    }.build()

    private fun buildHeroLimb(): Mesh = MeshBuilder().apply {
        addBox(0f, -0.26f, 0f, 0.22f, 0.52f, 0.22f, 1f, 1f, 1f)
        // Gold boot/gauntlet cuff
        addBox(0f, -0.46f, 0.02f, 0.24f, 0.14f, 0.26f, 0.96f, 0.78f, 0.26f)
    }.build()

    private fun buildFighterHair(): Mesh = MeshBuilder().apply {
        addSphere(0f, 0.42f, -0.05f, 0.36f, 0.25f, 0.35f, 7, 12, 0.68f, 0.42f, 0.19f)
        addCone(0f, 0.46f, 0.22f, 0.17f, 0.30f, 6, 0.78f, 0.50f, 0.22f)
        addCone(-0.22f, 0.44f, 0.0f, 0.15f, 0.35f, 6, 0.72f, 0.44f, 0.19f)
        addCone(0.22f, 0.44f, 0.0f, 0.15f, 0.35f, 6, 0.72f, 0.44f, 0.19f)
        addCone(0f, 0.48f, -0.24f, 0.18f, 0.34f, 6, 0.66f, 0.40f, 0.18f)
        addCylinder(0f, 0.40f, 0f, 0.34f, 0.34f, 0.07f, 14, 0.98f, 0.80f, 0.24f)
    }.build()

    private fun buildHunterHood(): Mesh = MeshBuilder().apply {
        addSphere(0f, 0.40f, -0.05f, 0.36f, 0.29f, 0.37f, 7, 12, 0.16f, 0.56f, 0.28f)
        addCone(0f, 0.44f, -0.28f, 0.23f, 0.38f, 7, 0.16f, 0.56f, 0.28f)
        addCone(0.32f, 0.48f, -0.05f, 0.09f, 0.46f, 5, 0.98f, 0.80f, 0.28f)
    }.build()

    private fun buildClericHood(): Mesh = MeshBuilder().apply {
        addSphere(0f, 0.40f, -0.06f, 0.36f, 0.30f, 0.37f, 7, 12, 0.18f, 0.42f, 0.88f)
        addCylinder(0f, 0.42f, 0.0f, 0.35f, 0.35f, 0.06f, 14, 0.94f, 0.96f, 1.0f)
        addCone(0f, 0.50f, 0.29f, 0.08f, 0.20f, 5, 0.35f, 0.94f, 1.0f)
    }.build()

    private fun buildSword(): Mesh = MeshBuilder().apply {
        addCylinder(0f, -0.26f, 0f, 0.06f, 0.06f, 0.38f, 8, 0.45f, 0.24f, 0.12f)
        addSphere(0f, -0.28f, 0f, 0.09f, 0.09f, 0.09f, 5, 7, 0.98f, 0.82f, 0.26f)
        // Winged ornate crossguard
        addBox(0f, 0.14f, 0f, 0.54f, 0.10f, 0.14f, 0.98f, 0.80f, 0.25f)
        addSphere(0f, 0.14f, 0.08f, 0.08f, 0.08f, 0.05f, 5, 7, 0.28f, 0.92f, 1.0f)
        // Gleaming fuller blade
        addBox(0f, 0.78f, 0f, 0.18f, 1.18f, 0.05f, 0.90f, 0.95f, 1.0f)
        addBox(0f, 0.74f, 0.03f, 0.06f, 0.92f, 0.02f, 0.98f, 0.84f, 0.34f)
        addCone(0f, 1.37f, 0f, 0.13f, 0.36f, 5, 0.98f, 0.99f, 1.0f)
    }.build()

    private fun buildShield(): Mesh = MeshBuilder().apply {
        addBox(0f, 0f, 0f, 0.60f, 0.72f, 0.10f, 0.84f, 0.22f, 0.24f)
        addBox(0f, 0f, 0.06f, 0.15f, 0.52f, 0.05f, 0.98f, 0.82f, 0.26f)
        addBox(0f, 0.04f, 0.06f, 0.42f, 0.15f, 0.05f, 0.98f, 0.82f, 0.26f)
    }.build()

    private fun buildBow(): Mesh = MeshBuilder().apply {
        addBox(0f, 0f, 0f, 0.09f, 0.60f, 0.09f, 0.54f, 0.34f, 0.15f)
        addBox(0f, 0.46f, -0.14f, 0.08f, 0.46f, 0.08f, 0.48f, 0.82f, 0.30f)
        addBox(0f, -0.46f, -0.14f, 0.08f, 0.46f, 0.08f, 0.48f, 0.82f, 0.30f)
        addBox(0f, 0f, -0.26f, 0.025f, 1.28f, 0.025f, 0.96f, 0.98f, 0.92f)
    }.build()

    private fun buildStaff(): Mesh = MeshBuilder().apply {
        addCylinder(0f, -0.25f, 0f, 0.055f, 0.065f, 1.58f, 8, 0.40f, 0.27f, 0.16f)
        addBox(0f, 1.20f, 0f, 0.42f, 0.12f, 0.16f, 0.98f, 0.82f, 0.28f)
        addCone(-0.22f, 1.22f, 0f, 0.08f, 0.30f, 5, 0.98f, 0.86f, 0.34f)
        addCone(0.22f, 1.22f, 0f, 0.08f, 0.30f, 5, 0.98f, 0.86f, 0.34f)
    }.build()

    private fun buildArrow(): Mesh = MeshBuilder().apply {
        addBox(0f, 0f, 0f, 0.05f, 0.05f, 0.96f, 0.92f, 0.95f, 0.65f)
        addCone(0f, 0f, 0.50f, 0.11f, 0.26f, 5, 0.45f, 1.0f, 0.58f)
    }.build()

    private fun buildSlashArc(): Mesh = MeshBuilder().apply {
        val segs = 14
        val startA = -1.25f
        val endA = 1.25f
        for (i in 0 until segs) {
            val t0 = i.toFloat() / segs
            val t1 = (i + 1).toFloat() / segs
            val a0 = startA + (endA - startA) * t0
            val a1 = startA + (endA - startA) * t1
            // Taper sharply at both crescent tips for crisp anime energy blade trail
            val taper0 = sin(t0 * PI).toFloat()
            val taper1 = sin(t1 * PI).toFloat()
            val rIn = 0.92f
            val rOut0 = 1.15f + 0.52f * taper0
            val rOut1 = 1.15f + 0.52f * taper1
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val aVal0 = 0.18f + 0.80f * taper0
            val aVal1 = 0.18f + 0.80f * taper1
            // Outer edge glowing brighter white-gold than inner trail
            vertex(s0 * rIn, 0f, c0 * rIn, 0f, 1f, 0f, 0.9f, 0.9f, 1f, aVal0 * 0.4f)
            vertex(s0 * rOut0, 0f, c0 * rOut0, 0f, 1f, 0f, 1f, 1f, 1f, aVal0)
            vertex(s1 * rOut1, 0f, c1 * rOut1, 0f, 1f, 0f, 1f, 1f, 1f, aVal1)

            vertex(s0 * rIn, 0f, c0 * rIn, 0f, 1f, 0f, 0.9f, 0.9f, 1f, aVal0 * 0.4f)
            vertex(s1 * rOut1, 0f, c1 * rOut1, 0f, 1f, 0f, 1f, 1f, 1f, aVal1)
            vertex(s1 * rIn, 0f, c1 * rIn, 0f, 1f, 0f, 0.9f, 0.9f, 1f, aVal1 * 0.4f)
        }
    }.build()

    private fun buildWing(): Mesh = MeshBuilder().apply {
        addBox(0.45f, 0.15f, 0f, 0.85f, 0.32f, 0.05f, 1.0f, 0.96f, 0.84f)
        addBox(0.95f, 0.30f, 0f, 0.52f, 0.24f, 0.04f, 1.0f, 0.90f, 0.62f)
        addBox(0.60f, -0.04f, 0f, 0.66f, 0.18f, 0.04f, 0.98f, 0.98f, 0.92f)
    }.build()

    private fun buildShroom(): Mesh = MeshBuilder().apply {
        addCylinder(0f, 0f, 0f, 0.39f, 0.32f, 0.64f, 12, 0.96f, 0.89f, 0.78f)
        addCone(0f, 0.55f, 0f, 0.92f, 0.68f, 14, 0.92f, 0.22f, 0.24f)
        addSphere(0.38f, 0.84f, 0.38f, 0.15f, 0.10f, 0.15f, 5, 7, 1f, 0.98f, 0.94f)
        addSphere(-0.36f, 0.88f, 0.28f, 0.14f, 0.09f, 0.14f, 5, 7, 1f, 0.98f, 0.94f)
        addBox(-0.14f, 0.38f, 0.33f, 0.11f, 0.09f, 0.06f, 0.14f, 0.08f, 0.08f)
        addBox(0.14f, 0.38f, 0.33f, 0.11f, 0.09f, 0.06f, 0.14f, 0.08f, 0.08f)
    }.build()

    private fun buildWolf(): Mesh = MeshBuilder().apply {
        addBox(0f, 0.56f, 0f, 0.60f, 0.50f, 1.16f, 0.46f, 0.49f, 0.58f)
        addBox(0f, 0.72f, 0.68f, 0.46f, 0.42f, 0.50f, 0.55f, 0.57f, 0.66f)
        addBox(0f, 0.64f, 1.04f, 0.24f, 0.20f, 0.32f, 0.34f, 0.36f, 0.42f)
        addCone(-0.16f, 0.92f, 0.60f, 0.10f, 0.26f, 5, 0.42f, 0.44f, 0.50f)
        addCone(0.16f, 0.92f, 0.60f, 0.10f, 0.26f, 5, 0.42f, 0.44f, 0.50f)
        addBox(-0.13f, 0.79f, 0.94f, 0.09f, 0.07f, 0.04f, 1.0f, 0.80f, 0.18f)
        addBox(0.13f, 0.79f, 0.94f, 0.09f, 0.07f, 0.04f, 1.0f, 0.80f, 0.18f)
        for (sx in listOf(-0.20f, 0.20f)) {
            for (sz in listOf(-0.38f, 0.38f)) {
                addBox(sx, 0.22f, sz, 0.16f, 0.44f, 0.16f, 0.35f, 0.37f, 0.44f)
            }
        }
        addBox(0f, 0.64f, -0.74f, 0.15f, 0.17f, 0.50f, 0.42f, 0.44f, 0.52f)
    }.build()

    private fun buildImp(): Mesh = MeshBuilder().apply {
        addSphere(0f, 1.05f, 0f, 0.50f, 0.54f, 0.44f, 8, 12, 0.34f, 0.22f, 0.72f)
        addCone(-0.26f, 1.46f, 0f, 0.13f, 0.36f, 6, 0.98f, 0.78f, 0.25f)
        addCone(0.26f, 1.46f, 0f, 0.13f, 0.36f, 6, 0.98f, 0.78f, 0.25f)
        addBox(-0.64f, 1.15f, -0.15f, 0.56f, 0.28f, 0.08f, 0.24f, 0.92f, 0.90f)
        addBox(0.64f, 1.15f, -0.15f, 0.56f, 0.28f, 0.08f, 0.24f, 0.92f, 0.90f)
        addBox(-0.16f, 1.12f, 0.40f, 0.11f, 0.11f, 0.05f, 0.40f, 1.0f, 0.96f)
        addBox(0.16f, 1.12f, 0.40f, 0.11f, 0.11f, 0.05f, 0.40f, 1.0f, 0.96f)
    }.build()

    private fun buildTreant(): Mesh = MeshBuilder().apply {
        addCylinder(0f, 0f, 0f, 0.94f, 0.66f, 2.35f, 12, 0.34f, 0.22f, 0.14f)
        addSphere(0f, 2.58f, 0f, 1.42f, 0.98f, 1.28f, 8, 12, 0.14f, 0.64f, 0.34f)
        addBox(-1.20f, 1.45f, 0.2f, 0.54f, 1.54f, 0.54f, 0.32f, 0.20f, 0.12f)
        addBox(1.20f, 1.45f, 0.2f, 0.54f, 1.54f, 0.54f, 0.32f, 0.20f, 0.12f)
        addBox(-0.28f, 1.65f, 0.70f, 0.24f, 0.17f, 0.08f, 0.35f, 1.0f, 0.92f)
        addBox(0.28f, 1.65f, 0.70f, 0.24f, 0.17f, 0.08f, 0.35f, 1.0f, 0.92f)
    }.build()

    private fun buildLizard(): Mesh = MeshBuilder().apply {
        addBox(0f, 0.45f, 0f, 0.74f, 0.50f, 1.38f, 0.90f, 0.30f, 0.14f)
        addBox(0f, 0.60f, 0.86f, 0.56f, 0.42f, 0.64f, 0.96f, 0.38f, 0.16f)
        addCone(0f, 0.74f, -0.35f, 0.17f, 0.40f, 5, 1.0f, 0.82f, 0.22f)
        addCone(0f, 0.74f, 0.15f, 0.17f, 0.40f, 5, 1.0f, 0.82f, 0.22f)
        addBox(-0.18f, 0.68f, 1.15f, 0.10f, 0.08f, 0.05f, 1.0f, 0.96f, 0.25f)
        addBox(0.18f, 0.68f, 1.15f, 0.10f, 0.08f, 0.05f, 1.0f, 0.96f, 0.25f)
        for (sx in listOf(-0.32f, 0.32f)) {
            for (sz in listOf(-0.42f, 0.42f)) {
                addBox(sx, 0.18f, sz, 0.22f, 0.36f, 0.22f, 0.68f, 0.20f, 0.10f)
            }
        }
    }.build()

    private fun buildEmberKnight(): Mesh = MeshBuilder().apply {
        addBox(0f, 0.55f, 0f, 0.66f, 0.92f, 0.48f, 0.22f, 0.18f, 0.22f)
        addBox(0f, 1.18f, 0f, 0.94f, 0.44f, 0.54f, 0.34f, 0.20f, 0.22f)
        addSphere(0f, 1.62f, 0f, 0.35f, 0.37f, 0.35f, 7, 10, 0.20f, 0.16f, 0.18f)
        addCone(-0.26f, 1.85f, 0f, 0.11f, 0.46f, 6, 1.0f, 0.40f, 0.12f)
        addCone(0.26f, 1.85f, 0f, 0.11f, 0.46f, 6, 1.0f, 0.40f, 0.12f)
        addBox(-0.12f, 1.62f, 0.33f, 0.13f, 0.08f, 0.05f, 1.0f, 0.50f, 0.12f)
        addBox(0.12f, 1.62f, 0.33f, 0.13f, 0.08f, 0.05f, 1.0f, 0.50f, 0.12f)
        addBox(0.68f, 1.15f, 0.35f, 0.19f, 1.72f, 0.10f, 1.0f, 0.46f, 0.10f)
    }.build()

    private fun buildDragonBody(): Mesh = MeshBuilder().apply {
        addSphere(0f, 1.25f, 0f, 0.94f, 0.74f, 1.50f, 9, 14, 0.82f, 0.14f, 0.16f)
        addSphere(0f, 0.98f, 0.15f, 0.66f, 0.46f, 1.14f, 7, 11, 0.98f, 0.78f, 0.28f)
        addCylinder(0f, 1.55f, 1.05f, 0.44f, 0.33f, 1.08f, 10, 0.86f, 0.16f, 0.18f)
        addBox(0f, 2.55f, 1.48f, 0.74f, 0.58f, 0.98f, 0.88f, 0.15f, 0.16f)
        addCone(-0.28f, 2.84f, 1.15f, 0.14f, 0.72f, 6, 0.98f, 0.80f, 0.32f)
        addCone(0.28f, 2.84f, 1.15f, 0.14f, 0.72f, 6, 0.98f, 0.80f, 0.32f)
        addBox(-0.26f, 2.66f, 1.92f, 0.17f, 0.13f, 0.08f, 1.0f, 0.94f, 0.25f)
        addBox(0.26f, 2.66f, 1.92f, 0.17f, 0.13f, 0.08f, 1.0f, 0.94f, 0.25f)
        addBox(0f, 1.05f, -1.85f, 0.40f, 0.34f, 1.48f, 0.74f, 0.12f, 0.14f)
        addCone(0f, 1.05f, -2.68f, 0.28f, 0.70f, 5, 1.0f, 0.74f, 0.22f)
        for (sx in listOf(-0.62f, 0.62f)) {
            for (sz in listOf(-0.72f, 0.62f)) {
                addBox(sx, 0.42f, sz, 0.36f, 0.84f, 0.36f, 0.64f, 0.11f, 0.13f)
            }
        }
    }.build()

    private fun buildDragonWing(): Mesh = MeshBuilder().apply {
        addBox(1.18f, 0.15f, 0f, 2.36f, 0.12f, 1.18f, 0.74f, 0.10f, 0.16f)
        addBox(2.28f, 0.36f, -0.15f, 1.22f, 0.10f, 0.90f, 0.96f, 0.52f, 0.16f)
        addBox(1.75f, -0.05f, -0.25f, 1.40f, 0.08f, 0.62f, 0.64f, 0.08f, 0.14f)
    }.build()

    // --- Articulated Ember Knight Parts (pivot at joint origin) ---
    private fun buildEmberTorso(): Mesh = MeshBuilder().apply {
        addBox(0f, 0.14f, 0f, 0.52f, 0.30f, 0.34f, 0.20f, 0.16f, 0.18f) // waist/pelvis belt
        addBox(0f, 0.44f, 0f, 0.72f, 0.48f, 0.40f, 0.28f, 0.18f, 0.20f) // armored chest
        addBox(0f, 0.44f, 0.21f, 0.42f, 0.12f, 0.04f, 1.0f, 0.44f, 0.10f) // glowing ember core slit
        addBox(0f, 0.16f, 0.18f, 0.18f, 0.10f, 0.04f, 1.0f, 0.52f, 0.12f) // buckle glow
    }.build()

    private fun buildEmberHead(): Mesh = MeshBuilder().apply {
        addSphere(0f, 0.22f, 0f, 0.28f, 0.30f, 0.28f, 7, 10, 0.20f, 0.16f, 0.18f)
        addCone(-0.22f, 0.44f, 0f, 0.09f, 0.40f, 6, 1.0f, 0.40f, 0.12f)
        addCone(0.22f, 0.44f, 0f, 0.09f, 0.40f, 6, 1.0f, 0.40f, 0.12f)
        addBox(-0.10f, 0.24f, 0.26f, 0.11f, 0.06f, 0.04f, 1.0f, 0.55f, 0.14f)
        addBox(0.10f, 0.24f, 0.26f, 0.11f, 0.06f, 0.04f, 1.0f, 0.55f, 0.14f)
    }.build()

    private fun buildEmberUpperArm(): Mesh = MeshBuilder().apply {
        addSphere(0f, 0f, 0f, 0.19f, 0.16f, 0.19f, 6, 8, 0.34f, 0.20f, 0.20f) // pauldron
        addCylinder(0f, -0.36f, 0f, 0.12f, 0.14f, 0.36f, 8, 0.22f, 0.17f, 0.20f)
    }.build()

    private fun buildEmberForeArm(): Mesh = MeshBuilder().apply {
        addCylinder(0f, -0.34f, 0f, 0.13f, 0.11f, 0.34f, 8, 0.26f, 0.19f, 0.22f)
        addBox(0f, -0.37f, 0f, 0.17f, 0.15f, 0.17f, 1.0f, 0.44f, 0.12f) // fiery gauntlet
    }.build()

    private fun buildEmberThigh(): Mesh = MeshBuilder().apply {
        addCylinder(0f, -0.44f, 0f, 0.14f, 0.17f, 0.44f, 8, 0.21f, 0.17f, 0.20f)
    }.build()

    private fun buildEmberShin(): Mesh = MeshBuilder().apply {
        addCylinder(0f, -0.42f, 0f, 0.11f, 0.13f, 0.42f, 8, 0.24f, 0.18f, 0.20f)
        addBox(0f, -0.44f, 0.08f, 0.18f, 0.12f, 0.30f, 0.16f, 0.13f, 0.15f) // boot
    }.build()

    private fun buildEmberSword(): Mesh = MeshBuilder().apply {
        addCylinder(0f, -0.18f, 0f, 0.05f, 0.05f, 0.34f, 8, 0.30f, 0.18f, 0.14f)
        addBox(0f, 0.18f, 0f, 0.44f, 0.09f, 0.12f, 0.96f, 0.46f, 0.12f)
        addBox(0f, 0.88f, 0f, 0.18f, 1.32f, 0.07f, 1.0f, 0.46f, 0.10f)
        addCone(0f, 1.54f, 0f, 0.12f, 0.30f, 5, 1.0f, 0.78f, 0.22f)
    }.build()

    // --- Articulated Treant Parts (pivot at joint origin) ---
    private fun buildTreantTorso(): Mesh = MeshBuilder().apply {
        addCylinder(0f, 0f, 0f, 0.68f, 0.60f, 1.08f, 10, 0.34f, 0.22f, 0.14f)
        addBox(-0.24f, 0.68f, 0.56f, 0.20f, 0.14f, 0.08f, 0.35f, 1.0f, 0.92f) // glowing eyes
        addBox(0.24f, 0.68f, 0.56f, 0.20f, 0.14f, 0.08f, 0.35f, 1.0f, 0.92f)
        addBox(0f, 0.38f, 0.60f, 0.24f, 0.28f, 0.06f, 0.22f, 0.85f, 0.62f) // forest rune core
    }.build()

    private fun buildTreantHead(): Mesh = MeshBuilder().apply {
        addSphere(0f, 0.42f, 0f, 1.08f, 0.78f, 0.98f, 8, 12, 0.14f, 0.64f, 0.34f)
        addSphere(-0.55f, 0.30f, 0.35f, 0.46f, 0.42f, 0.46f, 6, 8, 0.18f, 0.72f, 0.38f)
        addSphere(0.55f, 0.32f, 0.30f, 0.44f, 0.40f, 0.44f, 6, 8, 0.12f, 0.58f, 0.30f)
    }.build()

    private fun buildTreantUpperArm(): Mesh = MeshBuilder().apply {
        addCylinder(0f, -0.58f, 0f, 0.22f, 0.27f, 0.58f, 8, 0.32f, 0.20f, 0.12f)
        addSphere(0f, 0f, 0f, 0.29f, 0.24f, 0.29f, 6, 8, 0.16f, 0.62f, 0.32f) // moss shoulder
    }.build()

    private fun buildTreantForeArm(): Mesh = MeshBuilder().apply {
        addCylinder(0f, -0.58f, 0f, 0.25f, 0.21f, 0.58f, 8, 0.30f, 0.19f, 0.11f)
        addBox(0f, -0.64f, 0f, 0.38f, 0.34f, 0.38f, 0.26f, 0.16f, 0.10f) // heavy root fist
    }.build()

    private fun buildTreantThigh(): Mesh = MeshBuilder().apply {
        addCylinder(0f, -0.44f, 0f, 0.24f, 0.28f, 0.44f, 8, 0.34f, 0.22f, 0.14f)
    }.build()

    private fun buildTreantShin(): Mesh = MeshBuilder().apply {
        addCylinder(0f, -0.46f, 0f, 0.28f, 0.23f, 0.46f, 8, 0.30f, 0.20f, 0.12f)
        addBox(0f, -0.46f, 0.10f, 0.38f, 0.16f, 0.46f, 0.28f, 0.18f, 0.11f) // broad root foot
    }.build()

    // --- Articulated Imp Parts (pivot at joint origin) ---
    private fun buildImpTorso(): Mesh = MeshBuilder().apply {
        addSphere(0f, 0.25f, 0f, 0.46f, 0.50f, 0.40f, 8, 12, 0.34f, 0.22f, 0.72f)
        addCone(-0.24f, 0.64f, 0f, 0.12f, 0.34f, 6, 0.98f, 0.78f, 0.25f)
        addCone(0.24f, 0.64f, 0f, 0.12f, 0.34f, 6, 0.98f, 0.78f, 0.25f)
        addBox(-0.15f, 0.32f, 0.38f, 0.11f, 0.11f, 0.05f, 0.40f, 1.0f, 0.96f)
        addBox(0.15f, 0.32f, 0.38f, 0.11f, 0.11f, 0.05f, 0.40f, 1.0f, 0.96f)
    }.build()

    private fun buildImpArm(): Mesh = MeshBuilder().apply {
        addCylinder(0f, -0.34f, 0f, 0.08f, 0.10f, 0.34f, 6, 0.30f, 0.19f, 0.66f)
        addBox(0f, -0.38f, 0.02f, 0.15f, 0.14f, 0.15f, 0.42f, 0.96f, 0.95f) // glowing claw hand
    }.build()

    private fun buildImpWing(): Mesh = MeshBuilder().apply {
        addBox(0.32f, 0.04f, 0f, 0.60f, 0.26f, 0.06f, 0.24f, 0.92f, 0.90f)
    }.build()

    // --- Articulated Lizard Parts (pivot at hip/shoulder joint) ---
    private fun buildLizardBody(): Mesh = MeshBuilder().apply {
        addBox(0f, 0.45f, 0f, 0.74f, 0.50f, 1.38f, 0.90f, 0.30f, 0.14f)
        addBox(0f, 0.60f, 0.86f, 0.56f, 0.42f, 0.64f, 0.96f, 0.38f, 0.16f)
        addCone(0f, 0.74f, -0.35f, 0.17f, 0.40f, 5, 1.0f, 0.82f, 0.22f)
        addCone(0f, 0.74f, 0.15f, 0.17f, 0.40f, 5, 1.0f, 0.82f, 0.22f)
        addBox(-0.18f, 0.68f, 1.15f, 0.10f, 0.08f, 0.05f, 1.0f, 0.96f, 0.25f)
        addBox(0.18f, 0.68f, 1.15f, 0.10f, 0.08f, 0.05f, 1.0f, 0.96f, 0.25f)
        addBox(0f, 0.42f, -0.92f, 0.30f, 0.26f, 0.68f, 0.82f, 0.25f, 0.12f) // tail
    }.build()

    private fun buildLizardLeg(): Mesh = MeshBuilder().apply {
        addBox(0f, -0.18f, 0f, 0.22f, 0.36f, 0.22f, 0.68f, 0.20f, 0.10f)
        addBox(0f, -0.34f, 0.06f, 0.24f, 0.10f, 0.30f, 0.96f, 0.48f, 0.14f) // clawed foot
    }.build()

    // --- Articulated Dragon Boss Parts (separate legs so they animate cleanly!) ---
    private fun buildDragonCore(): Mesh = MeshBuilder().apply {
        addSphere(0f, 1.25f, 0f, 0.94f, 0.74f, 1.50f, 9, 14, 0.82f, 0.14f, 0.16f)
        addSphere(0f, 0.98f, 0.15f, 0.66f, 0.46f, 1.14f, 7, 11, 0.98f, 0.78f, 0.28f)
        addCylinder(0f, 1.55f, 1.05f, 0.44f, 0.33f, 1.08f, 10, 0.86f, 0.16f, 0.18f)
        addBox(0f, 2.55f, 1.48f, 0.74f, 0.58f, 0.98f, 0.88f, 0.15f, 0.16f)
        addCone(-0.28f, 2.84f, 1.15f, 0.14f, 0.72f, 6, 0.98f, 0.80f, 0.32f)
        addCone(0.28f, 2.84f, 1.15f, 0.14f, 0.72f, 6, 0.98f, 0.80f, 0.32f)
        addBox(-0.26f, 2.66f, 1.92f, 0.17f, 0.13f, 0.08f, 1.0f, 0.94f, 0.25f)
        addBox(0.26f, 2.66f, 1.92f, 0.17f, 0.13f, 0.08f, 1.0f, 0.94f, 0.25f)
        addBox(0f, 1.05f, -1.85f, 0.40f, 0.34f, 1.48f, 0.74f, 0.12f, 0.14f)
        addCone(0f, 1.05f, -2.68f, 0.28f, 0.70f, 5, 1.0f, 0.74f, 0.22f)
    }.build()

    private fun buildDragonLeg(): Mesh = MeshBuilder().apply {
        addBox(0f, -0.42f, 0f, 0.36f, 0.84f, 0.36f, 0.64f, 0.11f, 0.13f)
        addBox(0f, -0.80f, 0.12f, 0.42f, 0.18f, 0.50f, 0.96f, 0.66f, 0.22f) // golden claws
    }.build()
}
