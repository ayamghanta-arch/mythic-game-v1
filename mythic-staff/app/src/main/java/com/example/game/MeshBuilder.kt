package com.example.game

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex layout: position(3), normal(3), uv(2) => 8 floats (32 bytes).
 */
class GpuMesh(
    vertices: FloatArray,
    indices: ShortArray,
    private val drawMode: Int = GLES20.GL_TRIANGLES,
) {
    val vertexBuffer: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply { put(vertices); position(0) }

    val indexBuffer: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
        .order(ByteOrder.nativeOrder())
        .asShortBuffer()
        .apply { put(indices); position(0) }

    val indexCount: Int = indices.size

    fun draw(posLoc: Int, normLoc: Int, uvLoc: Int) {
        val stride = 8 * 4
        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)

        if (normLoc >= 0) {
            vertexBuffer.position(3)
            GLES20.glEnableVertexAttribArray(normLoc)
            GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        }
        if (uvLoc >= 0) {
            vertexBuffer.position(6)
            GLES20.glEnableVertexAttribArray(uvLoc)
            GLES20.glVertexAttribPointer(uvLoc, 2, GLES20.GL_FLOAT, false, stride, vertexBuffer)
        }
        GLES20.glDrawElements(drawMode, indexCount, GLES20.GL_UNSIGNED_SHORT, indexBuffer)
    }
}

class MeshData {
    private val verts = ArrayList<Float>(1024)
    private val idx = ArrayList<Short>(2048)

    val vertexCount: Int get() = verts.size / 8

    fun addVertex(px: Float, py: Float, pz: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float): Short {
        val index = vertexCount.toShort()
        verts.add(px); verts.add(py); verts.add(pz)
        verts.add(nx); verts.add(ny); verts.add(nz)
        verts.add(u); verts.add(v)
        return index
    }

    fun addTri(a: Short, b: Short, c: Short) {
        idx.add(a); idx.add(b); idx.add(c)
    }

    fun addQuad(a: Short, b: Short, c: Short, d: Short) {
        idx.add(a); idx.add(b); idx.add(c)
        idx.add(a); idx.add(c); idx.add(d)
    }

    fun build(): GpuMesh = GpuMesh(verts.toFloatArray(), idx.toShortArray())
}

/**
 * High-detail procedural 3D mesh builders (zero flat boxes!):
 * - TubeGeometry along CatmullRomCurve3 (horns, curved branches, ribbons, coils)
 * - LatheGeometry for ornate columns, armor plates, braziers, urns, gourds
 * - Tapered capsules/limbs with smooth shading
 * - Beveled architectural blocks and mossy stepped stairs
 * - Leaf card cross-clusters
 */
object MeshBuilder {

