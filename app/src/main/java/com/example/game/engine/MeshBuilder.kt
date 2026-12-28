package com.example.game.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Procedural 3D mesh builder producing clean shaded geometry for the island terrain,
 * ocean, airplane cabin & exterior, passengers, animals, fish, trees, tools, and shelter stages.
 */
class MeshBuilder {
    private val vertices = ArrayList<Float>(1024)
    private val indices = ArrayList<Short>(1024)

    fun addVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float
    ): Short {
        val idx = vertices.size / Mesh.FLOATS_PER_VERTEX
        vertices.add(x)
        vertices.add(y)
        vertices.add(z)
        vertices.add(nx)
        vertices.add(ny)
        vertices.add(nz)
        vertices.add(r)
        vertices.add(g)
        vertices.add(b)
        return idx.toShort()
    }

    fun addTri(a: Short, b: Short, c: Short) {
        indices.add(a)
        indices.add(b)
        indices.add(c)
    }

    fun addQuadFlat(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float
    ) {
        val ux = x1 - x0
        val uy = y1 - y0
        val uz = z1 - z0
        val vx = x2 - x0
        val vy = y2 - y0
        val vz = z2 - z0
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        nx /= len; ny /= len; nz /= len
        val i0 = addVertex(x0, y0, z0, nx, ny, nz, r, g, b)
        val i1 = addVertex(x1, y1, z1, nx, ny, nz, r, g, b)
        val i2 = addVertex(x2, y2, z2, nx, ny, nz, r, g, b)
        val i3 = addVertex(x3, y3, z3, nx, ny, nz, r, g, b)
        addTri(i0, i1, i2)
        addTri(i0, i2, i3)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        // Front (+Z)
        addQuadFlat(
            cx - hx, cy - hy, cz + hz,
            cx + hx, cy - hy, cz + hz,
            cx + hx, cy + hy, cz + hz,
            cx - hx, cy + hy, cz + hz,
            r, g, b
        )
        // Back (-Z)
        addQuadFlat(
            cx + hx, cy - hy, cz - hz,
            cx - hx, cy - hy, cz - hz,
            cx - hx, cy + hy, cz - hz,
            cx + hx, cy + hy, cz - hz,
            r * 0.92f, g * 0.92f, b * 0.92f
        )
        // Right (+X)
        addQuadFlat(
            cx + hx, cy - hy, cz + hz,
            cx + hx, cy - hy, cz - hz,
            cx + hx, cy + hy, cz - hz,
            cx + hx, cy + hy, cz + hz,
            r * 0.96f, g * 0.96f, b * 0.96f
        )
        // Left (-X)
        addQuadFlat(
            cx - hx, cy - hy, cz - hz,
            cx - hx, cy - hy, cz + hz,
            cx - hx, cy + hy, cz + hz,
            cx - hx, cy + hy, cz - hz,
            r * 0.94f, g * 0.94f, b * 0.94f
        )
        // Top (+Y)
        addQuadFlat(
            cx - hx, cy + hy, cz + hz,
            cx + hx, cy + hy, cz + hz,
            cx + hx, cy + hy, cz - hz,
            cx - hx, cy + hy, cz - hz,
            (r * 1.06f).coerceAtMost(1f), (g * 1.06f).coerceAtMost(1f), (b * 1.06f).coerceAtMost(1f)
        )
        // Bottom (-Y)
        addQuadFlat(
            cx - hx, cy - hy, cz - hz,
            cx + hx, cy - hy, cz - hz,
            cx + hx, cy - hy, cz + hz,
            cx - hx, cy - hy, cz + hz,
            r * 0.72f, g * 0.72f, b * 0.72f
        )
    }

    fun addCylinder(
        cx: Float, baseY: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float,
        height: Float,
        segments: Int,
        r: Float, g: Float, b: Float,
        curveOffsetX: Float = 0f,
        curveOffsetZ: Float = 0f,
        capTop: Boolean = true
    ) {
        val topY = baseY + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            val x0b = cx + c0 * radiusBottom
            val z0b = cz + s0 * radiusBottom
            val x1b = cx + c1 * radiusBottom
            val z1b = cz + s1 * radiusBottom

            val x0t = cx + curveOffsetX + c0 * radiusTop
            val z0t = cz + curveOffsetZ + s0 * radiusTop
            val x1t = cx + curveOffsetX + c1 * radiusTop
            val z1t = cz + curveOffsetZ + s1 * radiusTop

            val v0 = addVertex(x0b, baseY, z0b, c0, 0.1f, s0, r, g, b)
            val v1 = addVertex(x1b, baseY, z1b, c1, 0.1f, s1, r, g, b)
            val v2 = addVertex(x1t, topY, z1t, c1, 0.1f, s1, r * 1.05f, g * 1.05f, b * 1.05f)
            val v3 = addVertex(x0t, topY, z0t, c0, 0.1f, s0, r * 1.05f, g * 1.05f, b * 1.05f)
            addTri(v0, v2, v1)
            addTri(v0, v3, v2)

            if (capTop && radiusTop > 0.005f) {
                val center = addVertex(cx + curveOffsetX, topY, cz + curveOffsetZ, 0f, 1f, 0f, r * 1.08f, g * 1.08f, b * 1.08f)
                val t0 = addVertex(x0t, topY, z0t, 0f, 1f, 0f, r * 1.05f, g * 1.05f, b * 1.05f)
                val t1 = addVertex(x1t, topY, z1t, 0f, 1f, 0f, r * 1.05f, g * 1.05f, b * 1.05f)
                addTri(center, t1, t0)
            }
        }
    }

    fun addSphere(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        stacks: Int, slices: Int,
        r: Float, g: Float, b: Float
    ) {
        val base = vertices.size / Mesh.FLOATS_PER_VERTEX
        for (i in 0..stacks) {
            val phi = PI.toFloat() * i / stacks
            val sinP = sin(phi)
            val cosP = cos(phi)
            for (j in 0..slices) {
                val theta = 2f * PI.toFloat() * j / slices
                val sinT = sin(theta)
                val cosT = cos(theta)
                val nx = sinP * cosT
                val ny = cosP
                val nz = sinP * sinT
                val shade = 0.86f + 0.14f * ny
                addVertex(
                    cx + rx * nx, cy + ry * ny, cz + rz * nz,
                    nx, ny, nz,
                    r * shade, g * shade, b * shade
                )
            }
        }
        val stride = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val p0 = (base + i * stride + j).toShort()
                val p1 = (base + i * stride + j + 1).toShort()
                val p2 = (base + (i + 1) * stride + j + 1).toShort()
                val p3 = (base + (i + 1) * stride + j).toShort()
                addTri(p0, p1, p2)
                addTri(p0, p2, p3)
            }
        }
    }

    fun addCone(
        cx: Float, baseY: Float, cz: Float,
        radius: Float, height: Float,
        segments: Int,
        r: Float, g: Float, b: Float
    ) {
        addCylinder(cx, baseY, cz, radius, 0.0f, height, segments, r, g, b, capTop = false)
    }

    fun addDiamondRock(radius: Float, r: Float, g: Float, b: Float) {
        // Faceted low-poly boulder
        val stacks = 5
        val slices = 7
        val base = vertices.size / Mesh.FLOATS_PER_VERTEX
        for (i in 0..stacks) {
            val phi = PI.toFloat() * i / stacks
            for (j in 0..slices) {
                val theta = 2f * PI.toFloat() * j / slices
                val nx = sin(phi) * cos(theta)
                val ny = cos(phi)
                val nz = sin(phi) * sin(theta)
                val jitter = 0.82f + 0.24f * sin(nx * 5f + ny * 3f) * cos(nz * 4f + 0.7f)
                val sx = nx * radius * 1.15f * jitter
                val sy = ny * radius * 0.78f * jitter + radius * 0.42f
                val sz = nz * radius * 1.05f * jitter
                val shade = (0.82f + 0.22f * ny).coerceIn(0.65f, 1.08f)
                addVertex(sx, sy.coerceAtLeast(0f), sz, nx, ny, nz, r * shade, g * shade, b * shade)
            }
        }
        val stride = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val p0 = (base + i * stride + j).toShort()
                val p1 = (base + i * stride + j + 1).toShort()
                val p2 = (base + (i + 1) * stride + j + 1).toShort()
                val p3 = (base + (i + 1) * stride + j).toShort()
                addTri(p0, p1, p2)
                addTri(p0, p2, p3)
            }
        }
    }

    fun build(): Mesh {
        val vArr = FloatArray(vertices.size)
        for (i in vertices.indices) vArr[i] = vertices[i]
        val iArr = ShortArray(indices.size)
        for (i in indices.indices) iArr[i] = indices[i]
        return Mesh(vArr, iArr)
    }

    companion object {
        fun buildTerrainMesh(gridSize: Int = 82, halfSize: Float = IslandTerrain.WORLD_HALF_SIZE): Mesh {
            val mb = MeshBuilder()
            val step = (halfSize * 2f) / gridSize
            for (gz in 0..gridSize) {
                for (gx in 0..gridSize) {
                    val x = -halfSize + gx * step
                    val z = -halfSize + gz * step
                    val y = IslandTerrain.getHeight(x, z)
                    val n = IslandTerrain.getNormal(x, z)
                    val c = IslandTerrain.getTerrainColor(x, y, z, n[1])
                    mb.addVertex(x, y, z, n[0], n[1], n[2], c[0], c[1], c[2])
                }
            }
            val stride = gridSize + 1
            for (gz in 0 until gridSize) {
                for (gx in 0 until gridSize) {
                    val i0 = (gz * stride + gx).toShort()
                    val i1 = (gz * stride + gx + 1).toShort()
                    val i2 = ((gz + 1) * stride + gx + 1).toShort()
                    val i3 = ((gz + 1) * stride + gx).toShort()
                    mb.addTri(i0, i3, i2)
                    mb.addTri(i0, i2, i1)
                }
            }
            return mb.build()
        }

        fun buildWaterMesh(gridSize: Int = 64, halfSize: Float = 96f): Mesh {
            val mb = MeshBuilder()
            val step = (halfSize * 2f) / gridSize
            for (gz in 0..gridSize) {
                for (gx in 0..gridSize) {
                    val x = -halfSize + gx * step
                    val z = -halfSize + gz * step
                    mb.addVertex(x, IslandTerrain.WATER_LEVEL, z, 0f, 1f, 0f, 0.1f, 0.65f, 0.72f)
                }
            }
            val stride = gridSize + 1
            for (gz in 0 until gridSize) {
                for (gx in 0 until gridSize) {
                    val i0 = (gz * stride + gx).toShort()
                    val i1 = (gz * stride + gx + 1).toShort()
                    val i2 = ((gz + 1) * stride + gx + 1).toShort()
                    val i3 = ((gz + 1) * stride + gx).toShort()
                    mb.addTri(i0, i3, i2)
                    mb.addTri(i0, i2, i1)
                }
            }
            return mb.build()
        }

        fun buildPalmTree(): Mesh {
            val mb = MeshBuilder()
            // Curved segmented trunk
            var curX = 0f
            var curZ = 0f
            val segments = 5
            val segH = 1.05f
            for (s in 0 until segments) {
                val rBot = 0.29f - s * 0.032f
                val rTop = 0.258f - s * 0.032f
                val driftX = 0.16f + s * 0.03f
                val shade = if (s % 2 == 0) 1f else 0.90f
                mb.addCylinder(
                    curX, s * segH, curZ,
                    rBot, rTop, segH + 0.04f, 7,
                    0.50f * shade, 0.34f * shade, 0.19f * shade,
                    curveOffsetX = driftX
                )
                curX += driftX
            }
            val topY = segments * segH
            // Hanging coconuts!
            mb.addSphere(curX + 0.24f, topY - 0.18f, curZ + 0.14f, 0.18f, 0.20f, 0.18f, 5, 6, 0.36f, 0.23f, 0.10f)
            mb.addSphere(curX - 0.18f, topY - 0.22f, curZ + 0.20f, 0.17f, 0.19f, 0.17f, 5, 6, 0.32f, 0.20f, 0.09f)
            mb.addSphere(curX + 0.04f, topY - 0.24f, curZ - 0.24f, 0.17f, 0.19f, 0.17f, 5, 6, 0.38f, 0.25f, 0.11f)

            // 7 drooping palm fronds around the crown
            val fronds = 7
            for (f in 0 until fronds) {
                val angle = (f.toFloat() / fronds) * 2f * PI.toFloat()
                val dirX = cos(angle)
                val dirZ = sin(angle)
                val perpX = -dirZ
                val perpZ = dirX
                val greenR = if (f % 2 == 0) 0.16f else 0.21f
                val greenG = if (f % 2 == 0) 0.56f else 0.64f
                val greenB = if (f % 2 == 0) 0.18f else 0.21f

                // Segment 1 (arch up)
                val midX = curX + dirX * 1.45f
                val midY = topY + 0.55f
                val midZ = curZ + dirZ * 1.45f
                val w1 = 0.42f
                mb.addQuadFlat(
                    curX - perpX * 0.12f, topY + 0.08f, curZ - perpZ * 0.12f,
                    curX + perpX * 0.12f, topY + 0.08f, curZ + perpZ * 0.12f,
                    midX + perpX * w1, midY, midZ + perpZ * w1,
                    midX - perpX * w1, midY, midZ - perpZ * w1,
                    greenR, greenG, greenB
                )
                // Segment 2 (droop down)
                val tipX = curX + dirX * 2.9f
                val tipY = topY - 0.58f
                val tipZ = curZ + dirZ * 2.9f
                mb.addQuadFlat(
                    midX - perpX * w1, midY, midZ - perpZ * w1,
                    midX + perpX * w1, midY, midZ + perpZ * w1,
                    tipX + perpX * 0.08f, tipY, tipZ + perpZ * 0.08f,
                    tipX - perpX * 0.08f, tipY, tipZ - perpZ * 0.08f,
                    greenR * 0.9f, greenG * 0.95f, greenB * 0.9f
                )
            }
            return mb.build()
        }

        fun buildJungleTree(): Mesh {
            val mb = MeshBuilder()
            mb.addCylinder(0f, 0f, 0f, 0.34f, 0.22f, 3.1f, 7, 0.42f, 0.27f, 0.15f)
            mb.addCone(0f, 2.2f, 0f, 1.9f, 2.4f, 7, 0.12f, 0.42f, 0.18f)
            mb.addCone(0f, 3.6f, 0f, 1.45f, 2.1f, 7, 0.15f, 0.50f, 0.20f)
            mb.addCone(0f, 4.8f, 0f, 0.98f, 1.7f, 7, 0.18f, 0.58f, 0.24f)
            return mb.build()
        }

        fun buildBush(): Mesh {
            val mb = MeshBuilder()
            mb.addSphere(0f, 0.38f, 0f, 0.62f, 0.46f, 0.58f, 5, 7, 0.18f, 0.50f, 0.19f)
            mb.addSphere(0.36f, 0.28f, 0.22f, 0.42f, 0.32f, 0.40f, 5, 6, 0.22f, 0.56f, 0.21f)
            mb.addSphere(-0.34f, 0.30f, -0.18f, 0.40f, 0.32f, 0.38f, 5, 6, 0.16f, 0.45f, 0.17f)
            return mb.build()
        }

        fun buildLuggageCrate(): Mesh {
            val mb = MeshBuilder()
            // Aluminum/orange survival airline crate
            mb.addBox(0f, 0.36f, 0f, 1.05f, 0.72f, 0.78f, 0.86f, 0.42f, 0.16f)
            mb.addBox(0f, 0.36f, 0f, 1.08f, 0.12f, 0.81f, 0.85f, 0.86f, 0.88f)
            mb.addBox(0f, 0.74f, 0f, 0.42f, 0.08f, 0.14f, 0.22f, 0.24f, 0.26f)
            return mb.build()
        }

        fun buildDriftwood(): Mesh {
            val mb = MeshBuilder()
            mb.addBox(0f, 0.13f, 0f, 1.55f, 0.22f, 0.24f, 0.52f, 0.38f, 0.24f)
            mb.addBox(0.32f, 0.22f, 0.18f, 0.82f, 0.16f, 0.18f, 0.46f, 0.33f, 0.20f)
            return mb.build()
        }

        fun buildBoar(): Mesh {
            val mb = MeshBuilder()
            // Sturdy wild boar facing +Z
            mb.addBox(0f, 0.52f, 0f, 0.62f, 0.52f, 1.12f, 0.36f, 0.24f, 0.17f) // body
            mb.addBox(0f, 0.56f, 0.68f, 0.46f, 0.40f, 0.48f, 0.32f, 0.21f, 0.15f) // head
            mb.addBox(0f, 0.46f, 0.96f, 0.28f, 0.22f, 0.20f, 0.68f, 0.48f, 0.44f) // snout
            // Tusks
            mb.addBox(0.16f, 0.44f, 0.96f, 0.06f, 0.18f, 0.08f, 0.95f, 0.93f, 0.86f)
            mb.addBox(-0.16f, 0.44f, 0.96f, 0.06f, 0.18f, 0.08f, 0.95f, 0.93f, 0.86f)
            // Ears
            mb.addBox(0.18f, 0.80f, 0.60f, 0.10f, 0.14f, 0.10f, 0.28f, 0.18f, 0.12f)
            mb.addBox(-0.18f, 0.80f, 0.60f, 0.10f, 0.14f, 0.10f, 0.28f, 0.18f, 0.12f)
            // Dark dorsal ridge
            mb.addBox(0f, 0.81f, -0.04f, 0.16f, 0.12f, 0.92f, 0.20f, 0.13f, 0.09f)
            // Legs
            mb.addBox(0.20f, 0.18f, 0.36f, 0.14f, 0.36f, 0.14f, 0.25f, 0.16f, 0.11f)
            mb.addBox(-0.20f, 0.18f, 0.36f, 0.14f, 0.36f, 0.14f, 0.25f, 0.16f, 0.11f)
            mb.addBox(0.20f, 0.18f, -0.36f, 0.14f, 0.36f, 0.14f, 0.25f, 0.16f, 0.11f)
            mb.addBox(-0.20f, 0.18f, -0.36f, 0.14f, 0.36f, 0.14f, 0.25f, 0.16f, 0.11f)
            // Eyes
            mb.addBox(0.22f, 0.62f, 0.82f, 0.05f, 0.06f, 0.06f, 0.08f, 0.06f, 0.05f)
            mb.addBox(-0.22f, 0.62f, 0.82f, 0.05f, 0.06f, 0.06f, 0.08f, 0.06f, 0.05f)
            return mb.build()
        }

        fun buildRabbit(): Mesh {
            val mb = MeshBuilder()
            mb.addSphere(0f, 0.26f, 0f, 0.22f, 0.22f, 0.30f, 5, 6, 0.82f, 0.77f, 0.68f)
            mb.addSphere(0f, 0.42f, 0.22f, 0.16f, 0.15f, 0.18f, 5, 6, 0.86f, 0.81f, 0.72f)
            mb.addBox(0.07f, 0.64f, 0.16f, 0.05f, 0.28f, 0.08f, 0.86f, 0.78f, 0.72f)
            mb.addBox(-0.07f, 0.64f, 0.16f, 0.05f, 0.28f, 0.08f, 0.86f, 0.78f, 0.72f)
            mb.addSphere(0f, 0.24f, -0.30f, 0.09f, 0.09f, 0.09f, 4, 5, 0.96f, 0.95f, 0.92f)
            return mb.build()
        }

        fun buildCrab(): Mesh {
            val mb = MeshBuilder()
            mb.addBox(0f, 0.14f, 0f, 0.46f, 0.16f, 0.34f, 0.86f, 0.26f, 0.18f)
            // Claws
            mb.addBox(0.32f, 0.16f, 0.24f, 0.18f, 0.14f, 0.22f, 0.92f, 0.32f, 0.20f)
            mb.addBox(-0.32f, 0.16f, 0.24f, 0.18f, 0.14f, 0.22f, 0.92f, 0.32f, 0.20f)
            // Legs
            for (s in -1..1) {
                val lz = s * 0.12f
                mb.addBox(0.32f, 0.06f, lz, 0.24f, 0.05f, 0.05f, 0.75f, 0.20f, 0.14f)
                mb.addBox(-0.32f, 0.06f, lz, 0.24f, 0.05f, 0.05f, 0.75f, 0.20f, 0.14f)
            }
            // Eye stalks
            mb.addBox(0.11f, 0.27f, 0.14f, 0.05f, 0.12f, 0.05f, 0.1f, 0.1f, 0.1f)
            mb.addBox(-0.11f, 0.27f, 0.14f, 0.05f, 0.12f, 0.05f, 0.1f, 0.1f, 0.1f)
            return mb.build()
        }

        fun buildFish(r: Float, g: Float, b: Float): Mesh {
            val mb = MeshBuilder()
            // Sleek tropical fish facing +Z
            mb.addSphere(0f, 0f, 0f, 0.12f, 0.19f, 0.38f, 5, 7, r, g, b)
            // White reef stripe
            mb.addBox(0f, 0f, 0.02f, 0.24f, 0.26f, 0.09f, 0.98f, 0.98f, 0.95f)
            // Dorsal fin
            mb.addBox(0f, 0.22f, -0.05f, 0.04f, 0.14f, 0.28f, r * 0.9f, g * 0.85f, b * 0.8f)
            // Tail fin
            mb.addQuadFlat(
                0f, 0f, -0.32f,
                0f, 0.20f, -0.60f,
                0f, -0.20f, -0.60f,
                0f, 0f, -0.32f,
                r * 1.05f, g * 0.92f, b * 0.8f
            )
            mb.addQuadFlat(
                0f, 0f, -0.32f,
                0f, -0.20f, -0.60f,
                0f, 0.20f, -0.60f,
                0f, 0f, -0.32f,
                r * 1.05f, g * 0.92f, b * 0.8f
            )
            return mb.build()
        }

        fun buildSeagull(): Mesh {
            val mb = MeshBuilder()
            mb.addBox(0f, 0f, 0f, 0.20f, 0.14f, 0.56f, 0.96f, 0.96f, 0.94f)
            mb.addBox(0f, 0.04f, 0.34f, 0.08f, 0.06f, 0.18f, 0.94f, 0.68f, 0.18f)
            // Swept wings
            mb.addQuadFlat(0.1f, 0.04f, 0.14f, 0.85f, 0.20f, -0.02f, 0.85f, 0.20f, -0.20f, 0.1f, 0.04f, -0.14f, 0.90f, 0.92f, 0.94f)
            mb.addQuadFlat(-0.1f, 0.04f, -0.14f, -0.85f, 0.20f, -0.20f, -0.85f, 0.20f, -0.02f, -0.1f, 0.04f, 0.14f, 0.90f, 0.92f, 0.94f)
            mb.addBox(0.95f, 0.19f, -0.11f, 0.24f, 0.04f, 0.16f, 0.22f, 0.24f, 0.28f)
            mb.addBox(-0.95f, 0.19f, -0.11f, 0.24f, 0.04f, 0.16f, 0.22f, 0.24f, 0.28f)
            return mb.build()
        }

        fun buildCampfire(): Mesh {
            val mb = MeshBuilder()
            // Ring of stones
            for (i in 0 until 8) {
                val a = (i.toFloat() / 8f) * 2f * PI.toFloat()
                mb.addBox(cos(a) * 0.62f, 0.11f, sin(a) * 0.62f, 0.28f, 0.22f, 0.26f, 0.48f, 0.47f, 0.45f)
            }
            // Crossed logs
            mb.addBox(0f, 0.16f, 0f, 0.98f, 0.16f, 0.18f, 0.42f, 0.26f, 0.13f)
            mb.addBox(0f, 0.26f, 0f, 0.18f, 0.16f, 0.96f, 0.36f, 0.22f, 0.11f)
            return mb.build()
        }

        fun buildFlame(): Mesh {
            val mb = MeshBuilder()
            mb.addCone(0f, 0f, 0f, 0.30f, 0.78f, 6, 1.0f, 0.48f, 0.10f)
            mb.addCone(0.05f, 0.08f, -0.04f, 0.18f, 0.56f, 5, 1.0f, 0.85f, 0.22f)
            return mb.build()
        }

        fun buildPlaneWreckage(): Mesh {
            val mb = MeshBuilder()
            // Broken commercial fuselage hull lying on beach along X axis
            // Main outer cylinder shell segments
            val length = 11.2f
            val segs = 12
            val radius = 2.05f
            for (i in 0 until segs) {
                val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
                val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
                val y0 = sin(a0) * radius + 1.15f
                val z0 = cos(a0) * radius
                val y1 = sin(a1) * radius + 1.15f
                val z1 = cos(a1) * radius
                if (y0 < -0.5f && y1 < -0.5f) continue
                val isStripe = i == 0 || i == 6
                val r = if (isStripe) 0.90f else 0.91f
                val g = if (isStripe) 0.34f else 0.92f
                val b = if (isStripe) 0.16f else 0.93f
                mb.addQuadFlat(
                    -length * 0.5f, y0, z0,
                    length * 0.5f, y0, z0,
                    length * 0.5f, y1, z1,
                    -length * 0.5f, y1, z1,
                    r, g, b
                )
            }
            // Dark jagged interior cabin bulkhead
            mb.addBox(-5.4f, 1.2f, 0f, 0.4f, 3.2f, 3.4f, 0.18f, 0.20f, 0.22f)
            // Broken left wing tilted up
            mb.addBox(-1.2f, 1.1f, -5.2f, 3.1f, 0.24f, 7.6f, 0.85f, 0.86f, 0.88f)
            // Damaged engine pod on wing
            mb.addCylinder(-0.5f, 0.25f, -4.4f, 0.62f, 0.55f, 2.2f, 8, 0.78f, 0.28f, 0.15f)
            // Iconic tilted orange & white tailfin!
            mb.addQuadFlat(
                -5.6f, 2.5f, 0f,
                -2.6f, 2.5f, 0f,
                -4.1f, 6.2f, 0f,
                -5.7f, 5.8f, 0f,
                0.91f, 0.34f, 0.14f
            )
            mb.addQuadFlat(
                -5.7f, 5.8f, 0f,
                -4.1f, 6.2f, 0f,
                -2.6f, 2.5f, 0f,
                -5.6f, 2.5f, 0f,
                0.91f, 0.34f, 0.14f
            )
            return mb.build()
        }

        fun buildShelterStage(stage: Int): Mesh {
            val mb = MeshBuilder()
            val w = 4.4f
            val d = 4.0f
            val hw = w * 0.5f
            val hd = d * 0.5f
            val pillarH = 2.65f

            if (stage == 0) {
                // Blueprint marker stakes on the ground
                val cR = 0.22f; val cG = 0.88f; val cB = 0.82f
                mb.addBox(-hw, 0.35f, -hd, 0.16f, 0.7f, 0.16f, cR, cG, cB)
                mb.addBox(hw, 0.35f, -hd, 0.16f, 0.7f, 0.16f, cR, cG, cB)
                mb.addBox(-hw, 0.35f, hd, 0.16f, 0.7f, 0.16f, cR, cG, cB)
                mb.addBox(hw, 0.35f, hd, 0.16f, 0.7f, 0.16f, cR, cG, cB)
                // Perimeter string line bars
                mb.addBox(0f, 0.12f, -hd, w, 0.06f, 0.08f, cR, cG, cB)
                mb.addBox(0f, 0.12f, hd, w, 0.06f, 0.08f, cR, cG, cB)
                mb.addBox(-hw, 0.12f, 0f, 0.08f, 0.06f, d, cR, cG, cB)
                mb.addBox(hw, 0.12f, 0f, 0.08f, 0.06f, d, cR, cG, cB)
                return mb.build()
            }

            // Stage >= 1: Raised wooden deck + 4 corner logs + ridge beam
            mb.addBox(0f, 0.16f, 0f, w, 0.26f, d, 0.56f, 0.39f, 0.22f)
            mb.addCylinder(-hw + 0.18f, 0f, -hd + 0.18f, 0.14f, 0.13f, pillarH, 7, 0.44f, 0.28f, 0.14f)
            mb.addCylinder(hw - 0.18f, 0f, -hd + 0.18f, 0.14f, 0.13f, pillarH, 7, 0.44f, 0.28f, 0.14f)
            mb.addCylinder(-hw + 0.18f, 0f, hd - 0.18f, 0.14f, 0.13f, pillarH, 7, 0.44f, 0.28f, 0.14f)
            mb.addCylinder(hw - 0.18f, 0f, hd - 0.18f, 0.14f, 0.13f, pillarH, 7, 0.44f, 0.28f, 0.14f)
            // Top horizontal beams
            mb.addBox(0f, pillarH, -hd + 0.18f, w, 0.16f, 0.16f, 0.46f, 0.30f, 0.15f)
            mb.addBox(0f, pillarH, hd - 0.18f, w, 0.16f, 0.16f, 0.46f, 0.30f, 0.15f)
            mb.addBox(-hw + 0.18f, pillarH, 0f, 0.16f, 0.16f, d, 0.46f, 0.30f, 0.15f)
            mb.addBox(hw - 0.18f, pillarH, 0f, 0.16f, 0.16f, d, 0.46f, 0.30f, 0.15f)

            if (stage >= 2) {
                // Stage 2: Sturdy wooden log walls (left, right, back, and front doorway sides)
                val wallH = pillarH - 0.25f
                val wallY = 0.28f + wallH * 0.5f
                mb.addBox(-hw + 0.14f, wallY, 0f, 0.18f, wallH, d - 0.36f, 0.50f, 0.34f, 0.19f)
                mb.addBox(hw - 0.14f, wallY, 0f, 0.18f, wallH, d - 0.36f, 0.50f, 0.34f, 0.19f)
                mb.addBox(0f, wallY, -hd + 0.14f, w - 0.36f, wallH, 0.18f, 0.48f, 0.32f, 0.18f)
                // Front wall flanking doorway
                mb.addBox(-1.35f, wallY, hd - 0.14f, 1.45f, wallH, 0.18f, 0.52f, 0.36f, 0.20f)
                mb.addBox(1.35f, wallY, hd - 0.14f, 1.45f, wallH, 0.18f, 0.52f, 0.36f, 0.20f)
                // Woven fiber bed mat inside
                mb.addBox(-1.05f, 0.36f, -0.75f, 1.35f, 0.16f, 1.95f, 0.80f, 0.68f, 0.42f)
            }

            if (stage >= 3) {
                // Stage 3: Pitched thatched palm-leaf roof + ridge pole + hanging warm lantern
                val ridgeY = pillarH + 1.35f
                val eaveX = hw + 0.55f
                val eaveY = pillarH - 0.22f
                val roofZ = hd + 0.55f
                // Left roof slope
                mb.addQuadFlat(
                    -eaveX, eaveY, roofZ,
                    0f, ridgeY, roofZ,
                    0f, ridgeY, -roofZ,
                    -eaveX, eaveY, -roofZ,
                    0.74f, 0.58f, 0.26f
                )
                mb.addQuadFlat(
                    -eaveX, eaveY, -roofZ,
                    0f, ridgeY, -roofZ,
                    0f, ridgeY, roofZ,
                    -eaveX, eaveY, roofZ,
                    0.56f, 0.42f, 0.18f
                )
                // Right roof slope
                mb.addQuadFlat(
                    0f, ridgeY, roofZ,
                    eaveX, eaveY, roofZ,
                    eaveX, eaveY, -roofZ,
                    0f, ridgeY, -roofZ,
                    0.78f, 0.62f, 0.28f
                )
                mb.addQuadFlat(
                    0f, ridgeY, -roofZ,
                    eaveX, eaveY, -roofZ,
                    eaveX, eaveY, roofZ,
                    0f, ridgeY, roofZ,
                    0.56f, 0.42f, 0.18f
                )
                // Ridge beam
                mb.addBox(0f, ridgeY + 0.04f, 0f, 0.26f, 0.22f, roofZ * 2f + 0.1f, 0.34f, 0.23f, 0.12f)
                // Lantern above doorway
                mb.addBox(0f, pillarH - 0.32f, hd + 0.25f, 0.28f, 0.34f, 0.28f, 1.0f, 0.80f, 0.28f)
            }
            return mb.build()
        }

        fun buildCabinInterior(): Mesh {
            val mb = MeshBuilder()
            // Commercial airliner cabin along Z axis (front cockpit = -Z, rear = +Z)
            val halfLen = 10.5f
            val floorY = 0f
            val ceilingY = 2.65f
            val halfW = 2.15f

            // Carpeted aisle floor
            mb.addBox(0f, floorY - 0.05f, 0f, halfW * 2f + 0.4f, 0.1f, halfLen * 2f, 0.22f, 0.27f, 0.34f)
            // Center red-accent runner strip
            mb.addBox(0f, floorY + 0.01f, 0f, 0.68f, 0.02f, halfLen * 2f, 0.28f, 0.34f, 0.43f)

            // Curved ceiling arch
            mb.addBox(0f, ceilingY + 0.08f, 0f, halfW * 1.9f, 0.18f, halfLen * 2f, 0.88f, 0.89f, 0.91f)

            // Overhead luggage bins left & right
            mb.addBox(-1.38f, 2.22f, 0f, 1.25f, 0.56f, halfLen * 2f, 0.82f, 0.84f, 0.88f)
            mb.addBox(1.38f, 2.22f, 0f, 1.25f, 0.56f, halfLen * 2f, 0.82f, 0.84f, 0.88f)

            // Cabin walls with real window cutouts so sky/clouds/burning wing are visible!
            val sidePositions = floatArrayOf(-halfW, halfW)
            for (sx in sidePositions) {
                // Lower wall below windows
                mb.addBox(sx, 0.55f, 0f, 0.18f, 1.15f, halfLen * 2f, 0.84f, 0.86f, 0.89f)
                // Upper wall above windows
                mb.addBox(sx, 2.22f, 0f, 0.18f, 0.95f, halfLen * 2f, 0.86f, 0.88f, 0.90f)
                // Vertical window mullions creating bright oval/rect windows along cabin
                var wz = -halfLen
                while (wz <= halfLen) {
                    mb.addBox(sx, 1.48f, wz, 0.22f, 0.82f, 0.62f, 0.88f, 0.89f, 0.92f)
                    wz += 1.65f
                }
            }

            // Cockpit bulkhead & door ahead (-Z)
            mb.addBox(-1.3f, 1.35f, -halfLen, 1.7f, 2.7f, 0.24f, 0.76f, 0.79f, 0.82f)
            mb.addBox(1.3f, 1.35f, -halfLen, 1.7f, 2.7f, 0.24f, 0.76f, 0.79f, 0.82f)
            mb.addBox(0f, 2.38f, -halfLen, 1.0f, 0.65f, 0.24f, 0.76f, 0.79f, 0.82f)
            // Cockpit door with warning sign
            mb.addBox(0f, 1.08f, -halfLen + 0.04f, 0.96f, 2.15f, 0.12f, 0.34f, 0.39f, 0.46f)
            mb.addBox(0f, 1.82f, -halfLen + 0.12f, 0.56f, 0.16f, 0.04f, 0.92f, 0.32f, 0.20f)

            // Rear bulkhead (+Z)
            mb.addBox(0f, 1.35f, halfLen, halfW * 2f, 2.7f, 0.24f, 0.78f, 0.80f, 0.84f)

            // Rows of airplane seats (2 on left, 2 on right)
            val seatZs = floatArrayOf(-8.0f, -6.2f, -4.4f, -2.6f, -0.8f, 1.0f, 2.8f, 4.6f, 6.4f)
            val seatXs = floatArrayOf(-1.62f, -0.96f, 0.96f, 1.62f)
            for (rz in seatZs) {
                for (rx in seatXs) {
                    // Seat cushion
                    mb.addBox(rx, 0.48f, rz, 0.54f, 0.16f, 0.52f, 0.14f, 0.31f, 0.50f)
                    // Seat backrest
                    mb.addBox(rx, 0.98f, rz + 0.22f, 0.52f, 0.92f, 0.14f, 0.16f, 0.34f, 0.54f)
                    // White headrest cover
                    mb.addBox(rx, 1.30f, rz + 0.14f, 0.42f, 0.26f, 0.06f, 0.92f, 0.93f, 0.95f)
                    // Armrests
                    mb.addBox(rx - 0.28f, 0.68f, rz, 0.06f, 0.08f, 0.44f, 0.24f, 0.26f, 0.30f)
                    mb.addBox(rx + 0.28f, 0.68f, rz, 0.06f, 0.08f, 0.44f, 0.24f, 0.26f, 0.30f)
                }
            }
            return mb.build()
        }

        fun buildPlaneExteriorWing(): Mesh {
            val mb = MeshBuilder()
            // Right wing visible outside cabin windows
            mb.addBox(6.8f, 0.85f, -1.6f, 10.2f, 0.26f, 3.4f, 0.88f, 0.89f, 0.91f)
            // Engine pylon & nacelle
            mb.addBox(4.8f, 0.55f, -2.1f, 0.42f, 0.72f, 1.4f, 0.70f, 0.72f, 0.75f)
            mb.addCylinder(4.8f, 0.10f, -3.5f, 0.68f, 0.62f, 2.5f, 10, 0.90f, 0.36f, 0.16f)
            // Left wing too
            mb.addBox(-6.8f, 0.85f, -1.6f, 10.2f, 0.26f, 3.4f, 0.88f, 0.89f, 0.91f)
            mb.addCylinder(-4.8f, 0.10f, -3.5f, 0.68f, 0.62f, 2.5f, 10, 0.90f, 0.36f, 0.16f)
            return mb.build()
        }

        fun buildPassenger(shirtR: Float, shirtG: Float, shirtB: Float, hairR: Float, hairG: Float, hairB: Float): Mesh {
            val mb = MeshBuilder()
            // Seated passenger torso
            mb.addBox(0f, 0.86f, 0f, 0.40f, 0.58f, 0.26f, shirtR, shirtG, shirtB)
            // Shoulders/arms
            mb.addBox(-0.25f, 0.88f, -0.06f, 0.14f, 0.44f, 0.16f, shirtR * 0.92f, shirtG * 0.92f, shirtB * 0.92f)
            mb.addBox(0.25f, 0.88f, -0.06f, 0.14f, 0.44f, 0.16f, shirtR * 0.92f, shirtG * 0.92f, shirtB * 0.92f)
            // Head
            mb.addSphere(0f, 1.32f, -0.02f, 0.17f, 0.19f, 0.17f, 5, 6, 0.88f, 0.70f, 0.55f)
            // Hair cap
            mb.addSphere(0f, 1.40f, 0.01f, 0.18f, 0.13f, 0.18f, 4, 6, hairR, hairG, hairB)
            return mb.build()
        }

        fun buildFullAirliner(): Mesh {
            val mb = MeshBuilder()
            // Sleek commercial jet for the title screen orbit & falling dive view
            mb.addCylinder(0f, 0f, -5.5f, 1.35f, 1.35f, 11f, 10, 0.94f, 0.95f, 0.96f)
            mb.addBox(0f, 0f, 0f, 2.72f, 0.40f, 10.6f, 0.90f, 0.34f, 0.15f)
            // Cockpit nosecone
            mb.addSphere(0f, 0f, -5.6f, 1.30f, 1.25f, 2.1f, 6, 8, 0.94f, 0.95f, 0.96f)
            mb.addBox(0f, 0.42f, -6.5f, 1.15f, 0.36f, 0.78f, 0.10f, 0.18f, 0.28f)
            // Main wings
            mb.addBox(0f, -0.25f, -0.6f, 17.5f, 0.28f, 2.8f, 0.88f, 0.90f, 0.92f)
            // Tail wings
            mb.addBox(0f, 0.42f, 4.9f, 6.2f, 0.22f, 1.5f, 0.88f, 0.90f, 0.92f)
            // Orange vertical stabilizer fin
            mb.addQuadFlat(
                0f, 0.9f, 3.2f,
                0f, 0.9f, 5.8f,
                0f, 4.1f, 6.0f,
                0f, 3.8f, 4.6f,
                0.92f, 0.34f, 0.15f
            )
            mb.addQuadFlat(
                0f, 3.8f, 4.6f,
                0f, 4.1f, 6.0f,
                0f, 0.9f, 5.8f,
                0f, 0.9f, 3.2f,
                0.92f, 0.34f, 0.15f
            )
            // Twin wing engines
            mb.addCylinder(3.8f, -0.78f, -2.1f, 0.56f, 0.50f, 2.3f, 8, 0.90f, 0.35f, 0.15f)
            mb.addCylinder(-3.8f, -0.78f, -2.1f, 0.56f, 0.50f, 2.3f, 8, 0.90f, 0.35f, 0.15f)
            return mb.build()
        }

        fun buildCloud(): Mesh {
            val mb = MeshBuilder()
            mb.addSphere(0f, 0f, 0f, 2.8f, 1.15f, 2.0f, 5, 7, 0.98f, 0.98f, 1.0f)
            mb.addSphere(2.1f, -0.25f, 0.4f, 2.0f, 0.92f, 1.6f, 4, 6, 0.95f, 0.96f, 0.99f)
            mb.addSphere(-2.2f, -0.2f, -0.3f, 2.1f, 0.95f, 1.7f, 4, 6, 0.95f, 0.96f, 0.99f)
            return mb.build()
        }

        fun buildCube(size: Float = 1f, r: Float = 1f, g: Float = 1f, b: Float = 1f): Mesh {
            val mb = MeshBuilder()
            mb.addBox(0f, 0f, 0f, size, size, size, r, g, b)
            return mb.build()
        }

        fun buildStoneAxe(): Mesh {
            val mb = MeshBuilder()
            // Wooden handle
            mb.addBox(0f, 0.25f, 0f, 0.08f, 0.78f, 0.09f, 0.54f, 0.35f, 0.18f)
            // Fiber binding
            mb.addBox(0f, 0.52f, 0f, 0.13f, 0.14f, 0.14f, 0.78f, 0.68f, 0.44f)
            // Sharp chipped stone blade
            mb.addBox(0.16f, 0.54f, 0f, 0.30f, 0.24f, 0.07f, 0.52f, 0.55f, 0.58f)
            return mb.build()
        }

        fun buildSpear(): Mesh {
            val mb = MeshBuilder()
            mb.addBox(0f, 0.30f, 0f, 0.06f, 1.45f, 0.06f, 0.52f, 0.34f, 0.18f)
            mb.addCone(0f, 1.0f, 0f, 0.09f, 0.34f, 4, 0.58f, 0.61f, 0.64f)
            mb.addBox(0f, 0.98f, 0f, 0.10f, 0.10f, 0.10f, 0.80f, 0.68f, 0.42f)
            return mb.build()
        }

        fun buildHand(): Mesh {
            val mb = MeshBuilder()
            mb.addBox(0f, 0.16f, 0f, 0.16f, 0.36f, 0.16f, 0.86f, 0.68f, 0.52f)
            mb.addBox(0f, 0.36f, -0.02f, 0.19f, 0.18f, 0.19f, 0.84f, 0.65f, 0.49f)
            return mb.build()
        }
    }
}
