package com.example.ui.components.rig

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Mouvements animés (un par exercice). */
enum class Move(val prefersSideView: Boolean) {
    IDLE(false),
    SHOULDER_PRESS(false),
    LATERAL_RAISE(false),
    BICEP_CURL(false),
    TRICEP_EXTENSION(true),
    SQUAT(true),
    JUMPING_JACK(false),
    CALF_RAISE(true),
    PUSHUP(true),
    PULLUP(true),
    DIP(true),
    PLANK(true),
    ROW(true),
    LUNGE(true),
    BENCH_PRESS(true),
    DEADLIFT(true),
    HIP_THRUST(true),
    CRUNCH(true),
}

class RigParams(
    val female: Boolean,
    val age: Int,
    val heightCm: Int,
    val weightKg: Double,
    /** 0 = ectomorphe, 1 = mésomorphe, 2 = endomorphe */
    val morph: Int,
    /** 1 à 5 */
    val muscleStage: Int,
    val skin: Int,
    val outfit: Int,
    val shoeAccent: Int,
)

class SceneColors(
    val floor: Int,
    val shadow: Int,
    val gear: Int,
    val plate: Int,
    val shoe: Int = 0xFFF2F0EB.toInt(),
    val stripe: Int = 0xFFF2F0EB.toInt(),
)

/** Proportions du corps, dérivées du profil. Toutes les longueurs sont en mètres. */
class Dims(p: RigParams) {
    val k = (p.heightCm / 175f).coerceIn(0.88f, 1.15f)
    val female = p.female
    private val senior = ((p.age - 55).coerceAtLeast(0) / 35f).coerceIn(0f, 1f)
    val mus = (((p.muscleStage - 1) / 4f).coerceIn(0f, 1f) * (if (p.female) 0.75f else 1f)) * (1f - 0.25f * senior)
    private val bmi = (p.weightKg / ((p.heightCm / 100.0) * (p.heightCm / 100.0))).toFloat()
    val fat = ((bmi - 22f) / 9f).coerceIn(-0.40f, 1.25f)
    val fatPos = fat.coerceAtLeast(0f)
    val morphW = when (p.morph) { 0 -> 0.90f; 2 -> 1.12f; else -> 1.0f }
    val stoop = senior * 0.14f

    val shinL = 0.42f * k
    val thighL = 0.43f * k
    val legL = shinL + thighL
    val ankleH = 0.085f * k
    val torsoL = 0.50f * k
    val shoulderY = 0.465f * k
    val neckBaseY = 0.52f * k
    val neckL = 0.07f * k
    val headH = 0.235f * k
    val upperArmL = 0.30f * k
    val foreArmL = 0.26f * k
    val handL = 0.09f * k
    val hipHalf = (if (p.female) 0.092f else 0.088f) * k

    val shoulderHalf = (if (p.female) 0.168f else 0.192f) * k * (1f + 0.11f * mus) * (0.96f + 0.04f * p.morph) * (1f + 0.05f * fatPos)

    // Rayons du tronc (demi-largeur latérale)
    val hipW = (if (p.female) 0.170f else 0.150f) * k * (1f + 0.30f * fatPos) * (0.95f + 0.05f * p.morph)
    val waistW = (if (p.female) 0.116f else 0.126f) * k * (1f + 0.62f * fatPos) * morphW * (1f - 0.04f * mus)
    val ribW = (if (p.female) 0.130f else 0.148f) * k * (1f + 0.38f * fatPos) * morphW * (1f + 0.16f * mus)
    val chestW = (if (p.female) 0.146f else 0.172f) * k * (1f + 0.26f * fatPos) * (1f + 0.12f * mus) * (0.96f + 0.04f * p.morph)
    val depthK = (1f + 0.55f * fatPos) * (0.96f + 0.04f * p.morph)

    val limbG = (1f + 0.32f * fatPos) * Math.sqrt(morphW.toDouble()).toFloat()
    val armBulk = 1f + 0.26f * mus
    val legBulk = 1f + 0.22f * mus
}

class Skel(
    val pelvis: V3,
    val up: V3,
    val front: V3,
    val hipL: V3, val hipR: V3,
    val kneeL: V3, val kneeR: V3,
    val ankleL: V3, val ankleR: V3,
    val toeL: V3, val toeR: V3,
    val shL: V3, val shR: V3,
    val elL: V3, val elR: V3,
    val wrL: V3, val wrR: V3,
    val neckBase: V3,
    val headUp: V3,
    val headFront: V3,
    val gear: List<Gear>,
) {
    fun points(d: Dims): List<V3> = listOf(
        hipL, hipR, kneeL, kneeR, ankleL, ankleR, toeL, toeR, shL, shR, elL, elR,
        wrL + (wrL - elL).norm() * d.handL, wrR + (wrR - elR).norm() * d.handL,
        neckBase + headUp * (d.neckL + d.headH + 0.02f),
    ) + gear.flatMap { it.anchors() }
}

