package com.example.engine3d

import android.content.Context
import android.opengl.GLES20
import com.example.game.ZoneId
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex format: pos(3) + normal(3) + color(4) = 10 floats (40 bytes)
 */
class Mesh(data: FloatArray) {
    val vertexCount: Int = data.size / FLOATS_PER_VERTEX
    private val buffer: FloatBuffer

    init {
        val bb = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder())
        buffer = bb.asFloatBuffer().apply {
            put(data)
            position(0)
        }
    }

    fun draw(aPos: Int, aNormal: Int, aColor: Int) {
        val stride = FLOATS_PER_VERTEX * 4
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, buffer)

        if (aNormal >= 0) {
            buffer.position(3)
            GLES20.glEnableVertexAttribArray(aNormal)
            GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, buffer)
        }
        if (aColor >= 0) {
            buffer.position(6)
            GLES20.glEnableVertexAttribArray(aColor)
            GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, stride, buffer)
        }

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    companion object {
        const val FLOATS_PER_VERTEX = 10
    }
}

/**
 * Compact GPU-resident indexed mesh loaded from 'SVLG' binary (snow_village.bin).
 * Renders an entire 60K-triangle stylized vertex-colored scene in 1 single draw call!
 */
class SnowVillageMesh private constructor(
    private val vboId: Int,
    private val iboId: Int,
    private val indexCount: Int
) {
    fun draw(aPos: Int, aNormal: Int, aColor: Int) {
        val stride = Mesh.FLOATS_PER_VERTEX * 4
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, 0)
        if (aNormal >= 0) {
            GLES20.glEnableVertexAttribArray(aNormal)
            GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, 12)
        }
        if (aColor >= 0) {
            GLES20.glEnableVertexAttribArray(aColor)
            GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, stride, 24)
        }
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun release() {
        GLES20.glDeleteBuffers(2, intArrayOf(vboId, iboId), 0)
    }

    companion object {
        fun loadFromAssets(context: Context, assetPath: String): SnowVillageMesh? {
            return try {
                val bytes = context.assets.open(assetPath).use { it.readBytes() }
                if (bytes.size < 38) return null
                val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                if (buf.get() != 'S'.code.toByte() || buf.get() != 'V'.code.toByte() ||
                    buf.get() != 'L'.code.toByte() || buf.get() != 'G'.code.toByte()
                ) return null
                val ver = buf.short.toInt() and 0xFFFF
                if (ver != 1) return null
                val vc = buf.int
                val tc = buf.int
                val minX = buf.float; val minY = buf.float; val minZ = buf.float
                val sx = buf.float; val sy = buf.float; val sz = buf.float
                val inv65535 = 1f / 65535f
                val inv127 = 1f / 127f
                val inv255 = 1f / 255f

                val verts = FloatArray(vc * Mesh.FLOATS_PER_VERTEX)
                for (i in 0 until vc) {
                    val qx = buf.short.toInt() and 0xFFFF
                    val qy = buf.short.toInt() and 0xFFFF
                    val qz = buf.short.toInt() and 0xFFFF
                    val nx = buf.get().toFloat() * inv127
                    val ny = buf.get().toFloat() * inv127
                    val nz = buf.get().toFloat() * inv127
                    val r = (buf.get().toInt() and 0xFF) * inv255
                    val g = (buf.get().toInt() and 0xFF) * inv255
                    val b = (buf.get().toInt() and 0xFF) * inv255
                    val o = i * Mesh.FLOATS_PER_VERTEX
                    verts[o] = minX + qx * inv65535 * sx
                    verts[o + 1] = minY + qy * inv65535 * sy
                    verts[o + 2] = minZ + qz * inv65535 * sz
                    verts[o + 3] = nx
                    verts[o + 4] = ny
                    verts[o + 5] = nz
                    verts[o + 6] = r
                    verts[o + 7] = g
                    verts[o + 8] = b
                    verts[o + 9] = 1f
                }

                val idxCount = tc * 3
                val idxBytes = ByteBuffer.allocateDirect(idxCount * 2).order(ByteOrder.nativeOrder())
                val idxShort = idxBytes.asShortBuffer()
                for (i in 0 until idxCount) {
                    idxShort.put(buf.short)
                }
                idxShort.position(0)

                val vboBuf = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
                vboBuf.put(verts).position(0)

                val ids = IntArray(2)
                GLES20.glGenBuffers(2, ids, 0)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, ids[0])
                GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, verts.size * 4, vboBuf, GLES20.GL_STATIC_DRAW)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ids[1])
                GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, idxCount * 2, idxShort, GLES20.GL_STATIC_DRAW)
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)

                SnowVillageMesh(ids[0], ids[1], idxCount)
            } catch (_: Exception) {
                null
            }
        }
    }
}

class MeshBuilder {
    private val data = ArrayList<Float>(1024)