    /** Circular UV-mapped disc for the weathered courtyard floor or glowing runes. */
    fun createDisc(radius: Float, segments: Int = 64, y: Float = 0f, doubleSided: Boolean = false): GpuMesh {
        val m = MeshData()
        val center = m.addVertex(0f, y, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
        for (i in 0..segments) {
            val a = (i.toFloat() / segments) * (2f * PI.toFloat())
            val cx = cos(a)
            val cz = sin(a)
            m.addVertex(cx * radius, y, cz * radius, 0f, 1f, 0f, cx * 0.5f + 0.5f, cz * 0.5f + 0.5f)
        }
        for (i in 1..segments) {
            m.addTri(center, (i + 1).toShort(), i.toShort())
            if (doubleSided) m.addTri(center, i.toShort(), (i + 1).toShort())
        }
        return m.build()
    }

    /** Flat ring for shockwave ripples and arena borders. */
    fun createRing(innerR: Float, outerR: Float, segments: Int = 48): GpuMesh {
        val m = MeshData()
        for (i in 0..segments) {
            val u = i.toFloat() / segments
            val a = u * 2f * PI.toFloat()
            val c = cos(a); val s = sin(a)
            m.addVertex(c * innerR, 0f, s * innerR, 0f, 1f, 0f, u, 0f)
            m.addVertex(c * outerR, 0f, s * outerR, 0f, 1f, 0f, u, 1f)
        }
        for (i in 0 until segments) {
            val i0 = (i * 2).toShort()
            val i1 = (i * 2 + 1).toShort()
            val i2 = (i * 2 + 2).toShort()
            val i3 = (i * 2 + 3).toShort()
            m.addQuad(i0, i2, i3, i1)
        }
        return m.build()
    }

    /** Tapered smooth cylinder (anatomical limbs, staff shaft, pillar segments). */
    fun createTaperedCylinder(
        radiusBottom: Float,
        radiusTop: Float,
        height: Float,
        radialSegments: Int = 18,
        heightSegments: Int = 4,
        uvScaleY: Float = 1f,
        centeredY: Boolean = false,
        capEnds: Boolean = true,
    ): GpuMesh {
        val m = MeshData()
        val yOffset = if (centeredY) -height * 0.5f else 0f
        val slope = (radiusBottom - radiusTop) / height.coerceAtLeast(1e-4f)
        val nLen = sqrt(1f + slope * slope)

        for (y in 0..heightSegments) {
            val v = y.toFloat() / heightSegments
            val py = yOffset + v * height
            val r = Math3D.lerp(radiusBottom, radiusTop, v)
            for (x in 0..radialSegments) {
                val u = x.toFloat() / radialSegments
                val a = u * 2f * PI.toFloat()
                val ca = cos(a); val sa = sin(a)
                m.addVertex(ca * r, py, sa * r, ca / nLen, slope / nLen, sa / nLen, u, v * uvScaleY)
            }
        }
        val stride = radialSegments + 1
        for (y in 0 until heightSegments) {
            for (x in 0 until radialSegments) {
                val a = (y * stride + x).toShort()
                val b = (a + 1).toShort()
                val c = (a + stride).toShort()
                val d = (c + 1).toShort()
                m.addQuad(a, c, d, b)
            }
        }
        if (capEnds && radiusTop > 1e-4f) {
            val tc = m.addVertex(0f, yOffset + height, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            val start = m.vertexCount
            for (x in 0..radialSegments) {
                val a = (x.toFloat() / radialSegments) * 2f * PI.toFloat()
                m.addVertex(cos(a) * radiusTop, yOffset + height, sin(a) * radiusTop, 0f, 1f, 0f, cos(a) * 0.5f + 0.5f, sin(a) * 0.5f + 0.5f)
            }
            for (x in 0 until radialSegments) {
                m.addTri(tc, (start + x + 1).toShort(), (start + x).toShort())
            }
        }
        if (capEnds && radiusBottom > 1e-4f) {
            val bc = m.addVertex(0f, yOffset, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
            val start = m.vertexCount
            for (x in 0..radialSegments) {
                val a = (x.toFloat() / radialSegments) * 2f * PI.toFloat()
                m.addVertex(cos(a) * radiusBottom, yOffset, sin(a) * radiusBottom, 0f, -1f, 0f, cos(a) * 0.5f + 0.5f, sin(a) * 0.5f + 0.5f)
            }
            for (x in 0 until radialSegments) {
                m.addTri(bc, (start + x).toShort(), (start + x + 1).toShort())
            }
        }
        return m.build()
    }

    /** UV sphere for heads, joints, glowing Focus/orb cores, brazier embers, sky dome. */
    fun createSphere(
        radius: Float,
        rings: Int = 14,
        segments: Int = 20,
        insideOut: Boolean = false,
        scaleY: Float = 1f,
    ): GpuMesh {
        val m = MeshData()
        for (y in 0..rings) {
            val v = y.toFloat() / rings
            val phi = v * PI.toFloat()
            val sp = sin(phi)
            val cp = cos(phi)
            for (x in 0..segments) {
                val u = x.toFloat() / segments
                val theta = u * 2f * PI.toFloat()
                val ct = cos(theta); val st = sin(theta)
                val nx = ct * sp
                val ny = cp
                val nz = st * sp
                val ns = if (insideOut) -1f else 1f
                m.addVertex(
                    nx * radius, ny * radius * scaleY, nz * radius,
                    nx * ns, ny * ns, nz * ns,
                    u, v,
                )
            }
        }
        val stride = segments + 1
        for (y in 0 until rings) {
            for (x in 0 until segments) {
                val a = (y * stride + x).toShort()
                val b = (a + 1).toShort()
                val c = (a + stride).toShort()
                val d = (c + 1).toShort()
                if (insideOut) {
                    m.addQuad(a, b, d, c)
                } else {
                    m.addQuad(a, c, d, b)
                }
            }
        }
        return m.build()
    }

    /** Ornate lathe surface from (radius, y) profile pairs — columns, bowls, braziers, helmet domes, armor cuirass. */
    fun createLathe(profile: List<Pair<Float, Float>>, segments: Int = 20, uvScaleV: Float = 1f): GpuMesh {
        val m = MeshData()
        val count = profile.size
        for (i in 0 until count) {
            val (r, y) = profile[i]
            val prev = profile[(i - 1).coerceAtLeast(0)]
            val next = profile[(i + 1).coerceAtMost(count - 1)]
            val dr = next.first - prev.first
            val dy = next.second - prev.second
            val nl = sqrt(dr * dr + dy * dy).coerceAtLeast(1e-5f)
            val nr = dy / nl
            val ny = -dr / nl
            val v = (i.toFloat() / (count - 1).coerceAtLeast(1)) * uvScaleV

            for (s in 0..segments) {
                val u = s.toFloat() / segments
                val a = u * 2f * PI.toFloat()
                val ca = cos(a); val sa = sin(a)
                m.addVertex(ca * r, y, sa * r, ca * nr, ny, sa * nr, u, v)
            }
        }
        val stride = segments + 1
        for (i in 0 until count - 1) {
            for (s in 0 until segments) {
                val a = (i * stride + s).toShort()
                val b = (a + 1).toShort()
                val c = (a + stride).toShort()
                val d = (c + 1).toShort()
                m.addQuad(a, c, d, b)
            }
        }
        return m.build()
    }

    /**
     * TubeGeometry along a smooth CatmullRomCurve3 — creates curved demon horns,
     * twisting mountain tree limbs, dragon coils on pillars, and armored shoulder ridges.
     */
    fun createTube(
        controlPoints: List<Vec3>,
        tubularSegments: Int = 20,
        radialSegments: Int = 10,
        radiusFn: (Float) -> Float,
    ): GpuMesh {
        val m = MeshData()
        val centers = Array(tubularSegments + 1) { Math3D.evalCatmullRom(controlPoints, it.toFloat() / tubularSegments) }

        var prevNormal = Vec3(1f, 0f, 0f)
        for (i in 0..tubularSegments) {
            val t = i.toFloat() / tubularSegments
            val p = centers[i]
            val pPrev = centers[(i - 1).coerceAtLeast(0)]
            val pNext = centers[(i + 1).coerceAtMost(tubularSegments)]
            val tangent = pNext.sub(pPrev).normalized()

            var ref = prevNormal
            if (kotlin.math.abs(tangent.dot(ref)) > 0.92f) {
                ref = if (kotlin.math.abs(tangent.y) < 0.9f) Vec3(0f, 1f, 0f) else Vec3(0f, 0f, 1f)
            }
            val binormal = tangent.cross(ref).normalized()
            val normal = binormal.cross(tangent).normalized()
            prevNormal = normal

            val radius = radiusFn(t).coerceAtLeast(0.004f)
            for (j in 0..radialSegments) {
                val u = j.toFloat() / radialSegments
                val a = u * 2f * PI.toFloat()
                val ca = cos(a); val sa = sin(a)
                val nx = normal.x * ca + binormal.x * sa
                val ny = normal.y * ca + binormal.y * sa
                val nz = normal.z * ca + binormal.z * sa
                m.addVertex(p.x + nx * radius, p.y + ny * radius, p.z + nz * radius, nx, ny, nz, u, t * 2f)
            }
        }
        val stride = radialSegments + 1
        for (i in 0 until tubularSegments) {
            for (j in 0 until radialSegments) {
                val a = (i * stride + j).toShort()
                val b = (a + 1).toShort()
                val c = (a + stride).toShort()
                val d = (c + 1).toShort()
                m.addQuad(a, c, d, b)
            }
        }
        return m.build()
    }

    /** Beveled stone/iron plinth (chamfered octagonal-edge prism — never a raw flat cube!). */
    fun createBeveledBlock(w: Float, h: Float, d: Float, bevel: Float = 0.08f): GpuMesh {
        val hw = w * 0.5f; val hh = h * 0.5f; val hd = d * 0.5f
        val b = bevel.coerceAtMost(minOf(hw, hh, hd) * 0.35f)
        val m = MeshData()

        // Build 3-tier bevel profile around Y (bottom inset, mid full, top inset)
        val rings = listOf(
            Pair(-hh, Pair(hw - b, hd - b)),
            Pair(-hh + b, Pair(hw, hd)),
            Pair(hh - b, Pair(hw, hd)),
            Pair(hh, Pair(hw - b, hd - b)),
        )
        val cornersPerRing = 8
        for ((ri, ring) in rings.withIndex()) {
            val y = ring.first
            val rx = ring.second.first
            val rz = ring.second.second
            val v = ri.toFloat() / (rings.size - 1)
            val pts = arrayOf(
                floatArrayOf(-rx + b, rz), floatArrayOf(rx - b, rz),
                floatArrayOf(rx, rz - b), floatArrayOf(rx, -rz + b),
                floatArrayOf(rx - b, -rz), floatArrayOf(-rx + b, -rz),
                floatArrayOf(-rx, -rz + b), floatArrayOf(-rx, rz - b),
            )
            val ny = when (ri) {
                0 -> -0.7f
                3 -> 0.7f
                else -> 0f
            }
            for (ci in 0..cornersPerRing) {
                val p = pts[ci % cornersPerRing]
                val l = sqrt(p[0] * p[0] + p[1] * p[1]).coerceAtLeast(1e-4f)
                val nx = (p[0] / l) * (if (ny == 0f) 1f else 0.7f)
                val nz = (p[1] / l) * (if (ny == 0f) 1f else 0.7f)
                m.addVertex(p[0], y, p[1], nx, ny, nz, ci.toFloat() / cornersPerRing, v)
            }
        }
        val stride = cornersPerRing + 1
        for (ri in 0 until rings.size - 1) {
            for (ci in 0 until cornersPerRing) {
                val a = (ri * stride + ci).toShort()
                val b0 = (a + 1).toShort()
                val c = (a + stride).toShort()
                val d0 = (c + 1).toShort()
                m.addQuad(a, c, d0, b0)
            }
        }
        // Top cap
        val topC = m.addVertex(0f, hh, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
        val topBase = 3 * stride
        for (ci in 0 until cornersPerRing) {
            m.addTri(topC, (topBase + ci + 1).toShort(), (topBase + ci).toShort())
        }
        // Bottom cap
        val botC = m.addVertex(0f, -hh, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
        for (ci in 0 until cornersPerRing) {
            m.addTri(botC, ci.toShort(), (ci + 1).toShort())
        }
        return m.build()
    }

    /** Billboard quad centered at origin facing +Z. */
    fun createQuad(width: Float, height: Float, bottomPivot: Boolean = false): GpuMesh {
        val hw = width * 0.5f
        val y0 = if (bottomPivot) 0f else -height * 0.5f
        val y1 = if (bottomPivot) height else height * 0.5f
        val m = MeshData()
        val a = m.addVertex(-hw, y0, 0f, 0f, 0f, 1f, 0f, 1f)
        val b = m.addVertex(hw, y0, 0f, 0f, 0f, 1f, 1f, 1f)
        val c = m.addVertex(hw, y1, 0f, 0f, 0f, 1f, 1f, 0f)
        val d = m.addVertex(-hw, y1, 0f, 0f, 0f, 1f, 0f, 0f)
        m.addQuad(a, b, c, d)
        return m.build()
    }

    /** Multi-plane crossed leaf cluster cards for swaying autumn canopies. */
    fun createLeafCluster(size: Float = 2.6f): GpuMesh {
        val m = MeshData()
        val planes = listOf(0f, 60f, 120f)
        val hw = size * 0.5f
        for (deg in planes) {
            val rad = deg * Math3D.DEG_TO_RAD
            val cx = cos(rad); val cz = sin(rad)
            val a = m.addVertex(-hw * cx, -hw * 0.55f, -hw * cz, -cz, 0.5f, cx, 0f, 1f)
            val b = m.addVertex(hw * cx, -hw * 0.55f, hw * cz, -cz, 0.5f, cx, 1f, 1f)
            val c = m.addVertex(hw * cx, hw * 0.72f, hw * cz, -cz, 0.5f, cx, 1f, 0f)
            val d = m.addVertex(-hw * cx, hw * 0.72f, -hw * cz, -cz, 0.5f, cx, 0f, 0f)
            m.addQuad(a, b, c, d)
            m.addQuad(d, c, b, a)
        }
        // Horizontal cap card for high-angle canopy fullness
        val e = m.addVertex(-hw * 0.9f, hw * 0.1f, -hw * 0.9f, 0f, 1f, 0f, 0f, 0f)
        val f = m.addVertex(hw * 0.9f, hw * 0.1f, -hw * 0.9f, 0f, 1f, 0f, 1f, 0f)
        val g = m.addVertex(hw * 0.9f, hw * 0.1f, hw * 0.9f, 0f, 1f, 0f, 1f, 1f)
        val h = m.addVertex(-hw * 0.9f, hw * 0.1f, hw * 0.9f, 0f, 1f, 0f, 0f, 1f)
        m.addQuad(e, f, g, h)
        return m.build()
    }

    /** Sweeping arc ribbon for golden staff motion trails. */
    fun createArcTrail(innerR: Float, outerR: Float, arcRadians: Float, segments: Int = 24): GpuMesh {
        val m = MeshData()
        for (i in 0..segments) {
            val u = i.toFloat() / segments
            val a = -arcRadians * 0.5f + u * arcRadians
            val c = cos(a); val s = sin(a)
            m.addVertex(c * innerR, 0f, s * innerR, 0f, 1f, 0f, u, 0f)
            m.addVertex(c * outerR, 0f, s * outerR, 0f, 1f, 0f, u, 1f)
        }
        for (i in 0 until segments) {
            val i0 = (i * 2).toShort()
            val i1 = (i * 2 + 1).toShort()
            val i2 = (i * 2 + 2).toShort()
            val i3 = (i * 2 + 3).toShort()
            m.addQuad(i0, i2, i3, i1)
            m.addQuad(i1, i3, i2, i0)
        }
        return m.build()
    }

    /** Distant misty mountain range silhouette ring encircling the temple valley. */
    fun createMountainRing(radius: Float = 66f, segments: Int = 72): GpuMesh {
        val m = MeshData()
        for (i in 0..segments) {
            val u = i.toFloat() / segments
            val a = u * 2f * PI.toFloat()
            val c = cos(a); val s = sin(a)
            val peak = 14f +
                sin(a * 5f + 0.5f) * 9f +
                cos(a * 9f - 0.8f) * 5.5f +
                sin(a * 17f) * 2.8f
            val rVar = radius + sin(a * 7f) * 6f
            m.addVertex(c * rVar, -6f, s * rVar, -c, 0.25f, -s, u * 4f, 1f)
            m.addVertex(c * rVar, peak, s * rVar, -c, 0.55f, -s, u * 4f, 0f)
        }
        for (i in 0 until segments) {
            val i0 = (i * 2).toShort()
            val i1 = (i * 2 + 1).toShort()
            val i2 = (i * 2 + 2).toShort()
            val i3 = (i * 2 + 3).toShort()
            m.addQuad(i0, i1, i3, i2)
        }
        return m.build()
    }

    /** Flowing cloth ribbon (headband tails / sash / tattered war banner). */
    fun createRibbon(length: Float = 1.6f, widthTop: Float = 0.14f, widthBottom: Float = 0.05f, segs: Int = 10): GpuMesh {
        val m = MeshData()
        for (i in 0..segs) {
            val t = i.toFloat() / segs
            val hw = Math3D.lerp(widthTop, widthBottom, t) * 0.5f
            val y = -t * length
            val z = sin(t * PI.toFloat()) * 0.12f
            m.addVertex(-hw, y, z, 0f, 0f, 1f, 0f, t)
            m.addVertex(hw, y, z, 0f, 0f, 1f, 1f, t)
        }
        for (i in 0 until segs) {
            val a = (i * 2).toShort()
            val b = (i * 2 + 1).toShort()
            val c = (i * 2 + 2).toShort()
            val d = (i * 2 + 3).toShort()
            m.addQuad(a, b, d, c)
            m.addQuad(b, a, c, d)
        }
        return m.build()
    }

    /** Curved bull/demon horn built from CatmullRomCurve3. */
    fun createCurvedHorn(sideSign: Float = 1f, length: Float = 1.05f): GpuMesh {
        val pts = listOf(
            Vec3(0f, 0f, 0f),
            Vec3(sideSign * 0.34f * length, 0.14f * length, 0.10f * length),
            Vec3(sideSign * 0.62f * length, 0.42f * length, 0.24f * length),
            Vec3(sideSign * 0.50f * length, 0.78f * length, 0.30f * length),
            Vec3(sideSign * 0.30f * length, 1.02f * length, 0.22f * length),
        )
        return createTube(pts, tubularSegments = 16, radialSegments = 10) { t ->
            Math3D.lerp(0.14f, 0.015f, Math3D.smoothstep(t))
        }
    }

    /** Ornate sculpted ancient column using Lathe profile. */
    fun createTemplePillar(height: Float = 9.5f): GpuMesh {
        val profile = listOf(
            0.0f to 0.0f,
            1.25f to 0.0f,
            1.20f to 0.35f,
            1.02f to 0.50f,
            0.94f to 0.85f,
            0.78f to 1.05f,
            0.74f to height * 0.28f,
            0.84f to height * 0.30f,
            0.72f to height * 0.33f,
            0.66f to height * 0.68f,
            0.78f to height * 0.70f,
            0.65f to height * 0.73f,
            0.62f to height - 0.9f,
            0.95f to height - 0.55f,
            1.22f to height - 0.35f,
            1.28f to height,
            0.0f to height,
        )
        return createLathe(profile, segments = 18, uvScaleV = 3f)
    }

    /** Temple brazier tripod bowl using Lathe profile. */
    fun createBrazierBowl(): GpuMesh {
        val profile = listOf(
            0.0f to 0.0f,
            0.46f to 0.0f,
            0.30f to 0.22f,
            0.22f to 0.82f,
            0.34f to 0.96f,
            0.72f to 1.15f,
            0.84f to 1.44f,
            0.78f to 1.50f,
            0.66f to 1.38f,
            0.44f to 1.24f,
            0.0f to 1.20f,
        )
        return createLathe(profile, segments = 16, uvScaleV = 1.5f)
    }

    /** Curved ancient mountain tree trunk using CatmullRomCurve3. */
    fun createGnarledBranch(seed: Float, height: Float = 9.5f, baseRadius: Float = 0.72f): GpuMesh {
        val pts = listOf(
            Vec3(0f, -0.3f, 0f),
            Vec3(sin(seed) * 0.7f, height * 0.28f, cos(seed) * 0.5f),
            Vec3(sin(seed + 1.4f) * 1.4f, height * 0.62f, cos(seed + 1.1f) * 0.9f),
            Vec3(sin(seed + 2.2f) * 1.9f, height, cos(seed + 1.9f) * 1.3f),
        )
        return createTube(pts, tubularSegments = 16, radialSegments = 10) { t ->
            baseRadius * (1f - t * 0.78f)
        }
    }

    /** Ornate boss greatclub war-mace head (spiked flanged iron lathe profile). */
    fun createGreatclubHead(): GpuMesh {
        val profile = listOf(
            0.0f to 0.0f,
            0.20f to 0.0f,
            0.28f to 0.18f,
            0.42f to 0.35f,
            0.50f to 0.65f,
            0.46f to 0.95f,
            0.54f to 1.12f,
            0.34f to 1.35f,
            0.18f to 1.65f,
            0.0f to 1.82f,
        )
        return createLathe(profile, segments = 12, uvScaleV = 1.5f)
    }
}
