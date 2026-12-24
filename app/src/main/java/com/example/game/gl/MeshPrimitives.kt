package com.example.game.gl

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GlMesh(
    positions: FloatArray,
    normals: FloatArray,
    uvs: FloatArray
) {
    val vertexCount: Int = positions.size / 3
    val posBuffer: FloatBuffer = toBuffer(positions)
    val normBuffer: FloatBuffer = toBuffer(normals)
    val uvBuffer: FloatBuffer = toBuffer(uvs)

    private fun toBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }
}

object MeshPrimitives {

    /** Unit box centered at (0,0,0) with size 1x1x1 and proper face normals + UVs. */
    fun createUnitBox(): GlMesh {
        val h = 0.5f
        val pos = floatArrayOf(
            // Front (+Z)
            -h, -h,  h,   h, -h,  h,   h,  h,  h,  -h, -h,  h,   h,  h,  h,  -h,  h,  h,
            // Back (-Z)
             h, -h, -h,  -h, -h, -h,  -h,  h, -h,   h, -h, -h,  -h,  h, -h,   h,  h, -h,
            // Right (+X)
             h, -h,  h,   h, -h, -h,   h,  h, -h,   h, -h,  h,   h,  h, -h,   h,  h,  h,
            // Left (-X)
            -h, -h, -h,  -h, -h,  h,  -h,  h,  h,  -h, -h, -h,  -h,  h,  h,  -h,  h, -h,
            // Top (+Y)
            -h,  h,  h,   h,  h,  h,   h,  h, -h,  -h,  h,  h,   h,  h, -h,  -h,  h, -h,
            // Bottom (-Y)
            -h, -h, -h,   h, -h, -h,   h, -h,  h,  -h, -h, -h,   h, -h,  h,  -h, -h,  h
        )
        val norm = floatArrayOf(
            0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,
            0f, 0f,-1f,  0f, 0f,-1f,  0f, 0f,-1f,  0f, 0f,-1f,  0f, 0f,-1f,  0f, 0f,-1f,
            1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,
           -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f,
            0f, 1f, 0f,  0f, 1f, 0f,  0f, 1f, 0f,  0f, 1f, 0f,  0f, 1f, 0f,  0f, 1f, 0f,
            0f,-1f, 0f,  0f,-1f, 0f,  0f,-1f, 0f,  0f,-1f, 0f,  0f,-1f, 0f,  0f,-1f, 0f
        )
        val faceUv = floatArrayOf(0f, 1f, 1f, 1f, 1f, 0f, 0f, 1f, 1f, 0f, 0f, 0f)
        val uv = FloatArray(faceUv.size * 6)
        for (i in 0 until 6) System.arraycopy(faceUv, 0, uv, i * faceUv.size, faceUv.size)
        return GlMesh(pos, norm, uv)
    }

    /** Flat ground plane in XZ spanning [-0.5, 0.5] with tiled UVs. */
    fun createPlane(uvRepeat: Float): GlMesh {
        val h = 0.5f
        val pos = floatArrayOf(
            -h, 0f,  h,   h, 0f,  h,   h, 0f, -h,
            -h, 0f,  h,   h, 0f, -h,  -h, 0f, -h
        )
        val norm = floatArrayOf(
            0f, 1f, 0f,  0f, 1f, 0f,  0f, 1f, 0f,
            0f, 1f, 0f,  0f, 1f, 0f,  0f, 1f, 0f
        )
        val uv = floatArrayOf(
            0f, uvRepeat,  uvRepeat, uvRepeat,  uvRepeat, 0f,
            0f, uvRepeat,  uvRepeat, 0f,        0f, 0f
        )
        return GlMesh(pos, norm, uv)
    }

