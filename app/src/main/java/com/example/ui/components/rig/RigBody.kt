package com.example.ui.components.rig

import kotlin.math.PI
import kotlin.math.cos

/** Assemble le corps facetté (muscles, short, baskets) et les accessoires à partir d'un squelette. */
object RigBody {

    private val X = V3(1f, 0f, 0f)

    fun phaseToS(phase: Float): Float = 0.5f - 0.5f * cos(phase)

    fun fitPoints(p: RigParams, move: Move, gym: Boolean): List<V3> {
        val d = Dims(p)
        val pts = ArrayList<V3>()
        for (i in 0..8) pts += RigSkeleton.build(p, move, i / 8f, gym).points(d)
        return pts
    }

    fun mesh(p: RigParams, move: Move, s: Float, gym: Boolean, c: SceneColors): List<Tri> {
        val d = Dims(p)
        val sk = RigSkeleton.build(p, move, s, gym)
        val mb = MeshBuilder()
        floorAndShadow(mb, sk, d, c)
        body(mb, sk, d, p, c)
        for (g in sk.gear) gear(mb, g, d, c)
        return mb.tris
    }

    private fun floorAndShadow(mb: MeshBuilder, sk: Skel, d: Dims, c: SceneColors) {
        val big = 1.9f
        mb.floorQuad(V3(-big, 0f, -big), V3(big, 0f, -big), V3(big, 0f, big), V3(-big, 0f, big), c.floor)
        val pts = sk.points(d)
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        for (q in pts) {
            if (q.y > 1.3f * d.k) continue
            minZ = minOf(minZ, q.z); maxZ = maxOf(maxZ, q.z)
            minX = minOf(minX, q.x); maxX = maxOf(maxX, q.x)
        }
        if (minZ > maxZ) return
        val m = 0.18f * d.k
        val y = 0.002f
        mb.floorQuad(V3(minX - m, y, minZ - m), V3(maxX + m, y, minZ - m), V3(maxX + m, y, maxZ + m), V3(minX - m, y, maxZ + m), c.shadow)
    }