    fun vertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        data.add(x); data.add(y); data.add(z)
        data.add(nx); data.add(ny); data.add(nz)
        data.add(r); data.add(g); data.add(b); data.add(a)
    }

    fun triangleFlat(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        vertex(x1, y1, z1, nx, ny, nz, r, g, b, a)
        vertex(x2, y2, z2, nx, ny, nz, r, g, b, a)
        vertex(x3, y3, z3, nx, ny, nz, r, g, b, a)
    }

    fun quadFlat(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        triangleFlat(x1, y1, z1, x2, y2, z2, x3, y3, z3, r, g, b, a)
        triangleFlat(x1, y1, z1, x3, y3, z3, x4, y4, z4, r, g, b, a)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        // Front (+Z)
        quadFlat(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a)
        // Back (-Z)
        quadFlat(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a)
        // Right (+X)
        quadFlat(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a)
        // Left (-X)
        quadFlat(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a)
        // Top (+Y)
        quadFlat(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b, a)
        // Bottom (-Y)
        quadFlat(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a)
    }

    fun addCylinder(
        cx: Float, yBottom: Float, cz: Float,
        rBottom: Float, rTop: Float, height: Float,
        segments: Int,
        r: Float, g: Float, b: Float, a: Float = 1f,
        capTop: Boolean = true, capBottom: Boolean = true
    ) {
        val yTop = yBottom + height
        for (i in 0 until segments) {
            val a0 = (i.toDouble() / segments) * 2.0 * PI
            val a1 = ((i + 1).toDouble() / segments) * 2.0 * PI
            val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()

            val bx0 = cx + c0 * rBottom; val bz0 = cz + s0 * rBottom
            val bx1 = cx + c1 * rBottom; val bz1 = cz + s1 * rBottom
            val tx0 = cx + c0 * rTop; val tz0 = cz + s0 * rTop
            val tx1 = cx + c1 * rTop; val tz1 = cz + s1 * rTop

            val slope = (rBottom - rTop) / height.coerceAtLeast(0.001f)
            val nLen = sqrt(1f + slope * slope)
            val n0x = c0 / nLen; val n0z = s0 / nLen; val ny = slope / nLen
            val n1x = c1 / nLen; val n1z = s1 / nLen

            vertex(bx0, yBottom, bz0, n0x, ny, n0z, r, g, b, a)
            vertex(bx1, yBottom, bz1, n1x, ny, n1z, r, g, b, a)
            vertex(tx1, yTop, tz1, n1x, ny, n1z, r, g, b, a)

            vertex(bx0, yBottom, bz0, n0x, ny, n0z, r, g, b, a)
            vertex(tx1, yTop, tz1, n1x, ny, n1z, r, g, b, a)
            vertex(tx0, yTop, tz0, n0x, ny, n0z, r, g, b, a)

            if (capTop && rTop > 0.001f) {
                vertex(cx, yTop, cz, 0f, 1f, 0f, r, g, b, a)
                vertex(tx1, yTop, tz1, 0f, 1f, 0f, r, g, b, a)
                vertex(tx0, yTop, tz0, 0f, 1f, 0f, r, g, b, a)
            }
            if (capBottom && rBottom > 0.001f) {
                vertex(cx, yBottom, cz, 0f, -1f, 0f, r, g, b, a)
                vertex(bx0, yBottom, bz0, 0f, -1f, 0f, r, g, b, a)
                vertex(bx1, yBottom, bz1, 0f, -1f, 0f, r, g, b, a)
            }
        }
    }

    fun addCone(
        cx: Float, yBottom: Float, cz: Float,
        radius: Float, height: Float,
        segments: Int,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) = addCylinder(cx, yBottom, cz, radius, 0.001f, height, segments, r, g, b, a, capTop = false, capBottom = true)

    fun addSphere(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        latSteps: Int, lonSteps: Int,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        for (i in 0 until latSteps) {
            val theta0 = PI * i / latSteps
            val theta1 = PI * (i + 1) / latSteps
            val st0 = sin(theta0).toFloat(); val ct0 = cos(theta0).toFloat()
            val st1 = sin(theta1).toFloat(); val ct1 = cos(theta1).toFloat()
            for (j in 0 until lonSteps) {
                val phi0 = 2.0 * PI * j / lonSteps
                val phi1 = 2.0 * PI * (j + 1) / lonSteps
                val cp0 = cos(phi0).toFloat(); val sp0 = sin(phi0).toFloat()
                val cp1 = cos(phi1).toFloat(); val sp1 = sin(phi1).toFloat()

                val nx00 = st0 * cp0; val ny00 = ct0; val nz00 = st0 * sp0
                val nx01 = st0 * cp1; val ny01 = ct0; val nz01 = st0 * sp1
                val nx10 = st1 * cp0; val ny10 = ct1; val nz10 = st1 * sp0
                val nx11 = st1 * cp1; val ny11 = ct1; val nz11 = st1 * sp1

                vertex(cx + nx00 * rx, cy + ny00 * ry, cz + nz00 * rz, nx00, ny00, nz00, r, g, b, a)
                vertex(cx + nx10 * rx, cy + ny10 * ry, cz + nz10 * rz, nx10, ny10, nz10, r, g, b, a)
                vertex(cx + nx11 * rx, cy + ny11 * ry, cz + nz11 * rz, nx11, ny11, nz11, r, g, b, a)

                vertex(cx + nx00 * rx, cy + ny00 * ry, cz + nz00 * rz, nx00, ny00, nz00, r, g, b, a)
                vertex(cx + nx11 * rx, cy + ny11 * ry, cz + nz11 * rz, nx11, ny11, nz11, r, g, b, a)
                vertex(cx + nx01 * rx, cy + ny01 * ry, cz + nz01 * rz, nx01, ny01, nz01, r, g, b, a)
            }
        }
    }

    fun addDisc(
        cx: Float, cy: Float, cz: Float,
        radius: Float, segments: Int,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        for (i in 0 until segments) {
            val a0 = 2.0 * PI * i / segments
            val a1 = 2.0 * PI * (i + 1) / segments
            vertex(cx, cy, cz, 0f, 1f, 0f, r, g, b, a)
            vertex(cx + cos(a1).toFloat() * radius, cy, cz + sin(a1).toFloat() * radius, 0f, 1f, 0f, r, g, b, a)
            vertex(cx + cos(a0).toFloat() * radius, cy, cz + sin(a0).toFloat() * radius, 0f, 1f, 0f, r, g, b, a)
        }
    }

    fun addRing(
        cx: Float, cy: Float, cz: Float,
        innerR: Float, outerR: Float,
        segments: Int,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        for (i in 0 until segments) {
            val a0 = 2.0 * PI * i / segments
            val a1 = 2.0 * PI * (i + 1) / segments
            val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
            vertex(cx + c0 * innerR, cy, cz + s0 * innerR, 0f, 1f, 0f, r, g, b, a)
            vertex(cx + c0 * outerR, cy, cz + s0 * outerR, 0f, 1f, 0f, r, g, b, a)
            vertex(cx + c1 * outerR, cy, cz + s1 * outerR, 0f, 1f, 0f, r, g, b, a)

            vertex(cx + c0 * innerR, cy, cz + s0 * innerR, 0f, 1f, 0f, r, g, b, a)
            vertex(cx + c1 * outerR, cy, cz + s1 * outerR, 0f, 1f, 0f, r, g, b, a)
            vertex(cx + c1 * innerR, cy, cz + s1 * innerR, 0f, 1f, 0f, r, g, b, a)
        }
    }

    fun addRoofGable(
        cx: Float, yBase: Float, cz: Float,
        width: Float, height: Float, depth: Float,
        r: Float, g: Float, b: Float
    ) {
        val hw = width * 0.5f; val hd = depth * 0.5f
        val yTop = yBase + height
        // Left slope
        quadFlat(
            cx - hw, yBase, cz + hd,
            cx, yTop, cz + hd,
            cx, yTop, cz - hd,
            cx - hw, yBase, cz - hd,
            r, g, b
        )
        // Right slope
        quadFlat(
            cx, yTop, cz + hd,
            cx + hw, yBase, cz + hd,
            cx + hw, yBase, cz - hd,
            cx, yTop, cz - hd,
            r, g, b
        )
        // Front gable
        triangleFlat(cx - hw, yBase, cz + hd, cx + hw, yBase, cz + hd, cx, yTop, cz + hd, r * 0.8f, g * 0.8f, b * 0.8f)
        // Back gable
        triangleFlat(cx + hw, yBase, cz - hd, cx - hw, yBase, cz - hd, cx, yTop, cz - hd, r * 0.8f, g * 0.8f, b * 0.8f)
    }

    fun build(): Mesh {
        val arr = FloatArray(data.size)
        for (i in data.indices) arr[i] = data[i]
        return Mesh(arr)
    }
}

