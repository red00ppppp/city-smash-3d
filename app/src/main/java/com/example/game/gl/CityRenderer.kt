package com.example.game.gl

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.CameraMode
import com.example.game.ExplosiveType
import com.example.game.GameCatalog
import com.example.game.GameEngine
import com.example.game.GameScreenMode
import com.example.game.PlayerMode
import com.example.game.VehicleStyle
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class CityRenderer(
    private val engine: GameEngine,
    private val onFrameTick: () -> Unit
) : GLSurfaceView.Renderer {

    private var program = 0
    private var aPos = 0
    private var aNorm = 0
    private var aUv = 0

    private var uMvp = 0
    private var uModel = 0
    private var uColor = 0
    private var uUseTex = 0
    private var uTex = 0
    private var uLightDir = 0
    private var uSunColor = 0
    private var uAmbientTop = 0
    private var uAmbientBot = 0
    private var uFogColor = 0
    private var uFogDensity = 0
    private var uCameraPos = 0
    private var uSpecStrength = 0
    private var uEmissive = 0
    private var uAlpha = 0
    private var uRimStrength = 0
    private var uBlastPos = 0
    private var uBlastIntensity = 0
    private var uBlastRadius = 0

    private lateinit var boxMesh: GlMesh
    private lateinit var planeMesh: GlMesh
    private lateinit var cylMesh: GlMesh
    private lateinit var sphereMesh: GlMesh
    private lateinit var discMesh: GlMesh
    private lateinit var ringMesh: GlMesh
    private lateinit var torusMesh: GlMesh
    private lateinit var coneMesh: GlMesh
    private lateinit var skyDomeMesh: GlMesh
    private lateinit var pyramidMesh: GlMesh
    private lateinit var wedgeMesh: GlMesh
    private val textures = CityTextures()

    // Reusable matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private var activeVpMatrix: FloatArray = vpMatrix
    private val modelMatrix = FloatArray(16)
    private val carRootMatrix = FloatArray(16)
    private val localMatrix = FloatArray(16)
    private val wheelPivotMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tempVecIn = FloatArray(4)
    private val tempVecOut = FloatArray(4)
    private val tmpColor = FloatArray(3)

    // Camera state
    private var viewportW = 1
    private var viewportH = 1
    private var currentFov = 66f
    private var camPosX = 0f; private var camPosY = 10f; private var camPosZ = 18f
    private var lookX = 0f; private var lookY = 2f; private var lookZ = 0f
    private var orbitAngle = 0f
    private var lastFrameNs = 0L
    private var hudEmitAccum = 0f
    private val rnd = Random(7)

    // Cached markings
    private val dashXPositions = ArrayList<Pair<Float, Float>>()
    private val dashZPositions = ArrayList<Pair<Float, Float>>()
    private val crosswalkPositions = ArrayList<Pair<Float, Float>>()

    // Colors
    private val colSidewalk = floatArrayOf(0.86f, 0.90f, 0.92f)
    private val colCurb = floatArrayOf(0.32f, 0.37f, 0.41f)
    private val colRoof = floatArrayOf(0.16f, 0.20f, 0.24f)
    private val colAcUnit = floatArrayOf(0.45f, 0.49f, 0.52f)
    private val colGrass = floatArrayOf(0.92f, 0.96f, 0.92f)
    private val colPole = floatArrayOf(0.22f, 0.28f, 0.32f)
    private val colTrunk = floatArrayOf(0.36f, 0.24f, 0.18f)
    private val colFoliage = floatArrayOf(0.15f, 0.48f, 0.19f)
    private val colFoliageLight = floatArrayOf(0.24f, 0.62f, 0.24f)
    private val colYellowLine = floatArrayOf(1.0f, 0.80f, 0.16f)
    private val colWhiteLine = floatArrayOf(0.94f, 0.95f, 0.96f)
    private val colWall = floatArrayOf(0.11f, 0.14f, 0.20f)
    private val colBorder = floatArrayOf(1.0f, 0.34f, 0.13f)
    private val colDark = floatArrayOf(0.10f, 0.12f, 0.15f)
    private val colDash = floatArrayOf(0.08f, 0.10f, 0.13f)
    private val colGlass = floatArrayOf(0.08f, 0.18f, 0.28f)
    private val colTire = floatArrayOf(0.07f, 0.07f, 0.08f)
    private val colRim = floatArrayOf(0.84f, 0.88f, 0.90f)
    private val colWhite = floatArrayOf(1f, 1f, 1f)
    private val colTail = floatArrayOf(1f, 0.09f, 0.27f)
    private val colCyan = floatArrayOf(0f, 0.9f, 1f)
    private val colGreen = floatArrayOf(0f, 0.9f, 0.46f)
    private val colGold = floatArrayOf(1f, 0.84f, 0.31f)
    private val colBeam = floatArrayOf(1f, 0.98f, 0.77f)
    private val colLampDay = floatArrayOf(0.75f, 0.80f, 0.84f)
    private val colLampNight = floatArrayOf(1f, 0.93f, 0.40f)
    private val colShadowBlob = floatArrayOf(0.04f, 0.05f, 0.07f)
    private val colBarrelPulse = floatArrayOf(1.0f, 0.88f, 0.28f)
    private val colC4Olive = floatArrayOf(0.32f, 0.38f, 0.25f)
    private val colRpgGreen = floatArrayOf(0.24f, 0.33f, 0.22f)
    private val colWood = floatArrayOf(0.46f, 0.28f, 0.14f)
    private val colMetal = floatArrayOf(0.60f, 0.64f, 0.68f)
    private val colOrange = floatArrayOf(1.0f, 0.46f, 0.1f)
    private val colRedLed = floatArrayOf(1.0f, 0.1f, 0.12f)
    private val colNukeYellow = floatArrayOf(1.0f, 0.84f, 0.0f)

    init {
        val rc = GameEngine.ROAD_CENTERS
        for (road in rc) {
            var pos = -132f
            while (pos <= 132f) {
                val nearIntersection = rc.any { abs(it - pos) < 8f }
                if (!nearIntersection) {
                    dashXPositions.add(pos to road)
                    dashZPositions.add(road to pos)
                }
                pos += 11f
            }
        }
        for (rx in rc) {
            for (rz in rc) {
                var s = -4.5f
                while (s <= 4.5f) {
                    crosswalkPositions.add((rx + s) to (rz + 8f))
                    s += 2.2f
                }
            }
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        program = buildProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aNorm = GLES20.glGetAttribLocation(program, "aNorm")
        aUv = GLES20.glGetAttribLocation(program, "aUv")

        uMvp = GLES20.glGetUniformLocation(program, "uMvp")
        uModel = GLES20.glGetUniformLocation(program, "uModel")
        uColor = GLES20.glGetUniformLocation(program, "uColor")
        uUseTex = GLES20.glGetUniformLocation(program, "uUseTex")
        uTex = GLES20.glGetUniformLocation(program, "uTex")
        uLightDir = GLES20.glGetUniformLocation(program, "uLightDir")
        uSunColor = GLES20.glGetUniformLocation(program, "uSunColor")
        uAmbientTop = GLES20.glGetUniformLocation(program, "uAmbientTop")
        uAmbientBot = GLES20.glGetUniformLocation(program, "uAmbientBot")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")
        uCameraPos = GLES20.glGetUniformLocation(program, "uCameraPos")
        uSpecStrength = GLES20.glGetUniformLocation(program, "uSpecStrength")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha")
        uRimStrength = GLES20.glGetUniformLocation(program, "uRimStrength")
        uBlastPos = GLES20.glGetUniformLocation(program, "uBlastPos")
        uBlastIntensity = GLES20.glGetUniformLocation(program, "uBlastIntensity")
        uBlastRadius = GLES20.glGetUniformLocation(program, "uBlastRadius")

        boxMesh = MeshPrimitives.createUnitBox()
        planeMesh = MeshPrimitives.createPlane(28f)
        cylMesh = MeshPrimitives.createCylinder(14)
        sphereMesh = MeshPrimitives.createSphere(8, 12)
        discMesh = MeshPrimitives.createDisc(20)
        ringMesh = MeshPrimitives.createShockwaveRing(32)
        torusMesh = MeshPrimitives.createTorus(22, 8, 0.22f, 0.028f)
        coneMesh = MeshPrimitives.createHeadlightCone(12)
        skyDomeMesh = MeshPrimitives.createSkyDome(12, 20)
        pyramidMesh = MeshPrimitives.createPyramid()
        wedgeMesh = MeshPrimitives.createWedge()
        textures.loadAll()

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportW, viewportH)
        currentFov = if (viewportW < viewportH) 76f else 66f
        updateProjection()
    }

    private fun updateProjection() {
        val aspect = viewportW.toFloat() / viewportH.toFloat()
        Matrix.perspectiveM(projMatrix, 0, currentFov, aspect, 0.12f, 440f)
    }

    fun projectWorldToScreen(wx: Float, wy: Float, wz: Float): Pair<Float, Float>? {
        tempVecIn[0] = wx; tempVecIn[1] = wy; tempVecIn[2] = wz; tempVecIn[3] = 1f
        synchronized(vpMatrix) {
            Matrix.multiplyMV(tempVecOut, 0, vpMatrix, 0, tempVecIn, 0)
        }
        val w = tempVecOut[3]
        if (w <= 0.1f) return null
        val ndcX = tempVecOut[0] / w
        val ndcY = tempVecOut[1] / w
        val ndcZ = tempVecOut[2] / w
        if (ndcZ < -1f || ndcZ > 1f) return null
        return ((ndcX * 0.5f + 0.5f).coerceIn(0.05f, 0.95f)) to
            ((-ndcY * 0.5f + 0.5f).coerceIn(0.08f, 0.9f))
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        engine.step(dt)
        updateCamera(dt)

        val nf = engine.nightFactor
        val bgR = lerp(0.76f, 0.06f, nf)
        val bgG = lerp(0.84f, 0.08f, nf)
        val bgB = lerp(0.95f, 0.18f, nf)

        GLES20.glClearColor(bgR, bgG, bgB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uLightDir, 0.58f, 0.72f, 0.44f)
        GLES20.glUniform3f(uSunColor, lerp(1.0f, 0.45f, nf), lerp(0.94f, 0.58f, nf), lerp(0.82f, 1.0f, nf))
        GLES20.glUniform3f(uAmbientTop, lerp(0.76f, 0.28f, nf), lerp(0.82f, 0.34f, nf), lerp(0.92f, 0.52f, nf))
        GLES20.glUniform3f(uAmbientBot, lerp(0.32f, 0.12f, nf), lerp(0.35f, 0.14f, nf), lerp(0.42f, 0.24f, nf))
        GLES20.glUniform3f(uFogColor, bgR, bgG, bgB)
        GLES20.glUniform1f(uFogDensity, lerp(0.0024f, 0.0034f, nf))
        GLES20.glUniform3f(uCameraPos, camPosX, camPosY, camPosZ)
        GLES20.glUniform3f(uBlastPos, engine.blastLightX, engine.blastLightY, engine.blastLightZ)
        GLES20.glUniform1f(uBlastIntensity, engine.blastLightIntensity)
        GLES20.glUniform1f(uBlastRadius, engine.blastLightRadius)
        GLES20.glUniform1f(uRimStrength, 0f)
        GLES20.glUniform1i(uTex, 0)

        synchronized(vpMatrix) {
            Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        }
        activeVpMatrix = vpMatrix

        drawSkyDome(nf)
        drawGroundAndRoads()
        drawScorchMarks()
        drawSidewalksAndParks()
        drawBuildings(nf > 0.48f)
        drawProps(nf > 0.35f)
        drawBarrels()
        drawPickups()
        drawTrafficCars()

        val hideExteriorPlayerCar = engine.screenMode == GameScreenMode.PLAYING &&
            engine.playerMode == PlayerMode.DRIVING &&
            engine.camMode == CameraMode.FIRST_PERSON
        if (!hideExteriorPlayerCar) {
            drawPlayerVehicle(nf > 0.35f)
        }

        drawActiveExplosives()
        drawSkyBombsAndTargets()
        drawMushroomClouds()
        drawExplosionAndDebrisVfx()

        // First-Person Cockpit OR Held Weapon Viewmodel cleanly over world depth
        if (engine.screenMode == GameScreenMode.PLAYING && engine.camMode == CameraMode.FIRST_PERSON) {
            GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
            GLES20.glUniform1f(uFogDensity, 0.0f)
            activeVpMatrix = projMatrix
            if (engine.playerMode == PlayerMode.DRIVING) {
                drawFirstPersonCockpit()
            } else {
                drawFirstPersonWeaponViewmodel()
            }
            activeVpMatrix = vpMatrix
        }

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.04f) {
            hudEmitAccum = 0f
            onFrameTick()
        }
    }

    private fun updateCamera(dt: Float) {
        val mode = engine.screenMode
        val isOnFoot = engine.playerMode == PlayerMode.ON_FOOT
        val camMode = engine.camMode

        if (mode == GameScreenMode.MENU || mode == GameScreenMode.MISSIONS || mode == GameScreenMode.SETTINGS) {
            orbitAngle += dt * 0.32f
            val r = 11.4f
            camPosX = engine.playerX + sin(orbitAngle) * r
            camPosY = 4.6f
            camPosZ = engine.playerZ + cos(orbitAngle) * r
            lookX = engine.playerX; lookY = 1.5f; lookZ = engine.playerZ
        } else if (mode == GameScreenMode.GARAGE) {
            orbitAngle += dt * 0.56f
            val r = 8.2f
            camPosX = engine.playerX + sin(orbitAngle) * r
            camPosY = 2.9f
            camPosZ = engine.playerZ + cos(orbitAngle) * r
            lookX = engine.playerX; lookY = 0.3f; lookZ = engine.playerZ
        } else if (isOnFoot) {
            val bobY = sin(engine.headBobPhase) * 0.068f * engine.headBobAmp
            camPosX = engine.footX
            camPosY = engine.footY + GameEngine.EYE_HEIGHT + bobY
            camPosZ = engine.footZ
            val cp = cos(engine.lookPitchRad)
            val fwdX = -sin(engine.lookYawRad) * cp
            val fwdY = sin(engine.lookPitchRad)
            val fwdZ = -cos(engine.lookYawRad) * cp
            if (camMode == CameraMode.FIRST_PERSON) {
                lookX = camPosX + fwdX * 10f
                lookY = camPosY + fwdY * 10f
                lookZ = camPosZ + fwdZ * 10f
            } else {
                camPosX -= fwdX * 4.5f
                camPosY += 1.5f
                camPosZ -= fwdZ * 4.5f
                lookX = engine.footX + fwdX * 6f
                lookY = engine.footY + 1.5f + fwdY * 4f
                lookZ = engine.footZ + fwdZ * 6f
            }
        } else if (camMode == CameraMode.FIRST_PERSON) {
            val spec = GameCatalog.specById(engine.saveData.selectedCar)
            val eyeY = engine.playerY + when (spec.style) {
                VehicleStyle.MONSTER -> 2.18f
                VehicleStyle.TRUCK -> 1.72f
                else -> 1.38f
            }
            val backX = sin(engine.playerAngleRad)
            val backZ = cos(engine.playerAngleRad)
            camPosX = engine.playerX + backX * 0.12f
            camPosY = eyeY + engine.carPitchKick * 1.1f
            camPosZ = engine.playerZ + backZ * 0.12f
            val pitchLook = if (engine.isSkyDropping) -12f else -0.18f + engine.carPitchKick * 4.2f
            lookX = camPosX - backX * 18f
            lookY = eyeY + pitchLook
            lookZ = camPosZ - backZ * 18f
        } else {
            val dist = when (camMode) { CameraMode.CHASE -> 11.8f; CameraMode.FAR_CHASE -> 17.5f; else -> 14.5f }
            val height = engine.playerY + when (camMode) { CameraMode.CHASE -> 5.4f; CameraMode.FAR_CHASE -> 8.2f; else -> 16.0f }
            val backX = sin(engine.playerAngleRad)
            val backZ = cos(engine.playerAngleRad)
            val desX = engine.playerX + backX * dist
            val desZ = engine.playerZ + backZ * dist
            val desLX = engine.playerX - backX * 4.5f
            val desLZ = engine.playerZ - backZ * 4.5f
            val tPos = (1f - kotlin.math.exp(-8.5f * dt)).coerceIn(0f, 1f)
            val tLook = (1f - kotlin.math.exp(-12f * dt)).coerceIn(0f, 1f)
            camPosX = lerp(camPosX, desX, tPos)
            camPosY = lerp(camPosY, height, tPos)
            camPosZ = lerp(camPosZ, desZ, tPos)
            lookX = lerp(lookX, desLX, tLook)
            lookY = lerp(lookY, engine.playerY + 1.5f, tLook)
            lookZ = lerp(lookZ, desLZ, tLook)
        }

        var sx = 0f; var sy = 0f
        if (engine.cameraShake > 0.01f) {
            sx = (rnd.nextFloat() - 0.5f) * engine.cameraShake * 0.72f
            sy = (rnd.nextFloat() - 0.5f) * engine.cameraShake * 0.72f
            engine.cameraShake = (engine.cameraShake - 3.1f * dt).coerceAtLeast(0f)
        }

        Matrix.setLookAtM(viewMatrix, 0, camPosX + sx, camPosY + sy, camPosZ, lookX, lookY, lookZ, 0f, 1f, 0f)

        val baseFov = if (viewportW < viewportH) 76f else 66f
        val skyBonus = if (engine.isSkyDropping) 12f else 0f
        val nitroBonus = if (engine.isNitroActive && mode == GameScreenMode.PLAYING && !isOnFoot) 10f else 0f
        val targetFov = (baseFov + skyBonus + nitroBonus + engine.fovPunch).coerceIn(58f, 94f)
        if (abs(currentFov - targetFov) > 0.15f) {
            currentFov = lerp(currentFov, targetFov, (dt * 9f).coerceAtMost(1f))
            updateProjection()
        }
    }

    private fun drawSkyDome(nf: Float) {
        GLES20.glDepthMask(false)
        GLES20.glUniform1f(uFogDensity, 0.0f)
        bindMesh(skyDomeMesh)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camPosX, camPosY * 0.1f, camPosZ)
        Matrix.rotateM(modelMatrix, 0, engine.timeSec * 0.8f, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, 290f, 290f, 290f)
        drawBound(skyDomeMesh, colWhite, if (nf > 0.5f) textures.skyNightTexId else textures.skyDayTexId, spec = 0f, emissive = 1.0f, alpha = 1f)
        GLES20.glUniform1f(uFogDensity, lerp(0.0024f, 0.0034f, nf))
        GLES20.glDepthMask(true)
    }

    private fun drawGroundAndRoads() {
        bindMesh(planeMesh)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.scaleM(modelMatrix, 0, 340f, 1f, 340f)
        drawBound(planeMesh, colWhite, textures.roadTexId, spec = 0.08f, emissive = 0f, alpha = 1f)

        bindMesh(boxMesh)
        for ((dx, dz) in dashXPositions) drawBoxFast(dx, 0.03f, dz, 4.5f, 0.04f, 0.35f, colYellowLine, emissive = 0.35f)
        for ((dx, dz) in dashZPositions) drawBoxFast(dx, 0.03f, dz, 0.35f, 0.04f, 4.5f, colYellowLine, emissive = 0.35f)
        for ((cx, cz) in crosswalkPositions) drawBoxFast(cx, 0.03f, cz, 0.9f, 0.04f, 2.5f, colWhiteLine, emissive = 0.18f)

        val h = GameEngine.CITY_HALF
        drawBoxFast(0f, 2.6f, -h, h * 2f, 5.2f, 3.2f, colWall)
        drawBoxFast(0f, 2.6f,  h, h * 2f, 5.2f, 3.2f, colWall)
        drawBoxFast(-h, 2.6f, 0f, 3.2f, 5.2f, h * 2f, colWall)
        drawBoxFast( h, 2.6f, 0f, 3.2f, 5.2f, h * 2f, colWall)
        drawBoxFast(0f, 4.4f, -h, h * 2f, 0.5f, 3.4f, colBorder, emissive = 0.85f)
        drawBoxFast(0f, 4.4f,  h, h * 2f, 0.5f, 3.4f, colBorder, emissive = 0.85f)
        drawBoxFast(-h, 4.4f, 0f, 3.4f, 0.5f, h * 2f, colBorder, emissive = 0.85f)
        drawBoxFast( h, 4.4f, 0f, 3.4f, 0.5f, h * 2f, colBorder, emissive = 0.85f)
    }

    private fun drawScorchMarks() {
        GLES20.glDepthMask(false)
        bindMesh(discMesh)
        for (s in engine.scorchPool) {
            if (!s.active) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, s.x, 0.048f, s.z)
            Matrix.scaleM(modelMatrix, 0, s.radius, 1f, s.radius)
            drawBound(discMesh, colWhite, textures.scorchTexId, spec = 0f, emissive = 0f, alpha = s.alpha)
        }
        GLES20.glDepthMask(true)
    }

    private fun drawSidewalksAndParks() {
        bindMesh(boxMesh)
        for ((bx, bz) in engine.sidewalks) {
            drawBoxFast(bx, 0.14f, bz, 30.8f, 0.28f, 30.8f, colCurb)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, bx, 0.22f, bz)
            Matrix.scaleM(modelMatrix, 0, 29.8f, 0.34f, 29.8f)
            drawBound(boxMesh, colSidewalk, textures.sidewalkTexId, spec = 0.05f, emissive = 0f, alpha = 1f)
        }
        for ((bx, bz) in engine.parks) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, bx, 0.43f, bz)
            Matrix.scaleM(modelMatrix, 0, 24f, 0.14f, 24f)
            drawBound(boxMesh, colGrass, textures.grassTexId, spec = 0.02f, emissive = 0f, alpha = 1f)
        }
    }

    private fun drawBuildings(isNight: Boolean) {
        GLES20.glUniform1f(uRimStrength, if (isNight) 0.28f else 0.16f)
        for (b in engine.buildings) {
            if (b.destroyed) continue
            val bx = b.x + b.wobbleOffset
            val texId = if (isNight) textures.buildingNightTexIds[b.styleIdx] else textures.buildingDayTexIds[b.styleIdx]

            // Build root matrix for smooth animated tilting collapse!
            val cp = b.collapseProgress
            val sinkY = if (b.isCollapsing) -cp * cp * (b.h * 0.85f) else 0f
            val tiltDeg = if (b.isCollapsing) cp * b.collapseMaxDeg else 0f
            Matrix.setIdentityM(carRootMatrix, 0)
            Matrix.translateM(carRootMatrix, 0, bx, sinkY + 0.35f, b.z)
            if (tiltDeg > 0.01f) {
                Matrix.rotateM(carRootMatrix, 0, tiltDeg, b.collapseTiltX, 0f, b.collapseTiltZ)
            }

            bindMesh(boxMesh)
            // Architectural ground podium base
            drawLocalBox(0f, 1.35f, 0f, b.w + 0.65f, 2.7f, b.d + 0.65f, colCurb, spec = 0.18f)

            // Main curtain-wall tower shaft
            Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, 0f, b.h * 0.5f, 0f)
            Matrix.scaleM(modelMatrix, 0, b.w, b.h, b.d)
            drawBound(boxMesh, colWhite, texId, spec = 0.38f, emissive = if (isNight) 0.60f else 0f, alpha = 1f)

            // Setback upper tier on medium & tall towers
            if (b.h > 18f) {
                val tierH = b.h * 0.26f
                Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, 0f, b.h + tierH * 0.5f, 0f)
                Matrix.scaleM(modelMatrix, 0, b.w * 0.72f, tierH, b.d * 0.72f)
                drawBound(boxMesh, colWhite, texId, spec = 0.42f, emissive = if (isNight) 0.65f else 0f, alpha = 1f)

                // Rooftop mechanical AC penthouse box & cornice
                drawLocalBox(0f, b.h + tierH + 0.35f, 0f, b.w * 0.76f, 0.7f, b.d * 0.76f, colRoof, spec = 0.22f)
                drawLocalBox(b.w * 0.16f, b.h + tierH + 1.25f, 0f, 2.2f, 1.2f, 2.0f, colAcUnit, spec = 0.2f)

                if (isNight) {
                    val accent = if (b.styleIdx % 2 == 0) colCyan else colBorder
                    drawLocalBox(0f, b.h + 0.35f, b.d * 0.5f + 0.18f, b.w + 0.3f, 0.24f, 0.15f, accent, emissive = 1f)
                    drawLocalBox(0f, b.h + 0.35f, -b.d * 0.5f - 0.18f, b.w + 0.3f, 0.24f, 0.15f, accent, emissive = 1f)
                }

                // Pyramid glass crown + spire on skyscrapers
                if (b.h > 26f) {
                    bindMesh(pyramidMesh)
                    Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, 0f, b.h + tierH + 2.8f, 0f)
                    Matrix.scaleM(modelMatrix, 0, b.w * 0.55f, 4.4f, b.d * 0.55f)
                    drawBound(pyramidMesh, if (isNight) colCyan else colGlass, 0, 0.85f, if (isNight) 0.4f else 0f, 0.92f)

                    bindMesh(cylMesh)
                    Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, 0f, b.h + tierH + 7.2f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.24f, 5.5f, 0.24f)
                    drawBound(cylMesh, colPole, 0, 0.4f, 0f, 1f)

                    bindMesh(sphereMesh)
                    Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, 0f, b.h + tierH + 10.1f, 0f)
                    Matrix.scaleM(modelMatrix, 0, 0.36f, 0.36f, 0.36f)
                    val blink = if ((engine.timeSec * 2.2f).toInt() % 2 == 0) 1f else 0.15f
                    drawBound(sphereMesh, colRedLed, 0, 0f, blink, 1f)
                    bindMesh(boxMesh)
                }
            } else {
                // Mid-rise flat cornice & rooftop unit
                drawLocalBox(0f, b.h + 0.28f, 0f, b.w + 0.55f, 0.55f, b.d + 0.55f, colRoof)
                drawLocalBox(-b.w * 0.18f, b.h + 0.95f, b.d * 0.12f, 2.0f, 1.0f, 1.6f, colAcUnit)
            }
        }
        GLES20.glUniform1f(uRimStrength, 0f)
    }

    private fun drawProps(isNight: Boolean) {
        val bulbColor = if (isNight) colLampNight else colLampDay
        val bulbEmissive = if (isNight) 1.0f else 0f

        for (p in engine.props) {
            if (p.destroyed) continue
            if (p.isLamp) {
                bindMesh(cylMesh)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, p.x, 2.95f, p.z)
                Matrix.scaleM(modelMatrix, 0, 0.16f, 5.2f, 0.16f)
                drawBound(cylMesh, colPole, 0, 0.3f, 0f, 1f)
                bindMesh(boxMesh)
                drawBoxFast(p.x + 0.55f, 5.45f, p.z, 1.3f, 0.14f, 0.14f, colPole)
                bindMesh(sphereMesh)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, p.x + 1.05f, 5.3f, p.z)
                Matrix.scaleM(modelMatrix, 0, 0.36f, 0.24f, 0.36f)
                drawBound(sphereMesh, bulbColor, 0, 0f, bulbEmissive, 1f)
            } else {
                // Multi-cluster realistic park tree!
                bindMesh(cylMesh)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, p.x, 1.45f, p.z)
                Matrix.scaleM(modelMatrix, 0, 0.36f, 2.4f, 0.36f)
                drawBound(cylMesh, colTrunk, 0, 0f, 0f, 1f)

                bindMesh(sphereMesh)
                drawSphereFast(p.x, 3.65f, p.z, 1.55f, 1.35f, 1.55f, colFoliage)
                drawSphereFast(p.x + 0.85f, 3.15f, p.z + 0.45f, 1.1f, 0.95f, 1.1f, colFoliageLight)
                drawSphereFast(p.x - 0.78f, 3.25f, p.z - 0.4f, 1.05f, 0.95f, 1.05f, colFoliageLight)
                drawSphereFast(p.x, 4.45f, p.z, 1.0f, 0.95f, 1.0f, colFoliageLight)
            }
        }
    }

    private fun drawBarrels() {
        bindMesh(cylMesh)
        for (br in engine.barrels) {
            if (br.destroyed) continue
            val isLit = br.fuseTimer >= 0f && ((engine.timeSec * 24f).toInt() % 2 == 0)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, br.x, 0.95f, br.z)
            Matrix.scaleM(modelMatrix, 0, 0.50f, 1.24f, 0.50f)
            drawBound(
                cylMesh,
                if (isLit) colBarrelPulse else colWhite,
                if (isLit) 0 else textures.barrelTexId,
                spec = 0.55f,
                emissive = if (isLit) 0.95f else 0.08f,
                alpha = 1f
            )
        }
    }

    private fun drawPickups() {
        bindMesh(boxMesh)
        val t = engine.timeSec
        engine.pickups.forEachIndexed { idx, pk ->
            if (!pk.active) return@forEachIndexed
            val py = 1.5f + sin(t * 4f + idx) * 0.35f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, pk.x, py, pk.z)
            Matrix.rotateM(modelMatrix, 0, t * 125f, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, 22f, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 1.55f, 1.55f, 1.55f)
            drawBound(boxMesh, if (pk.isRepair) colGreen else colGold, 0, 0.4f, 0.85f, 1f)
        }
    }

    private fun drawTrafficCars() {
        GLES20.glUniform1f(uRimStrength, 0.32f)
        bindMesh(boxMesh)
        for (tc in engine.trafficCars) {
            Matrix.setIdentityM(carRootMatrix, 0)
            Matrix.translateM(carRootMatrix, 0, tc.x, tc.y, tc.z)
            Matrix.rotateM(carRootMatrix, 0, tc.yaw, 0f, 1f, 0f)
            if (tc.destroyed) {
                Matrix.rotateM(carRootMatrix, 0, tc.pitch, 1f, 0f, 0f)
                Matrix.rotateM(carRootMatrix, 0, tc.roll, 0f, 0f, 1f)
            }
            val bodyC = if (tc.destroyed) colDark else tc.colorRgb
            drawLocalBox(0f, 0.65f, 0f, 2.04f, 0.72f, 4.15f, bodyC, spec = 0.65f)
            drawLocalBox(0f, 1.24f, -0.15f, 1.72f, 0.58f, 1.95f, colGlass, spec = 0.88f)
            // Headlights & taillights
            drawLocalBox(-0.68f, 0.68f, -2.1f, 0.35f, 0.16f, 0.08f, colWhite, emissive = 0.9f)
            drawLocalBox( 0.68f, 0.68f, -2.1f, 0.35f, 0.16f, 0.08f, colWhite, emissive = 0.9f)
            drawLocalBox(-0.68f, 0.68f,  2.1f, 0.38f, 0.15f, 0.08f, colTail, emissive = 0.95f)
            drawLocalBox( 0.68f, 0.68f,  2.1f, 0.38f, 0.15f, 0.08f, colTail, emissive = 0.95f)
            // Wheels
            bindMesh(cylMesh)
            drawWheel(-0.98f, 0.38f, -1.25f, 0.38f, 0.28f, 0f, 0f)
            drawWheel( 0.98f, 0.38f, -1.25f, 0.38f, 0.28f, 0f, 0f)
            drawWheel(-0.98f, 0.38f,  1.25f, 0.38f, 0.28f, 0f, 0f)
            drawWheel( 0.98f, 0.38f,  1.25f, 0.38f, 0.28f, 0f, 0f)
            bindMesh(boxMesh)
        }
        GLES20.glUniform1f(uRimStrength, 0f)
    }

    private fun drawPlayerVehicle(isNight: Boolean) {
        val spec = GameCatalog.specById(engine.displayedCarId())
        val paintRgb = GameCatalog.parseColorRgb(engine.displayedCarColorHex())
        val isMonster = spec.style == VehicleStyle.MONSTER
        val isTruck = spec.style == VehicleStyle.TRUCK
        val isCyber = spec.style == VehicleStyle.CYBER
        val isHyper = spec.style == VehicleStyle.HYPER

        val chassisY = if (isMonster) 1.05f else if (isTruck) 0.72f else 0.55f
        val bodyW = if (isMonster) 2.5f else if (isTruck) 2.3f else 2.15f
        val bodyL = if (isMonster) 4.4f else if (isTruck) 4.6f else 4.45f
        val bodyH = if (isTruck || isMonster) 0.88f else 0.64f
        val yawDeg = Math.toDegrees(engine.playerAngleRad.toDouble()).toFloat()

        Matrix.setIdentityM(carRootMatrix, 0)
        Matrix.translateM(carRootMatrix, 0, engine.playerX, engine.playerY, engine.playerZ)
        Matrix.rotateM(carRootMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(carRootMatrix, 0, Math.toDegrees(engine.carPitchKick.toDouble()).toFloat(), 1f, 0f, 0f)
        Matrix.rotateM(carRootMatrix, 0, Math.toDegrees(engine.carRollKick.toDouble()).toFloat(), 0f, 0f, 1f)

        GLES20.glUniform1f(uRimStrength, 0.45f)
        bindMesh(boxMesh)
        if (engine.playerY < 1.5f) {
            drawLocalBox(0f, 0.05f, 0f, bodyW + 0.65f, 0.02f, bodyL + 0.8f, colShadowBlob, spec = 0f, alpha = 0.45f)
        }
        // Main body + front ramming bumper
        drawLocalBox(0f, chassisY, 0f, bodyW, bodyH, bodyL, paintRgb, spec = 0.85f)
        drawLocalBox(0f, chassisY - 0.14f, -bodyL * 0.5f - 0.16f, bodyW + 0.22f, 0.32f, 0.48f, colDark, spec = 0.4f)

        // Aerodynamic sloped wedge hood on cars!
        if (!isTruck && !isMonster) {
            bindMesh(wedgeMesh)
            Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, 0f, chassisY + bodyH * 0.5f + 0.08f, -bodyL * 0.26f)
            Matrix.scaleM(modelMatrix, 0, bodyW * 0.96f, 0.28f, bodyL * 0.42f)
            drawBound(wedgeMesh, paintRgb, 0, 0.88f, 0f, 1f)
            bindMesh(boxMesh)
        }

        // Sleek cabin & glass greenhouse
        val cabL = if (isTruck || isMonster) 1.9f else 2.08f
        val cabH = if (isTruck || isMonster) 0.82f else 0.56f
        val cabZ = if (isTruck || isMonster) -0.35f else 0.24f
        val cabY = chassisY + bodyH * 0.5f + cabH * 0.5f - 0.04f
        drawLocalBox(0f, cabY, cabZ, bodyW * 0.82f, cabH, cabL, if (isCyber) colGlass else paintRgb, spec = 0.9f)
        drawLocalBox(0f, cabY + 0.02f, cabZ, bodyW * 0.85f, cabH * 0.72f, cabL * 0.88f, colGlass, spec = 0.95f)
        // Side mirrors
        drawLocalBox(-bodyW * 0.49f, cabY - 0.14f, -0.45f, 0.24f, 0.14f, 0.16f, colDark)
        drawLocalBox( bodyW * 0.49f, cabY - 0.14f, -0.45f, 0.24f, 0.14f, 0.16f, colDark)

        // Rear spoiler wing
        if (!isTruck && !isMonster) {
            drawLocalBox(0f, chassisY + bodyH * 0.5f + 0.44f, bodyL * 0.5f - 0.24f, bodyW * 0.96f, 0.10f, 0.52f, colDark, spec = 0.5f)
            drawLocalBox(-bodyW * 0.34f, chassisY + bodyH * 0.5f + 0.22f, bodyL * 0.5f - 0.24f, 0.10f, 0.42f, 0.25f, colDark)
            drawLocalBox( bodyW * 0.34f, chassisY + bodyH * 0.5f + 0.22f, bodyL * 0.5f - 0.24f, 0.10f, 0.42f, 0.25f, colDark)
        }
        if (isCyber || isHyper) {
            drawLocalBox(0f, chassisY + bodyH * 0.5f + 0.04f, 0f, 0.22f, 0.06f, bodyL + 0.04f, colCyan, emissive = 1f)
        }

        // Headlights & Taillights
        val lx = bodyW * 0.34f
        drawLocalBox(-lx, chassisY + 0.05f, -bodyL * 0.5f - 0.02f, 0.44f, 0.18f, 0.1f, colWhite, emissive = 1f)
        drawLocalBox( lx, chassisY + 0.05f, -bodyL * 0.5f - 0.02f, 0.44f, 0.18f, 0.1f, colWhite, emissive = 1f)
        drawLocalBox(-lx, chassisY + 0.08f,  bodyL * 0.5f + 0.02f, 0.46f, 0.18f, 0.1f, colTail, emissive = 1f)
        drawLocalBox( lx, chassisY + 0.08f,  bodyL * 0.5f + 0.02f, 0.46f, 0.18f, 0.1f, colTail, emissive = 1f)

        val wRadius = if (isMonster) 0.85f else if (isTruck) 0.54f else 0.44f
        val wWidth = if (isMonster) 0.62f else 0.36f
        val wheelX = bodyW * 0.5f + if (isMonster) 0.22f else 0.05f
        val steerDeg = Math.toDegrees(engine.steerAngleRad.toDouble()).toFloat()
        val spinDeg = Math.toDegrees(-engine.wheelSpinRad.toDouble()).toFloat()
        bindMesh(cylMesh)
        drawWheel(-wheelX, wRadius, -bodyL * 0.31f, wRadius, wWidth, steerDeg, spinDeg)
        drawWheel( wheelX, wRadius, -bodyL * 0.31f, wRadius, wWidth, steerDeg, spinDeg)
        drawWheel(-wheelX, wRadius,  bodyL * 0.31f, wRadius, wWidth, 0f, spinDeg)
        drawWheel( wheelX, wRadius,  bodyL * 0.31f, wRadius, wWidth, 0f, spinDeg)

        if (engine.isNitroActive) {
            val flick = 1.0f + rnd.nextFloat() * 0.9f
            for (fx in floatArrayOf(-0.52f, 0.52f)) {
                Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, fx, chassisY - 0.18f, bodyL * 0.5f + flick * 0.55f)
                Matrix.rotateM(modelMatrix, 0, 90f, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.22f, flick * 1.15f, 0.22f)
                drawBound(cylMesh, colCyan, 0, 0f, 1f, 0.92f)
            }
        }
        if (isNight) {
            GLES20.glDepthMask(false)
            bindMesh(coneMesh)
            for (bx in floatArrayOf(-0.65f, 0.65f)) {
                Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, bx, chassisY, -bodyL * 0.5f)
                drawBound(coneMesh, colBeam, 0, 0f, 1f, 0.16f)
            }
            GLES20.glDepthMask(true)
        }
        GLES20.glUniform1f(uRimStrength, 0f)
    }

    private fun drawWheel(wx: Float, wy: Float, wz: Float, radius: Float, width: Float, steerDeg: Float, spinDeg: Float) {
        Matrix.translateM(wheelPivotMatrix, 0, carRootMatrix, 0, wx, wy, wz)
        if (steerDeg != 0f) Matrix.rotateM(wheelPivotMatrix, 0, steerDeg, 0f, 1f, 0f)
        Matrix.rotateM(wheelPivotMatrix, 0, spinDeg, 1f, 0f, 0f)
        Matrix.rotateM(wheelPivotMatrix, 0, 90f, 0f, 0f, 1f)
        System.arraycopy(wheelPivotMatrix, 0, modelMatrix, 0, 16)
        Matrix.scaleM(modelMatrix, 0, radius, width, radius)
        drawBound(cylMesh, colTire, 0, 0.12f, 0f, 1f)
        System.arraycopy(wheelPivotMatrix, 0, modelMatrix, 0, 16)
        Matrix.scaleM(modelMatrix, 0, radius * 0.60f, width + 0.04f, radius * 0.60f)
        drawBound(cylMesh, colRim, 0, 0.85f, 0f, 1f)
    }

    private fun drawActiveExplosives() {
        val c4Snap = synchronized(engine) { engine.placedC4List.toList() }
        bindMesh(boxMesh)
        for (c4 in c4Snap) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, c4.x, c4.y, c4.z)
            Matrix.scaleM(modelMatrix, 0, 0.44f, 0.20f, 0.32f)
            drawBound(boxMesh, colC4Olive, 0, 0.25f, 0.1f, 1f)
            val blinkOn = sin(c4.blinkPhase) > 0f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, c4.x, c4.y + 0.14f, c4.z)
            Matrix.scaleM(modelMatrix, 0, 0.14f, 0.1f, 0.14f)
            drawBound(boxMesh, if (blinkOn) colRedLed else colDark, 0, 0f, if (blinkOn) 1f else 0f, 1f)
        }

        val grenSnap = synchronized(engine) { engine.grenades.toList() }
        bindMesh(sphereMesh)
        for (g in grenSnap) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, g.x, g.y, g.z)
            Matrix.rotateM(modelMatrix, 0, g.rotX, 1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, g.rotZ, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, 0.24f, 0.30f, 0.24f)
            val pulse = g.fuse < 0.7f && ((engine.timeSec * 16f).toInt() % 2 == 0)
            drawBound(sphereMesh, if (pulse) colRedLed else colRpgGreen, 0, 0.4f, if (pulse) 1f else 0f, 1f)
        }

        val clusterSnap = synchronized(engine) { engine.clusterBombs.toList() }
        for (cb in clusterSnap) {
            val pulse = sin(engine.timeSec * 22f) > 0f
            val r = if (cb.radius > 25f) 0.56f else 0.32f
            drawSphereFast(cb.x, cb.y, cb.z, r, r, r, if (pulse) colOrange else colDark, emissive = if (pulse) 0.9f else 0.2f)
        }

        val rktSnap = synchronized(engine) { engine.rockets.toList() }
        bindMesh(cylMesh)
        for (r in rktSnap) {
            val yawDeg = Math.toDegrees(atan2(-r.dirX, -r.dirZ).toDouble()).toFloat()
            val pitchDeg = Math.toDegrees(atan2(r.dirY, hypot(r.dirX, r.dirZ)).toDouble()).toFloat()
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, r.x, r.y, r.z)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, pitchDeg + 90f, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.16f, 1.1f, 0.16f)
            drawBound(cylMesh, colMetal, 0, 0.6f, 0.15f, 1f)
            bindMesh(sphereMesh)
            drawSphereFast(r.x - r.dirX * 0.6f, r.y - r.dirY * 0.6f, r.z - r.dirZ * 0.6f, 0.28f, 0.28f, 0.28f, colOrange, emissive = 1f)
            bindMesh(cylMesh)
        }
    }

    /** Draw falling orbital nuclear bombs with glowing target laser beacon rings on the ground! */
    private fun drawSkyBombsAndTargets() {
        val sbSnap = synchronized(engine) { engine.skyBombs.toList() }
        if (sbSnap.isEmpty()) return

        for (sb in sbSnap) {
            // Pulsing red target zone ring on the street
            val pulse = 0.72f + sin(engine.timeSec * 16f) * 0.28f
            GLES20.glDepthMask(false)
            bindMesh(ringMesh)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sb.targetX, 0.22f, sb.targetZ)
            Matrix.scaleM(modelMatrix, 0, sb.radius * 0.42f * pulse, 1f, sb.radius * 0.42f * pulse)
            drawBound(ringMesh, colRedLed, 0, 0f, 1f, 0.85f)

            // Vertical targeting laser beam shooting into the sky
            bindMesh(cylMesh)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sb.targetX, 45f, sb.targetZ)
            Matrix.scaleM(modelMatrix, 0, 0.45f, 90f, 0.45f)
            drawBound(cylMesh, colRedLed, 0, 0f, 1f, 0.24f)
            GLES20.glDepthMask(true)

            // Fat falling Nuke torpedo bomb silhouette
            Matrix.setIdentityM(carRootMatrix, 0)
            Matrix.translateM(carRootMatrix, 0, sb.x, sb.y, sb.z)
            Matrix.rotateM(carRootMatrix, 0, sb.spinDeg, 0f, 1f, 0f)

            bindMesh(sphereMesh)
            Matrix.scaleM(modelMatrix, 0, carRootMatrix, 0, 1.35f, 3.2f, 1.35f)
            drawBound(sphereMesh, colDark, 0, 0.7f, 0f, 1f)
            // Glowing yellow radiation stripe band
            bindMesh(cylMesh)
            Matrix.scaleM(modelMatrix, 0, carRootMatrix, 0, 1.42f, 1.1f, 1.42f)
            drawBound(cylMesh, colNukeYellow, 0, 0.4f, 0.9f, 1f)
            // Tail fins
            bindMesh(boxMesh)
            drawLocalBox(0f, 2.75f, 0f, 3.6f, 1.2f, 0.22f, colRedLed, emissive = 0.4f)
            drawLocalBox(0f, 2.75f, 0f, 0.22f, 1.2f, 3.6f, colRedLed, emissive = 0.4f)
            // Flaming comet bow shock nose
            bindMesh(sphereMesh)
            drawSphereFast(sb.x, sb.y - 2.2f, sb.z, 2.1f, 1.8f, 2.1f, colOrange, emissive = 1f)
        }
    }

    /** Towering animated nuclear mushroom cloud (rising stem + billowing glowing cap + ring collar). */
    private fun drawMushroomClouds() {
        GLES20.glDepthMask(false)
        for (mc in engine.mushroomPool) {
            if (!mc.active) continue
            val prog = 1f - (mc.life / mc.maxLife)
            val riseH = lerp(6f, 54f, sqrt(prog)) * mc.scale
            val capR = lerp(5f, 28f, sqrt(prog)) * mc.scale
            val stemR = lerp(2.5f, 8.5f, prog) * mc.scale
            val alpha = (1f - prog * prog).coerceIn(0f, 1f) * 0.88f

            // Fiery -> smoky transition
            val colR = lerp(1.0f, 0.36f, (prog * 1.1f).coerceIn(0f, 1f))
            val colG = lerp(0.55f, 0.16f, (prog * 1.25f).coerceIn(0f, 1f))
            val colB = lerp(0.18f, 0.12f, (prog * 1.3f).coerceIn(0f, 1f))
            tmpColor[0] = colR; tmpColor[1] = colG; tmpColor[2] = colB
            val emissive = (1f - prog * 0.78f).coerceIn(0.15f, 1f)

            // Stem column
            bindMesh(cylMesh)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, mc.x, riseH * 0.48f, mc.z)
            Matrix.scaleM(modelMatrix, 0, stemR, riseH, stemR)
            drawBound(cylMesh, tmpColor, 0, 0f, emissive * 0.85f, alpha * 0.88f)

            // Expanding glowing cap dome
            bindMesh(sphereMesh)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, mc.x, riseH, mc.z)
            Matrix.scaleM(modelMatrix, 0, capR, capR * 0.48f, capR)
            drawBound(sphereMesh, tmpColor, 0, 0f, emissive, alpha)

            // Blazing hot underside core of mushroom cap
            tmpColor[0] = 1f; tmpColor[1] = lerp(0.95f, 0.38f, prog); tmpColor[2] = lerp(0.6f, 0.05f, prog)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, mc.x, riseH - capR * 0.14f, mc.z)
            Matrix.scaleM(modelMatrix, 0, capR * 0.72f, capR * 0.25f, capR * 0.72f)
            drawBound(sphereMesh, tmpColor, 0, 0f, 1f, alpha * 0.9f)

            // Expanding collar condensation ring around stem!
            bindMesh(ringMesh)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, mc.x, riseH * 0.52f, mc.z)
            Matrix.scaleM(modelMatrix, 0, capR * 1.15f, 1f, capR * 1.15f)
            drawBound(ringMesh, colWhite, 0, 0f, 0.65f, alpha * 0.45f)
        }
        GLES20.glDepthMask(true)
    }

    private fun drawExplosionAndDebrisVfx() {
        // Tumbling concrete debris
        bindMesh(boxMesh)
        for (d in engine.debrisPool) {
            if (!d.active) continue
            val s = if (d.life < 0.4f) d.size * (d.life / 0.4f).coerceAtLeast(0.08f) else d.size
            tmpColor[0] = d.r; tmpColor[1] = d.g; tmpColor[2] = d.b
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, d.x, d.y, d.z)
            Matrix.rotateM(modelMatrix, 0, d.rotX, 1f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, d.rotY, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, s, s * 0.8f, s)
            drawBound(boxMesh, tmpColor, 0, 0.1f, 0f, 1f)
        }

        GLES20.glDepthMask(false)
        // Glowing embers / shrapnel
        bindMesh(boxMesh)
        for (e in engine.emberPool) {
            if (!e.active) continue
            val p = 1f - (e.life / e.maxLife)
            tmpColor[0] = 1f; tmpColor[1] = lerp(0.95f, 0.35f, p); tmpColor[2] = lerp(0.45f, 0.05f, p)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, e.x, e.y, e.z)
            Matrix.scaleM(modelMatrix, 0, 0.22f, 0.22f, 0.52f)
            drawBound(boxMesh, tmpColor, 0, 0f, 1f, 1f - p * 0.55f)
        }

        // Rising dark smoke plumes
        bindMesh(sphereMesh)
        for (p in engine.dustPool) {
            if (!p.active) continue
            val prog = 1f - (p.life / p.maxLife)
            val s = p.baseScale * (0.65f + prog * 1.85f)
            val alpha = (1f - prog) * if (p.isDarkSmoke) 0.78f else 0.58f
            tmpColor[0] = p.r; tmpColor[1] = p.g; tmpColor[2] = p.b
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.scaleM(modelMatrix, 0, s, s, s)
            drawBound(sphereMesh, tmpColor, 0, 0f, if (p.isDarkSmoke) 0.05f else 0.18f, alpha)
        }

        // Fiery fireball core
        for (f in engine.fireballPool) {
            if (!f.active) continue
            val prog = 1f - (f.life / f.maxLife)
            val s = lerp(f.startScale, f.endScale, sqrt(prog))
            if (prog < 0.25f) {
                val k = prog / 0.25f
                tmpColor[0] = 1f; tmpColor[1] = lerp(1f, 0.80f, k); tmpColor[2] = lerp(0.90f, 0.18f, k)
            } else if (prog < 0.65f) {
                val k = (prog - 0.25f) / 0.40f
                tmpColor[0] = 1f; tmpColor[1] = lerp(0.80f, 0.28f, k); tmpColor[2] = lerp(0.18f, 0.04f, k)
            } else {
                val k = (prog - 0.65f) / 0.35f
                tmpColor[0] = lerp(1f, 0.32f, k); tmpColor[1] = lerp(0.28f, 0.08f, k); tmpColor[2] = 0.04f
            }
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, f.x, f.y, f.z)
            Matrix.scaleM(modelMatrix, 0, s, s * 0.92f, s)
            drawBound(sphereMesh, tmpColor, 0, 0f, 1f, (1f - prog * prog) * 0.95f)
        }

        // Expanding shockwave rings & blast domes
        for (sw in engine.shockwavePool) {
            if (!sw.active) continue
            val prog = 1f - (sw.life / sw.maxLife)
            val r = lerp(1.2f, sw.maxRadius, sqrt(prog))
            val alpha = (1f - prog) * if (sw.isVerticalDome) 0.30f else 0.72f
            tmpColor[0] = sw.r; tmpColor[1] = sw.g; tmpColor[2] = sw.b
            if (sw.isVerticalDome) {
                bindMesh(sphereMesh)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sw.x, sw.y, sw.z)
                Matrix.scaleM(modelMatrix, 0, r, r * 0.68f, r)
                drawBound(sphereMesh, tmpColor, 0, 0f, 1f, alpha)
            } else {
                bindMesh(ringMesh)
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, sw.x, sw.y, sw.z)
                Matrix.scaleM(modelMatrix, 0, r, 1f, r)
                drawBound(ringMesh, tmpColor, 0, 0f, 1f, alpha)
            }
        }
        GLES20.glDepthMask(true)
    }

    private fun drawFirstPersonCockpit() {
        val paintRgb = GameCatalog.parseColorRgb(engine.displayedCarColorHex())
        val steerDeg = Math.toDegrees(engine.steerAngleRad.toDouble()).toFloat() * 1.95f
        val speedKmh = (hypot(engine.playerVx, engine.playerVz) * 3.4f).toFloat()

        val vib = if (speedKmh > 5f) sin(engine.timeSec * 44f) * 0.002f else 0f
        Matrix.setIdentityM(carRootMatrix, 0)
        Matrix.translateM(carRootMatrix, 0, 0f, vib - engine.carPitchKick * 0.14f, 0f)
        Matrix.rotateM(carRootMatrix, 0, Math.toDegrees(engine.carRollKick.toDouble()).toFloat() * 0.5f, 0f, 0f, 1f)

        bindMesh(boxMesh)
        drawLocalBox(0f, -0.34f, -1.35f, 1.58f, 0.12f, 1.0f, paintRgb, spec = 0.88f)
        drawLocalBox(0f, -0.35f, -0.68f, 1.78f, 0.24f, 0.56f, colDash, spec = 0.35f)
        drawLocalBox(-0.26f, -0.22f, -0.58f, 0.54f, 0.14f, 0.26f, colDark, spec = 0.45f)
        val barCol = if (engine.isNitroActive) colCyan else colGreen
        val fillW = (0.38f * (speedKmh / 160f).coerceIn(0.12f, 1f))
        drawLocalBox(-0.26f - (0.38f - fillW) * 0.5f, -0.20f, -0.44f, fillW, 0.032f, 0.02f, barCol, emissive = 1f)

        Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, -0.86f, 0.14f, -0.66f)
        Matrix.rotateM(modelMatrix, 0, -14f, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, 0.085f, 0.96f, 0.085f)
        drawBound(boxMesh, colDark, 0, 0.2f, 0f, 1f)
        Matrix.translateM(modelMatrix, 0, carRootMatrix, 0,  0.86f, 0.14f, -0.66f)
        Matrix.rotateM(modelMatrix, 0,  14f, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, 0.085f, 0.96f, 0.085f)
        drawBound(boxMesh, colDark, 0, 0.2f, 0f, 1f)
        drawLocalBox(0f, 0.62f, -0.64f, 1.85f, 0.09f, 0.12f, colDark)

        // Rotating 3D Steering Wheel
        Matrix.translateM(localMatrix, 0, carRootMatrix, 0, -0.26f, -0.28f, -0.48f)
        Matrix.rotateM(localMatrix, 0, -24f, 1f, 0f, 0f)
        Matrix.rotateM(localMatrix, 0, steerDeg, 0f, 0f, 1f)
        bindMesh(torusMesh)
        System.arraycopy(localMatrix, 0, modelMatrix, 0, 16)
        drawBound(torusMesh, colDark, 0, 0.45f, 0f, 1f)
        bindMesh(boxMesh)
        Matrix.scaleM(modelMatrix, 0, localMatrix, 0, 0.13f, 0.11f, 0.06f)
        drawBound(boxMesh, colDark, 0, 0.4f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, localMatrix, 0, 0.42f, 0.045f, 0.04f)
        drawBound(boxMesh, colMetal, 0, 0.6f, 0f, 1f)
        Matrix.translateM(modelMatrix, 0, localMatrix, 0, 0f, -0.10f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.045f, 0.22f, 0.04f)
        drawBound(boxMesh, colMetal, 0, 0.6f, 0f, 1f)
        Matrix.translateM(modelMatrix, 0, localMatrix, 0, 0f, 0.22f, 0.01f)
        Matrix.scaleM(modelMatrix, 0, 0.04f, 0.05f, 0.055f)
        drawBound(boxMesh, colBorder, 0, 0f, 0.6f, 1f)
    }

    private fun drawFirstPersonWeaponViewmodel() {
        val bobX = cos(engine.headBobPhase) * 0.018f * engine.headBobAmp
        val bobY = sin(engine.headBobPhase * 2f) * 0.014f * engine.headBobAmp
        val recoilZ = engine.weaponRecoil * 0.20f
        val equipDrop = engine.weaponEquipAnim * 0.28f

        Matrix.setIdentityM(carRootMatrix, 0)
        Matrix.translateM(carRootMatrix, 0, 0.34f + bobX, -0.26f + bobY - equipDrop, -0.58f + recoilZ)
        Matrix.rotateM(carRootMatrix, 0, engine.weaponRecoil * 16f, 1f, 0f, 0f)

        when (engine.selectedExplosive) {
            ExplosiveType.RPG -> {
                bindMesh(cylMesh)
                Matrix.rotateM(modelMatrix, 0, carRootMatrix, 0, 90f, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.055f, 0.92f, 0.055f)
                drawBound(cylMesh, colRpgGreen, 0, 0.45f, 0f, 1f)
                Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, 0f, 0f, -0.05f)
                Matrix.rotateM(modelMatrix, 0, 90f, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.068f, 0.34f, 0.068f)
                drawBound(cylMesh, colWood, 0, 0.2f, 0f, 1f)
                bindMesh(sphereMesh)
                Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, 0f, 0f, -0.52f)
                Matrix.scaleM(modelMatrix, 0, 0.075f, 0.075f, 0.16f)
                drawBound(sphereMesh, colMetal, 0, 0.7f, 0f, 1f)
                Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, 0f, 0.09f, -0.32f)
                Matrix.scaleM(modelMatrix, 0, 0.02f, 0.045f, 0.02f)
                drawBound(sphereMesh, colRedLed, 0, 0f, 0.9f, 1f)
            }
            ExplosiveType.C4 -> {
                bindMesh(boxMesh)
                drawLocalBox(0f, 0f, 0f, 0.22f, 0.12f, 0.16f, colC4Olive, spec = 0.25f)
                drawLocalBox(0f, 0.065f, 0f, 0.12f, 0.03f, 0.10f, colDark, spec = 0.4f)
                val blink = sin(engine.timeSec * 8f) > 0f
                drawLocalBox(0.03f, 0.088f, 0f, 0.032f, 0.022f, 0.032f, if (blink) colRedLed else colDark, emissive = if (blink) 1f else 0f)
                drawLocalBox(-0.07f, 0.13f, -0.02f, 0.015f, 0.16f, 0.015f, colMetal)
            }
            ExplosiveType.GRENADE -> {
                bindMesh(sphereMesh)
                Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, 0f, 0.02f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.095f, 0.118f, 0.095f)
                drawBound(sphereMesh, colRpgGreen, 0, 0.5f, 0f, 1f)
                bindMesh(boxMesh)
                drawLocalBox(0f, 0.13f, 0f, 0.055f, 0.05f, 0.055f, colMetal, spec = 0.8f)
                drawLocalBox(0.055f, 0.06f, 0f, 0.025f, 0.15f, 0.04f, colMetal, spec = 0.7f)
            }
            ExplosiveType.MEGA -> {
                val pulse = sin(engine.timeSec * 10f) > 0f
                bindMesh(sphereMesh)
                Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, 0f, 0.02f, -0.04f)
                Matrix.scaleM(modelMatrix, 0, 0.14f, 0.14f, 0.14f)
                drawBound(sphereMesh, colDark, 0, 0.75f, 0f, 1f)
                Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, 0f, 0.02f, -0.04f)
                Matrix.scaleM(modelMatrix, 0, 0.148f, 0.045f, 0.148f)
                drawBound(sphereMesh, if (pulse) colOrange else colNukeYellow, 0, 0f, 1f, 1f)
            }
            ExplosiveType.NUKE -> {
                // Tactical yellow/black orbital airstrike radio designator!
                bindMesh(boxMesh)
                drawLocalBox(0f, 0f, 0f, 0.14f, 0.22f, 0.07f, colNukeYellow, spec = 0.35f)
                drawLocalBox(0f, 0.04f, -0.038f, 0.10f, 0.08f, 0.015f, colCyan, emissive = 0.9f)
                drawLocalBox(0.045f, 0.19f, 0f, 0.018f, 0.20f, 0.018f, colDark)
                drawLocalBox(0f, -0.06f, -0.04f, 0.045f, 0.045f, 0.025f, colRedLed, emissive = 1f)
            }
        }
    }

    private fun drawSphereFast(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, color: FloatArray, emissive: Float = 0f) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawBound(sphereMesh, color, 0, 0.05f, emissive, 1f)
    }

    private fun drawLocalBox(lx: Float, ly: Float, lz: Float, sx: Float, sy: Float, sz: Float, color: FloatArray, spec: Float = 0.1f, emissive: Float = 0f, alpha: Float = 1f) {
        Matrix.translateM(modelMatrix, 0, carRootMatrix, 0, lx, ly, lz)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawBound(boxMesh, color, 0, spec, emissive, alpha)
    }

    private fun drawBoxFast(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, color: FloatArray, emissive: Float = 0f) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawBound(boxMesh, color, 0, 0.05f, emissive, 1f)
    }

    private fun bindMesh(mesh: GlMesh) {
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 0, mesh.posBuffer)
        GLES20.glEnableVertexAttribArray(aNorm)
        GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, 0, mesh.normBuffer)
        GLES20.glEnableVertexAttribArray(aUv)
        GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, 0, mesh.uvBuffer)
    }

    private fun drawBound(mesh: GlMesh, color: FloatArray, texId: Int, spec: Float, emissive: Float, alpha: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, activeVpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(uColor, color[0], color[1], color[2])
        GLES20.glUniform1f(uSpecStrength, spec)
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform1f(uAlpha, alpha)
        if (texId != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniform1i(uUseTex, 1)
        } else {
            GLES20.glUniform1i(uUseTex, 0)
        }
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun buildProgram(vs: String, fs: String): Int {
        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, vs)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fs)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vShader)
        GLES20.glAttachShader(prog, fShader)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        return s
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNorm;
            attribute vec2 aUv;
            varying vec3 vWorldPos;
            varying vec3 vWorldNorm;
            varying vec2 vUv;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vec3 wn = (uModel * vec4(aNorm, 0.0)).xyz;
                vWorldNorm = normalize(wn + vec3(0.0, 0.0001, 0.0));
                vUv = aUv;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uColor;
            uniform int uUseTex;
            uniform sampler2D uTex;
            uniform vec3 uLightDir;
            uniform vec3 uSunColor;
            uniform vec3 uAmbientTop;
            uniform vec3 uAmbientBot;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCameraPos;
            uniform float uSpecStrength;
            uniform float uEmissive;
            uniform float uAlpha;
            uniform float uRimStrength;
            uniform vec3 uBlastPos;
            uniform float uBlastIntensity;
            uniform float uBlastRadius;
            varying vec3 vWorldPos;
            varying vec3 vWorldNorm;
            varying vec2 vUv;
            void main() {
                vec3 baseCol = uColor;
                if (uUseTex == 1) {
                    baseCol *= texture2D(uTex, vUv).rgb;
                }
                vec3 n = normalize(vWorldNorm);
                vec3 l = normalize(uLightDir);
                vec3 v = normalize(uCameraPos - vWorldPos);
                float ndl = max(dot(n, l), 0.0);
                vec3 hemi = mix(uAmbientBot, uAmbientTop, n.y * 0.5 + 0.5);
                vec3 lit = baseCol * (hemi + uSunColor * ndl * 0.96);

                // Crisp glossy specular reflection
                if (uSpecStrength > 0.01 && ndl > 0.0) {
                    vec3 h = normalize(l + v);
                    float sp = pow(max(dot(n, h), 0.0), 32.0) * uSpecStrength;
                    lit += uSunColor * sp;
                }

                // Fresnel edge rim sheen on cars & glass skyscrapers
                if (uRimStrength > 0.01) {
                    float rim = pow(1.0 - max(dot(n, v), 0.0), 3.0);
                    lit += uAmbientTop * rim * uRimStrength;
                }

                // Dynamic fiery blast point light illumination
                if (uBlastIntensity > 0.01) {
                    vec3 toBlast = uBlastPos - vWorldPos;
                    float bd = length(toBlast);
                    if (bd < uBlastRadius) {
                        float att = 1.0 - (bd / uBlastRadius);
                        att = att * att;
                        float bndl = max(dot(n, normalize(toBlast)), 0.22);
                        vec3 blastCol = vec3(1.0, 0.56, 0.18);
                        lit += baseCol * blastCol * (att * bndl * uBlastIntensity * 1.6);
                    }
                }

                lit = mix(lit, baseCol, clamp(uEmissive, 0.0, 1.0));
                float dist = length(uCameraPos - vWorldPos);
                float fog = 1.0 - exp(-pow(dist * uFogDensity, 2.0));
                vec3 finalCol = mix(lit, uFogColor, clamp(fog, 0.0, 1.0));
                gl_FragColor = vec4(finalCol, uAlpha);
            }
        """
    }
}