    private fun body(mb: MeshBuilder, sk: Skel, d: Dims, p: RigParams, c: SceneColors) {
        val k = d.k
        val skin = p.skin
        val skinDark = shadeColor(skin, 0.90f)
        val outfit = p.outfit
        val female = d.female

        // ---------- Tronc ----------
        val ys = floatArrayOf(-0.07f, 0.01f, 0.10f, 0.22f, 0.34f, 0.43f, 0.50f, 0.545f)
        val rxs = floatArrayOf(d.hipW * 0.90f, d.hipW, d.hipW * 0.94f, d.waistW, d.ribW, d.chestW, d.shoulderHalf * 0.93f, 0.062f * k)
        val rzBase = floatArrayOf(0.092f, 0.104f, 0.098f, 0.090f, 0.098f, 0.108f, 0.090f, 0.058f)
        val rzs = FloatArray(ys.size) { i -> rzBase[i] * k * (if (i in 2..5) d.depthK else 1f) * (if (i == 5) 1f + 0.10f * d.mus else 1f) }
        val pts = ys.map { sk.pelvis + sk.up * (it * k) }
        val sectors = 14
        mb.loft(pts, rxs, rzs, sk.front, sectors, { i, j ->
            val stripe = (j == 0 || j == sectors / 2)
            when {
                i <= 1 -> if (stripe && i <= 1) c.stripe else outfit
                female && (i == 4 || i == 5) -> outfit
                else -> skin
            }
        }, capStart = true, capEnd = false)

        // Muscles du tronc
        val chestY = 0.40f * k
        val chestFrontR = rzs[5]
        val pecScale = (if (female) 0.55f else 0.65f + 0.45f * d.mus) * (1f - 0.35f * d.fatPos)
        for (side in listOf(1f, -1f)) {
            val cc = sk.pelvis + sk.up * chestY + sk.front * (chestFrontR * 0.74f) + X * (side * d.chestW * 0.46f)
            val pecColor = if (female) outfit else skin
            mb.ellipsoid(cc, X, 0.078f * k * pecScale, 0.054f * k * pecScale, 0.040f * k * pecScale, sk.front, pecColor, 8, 5)
        }
        if (!female || d.mus > 0.45f) {
            val rows = 2 + (if (d.mus > 0.35f) 1 else 0) + (if (d.mus > 0.8f) 1 else 0)
            val absY = floatArrayOf(0.135f, 0.205f, 0.275f, 0.345f)
            val absZ = floatArrayOf(rzs[2] * 0.97f, rzs[3] * 0.97f, rzs[3] * 1.04f, rzs[4] * 1.0f)
            val vis = (0.45f + 0.55f * d.mus) * (1f - 0.7f * d.fatPos)
            if (vis > 0.15f) {
                for (r in 0 until rows) {
                    for (side in listOf(1f, -1f)) {
                        val cc = sk.pelvis + sk.up * (absY[r] * k) + sk.front * (absZ[r]) + X * (side * 0.036f * k)
                        mb.ellipsoid(cc, sk.up, 0.031f * k, 0.030f * k, 0.016f * k * vis, sk.front, skinDark, 6, 4)
                    }
                }
            }
        }
        // Dos : grand dorsal, trapèzes, fessiers
        val latScale = 0.6f + 0.7f * d.mus
        for (side in listOf(1f, -1f)) {
            val lat = sk.pelvis + sk.up * (0.33f * k) - sk.front * (rzs[4] * 0.62f) + X * (side * d.ribW * 0.70f)
            mb.ellipsoid(lat, sk.up, 0.115f * k * latScale, 0.045f * k * latScale, 0.034f * k * latScale, sk.front, skinDark, 7, 4)
            val trap = sk.pelvis + sk.up * (0.515f * k) + X * (side * 0.085f * k) - sk.front * (0.012f * k)
            mb.ellipsoid(trap, X * side + sk.up * 0.45f, 0.078f * k, 0.034f * k * (0.8f + 0.4f * d.mus), 0.052f * k, sk.front, skin, 7, 4)
            val glute = sk.pelvis + sk.up * (0.0f * k) - sk.front * (0.085f * k * d.depthK) + X * (side * 0.072f * k)
            mb.ellipsoid(glute, sk.up, 0.082f * k, 0.078f * k * (1f + 0.15f * d.fatPos), 0.062f * k, sk.front, outfit, 7, 4)
        }

        // ---------- Cou et tête ----------
        val neckPts = listOf(sk.neckBase - sk.up * (0.02f * k), sk.neckBase + sk.headUp * (d.neckL * 0.5f), sk.neckBase + sk.headUp * (d.neckL + 0.02f * k))
        val nr = 0.052f * k * (1f + 0.35f * d.mus + 0.15f * d.fatPos)
        mb.loft(neckPts, floatArrayOf(nr * 1.08f, nr, nr * 0.95f), floatArrayOf(nr * 1.0f, nr * 0.95f, nr * 0.90f), sk.headFront, 8, { _, _ -> skin })
        val hb = sk.neckBase + sk.headUp * d.neckL
        val hts = floatArrayOf(0f, 0.18f, 0.38f, 0.58f, 0.76f, 0.92f, 1.0f)
        val hpts = hts.map { hb + sk.headUp * (it * d.headH) }
        val hrx = floatArrayOf(0.040f, 0.066f, 0.078f, 0.081f, 0.074f, 0.054f, 0.004f).map { it * k * (1f + 0.10f * d.fatPos) }.toFloatArray()
        val hrz = floatArrayOf(0.050f, 0.076f, 0.092f, 0.098f, 0.092f, 0.070f, 0.004f).map { it * k * (1f + 0.06f * d.fatPos) }.toFloatArray()
        mb.loft(hpts, hrx, hrz, sk.headFront, 10, { _, _ -> skin })

        // ---------- Bras ----------
        arm(mb, sk.shL, sk.elL, sk.wrL, sk, d, skin, 1f)
        arm(mb, sk.shR, sk.elR, sk.wrR, sk, d, skin, -1f)

        // ---------- Jambes ----------
        leg(mb, sk.hipL, sk.kneeL, sk.ankleL, sk.toeL, sk, d, skin, outfit, c, 1f, p.shoeAccent)
        leg(mb, sk.hipR, sk.kneeR, sk.ankleR, sk.toeR, sk, d, skin, outfit, c, -1f, p.shoeAccent)
    }

