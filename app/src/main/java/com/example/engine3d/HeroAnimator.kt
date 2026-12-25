package com.example.engine3d

import android.content.Context
import com.example.game.HeroClass
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real-time Mixamo motion-capture animation player with smooth quaternion slerp blending,
 * hierarchical FK bone-palette generation (11 bones for OpenGL ES 2.0 LBS),
 * automatic foot grounding, and exact weapon/shield/wing socket matrices.
 */
class HeroAnimator private constructor(
    private val clips: Map<String, Clip>
) {
    class Clip(
        val name: String,
        val duration: Float,
        val frameCount: Int,
        val looping: Boolean,
        val hipDy: FloatArray,
        val quats: FloatArray // [frame * BONE_COUNT * 4] (qx, qy, qz, qw)
    )

    // Clip playback & crossfade state
    private var activeClipName = "idle"
    private var activeTime = 0f
    private var prevClipName = "idle"
    private var prevTime = 0f
    private var blendAlpha = 1f // 1.0 = fully active clip
    private var lastAttackAnim = 0f
    private var lastSpinAnim = 0f
    private var lastHitFlash = 0f
    private var comboIndex = 0
    private var activeOneShotDuration = 0f
    private var activeOneShotSpeed = 1f

    // Reusable per-frame scratch buffers (zero GC allocations during 60 FPS render!)
    private val prevQuats = FloatArray(BONE_COUNT * 4)
    private val curQuats = FloatArray(BONE_COUNT * 4)
    private val outQuats = FloatArray(BONE_COUNT * 4)
    private val rotMats = FloatArray(BONE_COUNT * 16)
    private val posedPivots = Array(BONE_COUNT) { FloatArray(3) }
    private val tmpVec = FloatArray(3)
    private val lAnklePosed = FloatArray(3)
    private val rAnklePosed = FloatArray(3)
    private val lHandPosed = FloatArray(3)
    private val rHandPosed = FloatArray(3)

    // Packed flat 11 * 16 skinning matrices for GPU uniform upload
    val boneMatricesFlat = FloatArray(BONE_COUNT * 16)
    val spineSocketMatrix = FloatArray(16)
    val rightHandSocketMatrix = FloatArray(16)
    val leftHandSocketMatrix = FloatArray(16)
    var slashArcProgress = -1f
        private set

    fun update(
        dt: Float,
        model: GlbModel,
        isMoving: Boolean,
        attackAnim: Float,
        spinAnim: Float,
        hitFlash: Float,
        isDead: Boolean,
        heroClass: HeroClass,
        isMounted: Boolean = false
    ) {
        val safeDt = dt.coerceIn(0f, 0.08f)

        // Detect rising edges of combat actions so we trigger crisp Mixamo one-shots!
        val attackStarted = attackAnim > 0.72f && attackAnim > lastAttackAnim + 0.15f
        val spinStarted = spinAnim > 0.72f && spinAnim > lastSpinAnim + 0.15f
        val hitStarted = hitFlash > 0.72f && hitFlash > lastHitFlash + 0.25f
        lastAttackAnim = attackAnim
        lastSpinAnim = spinAnim
        lastHitFlash = hitFlash

        val desiredClip: String
        var desiredSpeed = 1f
        var instantBlend = false

        when {
            isDead -> {
                desiredClip = "death"
                desiredSpeed = 1f
            }
            spinStarted -> {
                desiredClip = "powerup"
                desiredSpeed = 2.0f
                instantBlend = true
            }
            attackStarted -> {
                desiredClip = if (heroClass == HeroClass.FIGHTER) {
                    val c = when (comboIndex % 3) {
                        0 -> "slash1"
                        1 -> "slash2"
                        else -> "slash3"
                    }
                    comboIndex++
                    c
                } else {
                    "cast"
                }
                desiredSpeed = if (desiredClip == "slash3") 1.45f else 1.85f
                instantBlend = true
            }
            hitStarted && activeClipName !in ONE_SHOT_ATTACKS -> {
                desiredClip = "impact"
                desiredSpeed = 1.45f
                instantBlend = true
            }
            activeClipName in ONE_SHOT_ALL && !isActiveClipFinished() -> {
                // Allow moving to cancel late recovery tail of attack/impact/powerup cleanly
                val curClip = clips[activeClipName]
                val progress = if (curClip != null && curClip.duration > 0.01f) activeTime / curClip.duration else 1f
                if (isMoving && progress > 0.68f && activeClipName != "death") {
                    desiredClip = "run"
                } else {
                    desiredClip = activeClipName
                    desiredSpeed = activeOneShotSpeed
                }
            }
            isMoving -> {
                desiredClip = "run"
                desiredSpeed = 1.12f
            }
            else -> {
                desiredClip = "idle"
                desiredSpeed = 1f
            }
        }

        if (desiredClip != activeClipName || instantBlend) {
            if (clips.containsKey(desiredClip)) {
                prevClipName = activeClipName
                prevTime = activeTime
                activeClipName = desiredClip
                activeTime = 0f
                activeOneShotSpeed = desiredSpeed
                activeOneShotDuration = clips[desiredClip]?.duration ?: 1f
                blendAlpha = 0f
            }
        } else {
            activeOneShotSpeed = desiredSpeed
        }

        // Advance playback timers
        val curClip = clips[activeClipName] ?: clips.values.first()
        val prevClip = clips[prevClipName] ?: curClip
        activeTime += safeDt * activeOneShotSpeed
        if (curClip.looping) {
            activeTime %= curClip.duration.coerceAtLeast(0.01f)
        } else {
            activeTime = activeTime.coerceAtMost(curClip.duration)
        }

        prevTime += safeDt
        if (prevClip.looping) {
            prevTime %= prevClip.duration.coerceAtLeast(0.01f)
        } else {
            prevTime = prevTime.coerceAtMost(prevClip.duration)
        }

        val blendSpeed = if (activeClipName in ONE_SHOT_ATTACKS) 11f else 7.5f
        blendAlpha = (blendAlpha + safeDt * blendSpeed).coerceIn(0f, 1f)

        // Track glowing slash crescent window on active melee slashes (suppressed while mounted)
        slashArcProgress = if (!isMounted && heroClass == HeroClass.FIGHTER && activeClipName in MELEE_SLASHES) {
            val norm = (activeTime / curClip.duration.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            when (activeClipName) {
                "slash1" -> if (norm in 0.28f..0.62f) (norm - 0.28f) / 0.22f else -1f
                "slash2" -> if (norm in 0.25f..0.65f) (norm - 0.25f) / 0.24f else -1f
                else -> if (norm in 0.20f..0.66f) (norm - 0.20f) / 0.26f else -1f
            }
        } else {
            -1f
        }

        val hipDyNorm: Float
        if (isMounted) {
            hipDyNorm = 0f
            buildMountedPose(outQuats, isMoving, activeTime)
            for (b in 0 until BONE_COUNT) {
                val o = b * 4
                quatToMat4(outQuats[o], outQuats[o + 1], outQuats[o + 2], outQuats[o + 3], rotMats, b * 16)
            }
        } else {
            // Sample & smoothly slerp-blend all 11 bone quaternions + normalized hip bob
            val curHip = sampleClip(curClip, activeTime, curQuats)
            val prevHip = sampleClip(prevClip, prevTime, prevQuats)
            val smoothBlend = blendAlpha * blendAlpha * (3f - 2f * blendAlpha)
            hipDyNorm = prevHip + (curHip - prevHip) * smoothBlend

            for (b in 0 until BONE_COUNT) {
                val o = b * 4
                slerpQuat(
                    prevQuats[o], prevQuats[o + 1], prevQuats[o + 2], prevQuats[o + 3],
                    curQuats[o], curQuats[o + 1], curQuats[o + 2], curQuats[o + 3],
                    smoothBlend,
                    outQuats, o
                )
                quatToMat4(outQuats[o], outQuats[o + 1], outQuats[o + 2], outQuats[o + 3], rotMats, b * 16)
            }
        }

        // Hierarchical FK using the hero model's exact rest bone pivots
        val rest = model.bonePivots
        // 0: Hips root (when mounted, lock hips exactly at Y=0 so GameRenderer seats rider directly on saddle!)
        posedPivots[BONE_HIPS][0] = rest[BONE_HIPS][0]
        posedPivots[BONE_HIPS][1] = if (isMounted) 0f else rest[BONE_HIPS][1] + hipDyNorm * model.height * 0.85f
        posedPivots[BONE_HIPS][2] = rest[BONE_HIPS][2]

        for (b in 1 until BONE_COUNT) {
            val p = PARENT_BONE[b]
            val pOff = p * 16
            val dx = rest[b][0] - rest[p][0]
            val dy = rest[b][1] - rest[p][1]
            val dz = rest[b][2] - rest[p][2]
            rotateVec3(rotMats, pOff, dx, dy, dz, tmpVec)
            posedPivots[b][0] = posedPivots[p][0] + tmpVec[0]
            posedPivots[b][1] = posedPivots[p][1] + tmpVec[1]
            posedPivots[b][2] = posedPivots[p][2] + tmpVec[2]
        }

        if (!isMounted) {
            // Compute posed ankles & auto-ground lowest foot so hero never floats or sinks!
            val lAnkleOff = BONE_L_LEG * 16
            rotateVec3(
                rotMats, lAnkleOff,
                model.lAnklePos[0] - rest[BONE_L_LEG][0],
                model.lAnklePos[1] - rest[BONE_L_LEG][1],
                model.lAnklePos[2] - rest[BONE_L_LEG][2],
                lAnklePosed
            )
            val lFootY = posedPivots[BONE_L_LEG][1] + lAnklePosed[1]

            val rAnkleOff = BONE_R_LEG * 16
            rotateVec3(
                rotMats, rAnkleOff,
                model.rAnklePos[0] - rest[BONE_R_LEG][0],
                model.rAnklePos[1] - rest[BONE_R_LEG][1],
                model.rAnklePos[2] - rest[BONE_R_LEG][2],
                rAnklePosed
            )
            val rFootY = posedPivots[BONE_R_LEG][1] + rAnklePosed[1]

            // Apply automatic grounding on standing/running/combat clips (leave death grounded softly too)
            val groundShift = if (activeClipName == "death") {
                (-min(lFootY, rFootY)).coerceIn(-0.45f, 0.25f)
            } else {
                (-min(lFootY, rFootY)).coerceIn(-0.28f, 0.35f)
            }
            for (b in 0 until BONE_COUNT) {
                posedPivots[b][1] += groundShift
            }
        }

        // Build exact Linear Blend Skinning matrix per bone: S(b) = T(P_posed) * R_world * T(-P_rest)
        for (b in 0 until BONE_COUNT) {
            val mOff = b * 16
            val pr = rest[b]
            val pp = posedPivots[b]
            val r00 = rotMats[mOff]; val r01 = rotMats[mOff + 4]; val r02 = rotMats[mOff + 8]
            val r10 = rotMats[mOff + 1]; val r11 = rotMats[mOff + 5]; val r12 = rotMats[mOff + 9]
            val r20 = rotMats[mOff + 2]; val r21 = rotMats[mOff + 6]; val r22 = rotMats[mOff + 10]

            // Copy rotation columns
            System.arraycopy(rotMats, mOff, boneMatricesFlat, mOff, 16)
            // Translation = pp - R * pr
            boneMatricesFlat[mOff + 12] = pp[0] - (r00 * pr[0] + r01 * pr[1] + r02 * pr[2])
            boneMatricesFlat[mOff + 13] = pp[1] - (r10 * pr[0] + r11 * pr[1] + r12 * pr[2])
            boneMatricesFlat[mOff + 14] = pp[2] - (r20 * pr[0] + r21 * pr[1] + r22 * pr[2])
            boneMatricesFlat[mOff + 15] = 1f
        }

        // Build Spine socket matrix (for angel wings)
        System.arraycopy(rotMats, BONE_SPINE * 16, spineSocketMatrix, 0, 16)
        spineSocketMatrix[12] = posedPivots[BONE_SPINE][0]
        spineSocketMatrix[13] = posedPivots[BONE_SPINE][1]
        spineSocketMatrix[14] = posedPivots[BONE_SPINE][2]

        // Build Right Hand socket matrix (Sword / Bow / Staff) locked directly to animated RightForeArm!
        val rForeOff = BONE_R_FOREARM * 16
        rotateVec3(
            rotMats, rForeOff,
            model.rHandPos[0] - rest[BONE_R_FOREARM][0],
            model.rHandPos[1] - rest[BONE_R_FOREARM][1],
            model.rHandPos[2] - rest[BONE_R_FOREARM][2],
            rHandPosed
        )
        System.arraycopy(rotMats, rForeOff, rightHandSocketMatrix, 0, 16)
        rightHandSocketMatrix[12] = posedPivots[BONE_R_FOREARM][0] + rHandPosed[0]
        rightHandSocketMatrix[13] = posedPivots[BONE_R_FOREARM][1] + rHandPosed[1]
        rightHandSocketMatrix[14] = posedPivots[BONE_R_FOREARM][2] + rHandPosed[2]

        // Build Left Hand socket matrix (Shield) locked directly to animated LeftForeArm!
        val lForeOff = BONE_L_FOREARM * 16
        rotateVec3(
            rotMats, lForeOff,
            model.lHandPos[0] - rest[BONE_L_FOREARM][0],
            model.lHandPos[1] - rest[BONE_L_FOREARM][1],
            model.lHandPos[2] - rest[BONE_L_FOREARM][2],
            lHandPosed
        )
        System.arraycopy(rotMats, lForeOff, leftHandSocketMatrix, 0, 16)
        leftHandSocketMatrix[12] = posedPivots[BONE_L_FOREARM][0] + lHandPosed[0]
        leftHandSocketMatrix[13] = posedPivots[BONE_L_FOREARM][1] + lHandPosed[1]
        leftHandSocketMatrix[14] = posedPivots[BONE_L_FOREARM][2] + lHandPosed[2]
    }

    private fun isActiveClipFinished(): Boolean {
        val c = clips[activeClipName] ?: return true
        return !c.looping && activeTime >= c.duration - 0.005f
    }

    private fun sampleClip(clip: Clip, timeSec: Float, outQuats: FloatArray): Float {
        val maxIdx = clip.frameCount - 1
        if (maxIdx <= 0) {
            System.arraycopy(clip.quats, 0, outQuats, 0, BONE_COUNT * 4)
            return clip.hipDy[0]
        }
        val norm = if (clip.duration > 0.001f) (timeSec / clip.duration).coerceIn(0f, 1f) else 0f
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
                outQuats, bo
            )
        }
        return clip.hipDy[i0] + (clip.hipDy[i1] - clip.hipDy[i0]) * frac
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
        // OpenGL column-major 4x4 rotation matrix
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

    private fun buildMountedPose(out: FloatArray, isMoving: Boolean, phaseTime: Float) {
        val bounce = if (isMoving) sin(phaseTime * 11f) else sin(phaseTime * 2.2f) * 0.25f
        val spineLean = if (isMoving) 15f + bounce * 4f else 5f + bounce * 1.8f
        val headPitch = if (isMoving) 4f - bounce * 2f else 1f
        val swayZ = if (isMoving) sin(phaseTime * 5.5f) * 2.5f else 0f

        // Hips upright with tiny forward pitch
        setEulerYXZ(out, BONE_HIPS * 4, 0f, if (isMoving) 4f else 1f, swayZ * 0.5f)
        // Spine leaning into the gallop
        setEulerYXZ(out, BONE_SPINE * 4, 0f, spineLean, swayZ)
        // Head upright looking ahead over the horse
        setEulerYXZ(out, BONE_HEAD * 4, 0f, headPitch, 0f)

        // Right arm (-X): relaxed slightly out holding weapon upright at ready
        setEulerYXZ(out, BONE_R_ARM * 4, -8f, -26f + bounce * 3f, -18f)
        setEulerYXZ(out, BONE_R_FOREARM * 4, 14f, -72f + bounce * 4f, -8f)

        // Left arm (+X): forward holding reins / shield braced
        setEulerYXZ(out, BONE_L_ARM * 4, 10f, -42f + bounce * 2.5f, 14f)
        setEulerYXZ(out, BONE_L_FOREARM * 4, -20f, -86f + bounce * 2.5f, 10f)

        // Thighs spread outward around ±0.33m wide horse flanks and angled forward
        setEulerYXZ(out, BONE_R_UPLEG * 4, -44f, -52f, -12f)
        setEulerYXZ(out, BONE_L_UPLEG * 4, 44f, -52f, 12f)

        // Shins bent back/down cleanly along the flanks
        setEulerYXZ(out, BONE_R_LEG * 4, 0f, 26f, -10f)
        setEulerYXZ(out, BONE_L_LEG * 4, 0f, 26f, 10f)
    }

    /** Writes quaternion for world-space rotation R = Rz(zDeg) * Ry(yDeg) * Rx(xDeg). */
    private fun setEulerYXZ(out: FloatArray, off: Int, yDeg: Float, xDeg: Float, zDeg: Float) {
        val hx = Math.toRadians(xDeg * 0.5).toFloat()
        val hy = Math.toRadians(yDeg * 0.5).toFloat()
        val hz = Math.toRadians(zDeg * 0.5).toFloat()
        val sx = sin(hx); val cx = cos(hx)
        val sy = sin(hy); val cy = cos(hy)
        val sz = sin(hz); val cz = cos(hz)

        // qYX = qY * qX
        val qyxx = cy * sx
        val qyxy = sy * cx
        val qyxz = -sy * sx
        val qyxw = cy * cx

        // q = qZ * qYX
        val qx = cz * qyxx - sz * qyxy
        val qy = cz * qyxy + sz * qyxx
        val qz = cz * qyxz + sz * qyxw
        val qw = cz * qyxw - sz * qyxz

        val invLen = 1f / sqrt(qx * qx + qy * qy + qz * qz + qw * qw).coerceAtLeast(0.0001f)
        out[off + 0] = qx * invLen
        out[off + 1] = qy * invLen
        out[off + 2] = qz * invLen
        out[off + 3] = qw * invLen
    }

    private fun rotateVec3(m: FloatArray, off: Int, x: Float, y: Float, z: Float, out: FloatArray) {
        out[0] = m[off + 0] * x + m[off + 4] * y + m[off + 8] * z
        out[1] = m[off + 1] * x + m[off + 5] * y + m[off + 9] * z
        out[2] = m[off + 2] * x + m[off + 6] * y + m[off + 10] * z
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

        private val PARENT_BONE = intArrayOf(
            -1,            // 0 Hips
            BONE_HIPS,     // 1 Spine
            BONE_SPINE,    // 2 Head
            BONE_SPINE,    // 3 RightArm
            BONE_R_ARM,    // 4 RightForeArm
            BONE_SPINE,    // 5 LeftArm
            BONE_L_ARM,    // 6 LeftForeArm
            BONE_HIPS,     // 7 RightUpLeg
            BONE_R_UPLEG,  // 8 RightLeg
            BONE_HIPS,     // 9 LeftUpLeg
            BONE_L_UPLEG   // 10 LeftLeg
        )

        private val MELEE_SLASHES = setOf("slash1", "slash2", "slash3")
        private val ONE_SHOT_ATTACKS = setOf("slash1", "slash2", "slash3", "cast", "powerup")
        private val ONE_SHOT_ALL = setOf("slash1", "slash2", "slash3", "cast", "powerup", "impact", "death")

        fun loadFromAssets(context: Context, assetPath: String): HeroAnimator? {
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
                    buf.float // sampleRate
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
                HeroAnimator(map)
            } catch (_: Exception) {
                null
            }
        }
    }
}
