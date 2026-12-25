package com.example.engine3d

import android.content.Context
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Plays pre-baked 13-bone affine skinning matrices extracted directly from
 * european_dragon.glb's artist-authored Rigify animations (idle, walk, run, fly).
 * Output uploads straight into GLB shader uBones[0..12].
 */
class DragonAnimator private constructor(
    private val boneCount: Int,
    private val clips: Map<String, Clip>
) {
    class Clip(
        val duration: Float,
        val frameCount: Int,
        val loop: Boolean,
        // Packed [frame * boneCount * 12]: column-major 3x4 affine matrices
        val frames: FloatArray
    )

    val boneMatricesFlat = FloatArray(GlbModel.MAX_SHADER_BONES * 16).apply {
        for (i in 0 until GlbModel.MAX_SHADER_BONES) {
            Matrix.setIdentityM(this, i * 16)
        }
    }

    fun getDuration(name: String): Float = clips[name]?.duration ?: 1f

    /** Evaluates the requested clip at [timeSec] into [boneMatricesFlat]. */
    fun sample(clipName: String, timeSec: Float) {
        val clip = clips[clipName] ?: clips["idle"] ?: return
        if (clip.frameCount <= 0 || clip.duration <= 0.0001f) return

        val t = if (clip.loop) {
            val m = timeSec % clip.duration
            if (m < 0f) m + clip.duration else m
        } else {
            timeSec.coerceIn(0f, clip.duration)
        }

        val fPos = (t / clip.duration) * (clip.frameCount - 1)
        val f0 = fPos.toInt().coerceIn(0, clip.frameCount - 1)
        val f1 = (f0 + 1).coerceAtMost(clip.frameCount - 1)
        val alpha = (fPos - f0).coerceIn(0f, 1f)
        val invA = 1f - alpha

        val stride = boneCount * 12
        val base0 = f0 * stride
        val base1 = f1 * stride
        val data = clip.frames
        val out = boneMatricesFlat

        val n = boneCount.coerceAtMost(GlbModel.MAX_SHADER_BONES)
        for (b in 0 until n) {
            val i0 = base0 + b * 12
            val i1 = base1 + b * 12
            val o = b * 16

            out[o + 0] = data[i0 + 0] * invA + data[i1 + 0] * alpha
            out[o + 1] = data[i0 + 1] * invA + data[i1 + 1] * alpha
            out[o + 2] = data[i0 + 2] * invA + data[i1 + 2] * alpha
            out[o + 3] = 0f

            out[o + 4] = data[i0 + 3] * invA + data[i1 + 3] * alpha
            out[o + 5] = data[i0 + 4] * invA + data[i1 + 4] * alpha
            out[o + 6] = data[i0 + 5] * invA + data[i1 + 5] * alpha
            out[o + 7] = 0f

            out[o + 8] = data[i0 + 6] * invA + data[i1 + 6] * alpha
            out[o + 9] = data[i0 + 7] * invA + data[i1 + 7] * alpha
            out[o + 10] = data[i0 + 8] * invA + data[i1 + 8] * alpha
            out[o + 11] = 0f

            out[o + 12] = data[i0 + 9] * invA + data[i1 + 9] * alpha
            out[o + 13] = data[i0 + 10] * invA + data[i1 + 10] * alpha
            out[o + 14] = data[i0 + 11] * invA + data[i1 + 11] * alpha
            out[o + 15] = 1f
        }
    }

    companion object {
        fun loadFromAssets(context: Context, assetPath: String): DragonAnimator? {
            val bytes = try {
                context.assets.open(assetPath).use { it.readBytes() }
            } catch (_: Exception) {
                return null
            }
            if (bytes.size < 16) return null
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            if (buf.get().toInt().toChar() != 'D' ||
                buf.get().toInt().toChar() != 'R' ||
                buf.get().toInt().toChar() != 'G' ||
                buf.get().toInt().toChar() != 'N'
            ) return null

            val version = buf.int
            if (version != 1) return null
            val boneCount = buf.int
            val clipCount = buf.int
            val clips = HashMap<String, Clip>(clipCount)

            for (c in 0 until clipCount) {
                val nameLen = buf.get().toInt() and 0xFF
                val nameBytes = ByteArray(nameLen)
                buf.get(nameBytes)
                val name = String(nameBytes, Charsets.UTF_8)
                val duration = buf.float
                val frameCount = buf.int
                val loop = buf.get().toInt() != 0
                val totalFloats = frameCount * boneCount * 12
                val frames = FloatArray(totalFloats)
                for (i in 0 until totalFloats) {
                    frames[i] = buf.float
                }
                clips[name] = Clip(duration, frameCount, loop, frames)
            }
            return DragonAnimator(boneCount, clips)
        }
    }
}