sealed class Gear {
    abstract fun anchors(): List<V3>

    class Barbell(val center: V3, val halfLen: Float, val plateR: Float) : Gear() {
        override fun anchors() = listOf(
            V3(center.x - halfLen, center.y, center.z), V3(center.x + halfLen, center.y, center.z),
            V3(center.x, center.y + plateR, center.z), V3(center.x, center.y - plateR, center.z),
        )
    }

    class Dumbbell(val center: V3, val axis: V3, val size: Float) : Gear() {
        override fun anchors() = listOf(center)
    }

    class Block(val center: V3, val hx: Float, val hy: Float, val hz: Float) : Gear() {
        override fun anchors() = listOf(
            V3(center.x - hx, center.y + hy, center.z - hz), V3(center.x + hx, center.y + hy, center.z + hz),
        )
    }

    class Rod(val a: V3, val b: V3, val r: Float) : Gear() {
        override fun anchors() = listOf(a, b)
    }
}

class Frame(val up: V3, val front: V3)

fun frameAt(a: Float) = Frame(V3(0f, cos(a), sin(a)), V3(0f, -sin(a), cos(a)))

/** Direction d'un bras dans le repère du tronc. r : élévation (0 = le long du corps, π/2 = horizontal, π = vers le haut). phi : plan (0 = avant, π/2 = côté). */
fun armDir(side: Float, fr: Frame, r: Float, phi: Float): V3 {
    val lx = sin(r) * sin(phi) * side
    val ly = -cos(r)
    val lz = sin(r) * cos(phi)
    return (V3(1f, 0f, 0f) * lx + fr.up * ly + fr.front * lz).norm()
}

/** Direction de l'avant-bras : plie l'axe [dirU] de l'angle [e] vers [bendW]. */
fun bendDir(dirU: V3, bendW: V3, e: Float): V3 {
    var b = bendW - dirU * bendW.dot(dirU)
    if (b.len() < 1e-3f) b = V3(0f, 0f, 1f) - dirU * dirU.z
    if (b.len() < 1e-3f) b = V3(1f, 0f, 0f) - dirU * dirU.x
    b = b.norm()
    return (dirU * cos(e) + b * sin(e)).norm()
}

private class LegPts(val hip: V3, val knee: V3, val ankle: V3, val toe: V3)

private fun plantedToe(d: Dims, ankle: V3): V3 = V3(ankle.x, (0.03f * d.k).coerceAtMost(ankle.y - 0.01f * d.k), ankle.z + 0.15f * d.k)

/** Jambe posée au sol : on part de la cheville et on remonte (talon et sol toujours cohérents). */
private fun groundedLeg(d: Dims, side: Float, ankleX: Float, ankleY: Float, ankleZ: Float, f: Float, kf: Float): LegPts {
    val sigma = f - kf
    val dS = V3(0f, -cos(sigma), sin(sigma))
    val dT = V3(0f, -cos(f), sin(f))
    val ankle = V3(side * ankleX, ankleY, ankleZ)
    val kneeS = ankle - dS * d.shinL
    val hipS = kneeS - dT * d.thighL
    val hipX = side * d.hipHalf
    val hip = V3(hipX, hipS.y, hipS.z)
    val knee = V3(lerpF(hipX, ankle.x, d.thighL / d.legL), kneeS.y, kneeS.z)
    return LegPts(hip, knee, ankle, plantedToe(d, ankle))
}

/** Jambe libre, cinématique directe depuis la hanche dans le repère [fr]. */
private fun hangingLeg(d: Dims, hip: V3, fr: Frame, side: Float, f: Float, kf: Float, abd: Float = 0f): LegPts {
    val sigma = f - kf
    var dT = fr.up * (-cos(f)) + fr.front * sin(f)
    var dS = fr.up * (-cos(sigma)) + fr.front * sin(sigma)
    if (abd != 0f) {
        dT = (dT + V3(side * sin(abd), 0f, 0f)).norm()
        dS = (dS + V3(side * sin(abd), 0f, 0f)).norm()
    }
    val knee = hip + dT * d.thighL
    val ankle = knee + dS * d.shinL
    val fwdPerp = fr.up * sin(sigma) + fr.front * cos(sigma)
    val toe = ankle + (fwdPerp * 0.9f + dS * 0.4f).norm() * (0.16f * d.k)
    return LegPts(hip, knee, ankle, toe)
}