object TerrainMath {
    private class HeightGrid(val n: Int, val min: Float, val max: Float, val data: FloatArray) {
        fun sample(x: Float, z: Float): Float {
            val span = (max - min).coerceAtLeast(1f)
            val u = ((x - min) / span).coerceIn(0f, 1f) * (n - 1)
            val v = ((z - min) / span).coerceIn(0f, 1f) * (n - 1)
            val ix = u.toInt().coerceIn(0, n - 2)
            val iz = v.toInt().coerceIn(0, n - 2)
            val fx = u - ix
            val fz = v - iz
            val h00 = data[iz * n + ix]
            val h10 = data[iz * n + ix + 1]
            val h01 = data[(iz + 1) * n + ix]
            val h11 = data[(iz + 1) * n + ix + 1]
            val h0 = h00 + (h10 - h00) * fx
            val h1 = h01 + (h11 - h01) * fx
            return h0 + (h1 - h0) * fz
        }
    }

    private class WallGrid(val n: Int, val min: Float, val max: Float, val blocked: ByteArray) {
        private val step = (max - min) / n

        fun resolve(pos: FloatArray, radius: Float) {
            var x = pos[0]
            var z = pos[1]
            val r2 = radius * radius
            for (iter in 0 until 2) {
                val ixMin = ((x - radius - min) / step).toInt().coerceIn(0, n - 1)
                val ixMax = ((x + radius - min) / step).toInt().coerceIn(0, n - 1)
                val izMin = ((z - radius - min) / step).toInt().coerceIn(0, n - 1)
                val izMax = ((z + radius - min) / step).toInt().coerceIn(0, n - 1)
                for (iz in izMin..izMax) {
                    val cellZ0 = min + iz * step
                    val cellZ1 = cellZ0 + step
                    val rowOff = iz * n
                    for (ix in ixMin..ixMax) {
                        if (blocked[rowOff + ix].toInt() == 0) continue
                        val cellX0 = min + ix * step
                        val cellX1 = cellX0 + step
                        val clampedX = x.coerceIn(cellX0, cellX1)
                        val clampedZ = z.coerceIn(cellZ0, cellZ1)
                        val dx = x - clampedX
                        val dz = z - clampedZ
                        val d2 = dx * dx + dz * dz
                        if (d2 > 1e-8f && d2 < r2) {
                            val d = sqrt(d2)
                            val push = radius - d
                            x += (dx / d) * push
                            z += (dz / d) * push
                        } else if (d2 <= 1e-8f) {
                            // Center inside blocked cell: push out along nearest face
                            val dLeft = x - cellX0
                            val dRight = cellX1 - x
                            val dBack = z - cellZ0
                            val dFront = cellZ1 - z
                            val minD = minOf(dLeft, dRight, dBack, dFront)
                            when (minD) {
                                dLeft -> x = cellX0 - radius
                                dRight -> x = cellX1 + radius
                                dBack -> z = cellZ0 - radius
                                else -> z = cellZ1 + radius
                            }
                        }
                    }
                }
            }
            pos[0] = x
            pos[1] = z
        }
    }