    /** Unit cylinder along Y axis, radius 1, height 1 (y in [-0.5, 0.5]). */
    fun createCylinder(segments: Int = 14): GlMesh {
        val posList = ArrayList<Float>()
        val normList = ArrayList<Float>()
        val uvList = ArrayList<Float>()

        fun addVert(px: Float, py: Float, pz: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
            posList.add(px); posList.add(py); posList.add(pz)
            normList.add(nx); normList.add(ny); normList.add(nz)
            uvList.add(u); uvList.add(v)
        }

        val hy = 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val x0 = cos(a0); val z0 = sin(a0)
            val x1 = cos(a1); val z1 = sin(a1)
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments

            addVert(x0, -hy, z0, x0, 0f, z0, u0, 1f)
            addVert(x1, -hy, z1, x1, 0f, z1, u1, 1f)
            addVert(x1,  hy, z1, x1, 0f, z1, u1, 0f)
            addVert(x0, -hy, z0, x0, 0f, z0, u0, 1f)
            addVert(x1,  hy, z1, x1, 0f, z1, u1, 0f)
            addVert(x0,  hy, z0, x0, 0f, z0, u0, 0f)

            addVert(0f, hy, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            addVert(x1, hy, z1, 0f, 1f, 0f, 0.5f + x1 * 0.5f, 0.5f + z1 * 0.5f)
            addVert(x0, hy, z0, 0f, 1f, 0f, 0.5f + x0 * 0.5f, 0.5f + z0 * 0.5f)

            addVert(0f, -hy, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
            addVert(x0, -hy, z0, 0f, -1f, 0f, 0.5f + x0 * 0.5f, 0.5f + z0 * 0.5f)
            addVert(x1, -hy, z1, 0f, -1f, 0f, 0.5f + x1 * 0.5f, 0.5f + z1 * 0.5f)
        }
        return GlMesh(posList.toFloatArray(), normList.toFloatArray(), uvList.toFloatArray())
    }

    /** Unit sphere radius 1 for fireballs, smoke plumes, foliage, and grenades. */
    fun createSphere(stacks: Int = 7, slices: Int = 10): GlMesh {
        val posList = ArrayList<Float>()
        val normList = ArrayList<Float>()
        val uvList = ArrayList<Float>()

        fun addSphereVert(theta: Float, phi: Float) {
            val sinT = sin(theta)
            val cosT = cos(theta)
            val sinP = sin(phi)
            val cosP = cos(phi)
            val x = sinT * cosP
            val y = cosT
            val z = sinT * sinP
            posList.add(x); posList.add(y); posList.add(z)
            normList.add(x); normList.add(y); normList.add(z)
            uvList.add(phi / (2f * PI.toFloat()))
            uvList.add(theta / PI.toFloat())
        }

        for (i in 0 until stacks) {
            val t0 = (i.toFloat() / stacks) * PI.toFloat()
            val t1 = ((i + 1).toFloat() / stacks) * PI.toFloat()
            for (j in 0 until slices) {
                val p0 = (j.toFloat() / slices) * (2f * PI.toFloat())
                val p1 = ((j + 1).toFloat() / slices) * (2f * PI.toFloat())
                addSphereVert(t0, p0)
                addSphereVert(t1, p0)
                addSphereVert(t1, p1)
                addSphereVert(t0, p0)
                addSphereVert(t1, p1)
                addSphereVert(t0, p1)
            }
        }
        return GlMesh(posList.toFloatArray(), normList.toFloatArray(), uvList.toFloatArray())
    }

    /** Flat circular disc in XZ (radius 1) for explosion scorch marks. */
    fun createDisc(slices: Int = 18): GlMesh {
        val pos = ArrayList<Float>()
        val norm = ArrayList<Float>()
        val uv = ArrayList<Float>()
        for (i in 0 until slices) {
            val a0 = (i.toFloat() / slices) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / slices) * (2f * PI.toFloat())
            val x0 = cos(a0); val z0 = sin(a0)
            val x1 = cos(a1); val z1 = sin(a1)
            pos.add(0f); pos.add(0f); pos.add(0f)
            pos.add(x0); pos.add(0f); pos.add(z0)
            pos.add(x1); pos.add(0f); pos.add(z1)
            repeat(3) { norm.add(0f); norm.add(1f); norm.add(0f) }
            uv.add(0.5f); uv.add(0.5f)
            uv.add(0.5f + x0 * 0.5f); uv.add(0.5f + z0 * 0.5f)
            uv.add(0.5f + x1 * 0.5f); uv.add(0.5f + z1 * 0.5f)
        }
        return GlMesh(pos.toFloatArray(), norm.toFloatArray(), uv.toFloatArray())
    }

