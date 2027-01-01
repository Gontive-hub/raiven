package com.example.engine3d

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin offline glTF 2.0 (.glb) model loader backed by OpenGL ES 2.0 GPU VBOs.
 * Supports embedded PNG/JPEG textures, solid linear->sRGB PBR materials, node transforms,
 * 16-bit & 32-bit indices, ground-centered height normalization, and optional full-body
 * procedural rigging (waist, hips, knees, shoulders, elbows, and natural arm relaxation).
 */
class GlbModel(
    val parts: List<Part>,
    val height: Float,
    val bonePivots: Array<FloatArray>,
    val rHandPos: FloatArray,
    val lHandPos: FloatArray,
    val rAnklePos: FloatArray,
    val lAnklePos: FloatArray
) {
    class Part(
        val vboId: Int,
        val vertexCount: Int,
        val textureId: Int,
        val baseColor: FloatArray
    )

    fun release() {
        val vbos = IntArray(parts.size) { parts[it].vboId }
        if (vbos.isNotEmpty()) GLES20.glDeleteBuffers(vbos.size, vbos, 0)
        val texIds = parts.map { it.textureId }.filter { it != 0 }.distinct().toIntArray()
        if (texIds.isNotEmpty()) GLES20.glDeleteTextures(texIds.size, texIds, 0)
    }

    companion object {
        const val MAX_SHADER_BONES = 13
        const val BONE_TAIL = 11
        const val BONE_TAIL_TIP = 12

        // pos(3) + normal(3) + uv(2) + skinWeights(4: boneA, weightA, boneB, weightB) = 12 floats (48 bytes)
        private const val FLOATS_PER_VERTEX = 12
        private const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
        private const val GLB_MAGIC = 0x46546C67 // "glTF"
        private const val CHUNK_JSON = 0x4E4F534A // "JSON"
        private const val CHUNK_BIN = 0x004E4942 // "BIN\0"

        // Anatomical rest bone pivots in raw model space (facing +Z, RIGHT = -X, LEFT = +X)
        private const val RAW_HIPS_Y = 12.10f
        private const val RAW_SPINE_Y = 13.00f
        private const val RAW_HEAD_Y = 16.85f
        private const val RAW_HIP_X = 1.05f
        private const val RAW_UPLEG_Y = 11.80f
        private const val RAW_KNEE_Y = 6.20f
        private const val RAW_ANKLE_Y = 0.15f
        private const val RAW_SHOULDER_X = 2.45f
        private const val RAW_SHOULDER_Y = 15.80f
        private const val RAW_ELBOW_X = 6.15f
        private const val RAW_ELBOW_Y = 15.70f
        private const val RAW_HAND_X = 10.10f
        private const val RAW_HAND_Y = 15.55f

        fun loadFromAssets(
            context: Context,
            assetPath: String,
            targetHeight: Float = 2.02f,
            enableHeroRig: Boolean = false,
            enableWolfRig: Boolean = false,
            enableNpcRig: Boolean = false,
            npcRigVariant: Int = 0,
            useEmbeddedSkinWeights: Boolean = false,
            preserveOrigin: Boolean = false,
            maxTexDim: Int = 512,
            repeatTextures: Boolean = false
        ): GlbModel? {
            val bytes = try {
                context.assets.open(assetPath).use { it.readBytes() }
            } catch (_: Exception) {
                return null
            }
            if (bytes.size < 20) return null

            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val magic = buf.int
            val version = buf.int
            buf.int // total length
            if (magic != GLB_MAGIC || version != 2) return null

            var jsonStr: String? = null
            var binOffset = -1
            var binLength = 0

            while (buf.remaining() >= 8) {
                val chunkLen = buf.int
                val chunkType = buf.int
                val pos = buf.position()
                if (chunkType == CHUNK_JSON) {
                    jsonStr = String(bytes, pos, chunkLen, Charsets.UTF_8)
                } else if (chunkType == CHUNK_BIN) {
                    binOffset = pos
                    binLength = chunkLen
                }
                buf.position((pos + chunkLen).coerceAtMost(bytes.size))
            }

            val rootJson = jsonStr?.let { JSONObject(it) } ?: return null
            if (binOffset < 0 || binLength <= 0) return null

            val bufferViews = rootJson.optJSONArray("bufferViews") ?: return null
            val accessors = rootJson.optJSONArray("accessors") ?: return null
            val meshes = rootJson.optJSONArray("meshes") ?: return null
            val nodes = rootJson.optJSONArray("nodes") ?: return null
            val materials = rootJson.optJSONArray("materials")
            val textures = rootJson.optJSONArray("textures")
            val images = rootJson.optJSONArray("images")

            val glTextures = IntArray(images?.length() ?: 0)
            if (images != null) {
                for (i in 0 until images.length()) {
                    val imgObj = images.getJSONObject(i)
                    val bvIdx = imgObj.optInt("bufferView", -1)
                    if (bvIdx < 0) continue
                    val bv = bufferViews.getJSONObject(bvIdx)
                    val off = binOffset + bv.optInt("byteOffset", 0)
                    val len = bv.optInt("byteLength", 0)
                    if (off + len <= bytes.size) {
                        glTextures[i] = uploadPngBytes(bytes, off, len, maxTexDim, repeatTextures)
                    }
                }
            }

            class RawPart(val verts: FloatArray, val texId: Int, val color: FloatArray)
            val rawParts = ArrayList<RawPart>()
            var minX = Float.POSITIVE_INFINITY
            var minY = Float.POSITIVE_INFINITY
            var minZ = Float.POSITIVE_INFINITY
            var maxX = Float.NEGATIVE_INFINITY
            var maxY = Float.NEGATIVE_INFINITY
            var maxZ = Float.NEGATIVE_INFINITY
            var wolfPivotMatrix: FloatArray? = null

            fun smooth01(t: Float): Float {
                val c = t.coerceIn(0f, 1f)
                return c * c * (3f - 2f * c)
            }

            fun readFloatVec(accessorIdx: Int, numComps: Int): FloatArray? {
                if (accessorIdx < 0) return null
                val acc = accessors.getJSONObject(accessorIdx)
                val count = acc.getInt("count")
                val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
                val byteStride = bv.optInt("byteStride", numComps * 4)
                val start = binOffset + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
                val out = FloatArray(count * numComps)
                val reader = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until count) {
                    val base = start + i * byteStride
                    for (c in 0 until numComps) {
                        out[i * numComps + c] = reader.getFloat(base + c * 4)
                    }
                }
                return out
            }

            fun readUByteVec4(accessorIdx: Int): IntArray? {
                if (accessorIdx < 0) return null
                val acc = accessors.getJSONObject(accessorIdx)
                val count = acc.getInt("count")
                val compType = acc.getInt("componentType")
                val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
                val elemBytes = if (compType == 5123) 2 else 1
                val byteStride = bv.optInt("byteStride", 4 * elemBytes)
                val start = binOffset + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
                val out = IntArray(count * 4)
                val reader = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until count) {
                    val base = start + i * byteStride
                    for (c in 0 until 4) {
                        out[i * 4 + c] = if (compType == 5123) {
                            reader.getShort(base + c * 2).toInt() and 0xFFFF
                        } else {
                            reader.get(base + c).toInt() and 0xFF
                        }
                    }
                }
                return out
            }

            fun readIndices(accessorIdx: Int): IntArray? {
                if (accessorIdx < 0) return null
                val acc = accessors.getJSONObject(accessorIdx)
                val count = acc.getInt("count")
                val compType = acc.getInt("componentType")
                val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
                val start = binOffset + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
                val out = IntArray(count)
                val reader = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                when (compType) {
                    5125 -> for (i in 0 until count) out[i] = reader.getInt(start + i * 4)
                    5123 -> for (i in 0 until count) out[i] = reader.getShort(start + i * 2).toInt() and 0xFFFF
                    5121 -> for (i in 0 until count) out[i] = reader.get(start + i).toInt() and 0xFF
                    else -> return null
                }
                return out
            }

            fun traverseNode(nodeIdx: Int, parentMat: FloatArray, parentTag: String) {
                val node = nodes.getJSONObject(nodeIdx)
                val nodeName = node.optString("name", "")
                val effectiveTag = if (nodeName.startsWith("swulf_")) nodeName.lowercase() else parentTag
                val local = FloatArray(16)
                val matArr = node.optJSONArray("matrix")
                if (matArr != null && matArr.length() == 16) {
                    for (i in 0 until 16) local[i] = matArr.getDouble(i).toFloat()
                } else {
                    Matrix.setIdentityM(local, 0)
                    node.optJSONArray("translation")?.let { t ->
                        Matrix.translateM(local, 0, t.getDouble(0).toFloat(), t.getDouble(1).toFloat(), t.getDouble(2).toFloat())
                    }
                    node.optJSONArray("rotation")?.let { q ->
                        val qMat = quatToMatrix(
                            q.getDouble(0).toFloat(), q.getDouble(1).toFloat(),
                            q.getDouble(2).toFloat(), q.getDouble(3).toFloat()
                        )
                        val tmp = FloatArray(16)
                        Matrix.multiplyMM(tmp, 0, local, 0, qMat, 0)
                        System.arraycopy(tmp, 0, local, 0, 16)
                    }
                    node.optJSONArray("scale")?.let { s ->
                        Matrix.scaleM(local, 0, s.getDouble(0).toFloat(), s.getDouble(1).toFloat(), s.getDouble(2).toFloat())
                    }
                }
                val world = FloatArray(16)
                Matrix.multiplyMM(world, 0, parentMat, 0, local, 0)

                val meshIdx = node.optInt("mesh", -1)
                if (meshIdx >= 0 && meshIdx < meshes.length()) {
                    if (enableWolfRig && wolfPivotMatrix == null && effectiveTag.startsWith("swulf_")) {
                        wolfPivotMatrix = world.copyOf()
                    }
                    val prims = meshes.getJSONObject(meshIdx).optJSONArray("primitives")
                    if (prims != null) {
                        for (pi in 0 until prims.length()) {
                            val prim = prims.getJSONObject(pi)
                            val attrs = prim.optJSONObject("attributes") ?: continue
                            val positions = readFloatVec(attrs.optInt("POSITION", -1), 3) ?: continue
                            val normals = readFloatVec(attrs.optInt("NORMAL", -1), 3)
                            val uvs = readFloatVec(attrs.optInt("TEXCOORD_0", -1), 2)
                            val joints0 = if (useEmbeddedSkinWeights) readUByteVec4(attrs.optInt("JOINTS_0", -1)) else null
                            val weights0 = if (useEmbeddedSkinWeights) readFloatVec(attrs.optInt("WEIGHTS_0", -1), 4) else null
                            val indices = readIndices(prim.optInt("indices", -1))

                            var texId = 0
                            var matName = ""
                            val color = floatArrayOf(1f, 1f, 1f)
                            val matIdx = prim.optInt("material", -1)
                            if (materials != null && matIdx >= 0 && matIdx < materials.length()) {
                                val matObj = materials.getJSONObject(matIdx)
                                matName = matObj.optString("name", "")
                                val pbr = matObj.optJSONObject("pbrMetallicRoughness")
                                if (pbr != null) {
                                    pbr.optJSONArray("baseColorFactor")?.let { cf ->
                                        color[0] = linearToSrgb(cf.getDouble(0).toFloat())
                                        color[1] = linearToSrgb(cf.getDouble(1).toFloat())
                                        color[2] = linearToSrgb(cf.getDouble(2).toFloat())
                                    }
                                    val texObj = pbr.optJSONObject("baseColorTexture")
                                    if (texObj != null && textures != null) {
                                        val tIdx = texObj.optInt("index", -1)
                                        if (tIdx >= 0 && tIdx < textures.length()) {
                                            val src = textures.getJSONObject(tIdx).optInt("source", -1)
                                            if (src in glTextures.indices) texId = glTextures[src]
                                        }
                                    }
                                }
                            }

                            // Material.020 lies at X=[-2.07..+0.48] -> TRUE RIGHT leg (-X)
                            // Material.021 lies at X=[-0.07..+1.84] -> TRUE LEFT leg (+X)
                            val isRightLegMat = matName == "Material.020"
                            val isLeftLegMat = matName == "Material.021"
                            val isBootMat = matName == "Material.025"
                            val isHeadMat = matName == "Material.cara" || matName == "Material.pelo"
                            val isSleeveMat = matName == "Material.brozos"

                            val vertTotal = indices?.size ?: (positions.size / 3)
                            val out = FloatArray(vertTotal * FLOATS_PER_VERTEX)
                            val inPt = FloatArray(4)
                            val outPt = FloatArray(4)
                            val inN = FloatArray(4)
                            val outN = FloatArray(4)
                            val preX = FloatArray(vertTotal)

                            for (k in 0 until vertTotal) {
                                val vi = indices?.get(k) ?: k
                                inPt[0] = positions[vi * 3]
                                inPt[1] = positions[vi * 3 + 1]
                                inPt[2] = positions[vi * 3 + 2]
                                inPt[3] = 1f
                                Matrix.multiplyMV(outPt, 0, world, 0, inPt, 0)
                                val origX = outPt[0]
                                val origY = outPt[1]
                                preX[k] = origX

                                if (normals != null) {
                                    inN[0] = normals[vi * 3]
                                    inN[1] = normals[vi * 3 + 1]
                                    inN[2] = normals[vi * 3 + 2]
                                    inN[3] = 0f
                                    Matrix.multiplyMV(outN, 0, world, 0, inN, 0)
                                } else {
                                    outN[0] = 0f; outN[1] = 1f; outN[2] = 0f
                                }

                                // Default: rigidly bound to Hips (0)
                                var boneA = 0f
                                var weightA = 1f
                                var boneB = 0f
                                var weightB = 0f

                                if (useEmbeddedSkinWeights && joints0 != null && weights0 != null) {
                                    boneA = joints0[vi * 4].toFloat()
                                    weightA = weights0[vi * 4]
                                    boneB = joints0[vi * 4 + 1].toFloat()
                                    weightB = weights0[vi * 4 + 1]
                                } else if (enableHeroRig) {
                                    val ax = abs(origX)
                                    val isRightSide = origX < 0f // True RIGHT is -X!
                                    when {
                                        isHeadMat -> {
                                            val headW = smooth01((origY - 16.30f) / 1.00f)
                                            boneA = HeroAnimator.BONE_HEAD.toFloat()
                                            weightA = headW
                                            boneB = HeroAnimator.BONE_SPINE.toFloat()
                                            weightB = 1f - headW
                                        }
                                        isSleeveMat || (origY in 14.35f..16.80f && ax > 2.25f) -> {
                                            val upperBone = if (isRightSide) HeroAnimator.BONE_R_ARM else HeroAnimator.BONE_L_ARM
                                            val foreBone = if (isRightSide) HeroAnimator.BONE_R_FOREARM else HeroAnimator.BONE_L_FOREARM
                                            if (ax >= 5.30f) {
                                                // Elbow blend: UpperArm -> ForeArm
                                                val foreW = smooth01((ax - 5.30f) / 1.65f)
                                                boneA = foreBone.toFloat()
                                                weightA = foreW
                                                boneB = upperBone.toFloat()
                                                weightB = 1f - foreW
                                            } else {
                                                // Shoulder blend: Spine -> UpperArm
                                                val armW = smooth01((ax - 2.15f) / 1.65f)
                                                boneA = upperBone.toFloat()
                                                weightA = armW
                                                boneB = HeroAnimator.BONE_SPINE.toFloat()
                                                weightB = 1f - armW
                                            }
                                        }
                                        isRightLegMat || isLeftLegMat -> {
                                            val thighBone = if (isRightLegMat) HeroAnimator.BONE_R_UPLEG else HeroAnimator.BONE_L_UPLEG
                                            val shinBone = if (isRightLegMat) HeroAnimator.BONE_R_LEG else HeroAnimator.BONE_L_LEG
                                            if (origY <= 7.20f) {
                                                // Knee blend: UpLeg -> Shin
                                                val shinW = smooth01((7.20f - origY) / 1.75f)
                                                boneA = shinBone.toFloat()
                                                weightA = shinW
                                                boneB = thighBone.toFloat()
                                                weightB = 1f - shinW
                                            } else {
                                                // Hip blend: Hips -> UpLeg
                                                val thighW = smooth01((12.30f - origY) / 1.75f)
                                                boneA = thighBone.toFloat()
                                                weightA = thighW
                                                boneB = HeroAnimator.BONE_HIPS.toFloat()
                                                weightB = 1f - thighW
                                            }
                                        }
                                        !isBootMat -> {
                                            // Skin/neck/torso/belt/armor trim
                                            if (origY >= 16.30f && ax <= 2.25f) {
                                                val headW = smooth01((origY - 16.30f) / 1.00f)
                                                boneA = HeroAnimator.BONE_HEAD.toFloat()
                                                weightA = headW
                                                boneB = HeroAnimator.BONE_SPINE.toFloat()
                                                weightB = 1f - headW
                                            } else {
                                                val spineW = smooth01((origY - 11.65f) / 2.15f)
                                                boneA = HeroAnimator.BONE_SPINE.toFloat()
                                                weightA = spineW
                                                boneB = HeroAnimator.BONE_HIPS.toFloat()
                                                weightB = 1f - spineW
                                            }
                                        }
                                    }
                                } else if (enableWolfRig) {
                                    val rawX = inPt[0]
                                    val rawY = inPt[1]
                                    val rawZ = inPt[2]
                                    when {
                                        effectiveTag.contains("rightleg") -> {
                                            // Digitigrade knee/hock blend around Y = 30..45
                                            val shinW = smooth01((45f - rawY) / 15f)
                                            boneA = HeroAnimator.BONE_R_LEG.toFloat()
                                            weightA = shinW
                                            boneB = HeroAnimator.BONE_R_UPLEG.toFloat()
                                            weightB = 1f - shinW
                                        }
                                        effectiveTag.contains("leftleg") -> {
                                            val shinW = smooth01((45f - rawY) / 15f)
                                            boneA = HeroAnimator.BONE_L_LEG.toFloat()
                                            weightA = shinW
                                            boneB = HeroAnimator.BONE_L_UPLEG.toFloat()
                                            weightB = 1f - shinW
                                        }
                                        effectiveTag.contains("pants") -> {
                                            val legBone = if (rawX < -1f) HeroAnimator.BONE_R_UPLEG else HeroAnimator.BONE_L_UPLEG
                                            val legW = smooth01((76f - rawY) / 18f)
                                            boneA = legBone.toFloat()
                                            weightA = legW
                                            boneB = HeroAnimator.BONE_HIPS.toFloat()
                                            weightB = 1f - legW
                                        }
                                        effectiveTag.contains("tail") -> {
                                            // 2-segment whippy tail: Hips -> TAIL (11) -> TAIL_TIP (12)
                                            if (rawZ <= -37f) {
                                                val tipW = smooth01((-37f - rawZ) / 10f)
                                                boneA = BONE_TAIL_TIP.toFloat()
                                                weightA = tipW
                                                boneB = BONE_TAIL.toFloat()
                                                weightB = 1f - tipW
                                            } else {
                                                val baseW = smooth01((-24f - rawZ) / 13f)
                                                boneA = BONE_TAIL.toFloat()
                                                weightA = baseW
                                                boneB = HeroAnimator.BONE_HIPS.toFloat()
                                                weightB = 1f - baseW
                                            }
                                        }
                                        effectiveTag.contains("wristguard_right") -> {
                                            boneA = HeroAnimator.BONE_R_FOREARM.toFloat()
                                            weightA = 1f
                                            boneB = HeroAnimator.BONE_R_FOREARM.toFloat()
                                            weightB = 0f
                                        }
                                        effectiveTag.contains("wristguard_left") -> {
                                            boneA = HeroAnimator.BONE_L_FOREARM.toFloat()
                                            weightA = 1f
                                            boneB = HeroAnimator.BONE_L_FOREARM.toFloat()
                                            weightB = 0f
                                        }
                                        effectiveTag.contains("armbelt") || effectiveTag.contains("needles") -> {
                                            // Must match BEFORE generic "belt" so arm accessories follow Left Arm!
                                            val foreW = smooth01((100f - rawY) / 10f)
                                            boneA = HeroAnimator.BONE_L_FOREARM.toFloat()
                                            weightA = foreW
                                            boneB = HeroAnimator.BONE_L_ARM.toFloat()
                                            weightB = 1f - foreW
                                        }
                                        effectiveTag.contains("eye_") || effectiveTag.contains("hair_tufts") -> {
                                            boneA = HeroAnimator.BONE_HEAD.toFloat()
                                            weightA = 1f
                                            boneB = HeroAnimator.BONE_HEAD.toFloat()
                                            weightB = 0f
                                        }
                                        effectiveTag.contains("belt") -> {
                                            boneA = HeroAnimator.BONE_HIPS.toFloat()
                                            weightA = 1f
                                            boneB = HeroAnimator.BONE_HIPS.toFloat()
                                            weightB = 0f
                                        }
                                        effectiveTag.contains("body") -> {
                                            // Partition body1 (16,167 verts) into Spine, Head, Right Arm/ForeArm, and Left Arm/ForeArm!
                                            when {
                                                // Right arm & claw (swept back -X, -Z)
                                                rawX < -19f && rawZ < -4f && rawY < 132f -> {
                                                    val shoulderW = smooth01((-19f - rawX) / 11f)
                                                    val elbowW = smooth01((115f - rawY) / 12f) * smooth01((-31f - rawX) / 10f)
                                                    if (elbowW > 0.02f) {
                                                        boneA = HeroAnimator.BONE_R_FOREARM.toFloat()
                                                        weightA = elbowW
                                                        boneB = HeroAnimator.BONE_R_ARM.toFloat()
                                                        weightB = 1f - elbowW
                                                    } else {
                                                        boneA = HeroAnimator.BONE_R_ARM.toFloat()
                                                        weightA = shoulderW
                                                        boneB = HeroAnimator.BONE_SPINE.toFloat()
                                                        weightB = 1f - shoulderW
                                                    }
                                                }
                                                // Left arm & claw (swept forward +X, +Z)
                                                rawX > 16f && rawY < 126f -> {
                                                    val shoulderW = smooth01((rawX - 16f) / 8f)
                                                    val elbowW = smooth01((99f - rawY) / 13f) * smooth01((rawX - 22f) / 10f)
                                                    if (elbowW > 0.02f) {
                                                        boneA = HeroAnimator.BONE_L_FOREARM.toFloat()
                                                        weightA = elbowW
                                                        boneB = HeroAnimator.BONE_L_ARM.toFloat()
                                                        weightB = 1f - elbowW
                                                    } else {
                                                        boneA = HeroAnimator.BONE_L_ARM.toFloat()
                                                        weightA = shoulderW
                                                        boneB = HeroAnimator.BONE_SPINE.toFloat()
                                                        weightB = 1f - shoulderW
                                                    }
                                                }
                                                // Head, neck, jaw, ears & snout (clean neck pinch around Z=22..36)
                                                rawZ > 22f && rawX in -28f..18f && rawY > 92f -> {
                                                    val headW = smooth01((rawZ - 22f) / 14f)
                                                    boneA = HeroAnimator.BONE_HEAD.toFloat()
                                                    weightA = headW
                                                    boneB = HeroAnimator.BONE_SPINE.toFloat()
                                                    weightB = 1f - headW
                                                }
                                                // Core torso/chest/back blending smoothly down to Hips
                                                else -> {
                                                    val spineW = smooth01((rawY - 78f) / 14f)
                                                    boneA = HeroAnimator.BONE_SPINE.toFloat()
                                                    weightA = spineW
                                                    boneB = HeroAnimator.BONE_HIPS.toFloat()
                                                    weightB = 1f - spineW
                                                }
                                            }
                                        }
                                        else -> {
                                            boneA = HeroAnimator.BONE_SPINE.toFloat()
                                            weightA = 1f
                                            boneB = HeroAnimator.BONE_SPINE.toFloat()
                                            weightB = 0f
                                        }
                                    }
                                } else if (enableNpcRig && npcRigVariant == 7 && (joints0 == null || weights0 == null)) {
                                    // Procedural 11-bone humanoid auto-rig for rotated stone_golem.glb
                                    // World bounds after RootNode +90Y: X[-0.486, 0.500], Y[-0.484, 0.508], Z[-0.234, 0.244]
                                    val gx = outPt[0]
                                    val gy = outPt[1]
                                    val ax = abs(gx)
                                    val isRight = gx < 0f
                                    when {
                                        // Arms & forearms (outer sides above lower torso / past shoulder seam)
                                        ax > 0.255f && gy > -0.32f -> {
                                            val upperBone = if (isRight) HeroAnimator.BONE_R_ARM else HeroAnimator.BONE_L_ARM
                                            val foreBone = if (isRight) HeroAnimator.BONE_R_FOREARM else HeroAnimator.BONE_L_FOREARM
                                            if (gy < 0.09f) {
                                                // Smooth elbow bend into forearm / massive stone fist
                                                val fw = smooth01((0.09f - gy) / 0.14f)
                                                boneA = foreBone.toFloat()
                                                weightA = fw
                                                boneB = upperBone.toFloat()
                                                weightB = 1f - fw
                                            } else {
                                                val aw = smooth01((ax - 0.255f) / 0.09f)
                                                boneA = upperBone.toFloat()
                                                weightA = aw
                                                boneB = HeroAnimator.BONE_SPINE.toFloat()
                                                weightB = 1f - aw
                                            }
                                        }
                                        // Legs & knees (below hip line)
                                        gy < -0.075f -> {
                                            val upLeg = if (isRight) HeroAnimator.BONE_R_UPLEG else HeroAnimator.BONE_L_UPLEG
                                            val lowLeg = if (isRight) HeroAnimator.BONE_R_LEG else HeroAnimator.BONE_L_LEG
                                            if (gy < -0.245f) {
                                                val lw = smooth01((-0.245f - gy) / 0.12f)
                                                boneA = lowLeg.toFloat()
                                                weightA = lw
                                                boneB = upLeg.toFloat()
                                                weightB = 1f - lw
                                            } else {
                                                val uw = smooth01((-0.075f - gy) / 0.11f)
                                                boneA = upLeg.toFloat()
                                                weightA = uw
                                                boneB = HeroAnimator.BONE_HIPS.toFloat()
                                                weightB = 1f - uw
                                            }
                                        }
                                        // Head / boulder brow
                                        gy > 0.275f && ax < 0.185f -> {
                                            val hw = smooth01((gy - 0.275f) / 0.10f)
                                            boneA = HeroAnimator.BONE_HEAD.toFloat()
                                            weightA = hw
                                            boneB = HeroAnimator.BONE_SPINE.toFloat()
                                            weightB = 1f - hw
                                        }
                                        // Massive stone chest blending cleanly down into hips
                                        else -> {
                                            val sw = smooth01((gy + 0.08f) / 0.18f)
                                            boneA = HeroAnimator.BONE_SPINE.toFloat()
                                            weightA = sw
                                            boneB = HeroAnimator.BONE_HIPS.toFloat()
                                            weightB = 1f - sw
                                        }
                                    }
                                } else if (enableNpcRig && npcRigVariant in 8..11 && (joints0 == null || weights0 == null)) {
                                    // Dedicated procedural 11-bone humanoid auto-rigs for the 4 Romina dungeon Golem bosses
                                    val gx = outPt[0]
                                    val gy = outPt[1]
                                    val ax = abs(gx)
                                    val isRight = gx < 0f
                                    val upperArm = if (isRight) HeroAnimator.BONE_R_ARM else HeroAnimator.BONE_L_ARM
                                    val foreArm = if (isRight) HeroAnimator.BONE_R_FOREARM else HeroAnimator.BONE_L_FOREARM
                                    val upLeg = if (isRight) HeroAnimator.BONE_R_UPLEG else HeroAnimator.BONE_L_UPLEG
                                    val lowLeg = if (isRight) HeroAnimator.BONE_R_LEG else HeroAnimator.BONE_L_LEG

                                    if (npcRigVariant == 8) {
                                        // rune_golem.glb: pure T-pose (X[-0.774, +0.774], Y[-0.500, +0.500])
                                        when {
                                            ax > 0.195f && gy > 0.17f -> {
                                                if (ax > 0.41f) {
                                                    val fw = smooth01((ax - 0.41f) / 0.10f)
                                                    boneA = foreArm.toFloat(); weightA = fw
                                                    boneB = upperArm.toFloat(); weightB = 1f - fw
                                                } else {
                                                    val aw = smooth01((ax - 0.195f) / 0.09f)
                                                    boneA = upperArm.toFloat(); weightA = aw
                                                    boneB = HeroAnimator.BONE_SPINE.toFloat(); weightB = 1f - aw
                                                }
                                            }
                                            gy < -0.075f -> {
                                                if (gy < -0.26f) {
                                                    val lw = smooth01((-0.26f - gy) / 0.10f)
                                                    boneA = lowLeg.toFloat(); weightA = lw
                                                    boneB = upLeg.toFloat(); weightB = 1f - lw
                                                } else {
                                                    val uw = smooth01((-0.075f - gy) / 0.10f)
                                                    boneA = upLeg.toFloat(); weightA = uw
                                                    boneB = HeroAnimator.BONE_HIPS.toFloat(); weightB = 1f - uw
                                                }
                                            }
                                            gy > 0.36f && ax < 0.19f -> {
                                                val hw = smooth01((gy - 0.36f) / 0.08f)
                                                boneA = HeroAnimator.BONE_HEAD.toFloat(); weightA = hw
                                                boneB = HeroAnimator.BONE_SPINE.toFloat(); weightB = 1f - hw
                                            }
                                            else -> {
                                                val sw = smooth01((gy + 0.07f) / 0.14f)
                                                boneA = HeroAnimator.BONE_SPINE.toFloat(); weightA = sw
                                                boneB = HeroAnimator.BONE_HIPS.toFloat(); weightB = 1f - sw
                                            }
                                        }
                                    } else {
                                        // Wide A-pose dungeon golems with exact per-model shoulder/elbow/fist bounds
                                        val armX = when (npcRigVariant) {
                                            9 -> 0.205f   // stone_plant_golem
                                            10 -> 0.200f  // ice_golem_boss
                                            else -> 0.205f // magma_golem
                                        }
                                        val armYMin = when (npcRigVariant) {
                                            9 -> -0.27f
                                            10 -> -0.37f
                                            else -> -0.24f
                                        }
                                        val elbowY = when (npcRigVariant) {
                                            9 -> 0.08f
                                            10 -> 0.07f
                                            else -> 0.10f
                                        }
                                        val kneeY = if (npcRigVariant == 9) -0.28f else -0.27f
                                        val headY = if (npcRigVariant == 10) 0.28f else 0.30f
                                        when {
                                            ax > armX && gy > armYMin -> {
                                                if (gy < elbowY) {
                                                    val fw = smooth01((elbowY - gy) / 0.12f)
                                                    boneA = foreArm.toFloat(); weightA = fw
                                                    boneB = upperArm.toFloat(); weightB = 1f - fw
                                                } else {
                                                    val aw = smooth01((ax - armX) / 0.085f)
                                                    boneA = upperArm.toFloat(); weightA = aw
                                                    boneB = HeroAnimator.BONE_SPINE.toFloat(); weightB = 1f - aw
                                                }
                                            }
                                            gy < -0.10f -> {
                                                if (gy < kneeY) {
                                                    val lw = smooth01((kneeY - gy) / 0.10f)
                                                    boneA = lowLeg.toFloat(); weightA = lw
                                                    boneB = upLeg.toFloat(); weightB = 1f - lw
                                                } else {
                                                    val uw = smooth01((-0.10f - gy) / 0.10f)
                                                    boneA = upLeg.toFloat(); weightA = uw
                                                    boneB = HeroAnimator.BONE_HIPS.toFloat(); weightB = 1f - uw
                                                }
                                            }
                                            gy > headY && ax < 0.19f -> {
                                                val hw = smooth01((gy - headY) / 0.09f)
                                                boneA = HeroAnimator.BONE_HEAD.toFloat(); weightA = hw
                                                boneB = HeroAnimator.BONE_SPINE.toFloat(); weightB = 1f - hw
                                            }
                                            else -> {
                                                val sw = smooth01((gy + 0.09f) / 0.16f)
                                                boneA = HeroAnimator.BONE_SPINE.toFloat(); weightA = sw
                                                boneB = HeroAnimator.BONE_HIPS.toFloat(); weightB = 1f - sw
                                            }
                                        }
                                    }
                                }

                                val nl = sqrt(outN[0] * outN[0] + outN[1] * outN[1] + outN[2] * outN[2]).coerceAtLeast(0.0001f)
                                outN[0] /= nl; outN[1] /= nl; outN[2] /= nl

                                val x = outPt[0]; val y = outPt[1]; val z = outPt[2]
                                if (x < minX) minX = x; if (x > maxX) maxX = x
                                if (y < minY) minY = y; if (y > maxY) maxY = y
                                if (z < minZ) minZ = z; if (z > maxZ) maxZ = z

                                val o = k * FLOATS_PER_VERTEX
                                out[o] = x
                                out[o + 1] = y
                                out[o + 2] = z
                                out[o + 3] = outN[0]
                                out[o + 4] = outN[1]
                                out[o + 5] = outN[2]
                                out[o + 6] = if (uvs != null) uvs[vi * 2] else 0f
                                out[o + 7] = if (uvs != null) uvs[vi * 2 + 1] else 0f
                                out[o + 8] = boneA
                                out[o + 9] = weightA
                                out[o + 10] = boneB
                                out[o + 11] = weightB
                            }

                            // Assign left/right boot triangles atomically so boots follow shin rigidly without tearing
                            if (enableHeroRig && isBootMat) {
                                var t = 0
                                while (t + 2 < vertTotal) {
                                    val midX = (preX[t] + preX[t + 1] + preX[t + 2]) / 3f
                                    val bootBone = if (midX < -0.02f) HeroAnimator.BONE_R_LEG.toFloat() else HeroAnimator.BONE_L_LEG.toFloat()
                                    for (j in 0..2) {
                                        val o = (t + j) * FLOATS_PER_VERTEX
                                        out[o + 8] = bootBone
                                        out[o + 9] = 1f
                                        out[o + 10] = bootBone
                                        out[o + 11] = 0f
                                    }
                                    t += 3
                                }
                            }

                            rawParts.add(RawPart(out, texId, color))
                        }
                    }
                }

                node.optJSONArray("children")?.let { ch ->
                    for (ci in 0 until ch.length()) {
                        traverseNode(ch.getInt(ci), world, effectiveTag)
                    }
                }
            }

            val rootIdentity = FloatArray(16)
            Matrix.setIdentityM(rootIdentity, 0)
            val sceneIdx = rootJson.optInt("scene", 0)
            val scenes = rootJson.optJSONArray("scenes")
            if (scenes != null && sceneIdx in 0 until scenes.length()) {
                val rootNodes = scenes.getJSONObject(sceneIdx).optJSONArray("nodes")
                if (rootNodes != null) {
                    for (i in 0 until rootNodes.length()) {
                        traverseNode(rootNodes.getInt(i), rootIdentity, "")
                    }
                }
            }

            if (rawParts.isEmpty() || !minY.isFinite() || !maxY.isFinite()) return null

            val rawH = (maxY - minY).coerceAtLeast(0.001f)
            val scale = if (preserveOrigin) 1f else targetHeight / rawH
            val cx = if (preserveOrigin) 0f else (minX + maxX) * 0.5f
            val cy = if (preserveOrigin) 0f else minY
            val cz = if (preserveOrigin) 0f else (minZ + maxZ) * 0.5f

            val gpuParts = ArrayList<Part>(rawParts.size)
            for (rp in rawParts) {
                val data = rp.verts
                val vCount = data.size / FLOATS_PER_VERTEX
                for (i in 0 until vCount) {
                    val o = i * FLOATS_PER_VERTEX
                    data[o] = (data[o] - cx) * scale
                    data[o + 1] = (data[o + 1] - cy) * scale
                    data[o + 2] = (data[o + 2] - cz) * scale
                }
                val vboIds = IntArray(1)
                GLES20.glGenBuffers(1, vboIds, 0)
                val vboId = vboIds[0]
                val nativeBuf = ByteBuffer.allocateDirect(data.size * 4)
                    .order(ByteOrder.nativeOrder())
                    .asFloatBuffer()
                    .apply { put(data); position(0) }
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
                GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.size * 4, nativeBuf, GLES20.GL_STATIC_DRAW)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)

                gpuParts.add(Part(vboId, vCount, rp.texId, rp.color))
            }

            fun norm(px: Float, py: Float, pz: Float) = floatArrayOf(
                (px - cx) * scale,
                (py - cy) * scale,
                (pz - cz) * scale
            )

            val wm = wolfPivotMatrix
            fun normWolf(rx: Float, ry: Float, rz: Float): FloatArray {
                if (wm == null) return norm(rx, ry, rz)
                val pIn = floatArrayOf(rx, ry, rz, 1f)
                val pOut = FloatArray(4)
                Matrix.multiplyMV(pOut, 0, wm, 0, pIn, 0)
                return norm(pOut[0], pOut[1], pOut[2])
            }

            val bonePivots = if (enableWolfRig) {
                arrayOf(
                    normWolf(0f, 82.0f, -8.0f),        // 0 Hips / Belt
                    normWolf(0f, 90.0f, -4.0f),        // 1 Spine / Chest
                    normWolf(-6.0f, 118.0f, 28.0f),    // 2 Head / Neck / Snout / Eyes
                    normWolf(-28.0f, 121.0f, -24.0f),  // 3 RightArm shoulder
                    normWolf(-36.0f, 111.0f, -34.0f),  // 4 RightForeArm elbow -> wristguard_right & claw
                    normWolf(22.0f, 119.0f, 11.0f),    // 5 LeftArm shoulder -> armbelt & needles
                    normWolf(35.5f, 92.0f, 15.0f),     // 6 LeftForeArm elbow -> wristguard_left & claw
                    normWolf(-14.6f, 65.0f, -25.9f),   // 7 RightUpLeg hip socket
                    normWolf(-14.5f, 36.0f, -35.0f),   // 8 RightLeg digitigrade knee
                    normWolf(15.7f, 65.0f, 4.0f),      // 9 LeftUpLeg hip socket
                    normWolf(16.0f, 34.0f, 7.0f),      // 10 LeftLeg digitigrade knee
                    normWolf(5.5f, 76.0f, -26.0f),     // 11 Tail root
                    normWolf(7.0f, 66.0f, -40.0f)      // 12 Tail tip
                )
            } else if (enableNpcRig) {
                when (npcRigVariant) {
                    1 -> arrayOf( // Spiky-haired Anime Swordsman (Mixamo T-pose)
                        norm(0.0000f, 0.5345f, 0.0000f),   // 0 Hips
                        norm(0.0000f, 0.6423f, 0.0000f),   // 1 Spine
                        norm(0.0010f, 0.8792f, 0.0171f),   // 2 Head
                        norm(-0.0930f, 0.7796f, -0.0054f), // 3 RightArm (-X)
                        norm(-0.2292f, 0.7796f, -0.0054f), // 4 RightForeArm (-X)
                        norm(0.0964f, 0.7783f, -0.0011f),  // 5 LeftArm (+X)
                        norm(0.2319f, 0.7783f, -0.0011f),  // 6 LeftForeArm (+X)
                        norm(-0.0531f, 0.5029f, -0.0022f), // 7 RightUpLeg (-X)
                        norm(-0.0531f, 0.2956f, -0.0022f), // 8 RightLeg (-X)
                        norm(0.0504f, 0.5030f, -0.0022f),  // 9 LeftUpLeg (+X)
                        norm(0.0504f, 0.2921f, -0.0022f),  // 10 LeftLeg (+X)
                        norm(0.0000f, 0.5345f, 0.0000f),   // 11 Unused
                        norm(0.0000f, 0.5345f, 0.0000f)    // 12 Unused
                    )
                    2 -> arrayOf( // Japanese High School Boy (Rigify A-pose, exact vertex seams)
                        norm(-0.0209f, 0.9158f, 0.0026f),  // 0 Hips
                        norm(-0.0091f, 1.0347f, -0.0230f), // 1 Spine
                        norm(-0.0019f, 1.4846f, -0.0511f), // 2 Head
                        norm(-0.1651f, 1.3355f, -0.0563f), // 3 RightArm (-X)
                        norm(-0.3136f, 1.1924f, -0.0486f), // 4 RightForeArm (-X)
                        norm(0.1500f, 1.3295f, -0.0648f),  // 5 LeftArm (+X)
                        norm(0.3057f, 1.2004f, -0.0522f),  // 6 LeftForeArm (+X)
                        norm(-0.0656f, 0.8844f, 0.0099f),  // 7 RightUpLeg (-X)
                        norm(-0.0782f, 0.6058f, -0.0209f), // 8 RightLeg (-X)
                        norm(0.0473f, 0.8646f, -0.0182f),  // 9 LeftUpLeg (+X)
                        norm(0.0716f, 0.6102f, -0.0312f),  // 10 LeftLeg (+X)
                        norm(-0.0209f, 0.9158f, 0.0026f),  // 11 Unused
                        norm(-0.0209f, 0.9158f, 0.0026f)   // 12 Unused
                    )
                    3 -> arrayOf( // Armored Goblin Warrior (A-pose, facing +Z)
                        norm(0.000f, 0.430f, 0.000f),   // 0 Hips
                        norm(0.000f, 0.505f, 0.000f),   // 1 Spine
                        norm(0.000f, 0.690f, 0.015f),   // 2 Head
                        norm(-0.145f, 0.590f, -0.025f), // 3 RightArm (-X)
                        norm(-0.245f, 0.530f, -0.035f), // 4 RightForeArm (-X)
                        norm(0.145f, 0.590f, -0.025f),  // 5 LeftArm (+X)
                        norm(0.245f, 0.530f, -0.035f),  // 6 LeftForeArm (+X)
                        norm(-0.085f, 0.400f, 0.000f),  // 7 RightUpLeg (-X)
                        norm(-0.095f, 0.210f, 0.000f),  // 8 RightLeg (-X)
                        norm(0.085f, 0.400f, 0.000f),   // 9 LeftUpLeg (+X)
                        norm(0.095f, 0.210f, 0.000f),   // 10 LeftLeg (+X)
                        norm(0.000f, 0.430f, 0.000f),   // 11 Unused
                        norm(0.000f, 0.430f, 0.000f)    // 12 Unused
                    )
                    4 -> arrayOf( // LOTR Cave Troll (wide A-pose, facing +Z)
                        norm(0.000f, 2.150f, -0.050f),  // 0 Hips
                        norm(0.000f, 3.050f, -0.100f),  // 1 Spine
                        norm(0.000f, 4.300f, 0.450f),   // 2 Head
                        norm(-1.350f, 4.050f, -0.180f), // 3 RightArm (-X)
                        norm(-2.650f, 3.350f, -0.200f), // 4 RightForeArm (-X)
                        norm(1.350f, 4.050f, -0.180f),  // 5 LeftArm (+X)
                        norm(2.650f, 3.350f, -0.200f),  // 6 LeftForeArm (+X)
                        norm(-0.680f, 2.050f, 0.000f),  // 7 RightUpLeg (-X)
                        norm(-0.700f, 1.150f, 0.020f),  // 8 RightLeg (-X)
                        norm(0.680f, 2.050f, 0.000f),   // 9 LeftUpLeg (+X)
                        norm(0.700f, 1.150f, 0.020f),   // 10 LeftLeg (+X)
                        norm(0.000f, 2.150f, -0.050f),  // 11 Unused
                        norm(0.000f, 2.150f, -0.050f)   // 12 Unused
                    )
                    5 -> arrayOf( // Ice Monster (sculpted biped with raised right ice-crystal arm, facing +Z)
                        norm(0.038f, -0.015f, 0.075f),  // 0 Hips
                        norm(0.032f, 0.060f, 0.065f),   // 1 Spine
                        norm(0.000f, 0.185f, 0.085f),   // 2 Head
                        norm(-0.105f, 0.155f, 0.030f),  // 3 RightArm (-X)
                        norm(-0.165f, 0.215f, 0.025f),  // 4 RightForeArm (-X)
                        norm(0.115f, 0.155f, 0.025f),   // 5 LeftArm (+X)
                        norm(0.165f, 0.125f, -0.040f),  // 6 LeftForeArm (+X)
                        norm(-0.035f, -0.030f, 0.075f), // 7 RightUpLeg (-X)
                        norm(-0.042f, -0.155f, 0.078f), // 8 RightLeg (-X)
                        norm(0.105f, -0.030f, 0.068f),  // 9 LeftUpLeg (+X)
                        norm(0.115f, -0.155f, 0.070f),  // 10 LeftLeg (+X)
                        norm(0.038f, -0.015f, 0.075f),  // 11 Unused
                        norm(0.038f, -0.015f, 0.075f)   // 12 Unused
                    )
                    6 -> arrayOf( // Vulkaros the Emberforged Juggernaut (straightened +Z, 11-bone Mixamo zombie rig)
                        norm(0.000f, 0.790f, 0.070f),   // 0 Hips
                        norm(0.000f, 1.000f, 0.065f),   // 1 Spine
                        norm(0.000f, 1.560f, 0.035f),   // 2 Head
                        norm(-0.440f, 1.410f, -0.020f), // 3 RightArm (-X)
                        norm(-0.560f, 1.015f, 0.000f),  // 4 RightForeArm (-X)
                        norm(0.455f, 1.400f, -0.020f),  // 5 LeftArm (+X)
                        norm(0.555f, 1.015f, 0.000f),   // 6 LeftForeArm (+X)
                        norm(-0.195f, 0.740f, 0.065f),  // 7 RightUpLeg (-X)
                        norm(-0.270f, 0.390f, 0.035f),  // 8 RightLeg (-X)
                        norm(0.195f, 0.740f, 0.065f),   // 9 LeftUpLeg (+X)
                        norm(0.250f, 0.390f, 0.030f),   // 10 LeftLeg (+X)
                        norm(0.000f, 0.790f, 0.070f),   // 11 Unused
                        norm(0.000f, 0.790f, 0.070f)    // 12 Unused
                    )
                    7 -> arrayOf( // Stone Golem (rotated +90Y, X left/right ±0.49, Y -0.48..+0.51, Z front/back ±0.24)
                        norm(0.000f, -0.085f, 0.000f),  // 0 Hips
                        norm(0.000f, 0.065f, 0.000f),   // 1 Spine
                        norm(0.000f, 0.320f, 0.015f),   // 2 Head
                        norm(-0.265f, 0.255f, 0.000f),  // 3 RightArm (-X)
                        norm(-0.355f, 0.035f, 0.000f),  // 4 RightForeArm (-X)
                        norm(0.265f, 0.255f, 0.000f),   // 5 LeftArm (+X)
                        norm(0.355f, 0.035f, 0.000f),   // 6 LeftForeArm (+X)
                        norm(-0.185f, -0.115f, 0.000f), // 7 RightUpLeg (-X)
                        norm(-0.215f, -0.305f, 0.000f), // 8 RightLeg (-X)
                        norm(0.185f, -0.115f, 0.000f),  // 9 LeftUpLeg (+X)
                        norm(0.215f, -0.305f, 0.000f),  // 10 LeftLeg (+X)
                        norm(0.000f, -0.085f, 0.000f),  // 11 Unused
                        norm(0.000f, -0.085f, 0.000f)   // 12 Unused
                    )
                    8 -> arrayOf( // Rune Golem (pure T-pose, X[-0.774,+0.774], Y[-0.500,+0.500])
                        norm(0.000f, -0.075f, 0.000f),  // 0 Hips
                        norm(0.000f, 0.100f, 0.000f),   // 1 Spine
                        norm(0.000f, 0.370f, 0.000f),   // 2 Head
                        norm(-0.210f, 0.300f, 0.000f),  // 3 RightArm (-X)
                        norm(-0.450f, 0.300f, 0.000f),  // 4 RightForeArm (-X)
                        norm(0.210f, 0.300f, 0.000f),   // 5 LeftArm (+X)
                        norm(0.450f, 0.300f, 0.000f),   // 6 LeftForeArm (+X)
                        norm(-0.145f, -0.100f, 0.000f), // 7 RightUpLeg (-X)
                        norm(-0.165f, -0.285f, 0.000f), // 8 RightLeg (-X)
                        norm(0.145f, -0.100f, 0.000f),  // 9 LeftUpLeg (+X)
                        norm(0.165f, -0.285f, 0.000f),  // 10 LeftLeg (+X)
                        norm(0.000f, -0.075f, 0.000f),  // 11 Unused
                        norm(0.000f, -0.075f, 0.000f)   // 12 Unused
                    )
                    9 -> arrayOf( // Stone Plant Golem (wide A-pose, X[-0.495,+0.496], Y[-0.496,+0.496])
                        norm(0.000f, -0.100f, 0.000f),  // 0 Hips
                        norm(0.000f, 0.080f, 0.000f),   // 1 Spine
                        norm(0.000f, 0.315f, -0.015f),  // 2 Head
                        norm(-0.215f, 0.255f, 0.000f),  // 3 RightArm (-X)
                        norm(-0.345f, 0.045f, 0.000f),  // 4 RightForeArm (-X)
                        norm(0.215f, 0.255f, 0.000f),   // 5 LeftArm (+X)
                        norm(0.345f, 0.045f, 0.000f),   // 6 LeftForeArm (+X)
                        norm(-0.150f, -0.130f, 0.000f), // 7 RightUpLeg (-X)
                        norm(-0.165f, -0.305f, 0.000f), // 8 RightLeg (-X)
                        norm(0.150f, -0.130f, 0.000f),  // 9 LeftUpLeg (+X)
                        norm(0.165f, -0.305f, 0.000f),  // 10 LeftLeg (+X)
                        norm(0.000f, -0.100f, 0.000f),  // 11 Unused
                        norm(0.000f, -0.100f, 0.000f)   // 12 Unused
                    )
                    10 -> arrayOf( // Ice Golem Boss (wide A-pose giant fists, X[-0.500,+0.500], Y[-0.487,+0.487])
                        norm(0.000f, -0.100f, 0.000f),  // 0 Hips
                        norm(0.000f, 0.075f, 0.000f),   // 1 Spine
                        norm(0.000f, 0.295f, 0.005f),   // 2 Head
                        norm(-0.210f, 0.235f, 0.000f),  // 3 RightArm (-X)
                        norm(-0.345f, 0.030f, 0.000f),  // 4 RightForeArm (-X)
                        norm(0.210f, 0.235f, 0.000f),   // 5 LeftArm (+X)
                        norm(0.345f, 0.030f, 0.000f),   // 6 LeftForeArm (+X)
                        norm(-0.150f, -0.130f, 0.000f), // 7 RightUpLeg (-X)
                        norm(-0.175f, -0.295f, 0.000f), // 8 RightLeg (-X)
                        norm(0.150f, -0.130f, 0.000f),  // 9 LeftUpLeg (+X)
                        norm(0.175f, -0.295f, 0.000f),  // 10 LeftLeg (+X)
                        norm(0.000f, -0.100f, 0.000f),  // 11 Unused
                        norm(0.000f, -0.100f, 0.000f)   // 12 Unused
                    )
                    11 -> arrayOf( // Magma Golem (heavy pauldron A-pose, X[-0.483,+0.483], Y[-0.500,+0.500])
                        norm(0.000f, -0.100f, 0.020f),  // 0 Hips
                        norm(0.000f, 0.085f, 0.025f),   // 1 Spine
                        norm(0.000f, 0.315f, 0.005f),   // 2 Head
                        norm(-0.215f, 0.270f, 0.020f),  // 3 RightArm (-X)
                        norm(-0.335f, 0.055f, 0.020f),  // 4 RightForeArm (-X)
                        norm(0.215f, 0.270f, 0.020f),   // 5 LeftArm (+X)
                        norm(0.335f, 0.055f, 0.020f),   // 6 LeftForeArm (+X)
                        norm(-0.155f, -0.130f, 0.025f), // 7 RightUpLeg (-X)
                        norm(-0.175f, -0.295f, 0.025f), // 8 RightLeg (-X)
                        norm(0.155f, -0.130f, 0.025f),  // 9 LeftUpLeg (+X)
                        norm(0.175f, -0.295f, 0.025f),  // 10 LeftLeg (+X)
                        norm(0.000f, -0.100f, 0.020f),  // 11 Unused
                        norm(0.000f, -0.100f, 0.020f)   // 12 Unused
                    )
                    else -> arrayOf( // Anime Boy Adventurer (Mixamo T-pose)
                        norm(0.0000f, 0.5521f, 0.0000f),   // 0 Hips
                        norm(0.0000f, 0.6582f, 0.0000f),   // 1 Spine
                        norm(-0.0008f, 0.8593f, 0.0182f),  // 2 Head
                        norm(-0.0849f, 0.7685f, 0.0000f),  // 3 RightArm (-X)
                        norm(-0.2217f, 0.7685f, 0.0000f),  // 4 RightForeArm (-X)
                        norm(0.0896f, 0.7733f, -0.0021f),  // 5 LeftArm (+X)
                        norm(0.2234f, 0.7733f, -0.0021f),  // 6 LeftForeArm (+X)
                        norm(-0.0525f, 0.5215f, -0.0031f), // 7 RightUpLeg (-X)
                        norm(-0.0525f, 0.3092f, -0.0031f), // 8 RightLeg (-X)
                        norm(0.0536f, 0.5222f, -0.0031f),  // 9 LeftUpLeg (+X)
                        norm(0.0536f, 0.3070f, -0.0031f),  // 10 LeftLeg (+X)
                        norm(0.0000f, 0.5521f, 0.0000f),   // 11 Unused
                        norm(0.0000f, 0.5521f, 0.0000f)    // 12 Unused
                    )
                }
            } else {
                arrayOf(
                    norm(0f, RAW_HIPS_Y, 0.25f),                     // 0 Hips
                    norm(0f, RAW_SPINE_Y, 0.15f),                    // 1 Spine
                    norm(0f, RAW_HEAD_Y, 0.20f),                     // 2 Head
                    norm(-RAW_SHOULDER_X, RAW_SHOULDER_Y, -0.15f),   // 3 RightArm (-X)
                    norm(-RAW_ELBOW_X, RAW_ELBOW_Y, -0.35f),         // 4 RightForeArm (-X)
                    norm(RAW_SHOULDER_X, RAW_SHOULDER_Y, -0.15f),    // 5 LeftArm (+X)
                    norm(RAW_ELBOW_X, RAW_ELBOW_Y, -0.35f),          // 6 LeftForeArm (+X)
                    norm(-RAW_HIP_X, RAW_UPLEG_Y, 0.20f),            // 7 RightUpLeg (-X)
                    norm(-RAW_HIP_X, RAW_KNEE_Y, 0.15f),             // 8 RightLeg (-X)
                    norm(RAW_HIP_X, RAW_UPLEG_Y, 0.20f),             // 9 LeftUpLeg (+X)
                    norm(RAW_HIP_X, RAW_KNEE_Y, 0.15f),              // 10 LeftLeg (+X)
                    norm(0f, RAW_HIPS_Y, 0f),                        // 11 Unused Tail root
                    norm(0f, RAW_HIPS_Y, 0f)                         // 12 Unused Tail tip
                )
            }

            return GlbModel(
                parts = gpuParts,
                height = targetHeight,
                bonePivots = bonePivots,
                rHandPos = norm(-RAW_HAND_X, RAW_HAND_Y, -0.15f),
                lHandPos = norm(RAW_HAND_X, RAW_HAND_Y, -0.15f),
                rAnklePos = if (enableWolfRig) normWolf(-39.0f, 0.5f, -36.8f) else norm(-RAW_HIP_X, RAW_ANKLE_Y, 0.25f),
                lAnklePos = if (enableWolfRig) normWolf(28.4f, 0.5f, 45.2f) else norm(RAW_HIP_X, RAW_ANKLE_Y, 0.25f)
            )
        }

        private fun linearToSrgb(c: Float): Float {
            return c.coerceIn(0f, 1f).toDouble().pow(1.0 / 2.2).toFloat().coerceIn(0f, 1f)
        }

        private fun quatToMatrix(x: Float, y: Float, z: Float, w: Float): FloatArray {
            val xx = x * x; val yy = y * y; val zz = z * z
            val xy = x * y; val xz = x * z; val yz = y * z
            val wx = w * x; val wy = w * y; val wz = w * z
            return floatArrayOf(
                1f - 2f * (yy + zz), 2f * (xy + wz), 2f * (xz - wy), 0f,
                2f * (xy - wz), 1f - 2f * (xx + zz), 2f * (yz + wx), 0f,
                2f * (xz + wy), 2f * (yz - wx), 1f - 2f * (xx + yy), 0f,
                0f, 0f, 0f, 1f
            )
        }

        private fun uploadPngBytes(bytes: ByteArray, offset: Int, length: Int, maxDim: Int, repeat: Boolean): Int {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, offset, length, bounds)
            var sampleSize = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > maxDim * 2) sampleSize *= 2

            val opts = BitmapFactory.Options().apply {
                inScaled = false
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = BitmapFactory.decodeByteArray(bytes, offset, length, opts) ?: return 0
            val bmp = if (maxOf(raw.width, raw.height) > maxDim) {
                val sc = maxDim.toFloat() / maxOf(raw.width, raw.height).toFloat()
                Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * sc).toInt().coerceAtLeast(1),
                    (raw.height * sc).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== raw) raw.recycle() }
            } else raw

            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            val texId = ids[0]
            val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            bmp.recycle()
            return texId
        }
    }

    fun draw(
        aPos: Int,
        aNormal: Int,
        aUv: Int,
        aLimbInfo: Int,
        uHasTexture: Int,
        uBaseColor: Int,
        uTexture: Int
    ) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(uTexture, 0)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glEnableVertexAttribArray(aUv)
        if (aLimbInfo >= 0) GLES20.glEnableVertexAttribArray(aLimbInfo)

        for (part in parts) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, part.vboId)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 0)
            GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, 12)
            GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, 24)
            if (aLimbInfo >= 0) {
                GLES20.glVertexAttribPointer(aLimbInfo, 4, GLES20.GL_FLOAT, false, STRIDE_BYTES, 32)
            }
            if (part.textureId != 0) {
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, part.textureId)
                GLES20.glUniform1f(uHasTexture, 1f)
            } else {
                GLES20.glUniform1f(uHasTexture, 0f)
            }
            GLES20.glUniform3f(uBaseColor, part.baseColor[0], part.baseColor[1], part.baseColor[2])
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, part.vertexCount)
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNormal)
        GLES20.glDisableVertexAttribArray(aUv)
        if (aLimbInfo >= 0) GLES20.glDisableVertexAttribArray(aLimbInfo)
    }
}