/** Jambe contrainte par deux extrémités : hanche et cheville fixes, genou par IK. */
private fun ikLeg(d: Dims, hip: V3, ankle: V3, kneeHint: V3, toe: V3): LegPts {
    val knee = ik2(hip, ankle, d.thighL, d.shinL, kneeHint)
    return LegPts(hip, knee, ankle, toe)
}

private class ArmPts(val elbow: V3, val wrist: V3)

private fun armIK(d: Dims, shoulder: V3, wristTarget: V3, hint: V3): ArmPts {
    val e = ik2(shoulder, wristTarget, d.upperArmL, d.foreArmL, hint)
    val w = e + (wristTarget - e).norm() * d.foreArmL
    return ArmPts(e, w)
}

private fun armSpec(d: Dims, shoulder: V3, side: Float, fr: Frame, r: Float, phi: Float, e: Float, bendW: V3): ArmPts {
    val u = armDir(side, fr, r, phi)
    val elbow = shoulder + u * d.upperArmL
    val fd = bendDir(u, bendW, e)
    return ArmPts(elbow, elbow + fd * d.foreArmL)
}

private val X = V3(1f, 0f, 0f)

object RigSkeleton {

    fun build(p: RigParams, move: Move, s: Float, gym: Boolean): Skel {
        val d = Dims(p)
        return when (move) {
            Move.IDLE, Move.SHOULDER_PRESS, Move.LATERAL_RAISE, Move.BICEP_CURL, Move.TRICEP_EXTENSION, Move.CALF_RAISE -> standingArms(d, move, s, gym)
            Move.SQUAT -> squat(d, s, gym)
            Move.LUNGE -> lunge(d, s)
            Move.DEADLIFT -> deadlift(d, s, gym)
            Move.ROW -> row(d, s, gym)
            Move.JUMPING_JACK -> jumpingJack(d, s)
            Move.PUSHUP -> pushup(d, s)
            Move.PLANK -> plank(d, s)
            Move.BENCH_PRESS -> benchPress(d, s)
            Move.HIP_THRUST -> hipThrust(d, s, gym)
            Move.CRUNCH -> crunch(d, s)
            Move.PULLUP -> pullup(d, s)
            Move.DIP -> dip(d, s, gym)
        }
    }

    private fun assemble(
        d: Dims,
        pelvis: V3,
        torsoAngle: Float,
        neckAngle: Float,
        legL: LegPts,
        legR: LegPts,
        armL: (V3) -> ArmPts,
        armR: (V3) -> ArmPts,
        gear: List<Gear>,
        shoulderOverride: Pair<V3, V3>? = null,
    ): Skel {
        val fr = frameAt(torsoAngle)
        val shC = pelvis + fr.up * d.shoulderY
        val shL = shoulderOverride?.first ?: (shC + X * d.shoulderHalf)
        val shR = shoulderOverride?.second ?: (shC - X * d.shoulderHalf)
        val al = armL(shL)
        val ar = armR(shR)
        val hf = frameAt(torsoAngle + neckAngle)
        return Skel(
            pelvis, fr.up, fr.front,
            legL.hip, legR.hip, legL.knee, legR.knee, legL.ankle, legR.ankle, legL.toe, legR.toe,
            shL, shR, al.elbow, ar.elbow, al.wrist, ar.wrist,
            pelvis + fr.up * d.neckBaseY, hf.up, hf.front, gear,
        )
    }

    private fun dumbbells(d: Dims, a: ArmPts, b: ArmPts, size: Float): List<Gear> {
        val dl = a.wrist + (a.wrist - a.elbow).norm() * (d.handL * 0.45f)
        val dr = b.wrist + (b.wrist - b.elbow).norm() * (d.handL * 0.45f)
        return listOf(Gear.Dumbbell(dl, X, size), Gear.Dumbbell(dr, X, size))
    }

