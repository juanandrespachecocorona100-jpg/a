package com.example.game.engine

import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Deterministic heightmap shared between 3D terrain mesh generation and physics/entity placement.
 * Guarantees trees, rocks, luggage, animals, plane wreckage, shelter, and player feet align cleanly.
 */
object IslandTerrain {
    const val WORLD_HALF_SIZE = 58f
    const val WATER_LEVEL = 0.0f
    const val LAGOON_CENTER_X = -10.5f
    const val LAGOON_CENTER_Z = 4.5f
    const val LAGOON_RADIUS = 7.8f

    const val WRECK_X = 8.5f
    const val WRECK_Z = 18.0f

    const val SHELTER_X = 2.0f
    const val SHELTER_Z = 10.5f

    const val PLAYER_START_X = 11.5f
    const val PLAYER_START_Z = 21.8f

    fun getHeight(x: Float, z: Float): Float {
        // Primary island radial falloff with organic lobes
        val r = sqrt(x * x + z * z)
        val angle = kotlin.math.atan2(z, x)
        val lobe = 1.0f + 0.14f * sin(angle * 3f + 0.6f) + 0.08f * cos(angle * 5f - 0.9f)
        val normR = r / (37f * lobe)

        var h = 7.6f * exp(-normR * normR * 2.15f) - 2.3f

        // Gentle rolling hills across interior
        val hills = 1.65f * sin(x * 0.11f + 0.4f) * cos(z * 0.10f - 0.3f) +
            0.85f * sin(x * 0.21f - z * 0.16f) +
            0.40f * cos(x * 0.33f + z * 0.28f)
        val inlandMask = clamp((1.12f - normR) * 1.4f, 0f, 1f)
        h += hills * inlandMask

        // Elevated volcanic ridge in the back-north area for dramatic silhouette
        val dxPeak = x + 6f
        val dzPeak = z + 17f
        val rPeak = sqrt(dxPeak * dxPeak + dzPeak * dzPeak)
        h += 8.8f * exp(-(rPeak * rPeak) / 155f)

        // Secondary eastern bluff
        val dxEast = x - 17f
        val dzEast = z + 7f
        val rEast = sqrt(dxEast * dxEast + dzEast * dzEast)
        h += 4.2f * exp(-(rEast * rEast) / 95f)

        // Flatten beach gently around the plane wreck so it sits naturally
        val dxWreck = x - WRECK_X
        val dzWreck = z - WRECK_Z
        val rWreck = sqrt(dxWreck * dxWreck + dzWreck * dzWreck)
        if (rWreck < 12f) {
            val w = smoothstep(12f, 4.5f, rWreck)
            h = lerp(h, 0.85f, w * 0.85f)
        }

        // Flatten clearing for the player's shelter site
        val dxShelter = x - SHELTER_X
        val dzShelter = z - SHELTER_Z
        val rShelter = sqrt(dxShelter * dxShelter + dzShelter * dzShelter)
        if (rShelter < 8.5f) {
            val w = smoothstep(8.5f, 3.8f, rShelter)
            h = lerp(h, 2.35f, w * 0.90f)
        }

        // Carve out a crystal-clear freshwater lagoon inland!
        val dxLag = x - LAGOON_CENTER_X
        val dzLag = z - LAGOON_CENTER_Z
        val rLag = sqrt(dxLag * dxLag + dzLag * dzLag)
        if (rLag < LAGOON_RADIUS + 3.5f) {
            val carve = smoothstep(LAGOON_RADIUS + 3.5f, LAGOON_RADIUS * 0.42f, rLag)
            h = lerp(h, -1.25f, carve)
        }

        // Ensure seabed smoothly drops below water far out
        val farOcean = smoothstep(32f, 52f, r)
        h = lerp(h, -3.2f, farOcean)

        return h
    }

    fun getNormal(x: Float, z: Float): FloatArray {
        val eps = 0.6f
        val hL = getHeight(x - eps, z)
        val hR = getHeight(x + eps, z)
        val hD = getHeight(x, z - eps)
        val hU = getHeight(x, z + eps)
        val nx = hL - hR
        val ny = 2f * eps
        val nz = hD - hU
        val len = max(0.0001f, sqrt(nx * nx + ny * ny + nz * nz))
        return floatArrayOf(nx / len, ny / len, nz / len)
    }

    fun isInFreshwaterLagoon(x: Float, z: Float): Boolean {
        val dx = x - LAGOON_CENTER_X
        val dz = z - LAGOON_CENTER_Z
        return dx * dx + dz * dz <= (LAGOON_RADIUS + 1.2f) * (LAGOON_RADIUS + 1.2f)
    }

    fun isNearWater(x: Float, z: Float): Boolean {
        val h = getHeight(x, z)
        return h < WATER_LEVEL + 0.55f || isInFreshwaterLagoon(x, z) && h < WATER_LEVEL + 1.15f
    }

    fun getWaveHeight(x: Float, z: Float, time: Float): Float {
        return 0.08f * sin(x * 0.35f + time * 1.9f) +
            0.06f * cos(z * 0.42f + time * 1.5f) +
            0.03f * sin((x + z) * 0.65f - time * 2.4f)
    }

    fun getTerrainColor(x: Float, y: Float, z: Float, normalY: Float): FloatArray {
        val n = (sin(x * 0.47f) * cos(z * 0.53f)) * 0.04f
        return when {
            y < -0.35f -> floatArrayOf(0.45f + n, 0.52f + n, 0.42f) // Underwater sandy reef
            y < 0.25f -> floatArrayOf(0.76f + n, 0.67f + n, 0.46f)  // Wet shoreline sand
            y < 1.75f -> floatArrayOf(0.90f + n, 0.79f + n, 0.54f)  // Golden beach sand
            normalY < 0.78f || y > 8.6f -> floatArrayOf(0.44f + n, 0.43f + n, 0.40f) // Volcanic rock cliff
            y < 4.5f -> floatArrayOf(0.24f + n, 0.58f + n, 0.24f)   // Lush tropical grass
            else -> floatArrayOf(0.18f + n, 0.45f + n, 0.22f)       // Highland jungle moss
        }
    }

    private fun clamp(v: Float, minV: Float, maxV: Float): Float =
        when {
            v < minV -> minV
            v > maxV -> maxV
            else -> v
        }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = clamp((x - edge0) / (edge1 - edge0), 0f, 1f)
        return t * t * (3f - 2f * t)
    }
}
