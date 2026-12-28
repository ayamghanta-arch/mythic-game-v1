package com.example.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    fun set(nx: Float, ny: Float, nz: Float): Vec3 {
        x = nx
        y = ny
        z = nz
        return this
    }

    fun copyFrom(o: Vec3): Vec3 {
        x = o.x
        y = o.y
        z = o.z
        return this
    }

    fun add(o: Vec3): Vec3 = Vec3(x + o.x, y + o.y, z + o.z)
    fun sub(o: Vec3): Vec3 = Vec3(x - o.x, y - o.y, z - o.z)
    fun mul(s: Float): Vec3 = Vec3(x * s, y * s, z * s)
    fun lengthSq(): Float = x * x + y * y + z * z
    fun length(): Float = sqrt(lengthSq())
    fun normalized(): Vec3 {
        val l = length()
        return if (l > 1e-6f) Vec3(x / l, y / l, z / l) else Vec3(0f, 1f, 0f)
    }

    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )
}

object Math3D {
    const val DEG_TO_RAD = (PI / 180.0).toFloat()
    const val RAD_TO_DEG = (180.0 / PI).toFloat()

    fun clamp(v: Float, lo: Float, hi: Float): Float = if (v < lo) lo else if (v > hi) hi else v
    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
    fun smoothstep(t: Float): Float {
        val c = clamp(t, 0f, 1f)
        return c * c * (3f - 2f * c)
    }

    fun easeOutCubic(t: Float): Float {
        val u = 1f - clamp(t, 0f, 1f)
        return 1f - u * u * u
    }

    fun easeInOutQuad(t: Float): Float {
        val c = clamp(t, 0f, 1f)
        return if (c < 0.5f) 2f * c * c else 1f - (-2f * c + 2f) * (-2f * c + 2f) / 2f
    }

    fun normalizeAngle(a: Float): Float {
        var r = a
        while (r > PI.toFloat()) r -= (2.0 * PI).toFloat()
        while (r < -PI.toFloat()) r += (2.0 * PI).toFloat()
        return r
    }

    fun lerpAngle(from: Float, to: Float, t: Float): Float =
        from + normalizeAngle(to - from) * clamp(t, 0f, 1f)

    fun angleDiff(a: Float, b: Float): Float = normalizeAngle(a - b)

    fun distXZ(ax: Float, az: Float, bx: Float, bz: Float): Float {
        val dx = bx - ax
        val dz = bz - az
        return sqrt(dx * dx + dz * dz)
    }

    /** Catmull-Rom spline evaluation for smooth organic curves (horns, branches, ribbons). */
    fun evalCatmullRom(points: List<Vec3>, tGlobal: Float): Vec3 {
        if (points.isEmpty()) return Vec3()
        if (points.size == 1) return points[0].copy()
        val n = points.size - 1
        val f = clamp(tGlobal, 0f, 1f) * n
        val i = f.toInt().coerceIn(0, n - 1)
        val t = f - i

        val p0 = points[(i - 1).coerceAtLeast(0)]
        val p1 = points[i]
        val p2 = points[(i + 1).coerceAtMost(n)]
        val p3 = points[(i + 2).coerceAtMost(n)]

        val t2 = t * t
        val t3 = t2 * t

        fun cr(a: Float, b: Float, c: Float, d: Float): Float = 0.5f * (
            (2f * b) +
                (-a + c) * t +
                (2f * a - 5f * b + 4f * c - d) * t2 +
                (-a + 3f * b - 3f * c + d) * t3
            )

        return Vec3(
            cr(p0.x, p1.x, p2.x, p3.x),
            cr(p0.y, p1.y, p2.y, p3.y),
            cr(p0.z, p1.z, p2.z, p3.z),
        )
    }

    fun setIdentity(m: FloatArray) {
        for (i in 0..15) m[i] = 0f
        m[0] = 1f; m[5] = 1f; m[10] = 1f; m[15] = 1f
    }

    fun multiply(out: FloatArray, a: FloatArray, b: FloatArray) {
        for (col in 0..3) {
            val b0 = b[col * 4]
            val b1 = b[col * 4 + 1]
            val b2 = b[col * 4 + 2]
            val b3 = b[col * 4 + 3]
            out[col * 4] = a[0] * b0 + a[4] * b1 + a[8] * b2 + a[12] * b3
            out[col * 4 + 1] = a[1] * b0 + a[5] * b1 + a[9] * b2 + a[13] * b3
            out[col * 4 + 2] = a[2] * b0 + a[6] * b1 + a[10] * b2 + a[14] * b3
            out[col * 4 + 3] = a[3] * b0 + a[7] * b1 + a[11] * b2 + a[15] * b3
        }
    }