    private fun arm(mb: MeshBuilder, sh: V3, el: V3, wr: V3, sk: Skel, d: Dims, skin: Int, side: Float) {
        val k = d.k
        val g = d.limbG * d.armBulk
        val r0 = 0.043f * k * g
        // Deltoïde
        val ua = (el - sh).norm()
        mb.ellipsoid(sh + ua * (0.02f * k), ua, 0.075f * k * d.armBulk, 0.060f * k * d.armBulk * d.limbG, 0.058f * k * d.armBulk * d.limbG, sk.front, skin, 8, 5)
        // Bras
        val tU = floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f)
        val pU = tU.map { sh + (el - sh) * it }
        val prof = floatArrayOf(1.00f, 1.04f, 1.00f, 0.88f, 0.74f)
        val rU = FloatArray(5) { r0 * prof[it] }
        val shiftU = floatArrayOf(0f, 0.004f, 0.010f * d.mus, 0.004f, 0f).map { it * k }.toFloatArray()
        mb.loft(pU, rU, rU, sk.front, 8, { _, _ -> skin }, zShift = shiftU)
        mb.sphere(el, r0 * 0.78f, skin)
        // Avant-bras
        val pF = tU.map { el + (wr - el) * it }
        val profF = floatArrayOf(0.80f, 0.84f, 0.72f, 0.56f, 0.44f)
        val rF = FloatArray(5) { r0 * profF[it] }
        val rF2 = FloatArray(5) { r0 * profF[it] * 0.88f }
        mb.loft(pF, rF, rF2, sk.front, 8, { _, _ -> skin })
        // Main
        val fd = (wr - el).norm()
        val hc = wr + fd * (d.handL * 0.5f)
        mb.ellipsoid(hc, fd, d.handL * 0.55f, 0.034f * k, 0.026f * k, sk.front, skin, 6, 4)
    }

    private fun leg(
        mb: MeshBuilder, hip: V3, knee: V3, ankle: V3, toe: V3, sk: Skel, d: Dims,
        skin: Int, outfit: Int, c: SceneColors, side: Float, accent: Int,
    ) {
        val k = d.k
        val g = d.limbG * d.legBulk
        val r0 = 0.078f * k * g
        val tT = floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f)
        val pT = tT.map { hip + (knee - hip) * it }
        val tan = (knee - hip).norm()
        var fr = sk.front - tan * sk.front.dot(tan)
        if (fr.len() < 0.2f) fr = V3(0f, 1f, 0f) - tan * tan.y
        val sideVec = tan.cross(fr.norm())
        val sectors = 14
        val outer = if (sideVec.x * side > 0f) 0 else sectors / 2
        val profT = floatArrayOf(1.02f, 1.10f, 1.06f, 0.88f, 0.72f)
        val rT = FloatArray(5) { r0 * profT[it] * (if (it <= 2) 1.04f else 1f) }
        val rT2 = FloatArray(5) { r0 * profT[it] * (if (it <= 2) 1.04f else 1f) * 1.05f }
        val shiftT = floatArrayOf(0f, 0.008f * d.mus, 0.012f * d.mus, 0.006f * d.mus, 0f).map { it * k }.toFloatArray()
        mb.loft(pT, rT, rT2, sk.front, sectors, { i, j -> if (i <= 1) (if (j == outer) c.stripe else outfit) else skin }, zShift = shiftT)
        mb.sphere(knee, r0 * 0.66f, skin)
        // Mollet
        val pS = tT.map { knee + (ankle - knee) * it }
        val r1 = 0.060f * k * g
        val profS = floatArrayOf(0.95f, 1.0f, 0.92f, 0.66f, 0.50f)
        val rS = FloatArray(5) { r1 * profS[it] }
        val shiftS = floatArrayOf(0f, -0.010f * d.mus, -0.014f * d.mus, -0.004f * d.mus, 0f).map { it * k }.toFloatArray()
        mb.loft(pS, rS, rS, sk.front, 10, { _, _ -> skin }, zShift = shiftS)
        mb.sphere(ankle, 0.034f * k, skin)
        // Baskets : collerette colorée + chaussure blanche
        val sd = (ankle - knee).norm()
        mb.cylinder(ankle - sd * (0.012f * k), ankle + sd * (-0.06f * k), 0.043f * k, accent, 8)
        val heel = ankle - (toe - ankle).norm() * (0.045f * k) - V3(0f, 0.035f * k, 0f)
        val mid = lerp(ankle, toe, 0.55f) - V3(0f, 0.02f * k, 0f)
        val toeP = toe
        val fwd = (toe - ankle).norm()
        mb.loft(listOf(heel, mid, toeP), floatArrayOf(0.036f * k, 0.040f * k, 0.030f * k), floatArrayOf(0.040f * k, 0.036f * k, 0.026f * k), V3(0f, 1f, 0f), 8, { _, _ -> c.shoe }, capStart = true, capEnd = true)
    }

    private fun gear(mb: MeshBuilder, g: Gear, d: Dims, c: SceneColors) {
        when (g) {
            is Gear.Barbell -> {
                val a = V3(g.center.x - g.halfLen, g.center.y, g.center.z)
                val b = V3(g.center.x + g.halfLen, g.center.y, g.center.z)
                mb.cylinder(a, b, 0.014f * d.k, c.gear, 8)
                for (sgn in listOf(1f, -1f)) {
                    val x0 = g.center.x + sgn * (g.halfLen * 0.74f)
                    val x1 = g.center.x + sgn * (g.halfLen * 0.74f + 0.05f * d.k)
                    mb.cylinder(V3(x0, g.center.y, g.center.z), V3(x1, g.center.y, g.center.z), g.plateR, c.plate, 16)
                }
            }
            is Gear.Dumbbell -> {
                val ax = g.axis.norm()
                val s = g.size * d.k
                mb.cylinder(g.center - ax * (0.07f * s), g.center + ax * (0.07f * s), 0.012f * s, c.gear, 6)
                for (sgn in listOf(1f, -1f)) {
                    mb.cylinder(g.center + ax * (sgn * 0.065f * s), g.center + ax * (sgn * 0.105f * s), 0.042f * s, c.plate, 10)
                }
            }
            is Gear.Block -> mb.box(g.center, g.hx, g.hy, g.hz, c.gear)
            is Gear.Rod -> mb.cylinder(g.a, g.b, g.r, c.gear, 8)
        }
    }
}