    // ---------- Debout, bras qui travaillent ----------
    private fun standingArms(d: Dims, move: Move, s: Float, gym: Boolean): Skel {
        val breath = sin(s * PI.toFloat()) * 0.02f
        val lean = 0.03f + d.stoop
        val fr = frameAt(lean)
        val rise = if (move == Move.CALF_RAISE) 0.085f * d.k * s else 0f
        val ankleY = d.ankleH + rise
        val stance = 0.105f * d.k
        val l = groundedLeg(d, 1f, stance, ankleY, 0f, 0.02f, 0.02f)
        val r = groundedLeg(d, -1f, stance, ankleY, 0f, 0.02f, 0.02f)
        val pelvis = V3(0f, l.hip.y, l.hip.z)
        val front = V3(0f, 0f, 1f)

        fun armFor(shoulder: V3, side: Float): ArmPts = when (move) {
            Move.SHOULDER_PRESS -> {
                val rr = lerpF(1.50f, 2.95f, s)
                val e = lerpF(1.45f, 0.06f, s)
                armSpec(d, shoulder, side, fr, rr, lerpF(1.25f, 1.45f, s), e, V3(0f, 1f, 0f))
            }
            Move.LATERAL_RAISE -> armSpec(d, shoulder, side, fr, lerpF(0.10f, 1.55f, s), 1.45f, 0.20f, V3(0f, 0f, 1f))
            Move.BICEP_CURL -> armSpec(d, shoulder, side, fr, 0.07f, 1.2f, lerpF(0.08f, 2.45f, s), V3(0f, 0.15f, 1f))
            Move.TRICEP_EXTENSION -> armSpec(d, shoulder, side, fr, 2.95f, 0.22f, lerpF(0.12f, 2.20f, 1f - s), V3(0f, 0f, -1f))
            Move.CALF_RAISE -> armSpec(d, shoulder, side, fr, 0.14f, 1.45f, 0.14f, V3(0f, 0f, 1f))
            else -> armSpec(d, shoulder, side, fr, 0.14f + breath, 1.45f, 0.20f, V3(0f, 0f, 1f))
        }

        var armLpts: ArmPts? = null
        var armRpts: ArmPts? = null
        val gear = ArrayList<Gear>()
        val sk = assemble(
            d, pelvis, lean, 0f, l, r,
            { sh -> armFor(sh, 1f).also { armLpts = it } },
            { sh -> armFor(sh, -1f).also { armRpts = it } },
            emptyList(),
        )
        val hasWeights = move == Move.SHOULDER_PRESS || move == Move.LATERAL_RAISE || move == Move.BICEP_CURL
        if (hasWeights) gear += dumbbells(d, armLpts!!, armRpts!!, if (gym) 1f else 0.7f)
        if (move == Move.TRICEP_EXTENSION) {
            val mid = (armLpts!!.wrist + armRpts!!.wrist) * 0.5f
            gear += Gear.Dumbbell(mid + V3(0f, 0.02f * d.k, 0f), V3(0f, 1f, 0f), if (gym) 1.1f else 0.8f)
        }
        return Skel(
            sk.pelvis, sk.up, sk.front, sk.hipL, sk.hipR, sk.kneeL, sk.kneeR, sk.ankleL, sk.ankleR, sk.toeL, sk.toeR,
            sk.shL, sk.shR, sk.elL, sk.elR, sk.wrL, sk.wrR, sk.neckBase, sk.headUp, sk.headFront, gear,
        )
    }

    // ---------- Squat ----------
    private fun squat(d: Dims, s: Float, gym: Boolean): Skel {
        val f = 0.05f + 1.45f * s
        val kf = 0.10f + 1.75f * s
        val lean = 0.10f + 0.50f * s + d.stoop
        val stance = 0.135f * d.k
        val l = groundedLeg(d, 1f, stance, d.ankleH, 0f, f, kf)
        val r = groundedLeg(d, -1f, stance, d.ankleH, 0f, f, kf)
        val pelvis = V3(0f, l.hip.y, l.hip.z)
        val fr = frameAt(lean)
        val shC = pelvis + fr.up * d.shoulderY
        val gear = ArrayList<Gear>()
        val sk = if (gym) {
            val barC = shC + fr.up * (0.055f * d.k) - fr.front * (0.085f * d.k)
            gear += Gear.Barbell(barC, 0.62f * d.k, 0.19f * d.k)
            assemble(
                d, pelvis, lean, -lean * 0.45f, l, r,
                { sh -> armIK(d, sh, barC + X * (0.30f * d.k), V3(0f, -1f, -0.4f)) },
                { sh -> armIK(d, sh, barC - X * (0.30f * d.k), V3(0f, -1f, -0.4f)) },
                gear,
            )
        } else {
            fun fwdArm(sh: V3, side: Float): ArmPts {
                val dir = V3(-0.06f * side, 0.06f, 1f).norm()
                val e = sh + dir * d.upperArmL
                return ArmPts(e, e + dir * d.foreArmL)
            }
            assemble(d, pelvis, lean, -lean * 0.45f, l, r, { fwdArm(it, 1f) }, { fwdArm(it, -1f) }, emptyList())
        }
        return sk
    }