    @Volatile private var winterGrid: HeightGrid? = null
    @Volatile private var volcanoGrid: HeightGrid? = null
    @Volatile private var snowWalls: WallGrid? = null
    @Volatile private var winterWalls: WallGrid? = null
    @Volatile private var volcanoWalls: WallGrid? = null

    private fun loadHeightGrid(context: Context, assetPath: String): HeightGrid? {
        return try {
            val bytes = context.assets.open(assetPath).use { it.readBytes() }
            if (bytes.size < 10) return null
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val n = buf.short.toInt() and 0xFFFF
            val mn = buf.float
            val mx = buf.float
            if (n < 2 || bytes.size < 10 + n * n * 4) return null
            val arr = FloatArray(n * n)
            for (i in arr.indices) arr[i] = buf.float
            HeightGrid(n, mn, mx, arr)
        } catch (_: Exception) {
            null
        }
    }

    private fun loadWallGrid(context: Context, assetPath: String): WallGrid? {
        return try {
            val bytes = context.assets.open(assetPath).use { it.readBytes() }
            if (bytes.size < 10) return null
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val n = buf.short.toInt() and 0xFFFF
            val mn = buf.float
            val mx = buf.float
            val expected = 10 + n * n
            if (n < 2 || bytes.size < expected) return null
            val arr = ByteArray(n * n)
            buf.get(arr)
            WallGrid(n, mn, mx, arr)
        } catch (_: Exception) {
            null
        }
    }

    fun loadWinterHeightMap(context: Context, assetPath: String = "models/winter_village_heights.bin") {
        if (winterGrid == null) winterGrid = loadHeightGrid(context, assetPath)
    }

    fun releaseWinterHeightMap() {
        winterGrid = null
    }

    fun loadVolcanoHeightMap(context: Context, assetPath: String = "models/volcano_island_heights.bin") {
        if (volcanoGrid == null) volcanoGrid = loadHeightGrid(context, assetPath)
    }

    fun releaseVolcanoHeightMap() {
        volcanoGrid = null
    }

    fun loadSnowWalls(context: Context, assetPath: String = "models/snow_village_walls.bin") {
        if (snowWalls == null) snowWalls = loadWallGrid(context, assetPath)
    }

    fun releaseSnowWalls() {
        snowWalls = null
    }

    fun loadWinterWalls(context: Context, assetPath: String = "models/winter_village_walls.bin") {
        if (winterWalls == null) winterWalls = loadWallGrid(context, assetPath)
    }

    fun releaseWinterWalls() {
        winterWalls = null
    }

    fun loadVolcanoWalls(context: Context, assetPath: String = "models/volcano_island_walls.bin") {
        if (volcanoWalls == null) volcanoWalls = loadWallGrid(context, assetPath)
    }

    fun releaseVolcanoWalls() {
        volcanoWalls = null
    }

