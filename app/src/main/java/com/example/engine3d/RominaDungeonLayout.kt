package com.example.engine3d

import kotlin.math.sqrt

/**
 * Single source of truth for the continuous physical 7-floor Romina Dungeon.
 *
 * All 7 stone halls rise smoothly upward along -Z and +Y, connected directly by
 * alternating physical staircases (same staircase for climbing up and walking back down).
 * Zero teleporting, zero loading transitions, and zero inter-floor portals.
 */
object RominaDungeonLayout {
    const val SCALE = 1.65f
    const val FLOOR_H_UNIT = 2.40f
    const val STAIR_LEN_UNIT = 3.12f
    const val STAIR_WIDTH_UNIT = 2.0f

    const val FLOOR_H_M = FLOOR_H_UNIT * SCALE // 3.96m per floor

    data class DungeonFloorSpec(
        val number: Int,
        val subtitleAr: String,
        val recommendedLevel: Int,
        val baseYUnit: Float,
        val xMinUnit: Float,
        val xMaxUnit: Float,
        val zNearUnit: Float, // South edge (closest to entrance, larger Z)
        val zFarUnit: Float,  // North edge (farthest toward boss, smaller Z)
        val downStairX0Unit: Float?, // Null on Floor 1
        val upStairX0Unit: Float?    // Null on Floor 7
    ) {
        val baseYM: Float get() = baseYUnit * SCALE
        val xMinM: Float get() = xMinUnit * SCALE
        val xMaxM: Float get() = xMaxUnit * SCALE
        val zNearM: Float get() = zNearUnit * SCALE
        val zFarM: Float get() = zFarUnit * SCALE
        val centerZM: Float get() = (zNearM + zFarM) * 0.5f
    }

    data class DungeonStairSpec(
        val fromFloor: Int,
        val toFloor: Int,
        val x0Unit: Float,
        val zNearUnit: Float, // Connects flush to fromFloor.zFarUnit at fromFloor.baseYUnit
        val baseYUnit: Float
    ) {
        val zFarUnit: Float get() = zNearUnit - STAIR_LEN_UNIT // Connects flush to toFloor.zNearUnit at toFloor.baseYUnit
        val xMinM: Float get() = x0Unit * SCALE
        val xMaxM: Float get() = (x0Unit + STAIR_WIDTH_UNIT) * SCALE
        val zNearM: Float get() = zNearUnit * SCALE
        val zFarM: Float get() = zFarUnit * SCALE
        val baseYM: Float get() = baseYUnit * SCALE
        val topYM: Float get() = (baseYUnit + FLOOR_H_UNIT) * SCALE
        val centerXM: Float get() = (xMinM + xMaxM) * 0.5f
    }

    val floors: List<DungeonFloorSpec> = buildList {
        val subtitles = listOf(
            "المدخل والزنازين",
            "رواق الأطياف",
            "عنابر السجون",
            "قاعة الأعمدة",
            "مخزن الكنوز",
            "دهليز الحراس",
            "عرش الظلال (قاعة الزعيم)"
        )
        val levels = listOf(4, 6, 8, 10, 12, 14, 16)
        // Alternating staircase X starts (exact 2-unit wall bay alignment):
        // 1->2 right (2..4), 2->3 left (-4..-2), 3->4 right (2..4),
        // 4->5 left (-4..-2), 5->6 right (2..4), 6->7 center-left (-2..0)
        val stairX0s = listOf(2f, -4f, 2f, -4f, 2f, -2f)

        var zNear = 0f
        for (i in 0 until 7) {
            val floorNum = i + 1
            val depth = if (floorNum == 7) 12f else 8f
            val xHalf = if (floorNum == 7) 8f else 6f
            val zFar = zNear - depth
            add(
                DungeonFloorSpec(
                    number = floorNum,
                    subtitleAr = subtitles[i],
                    recommendedLevel = levels[i],
                    baseYUnit = i * FLOOR_H_UNIT,
                    xMinUnit = -xHalf,
                    xMaxUnit = xHalf,
                    zNearUnit = zNear,
                    zFarUnit = zFar,
                    downStairX0Unit = if (i == 0) null else stairX0s[i - 1],
                    upStairX0Unit = if (i == 6) null else stairX0s[i]
                )
            )
            zNear = zFar - STAIR_LEN_UNIT
        }
    }

    val stairs: List<DungeonStairSpec> = (0 until 6).map { i ->
        val f = floors[i]
        DungeonStairSpec(
            fromFloor = f.number,
            toFloor = f.number + 1,
            x0Unit = f.upStairX0Unit!!,
            zNearUnit = f.zFarUnit,
            baseYUnit = f.baseYUnit
        )
    }

