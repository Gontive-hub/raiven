package com.example.engine3d

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLUtils
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Textured 3D mesh format: pos(3) + normal(3) + uv(2) = 8 floats (32 bytes).
 */
class TexturedMesh(data: FloatArray) {
    val vertexCount: Int = data.size / FLOATS_PER_VERTEX
    private val buffer: FloatBuffer

    init {
        val bb = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder())
        buffer = bb.asFloatBuffer().apply {
            put(data)
            position(0)
        }
    }

    fun draw(aPos: Int, aNormal: Int, aUv: Int) {
        val stride = FLOATS_PER_VERTEX * 4
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, buffer)

        if (aNormal >= 0) {
            buffer.position(3)
            GLES20.glEnableVertexAttribArray(aNormal)
            GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, buffer)
        }
        if (aUv >= 0) {
            buffer.position(6)
            GLES20.glEnableVertexAttribArray(aUv)
            GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, stride, buffer)
        }
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    companion object {
        const val FLOATS_PER_VERTEX = 8

        /**
         * Loads a texture from assets/ with safe mipmapping and downsampling cap to prevent OOM
         * on devices/emulators while preserving crisp stylized detail.
         */
        fun loadTextureFromAssets(
            context: Context,
            assetPath: String,
            repeat: Boolean = false,
            maxDim: Int = 512
        ): Int {
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            val texId = ids[0]
            if (texId == 0) return 0

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            try {
                context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            } catch (_: Exception) {
                GLES20.glDeleteTextures(1, ids, 0)
                return 0
            }
            var sampleSize = 1
            val longest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (longest / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inScaled = false
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = try {
                context.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            } catch (_: Exception) {
                null
            }
            if (rawBitmap == null) {
                GLES20.glDeleteTextures(1, ids, 0)
                return 0
            }

            val bitmap = if (maxOf(rawBitmap.width, rawBitmap.height) > maxDim) {
                val scale = maxDim.toFloat() / maxOf(rawBitmap.width, rawBitmap.height).toFloat()
                val nw = (rawBitmap.width * scale).toInt().coerceAtLeast(1)
                val nh = (rawBitmap.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(rawBitmap, nw, nh, true).also {
                    if (it !== rawBitmap) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            bitmap.recycle()
            return texId
        }

        private fun MutableList<Float>.addVert(
            x: Float, y: Float, z: Float,
            nx: Float, ny: Float, nz: Float,
            u: Float, v: Float
        ) {
            val nl = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
            add(x); add(y); add(z)
            add(nx / nl); add(ny / nl); add(nz / nl)
            add(u); add(v)
        }

        private fun MutableList<Float>.addQuad(
            ax: Float, ay: Float, az: Float, au: Float, av: Float,
            bx: Float, by: Float, bz: Float, bu: Float, bv: Float,
            cx: Float, cy: Float, cz: Float, cu: Float, cv: Float,
            dx: Float, dy: Float, dz: Float, du: Float, dv: Float,
            nx: Float, ny: Float, nz: Float
        ) {
            addVert(ax, ay, az, nx, ny, nz, au, av)
            addVert(bx, by, bz, nx, ny, nz, bu, bv)
            addVert(cx, cy, cz, nx, ny, nz, cu, cv)
            addVert(ax, ay, az, nx, ny, nz, au, av)
            addVert(cx, cy, cz, nx, ny, nz, cu, cv)
            addVert(dx, dy, dz, nx, ny, nz, du, dv)
        }

        private fun ArrayList<Float>.toTexturedMesh(): TexturedMesh {
            val arr = FloatArray(size)
            for (i in indices) arr[i] = this[i]
            return TexturedMesh(arr)
        }

        /**
         * Builds a tapered curved bark cylinder with seamless wrap UVs and optional forked branches.
         */
        fun buildTreeTrunkMesh(
            baseR: Float,
            topR: Float,
            height: Float,
            leanX: Float = 0f,
            leanZ: Float = 0f,
            curveAmount: Float = 0f,
            radialSegs: Int = 8,
            heightSegs: Int = 5,
            uRepeat: Float = 1.0f,
            vRepeat: Float = 2.0f,
            withBranches: Boolean = false
        ): TexturedMesh {
            val data = ArrayList<Float>(1024)

            fun appendTube(
                sx: Float, sy: Float, sz: Float,
                ex: Float, ey: Float, ez: Float,
                rStart: Float, rEnd: Float,
                segR: Int, segH: Int,
                uRep: Float, vRep: Float,
                bendX: Float
            ) {
                for (ih in 0 until segH) {
                    val t0 = ih.toFloat() / segH
                    val t1 = (ih + 1).toFloat() / segH
                    val cx0 = sx + (ex - sx) * t0 + sin(t0 * PI).toFloat() * bendX
                    val cy0 = sy + (ey - sy) * t0
                    val cz0 = sz + (ez - sz) * t0
                    val cx1 = sx + (ex - sx) * t1 + sin(t1 * PI).toFloat() * bendX
                    val cy1 = sy + (ey - sy) * t1
                    val cz1 = sz + (ez - sz) * t1
                    // Flared roots at base of main trunk
                    val flare0 = if (ih == 0 && sy <= 0.05f) 1.24f else 1f
                    val r0 = (rStart + (rEnd - rStart) * t0) * flare0
                    val r1 = rStart + (rEnd - rStart) * t1
                    val v0 = vRep * (1f - t0)
                    val v1 = vRep * (1f - t1)

                    for (ir in 0 until segR) {
                        val a0 = (ir.toFloat() / segR) * 2f * PI.toFloat()
                        val a1 = ((ir + 1).toFloat() / segR) * 2f * PI.toFloat()
                        val c0 = cos(a0); val s0 = sin(a0)
                        val c1 = cos(a1); val s1 = sin(a1)
                        val u0 = (ir.toFloat() / segR) * uRep
                        val u1 = ((ir + 1).toFloat() / segR) * uRep

                        data.addVert(cx0 + c0 * r0, cy0, cz0 + s0 * r0, c0, 0.12f, s0, u0, v0)
                        data.addVert(cx0 + c1 * r0, cy0, cz0 + s1 * r0, c1, 0.12f, s1, u1, v0)
                        data.addVert(cx1 + c1 * r1, cy1, cz1 + s1 * r1, c1, 0.12f, s1, u1, v1)

                        data.addVert(cx0 + c0 * r0, cy0, cz0 + s0 * r0, c0, 0.12f, s0, u0, v0)
                        data.addVert(cx1 + c1 * r1, cy1, cz1 + s1 * r1, c1, 0.12f, s1, u1, v1)
                        data.addVert(cx1 + c0 * r1, cy1, cz1 + s0 * r1, c0, 0.12f, s0, u0, v1)
                    }
                }
            }

            appendTube(0f, -0.18f, 0f, leanX, height, leanZ, baseR, topR, radialSegs, heightSegs, uRepeat, vRepeat, curveAmount)

            if (withBranches) {
                val by = height * 0.62f
                appendTube(leanX * 0.6f, by, leanZ * 0.6f, leanX * 0.6f + 1.05f, height * 0.92f, leanZ * 0.6f + 0.45f, topR * 0.85f, topR * 0.35f, 6, 2, 1f, 1.2f, 0f)
                appendTube(leanX * 0.6f, by + 0.25f, leanZ * 0.6f, leanX * 0.6f - 0.95f, height * 0.96f, leanZ * 0.6f - 0.35f, topR * 0.78f, topR * 0.32f, 6, 2, 1f, 1.2f, 0f)
            }

            return data.toTexturedMesh()
        }

        /**
         * Iconic leaning palm trunk matching PalmTree_Trunk.jpg and ending cleanly at (0.54, 4.25, 0)
         * where buildPalmCrownMesh() is attached.
         */
        fun buildCurvedPalmTrunkMesh(): TexturedMesh {
            return buildTreeTrunkMesh(
                baseR = 0.34f,
                topR = 0.17f,
                height = 4.30f,
                leanX = 0.54f,
                leanZ = 0f,
                curveAmount = 0.22f,
                radialSegs = 9,
                heightSegs = 7,
                uRepeat = 1.0f,
                vRepeat = 3.2f,
                withBranches = false
            )
        }

        /**
         * Builds a lush drooping 3D palm crown using the two stylized fronds packed
         * in textures/palm_leaves.png (wide left frond and sleeker middle frond).
         */
        fun buildPalmCrownMesh(): TexturedMesh {
            val data = ArrayList<Float>(1024)

            fun addFrond(
                yawDeg: Float,
                baseLift: Float,
                length: Float,
                width: Float,
                droop: Float,
                uMin: Float,
                uMax: Float,
                vTop: Float,
                vBottom: Float
            ) {
                val yaw = Math.toRadians(yawDeg.toDouble())
                val fx = sin(yaw).toFloat()
                val fz = cos(yaw).toFloat()
                val rx = cos(yaw).toFloat()
                val rz = -sin(yaw).toFloat()

                val segments = 5
                for (i in 0 until segments) {
                    val t0 = i.toFloat() / segments
                    val t1 = (i + 1).toFloat() / segments
                    val r0 = t0 * length
                    val r1 = t1 * length
                    val y0 = sin(t0 * PI * 0.72).toFloat() * baseLift - t0 * t0 * droop
                    val y1 = sin(t1 * PI * 0.72).toFloat() * baseLift - t1 * t1 * droop
                    val v0 = vBottom + (vTop - vBottom) * t0
                    val v1 = vBottom + (vTop - vBottom) * t1

                    val hw = width * 0.5f
                    data.addQuad(
                        fx * r0 - rx * hw, y0, fz * r0 - rz * hw, uMin, v0,
                        fx * r0 + rx * hw, y0, fz * r0 + rz * hw, uMax, v0,
                        fx * r1 + rx * hw, y1, fz * r1 + rz * hw, uMax, v1,
                        fx * r1 - rx * hw, y1, fz * r1 - rz * hw, uMin, v1,
                        fx * 0.25f, 0.94f, fz * 0.25f
                    )
                }
            }

            for (i in 0 until 6) {
                addFrond(i * 60f + 12f, 1.05f, 3.15f, 1.38f, 1.95f, 0.03f, 0.31f, 0.02f, 0.97f)
            }
            for (i in 0 until 5) {
                addFrond(i * 72f + 42f, 1.55f, 2.45f, 1.02f, 1.15f, 0.36f, 0.60f, 0.04f, 0.96f)
            }
            return data.toTexturedMesh()
        }

        /**
         * Builds a fluffy, volumetric anime foliage crown (oak, birch, maple, or bush)
         * from gently curved intersecting leaf-cluster cards sampling full 0..1 UVs.
         */
        fun buildLeafCanopyMesh(
            centerY: Float,
            radiusX: Float,
            radiusY: Float,
            cardCount: Int,
            cardSize: Float,
            seed: Int
        ): TexturedMesh {
            val data = ArrayList<Float>(cardCount * 16)
            val rng = Random(seed)

            fun addCurvedCard(
                cx: Float, cy: Float, cz: Float,
                size: Float,
                yaw: Float, pitch: Float, roll: Float
            ) {
                val hs = size * 0.5f
                val cup = size * 0.20f
                // 4 corners in local card plane with gentle outward curvature
                val localCorners = arrayOf(
                    floatArrayOf(-hs, -hs, -cup * 0.4f, 0f, 1f),
                    floatArrayOf(hs, -hs, -cup * 0.4f, 1f, 1f),
                    floatArrayOf(hs, hs, -cup * 0.4f, 1f, 0f),
                    floatArrayOf(-hs, hs, -cup * 0.4f, 0f, 0f)
                )
                val cyw = cos(yaw); val syw = sin(yaw)
                val cpt = cos(pitch); val spt = sin(pitch)
                val crl = cos(roll); val srl = sin(roll)

                fun transform(lx: Float, ly: Float, lz: Float): FloatArray {
                    // Roll around Z
                    val x1 = lx * crl - ly * srl
                    val y1 = lx * srl + ly * crl
                    // Pitch around X
                    val y2 = y1 * cpt - lz * spt
                    val z2 = y1 * spt + lz * cpt
                    // Yaw around Y
                    val x3 = x1 * cyw + z2 * syw
                    val z3 = -x1 * syw + z2 * cyw
                    return floatArrayOf(cx + x3, cy + y2, cz + z3)
                }

                // Normal points outward from canopy center for plush rounded cel-shading!
                val nx = cx
                val ny = (cy - centerY) + radiusY * 0.55f
                val nz = cz

                val p0 = transform(localCorners[0][0], localCorners[0][1], localCorners[0][2])
                val p1 = transform(localCorners[1][0], localCorners[1][1], localCorners[1][2])
                val p2 = transform(localCorners[2][0], localCorners[2][1], localCorners[2][2])
                val p3 = transform(localCorners[3][0], localCorners[3][1], localCorners[3][2])
                val mid = transform(0f, 0f, cup)

                // Fan of 4 triangles around raised center so card reads plush from every angle
                data.addVert(p0[0], p0[1], p0[2], nx, ny, nz, 0f, 1f)
                data.addVert(p1[0], p1[1], p1[2], nx, ny, nz, 1f, 1f)
                data.addVert(mid[0], mid[1], mid[2], nx, ny, nz, 0.5f, 0.5f)

                data.addVert(p1[0], p1[1], p1[2], nx, ny, nz, 1f, 1f)
                data.addVert(p2[0], p2[1], p2[2], nx, ny, nz, 1f, 0f)
                data.addVert(mid[0], mid[1], mid[2], nx, ny, nz, 0.5f, 0.5f)

                data.addVert(p2[0], p2[1], p2[2], nx, ny, nz, 1f, 0f)
                data.addVert(p3[0], p3[1], p3[2], nx, ny, nz, 0f, 0f)
                data.addVert(mid[0], mid[1], mid[2], nx, ny, nz, 0.5f, 0.5f)

                data.addVert(p3[0], p3[1], p3[2], nx, ny, nz, 0f, 0f)
                data.addVert(p0[0], p0[1], p0[2], nx, ny, nz, 0f, 1f)
                data.addVert(mid[0], mid[1], mid[2], nx, ny, nz, 0.5f, 0.5f)
            }

            // Golden-spiral distribution around dome for lush zero-gap silhouette
            for (i in 0 until cardCount) {
                val frac = (i + 0.5f) / cardCount
                val phi = Math.acos((1.0 - 1.55 * frac).coerceIn(-1.0, 1.0)).toFloat()
                val theta = (i * 2.39996f) + (rng.nextFloat() - 0.5f) * 0.25f
                val radJitter = 0.72f + rng.nextFloat() * 0.34f
                val px = sin(phi) * cos(theta) * radiusX * radJitter
                val py = centerY + cos(phi) * radiusY * radJitter
                val pz = sin(phi) * sin(theta) * radiusX * radJitter
                val yaw = theta + (rng.nextFloat() - 0.5f) * 0.9f
                val pitch = (rng.nextFloat() - 0.5f) * 0.9f
                val roll = rng.nextFloat() * 6.28f
                val sz = cardSize * (0.85f + rng.nextFloat() * 0.36f)
                addCurvedCard(px, py, pz, sz, yaw, pitch, roll)
            }
            return data.toTexturedMesh()
        }

        /**
         * Tiered radiating drooping pine boughs sampling the lush pine needle branch
         * occupying the left ~72% of textures/pine_leaves.png.
         */
        fun buildPineCanopyMesh(): TexturedMesh {
            val data = ArrayList<Float>(1024)
            val uMin = 0.03f
            val uMax = 0.72f
            val vTop = 0.02f
            val vBot = 0.98f

            data class Tier(val y: Float, val count: Int, val len: Float, val width: Float, val droop: Float, val twist: Float)
            val tiers = listOf(
                Tier(1.70f, 7, 2.35f, 1.75f, 1.05f, 0f),
                Tier(2.65f, 6, 1.98f, 1.52f, 0.85f, 28f),
                Tier(3.55f, 5, 1.55f, 1.25f, 0.60f, 54f),
                Tier(4.40f, 4, 1.12f, 0.96f, 0.35f, 18f)
            )

            for (tier in tiers) {
                for (i in 0 until tier.count) {
                    val yaw = Math.toRadians((i * (360f / tier.count) + tier.twist).toDouble())
                    val fx = sin(yaw).toFloat()
                    val fz = cos(yaw).toFloat()
                    val rx = cos(yaw).toFloat()
                    val rz = -sin(yaw).toFloat()

                    val segs = 3
                    for (s in 0 until segs) {
                        val t0 = s.toFloat() / segs
                        val t1 = (s + 1).toFloat() / segs
                        val r0 = t0 * tier.len
                        val r1 = t1 * tier.len
                        val y0 = tier.y + (0.28f * t0) - t0 * t0 * tier.droop
                        val y1 = tier.y + (0.28f * t1) - t1 * t1 * tier.droop
                        val v0 = vBot + (vTop - vBot) * t0
                        val v1 = vBot + (vTop - vBot) * t1
                        val hw0 = tier.width * 0.5f * (0.95f - t0 * 0.2f)
                        val hw1 = tier.width * 0.5f * (0.95f - t1 * 0.2f)

                        data.addQuad(
                            fx * r0 - rx * hw0, y0, fz * r0 - rz * hw0, uMin, v0,
                            fx * r0 + rx * hw0, y0, fz * r0 + rz * hw0, uMax, v0,
                            fx * r1 + rx * hw1, y1, fz * r1 + rz * hw1, uMax, v1,
                            fx * r1 - rx * hw1, y1, fz * r1 - rz * hw1, uMin, v1,
                            fx * 0.45f, 0.86f, fz * 0.45f
                        )
                    }
                }
            }

            // Crown spire crossed tufts at apex
            for (angle in listOf(0f, 90f)) {
                val r = Math.toRadians(angle.toDouble())
                val rx = cos(r).toFloat() * 0.58f
                val rz = sin(r).toFloat() * 0.58f
                data.addQuad(
                    -rx, 4.65f, -rz, uMin, vBot,
                    rx, 4.65f, rz, uMax, vBot,
                    rx, 6.15f, rz, uMax, vTop,
                    -rx, 6.15f, -rz, uMin, vTop,
                    -rz, 0.4f, rx
                )
            }
            return data.toTexturedMesh()
        }

        /**
         * Vibrant multi-colored wildflower bouquet sampling all 4 blossoms + green leaves
         * from the 2x3 atlas in textures/flowers.png.
         */
        fun buildFlowerPatchMesh(): TexturedMesh {
            val data = ArrayList<Float>(512)
            // Pink, Cyan, Purple, Yellow UV rectangles in flowers.png
            val blossoms = arrayOf(
                floatArrayOf(0.01f, 0.02f, 0.38f, 0.38f),
                floatArrayOf(0.43f, 0.03f, 0.78f, 0.38f),
                floatArrayOf(0.03f, 0.42f, 0.39f, 0.77f),
                floatArrayOf(0.45f, 0.40f, 0.79f, 0.78f)
            )
            // Round and pointed leaf UVs
            val leafUvs = arrayOf(
                floatArrayOf(0.05f, 0.78f, 0.35f, 0.99f),
                floatArrayOf(0.41f, 0.79f, 0.67f, 0.99f)
            )

            // Grounded leafy base fan
            for (i in 0 until 5) {
                val a = (i / 5f) * 2f * PI.toFloat()
                val uv = leafUvs[i % 2]
                val dx = cos(a); val dz = sin(a)
                val rx = -dz * 0.24f; val rz = dx * 0.24f
                val l = 0.68f
                data.addQuad(
                    -rx, 0.06f, -rz, uv[0], uv[1],
                    rx, 0.06f, rz, uv[0], uv[3],
                    dx * l + rx, 0.22f, dz * l + rz, uv[2], uv[3],
                    dx * l - rx, 0.22f, dz * l - rz, uv[2], uv[1],
                    0f, 1f, 0f
                )
            }

            // 6 tilted flower heads at slightly different heights
            val spots = arrayOf(
                floatArrayOf(0f, 0.36f, 0f, 0.48f, 0.10f),
                floatArrayOf(0.44f, 0.28f, 0.28f, 0.42f, 0.22f),
                floatArrayOf(-0.42f, 0.30f, 0.25f, 0.44f, -0.20f),
                floatArrayOf(0.30f, 0.26f, -0.42f, 0.40f, 0.18f),
                floatArrayOf(-0.34f, 0.32f, -0.35f, 0.42f, -0.18f),
                floatArrayOf(0.05f, 0.24f, 0.48f, 0.36f, 0.25f)
            )
            spots.forEachIndexed { idx, sp ->
                val cx = sp[0]; val cy = sp[1]; val cz = sp[2]; val sz = sp[3]
                val tilt = sp[4]
                val hs = sz * 0.5f
                val uv = blossoms[idx % blossoms.size]
                val angle = idx * 1.1f
                val c = cos(angle); val s = sin(angle)
                val rx = c * hs; val rz = s * hs
                val fx = -s * hs; val fz = c * hs
                data.addQuad(
                    cx - rx - fx, cy - tilt * 0.3f, cz - rz - fz, uv[0], uv[3],
                    cx + rx - fx, cy + tilt * 0.2f, cz + rz - fz, uv[2], uv[3],
                    cx + rx + fx, cy + tilt * 0.6f, cz + rz + fz, uv[2], uv[1],
                    cx - rx + fx, cy + tilt * 0.2f, cz - rz + fz, uv[0], uv[1],
                    0.1f, 0.98f, 0.1f
                )
            }
            return data.toTexturedMesh()
        }

        /**
         * Curved, tapered stylized anime grass tuft sampling the vertical gradient in grass_grad.png.
         */
        fun buildGrassTuftMesh(): TexturedMesh {
            val data = ArrayList<Float>(384)
            val rng = Random(77)
            val bladeCount = 7

            for (b in 0 until bladeCount) {
                val baseAngle = (b.toFloat() / bladeCount) * 2f * PI.toFloat() + (rng.nextFloat() - 0.5f) * 0.4f
                val ox = cos(baseAngle) * (0.06f + rng.nextFloat() * 0.24f)
                val oz = sin(baseAngle) * (0.06f + rng.nextFloat() * 0.24f)
                val h = 0.58f + rng.nextFloat() * 0.42f
                val lean = 0.24f + rng.nextFloat() * 0.28f
                val wBase = 0.13f + rng.nextFloat() * 0.05f
                val dx = cos(baseAngle); val dz = sin(baseAngle)
                val rx = -dz; val rz = dx

                val segs = 3
                for (i in 0 until segs) {
                    val t0 = i.toFloat() / segs
                    val t1 = (i + 1).toFloat() / segs
                    val w0 = wBase * (1f - t0 * 0.92f)
                    val w1 = wBase * (1f - t1 * 0.98f)
                    val r0 = t0 * t0 * lean
                    val r1 = t1 * t1 * lean
                    val y0 = t0 * h
                    val y1 = t1 * h
                    val v0 = 1f - t0
                    val v1 = 1f - t1

                    val cx0 = ox + dx * r0; val cz0 = oz + dz * r0
                    val cx1 = ox + dx * r1; val cz1 = oz + dz * r1
                    val nx = dx * 0.25f; val ny = 0.92f; val nz = dz * 0.25f

                    data.addQuad(
                        cx0 - rx * w0, y0, cz0 - rz * w0, 0.2f, v0,
                        cx0 + rx * w0, y0, cz0 + rz * w0, 0.8f, v0,
                        cx1 + rx * w1, y1, cz1 + rz * w1, 0.8f, v1,
                        cx1 - rx * w1, y1, cz1 - rz * w1, 0.2f, v1,
                        nx, ny, nz
                    )
                }
            }
            return data.toTexturedMesh()
        }

        /**
         * Rugged multi-lobed stylized mossy boulder cluster mapped with rocks.jpg.
         */
        fun buildTexturedRockMesh(): TexturedMesh {
            val data = ArrayList<Float>(1200)
            val rng = Random(314)

            fun addBoulder(cx: Float, cy: Float, cz: Float, rx: Float, ry: Float, rz: Float, lat: Int, lon: Int, uOff: Float) {
                for (i in 0 until lat) {
                    val phi0 = (i.toFloat() / lat) * PI.toFloat()
                    val phi1 = ((i + 1).toFloat() / lat) * PI.toFloat()
                    for (j in 0 until lon) {
                        val th0 = (j.toFloat() / lon) * 2f * PI.toFloat()
                        val th1 = ((j + 1).toFloat() / lon) * 2f * PI.toFloat()

                        fun rockPt(phi: Float, th: Float): FloatArray {
                            val sx = sin(phi) * cos(th)
                            val sy = cos(phi)
                            val sz = sin(phi) * sin(th)
                            // Deterministic faceting noise so boulder looks hand-sculpted
                            val jag = 0.86f + 0.22f * abs(sin(sx * 3.1f + sz * 2.7f + sy * 1.9f))
                            return floatArrayOf(
                                cx + sx * rx * jag,
                                cy + sy * ry * jag,
                                cz + sz * rz * jag,
                                sx, sy, sz
                            )
                        }

                        val p0 = rockPt(phi0, th0)
                        val p1 = rockPt(phi0, th1)
                        val p2 = rockPt(phi1, th1)
                        val p3 = rockPt(phi1, th0)
                        val u0 = uOff + j.toFloat() / lon
                        val u1 = uOff + (j + 1).toFloat() / lon
                        val v0 = i.toFloat() / lat
                        val v1 = (i + 1).toFloat() / lat

                        data.addVert(p0[0], p0[1], p0[2], p0[3], p0[4], p0[5], u0, v0)
                        data.addVert(p1[0], p1[1], p1[2], p1[3], p1[4], p1[5], u1, v0)
                        data.addVert(p2[0], p2[1], p2[2], p2[3], p2[4], p2[5], u1, v1)

                        data.addVert(p0[0], p0[1], p0[2], p0[3], p0[4], p0[5], u0, v0)
                        data.addVert(p2[0], p2[1], p2[2], p2[3], p2[4], p2[5], u1, v1)
                        data.addVert(p3[0], p3[1], p3[2], p3[3], p3[4], p3[5], u0, v1)
                    }
                }
            }

            addBoulder(0f, 0.48f, 0f, 1.05f, 0.72f, 0.90f, 6, 8, 0.0f)
            addBoulder(0.75f, 0.28f, 0.35f, 0.56f, 0.45f, 0.50f, 5, 7, 0.35f)
            addBoulder(-0.68f, 0.24f, -0.32f, 0.48f, 0.38f, 0.46f, 5, 6, rng.nextFloat() * 0.5f)
            return data.toTexturedMesh()
        }
    }
}