    // ---------- Fentes ----------
    private fun lunge(d: Dims, s: Float): Skel {
        val yP = lerpF(0.805f * d.k, 0.50f * d.k, s)
        val pelvis = V3(0f, yP, 0f)
        val zF = 0.45f * d.k
        val ankleF = V3(0.10f * d.k, d.ankleH, zF)
        val ankleB = V3(-0.10f * d.k, d.ankleH + 0.055f * d.k * s, -zF)
        val hipL = V3(d.hipHalf, yP, 0f)
        val hipR = V3(-d.hipHalf, yP, 0f)
        val legL = ikLeg(d, hipL, ankleF, V3(0f, 0.1f, 1f), plantedToe(d, ankleF))
        val legR = ikLeg(d, hipR, ankleB, V3(0f, 0.1f, 1f), V3(ankleB.x, 0.03f * d.k, ankleB.z + 0.15f * d.k))
        val lean = 0.05f + d.stoop
        val fr = frameAt(lean)
        return assemble(
            d, pelvis, lean, 0f, legL, legR,
            { sh -> armIK(d, sh, pelvis + fr.up * (0.10f * d.k) + X * (0.215f * d.k), V3(1f, 0.1f, -0.5f)) },
            { sh -> armIK(d, sh, pelvis + fr.up * (0.10f * d.k) - X * (0.215f * d.k), V3(-1f, 0.1f, -0.5f)) },
            emptyList(),
        )
    }

    // ---------- Soulevé de terre ----------
    private fun deadlift(d: Dims, s: Float, gym: Boolean): Skel {
        val b = 1f - s // 1 = en bas, 0 = debout
        val f = 0.06f + 1.0f * b
        val kf = 0.10f + 0.95f * b
        val lean = 0.06f + 0.98f * b + d.stoop
        val stance = 0.115f * d.k
        val l = groundedLeg(d, 1f, stance, d.ankleH, 0f, f, kf)
        val r = groundedLeg(d, -1f, stance, d.ankleH, 0f, f, kf)
        val pelvis = V3(0f, l.hip.y, l.hip.z)
        val fr = frameAt(lean)
        val shC = pelvis + fr.up * d.shoulderY
        val handY = shC.y - (d.upperArmL + d.foreArmL) * 0.985f
        val barC = V3(0f, handY, shC.z)
        fun hang(sh: V3, side: Float): ArmPts {
            val e = V3(sh.x, sh.y - d.upperArmL, sh.z)
            return ArmPts(e, V3(sh.x, sh.y - d.upperArmL - d.foreArmL, sh.z))
        }
        val gear = if (gym) listOf<Gear>(Gear.Barbell(barC - V3(0f, 0.02f * d.k, 0f), 0.62f * d.k, 0.225f * d.k))
        else listOf(Gear.Dumbbell(V3(shC.x + d.shoulderHalf * 1f, handY, shC.z), X, 0.8f), Gear.Dumbbell(V3(shC.x - d.shoulderHalf * 1f, handY, shC.z), X, 0.8f))
        return assemble(d, pelvis, lean, -lean * 0.55f, l, r, { hang(it, 1f) }, { hang(it, -1f) }, gear)
    }

    // ---------- Rowing buste penché ----------
    private fun row(d: Dims, s: Float, gym: Boolean): Skel {
        val f = 0.95f
        val kf = 0.85f
        val lean = 0.98f + d.stoop
        val stance = 0.115f * d.k
        val l = groundedLeg(d, 1f, stance, d.ankleH, 0f, f, kf)
        val r = groundedLeg(d, -1f, stance, d.ankleH, 0f, f, kf)
        val pelvis = V3(0f, l.hip.y, l.hip.z)
        val fr = frameAt(lean)
        val shC = pelvis + fr.up * d.shoulderY
        val hang = shC + V3(0f, -(d.upperArmL + d.foreArmL) * 0.96f, 0f)
        val pull = pelvis + fr.up * (0.17f * d.k) + fr.front * (0.13f * d.k)
        val barC = lerp(hang, pull, s)
        val gear = if (gym) listOf<Gear>(Gear.Barbell(barC, 0.62f * d.k, 0.17f * d.k))
        else listOf(Gear.Dumbbell(barC + X * (0.20f * d.k), X, 0.8f), Gear.Dumbbell(barC - X * (0.20f * d.k), X, 0.8f))
        val grip = if (gym) 0.30f else 0.20f
        return assemble(
            d, pelvis, lean, -lean * 0.6f, l, r,
            { sh -> armIK(d, sh, barC + X * (grip * d.k), V3(0.4f, 0.5f, -1f)) },
            { sh -> armIK(d, sh, barC - X * (grip * d.k), V3(-0.4f, 0.5f, -1f)) },
            gear,
        )
    }