    fun floorSpec(floor: Int): DungeonFloorSpec = floors[(floor - 1).coerceIn(0, floors.lastIndex)]

    /** Returns the floor number (1..7) corresponding to a world Z position in metres. */
    fun floorAtZ(zM: Float): Int {
        for (f in floors) {
            if (zM <= f.zNearM + 0.5f && zM >= f.zFarM - 0.5f) return f.number
        }
        for (s in stairs) {
            if (zM <= s.zNearM + 0.5f && zM >= s.zFarM - 0.5f) {
                val mid = (s.zNearM + s.zFarM) * 0.5f
                return if (zM >= mid) s.fromFloor else s.toFloor
            }
        }
        return if (zM > 0f) 1 else 7
    }

    /** Exact physical elevation (metres) across all 7 stone halls and all 6 connecting staircases. */
    fun sampleHeight(xM: Float, zM: Float): Float {
        for (f in floors) {
            if (zM <= f.zNearM + 0.25f && zM >= f.zFarM - 0.25f &&
                xM >= f.xMinM - 0.6f && xM <= f.xMaxM + 0.6f
            ) {
                return f.baseYM
            }
        }
        for (s in stairs) {
            if (zM <= s.zNearM + 0.25f && zM >= s.zFarM - 0.25f &&
                xM >= s.xMinM - 0.6f && xM <= s.xMaxM + 0.6f
            ) {
                val t = ((s.zNearM - zM) / (s.zNearM - s.zFarM)).coerceIn(0f, 1f)
                return s.baseYM + t * FLOOR_H_M
            }
        }
        return if (zM > 0f) 0f else floors.last().baseYM
    }

    private fun pushOutCircle(posXZ: FloatArray, radius: Float, cx: Float, cz: Float, obstacleR: Float) {
        val dx = posXZ[0] - cx
        val dz = posXZ[1] - cz
        val minDist = radius + obstacleR
        val d2 = dx * dx + dz * dz
        if (d2 < minDist * minDist && d2 > 0.0001f) {
            val d = sqrt(d2)
            posXZ[0] = cx + dx / d * minDist
            posXZ[1] = cz + dz / d * minDist
        }
    }

    private fun resolveFloorInteriorProps(f: DungeonFloorSpec, posXZ: FloatArray, radius: Float) {
        val midZ = f.zNearUnit - 4f
        val zFar = f.zFarUnit
        when (f.number) {
            1 -> {
                // Symmetrical twin pillars framing the central hall
                pushOutCircle(posXZ, radius, -3f * SCALE, (f.zNearUnit - 4f) * SCALE, 0.58f)
                pushOutCircle(posXZ, radius, 3f * SCALE, (f.zNearUnit - 4f) * SCALE, 0.58f)
                // Corner chests along North corners (away from the up stair at x0=2)
                pushOutCircle(posXZ, radius, -5.0f * SCALE, (zFar + 0.9f) * SCALE, 0.66f)
            }
            2 -> {
                // Hall of Shades: central colonnade pair
                pushOutCircle(posXZ, radius, -2.5f * SCALE, midZ * SCALE, 0.58f)
                pushOutCircle(posXZ, radius, 2.5f * SCALE, midZ * SCALE, 0.58f)
                pushOutCircle(posXZ, radius, 5.0f * SCALE, (zFar + 0.9f) * SCALE, 0.66f)
            }
            3 -> {
                // Prison Wing: 4 wide-spaced guard pillars
                for (px in floatArrayOf(-3.2f, 3.2f)) {
                    pushOutCircle(posXZ, radius, px * SCALE, (f.zNearUnit - 2.6f) * SCALE, 0.58f)
                    pushOutCircle(posXZ, radius, px * SCALE, (f.zNearUnit - 5.6f) * SCALE, 0.58f)
                }
                pushOutCircle(posXZ, radius, -5.0f * SCALE, (zFar + 0.9f) * SCALE, 0.66f)
            }
            4 -> {
                // Checkpoint Hall (with Merchant NPC on West side)
                pushOutCircle(posXZ, radius, -3f * SCALE, midZ * SCALE, 0.58f)
                pushOutCircle(posXZ, radius, 3f * SCALE, midZ * SCALE, 0.58f)
            }
            5 -> {
                // Vault of Treasures: twin side chests & central pillars
                pushOutCircle(posXZ, radius, -2.5f * SCALE, midZ * SCALE, 0.58f)
                pushOutCircle(posXZ, radius, 2.5f * SCALE, midZ * SCALE, 0.58f)
                for (cz in floatArrayOf(f.zNearUnit - 2.5f, f.zNearUnit - 5.5f)) {
                    pushOutCircle(posXZ, radius, -5.0f * SCALE, cz * SCALE, 0.66f)
                    pushOutCircle(posXZ, radius, 5.0f * SCALE, cz * SCALE, 0.66f)
                }
            }
            6 -> {
                // Sanctum Gauntlet: narrow central colonnade leading to the Boss Sanctum
                for (pz in floatArrayOf(f.zNearUnit - 2.6f, f.zNearUnit - 5.4f)) {
                    pushOutCircle(posXZ, radius, -2.6f * SCALE, pz * SCALE, 0.58f)
                    pushOutCircle(posXZ, radius, 2.6f * SCALE, pz * SCALE, 0.58f)
                }
            }
            7 -> {
                // Grand Boss Sanctum: wide open central fighting arena, royal chests along outer walls
                for (cz in floatArrayOf(f.zNearUnit - 3.0f, f.zNearUnit - 6.0f, f.zNearUnit - 9.0f)) {
                    pushOutCircle(posXZ, radius, -6.9f * SCALE, cz * SCALE, 0.68f)
                    pushOutCircle(posXZ, radius, 6.9f * SCALE, cz * SCALE, 0.68f)
                }
            }
        }
    }

