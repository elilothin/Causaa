package com.example.ui.components.rig

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/** Petit vecteur 3D (x = gauche du personnage, y = haut, z = devant). Aucune dépendance Android. */
class V3(@JvmField val x: Float, @JvmField val y: Float, @JvmField val z: Float) {
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V3) = V3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = V3(x * s, y * s, z * s)
    operator fun unaryMinus() = V3(-x, -y, -z)
    fun dot(o: V3) = x * o.x + y * o.y + z * o.z
    fun cross(o: V3) = V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    fun len() = sqrt(x * x + y * y + z * z)
    fun norm(): V3 {
        val l = len()
        return if (l > 1e-6f) V3(x / l, y / l, z / l) else V3(0f, 1f, 0f)
    }
}

fun lerp(a: V3, b: V3, t: Float) = a + (b - a) * t
fun lerpF(a: Float, b: Float, t: Float) = a + (b - a) * t

/**
 * IK à deux os : renvoie l'articulation du milieu (coude / genou).
 * [hint] = direction vers laquelle l'articulation doit plier.
 */
fun ik2(base: V3, target: V3, l1: Float, l2: Float, hint: V3): V3 {
    val d = target - base
    val maxD = (l1 + l2) * 0.9995f
    val minD = abs(l1 - l2) * 1.001f + 0.002f
    val dist = d.len().coerceIn(minD, maxD)
    val dir = d.norm()
    val a = (l1 * l1 - l2 * l2 + dist * dist) / (2f * dist)
    val h = sqrt(max(0f, l1 * l1 - a * a))
    var perp = hint - dir * hint.dot(dir)
    if (perp.len() < 1e-4f) perp = V3(0f, 1f, 0f) - dir * dir.y
    perp = perp.norm()
    return base + dir * a + perp * h
}

/** Colle 0xAARRGGBB multiplié par un facteur d'ombrage. */
fun shadeColor(argb: Int, f: Float): Int {
    val a = (argb ushr 24) and 0xFF
    val r = (((argb ushr 16) and 0xFF) * f).toInt().coerceIn(0, 255)
    val g = (((argb ushr 8) and 0xFF) * f).toInt().coerceIn(0, 255)
    val b = ((argb and 0xFF) * f).toInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}

fun mixColor(a: Int, b: Int, t: Float): Int {
    fun ch(sh: Int): Int {
        val x = (a ushr sh) and 0xFF
        val y = (b ushr sh) and 0xFF
        return (x + (y - x) * t).toInt().coerceIn(0, 255)
    }
    return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}