    /** Flat expanding ring in XZ (inner 0.72, outer 1.0) for blast shockwaves. */
    fun createShockwaveRing(slices: Int = 28): GlMesh {
        val inner = 0.72f
        val outer = 1.0f
        val pos = ArrayList<Float>()
        val norm = ArrayList<Float>()
        val uv = ArrayList<Float>()
        for (i in 0 until slices) {
            val a0 = (i.toFloat() / slices) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / slices) * (2f * PI.toFloat())
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            pos.add(c0 * inner); pos.add(0f); pos.add(s0 * inner)
            pos.add(c0 * outer); pos.add(0f); pos.add(s0 * outer)
            pos.add(c1 * outer); pos.add(0f); pos.add(s1 * outer)
            pos.add(c0 * inner); pos.add(0f); pos.add(s0 * inner)
            pos.add(c1 * outer); pos.add(0f); pos.add(s1 * outer)
            pos.add(c1 * inner); pos.add(0f); pos.add(s1 * inner)
            repeat(6) {
                norm.add(0f); norm.add(1f); norm.add(0f)
                uv.add(0.5f); uv.add(0.5f)
            }
        }
        return GlMesh(pos.toFloatArray(), norm.toFloatArray(), uv.toFloatArray())
    }

    /** Torus ring in XY plane (for detailed 3D steering wheel inside cockpit). */
    fun createTorus(majorSegs: Int = 20, minorSegs: Int = 8, majorR: Float = 0.22f, minorR: Float = 0.028f): GlMesh {
        val pos = ArrayList<Float>()
        val norm = ArrayList<Float>()
        val uv = ArrayList<Float>()
        fun addPt(u: Float, v: Float) {
            val cu = cos(u); val su = sin(u)
            val cv = cos(v); val sv = sin(v)
            val r = majorR + minorR * cv
            pos.add(r * cu); pos.add(r * su); pos.add(minorR * sv)
            norm.add(cv * cu); norm.add(cv * su); norm.add(sv)
            uv.add(0.5f); uv.add(0.5f)
        }
        for (i in 0 until majorSegs) {
            val u0 = (i.toFloat() / majorSegs) * (2f * PI.toFloat())
            val u1 = ((i + 1).toFloat() / majorSegs) * (2f * PI.toFloat())
            for (j in 0 until minorSegs) {
                val v0 = (j.toFloat() / minorSegs) * (2f * PI.toFloat())
                val v1 = ((j + 1).toFloat() / minorSegs) * (2f * PI.toFloat())
                addPt(u0, v0); addPt(u1, v0); addPt(u1, v1)
                addPt(u0, v0); addPt(u1, v1); addPt(u0, v1)
            }
        }
        return GlMesh(pos.toFloatArray(), norm.toFloatArray(), uv.toFloatArray())
    }

    /** Cone pointing forward along -Z with apex at (0,0,0) for headlight beams. */
    fun createHeadlightCone(slices: Int = 12): GlMesh {
        val posList = ArrayList<Float>()
        val normList = ArrayList<Float>()
        val uvList = ArrayList<Float>()
        val length = 14f
        val radius = 2.6f
        for (i in 0 until slices) {
            val a0 = (i.toFloat() / slices) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / slices) * (2f * PI.toFloat())
            val x0 = cos(a0) * radius; val y0 = sin(a0) * radius
            val x1 = cos(a1) * radius; val y1 = sin(a1) * radius
            posList.add(0f); posList.add(0f); posList.add(0f)
            posList.add(x0); posList.add(y0); posList.add(-length)
            posList.add(x1); posList.add(y1); posList.add(-length)
            repeat(3) {
                normList.add(0f); normList.add(1f); normList.add(0f)
                uvList.add(0.5f); uvList.add(0.5f)
            }
        }
        return GlMesh(posList.toFloatArray(), normList.toFloatArray(), uvList.toFloatArray())
    }

    /** Inverted dome sphere for seamless gradient skybox with clouds, sun/moon, and stars. */
    fun createSkyDome(stacks: Int = 12, slices: Int = 20): GlMesh {
        val pos = ArrayList<Float>()
        val norm = ArrayList<Float>()
        val uv = ArrayList<Float>()
        fun addPt(theta: Float, phi: Float) {
            val st = sin(theta); val ct = cos(theta)
            val sp = sin(phi); val cp = cos(phi)
            val x = st * cp; val y = ct; val z = st * sp
            pos.add(x); pos.add(y); pos.add(z)
            norm.add(0f); norm.add(1f); norm.add(0f)
            uv.add(phi / (2f * PI.toFloat()))
            uv.add((theta / PI.toFloat()).coerceIn(0.01f, 0.99f))
        }
        for (i in 0 until stacks) {
            val t0 = (i.toFloat() / stacks) * PI.toFloat()
            val t1 = ((i + 1).toFloat() / stacks) * PI.toFloat()
            for (j in 0 until slices) {
                val p0 = (j.toFloat() / slices) * (2f * PI.toFloat())
                val p1 = ((j + 1).toFloat() / slices) * (2f * PI.toFloat())
                addPt(t0, p0); addPt(t1, p1); addPt(t1, p0)
                addPt(t0, p0); addPt(t0, p1); addPt(t1, p1)
            }
        }
        return GlMesh(pos.toFloatArray(), norm.toFloatArray(), uv.toFloatArray())
    }

    /** Upright pyramid / spire (base width 1 in XZ, height 1 along Y from -0.5 to 0.5). */
    fun createPyramid(): GlMesh {
        val h = 0.5f
        val pos = floatArrayOf(
            // Front
            -h, -h,  h,   h, -h,  h,   0f, h, 0f,
            // Right
             h, -h,  h,   h, -h, -h,   0f, h, 0f,
            // Back
             h, -h, -h,  -h, -h, -h,   0f, h, 0f,
            // Left
            -h, -h, -h,  -h, -h,  h,   0f, h, 0f
        )
        val norm = floatArrayOf(
            0f, 0.45f, 0.89f,   0f, 0.45f, 0.89f,   0f, 0.45f, 0.89f,
            0.89f, 0.45f, 0f,   0.89f, 0.45f, 0f,   0.89f, 0.45f, 0f,
            0f, 0.45f,-0.89f,   0f, 0.45f,-0.89f,   0f, 0.45f,-0.89f,
           -0.89f, 0.45f, 0f,  -0.89f, 0.45f, 0f,  -0.89f, 0.45f, 0f
        )
        val uv = floatArrayOf(
            0f, 1f, 1f, 1f, 0.5f, 0f,
            0f, 1f, 1f, 1f, 0.5f, 0f,
            0f, 1f, 1f, 1f, 0.5f, 0f,
            0f, 1f, 1f, 1f, 0.5f, 0f
        )
        return GlMesh(pos, norm, uv)
    }

    /** Aerodynamic wedge nose pointing toward -Z for sports/hyper cars. */
    fun createWedge(): GlMesh {
        val h = 0.5f
        val pos = floatArrayOf(
            // Sloped top deck
            -h, -h, -h,   h, -h, -h,   h,  h,  h,
            -h, -h, -h,   h,  h,  h,  -h,  h,  h,
            // Back (+Z)
            -h, -h,  h,   h, -h,  h,   h,  h,  h,
            -h, -h,  h,   h,  h,  h,  -h,  h,  h,
            // Right (+X)
             h, -h,  h,   h, -h, -h,   h,  h,  h,
            // Left (-X)
            -h, -h, -h,  -h, -h,  h,  -h,  h,  h,
            // Bottom (-Y)
            -h, -h, -h,   h, -h, -h,   h, -h,  h,
            -h, -h, -h,   h, -h,  h,  -h, -h,  h
        )
        val norm = floatArrayOf(
            0f, 0.707f, -0.707f,  0f, 0.707f, -0.707f,  0f, 0.707f, -0.707f,
            0f, 0.707f, -0.707f,  0f, 0.707f, -0.707f,  0f, 0.707f, -0.707f,
            0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,
            0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,
            1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,
           -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f,
            0f,-1f, 0f,  0f,-1f, 0f,  0f,-1f, 0f,
            0f,-1f, 0f,  0f,-1f, 0f,  0f,-1f, 0f
        )
        val uv = FloatArray((pos.size / 3) * 2) { 0.5f }
        return GlMesh(pos, norm, uv)
    }
}