    // ---------- Jumping jacks ----------
    private fun jumpingJack(d: Dims, s: Float): Skel {
        val a = 0.46f * s
        val hop = 0.045f * d.k * sin(PI.toFloat() * s)
        val yP = d.ankleH + d.legL * cos(a) + hop
        val pelvis = V3(0f, yP, 0f)
        val fr0 = frameAt(0f)
        val l = hangingLeg(d, V3(d.hipHalf, yP, 0f), fr0, 1f, 0f, 0.05f * s, a)
        val r = hangingLeg(d, V3(-d.hipHalf, yP, 0f), fr0, -1f, 0f, 0.05f * s, a)
        fun arm(sh: V3, side: Float) = armSpec(d, sh, side, fr0, lerpF(0.12f, 2.95f, s), 1.5f, 0.10f, V3(0f, 0f, 1f))
        return assemble(d, pelvis, 0f, 0f, l, r, { arm(it, 1f) }, { arm(it, -1f) }, emptyList())
    }

    // ---------- Pompes ----------
    private fun pushup(d: Dims, s: Float): Skel {
        val k = d.k
        val toe = V3(0f, 0.03f * k, 0f)
        val footDir = V3(0f, -0.97f, -0.25f).norm()
        val ankle = toe - footDir * (0.16f * k)
        val bodyLen = d.legL + d.shoulderY
        val epsTop = 0.33f
        val epsBot = 0.03f
        val eps = lerpF(epsTop, epsBot, s)
        val db = V3(0f, sin(eps), cos(eps))
        val torsoAngle = (PI / 2).toFloat() - eps
        val pelvis = ankle + db * d.legL
        val shC = ankle + db * bodyLen
        val sx = d.shoulderHalf
        val zH = (ankle + V3(0f, sin(epsTop), cos(epsTop)) * bodyLen).z
        val handTarget = { side: Float -> V3(side * sx * 1.12f, 0.045f * k, zH) }
        val kneeL = lerp(pelvis + X * d.hipHalf, ankle + X * (0.1f * k), d.thighL / d.legL)
        val kneeR = lerp(pelvis - X * d.hipHalf, ankle - X * (0.1f * k), d.thighL / d.legL)
        val legL = LegPts(pelvis + X * d.hipHalf, kneeL, ankle + X * (0.1f * k), toe + X * (0.1f * k))
        val legR = LegPts(pelvis - X * d.hipHalf, kneeR, ankle - X * (0.1f * k), toe - X * (0.1f * k))
        return assemble(
            d, pelvis, torsoAngle, 0.35f, legL, legR,
            { sh -> armIK(d, sh, handTarget(1f), V3(0.5f, 1f, -0.6f)) },
            { sh -> armIK(d, sh, handTarget(-1f), V3(-0.5f, 1f, -0.6f)) },
            emptyList(),
        )
    }

    // ---------- Gainage sur les avant-bras ----------
    private fun plank(d: Dims, s: Float): Skel {
        val k = d.k
        val toe = V3(0f, 0.03f * k, 0f)
        val footDir = V3(0f, -0.97f, -0.25f).norm()
        val ankle = toe - footDir * (0.16f * k)
        val bodyLen = d.legL + d.shoulderY
        val eps = 0.135f + 0.018f * s
        val db = V3(0f, sin(eps), cos(eps))
        val torsoAngle = (PI / 2).toFloat() - eps
        val pelvis = ankle + db * d.legL
        val shC = ankle + db * bodyLen
        val sx = d.shoulderHalf
        fun arm(side: Float): ArmPts {
            val sh = shC + X * (side * sx)
            val elbow = V3(sh.x, 0.055f * k, sh.z)
            return ArmPts(elbow, elbow + V3(0f, 0f, d.foreArmL))
        }
        val legL = LegPts(pelvis + X * d.hipHalf, lerp(pelvis + X * d.hipHalf, ankle + X * (0.1f * k), d.thighL / d.legL), ankle + X * (0.1f * k), toe + X * (0.1f * k))
        val legR = LegPts(pelvis - X * d.hipHalf, lerp(pelvis - X * d.hipHalf, ankle - X * (0.1f * k), d.thighL / d.legL), ankle - X * (0.1f * k), toe - X * (0.1f * k))
        return assemble(d, pelvis, torsoAngle, 0.30f, legL, legR, { arm(1f) }, { arm(-1f) }, emptyList())
    }