    fun perspective(out: FloatArray, fovDeg: Float, aspect: Float, near: Float, far: Float) {
        val f = 1f / kotlin.math.tan((fovDeg * 0.5f * DEG_TO_RAD).toDouble()).toFloat()
        val nf = 1f / (near - far)
        for (i in 0..15) out[i] = 0f
        out[0] = f / aspect
        out[5] = f
        out[10] = (far + near) * nf
        out[11] = -1f
        out[14] = (2f * far * near) * nf
    }

    fun lookAt(
        out: FloatArray,
        eyeX: Float, eyeY: Float, eyeZ: Float,
        centerX: Float, centerY: Float, centerZ: Float,
        upX: Float, upY: Float, upZ: Float,
    ) {
        var fx = centerX - eyeX
        var fy = centerY - eyeY
        var fz = centerZ - eyeZ
        val fl = sqrt(fx * fx + fy * fy + fz * fz).coerceAtLeast(1e-6f)
        fx /= fl; fy /= fl; fz /= fl

        var sx = fy * upZ - fz * upY
        var sy = fz * upX - fx * upZ
        var sz = fx * upY - fy * upX
        val sl = sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(1e-6f)
        sx /= sl; sy /= sl; sz /= sl

        val ux = sy * fz - sz * fy
        val uy = sz * fx - sx * fz
        val uz = sx * fy - sy * fx

        out[0] = sx; out[1] = ux; out[2] = -fx; out[3] = 0f
        out[4] = sy; out[5] = uy; out[6] = -fy; out[7] = 0f
        out[8] = sz; out[9] = uz; out[10] = -fz; out[11] = 0f
        out[12] = -(sx * eyeX + sy * eyeY + sz * eyeZ)
        out[13] = -(ux * eyeX + uy * eyeY + uz * eyeZ)
        out[14] = (fx * eyeX + fy * eyeY + fz * eyeZ)
        out[15] = 1f
    }

    fun setTRS(
        out: FloatArray,
        tx: Float, ty: Float, tz: Float,
        rx: Float, ry: Float, rz: Float,
        sx: Float, sy: Float, sz: Float,
    ) {
        val cy = cos(ry); val syr = sin(ry)
        val cx = cos(rx); val sxr = sin(rx)
        val cz = cos(rz); val szr = sin(rz)

        // R = Ry * Rx * Rz
        val r00 = cy * cz + syr * sxr * szr
        val r01 = cz * syr * sxr - cy * szr
        val r02 = syr * cx
        val r10 = cx * szr
        val r11 = cx * cz
        val r12 = -sxr
        val r20 = cy * sxr * szr - syr * cz
        val r21 = syr * szr + cy * sxr * cz
        val r22 = cy * cx

        out[0] = r00 * sx; out[1] = r10 * sx; out[2] = r20 * sx; out[3] = 0f
        out[4] = r01 * sy; out[5] = r11 * sy; out[6] = r21 * sy; out[7] = 0f
        out[8] = r02 * sz; out[9] = r12 * sz; out[10] = r22 * sz; out[11] = 0f
        out[12] = tx; out[13] = ty; out[14] = tz; out[15] = 1f
    }

    /** Project world point to normalized screen [0..1, 0..1], returns false if behind camera. */
    fun projectToScreen(
        vp: FloatArray,
        wx: Float, wy: Float, wz: Float,
        outXY: FloatArray,
    ): Boolean {
        val cx = vp[0] * wx + vp[4] * wy + vp[8] * wz + vp[12]
        val cy = vp[1] * wx + vp[5] * wy + vp[9] * wz + vp[13]
        val cw = vp[3] * wx + vp[7] * wy + vp[11] * wz + vp[15]
        if (cw <= 0.1f) return false
        val ndcX = cx / cw
        val ndcY = cy / cw
        outXY[0] = ndcX * 0.5f + 0.5f
        outXY[1] = 0.5f - ndcY * 0.5f
        return ndcX in -1.15f..1.15f && ndcY in -1.15f..1.15f
    }
}