    fun resolveWallGridCollision(zone: ZoneId, posXZ: FloatArray, radius: Float) {
        when (zone) {
            ZoneId.SNOW_VILLAGE -> snowWalls?.resolve(posXZ, radius)
            ZoneId.WINTER_VILLAGE -> winterWalls?.resolve(posXZ, radius)
            ZoneId.VOLCANO_ISLAND -> volcanoWalls?.resolve(posXZ, radius)
            ZoneId.EMERALD_CASTLE -> resolveCastleCollision(posXZ, radius)
            ZoneId.ROMINA_DUNGEON -> RominaDungeonLayout.resolveHeroCollision(posXZ, radius)
            ZoneId.ICE_CAVE -> resolveIceCaveCollision(posXZ, radius)
            ZoneId.EMERALD_CAVE -> resolveEmeraldCaveCollision(posXZ, radius)
            ZoneId.FARM -> {
                val maxR = 21.5f - radius
                val r = sqrt(posXZ[0] * posXZ[0] + posXZ[1] * posXZ[1])
                if (r > maxR && r > 0.001f) {
                    posXZ[0] = posXZ[0] / r * maxR
                    posXZ[1] = posXZ[1] / r * maxR
                }
                pushOutCircle(posXZ, radius, -8.5f, -7.5f, 1.8f) // well cover
                pushOutCircle(posXZ, radius, 9.5f, -6.5f, 2.0f)  // chicken coop
            }
            else -> Unit
        }
    }

    private fun resolveIceCaveCollision(posXZ: FloatArray, radius: Float) {
        // Keep hero inside the enclosed icy cliff perimeter
        val maxR = 23.2f - radius
        val r = sqrt(posXZ[0] * posXZ[0] + posXZ[1] * posXZ[1])
        if (r > maxR && r > 0.001f) {
            posXZ[0] = posXZ[0] / r * maxR
            posXZ[1] = posXZ[1] / r * maxR
        }
        // Solid obstacles: explorer tent & big perimeter crystal pillars
        pushOutCircle(posXZ, radius, -8.8f, 16.6f, 2.0f)
        pushOutCircle(posXZ, radius, -11.5f, -11.5f, 1.8f)
        pushOutCircle(posXZ, radius, 11.5f, -11.5f, 1.8f)
        pushOutCircle(posXZ, radius, -12.5f, 4.0f, 1.6f)
        pushOutCircle(posXZ, radius, 12.5f, 4.0f, 1.6f)
    }

    private fun resolveEmeraldCaveCollision(posXZ: FloatArray, radius: Float) {
        val maxR = 23.2f - radius
        val r = sqrt(posXZ[0] * posXZ[0] + posXZ[1] * posXZ[1])
        if (r > maxR && r > 0.001f) {
            posXZ[0] = posXZ[0] / r * maxR
            posXZ[1] = posXZ[1] / r * maxR
        }
        // Mine support stone pillars & minecart
        pushOutCircle(posXZ, radius, -10.5f, -10.5f, 1.6f)
        pushOutCircle(posXZ, radius, 10.5f, -10.5f, 1.6f)
        pushOutCircle(posXZ, radius, -11.5f, 5.5f, 1.5f)
        pushOutCircle(posXZ, radius, 11.5f, 5.5f, 1.5f)
        pushOutCircle(posXZ, radius, 0f, -1.0f, 1.5f)
    }