    // ---------- Développé couché (salle) ----------
    private fun benchPress(d: Dims, s: Float): Skel {
        val k = d.k
        val benchTop = 0.45f * k
        val a = -(PI / 2).toFloat()
        val fr = frameAt(a)
        val pelvis = V3(0f, benchTop + 0.105f * k, 0.05f * k)
        val shC = pelvis + fr.up * d.shoulderY
        val hipL = pelvis + X * d.hipHalf
        val hipR = pelvis - X * d.hipHalf
        val aL = V3(0.22f * k, d.ankleH, 0.62f * k)
        val aR = V3(-0.22f * k, d.ankleH, 0.62f * k)
        val legL = ikLeg(d, hipL, aL, V3(0f, 1f, 0.2f), plantedToe(d, aL))
        val legR = ikLeg(d, hipR, aR, V3(0f, 1f, 0.2f), plantedToe(d, aR))
        val reach = (d.upperArmL + d.foreArmL) * 0.985f
        val barY = lerpF(shC.y + reach, shC.y + 0.15f * k, s)
        val barC = V3(0f, barY, shC.z + 0.05f * k)
        val grip = 0.30f * k
        val gear = listOf(
            Gear.Block(V3(0f, benchTop / 2f, -0.22f * k), 0.16f * k, benchTop / 2f, 0.66f * k),
            Gear.Barbell(barC, 0.62f * k, 0.19f * k),
        )
        return assemble(
            d, pelvis, a, 0f, legL, legR,
            { sh -> armIK(d, sh, barC + X * grip, V3(0.9f, -1f, 0f)) },
            { sh -> armIK(d, sh, barC - X * grip, V3(-0.9f, -1f, 0f)) },
            gear,
        )
    }

    // ---------- Pont fessier / hip thrust ----------
    private fun hipThrust(d: Dims, s: Float, gym: Boolean): Skel {
        val k = d.k
        val benchTop = 0.42f * k
        val shC = V3(0f, benchTop + 0.11f * k, -0.40f * k)
        val yP = lerpF(0.20f * k, 0.55f * k, s)
        val dy = shC.y - yP
        val zP = shC.z + sqrt((d.shoulderY * d.shoulderY - dy * dy).coerceAtLeast(0f))
        val pelvis = V3(0f, yP, zP)
        val upV = (shC - pelvis).norm()
        val a = kotlin.math.atan2(upV.z, upV.y)
        val fr = frameAt(a)
        val hipL = pelvis + X * d.hipHalf
        val hipR = pelvis - X * d.hipHalf
        val aL = V3(0.15f * k, d.ankleH, 0.40f * k)
        val aR = V3(-0.15f * k, d.ankleH, 0.40f * k)
        val legL = ikLeg(d, hipL, aL, V3(0f, 1f, 0.3f), plantedToe(d, aL))
        val legR = ikLeg(d, hipR, aR, V3(0f, 1f, 0.3f), plantedToe(d, aR))
        val barC = pelvis + fr.front * (0.14f * k)
        val gear = ArrayList<Gear>()
        gear += Gear.Block(V3(0f, benchTop / 2f, -0.55f * k), 0.16f * k, benchTop / 2f, 0.30f * k)
        if (gym) gear += Gear.Barbell(barC, 0.62f * k, 0.17f * k)
        val wl = barC + X * (0.30f * k)
        val wr = barC - X * (0.30f * k)
        return assemble(
            d, pelvis, a, 0.1f, legL, legR,
            { sh -> if (gym) armIK(d, sh, wl, V3(0.5f, 0.5f, 0f)) else armIK(d, sh, pelvis + fr.front * (0.12f * k) + X * (0.24f * k), V3(0.5f, 0.5f, 0f)) },
            { sh -> if (gym) armIK(d, sh, wr, V3(-0.5f, 0.5f, 0f)) else armIK(d, sh, pelvis + fr.front * (0.12f * k) - X * (0.24f * k), V3(-0.5f, 0.5f, 0f)) },
            gear,
        )
    }

    // ---------- Crunch ----------
    private fun crunch(d: Dims, s: Float): Skel {
        val k = d.k
        val c = 0.80f * s
        val a = -(PI / 2).toFloat() + c
        val fr = frameAt(a)
        val pelvis = V3(0f, 0.105f * k, 0f)
        val hipL = pelvis + X * d.hipHalf
        val hipR = pelvis - X * d.hipHalf
        val aL = V3(0.13f * k, d.ankleH, 0.42f * k)
        val aR = V3(-0.13f * k, d.ankleH, 0.42f * k)
        val legL = ikLeg(d, hipL, aL, V3(0f, 1f, 0.2f), plantedToe(d, aL))
        val legR = ikLeg(d, hipR, aR, V3(0f, 1f, 0.2f), plantedToe(d, aR))
        val hf = frameAt(a + 0.25f * s)
        val headC = pelvis + fr.up * d.neckBaseY + hf.up * (d.neckL + d.headH * 0.5f)
        return assemble(
            d, pelvis, a, 0.25f * s, legL, legR,
            { sh -> armIK(d, sh, headC + X * (0.10f * k) - hf.front * (0.03f * k) - hf.up * (0.03f * k), V3(1f, 0f, 0.5f)) },
            { sh -> armIK(d, sh, headC - X * (0.10f * k) - hf.front * (0.03f * k) - hf.up * (0.03f * k), V3(-1f, 0f, 0.5f)) },
            emptyList(),
        )
    }

