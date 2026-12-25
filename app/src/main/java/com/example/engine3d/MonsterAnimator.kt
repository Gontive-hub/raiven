package com.example.engine3d

import android.content.Context
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.acos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Lightweight Mixamo motion-capture animation player for humanoid monsters
 * (loaded from assets/animations/monster_anims.bin in HMOC v1 format).
 */
class MonsterAnimator private constructor(
    private val clips: Map<String, Clip>
) {
    class Clip(
        val name: String,
        val duration: Float,
        val frameCount: Int,
        val looping: Boolean,
        val hipDy: FloatArray,
        val quats: FloatArray
    )

    private val scratchQuats = FloatArray(BONE_COUNT * 4)

    fun getDuration(clipName: String): Float = clips[clipName]?.duration ?: 1f

    /**
     * Samples a clip at [timeSec] into [outRotMats] (11 column-major 4x4 rotation matrices).
     * Returns normalized vertical hip bob.
     */
    fun sampleRotMatrices(clipName: String, timeSec: Float, outRotMats: FloatArray): Float {
        val clip = clips[clipName] ?: clips.values.first()
        val maxIdx = clip.frameCount - 1
        val safeT = if (clip.looping) {
            val d = clip.duration.coerceAtLeast(0.01f)
            ((timeSec % d) + d) % d
        } else {
            timeSec.coerceIn(0f, clip.duration)
        }

        val hipDy: Float
        if (maxIdx <= 0) {
            System.arraycopy(clip.quats, 0, scratchQuats, 0, BONE_COUNT * 4)
            hipDy = clip.hipDy[0]
        } else {
            val norm = if (clip.duration > 0.001f) (safeT / clip.duration).coerceIn(0f, 1f) else 0f
            val fPos = norm * maxIdx
            val i0 = fPos.toInt().coerceIn(0, maxIdx)
            val i1 = (i0 + 1).coerceAtMost(maxIdx)
            val frac = fPos - i0
            val base0 = i0 * BONE_COUNT * 4
            val base1 = i1 * BONE_COUNT * 4
            for (b in 0 until BONE_COUNT) {
                val bo = b * 4
                val o0 = base0 + bo
                val o1 = base1 + bo
                slerpQuat(
                    clip.quats[o0], clip.quats[o0 + 1], clip.quats[o0 + 2], clip.quats[o0 + 3],
                    clip.quats[o1], clip.quats[o1 + 1], clip.quats[o1 + 2], clip.quats[o1 + 3],
                    frac,
                    scratchQuats, bo
                )
            }
            hipDy = clip.hipDy[i0] + (clip.hipDy[i1] - clip.hipDy[i0]) * frac
        }

        for (b in 0 until BONE_COUNT) {
            val o = b * 4
            quatToMat4(
                scratchQuats[o], scratchQuats[o + 1], scratchQuats[o + 2], scratchQuats[o + 3],
                outRotMats, b * 16
            )
        }
        return hipDy
    }

    private fun slerpQuat(
        ax: Float, ay: Float, az: Float, aw: Float,
        bxIn: Float, byIn: Float, bzIn: Float, bwIn: Float,
        t: Float,
        out: FloatArray,
        outOffset: Int
    ) {
        var bx = bxIn; var by = byIn; var bz = bzIn; var bw = bwIn
        var dot = ax * bx + ay * by + az * bz + aw * bw
        if (dot < 0f) {
            dot = -dot
            bx = -bx; by = -by; bz = -bz; bw = -bw
        }
        val rx: Float; val ry: Float; val rz: Float; val rw: Float
        if (dot > 0.9995f) {
            rx = ax + (bx - ax) * t
            ry = ay + (by - ay) * t
            rz = az + (bz - az) * t
            rw = aw + (bw - aw) * t
        } else {
            val theta = acos(dot.coerceIn(-1f, 1f))
            val sinTheta = sin(theta)
            val s0 = sin((1f - t) * theta) / sinTheta
            val s1 = sin(t * theta) / sinTheta
            rx = ax * s0 + bx * s1
            ry = ay * s0 + by * s1
            rz = az * s0 + bz * s1
            rw = aw * s0 + bw * s1
        }
        val invLen = 1f / sqrt(rx * rx + ry * ry + rz * rz + rw * rw).coerceAtLeast(0.0001f)
        out[outOffset] = rx * invLen
        out[outOffset + 1] = ry * invLen
        out[outOffset + 2] = rz * invLen
        out[outOffset + 3] = rw * invLen
    }

    private fun quatToMat4(qx: Float, qy: Float, qz: Float, qw: Float, out: FloatArray, off: Int) {
        val xx = qx * qx; val yy = qy * qy; val zz = qz * qz
        val xy = qx * qy; val xz = qx * qz; val yz = qy * qz
        val wx = qw * qx; val wy = qw * qy; val wz = qw * qz
        out[off + 0] = 1f - 2f * (yy + zz)
        out[off + 1] = 2f * (xy + wz)
        out[off + 2] = 2f * (xz - wy)
        out[off + 3] = 0f
        out[off + 4] = 2f * (xy - wz)
        out[off + 5] = 1f - 2f * (xx + zz)
        out[off + 6] = 2f * (yz + wx)
        out[off + 7] = 0f
        out[off + 8] = 2f * (xz + wy)
        out[off + 9] = 2f * (yz - wx)
        out[off + 10] = 1f - 2f * (xx + yy)
        out[off + 11] = 0f
        out[off + 12] = 0f
        out[off + 13] = 0f
        out[off + 14] = 0f
        out[off + 15] = 1f
    }

    companion object {
        const val BONE_COUNT = 11
        const val BONE_HIPS = 0
        const val BONE_SPINE = 1
        const val BONE_HEAD = 2
        const val BONE_R_ARM = 3
        const val BONE_R_FOREARM = 4
        const val BONE_L_ARM = 5
        const val BONE_L_FOREARM = 6
        const val BONE_R_UPLEG = 7
        const val BONE_R_LEG = 8
        const val BONE_L_UPLEG = 9
        const val BONE_L_LEG = 10

        fun loadFromAssets(context: Context, assetPath: String): MonsterAnimator? {
            return try {
                val bytes = context.assets.open(assetPath).use { it.readBytes() }
                if (bytes.size < 10) return null
                val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                if (buf.get() != 'H'.code.toByte() ||
                    buf.get() != 'M'.code.toByte() ||
                    buf.get() != 'O'.code.toByte() ||
                    buf.get() != 'C'.code.toByte()
                ) return null

                val version = buf.short.toInt() and 0xFFFF
                val boneCount = buf.short.toInt() and 0xFFFF
                val clipCount = buf.short.toInt() and 0xFFFF
                if (version != 1 || boneCount != BONE_COUNT || clipCount <= 0) return null

                val map = HashMap<String, Clip>(clipCount)
                for (i in 0 until clipCount) {
                    val nameLen = buf.short.toInt() and 0xFFFF
                    val nameBytes = ByteArray(nameLen)
                    buf.get(nameBytes)
                    val name = String(nameBytes, Charsets.UTF_8)
                    val duration = buf.float
                    buf.float
                    val frameCount = buf.short.toInt() and 0xFFFF
                    val looping = buf.get().toInt() != 0
                    val hipDy = FloatArray(frameCount)
                    val quats = FloatArray(frameCount * BONE_COUNT * 4)
                    for (fi in 0 until frameCount) {
                        hipDy[fi] = buf.float
                        val base = fi * BONE_COUNT * 4
                        for (qIdx in 0 until BONE_COUNT * 4) {
                            quats[base + qIdx] = buf.float
                        }
                    }
                    map[name] = Clip(name, duration, frameCount, looping, hipDy, quats)
                }
                MonsterAnimator(map)
            } catch (_: Exception) {
                null
            }
        }
    }
}
