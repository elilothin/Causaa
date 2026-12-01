package com.example.ui.components.rig

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class Tri(
    @JvmField val a: V3,
    @JvmField val b: V3,
    @JvmField val c: V3,
    @JvmField val color: Int,
    /** Les triangles du sol sont toujours dessinés en premier et jamais ombrés. */
    @JvmField val isFloor: Boolean = false,
)

/** Construit des maillages facettés (flat shading) : tubes à section elliptique, ellipsoïdes, boîtes. */
class MeshBuilder {
    val tris = ArrayList<Tri>(2400)

    private fun addTri(a: V3, b: V3, c: V3, color: Int, outward: V3?, floor: Boolean = false) {
        val n = (b - a).cross(c - a)
        if (n.dot(n) < 1e-10f) return
        if (outward != null && n.dot(outward) < 0f) tris.add(Tri(a, c, b, color, floor)) else tris.add(Tri(a, b, c, color, floor))
    }

    fun floorQuad(a: V3, b: V3, c: V3, d: V3, color: Int) {
        tris.add(Tri(a, b, c, color, true))
        tris.add(Tri(a, c, d, color, true))
    }

    /**
     * Tube lissé le long de [pts]. À chaque anneau : rayon latéral [rx] et rayon avant-arrière [rz].
     * [frontHint] oriente la section (le "devant" de la forme). [zShift] décale l'anneau vers l'avant (muscle).
     * [colorOf] reçoit (indice d'anneau, indice de secteur) et renvoie la couleur du quad.
     */
    fun loft(
        pts: List<V3>,
        rx: FloatArray,
        rz: FloatArray,
        frontHint: V3,
        sectors: Int,
        colorOf: (Int, Int) -> Int,
        capStart: Boolean = false,
        capEnd: Boolean = false,
        zShift: FloatArray? = null,
        /** Facteur radial (1 = aucun) appliqué au sommet (anneau, secteur) : sculpte pecs, abdos, dos… */
        bump: ((Int, Int) -> Float)? = null,
    ) {
        val n = pts.size
        if (n < 2) return
        val rings = Array(n) { arrayOfNulls<V3>(sectors) }
        val tangents = Array(n) { V3(0f, 1f, 0f) }
        for (i in 0 until n) {
            val prev = pts[maxOf(0, i - 1)]
            val next = pts[minOf(n - 1, i + 1)]
            var t = (next - prev).norm()
            tangents[i] = t
            var f = frontHint - t * frontHint.dot(t)
            if (f.len() < 0.2f) f = V3(0f, 1f, 0f) - t * t.y
            if (f.len() < 0.2f) f = V3(1f, 0f, 0f) - t * t.x
            f = f.norm()
            val s = t.cross(f).norm()
            for (k in 0 until sectors) {
                val v = (2.0 * PI * (k - 0.5) / sectors).toFloat()
                val off = (zShift?.get(i) ?: 0f)
                val bf = bump?.invoke(i, k) ?: 1f
                rings[i][k] = pts[i] + s * (cos(v) * rx[i] * bf) + f * (sin(v) * rz[i] * bf + off)
            }
        }
        for (i in 0 until n - 1) {
            for (k in 0 until sectors) {
                val k2 = (k + 1) % sectors
                val a = rings[i][k]!!
                val b = rings[i][k2]!!
                val c = rings[i + 1][k2]!!
                val d = rings[i + 1][k]!!
                val col = colorOf(i, k)
                val centre = (a + b + c + d) * 0.25f
                val axis = (pts[i] + pts[i + 1]) * 0.5f
                val out = centre - axis
                addTri(a, b, c, col, out)
                addTri(a, c, d, col, out)
            }
        }
        if (capStart) cap(pts[0], rings[0], colorOf(0, 0), -tangents[0])
        if (capEnd) cap(pts[n - 1], rings[n - 1], colorOf(n - 2, 0), tangents[n - 1])
    }

    private fun cap(center: V3, ring: Array<V3?>, color: Int, outward: V3) {
        val m = ring.size
        for (k in 0 until m) {
            addTri(center, ring[k]!!, ring[(k + 1) % m]!!, color, outward)
        }
    }

    /** Ellipsoïde allongé selon [axis] (demi-longueur a), rayons b (latéral) et c (avant). */
    fun ellipsoid(center: V3, axis: V3, a: Float, b: Float, c: Float, hint: V3, color: Int, sectors: Int = 8, rings: Int = 5) {
        val ax = axis.norm()
        val pts = ArrayList<V3>(rings + 1)
        val rx = FloatArray(rings + 1)
        val rz = FloatArray(rings + 1)
        for (i in 0..rings) {
            val t = i.toFloat() / rings
            pts.add(center + ax * (-a * cos(PI.toFloat() * t)))
            val s = sin(PI.toFloat() * t)
            rx[i] = b * s
            rz[i] = c * s
        }
        loft(pts, rx, rz, hint, sectors, { _, _ -> color })
    }

    fun sphere(center: V3, r: Float, color: Int) =
        ellipsoid(center, V3(0f, 1f, 0f), r, r, r, V3(0f, 0f, 1f), color, 7, 4)

    fun cylinder(a: V3, b: V3, r: Float, color: Int, sectors: Int = 10) {
        val dir = (b - a).norm()
        val hint = if (kotlin.math.abs(dir.y) < 0.9f) V3(0f, 1f, 0f) else V3(1f, 0f, 0f)
        loft(listOf(a, b), floatArrayOf(r, r), floatArrayOf(r, r), hint, sectors, { _, _ -> color }, capStart = true, capEnd = true)
    }