    private fun pushOutAabb(posXZ: FloatArray, radius: Float, minX: Float, maxX: Float, minZ: Float, maxZ: Float) {
        val cx = posXZ[0].coerceIn(minX, maxX)
        val cz = posXZ[1].coerceIn(minZ, maxZ)
        val dx = posXZ[0] - cx
        val dz = posXZ[1] - cz
        val d2 = dx * dx + dz * dz
        if (d2 >= radius * radius) return
        if (d2 > 0.0001f) {
            val d = sqrt(d2)
            posXZ[0] = cx + dx / d * radius
            posXZ[1] = cz + dz / d * radius
        } else {
            val toL = kotlin.math.abs(posXZ[0] - minX)
            val toR = kotlin.math.abs(maxX - posXZ[0])
            val toT = kotlin.math.abs(posXZ[1] - minZ)
            val toB = kotlin.math.abs(maxZ - posXZ[1])
            val m = minOf(toL, toR, toT, toB)
            when (m) {
                toL -> posXZ[0] = minX - radius
                toR -> posXZ[0] = maxX + radius
                toT -> posXZ[1] = minZ - radius
                else -> posXZ[1] = maxZ + radius
            }
        }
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

    private fun resolveCastleCollision(posXZ: FloatArray, radius: Float) {
        // Scaled 1.45x from Avramania Castle & Siege metre units (outer face +-14.50, inner face +-12.18)
        // South curtain wall with wide open gate archway (gap x in [-1.72, +1.72])
        pushOutAabb(posXZ, radius, -15.0f, -1.72f, 12.15f, 14.65f)
        pushOutAabb(posXZ, radius, 1.72f, 15.0f, 12.15f, 14.65f)
        // North, West, East curtain walls
        pushOutAabb(posXZ, radius, -15.0f, 15.0f, -14.65f, -12.15f)
        pushOutAabb(posXZ, radius, -14.65f, -12.15f, -15.0f, 15.0f)
        pushOutAabb(posXZ, radius, 12.15f, 14.65f, -15.0f, 15.0f)
        // 4 round corner towers + central North keep tower
        pushOutCircle(posXZ, radius, -14.50f, -14.50f, 2.90f)
        pushOutCircle(posXZ, radius, 14.50f, -14.50f, 2.90f)
        pushOutCircle(posXZ, radius, -14.50f, 14.50f, 2.90f)
        pushOutCircle(posXZ, radius, 14.50f, 14.50f, 2.90f)
        pushOutCircle(posXZ, radius, 0f, -15.22f, 2.90f)
    }

    fun getHeight(zone: ZoneId, x: Float, z: Float): Float {
        val dist = sqrt(x * x + z * z)
        return when (zone) {
            ZoneId.ROMINA -> {
                // Keep village plaza flat around origin and around the Ice Cave pit portal (-22, 16)
                val flatBlend = ((dist - 11f) / 10f).coerceIn(0f, 1f)
                val holeDist = sqrt((x + 22f) * (x + 22f) + (z - 16f) * (z - 16f))
                val holeFlat = ((holeDist - 4.2f) / 4.2f).coerceIn(0f, 1f)
                val hills = sin(x * 0.09f) * cos(z * 0.08f) * 1.4f +
                    sin((x + z) * 0.045f) * 1.2f
                val rim = ((dist - 44f) / 14f).coerceAtLeast(0f).let { it * it * 5.2f }
                hills * flatBlend * holeFlat + rim
            }
            ZoneId.EMERALD_FOREST -> {
                val spawnFlat = ((sqrt((x * x) + (z - 22f) * (z - 22f)) - 8f) / 8f).coerceIn(0f, 1f)
                val wave = sin(x * 0.11f) * 1.2f + cos(z * 0.1f) * 1.3f + sin((x - z) * 0.06f) * 0.8f
                val rim = ((dist - 45f) / 14f).coerceAtLeast(0f).let { it * it * 6.0f }
                wave * spawnFlat + rim
            }
            ZoneId.EMBER_CANYON -> {
                val arenaFlat = ((dist - 13f) / 10f).coerceIn(0f, 1f)
                val rough = sin(x * 0.14f) * cos(z * 0.12f) * 1.8f + cos(x * 0.05f + z * 0.07f) * 1.1f
                val rim = ((dist - 45f) / 14f).coerceAtLeast(0f).let { it * it * 7.2f }
                rough * arenaFlat + rim
            }
            ZoneId.SNOW_VILLAGE -> {
                0f
            }
            ZoneId.WINTER_VILLAGE -> {
                winterGrid?.sample(x, z) ?: 0f
            }
            ZoneId.VOLCANO_ISLAND -> {
                volcanoGrid?.sample(x, z) ?: 0f
            }
            ZoneId.EMERALD_CASTLE -> {
                // Dead-flat fortress plateau + approach road so modular castle walls & towers sit flush
                val inCastleOrRoad = (kotlin.math.abs(x) < 19.5f && z in -19.5f..19.5f) ||
                    (kotlin.math.abs(x) < 8.5f && z in 15f..33f)
                if (inCastleOrRoad) 0f
                else {
                    val flatDist = maxOf(kotlin.math.abs(x) - 19.5f, kotlin.math.abs(z) - 19.5f).coerceAtLeast(0f)
                    val blend = (flatDist / 9f).coerceIn(0f, 1f)
                    val hills = sin(x * 0.09f) * 1.1f + cos(z * 0.09f) * 1.2f
                    val rim = ((dist - 36f) / 13f).coerceAtLeast(0f).let { it * it * 5.8f }
                    hills * blend + rim
                }
            }
            ZoneId.ROMINA_DUNGEON -> RominaDungeonLayout.sampleHeight(x, z)
            ZoneId.ICE_CAVE -> {
                // Flat walkable glacial cavern floor rising smoothly into rocky walls beyond r = 24
                val rim = ((dist - 24.5f) / 10f).coerceAtLeast(0f).let { it * it * 4.5f }
                val undul = sin(x * 0.14f) * cos(z * 0.14f) * 0.08f
                undul * ((dist - 8f) / 12f).coerceIn(0f, 1f) + rim
            }
            ZoneId.EMERALD_CAVE -> {
                // Flat subterranean emerald mine floor rising into stone cavern walls past r = 24.5
                val rim = ((dist - 24.5f) / 9.5f).coerceAtLeast(0f).let { it * it * 4.8f }
                val undul = sin(x * 0.18f) * cos(z * 0.16f) * 0.07f
                undul * ((dist - 6f) / 12f).coerceIn(0f, 1f) + rim
            }
            ZoneId.FARM -> {
                // Perfectly flat sunny meadow for the 4x4 farm plots with soft rolling hills beyond the fence
                val hillBlend = ((dist - 19f) / 14f).coerceIn(0f, 1f)
                val hills = (sin(x * 0.08f) + cos(z * 0.09f)) * 1.15f
                val rim = ((dist - 28f) / 12f).coerceAtLeast(0f).let { it * it * 3.8f }
                hills * hillBlend + rim
            }
        }
    }

    fun getTerrainColor(zone: ZoneId, x: Float, z: Float, y: Float): FloatArray {
        val dist = sqrt(x * x + z * z)
        return when (zone) {
            ZoneId.ROMINA -> {
                // Detailed cobblestone plaza with golden border ring at center
                if (dist < 10.6f) {
                    val isBorder = dist in 9.6f..10.6f || dist in 4.0f..4.6f
                    val ringPattern = ((kotlin.math.atan2(z.toDouble(), x.toDouble()) * 8.0).toInt() + (dist * 1.4f).toInt()) % 2 == 0
                    if (isBorder) {
                        floatArrayOf(0.88f, 0.78f, 0.56f)
                    } else {
                        val stone = if (ringPattern) 0.84f else 0.74f
                        floatArrayOf(stone * 0.96f, stone * 0.92f, stone * 0.83f)
                    }
                } else if (kotlin.math.abs(x) < 2.9f && z in -32f..-9f) {
                    // Golden dirt road to North Portal
                    floatArrayOf(0.80f, 0.68f, 0.45f)
                } else if (kotlin.math.abs(z + x * 0.46f) < 3.2f && x in 9f..31f) {
                    // Dirt road to East Portal (Ember Canyon)
                    floatArrayOf(0.78f, 0.66f, 0.44f)
                } else if (kotlin.math.abs(z - x * 0.46f) < 3.2f && x in -31f..-9f) {
                    // Frosty stone path to West Portal (Snow Village)
                    floatArrayOf(0.74f, 0.82f, 0.92f)
                } else if (kotlin.math.abs(x) < 2.9f && z in 9f..27f) {
                    // Ancient slate-stone path to South Portal (Romina Dungeon)
                    floatArrayOf(0.58f, 0.52f, 0.64f)
                } else if (sqrt((x + 22f) * (x + 22f) + (z - 16f) * (z - 16f)) < 5.6f) {
                    // Frosty stone rim framing the Ice Cave pit portal
                    val hd = sqrt((x + 22f) * (x + 22f) + (z - 16f) * (z - 16f))
                    if (hd < 2.5f) floatArrayOf(0.10f, 0.15f, 0.24f)
                    else {
                        val t = ((hd - 2.5f) / 3.1f).coerceIn(0f, 1f)
                        floatArrayOf(0.62f * (1f - t) + 0.34f * t, 0.78f * (1f - t) + 0.62f * t, 0.90f * (1f - t) + 0.42f * t)
                    }
                } else {
                    val patch = (sin(x * 0.22f) * cos(z * 0.25f) * 0.5f + 0.5f)
                    if (y > 3.2f) {
                        floatArrayOf(0.56f, 0.55f, 0.50f)
                    } else {
                        floatArrayOf(0.22f + patch * 0.16f, 0.70f + patch * 0.12f, 0.25f + patch * 0.08f)
                    }
                }
            }
            ZoneId.EMERALD_FOREST -> {
                val path = (kotlin.math.abs(x) < 3.0f && z in -30f..26f)
                if (path) {
                    floatArrayOf(0.45f, 0.52f, 0.42f)
                } else {
                    val m = sin(x * 0.2f + z * 0.2f) * 0.5f + 0.5f
                    if (y > 3.6f) {
                        floatArrayOf(0.24f, 0.38f, 0.40f)
                    } else {
                        floatArrayOf(0.09f + m * 0.10f, 0.48f + m * 0.18f, 0.32f + m * 0.13f)
                    }
                }
            }
            ZoneId.EMBER_CANYON -> {
                val lavaVein = kotlin.math.abs(sin(x * 0.14f) + cos(z * 0.15f)) < 0.18f && dist > 14f && dist < 44f
                if (lavaVein) {
                    floatArrayOf(1.0f, 0.40f, 0.10f)
                } else if (dist < 14f) {
                    floatArrayOf(0.45f, 0.28f, 0.24f)
                } else {
                    val c = sin(x * 0.18f) * cos(z * 0.16f) * 0.5f + 0.5f
                    floatArrayOf(0.32f + c * 0.18f, 0.19f + c * 0.09f, 0.16f + c * 0.06f)
                }
            }
            ZoneId.SNOW_VILLAGE, ZoneId.WINTER_VILLAGE -> {
                val s = sin(x * 0.12f) * cos(z * 0.12f) * 0.04f
                floatArrayOf(0.84f + s, 0.90f + s * 0.8f, 0.98f)
            }
            ZoneId.VOLCANO_ISLAND -> {
                floatArrayOf(0.42f, 0.28f, 0.22f)
            }
            ZoneId.EMERALD_CASTLE -> {
                val inCourtyard = kotlin.math.abs(x) < 13.0f && kotlin.math.abs(z) < 13.0f
                val onRoad = kotlin.math.abs(x) < 2.8f && z in 0f..32f
                when {
                    onRoad -> {
                        val tile = ((x * 0.9f).toInt() + (z * 0.9f).toInt()) % 2 == 0
                        val s = if (tile) 0.62f else 0.54f
                        floatArrayOf(s, s * 0.97f, s * 0.89f)
                    }
                    inCourtyard -> {
                        val tile = ((x * 0.7f).toInt() + (z * 0.7f).toInt()) % 2 == 0
                        val centerRing = dist in 6.2f..7.0f
                        if (centerRing) floatArrayOf(0.68f, 0.63f, 0.49f)
                        else {
                            val s = if (tile) 0.50f else 0.44f
                            floatArrayOf(s * 0.94f, s * 0.98f, s * 0.88f)
                        }
                    }
                    else -> {
                        val m = sin(x * 0.18f + z * 0.16f) * 0.5f + 0.5f
                        if (y > 3.2f) floatArrayOf(0.28f, 0.36f, 0.34f)
                        else floatArrayOf(0.11f + m * 0.09f, 0.45f + m * 0.15f, 0.26f + m * 0.10f)
                    }
                }
            }
            ZoneId.ROMINA_DUNGEON -> floatArrayOf(0.14f, 0.13f, 0.17f)
            ZoneId.ICE_CAVE -> {
                val pondDist = sqrt(x * x + (z + 2f) * (z + 2f))
                val snowPath = kotlin.math.abs(x) < 2.6f && z in 4f..24f
                val patch = sin(x * 0.24f) * cos(z * 0.22f) * 0.5f + 0.5f
                when {
                    pondDist < 6.4f -> floatArrayOf(0.32f, 0.66f, 0.88f)
                    snowPath -> floatArrayOf(0.76f, 0.86f, 0.96f)
                    y > 1.2f -> floatArrayOf(0.24f, 0.40f, 0.58f)
                    else -> floatArrayOf(0.50f + patch * 0.14f, 0.66f + patch * 0.14f, 0.84f + patch * 0.10f)
                }
            }
            ZoneId.EMERALD_CAVE -> {
                val trackLane = kotlin.math.abs(x) < 2.4f && z in -16f..24f
                val moss = sin(x * 0.28f + z * 0.22f) * 0.5f + 0.5f
                val sanctumDist = sqrt(x * x + (z + 13.5f) * (z + 13.5f))
                when {
                    trackLane -> floatArrayOf(0.32f, 0.29f, 0.24f)
                    sanctumDist < 5.6f -> floatArrayOf(0.14f, 0.36f, 0.29f)
                    y > 1.2f -> floatArrayOf(0.14f, 0.20f, 0.18f)
                    else -> floatArrayOf(0.17f + moss * 0.06f, 0.23f + moss * 0.09f, 0.20f + moss * 0.06f)
                }
            }
            ZoneId.FARM -> {
                val inBed = kotlin.math.abs(x) < 5.2f && kotlin.math.abs(z) < 5.2f
                val onPath = (kotlin.math.abs(x) < 1.6f && z in 4.8f..17f) ||
                    (kotlin.math.abs(z - 2.2f) < 1.2f && x in 4.8f..9.0f)
                val patch = sin(x * 0.28f) * cos(z * 0.24f) * 0.5f + 0.5f
                when {
                    inBed -> floatArrayOf(0.38f + patch * 0.05f, 0.27f + patch * 0.04f, 0.16f)
                    onPath -> floatArrayOf(0.68f + patch * 0.06f, 0.56f + patch * 0.04f, 0.36f)
                    else -> floatArrayOf(0.28f + patch * 0.08f, 0.62f + patch * 0.10f, 0.24f + patch * 0.04f)
                }
            }
        }
    }

    fun buildTerrainMesh(zone: ZoneId, halfSize: Float = 66f, grid: Int = 76): Mesh {
        val builder = MeshBuilder()
        val step = (halfSize * 2f) / grid
        val eps = 0.5f
        for (ix in 0 until grid) {
            for (iz in 0 until grid) {
                val x0 = -halfSize + ix * step
                val z0 = -halfSize + iz * step
                val x1 = x0 + step
                val z1 = z0 + step

                fun addVert(x: Float, z: Float) {
                    val y = getHeight(zone, x, z)
                    val hL = getHeight(zone, x - eps, z)
                    val hR = getHeight(zone, x + eps, z)
                    val hD = getHeight(zone, x, z - eps)
                    val hU = getHeight(zone, x, z + eps)
                    var nx = hL - hR
                    var ny = 2f * eps
                    var nz = hD - hU
                    val len = sqrt(nx * nx + ny * ny + nz * nz)
                    nx /= len; ny /= len; nz /= len
                    val col = getTerrainColor(zone, x, z, y)
                    builder.vertex(x, y, z, nx, ny, nz, col[0], col[1], col[2], 1f)
                }

                addVert(x0, z0); addVert(x0, z1); addVert(x1, z1)
                addVert(x0, z0); addVert(x1, z1); addVert(x1, z0)
            }
        }
        return builder.build()
    }
}
