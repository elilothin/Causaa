package com.example.ui.components.rig

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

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

    // ---------- Outils de courbes ----------

    /** Catmull-Rom sur [keys] (valeurs réparties uniformément), évalué en t dans [0,1]. */
    private fun curve(keys: FloatArray, t: Float): Float {
        val n = keys.size
        if (n == 1) return keys[0]
        val x = t.coerceIn(0f, 1f) * (n - 1)
        val i = minOf(x.toInt(), n - 2)
        val u = x - i
        val p0 = keys[maxOf(i - 1, 0)]; val p1 = keys[i]; val p2 = keys[i + 1]; val p3 = keys[minOf(i + 2, n - 1)]
        return 0.5f * ((2f * p1) + (-p0 + p2) * u + (2f * p0 - 5f * p1 + 4f * p2 - p3) * u * u + (-p0 + 3f * p1 - 3f * p2 + p3) * u * u * u)
    }

    private fun dense(keys: FloatArray, n: Int): FloatArray = FloatArray(n) { curve(keys, it / (n - 1f)) }

    /** Gaussienne centrée en c, de largeur w. */
    private fun g(x: Float, c: Float, w: Float): Float {
        val z = (x - c) / w
        return exp(-z * z)
    }

    private fun body(mb: MeshBuilder, sk: Skel, d: Dims, p: RigParams, c: SceneColors) {
        val k = d.k
        val skin = p.skin
        val skinDark = shadeColor(skin, 0.90f)
        val outfit = p.outfit
        val female = d.female

        // ---------- Tronc sculpté (un seul maillage continu) ----------
        val nR = 36
        val sectors = 24
        val y0 = -0.07f; val y1 = 0.545f
        val yD = FloatArray(nR) { y0 + (y1 - y0) * it / (nR - 1f) }
        val rxD = dense(floatArrayOf(d.hipW * 0.90f, d.hipW, d.hipW * 0.94f, d.waistW, d.ribW, d.chestW, d.shoulderHalf * 0.93f, 0.062f * k), nR)
        val rzKeys = floatArrayOf(0.092f, 0.104f, 0.098f, 0.090f, 0.098f, 0.108f, 0.090f, 0.058f)
        val rzD = FloatArray(nR) { i ->
            val t = i / (nR - 1f)
            val yy = yD[i]
            curve(rzKeys, t) * k * (if (yy > 0.08f && yy < 0.46f) d.depthK else 1f)
        }
        val pts = yD.map { sk.pelvis + sk.up * (it * k) }
        val mus = d.mus
        val fatC = 1f - 0.35f * d.fatPos
        val pecAmp = (if (female) 0.16f else 0.30f + 0.40f * mus) * fatC
        val absVis = (if (female && mus < 0.45f) 0f else (0.40f + 0.60f * mus)) * (1f - 0.75f * d.fatPos)
        val latAmp = 0.08f + 0.26f * mus
        val rowsY = floatArrayOf(0.150f, 0.222f, 0.294f)
        val pi2 = (2.0 * PI).toFloat()
        val bump = { i: Int, kk: Int ->
            val y = yD[i]
            val v = pi2 * (kk - 0.5f) / sectors
            val u = cos(v)
            val au = abs(u)
            val fr = sin(v)
            val front = max(0f, fr)
            val back = max(0f, -fr)
            var b = 1f
            // pectoraux
            b += pecAmp * g(y, 0.400f, 0.055f) * g(au, 0.55f, 0.30f) * front
            // sillon du sternum
            b -= 0.12f * (0.4f + mus) * g(au, 0.02f, 0.07f) * front * g(y, 0.41f, 0.07f)
            // arête inférieure des pectoraux
            b -= 0.10f * (0.3f + mus) * g(y, 0.340f, 0.016f) * g(au, 0.52f, 0.30f) * front
            // abdominaux : blocs séparés par des sillons + ligne médiane
            var rowsG = 0f
            for (ry in rowsY) rowsG += g(y, ry, 0.030f)
            b += 0.30f * absVis * rowsG * g(au, 0.21f, 0.095f) * front
            b -= 0.12f * absVis * g(au, 0f, 0.05f) * front * g(y, 0.23f, 0.12f)
            // obliques / serratus
            b += 0.09f * (0.2f + mus) * g(y, 0.25f, 0.08f) * g(au, 0.80f, 0.16f) * front
            // dos : grand dorsal (V), trapèzes, creux de la colonne, fessiers
            b += latAmp * g(y, 0.33f, 0.10f) * g(au, 0.72f, 0.26f) * back
            b += (0.12f + 0.16f * mus) * g(y, 0.50f, 0.05f) * g(au, 0.30f, 0.40f) * back
            b -= 0.10f * (0.3f + mus) * g(au, 0f, 0.07f) * back * g(y, 0.30f, 0.20f)
            b += 0.20f * g(y, -0.005f, 0.060f) * g(au, 0.42f, 0.24f) * back * (1f + 0.3f * d.fatPos)
            b
        }
        mb.loft(pts, rxD, rzD, sk.front, sectors, { i, j ->
            val yc = (yD[i] + yD[i + 1]) * 0.5f
            val au = abs(cos(pi2 * j / sectors))
            when {
                yc < 0.085f -> if (au > 0.90f) c.stripe else outfit
                yc < 0.105f -> shadeColor(outfit, 1.7f)
                female && yc > 0.30f && yc < 0.47f -> outfit
                else -> {
                    // Peint les creux (sillons) plus sombres et les reliefs plus clairs : lecture musculaire même en basse résolution
                    val bb = (bump(i, j) + bump(i + 1, j) + bump(i, (j + 1) % sectors) + bump(i + 1, (j + 1) % sectors)) * 0.25f
                    shadeColor(skin, (0.80f + 0.30f * ((bb - 0.95f) / 0.14f).coerceIn(0f, 1f)))
                }
            }
        }, capStart = true, capEnd = false, bump = bump)

        // ---------- Cou et tête ----------
        val neckPts = listOf(sk.neckBase - sk.up * (0.02f * k), sk.neckBase + sk.headUp * (d.neckL * 0.5f), sk.neckBase + sk.headUp * (d.neckL + 0.02f * k))
        val nr = 0.050f * k * (1f + 0.40f * mus + 0.15f * d.fatPos)
        mb.loft(neckPts, floatArrayOf(nr * 1.12f, nr, nr * 0.95f), floatArrayOf(nr * 1.0f, nr * 0.95f, nr * 0.90f), sk.headFront, 10, { _, _ -> skin })
        val hb = sk.neckBase + sk.headUp * d.neckL
        val nH = 11
        val hrxK = floatArrayOf(0.040f, 0.060f, 0.074f, 0.080f, 0.080f, 0.074f, 0.056f, 0.004f)
        val hrzK = floatArrayOf(0.048f, 0.074f, 0.090f, 0.098f, 0.098f, 0.092f, 0.070f, 0.004f)
        val hrx = dense(hrxK, nH).map { it * k * (1f + 0.10f * d.fatPos) }.toFloatArray()
        val hrz = dense(hrzK, nH).map { it * k * (1f + 0.06f * d.fatPos) }.toFloatArray()
        val hpts = (0 until nH).map { hb + sk.headUp * (it / (nH - 1f) * d.headH) }
        // Mâchoire : carré à l'avant en bas, crâne arrondi derrière
        val headBump = { i: Int, kk: Int ->
            val t = i / (nH - 1f)
            val v = pi2 * (kk - 0.5f) / 12
            val fr = sin(v)
            1f + 0.05f * g(t, 0.18f, 0.14f) * max(0f, fr) - 0.03f * g(t, 0.95f, 0.1f)
        }
        mb.loft(hpts, hrx, hrz, sk.headFront, 12, { _, _ -> skin }, bump = headBump)

        // ---------- Bras ----------
        arm(mb, sk.shL, sk.elL, sk.wrL, sk, d, skin, 1f)
        arm(mb, sk.shR, sk.elR, sk.wrR, sk, d, skin, -1f)

        // ---------- Jambes ----------
        leg(mb, sk.hipL, sk.kneeL, sk.ankleL, sk.toeL, sk, d, skin, outfit, c, 1f, p.shoeAccent)
        leg(mb, sk.hipR, sk.kneeR, sk.ankleR, sk.toeR, sk, d, skin, outfit, c, -1f, p.shoeAccent)
    }

    private fun arm(mb: MeshBuilder, sh: V3, el: V3, wr: V3, sk: Skel, d: Dims, skin: Int, side: Float) {
        val k = d.k
        val g0 = d.limbG * d.armBulk
        val r0 = 0.043f * k * g0
        val ua = (el - sh).norm()
        // Deltoïde (trois têtes : un gros ellipsoïde + un raccord)
        mb.ellipsoid(sh + ua * (0.025f * k), ua, 0.078f * k * d.armBulk, 0.062f * k * d.armBulk * d.limbG, 0.060f * k * d.armBulk * d.limbG, sk.front, skin, 10, 6)
        mb.ellipsoid(sh - ua * (0.01f * k) + X * (side * -0.012f * k), ua, 0.05f * k, 0.052f * k * d.armBulk, 0.05f * k * d.armBulk, sk.front, skin, 8, 4)
        // Bras : biceps devant, triceps derrière
        val n = 9
        val pU = (0 until n).map { sh + (el - sh) * (it / (n - 1f)) }
        val prof = dense(floatArrayOf(0.94f, 1.08f, 1.12f, 1.00f, 0.82f, 0.74f), n)
        val rU = FloatArray(n) { r0 * prof[it] }
        val rU2 = FloatArray(n) { r0 * prof[it] * (0.95f + 0.07f * d.mus * g(it / (n - 1f), 0.5f, 0.3f)) }
        val shiftU = dense(floatArrayOf(0f, 0.004f, 0.010f * d.mus, 0.004f, 0f), n).map { it * k }.toFloatArray()
        mb.loft(pU, rU, rU2, sk.front, 10, { _, _ -> skin }, zShift = shiftU)
        mb.sphere(el, r0 * 0.76f, skin)
        // Avant-bras
        val nF = 8
        val pF = (0 until nF).map { el + (wr - el) * (it / (nF - 1f)) }
        val profF = dense(floatArrayOf(0.80f, 0.90f, 0.86f, 0.72f, 0.56f, 0.46f), nF)
        val rF = FloatArray(nF) { r0 * profF[it] }
        val rF2 = FloatArray(nF) { r0 * profF[it] * 0.86f }
        mb.loft(pF, rF, rF2, sk.front, 10, { _, _ -> skin })
        // Main : paume plate + doigts légèrement fermés + pouce
        val fd = (wr - el).norm()
        val inw = X * (-side)
        val hl = d.handL
        val hp = listOf(wr - fd * (0.01f * k), wr + fd * (hl * 0.30f), wr + fd * (hl * 0.66f) + inw * (0.004f * k), wr + fd * (hl * 0.98f) + inw * (0.016f * k))
        mb.loft(
            hp, floatArrayOf(0.024f * k, 0.033f * k, 0.031f * k, 0.022f * k),
            floatArrayOf(0.014f * k, 0.017f * k, 0.016f * k, 0.011f * k), inw, 8, { _, _ -> skin },
            capEnd = true,
        )
        val thumbBase = wr + fd * (hl * 0.18f) + sk.front * (0.020f * k) + inw * (0.004f * k)
        mb.ellipsoid(thumbBase + fd * (0.020f * k), fd + sk.front * 0.25f, 0.032f * k, 0.011f * k, 0.011f * k, inw, skin, 6, 4)
    }

    private fun leg(
        mb: MeshBuilder, hip: V3, knee: V3, ankle: V3, toe: V3, sk: Skel, d: Dims,
        skin: Int, outfit: Int, c: SceneColors, side: Float, accent: Int,
    ) {
        val k = d.k
        val g0 = d.limbG * (1f + 0.16f * d.mus)
        val r0 = 0.069f * k * g0
        val tan = (knee - hip).norm()
        var fr = sk.front - tan * sk.front.dot(tan)
        if (fr.len() < 0.2f) fr = V3(0f, 1f, 0f) - tan * tan.y
        val sideVec = tan.cross(fr.norm())
        val sectors = 16
        val outerSector = if (sideVec.x * side > 0f) 0 else sectors / 2
        // Cuisse : quadriceps devant/extérieur, ischios derrière, rétrécie au genou
        val nT = 11
        val pT = (0 until nT).map { hip + (knee - hip) * (it / (nT - 1f)) }
        val profT = dense(floatArrayOf(1.00f, 1.10f, 1.14f, 1.06f, 0.88f, 0.76f), nT)
        val shortsEnd = 0.40f
        val rT = FloatArray(nT) { r0 * profT[it] * (if (it / (nT - 1f) < shortsEnd) 1.03f else 1f) }
        val rT2 = FloatArray(nT) { r0 * profT[it] * 1.04f * (if (it / (nT - 1f) < shortsEnd) 1.03f else 1f) }
        val shiftT = dense(floatArrayOf(0f, 0.010f * d.mus, 0.016f * d.mus, 0.008f * d.mus, 0f), nT).map { it * k }.toFloatArray()
        val vastus = { i: Int, kk: Int ->
            val t = i / (nT - 1f)
            val v = 2f * PI.toFloat() * (kk - 0.5f) / sectors
            val outer = if (kk == outerSector || kk == (outerSector + 1) % sectors || kk == (outerSector + sectors - 1) % sectors) 1f else 0f
            1f + (0.05f + 0.07f * d.mus) * g(t, 0.45f, 0.2f) * max(0f, sin(v)) + 0.03f * d.mus * g(t, 0.4f, 0.2f) * outer
        }
        mb.loft(pT, rT, rT2, sk.front, sectors, { i, j ->
            if (i / (nT - 1f) < shortsEnd) (if (j == outerSector || j == (outerSector + 1) % sectors) c.stripe else outfit) else skin
        }, zShift = shiftT, bump = vastus)
        mb.sphere(knee, r0 * 0.64f, skin)
        // Mollet : gastrocnémien bombé derrière en haut, cheville fine
        val nS = 10
        val pS = (0 until nS).map { knee + (ankle - knee) * (it / (nS - 1f)) }
        val r1 = 0.056f * k * g0
        val profS = dense(floatArrayOf(0.98f, 1.12f, 1.06f, 0.84f, 0.66f, 0.62f), nS)
        val rS = FloatArray(nS) { r1 * profS[it] }
        val rS2 = FloatArray(nS) { r1 * profS[it] * 1.04f }
        val shiftS = dense(floatArrayOf(0f, -0.014f * d.mus, -0.018f * d.mus, -0.006f * d.mus, 0f), nS).map { it * k }.toFloatArray()
        mb.loft(pS, rS, rS2, sk.front, 12, { i, _ -> if (i >= nS - 3) c.shoe else if (i == nS - 4) accent else skin }, zShift = shiftS)
        // Basket : semelle + tige galbée
        val fwd = (toe - ankle).norm()
        val heel = ankle - fwd * (0.055f * k) - V3(0f, 0.036f * k, 0f)
        val toeTip = toe + fwd * (0.012f * k)
        val nShoe = 7
        val shoePts = (0 until nShoe).map { lerp(heel, toeTip, it / (nShoe - 1f)) }
        val widthK = floatArrayOf(0.030f, 0.036f, 0.040f, 0.043f, 0.042f, 0.036f, 0.022f)
        val heightK = floatArrayOf(0.034f, 0.036f, 0.040f, 0.036f, 0.030f, 0.024f, 0.012f)
        val sw = dense(widthK, nShoe).map { it * k }.toFloatArray()
        val sh = dense(heightK, nShoe).map { it * k }.toFloatArray()
        val sole = shadeColor(c.shoe, 0.72f)
        mb.loft(shoePts, sw, sh, V3(0f, 1f, 0f), 10, { i, j ->
            val v = 2f * PI.toFloat() * j / 10
            val low = sin(v) < -0.45f
            val flank = abs(cos(v)) > 0.80f && i in 1..3 && sin(v) > -0.2f
            when {
                low -> sole
                flank -> accent
                else -> c.shoe
            }
        }, capStart = true, capEnd = true)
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

