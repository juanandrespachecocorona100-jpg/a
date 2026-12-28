package com.example.game.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.AnimalKind
import com.example.game.model.GamePhase
import com.example.game.model.ItemType
import com.example.game.model.ResourceKind
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * OpenGL ES 2.0 3D Renderer for Isla Cero.
 * Renders the title orbit, live 3D passenger airplane cabin + burning wing crash sequence,
 * and full first-person tropical island survival world with animated water, animals, fish, and shelter.
 */
class GameRenderer(
    private val engine: GameEngine
) : GLSurfaceView.Renderer {

    private var lastFrameNs = System.nanoTime()

    // Shader programs
    private var worldProgram = 0
    private var waterProgram = 0

    // World shader handles
    private var wMVP = 0; private var wModel = 0
    private var wPos = 0; private var wNorm = 0; private var wCol = 0
    private var wLightDir = 0; private var wLightCol = 0
    private var wSkyAmb = 0; private var wGroundAmb = 0
    private var wFogCol = 0; private var wFogDens = 0
    private var wCamPos = 0; private var wTint = 0; private var wEmissive = 0
    private var wPointPos = 0; private var wPointCol = 0; private var wPointInt = 0
    private var wAlpha = 0

    // Water shader handles
    private var sMVP = 0; private var sModel = 0; private var sTime = 0
    private var sPos = 0; private var sNorm = 0; private var sCol = 0
    private var sLightDir = 0; private var sLightCol = 0
    private var sFogCol = 0; private var sFogDens = 0
    private var sCamPos = 0; private var sDayFactor = 0

    // Procedural meshes
    private lateinit var terrainMesh: Mesh
    private lateinit var waterMesh: Mesh
    private lateinit var palmMesh: Mesh
    private lateinit var jungleTreeMesh: Mesh
    private lateinit var rockMesh: Mesh
    private lateinit var bushMesh: Mesh
    private lateinit var crateMesh: Mesh
    private lateinit var driftwoodMesh: Mesh
    private lateinit var boarMesh: Mesh
    private lateinit var rabbitMesh: Mesh
    private lateinit var crabMesh: Mesh
    private lateinit var fishMeshes: Array<Mesh>
    private lateinit var seagullMesh: Mesh
    private lateinit var campfireMesh: Mesh
    private lateinit var flameMesh: Mesh
    private lateinit var wreckMesh: Mesh
    private lateinit var shelterMeshes: Array<Mesh>
    private lateinit var cabinMesh: Mesh
    private lateinit var planeWingMesh: Mesh
    private lateinit var passengerMeshes: Array<Mesh>
    private lateinit var fullAirlinerMesh: Mesh
    private lateinit var cloudMesh: Mesh
    private lateinit var particleMesh: Mesh
    private lateinit var handMesh: Mesh
    private lateinit var axeMesh: Mesh
    private lateinit var spearMesh: Mesh
    private lateinit var maskMesh: Mesh
    private lateinit var sunMesh: Mesh

    // Matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    // Passenger seating layout inside the cabin
    private data class PassengerSeat(val x: Float, val z: Float, val meshIdx: Int, val phaseOffset: Float)
    private val passengers = listOf(
        PassengerSeat(-1.62f, -6.2f, 0, 0.2f),
        PassengerSeat(-0.96f, -6.2f, 1, 1.4f),
        PassengerSeat(1.62f, -6.2f, 2, 2.1f),
        PassengerSeat(-1.62f, -4.4f, 3, 0.7f),
        PassengerSeat(0.96f, -4.4f, 0, 3.0f),
        PassengerSeat(1.62f, -4.4f, 1, 1.9f),
        PassengerSeat(-0.96f, -2.6f, 2, 2.6f),
        PassengerSeat(1.62f, -2.6f, 3, 0.9f),
        PassengerSeat(-1.62f, -0.8f, 1, 1.1f),
        PassengerSeat(0.96f, -0.8f, 2, 2.8f),
        PassengerSeat(-0.96f, 1.0f, 3, 0.4f),
        PassengerSeat(1.62f, 1.0f, 0, 1.7f)
    )

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        worldProgram = ShaderUtils.createProgram(ShaderUtils.WORLD_VERTEX_SHADER, ShaderUtils.WORLD_FRAGMENT_SHADER)
        waterProgram = ShaderUtils.createProgram(ShaderUtils.WATER_VERTEX_SHADER, ShaderUtils.WATER_FRAGMENT_SHADER)

        wMVP = GLES20.glGetUniformLocation(worldProgram, "uMVPMatrix")
        wModel = GLES20.glGetUniformLocation(worldProgram, "uModelMatrix")
        wPos = GLES20.glGetAttribLocation(worldProgram, "aPosition")
        wNorm = GLES20.glGetAttribLocation(worldProgram, "aNormal")
        wCol = GLES20.glGetAttribLocation(worldProgram, "aColor")
        wLightDir = GLES20.glGetUniformLocation(worldProgram, "uLightDir")
        wLightCol = GLES20.glGetUniformLocation(worldProgram, "uLightColor")
        wSkyAmb = GLES20.glGetUniformLocation(worldProgram, "uSkyAmbient")
        wGroundAmb = GLES20.glGetUniformLocation(worldProgram, "uGroundAmbient")
        wFogCol = GLES20.glGetUniformLocation(worldProgram, "uFogColor")
        wFogDens = GLES20.glGetUniformLocation(worldProgram, "uFogDensity")
        wCamPos = GLES20.glGetUniformLocation(worldProgram, "uCameraPos")
        wTint = GLES20.glGetUniformLocation(worldProgram, "uTint")
        wEmissive = GLES20.glGetUniformLocation(worldProgram, "uEmissive")
        wPointPos = GLES20.glGetUniformLocation(worldProgram, "uPointLightPos")
        wPointCol = GLES20.glGetUniformLocation(worldProgram, "uPointLightColor")
        wPointInt = GLES20.glGetUniformLocation(worldProgram, "uPointLightIntensity")
        wAlpha = GLES20.glGetUniformLocation(worldProgram, "uAlpha")

        sMVP = GLES20.glGetUniformLocation(waterProgram, "uMVPMatrix")
        sModel = GLES20.glGetUniformLocation(waterProgram, "uModelMatrix")
        sTime = GLES20.glGetUniformLocation(waterProgram, "uTime")
        sPos = GLES20.glGetAttribLocation(waterProgram, "aPosition")
        sNorm = GLES20.glGetAttribLocation(waterProgram, "aNormal")
        sCol = GLES20.glGetAttribLocation(waterProgram, "aColor")
        sLightDir = GLES20.glGetUniformLocation(waterProgram, "uLightDir")
        sLightCol = GLES20.glGetUniformLocation(waterProgram, "uLightColor")
        sFogCol = GLES20.glGetUniformLocation(waterProgram, "uFogColor")
        sFogDens = GLES20.glGetUniformLocation(waterProgram, "uFogDensity")
        sCamPos = GLES20.glGetUniformLocation(waterProgram, "uCameraPos")
        sDayFactor = GLES20.glGetUniformLocation(waterProgram, "uDayFactor")

        // Build all procedural 3D meshes once on GL thread
        terrainMesh = MeshBuilder.buildTerrainMesh()
        waterMesh = MeshBuilder.buildWaterMesh()
        palmMesh = MeshBuilder.buildPalmTree()
        jungleTreeMesh = MeshBuilder.buildJungleTree()
        rockMesh = MeshBuilder().apply { addDiamondRock(0.95f, 0.50f, 0.51f, 0.52f) }.build()
        bushMesh = MeshBuilder.buildBush()
        crateMesh = MeshBuilder.buildLuggageCrate()
        driftwoodMesh = MeshBuilder.buildDriftwood()
        boarMesh = MeshBuilder.buildBoar()
        rabbitMesh = MeshBuilder.buildRabbit()
        crabMesh = MeshBuilder.buildCrab()
        fishMeshes = arrayOf(
            MeshBuilder.buildFish(0.98f, 0.45f, 0.14f), // Clown orange
            MeshBuilder.buildFish(0.16f, 0.78f, 0.94f), // Reef cyan
            MeshBuilder.buildFish(0.98f, 0.82f, 0.18f)  // Golden tang
        )
        seagullMesh = MeshBuilder.buildSeagull()
        campfireMesh = MeshBuilder.buildCampfire()
        flameMesh = MeshBuilder.buildFlame()
        wreckMesh = MeshBuilder.buildPlaneWreckage()
        shelterMeshes = Array(4) { stage -> MeshBuilder.buildShelterStage(stage) }
        cabinMesh = MeshBuilder.buildCabinInterior()
        planeWingMesh = MeshBuilder.buildPlaneExteriorWing()
        passengerMeshes = arrayOf(
            MeshBuilder.buildPassenger(0.84f, 0.28f, 0.24f, 0.18f, 0.12f, 0.08f),
            MeshBuilder.buildPassenger(0.22f, 0.56f, 0.68f, 0.42f, 0.26f, 0.14f),
            MeshBuilder.buildPassenger(0.32f, 0.66f, 0.36f, 0.14f, 0.12f, 0.10f),
            MeshBuilder.buildPassenger(0.90f, 0.68f, 0.22f, 0.24f, 0.16f, 0.10f)
        )
        fullAirlinerMesh = MeshBuilder.buildFullAirliner()
        cloudMesh = MeshBuilder.buildCloud()
        particleMesh = MeshBuilder.buildCube(1f, 1f, 1f, 1f)
        handMesh = MeshBuilder.buildHand()
        axeMesh = MeshBuilder.buildStoneAxe()
        spearMesh = MeshBuilder.buildSpear()
        maskMesh = MeshBuilder().apply {
            addBox(0f, 0.65f, 0f, 0.02f, 1.3f, 0.02f, 0.85f, 0.85f, 0.85f)
            addSphere(0f, 0f, 0f, 0.09f, 0.11f, 0.09f, 4, 5, 0.96f, 0.82f, 0.24f)
        }.build()
        sunMesh = MeshBuilder().apply { addSphere(0f, 0f, 0f, 3.2f, 3.2f, 3.2f, 6, 8, 1f, 0.95f, 0.72f) }.build()

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        val fov = when {
            aspect < 0.65f -> 78f
            aspect < 0.85f -> 72f
            else -> 60f
        }
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.15f, 220f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        engine.update(dt)

        synchronized(engine.stateLock) {
            when (engine.phase) {
                GamePhase.TITLE -> renderTitleAirlinerScene()
                GamePhase.PLANE_CABIN,
                GamePhase.PLANE_FAILING,
                GamePhase.PLANE_FALLING -> renderAirplaneCrashCabin()
                GamePhase.CRASH_IMPACT -> {
                    GLES20.glClearColor(0.03f, 0.04f, 0.06f, 1f)
                    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
                }
                GamePhase.WAKE_UP,
                GamePhase.PLAYING,
                GamePhase.GAME_OVER -> renderIslandSurvivalWorld()
            }
        }
    }

    private fun renderTitleAirlinerScene() {
        // Golden sky over bright sunlit ocean & tropical island below
        GLES20.glClearColor(0.42f, 0.72f, 0.92f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val t = engine.totalTime
        val camX = sin(t * 0.22f) * 18f
        val camZ = cos(t * 0.22f) * 18f - 2f
        val camY = 16.5f + sin(t * 0.4f) * 1.4f
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 13.5f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(worldProgram)
        setWorldLighting(
            lightDir = floatArrayOf(0.55f, 0.72f, 0.42f),
            lightCol = floatArrayOf(1.0f, 0.94f, 0.80f),
            skyAmb = floatArrayOf(0.46f, 0.62f, 0.80f),
            groundAmb = floatArrayOf(0.28f, 0.36f, 0.42f),
            fogCol = floatArrayOf(0.54f, 0.78f, 0.94f),
            fogDens = 0.011f,
            camX = camX, camY = camY, camZ = camZ,
            ptX = 0f, ptY = 0f, ptZ = 0f,
            ptR = 0f, ptG = 0f, ptB = 0f, ptInt = 0f
        )

        // Draw sunlit clouds drifting beneath plane
        for (i in 0 until 8) {
            val zOff = ((i * 15f + t * 8f) % 120f) - 60f
            val xOff = ((i % 4) - 1.5f) * 16f
            val yOff = 4f + (i % 3) * 3.2f
            drawMesh(cloudMesh, xOff, yOff, zOff, 0f, 0f, 0f, 1.35f)
        }

        // Draw island far below on the ocean
        drawMesh(terrainMesh, 0f, -14f, -18f, 0f, 20f, 0f, 1.0f)

        // Draw flying airliner gently banking
        val bank = sin(t * 0.75f) * 5.5f
        val bob = sin(t * 1.1f) * 0.45f
        drawMesh(fullAirlinerMesh, 0f, 13.5f + bob, 0f, 2f, 0f, bank, 0.85f)

        // Draw ocean far below
        renderWater(camX, camY - 14f, camZ, floatArrayOf(0.55f, 0.72f, 0.42f), floatArrayOf(1f, 0.94f, 0.8f), floatArrayOf(0.54f, 0.78f, 0.94f), 0.011f, 1f)
    }

    private fun renderAirplaneCrashCabin() {
        val t = engine.totalTime
        val isFailing = engine.phase == GamePhase.PLANE_FAILING || engine.phase == GamePhase.PLANE_FALLING
        val isFalling = engine.phase == GamePhase.PLANE_FALLING
        val emergencyFlash = if (isFailing) (0.5f + 0.5f * sin(t * (if (isFalling) 11f else 5.5f))) else 0f

        val skyR = if (isFalling) 0.46f else 0.42f
        val skyG = if (isFalling) 0.62f else 0.72f
        val skyB = if (isFalling) 0.76f else 0.94f
        GLES20.glClearColor(skyR, skyG, skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val shakeX = sin(t * 38f) * engine.crashShake
        val shakeY = cos(t * 47f) * engine.crashShake * 0.8f
        val camX = 0.0f + shakeX
        val camY = 1.62f + shakeY
        val camZ = 4.25f

        val lookX = camX + sin(engine.playerYaw) * cos(engine.playerPitch) * 6f
        val lookY = camY + sin(engine.playerPitch) * 6f + engine.cabinPitch * 3.5f
        val lookZ = camZ - cos(engine.playerYaw) * cos(engine.playerPitch) * 6f
        val upX = sin(engine.cabinRoll)
        val upY = cos(engine.cabinRoll)

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, upX, upY, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(worldProgram)
        setWorldLighting(
            lightDir = floatArrayOf(0.8f, 0.55f, 0.25f),
            lightCol = floatArrayOf(0.95f, 0.93f, 0.90f),
            skyAmb = floatArrayOf(
                0.52f + emergencyFlash * 0.28f,
                0.55f - emergencyFlash * 0.16f,
                0.62f - emergencyFlash * 0.20f
            ),
            groundAmb = floatArrayOf(0.28f, 0.28f, 0.30f),
            fogCol = floatArrayOf(skyR, skyG, skyB),
            fogDens = 0.015f,
            camX = camX, camY = camY, camZ = camZ,
            ptX = 4.8f, ptY = 0.6f, ptZ = -2.2f,
            ptR = 1.0f, ptG = 0.35f, ptB = 0.08f,
            ptInt = engine.engineFireIntensity * 8.5f
        )

        // Cabin interior (no backface culling inside tube edges just in case)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        drawMesh(cabinMesh, 0f, 0f, 0f, 0f, 0f, 0f, 1f)
        drawMesh(planeWingMesh, 0f, 0f, 0f, 0f, 0f, 0f, 1f)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        // Seated passengers!
        for (p in passengers) {
            val panic = if (isFailing) 1f else 0f
            val bobY = sin(t * (if (isFailing) 10f else 2f) + p.phaseOffset) * (0.02f + panic * 0.09f)
            val tiltZ = sin(t * (if (isFailing) 14f else 1.4f) + p.phaseOffset) * (2.5f + panic * 11f)
            drawMesh(passengerMeshes[p.meshIdx], p.x, 0.06f + bobY, p.z, 0f, 0f, tiltZ, 1f)
        }

        // Standing flight attendant in the center aisle reacting to engine failure
        val attBob = sin(t * (if (isFailing) 12f else 2.2f)) * (if (isFailing) 0.08f else 0.015f)
        val attLean = sin(t * (if (isFailing) 9f else 1.5f)) * (if (isFailing) 16f else 2f)
        drawMesh(passengerMeshes[1], 0.0f, 0.48f + attBob, -3.4f, if (isFalling) 18f else 0f, 180f, attLean, 1.05f)

        // Dropping oxygen masks during engine failure!
        if (engine.oxygenMasksDropped > 0.01f) {
            val dropY = 2.15f - engine.oxygenMasksDropped * 0.68f
            val sway = sin(t * 7f) * 10f * engine.oxygenMasksDropped
            for (mz in floatArrayOf(-4.4f, -2.6f, -0.8f, 1.0f, 2.8f)) {
                drawMesh(maskMesh, -1.2f, dropY, mz, sway, 0f, sway * 0.7f, 1f)
                drawMesh(maskMesh, 1.2f, dropY, mz, -sway, 0f, -sway * 0.7f, 1f)
            }
        }

        // Burning right wing engine flames visible through cabin windows!
        if (engine.engineFireIntensity > 0.05f) {
            val scale = 1.4f + engine.engineFireIntensity * 2.2f + sin(t * 28f) * 0.35f
            drawMeshEmissive(flameMesh, 4.8f, 0.5f, -1.8f, 90f, 0f, 0f, scale, 1.0f, 0.42f, 0.08f)
            drawMeshEmissive(flameMesh, 4.8f, 0.7f, -0.6f, 95f, t * 80f, 0f, scale * 0.8f, 1.0f, 0.65f, 0.14f)
        }

        // Fast-moving clouds rushing outside the windows
        val cloudSpeed = if (isFalling) 34f else 18f
        for (i in 0 until 8) {
            val side = if (i % 2 == 0) 1f else -1f
            val zPos = ((i * 11f + t * cloudSpeed) % 88f) - 48f
            val yPos = (if (isFalling) 3.5f else 0.8f) + (i % 3) * 1.4f
            drawMesh(cloudMesh, side * (12.5f + (i % 3) * 3f), yPos, zPos, 0f, 0f, 0f, 1.4f)
        }

        // If falling, show the tropical island looming below outside the cabin windows!
        if (isFalling) {
            val p = ((engine.phaseTimer) / 4.8f).coerceIn(0f, 1f)
            val islandY = -36f + p * 26f
            drawMesh(terrainMesh, 14f, islandY, -28f, 0f, 35f, 0f, 0.7f)
        }
    }

    private fun renderIslandSurvivalWorld() {
        val t = engine.totalTime
        val dayAngle = (engine.timeOfDay - 0.25f) * 2f * PI.toFloat()
        val sunHeight = sin(dayAngle) // -1 midnight .. +1 noon
        val dayFactor = ((sunHeight + 0.22f) / 0.95f).coerceIn(0f, 1f)
        val sunsetFactor = (1f - kotlin.math.abs(sunHeight - 0.08f) * 3.8f).coerceIn(0f, 1f)

        val skyR = lerp(0.05f, 0.44f, dayFactor) + sunsetFactor * 0.36f
        val skyG = lerp(0.08f, 0.74f, dayFactor) + sunsetFactor * 0.08f
        val skyB = lerp(0.16f, 0.95f, dayFactor) - sunsetFactor * 0.22f
        val fogR = lerp(0.07f, 0.62f, dayFactor) + sunsetFactor * 0.28f
        val fogG = lerp(0.11f, 0.82f, dayFactor) + sunsetFactor * 0.06f
        val fogB = lerp(0.20f, 0.96f, dayFactor) - sunsetFactor * 0.20f

        GLES20.glClearColor(skyR.coerceIn(0f, 1f), skyG.coerceIn(0f, 1f), skyB.coerceIn(0f, 1f), 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Camera with subtle walk/run head-bob
        val bobY = if (engine.phase == GamePhase.PLAYING) {
            sin(engine.headBobPhase) * (if (engine.isRunning) 0.07f else 0.032f)
        } else 0f
        val camX = engine.playerX
        val camY = engine.playerY + bobY
        val camZ = engine.playerZ
        val fwdX = sin(engine.playerYaw) * cos(engine.playerPitch)
        val fwdY = sin(engine.playerPitch)
        val fwdZ = -cos(engine.playerYaw) * cos(engine.playerPitch)

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, camX + fwdX, camY + fwdY, camZ + fwdZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val sunDirX = cos(dayAngle) * 0.85f
        val sunDirY = sunHeight.coerceAtLeast(0.14f)
        val sunDirZ = 0.42f
        val lightCol = floatArrayOf(
            lerp(0.24f, 1.0f, dayFactor) + sunsetFactor * 0.15f,
            lerp(0.30f, 0.95f, dayFactor) - sunsetFactor * 0.12f,
            lerp(0.46f, 0.84f, dayFactor) - sunsetFactor * 0.28f
        )

        // Pick closest campfire or shelter lantern as warm dynamic point light!
        var ptX = 0f; var ptY = 0f; var ptZ = 0f; var ptInt = 0f
        if (engine.campfires.isNotEmpty()) {
            val cf = engine.campfires.last()
            ptX = cf.x; ptY = cf.y + 0.9f; ptZ = cf.z
            ptInt = 5.5f + sin(t * 11f) * 0.65f
        } else if (engine.shelterStage >= 3) {
            ptX = IslandTerrain.SHELTER_X
            ptY = IslandTerrain.getHeight(IslandTerrain.SHELTER_X, IslandTerrain.SHELTER_Z) + 2.4f
            ptZ = IslandTerrain.SHELTER_Z + 2.0f
            ptInt = 4.2f
        }

        GLES20.glUseProgram(worldProgram)
        setWorldLighting(
            lightDir = floatArrayOf(sunDirX, sunDirY, sunDirZ),
            lightCol = lightCol,
            skyAmb = floatArrayOf(lerp(0.16f, 0.46f, dayFactor), lerp(0.20f, 0.56f, dayFactor), lerp(0.30f, 0.68f, dayFactor)),
            groundAmb = floatArrayOf(lerp(0.08f, 0.30f, dayFactor), lerp(0.09f, 0.28f, dayFactor), lerp(0.12f, 0.22f, dayFactor)),
            fogCol = floatArrayOf(fogR.coerceIn(0f, 1f), fogG.coerceIn(0f, 1f), fogB.coerceIn(0f, 1f)),
            fogDens = if (engine.isUnderwater) 0.08f else 0.012f,
            camX = camX, camY = camY, camZ = camZ,
            ptX = ptX, ptY = ptY, ptZ = ptZ,
            ptR = 1.0f, ptG = 0.62f, ptB = 0.22f, ptInt = ptInt
        )

        // Glowing sun disc in sky
        if (sunHeight > -0.1f) {
            drawMeshEmissive(
                sunMesh,
                camX + sunDirX * 110f,
                camY + sunHeight * 95f,
                camZ + sunDirZ * 110f,
                0f, 0f, 0f, 1.4f,
                1.0f, 0.88f - sunsetFactor * 0.25f, 0.55f - sunsetFactor * 0.25f
            )
        }

        // High drifting sky clouds
        for (i in 0 until 7) {
            val cx = ((i * 23f + t * 1.4f) % 140f) - 70f
            val cz = ((i * 19f) % 96f) - 48f
            val cy = 28f + (i % 3) * 4.5f
            drawMesh(cloudMesh, cx, cy, cz, 0f, i * 24f, 0f, 1.9f)
        }

        // Island terrain heightmap
        drawMesh(terrainMesh, 0f, 0f, 0f, 0f, 0f, 0f, 1f)

        // Broken plane wreckage on the beach!
        val wy = IslandTerrain.getHeight(IslandTerrain.WRECK_X, IslandTerrain.WRECK_Z) - 0.15f
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        drawMesh(wreckMesh, IslandTerrain.WRECK_X, wy, IslandTerrain.WRECK_Z, 0f, -22f, -7f, 1f)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        // Player's Shelter (progressive 3D stages!)
        val shY = IslandTerrain.getHeight(IslandTerrain.SHELTER_X, IslandTerrain.SHELTER_Z)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        drawMesh(shelterMeshes[engine.shelterStage.coerceIn(0, 3)], IslandTerrain.SHELTER_X, shY, IslandTerrain.SHELTER_Z, 0f, 12f, 0f, 1f)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        // Placed Campfires & flickering animated flames
        for (cf in engine.campfires) {
            drawMesh(campfireMesh, cf.x, cf.y, cf.z, 0f, 0f, 0f, 1f)
            val fScale = 0.85f + sin(t * 14f + cf.x) * 0.18f
            drawMeshEmissive(flameMesh, cf.x, cf.y + 0.18f, cf.z, 0f, t * 40f, 0f, fScale, 1.0f, 0.56f, 0.10f)
        }

        // World resources (trees, rocks, luggage crates, driftwood, bushes)
        for (res in engine.resources) {
            if (res.isDepleted) continue
            if (res.hitShake > 0f) res.hitShake = (res.hitShake - 0.016f).coerceAtLeast(0f)
            val sway = when (res.kind) {
                ResourceKind.PALM_TREE -> sin(t * 1.4f + res.id) * 1.8f
                else -> 0f
            }
            val shake = sin(t * 55f) * res.hitShake * 18f
            val mesh = when (res.kind) {
                ResourceKind.PALM_TREE -> palmMesh
                ResourceKind.JUNGLE_TREE -> jungleTreeMesh
                ResourceKind.ROCK -> rockMesh
                ResourceKind.LUGGAGE_CRATE -> crateMesh
                ResourceKind.DRIFTWOOD -> driftwoodMesh
                ResourceKind.BUSH -> bushMesh
            }
            if (res.kind == ResourceKind.PALM_TREE) GLES20.glDisable(GLES20.GL_CULL_FACE)
            drawMesh(mesh, res.x, res.y - 0.05f, res.z, 0f, res.rotationY, sway + shake, res.scale)
            if (res.kind == ResourceKind.PALM_TREE) GLES20.glEnable(GLES20.GL_CULL_FACE)
        }

        // Animated Animals (Boars, Rabbits, Crabs)
        for (a in engine.animals) {
            if (a.isDead) continue
            val mesh = when (a.kind) {
                AnimalKind.BOAR -> boarMesh
                AnimalKind.RABBIT -> rabbitMesh
                AnimalKind.CRAB -> crabMesh
            }
            val hopY = if (a.kind == AnimalKind.RABBIT) kotlin.math.abs(sin(a.walkPhase)) * 0.22f else 0f
            val waddle = sin(a.walkPhase) * 4.5f
            val yawDeg = (a.yaw * 180f / PI.toFloat())
            val flash = if (a.hitFlash > 0f) 0.55f else 0f
            drawMeshEmissive(mesh, a.x, a.y + hopY, a.z, 0f, yawDeg, waddle, 1f, flash, flash * 0.25f, flash * 0.2f)
        }

        // Swimming tropical Fish (visible right through translucent turquoise water!)
        for (f in engine.fishes) {
            if (f.isCaught) continue
            val yawDeg = (f.yaw * 180f / PI.toFloat())
            val wag = sin(f.tailPhase) * 14f
            drawMesh(fishMeshes[f.colorIndex % fishMeshes.size], f.x, f.y, f.z, 0f, yawDeg + wag * 0.35f, 0f, 1.05f)
        }

        // Seagulls soaring high above
        for (g in engine.seagulls) {
            val gx = g.orbitCenterX + cos(g.angle) * g.orbitRadius
            val gz = g.orbitCenterZ + sin(g.angle) * g.orbitRadius
            val gy = g.height + sin(g.flapPhase * 0.5f) * 0.6f
            val yawDeg = (-g.angle * 180f / PI.toFloat())
            val bank = sin(g.flapPhase) * 16f
            drawMesh(seagullMesh, gx, gy, gz, 0f, yawDeg, bank, 1.1f)
        }

        // 3D particles (smoke, sparks, wood chips, water splash)
        for (p in engine.particles) {
            GLES20.glUniform1f(wAlpha, p.a)
            drawMeshEmissive(particleMesh, p.x, p.y, p.z, 0f, 0f, 0f, p.size, p.r * 0.65f, p.g * 0.65f, p.b * 0.65f)
        }
        GLES20.glUniform1f(wAlpha, 1f)

        // Render translucent animated ocean & lagoon water surface on top of seabed & fish!
        renderWater(
            camX, camY, camZ,
            floatArrayOf(sunDirX, sunDirY, sunDirZ),
            lightCol,
            floatArrayOf(fogR.coerceIn(0f, 1f), fogG.coerceIn(0f, 1f), fogB.coerceIn(0f, 1f)),
            if (engine.isUnderwater) 0.08f else 0.012f,
            dayFactor
        )

        // First-person animated hand / tool (Stone Axe / Spear)
        if (engine.phase == GamePhase.PLAYING) {
            renderFirstPersonTool()
        }
    }

    private fun renderFirstPersonTool() {
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(worldProgram)

        // Camera-space view matrix for held item
        val identity = FloatArray(16)
        Matrix.setIdentityM(identity, 0)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, identity, 0)

        setWorldLighting(
            lightDir = floatArrayOf(0.5f, 0.7f, 0.5f),
            lightCol = floatArrayOf(0.95f, 0.92f, 0.86f),
            skyAmb = floatArrayOf(0.45f, 0.48f, 0.52f),
            groundAmb = floatArrayOf(0.28f, 0.25f, 0.22f),
            fogCol = floatArrayOf(0f, 0f, 0f),
            fogDens = 0.0f,
            camX = 0f, camY = 0f, camZ = 0f,
            ptX = 0f, ptY = 0f, ptZ = 0f, ptR = 0f, ptG = 0f, ptB = 0f, ptInt = 0f
        )

        val swingProgress = if (engine.swingTimer > 0f) {
            1f - (engine.swingTimer / engine.swingDuration)
        } else 0f
        val swingWave = sin(swingProgress * PI.toFloat())
        val walkSwayX = cos(engine.headBobPhase * 0.5f) * 0.018f
        val walkSwayY = sin(engine.headBobPhase) * 0.016f

        val toolMesh = when (engine.equippedItem) {
            ItemType.STONE_AXE -> axeMesh
            ItemType.SPEAR -> spearMesh
            else -> handMesh
        }

        Matrix.setIdentityM(modelMatrix, 0)
        when (engine.equippedItem) {
            ItemType.SPEAR -> {
                Matrix.translateM(modelMatrix, 0, 0.42f + walkSwayX, -0.44f + walkSwayY, -0.68f - swingWave * 0.42f)
                Matrix.rotateM(modelMatrix, 0, -68f - swingWave * 18f, 1f, 0f, 0f)
                Matrix.rotateM(modelMatrix, 0, -14f, 0f, 1f, 0f)
            }
            ItemType.STONE_AXE -> {
                Matrix.translateM(modelMatrix, 0, 0.46f + walkSwayX - swingWave * 0.22f, -0.48f + walkSwayY + swingWave * 0.08f, -0.72f - swingWave * 0.16f)
                Matrix.rotateM(modelMatrix, 0, -12f - swingWave * 64f, 1f, 0f, 0f)
                Matrix.rotateM(modelMatrix, 0, -24f + swingWave * 18f, 0f, 1f, 0f)
            }
            else -> {
                Matrix.translateM(modelMatrix, 0, 0.44f + walkSwayX - swingWave * 0.20f, -0.48f + walkSwayY + swingWave * 0.12f, -0.68f - swingWave * 0.24f)
                Matrix.rotateM(modelMatrix, 0, -20f - swingWave * 42f, 1f, 0f, 0f)
                Matrix.rotateM(modelMatrix, 0, -16f, 0f, 0f, 1f)
            }
        }
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(wMVP, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(wModel, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(wTint, 1f, 1f, 1f, 1f)
        GLES20.glUniform3f(wEmissive, 0f, 0f, 0f)
        toolMesh.draw(wPos, wNorm, wCol)
    }

    private fun renderWater(
        camX: Float, camY: Float, camZ: Float,
        lightDir: FloatArray, lightCol: FloatArray, fogCol: FloatArray,
        fogDens: Float, dayFactor: Float
    ) {
        GLES20.glUseProgram(waterProgram)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(sMVP, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(sModel, 1, false, modelMatrix, 0)
        GLES20.glUniform1f(sTime, engine.totalTime)
        GLES20.glUniform3f(sLightDir, lightDir[0], lightDir[1], lightDir[2])
        GLES20.glUniform3f(sLightCol, lightCol[0], lightCol[1], lightCol[2])
        GLES20.glUniform3f(sFogCol, fogCol[0], fogCol[1], fogCol[2])
        GLES20.glUniform1f(sFogDens, fogDens)
        GLES20.glUniform3f(sCamPos, camX, camY, camZ)
        GLES20.glUniform1f(sDayFactor, dayFactor)

        waterMesh.draw(sPos, sNorm, sCol)

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
    }

    private fun setWorldLighting(
        lightDir: FloatArray, lightCol: FloatArray,
        skyAmb: FloatArray, groundAmb: FloatArray,
        fogCol: FloatArray, fogDens: Float,
        camX: Float, camY: Float, camZ: Float,
        ptX: Float, ptY: Float, ptZ: Float,
        ptR: Float, ptG: Float, ptB: Float, ptInt: Float
    ) {
        GLES20.glUniform3f(wLightDir, lightDir[0], lightDir[1], lightDir[2])
        GLES20.glUniform3f(wLightCol, lightCol[0], lightCol[1], lightCol[2])
        GLES20.glUniform3f(wSkyAmb, skyAmb[0], skyAmb[1], skyAmb[2])
        GLES20.glUniform3f(wGroundAmb, groundAmb[0], groundAmb[1], groundAmb[2])
        GLES20.glUniform3f(wFogCol, fogCol[0], fogCol[1], fogCol[2])
        GLES20.glUniform1f(wFogDens, fogDens)
        GLES20.glUniform3f(wCamPos, camX, camY, camZ)
        GLES20.glUniform3f(wPointPos, ptX, ptY, ptZ)
        GLES20.glUniform3f(wPointCol, ptR, ptG, ptB)
        GLES20.glUniform1f(wPointInt, ptInt)
        GLES20.glUniform1f(wAlpha, 1f)
    }

    private fun drawMesh(mesh: Mesh, x: Float, y: Float, z: Float, rx: Float, ry: Float, rz: Float, scale: Float) {
        drawMeshEmissive(mesh, x, y, z, rx, ry, rz, scale, 0f, 0f, 0f)
    }

    private fun drawMeshEmissive(
        mesh: Mesh,
        x: Float, y: Float, z: Float,
        rx: Float, ry: Float, rz: Float,
        scale: Float,
        emR: Float, emG: Float, emB: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (ry != 0f) Matrix.rotateM(modelMatrix, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(modelMatrix, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(modelMatrix, 0, rz, 0f, 0f, 1f)
        if (scale != 1f) Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(wMVP, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(wModel, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(wTint, 1f, 1f, 1f, 1f)
        GLES20.glUniform3f(wEmissive, emR, emG, emB)
        mesh.draw(wPos, wNorm, wCol)
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