    /** Continuous collision resolver across all 7 stone halls and all 6 physical staircases. */
    fun resolveHeroCollision(posXZ: FloatArray, radius: Float) {
        val x = posXZ[0]
        val z = posXZ[1]

        // 1. Check if inside any connecting staircase Z band
        for (s in stairs) {
            if (z < s.zNearM && z > s.zFarM) {
                val sxMin = s.xMinM + 0.18f + radius * 0.45f
                val sxMax = s.xMaxM - 0.18f - radius * 0.45f
                if (posXZ[0] < sxMin) posXZ[0] = sxMin
                if (posXZ[0] > sxMax) posXZ[0] = sxMax
                return
            }
        }

        // 2. Otherwise clamp to the active floor hall, keeping arch openings open into stairs
        val f = floors.firstOrNull { z <= it.zNearM + 0.05f && z >= it.zFarM - 0.05f }
            ?: if (z > 0f) floors.first() else floors.last()

        val wallPad = 0.50f
        val minX = f.xMinM + wallPad + radius
        val maxX = f.xMaxM - wallPad - radius
        if (posXZ[0] < minX) posXZ[0] = minX
        if (posXZ[0] > maxX) posXZ[0] = maxX

        val inUpArch = f.upStairX0Unit?.let { x0 ->
            val aMin = x0 * SCALE + 0.18f + radius * 0.4f
            val aMax = (x0 + STAIR_WIDTH_UNIT) * SCALE - 0.18f - radius * 0.4f
            x in aMin..aMax
        } ?: false

        val inDownArch = f.downStairX0Unit?.let { x0 ->
            val aMin = x0 * SCALE + 0.18f + radius * 0.4f
            val aMax = (x0 + STAIR_WIDTH_UNIT) * SCALE - 0.18f - radius * 0.4f
            x in aMin..aMax
        } ?: false

        // South wall (zNear) — open only at downStair arch (Floors 2..7)
        if (!inDownArch && posXZ[1] > f.zNearM - wallPad - radius) {
            posXZ[1] = f.zNearM - wallPad - radius
        }
        // North wall (zFar) — open only at upStair arch (Floors 1..6)
        if (!inUpArch && posXZ[1] < f.zFarM + wallPad + radius) {
            posXZ[1] = f.zFarM + wallPad + radius
        }

        resolveFloorInteriorProps(f, posXZ, radius)
    }

    /** Keeps monsters cleanly inside their assigned floor hall and clear of pillars/chests. */
    fun resolveMonsterCollision(posXZ: FloatArray, radius: Float, floorNumber: Int) {
        val f = floorSpec(floorNumber)
        val pad = 0.72f + radius
        val minX = f.xMinM + pad
        val maxX = f.xMaxM - pad
        val maxZ = f.zNearM - pad
        val minZ = f.zFarM + pad
        if (posXZ[0] < minX) posXZ[0] = minX
        if (posXZ[0] > maxX) posXZ[0] = maxX
        if (posXZ[1] > maxZ) posXZ[1] = maxZ
        if (posXZ[1] < minZ) posXZ[1] = minZ
        resolveFloorInteriorProps(f, posXZ, radius)
    }
}