    /** Boîte alignée sur les axes. */
    fun box(center: V3, hx: Float, hy: Float, hz: Float, color: Int) {
        fun p(sx: Int, sy: Int, sz: Int) = V3(center.x + sx * hx, center.y + sy * hy, center.z + sz * hz)
        val faces = listOf(
            arrayOf(p(1, -1, -1), p(1, 1, -1), p(1, 1, 1), p(1, -1, 1)),
            arrayOf(p(-1, -1, -1), p(-1, -1, 1), p(-1, 1, 1), p(-1, 1, -1)),
            arrayOf(p(-1, 1, -1), p(-1, 1, 1), p(1, 1, 1), p(1, 1, -1)),
            arrayOf(p(-1, -1, -1), p(1, -1, -1), p(1, -1, 1), p(-1, -1, 1)),
            arrayOf(p(-1, -1, 1), p(1, -1, 1), p(1, 1, 1), p(-1, 1, 1)),
            arrayOf(p(-1, -1, -1), p(-1, 1, -1), p(1, 1, -1), p(1, -1, -1)),
        )
        for (f in faces) {
            val out = (f[0] + f[1] + f[2] + f[3]) * 0.25f - center
            addTri(f[0], f[1], f[2], color, out)
            addTri(f[0], f[2], f[3], color, out)
        }
    }
}

/** Triangle projeté à l'écran. */
class ProjTri(
    @JvmField val x1: Float, @JvmField val y1: Float,
    @JvmField val x2: Float, @JvmField val y2: Float,
    @JvmField val x3: Float, @JvmField val y3: Float,
    @JvmField val depth: Float,
    @JvmField val color: Int,
)

class ViewFit(val scale: Float, val cx: Float, val cy: Float)

object RigCamera {
    private const val CAM_DIST = 6.0f
    private val LIGHT = V3(-0.40f, 0.62f, 0.68f).norm()

    private fun toCam(p: V3, yaw: Float, pitch: Float): V3 {
        val cy = cos(yaw); val sy = sin(yaw)
        val x1 = p.x * cy - p.z * sy
        val z1 = p.x * sy + p.z * cy
        val cp = cos(pitch); val sp = sin(pitch)
        val y2 = p.y * cp - z1 * sp
        val z2 = p.y * sp + z1 * cp
        return V3(x1, y2, z2)
    }

    /** Coordonnées écran normalisées (unités ≈ mètres), y vers le haut. */
    fun projectUnit(p: V3, yaw: Float, pitch: Float): Triple<Float, Float, Float> {
        val c = toCam(p, yaw, pitch)
        val persp = CAM_DIST / (CAM_DIST - c.z).coerceAtLeast(1f)
        return Triple(c.x * persp, c.y * persp, c.z)
    }

    fun fit(points: List<V3>, yaw: Float, pitch: Float, w: Float, h: Float, margin: Float = 0.88f): ViewFit {
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        for (p in points) {
            val (x, y, _) = projectUnit(p, yaw, pitch)
            if (x < minX) minX = x; if (x > maxX) maxX = x
            if (y < minY) minY = y; if (y > maxY) maxY = y
        }
        val bw = (maxX - minX).coerceAtLeast(0.3f)
        val bh = (maxY - minY).coerceAtLeast(0.3f)
        val scale = minOf(w * margin / bw, h * margin / bh)
        return ViewFit(scale, (minX + maxX) / 2f, (minY + maxY) / 2f)
    }

    /** Projette, élimine les faces tournées vers l'arrière, trie du plus loin au plus proche. */
    fun project(tris: List<Tri>, yaw: Float, pitch: Float, w: Float, h: Float, fit: ViewFit): List<ProjTri> {
        val out = ArrayList<ProjTri>(tris.size)
        val ox = w / 2f
        val oy = h / 2f
        for (t in tris) {
            val ca = toCam(t.a, yaw, pitch)
            val cb = toCam(t.b, yaw, pitch)
            val cc = toCam(t.c, yaw, pitch)
            val pa = CAM_DIST / (CAM_DIST - ca.z).coerceAtLeast(1f)
            val pb = CAM_DIST / (CAM_DIST - cb.z).coerceAtLeast(1f)
            val pc = CAM_DIST / (CAM_DIST - cc.z).coerceAtLeast(1f)
            val x1 = ox + (ca.x * pa - fit.cx) * fit.scale
            val y1 = oy - (ca.y * pa - fit.cy) * fit.scale
            val x2 = ox + (cb.x * pb - fit.cx) * fit.scale
            val y2 = oy - (cb.y * pb - fit.cy) * fit.scale
            val x3 = ox + (cc.x * pc - fit.cx) * fit.scale
            val y3 = oy - (cc.y * pc - fit.cy) * fit.scale
            if (t.isFloor) {
                out.add(ProjTri(x1, y1, x2, y2, x3, y3, -1e9f, t.color))
                continue
            }
            val n = (cb - ca).cross(cc - ca)
            val nl = n.len()
            if (nl < 1e-9f) continue
            // La caméra regarde vers -z : une face visible a une normale avec z > 0.
            val facing = n.z / nl
            if (facing <= 0f) continue
            val lambert = (n.dot(LIGHT) / nl).coerceAtLeast(0f)
            val rim = if (facing < 0.30f) 0.82f + facing * 0.6f else 1f
            val shade = ((0.38f + 0.86f * lambert) * rim).coerceIn(0.30f, 1.15f)
            out.add(ProjTri(x1, y1, x2, y2, x3, y3, (ca.z + cb.z + cc.z) / 3f, shadeColor(t.color, shade)))
        }
        out.sortBy { it.depth }
        return out
    }
}