    // ---------- Tractions ----------
    private fun pullup(d: Dims, s: Float): Skel {
        val k = d.k
        val barY = 2.25f * k
        val syTop = barY - 0.20f * k
        val syHang = barY - 0.585f * k
        val sy = lerpF(syHang, syTop, s)
        val a = -0.10f - 0.10f * s
        val fr = frameAt(a)
        val shC = V3(0f, sy, -0.02f * k - 0.05f * k * s)
        val pelvis = shC - fr.up * d.shoulderY
        val f = -0.15f - 0.25f * s
        val kf = 0.45f + 0.55f * s
        val legL = hangingLeg(d, pelvis + X * d.hipHalf, fr, 1f, f, kf)
        val legR = hangingLeg(d, pelvis - X * d.hipHalf, fr, -1f, f, kf)
        val grip = 0.31f * k
        val hl = V3(grip, barY - 0.02f * k, 0f)
        val hr = V3(-grip, barY - 0.02f * k, 0f)
        val gear = listOf<Gear>(
            Gear.Rod(V3(-0.62f * k, barY, 0f), V3(0.62f * k, barY, 0f), 0.016f * k),
            Gear.Rod(V3(-0.62f * k, 0f, 0f), V3(-0.62f * k, barY, 0f), 0.018f * k),
            Gear.Rod(V3(0.62f * k, 0f, 0f), V3(0.62f * k, barY, 0f), 0.018f * k),
        )
        return assemble(
            d, pelvis, a, 0.25f * s, legL, legR,
            { sh -> armIK(d, sh, hl, V3(0.6f, -0.4f, 0.8f)) },
            { sh -> armIK(d, sh, hr, V3(-0.6f, -0.4f, 0.8f)) },
            gear,
        )
    }

    // ---------- Dips ----------
    private fun dip(d: Dims, s: Float, gym: Boolean): Skel {
        val k = d.k
        val hy = if (gym) 1.02f * k else 0.52f * k
        val hx = 0.24f * k
        val sy = hy + lerpF(0.54f * k, 0.24f * k, s)
        val a = 0.12f + 0.10f * s
        val fr = frameAt(a)
        val shC = V3(0f, sy, 0.02f * k)
        val pelvis = shC - fr.up * d.shoulderY
        val f = 0.18f
        val kf = 1.30f
        val legL = hangingLeg(d, pelvis + X * d.hipHalf, fr, 1f, f, kf)
        val legR = hangingLeg(d, pelvis - X * d.hipHalf, fr, -1f, f, kf)
        val gear = ArrayList<Gear>()
        if (gym) {
            gear += Gear.Rod(V3(hx, hy - 0.03f * k, -0.35f * k), V3(hx, hy - 0.03f * k, 0.35f * k), 0.017f * k)
            gear += Gear.Rod(V3(-hx, hy - 0.03f * k, -0.35f * k), V3(-hx, hy - 0.03f * k, 0.35f * k), 0.017f * k)
            gear += Gear.Rod(V3(hx, 0f, 0.30f * k), V3(hx, hy - 0.03f * k, 0.30f * k), 0.017f * k)
            gear += Gear.Rod(V3(-hx, 0f, 0.30f * k), V3(-hx, hy - 0.03f * k, 0.30f * k), 0.017f * k)
        } else {
            gear += Gear.Block(V3(hx, hy / 2f - 0.02f * k, 0f), 0.13f * k, hy / 2f - 0.02f * k, 0.15f * k)
            gear += Gear.Block(V3(-hx, hy / 2f - 0.02f * k, 0f), 0.13f * k, hy / 2f - 0.02f * k, 0.15f * k)
        }
        val wl = V3(hx, hy + 0.02f * k, 0f)
        val wr = V3(-hx, hy + 0.02f * k, 0f)
        return assemble(
            d, pelvis, a, -0.1f, legL, legR,
            { sh -> armIK(d, sh, wl, V3(0.3f, 0f, -1f)) },
            { sh -> armIK(d, sh, wr, V3(-0.3f, 0f, -1f)) },
            gear,
        )
    }
}

fun absF(x: Float) = abs(x)
