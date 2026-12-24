package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Supercharged simulation engine for City Smash 3D:
 * - Landscape first-person driving & on-foot exploration (enter/exit anytime)
 * - Sky-Drop / Parachute dive from 92m altitude with steerable descent & shockwave landing slam
 * - Full 5-weapon explosive arsenal: C4, Grenade, RPG-7, MEGA Cluster Bomb, & Orbital NUKE Airstrike
 * - Smooth animated building collapses, hit-stop punch, mushroom clouds, double shockwaves, & chain-reacting barrels
 */
class GameEngine(
    private val soundEngine: SoundEngine,
    private val onStateDirty: (SaveData) -> Unit,
    private val onToast: (String) -> Unit,
    private val onWorldPopup: (wx: Float, wy: Float, wz: Float, text: String, colorHex: Long) -> Unit
) {
    companion object {
        const val CITY_HALF = 144f
        val ROAD_CENTERS = floatArrayOf(-132f, -88f, -44f, 0f, 44f, 88f, 132f)
        val BLOCK_CENTERS = floatArrayOf(-110f, -66f, -22f, 22f, 66f, 110f)
        const val MAX_DEBRIS = 180
        const val MAX_DUST = 120
        const val MAX_FIREBALLS = 95
        const val MAX_SHOCKWAVES = 20
        const val MAX_EMBERS = 140
        const val MAX_SCORCH = 32
        const val MAX_MUSHROOMS = 6
        const val EYE_HEIGHT = 1.72f
    }

    @Volatile var saveData: SaveData = SaveData()
    @Volatile var screenMode: GameScreenMode = GameScreenMode.MENU
    @Volatile var playerMode: PlayerMode = PlayerMode.DRIVING
    @Volatile var camMode: CameraMode = CameraMode.FIRST_PERSON
    @Volatile var selectedExplosive: ExplosiveType = ExplosiveType.RPG
    @Volatile var garagePreviewCarId: String = "volt"
    @Volatile var nightFactor: Float = 0f
    @Volatile var quality: GraphicsQuality = GraphicsQuality.MED
    val input = TouchInputState()

    // Player car state
    @Volatile var playerX = 0f
    @Volatile var playerY = 0f
    @Volatile var playerZ = 0f
    @Volatile var playerVx = 0f
    @Volatile var playerVy = 0f
    @Volatile var playerVz = 0f
    @Volatile var playerAngleRad = 0f
    @Volatile var steerAngleRad = 0f
    @Volatile var wheelSpinRad = 0f
    @Volatile var playerHp = 115f
    @Volatile var playerMaxHp = 115f
    @Volatile var playerNitro = 100f
    @Volatile var carPitchKick = 0f
    @Volatile var carRollKick = 0f

    // On-foot FPS state
    @Volatile var footX = 0f
    @Volatile var footY = 0f
    @Volatile var footZ = 0f
    @Volatile var footVy = 0f
    @Volatile var lookYawRad = 0f
    @Volatile var lookPitchRad = 0f
    @Volatile var headBobPhase = 0f
    @Volatile var headBobAmp = 0f
    @Volatile var weaponRecoil = 0f
    @Volatile var weaponEquipAnim = 0f
    @Volatile var crosshairLocked = false

    // Sky-Drop state (works both driving & on foot!)
    @Volatile var isSkyDropping = false
    @Volatile var skyDropCooldown = 0f

    // Shared gameplay state
    @Volatile var playerScore = 0
    @Volatile var combo = 1
    @Volatile var comboTimer = 0f
    @Volatile var isNitroActive = false
    @Volatile var cameraShake = 0f
    @Volatile var blastScreenFlash = 0f
    @Volatile var nukeFlash = 0f
    @Volatile var hitStopTimer = 0f
    @Volatile var fovPunch = 0f
    @Volatile var timeSec = 0f

    // Dynamic blast point light passed directly to GLSL shader
    @Volatile var blastLightX = 0f
    @Volatile var blastLightY = 4f
    @Volatile var blastLightZ = 0f
    @Volatile var blastLightIntensity = 0f
    @Volatile var blastLightRadius = 48f

    private var autoCycleTime = 0f
    private var fireCooldown = 0f
    private val rnd = Random(1337)

    // World entities
    val sidewalks = ArrayList<Pair<Float, Float>>()
    val parks = ArrayList<Pair<Float, Float>>()
    val buildings = ArrayList<BuildingEntity>()
    val props = ArrayList<PropEntity>()
    val barrels = ArrayList<BarrelEntity>()
    val trafficCars = ArrayList<TrafficCarEntity>()
    val pickups = ArrayList<PickupEntity>()

    // Active projectiles & explosives
    val placedC4List = ArrayList<PlacedC4>()
    val grenades = ArrayList<GrenadeEntity>()
    val rockets = ArrayList<RocketEntity>()
    val skyBombs = ArrayList<SkyBombEntity>()
    val clusterBombs = ArrayList<ClusterBombEntity>()

    // Pooled VFX
    val debrisPool = Array(MAX_DEBRIS) { DebrisParticle() }
    val dustPool = Array(MAX_DUST) { DustParticle() }
    val fireballPool = Array(MAX_FIREBALLS) { FireballParticle() }
    val shockwavePool = Array(MAX_SHOCKWAVES) { ShockwaveRing() }
    val emberPool = Array(MAX_EMBERS) { EmberSpark() }
    val scorchPool = Array(MAX_SCORCH) { ScorchDecal() }
    val mushroomPool = Array(MAX_MUSHROOMS) { MushroomCloud() }

    private var debrisCursor = 0
    private var dustCursor = 0
    private var fireballCursor = 0
    private var shockwaveCursor = 0
    private var emberCursor = 0
    private var scorchCursor = 0
    private var mushroomCursor = 0

    init {
        populateCity()
    }

    fun applySave(data: SaveData) {
        saveData = data
        quality = data.quality
        camMode = CameraMode.fromIndex(data.preferredCamera)
        soundEngine.enabled = data.soundEnabled
        garagePreviewCarId = data.selectedCar
        val stats = activeCarStats()
        playerMaxHp = stats.maxHp
        playerHp = playerHp.coerceAtMost(playerMaxHp)
    }

    fun activeCarStats(): ActiveCarStats {
        val spec = GameCatalog.specById(saveData.selectedCar)
        val upg = saveData.upgrades[spec.id] ?: VehicleUpgrades()
        return ActiveCarStats(
            spec = spec,
            topSpeed = spec.baseSpeed + (upg.speed - 1) * 4.5f,
            accel = spec.baseAccel + (upg.accel - 1) * 4.2f,
            handling = spec.baseHandling + (upg.handling - 1) * 0.28f,
            maxHp = spec.baseHp + (upg.durability - 1) * 35f,
            smashPower = spec.smashPower + (upg.durability - 1) * 0.24f,
            radius = spec.radius,
            blastMultiplier = 1.0f + (upg.blastPower - 1) * 0.30f
        )
    }

    fun displayedCarId(): String =
        if (screenMode == GameScreenMode.GARAGE) garagePreviewCarId else saveData.selectedCar

    fun displayedCarColorHex(): String {
        val id = displayedCarId()
        return saveData.colors[id] ?: GameCatalog.specById(id).defaultColor
    }

    fun resetPlayerCar(keepScore: Boolean) {
        val stats = activeCarStats()
        playerMode = PlayerMode.DRIVING
        playerX = 0f; playerY = 0f; playerZ = 0f
        playerVx = 0f; playerVy = 0f; playerVz = 0f
        playerAngleRad = 0f
        steerAngleRad = 0f
        playerMaxHp = stats.maxHp
        playerHp = stats.maxHp
        playerNitro = 100f
        isNitroActive = false
        isSkyDropping = false
        lookYawRad = 0f
        lookPitchRad = 0f
        carPitchKick = 0f
        carRollKick = 0f
        if (!keepScore) {
            playerScore = 0
            combo = 1
            comboTimer = 0f
            synchronized(this) {
                placedC4List.clear()
                grenades.clear()
                rockets.clear()
                skyBombs.clear()
                clusterBombs.clear()
            }
        }
    }

    fun toggleEnterExitVehicle() {
        if (isSkyDropping) return
        if (playerMode == PlayerMode.DRIVING) {
            val leftX = -cos(playerAngleRad)
            val leftZ = sin(playerAngleRad)
            val spawnDist = activeCarStats().radius + 1.35f
            footX = (playerX + leftX * spawnDist).coerceIn(-CITY_HALF + 4f, CITY_HALF - 4f)
            footZ = (playerZ + leftZ * spawnDist).coerceIn(-CITY_HALF + 4f, CITY_HALF - 4f)
            footY = 0f
            footVy = 0f
            lookYawRad = playerAngleRad
            lookPitchRad = 0f
            playerVx *= 0.2f
            playerVz *= 0.2f
            isNitroActive = false
            input.gas = false; input.rev = false; input.nitro = false; input.steer = 0f; input.moveY = 0f
            playerMode = PlayerMode.ON_FOOT
            soundEngine.playClick()
            weaponEquipAnim = 1f
        } else {
            val d = hypot(footX - playerX, footZ - playerZ)
            if (d <= 6.5f) {
                playerMode = PlayerMode.DRIVING
                input.steer = 0f; input.moveY = 0f
                soundEngine.playClick()
            }
        }
    }

    /** Launch the player high into the sky (on foot or in car) to skydive & slam down into the city! */
    fun triggerSkyDrop() {
        if (screenMode != GameScreenMode.PLAYING || isSkyDropping || skyDropCooldown > 0f) return
        isSkyDropping = true
        skyDropCooldown = 1.2f
        if (playerMode == PlayerMode.DRIVING) {
            playerY = 92f
            playerVy = -14f
        } else {
            footY = 92f
            footVy = -12f
            lookPitchRad = -0.82f // Look down dramatically over the sprawling 3D city!
        }
        fovPunch = 14f
        cameraShake = 0.55f
        soundEngine.playRpgLaunch()
        onToast(GameStrings.get(saveData.lang, "skydrop"))
    }

    /** Call an orbital nuclear bomb strike dropping straight from the sky onto your aim target! */
    fun callNukeAirstrike() {
        if (screenMode != GameScreenMode.PLAYING) return
        val blastMult = activeCarStats().blastMultiplier
        val (ox, oy, oz) = getAimOrigin()
        val (dx, dy, dz) = getAimDirection()
        val hit = raycastWorld(ox, oy, oz, dx, dy, dz, maxDist = 95f)
        val tx = (hit?.x ?: (ox + dx * 28f)).coerceIn(-CITY_HALF + 8f, CITY_HALF - 8f)
        val tz = (hit?.z ?: (oz + dz * 28f)).coerceIn(-CITY_HALF + 8f, CITY_HALF - 8f)

        synchronized(this) {
            if (skyBombs.size >= 4) skyBombs.removeAt(0)
            skyBombs.add(
                SkyBombEntity(
                    targetX = tx,
                    targetZ = tz,
                    x = tx,
                    y = 108f,
                    z = tz,
                    vy = -44f,
                    isNuke = true,
                    power = 2.95f * blastMult.coerceAtMost(1.8f),
                    radius = 52f * (0.9f + blastMult * 0.14f)
                )
            )
        }
        soundEngine.playFallingWhistle()
        cameraShake = (cameraShake + 0.35f).coerceAtMost(1.8f)
    }

    fun addLookDelta(dxNorm: Float, dyNorm: Float) {
        val sens = 2.65f
        lookYawRad -= dxNorm * sens
        lookPitchRad = (lookPitchRad - dyNorm * sens * 0.78f).coerceIn(-1.32f, 1.18f)
    }

    fun jump() {
        if (playerMode == PlayerMode.ON_FOOT && footY <= 0.05f && !isSkyDropping) {
            footVy = 9.2f
        }
    }

    fun selectExplosive(type: ExplosiveType) {
        if (selectedExplosive != type) {
            selectedExplosive = type
            weaponEquipAnim = 1f
            soundEngine.playClick()
        }
    }

    fun triggerPrimaryExplosiveAction() {
        if (screenMode != GameScreenMode.PLAYING || fireCooldown > 0f) return
        when (selectedExplosive) {
            ExplosiveType.C4 -> plantC4()
            ExplosiveType.GRENADE -> throwGrenade()
            ExplosiveType.RPG -> fireRpg()
            ExplosiveType.MEGA -> throwMegaBomb()
            ExplosiveType.NUKE -> {
                fireCooldown = 0.75f
                weaponRecoil = 1.0f
                callNukeAirstrike()
            }
        }
    }

    private fun getAimOrigin(): Triple<Float, Float, Float> {
        return if (playerMode == PlayerMode.ON_FOOT) {
            Triple(footX, footY + EYE_HEIGHT, footZ)
        } else {
            Triple(playerX, playerY + 1.75f, playerZ)
        }
    }

    private fun getAimDirection(): Triple<Float, Float, Float> {
        val yaw = if (playerMode == PlayerMode.ON_FOOT) lookYawRad else playerAngleRad
        val pitch = if (playerMode == PlayerMode.ON_FOOT) lookPitchRad else if (isSkyDropping) -0.95f else 0.04f
        val cp = cos(pitch)
        val dx = -sin(yaw) * cp
        val dy = sin(pitch)
        val dz = -cos(yaw) * cp
        return Triple(dx, dy, dz)
    }

    private fun plantC4() {
        fireCooldown = 0.25f
        weaponRecoil = 0.65f
        val (ox, oy, oz) = getAimOrigin()
        val (dx, dy, dz) = getAimDirection()
        val hit = raycastWorld(ox, oy, oz, dx, dy, dz, maxDist = 14f)
        val c4 = if (hit != null) {
            PlacedC4(
                x = hit.x, y = hit.y, z = hit.z,
                normalX = hit.nx, normalY = hit.ny, normalZ = hit.nz,
                attachedTraffic = hit.traffic
            )
        } else {
            PlacedC4(
                x = (ox + dx * 3.0f).coerceIn(-CITY_HALF + 3f, CITY_HALF - 3f),
                y = 0.14f,
                z = (oz + dz * 3.0f).coerceIn(-CITY_HALF + 3f, CITY_HALF - 3f),
                normalX = 0f, normalY = 1f, normalZ = 0f
            )
        }
        synchronized(this) {
            if (placedC4List.size >= 14) placedC4List.removeAt(0)
            placedC4List.add(c4)
        }
        soundEngine.playBeep()
    }

    fun detonateAllC4() {
        synchronized(this) {
            if (placedC4List.isEmpty()) return
            soundEngine.playDetonatorClick()
            placedC4List.forEachIndexed { idx, c4 ->
                if (c4.detonateTimer < 0f) {
                    c4.detonateTimer = idx * 0.09f + 0.03f
                }
            }
        }
    }

    private fun throwGrenade() {
        fireCooldown = 0.36f
        weaponRecoil = 0.9f
        val (ox, oy, oz) = getAimOrigin()
        val (dx, dy, dz) = getAimDirection()
        val throwSpeed = 24f
        val g = GrenadeEntity(
            x = ox + dx * 0.9f,
            y = (oy + dy * 0.9f - 0.15f).coerceAtLeast(0.6f),
            z = oz + dz * 0.9f,
            vx = dx * throwSpeed,
            vy = (dy * throwSpeed + 6.2f).coerceAtLeast(2.5f),
            vz = dz * throwSpeed
        )
        synchronized(this) { grenades.add(g) }
        soundEngine.playClick()
    }

    private fun throwMegaBomb() {
        fireCooldown = 0.52f
        weaponRecoil = 1.0f
        val (ox, oy, oz) = getAimOrigin()
        val (dx, dy, dz) = getAimDirection()
        val blastMult = activeCarStats().blastMultiplier
        val speed = 22f
        val cb = ClusterBombEntity(
            x = ox + dx * 1.1f,
            y = (oy + dy * 1.1f).coerceAtLeast(0.9f),
            z = oz + dz * 1.1f,
            vx = dx * speed,
            vy = (dy * speed + 7.2f).coerceAtLeast(2.0f),
            vz = dz * speed,
            fuse = 1.15f,
            power = 2.0f * blastMult,
            radius = 31f * (0.88f + blastMult * 0.16f)
        )
        synchronized(this) { clusterBombs.add(cb) }
        soundEngine.playRpgLaunch()
    }

    private fun fireRpg() {
        fireCooldown = 0.48f
        weaponRecoil = 1.0f
        cameraShake = (cameraShake + 0.45f).coerceAtMost(2.5f)
        val (ox, oy, oz) = getAimOrigin()
        val (dx, dy, dz) = getAimDirection()
        val rightX = cos(if (playerMode == PlayerMode.ON_FOOT) lookYawRad else playerAngleRad)
        val rightZ = -sin(if (playerMode == PlayerMode.ON_FOOT) lookYawRad else playerAngleRad)
        val sx = ox + dx * 1.15f + rightX * 0.24f
        val sy = (oy + dy * 1.15f - 0.18f).coerceAtLeast(0.5f)
        val sz = oz + dz * 1.15f + rightZ * 0.24f
        synchronized(this) {
            rockets.add(RocketEntity(sx, sy, sz, dx, dy, dz, speed = 74f))
        }
        spawnDust(sx, sy, sz, 4, 0.85f, 0.82f, 0.78f, 0.85f, dark = false)
        spawnFireball(sx + dx * 0.4f, sy, sz + dz * 0.4f, 2, 0.55f, 1.35f, 0.18f)
        soundEngine.playRpgLaunch()
    }

    fun rebuildCity() {
        synchronized(this) {
            buildings.forEach {
                it.destroyed = false
                it.isCollapsing = false
                it.collapseProgress = 0f
                it.hp = it.maxHp
                it.rebuildTimer = 0f
                it.hitFlash = 0f
                it.wobbleOffset = 0f
            }
            props.forEach {
                it.destroyed = false
                it.rebuildTimer = 0f
            }
            barrels.forEach {
                it.destroyed = false
                it.fuseTimer = -1f
                it.rebuildTimer = 0f
            }
            scorchPool.forEach { it.active = false }
            mushroomPool.forEach { it.active = false }
            placedC4List.clear()
            grenades.clear()
            rockets.clear()
            skyBombs.clear()
            clusterBombs.clear()
        }
        onToast(GameStrings.get(saveData.lang, "city_rebuilt"))
    }

    private fun populateCity() {
        BLOCK_CENTERS.forEachIndexed { ix, bx ->
            BLOCK_CENTERS.forEachIndexed { iz, bz ->
                sidewalks.add(bx to bz)
                props.add(PropEntity(true, bx - 13.4f, bz - 13.4f, floatArrayOf(1f, 0.96f, 0.62f)))
                props.add(PropEntity(true, bx + 13.4f, bz + 13.4f, floatArrayOf(1f, 0.96f, 0.62f)))

                if ((ix + iz) % 2 == 0) {
                    barrels.add(BarrelEntity(bx - 12.2f, bz + 11.4f))
                    barrels.add(BarrelEntity(bx - 11.0f, bz + 12.3f))
                } else {
                    barrels.add(BarrelEntity(bx + 11.6f, bz - 11.2f))
                    barrels.add(BarrelEntity(bx + 12.5f, bz - 9.8f))
                }

                val isPark = (ix + iz) % 5 == 2
                when {
                    isPark -> {
                        parks.add(bx to bz)
                        props.add(PropEntity(false, bx - 7f, bz - 7f, floatArrayOf(0.18f, 0.49f, 0.2f)))
                        props.add(PropEntity(false, bx + 7f, bz - 7f, floatArrayOf(0.18f, 0.49f, 0.2f)))
                        props.add(PropEntity(false, bx - 7f, bz + 7f, floatArrayOf(0.18f, 0.49f, 0.2f)))
                        props.add(PropEntity(false, bx + 7f, bz + 7f, floatArrayOf(0.18f, 0.49f, 0.2f)))
                        addBuilding(bx, bz, 5.5f, 8f, 5.5f, 3)
                        barrels.add(BarrelEntity(bx + 3.4f, bz))
                        barrels.add(BarrelEntity(bx - 3.4f, bz))
                    }
                    (ix * 3 + iz) % 3 == 0 -> {
                        val w = 15f + ((ix + iz) % 3) * 2f
                        val d = 15f + ((ix * 2 + iz) % 3) * 2f
                        val h = 25f + ((ix * 5 + iz * 7) % 26)
                        addBuilding(bx, bz, w, h, d, (ix + iz) % GameCatalog.BUILDING_WALL_COLORS.size)
                        barrels.add(BarrelEntity(bx, bz + d * 0.5f + 1.8f))
                    }
                    else -> {
                        val h1 = 13f + ((ix * 3 + iz) % 16)
                        val h2 = 11f + ((ix + iz * 5) % 19)
                        addBuilding(bx - 6.2f, bz - 5.2f, 10f, h1, 10f, (ix + 1) % GameCatalog.BUILDING_WALL_COLORS.size)
                        addBuilding(bx + 6.2f, bz + 5.2f, 10f, h2, 10f, (iz + 2) % GameCatalog.BUILDING_WALL_COLORS.size)
                        props.add(PropEntity(false, bx + 7f, bz - 7f, floatArrayOf(0.18f, 0.49f, 0.2f)))
                        props.add(PropEntity(false, bx - 7f, bz + 7f, floatArrayOf(0.18f, 0.49f, 0.2f)))
                    }
                }
            }
        }

        // Starter barrel cluster right ahead of spawn!
        barrels.add(BarrelEntity(-5.5f, -19f))
        barrels.add(BarrelEntity(-4.3f, -19.8f))
        barrels.add(BarrelEntity(5.5f, -24f))
        barrels.add(BarrelEntity(6.8f, -23.2f))

        val trafficColors = listOf("#EF5350", "#42A5F5", "#FFEE58", "#AB47BC", "#26A69A", "#FFA726")
        for (i in 0 until 16) {
            val axisX = i % 2 == 0
            val road = ROAD_CENTERS[i % ROAD_CENTERS.size]
            val dir = if (i % 4 < 2) 1f else -1f
            val laneOffset = dir * 3.4f
            val posAlong = -110f + ((i * 19) % 220)
            val tx = if (!axisX) road + laneOffset else if (abs(posAlong) < 14f) 32f else posAlong
            val tz = if (axisX) road + laneOffset else if (abs(posAlong) < 14f) -32f else posAlong
            trafficCars.add(
                TrafficCarEntity(
                    axisX = axisX,
                    road = road,
                    dir = dir,
                    laneOffset = laneOffset,
                    speed = 12f + (i % 5) * 2.5f,
                    colorRgb = GameCatalog.parseColorRgb(trafficColors[i % trafficColors.size]),
                    x = tx,
                    z = tz
                )
            )
        }

        val spots = listOf(
            -44f to -44f, 44f to -44f, -44f to 44f, 44f to 44f,
            -88f to 0f, 88f to 0f, 0f to -88f, 0f to 88f
        )
        spots.forEachIndexed { idx, (px, pz) ->
            pickups.add(PickupEntity(px, pz, isRepair = idx % 2 == 0))
        }
    }

    private fun addBuilding(x: Float, z: Float, w: Float, h: Float, d: Float, styleIdx: Int) {
        val maxHp = (w * d * 0.13f) + h * 1.35f
        val coins = ((w + h + d) * 0.78f).toInt().coerceAtLeast(15)
        val score = ((w + h + d) * 6.5f).toInt().coerceAtLeast(100)
        buildings.add(BuildingEntity(x, z, w, h, d, styleIdx, maxHp, coins, score))
    }

    fun step(rawDt: Float) {
        val clampedDt = rawDt.coerceIn(0.001f, 0.05f)
        // Dramatic micro-hitstop freeze-frame on massive explosions
        if (hitStopTimer > 0f) {
            hitStopTimer = (hitStopTimer - clampedDt).coerceAtLeast(0f)
            cameraShake = (cameraShake - clampedDt * 0.4f).coerceAtLeast(0f)
            return
        }

        val dt = clampedDt
        timeSec += dt
        if (fireCooldown > 0f) fireCooldown = (fireCooldown - dt).coerceAtLeast(0f)
        if (skyDropCooldown > 0f) skyDropCooldown = (skyDropCooldown - dt).coerceAtLeast(0f)
        if (weaponRecoil > 0f) weaponRecoil = (weaponRecoil - dt * 3.6f).coerceAtLeast(0f)
        if (weaponEquipAnim > 0f) weaponEquipAnim = (weaponEquipAnim - dt * 4.5f).coerceAtLeast(0f)
        if (blastScreenFlash > 0f) blastScreenFlash = (blastScreenFlash - dt * 2.1f).coerceAtLeast(0f)
        if (nukeFlash > 0f) nukeFlash = (nukeFlash - dt * 0.95f).coerceAtLeast(0f)
        if (blastLightIntensity > 0f) blastLightIntensity = (blastLightIntensity - dt * 2.1f).coerceAtLeast(0f)
        if (fovPunch > 0f) fovPunch = (fovPunch - dt * 16f).coerceAtLeast(0f)

        updateLighting(dt)

        when (screenMode) {
            GameScreenMode.PLAYING -> {
                if (playerMode == PlayerMode.DRIVING) {
                    stepPlayerDrivingPhysics(dt)
                    soundEngine.updateEngine(
                        (hypot(playerVx, playerVz) / activeCarStats().topSpeed).coerceIn(0f, 1.3f),
                        !isSkyDropping,
                        isNitroActive
                    )
                } else {
                    stepOnFootPhysics(dt)
                    soundEngine.updateEngine(0f, false, false)
                }
                stepExplosives(dt)
                stepTrafficAndWorld(dt)
                updateCrosshairLock()
            }
            GameScreenMode.MENU -> {
                stepTrafficAndWorld(dt)
                soundEngine.updateEngine(0f, false, false)
            }
            else -> {
                soundEngine.updateEngine(0f, false, false)
            }
        }
    }

    private fun updateLighting(dt: Float) {
        val target = when (saveData.lighting) {
            LightingMode.DAY -> 0f
            LightingMode.NIGHT -> 1f
            LightingMode.AUTO -> {
                autoCycleTime += dt * 0.045f
                if ((sin(autoCycleTime) * 0.5f + 0.5f) > 0.5f) 1f else 0f
            }
        }
        val blend = (dt * 2.5f).coerceAtMost(1f)
        nightFactor += (target - nightFactor) * blend
    }

    private fun stepOnFootPhysics(dt: Float) {
        val moveSpeed = if (isSkyDropping) 32f else 12.6f
        val fwdX = -sin(lookYawRad)
        val fwdZ = -cos(lookYawRad)
        val rightX = cos(lookYawRad)
        val rightZ = -sin(lookYawRad)

        val strafe = input.steer.coerceIn(-1f, 1f)
        val fwdInput = (-input.moveY).coerceIn(-1f, 1f)

        var mx = fwdX * fwdInput + rightX * strafe
        var mz = fwdZ * fwdInput + rightZ * strafe
        val mag = hypot(mx, mz)
        if (mag > 1f) { mx /= mag; mz /= mag }

        footX += mx * moveSpeed * dt
        footZ += mz * moveSpeed * dt

        if (mag > 0.12f && footY <= 0.05f && !isSkyDropping) {
            headBobPhase += dt * 11.5f
            headBobAmp = (headBobAmp + dt * 5f).coerceAtMost(1f)
        } else {
            headBobAmp = (headBobAmp - dt * 6f).coerceAtLeast(0f)
        }

        // Gravity (stronger dramatic skydive fall speed capped smoothly for control)
        val grav = if (isSkyDropping) 26f else 22f
        footVy = (footVy - grav * dt).coerceAtLeast(if (isSkyDropping) -44f else -32f)
        footY += footVy * dt

        if (isSkyDropping && rnd.nextFloat() < 0.35f) {
            spawnDust(footX, footY + 0.4f, footZ, 1, 0.9f, 0.95f, 1f, 0.9f, dark = false)
        }

        if (footY <= 0f) {
            val wasDropping = isSkyDropping
            footY = 0f
            footVy = 0f
            if (wasDropping) {
                isSkyDropping = false
                triggerSkySlam(footX, footZ, power = 1.85f, radius = 28f)
            }
        }

        val limit = CITY_HALF - 3.0f
        footX = footX.coerceIn(-limit, limit)
        footZ = footZ.coerceIn(-limit, limit)

        // Only collide with buildings while near ground height
        if (footY < 40f) {
            val r = 0.65f
            for (b in buildings) {
                if (b.destroyed || b.isCollapsing || footY > b.h + 1f) continue
                val cx = footX.coerceIn(b.x - b.halfW, b.x + b.halfW)
                val cz = footZ.coerceIn(b.z - b.halfD, b.z + b.halfD)
                val dx = footX - cx
                val dz = footZ - cz
                val distSq = dx * dx + dz * dz
                if (distSq < r * r) {
                    val dist = sqrt(distSq).coerceAtLeast(0.001f)
                    val overlap = r - dist
                    footX += (dx / dist) * overlap
                    footZ += (dz / dist) * overlap
                }
            }
        }

        if (!isSkyDropping) {
            val carR = activeCarStats().radius + 0.55f
            val cdx = footX - playerX
            val cdz = footZ - playerZ
            val cDistSq = cdx * cdx + cdz * cdz
            if (cDistSq < carR * carR) {
                val d = sqrt(cDistSq).coerceAtLeast(0.001f)
                footX = playerX + (cdx / d) * carR
                footZ = playerZ + (cdz / d) * carR
            }
        }

        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) combo = 1
        }
    }

    private fun stepPlayerDrivingPhysics(dt: Float) {
        val stats = activeCarStats()

        // Vertical drop physics if player initiated a Sky-Drop in their car!
        if (isSkyDropping) {
            val fwdX = -sin(playerAngleRad)
            val fwdZ = -cos(playerAngleRad)
            val steer = input.steer.coerceIn(-1f, 1f)
            playerAngleRad -= steer * 2.2f * dt
            var thrust = 0f
            if (input.gas) thrust += 1f
            if (input.rev) thrust -= 0.6f
            playerX += (fwdX * thrust * 30f + cos(playerAngleRad) * steer * 14f) * dt
            playerZ += (fwdZ * thrust * 30f - sin(playerAngleRad) * steer * 14f) * dt
            playerX = playerX.coerceIn(-CITY_HALF + 4f, CITY_HALF - 4f)
            playerZ = playerZ.coerceIn(-CITY_HALF + 4f, CITY_HALF - 4f)

            playerVy = (playerVy - 28f * dt).coerceAtLeast(-46f)
            playerY += playerVy * dt
            carPitchKick = -0.14f
            if (playerY <= 0f) {
                playerY = 0f
                playerVy = 0f
                isSkyDropping = false
                triggerSkySlam(playerX, playerZ, power = 2.15f, radius = 32f)
            }
            return
        }

        val substeps = 2
        val subDt = dt / substeps

        var throttle = 0f
        if (input.gas) throttle += 1f
        if (input.rev) throttle -= 0.75f
        val steerInput = input.steer.coerceIn(-1f, 1f)
        isNitroActive = input.nitro && playerNitro > 2f && throttle >= 0f

        val targetPitch = if (isNitroActive) 0.055f else (throttle * 0.028f)
        carPitchKick += (targetPitch - carPitchKick) * (dt * 7.5f).coerceAtMost(1f)
        val targetRoll = steerInput * (hypot(playerVx, playerVz) / stats.topSpeed).coerceIn(0f, 1f) * 0.065f
        carRollKick += (targetRoll - carRollKick) * (dt * 8f).coerceAtMost(1f)

        for (s in 0 until substeps) {
            if (isNitroActive) {
                playerNitro = (playerNitro - 26f * subDt).coerceAtLeast(0f)
                if (throttle == 0f) throttle = 1f
            } else {
                playerNitro = (playerNitro + 8.5f * subDt).coerceAtMost(100f)
            }

            val fwdX = -sin(playerAngleRad)
            val fwdZ = -cos(playerAngleRad)
            val rightX = cos(playerAngleRad)
            val rightZ = -sin(playerAngleRad)

            val maxSpeed = stats.topSpeed * if (isNitroActive) 1.5f else 1.0f
            val curAccel = stats.accel * if (isNitroActive) 1.78f else 1.0f

            playerVx += fwdX * throttle * curAccel * subDt
            playerVz += fwdZ * throttle * curAccel * subDt

            var fwdVel = playerVx * fwdX + playerVz * fwdZ
            var latVel = playerVx * rightX + playerVz * rightZ

            if (fwdVel > maxSpeed) fwdVel += (maxSpeed - fwdVel) * (6f * subDt).coerceAtMost(1f)
            if (fwdVel < -maxSpeed * 0.45f) fwdVel = -maxSpeed * 0.45f

            latVel *= exp(-5.8f * subDt)
            if (abs(throttle) < 0.05f) fwdVel *= exp(-1.65f * subDt)

            val speedNorm = (abs(fwdVel) / 10f).coerceAtMost(1f)
            val dirSign = if (fwdVel >= -0.5f) 1f else -1f
            playerAngleRad -= steerInput * stats.handling * speedNorm * dirSign * subDt

            val nfX = -sin(playerAngleRad)
            val nfZ = -cos(playerAngleRad)
            val nrX = cos(playerAngleRad)
            val nrZ = -sin(playerAngleRad)

            playerVx = nfX * fwdVel + nrX * latVel
            playerVz = nfZ * fwdVel + nrZ * latVel
            playerX += playerVx * subDt
            playerZ += playerVz * subDt

            val limit = CITY_HALF - 3.2f
            if (playerX < -limit) { playerX = -limit; playerVx = abs(playerVx) * 0.5f }
            if (playerX > limit) { playerX = limit; playerVx = -abs(playerVx) * 0.5f }
            if (playerZ < -limit) { playerZ = -limit; playerVz = abs(playerVz) * 0.5f }
            if (playerZ > limit) { playerZ = limit; playerVz = -abs(playerVz) * 0.5f }

            val speed = hypot(playerVx, playerVz)

            for (b in buildings) {
                if (b.destroyed || b.isCollapsing) continue
                val closestX = playerX.coerceIn(b.x - b.halfW, b.x + b.halfW)
                val closestZ = playerZ.coerceIn(b.z - b.halfD, b.z + b.halfD)
                val dx = playerX - closestX
                val dz = playerZ - closestZ
                val distSq = dx * dx + dz * dz
                if (distSq < stats.radius * stats.radius) {
                    val dist = sqrt(distSq).coerceAtLeast(0.001f)
                    val nx = dx / dist
                    val nz = dz / dist

                    if (speed > 4f) {
                        val dmg = (10f + speed * 1.55f) * stats.smashPower * if (isNitroActive) 1.7f else 1f
                        b.hp -= dmg
                        b.hitFlash = 0.16f
                        val wallRgb = GameCatalog.parseColorRgb(GameCatalog.BUILDING_WALL_COLORS[b.styleIdx])
                        spawnDebris(closestX, 2f, closestZ, 5, wallRgb, 11f, 0.72f)
                        spawnDust(closestX, 1f, closestZ, 3, 0.92f, 0.94f, 0.95f, 1.3f, dark = false)

                        if (b.hp <= 0f) {
                            smashBuilding(b, wallRgb, fromExplosive = false)
                            playerVx *= 0.85f
                            playerVz *= 0.85f
                            continue
                        } else {
                            soundEngine.playSmash(0.45f)
                            cameraShake = (cameraShake + 0.25f).coerceAtMost(0.9f)
                            val selfDmg = (speed * 0.20f / stats.smashPower).coerceAtLeast(1.2f) *
                                if (isNitroActive) 0.4f else 1f
                            playerHp = (playerHp - selfDmg).coerceAtLeast(0f)
                        }
                    }

                    val overlap = stats.radius - dist
                    playerX += nx * overlap
                    playerZ += nz * overlap
                    val vn = playerVx * nx + playerVz * nz
                    if (vn < 0f) {
                        playerVx -= 1.45f * vn * nx
                        playerVz -= 1.45f * vn * nz
                    }
                }
            }
        }

        val targetSteer = -steerInput * 0.48f
        steerAngleRad += (targetSteer - steerAngleRad) * (12f * dt).coerceAtMost(1f)
        val speed = hypot(playerVx, playerVz)
        val fwdDot = playerVx * (-sin(playerAngleRad)) + playerVz * (-cos(playerAngleRad))
        wheelSpinRad += (if (fwdDot >= 0f) 1f else -1f) * speed * dt * 1.4f

        for (p in props) {
            if (p.destroyed) continue
            val dx = playerX - p.x
            val dz = playerZ - p.z
            val hitR = stats.radius + 0.9f
            if (dx * dx + dz * dz < hitR * hitR) {
                p.destroyed = true
                p.rebuildTimer = 35f
                spawnDebris(p.x, 2f, p.z, 7, p.colorRgb, 14f, 0.8f)
                soundEngine.playSmash(0.55f)
                awardDestruction(8, 45, p.x, 2.5f, p.z)
                addMissionProgress("prop", 1)
            }
        }

        for (br in barrels) {
            if (br.destroyed) continue
            val dx = playerX - br.x
            val dz = playerZ - br.z
            val hitR = stats.radius + 0.8f
            if (dx * dx + dz * dz < hitR * hitR) {
                br.destroyed = true
                br.rebuildTimer = 35f
                addMissionProgress("barrel", 1)
                triggerExplosion(br.x, 0.9f, br.z, power = 1.2f, radius = 21f, fromExplosive = true)
            }
        }

        for (pk in pickups) {
            if (!pk.active) {
                pk.timer -= dt
                if (pk.timer <= 0f) pk.active = true
                continue
            }
            val dx = playerX - pk.x
            val dz = playerZ - pk.z
            val pickR = stats.radius + 1.5f
            if (dx * dx + dz * dz < pickR * pickR) {
                pk.active = false
                pk.timer = 18f
                soundEngine.playCoin()
                if (pk.isRepair) {
                    playerHp = playerMaxHp
                    onWorldPopup(pk.x, 2.6f, pk.z, "+ARMOR MAX", 0xFF00E676L)
                } else {
                    saveData = saveData.copy(coins = saveData.coins + 35)
                    onStateDirty(saveData)
                    onWorldPopup(pk.x, 2.6f, pk.z, "+35", 0xFFFFD54FL)
                }
            }
        }

        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) combo = 1
        }

        if (playerHp <= 0f) {
            triggerExplosion(playerX, 1.2f, playerZ, power = 0.95f, radius = 15f, fromExplosive = false)
            playerHp = playerMaxHp
            playerVx *= 0.25f
            playerVz *= 0.25f
            onToast(GameStrings.get(saveData.lang, "car_repaired"))
        }
    }

    private fun triggerSkySlam(x: Float, z: Float, power: Float, radius: Float) {
        soundEngine.playSlam()
        hitStopTimer = 0.04f
        fovPunch = 16f
        onWorldPopup(x, 3.2f, z, GameStrings.get(saveData.lang, "slam"), 0xFF00E5FFL)
        spawnShockwave(x, 0.35f, z, radius * 1.4f, 0.72f, dome = false, r = 0.1f, g = 0.9f, b = 1f)
        triggerExplosion(x, 0.9f, z, power = power, radius = radius, fromExplosive = true)
    }

    private fun stepExplosives(dt: Float) {
        val blastMult = activeCarStats().blastMultiplier

        synchronized(this) {
            // 1. Remote C4
            val iter = placedC4List.iterator()
            while (iter.hasNext()) {
                val c4 = iter.next()
                c4.blinkPhase += dt * (if (c4.detonateTimer >= 0f) 18f else 5f)
                c4.attachedTraffic?.let { tc ->
                    c4.x = tc.x; c4.y = tc.y + 1.45f; c4.z = tc.z
                }
                if (c4.detonateTimer >= 0f) {
                    c4.detonateTimer -= dt
                    if (c4.detonateTimer <= 0f) {
                        iter.remove()
                        triggerExplosion(c4.x, c4.y + 0.4f, c4.z, power = 1.7f * blastMult, radius = 26f * (0.88f + blastMult * 0.18f), fromExplosive = true)
                    }
                }
            }

            // 2. Hand Grenades
            val gIter = grenades.iterator()
            while (gIter.hasNext()) {
                val g = gIter.next()
                g.vy -= 26f * dt
                g.x += g.vx * dt; g.y += g.vy * dt; g.z += g.vz * dt
                g.rotX += 420f * dt; g.rotZ += 260f * dt
                if (g.y < 0.25f) {
                    g.y = 0.25f
                    if (abs(g.vy) > 2.2f) soundEngine.playBounce()
                    g.vy = abs(g.vy) * 0.42f; g.vx *= 0.68f; g.vz *= 0.68f
                }
                for (b in buildings) {
                    if (b.destroyed || b.isCollapsing) continue
                    val cx = g.x.coerceIn(b.x - b.halfW, b.x + b.halfW)
                    val cz = g.z.coerceIn(b.z - b.halfD, b.z + b.halfD)
                    val dx = g.x - cx; val dz = g.z - cz
                    if (dx * dx + dz * dz < 0.35f * 0.35f) {
                        val d = sqrt(dx * dx + dz * dz).coerceAtLeast(0.001f)
                        val nx = dx / d; val nz = dz / d
                        g.x = cx + nx * 0.36f; g.z = cz + nz * 0.36f
                        val vn = g.vx * nx + g.vz * nz
                        if (vn < 0f) { g.vx -= 1.45f * vn * nx; g.vz -= 1.45f * vn * nz; soundEngine.playBounce() }
                    }
                }
                g.fuse -= dt
                if (g.fuse <= g.nextBeep && g.fuse > 0.05f) {
                    soundEngine.playBeep()
                    g.nextBeep -= (g.fuse * 0.35f).coerceAtLeast(0.18f)
                }
                if (g.fuse <= 0f) {
                    gIter.remove()
                    triggerExplosion(g.x, g.y + 0.3f, g.z, power = 1.35f * blastMult, radius = 21.5f * (0.88f + blastMult * 0.18f), fromExplosive = true)
                }
            }

            // 3. MEGA Cluster Bombs & sub-munitions
            val newClusters = ArrayList<ClusterBombEntity>()
            val cIter = clusterBombs.iterator()
            while (cIter.hasNext()) {
                val cb = cIter.next()
                cb.vy -= 26f * dt
                cb.x += cb.vx * dt; cb.y += cb.vy * dt; cb.z += cb.vz * dt
                if (cb.y < 0.45f) {
                    cb.y = 0.45f
                    if (abs(cb.vy) > 3f) soundEngine.playBounce()
                    cb.vy = abs(cb.vy) * 0.36f; cb.vx *= 0.65f; cb.vz *= 0.65f
                }
                cb.fuse -= dt
                if (cb.fuse <= 0f) {
                    cIter.remove()
                    val isMainMega = cb.radius > 25f
                    triggerExplosion(cb.x, cb.y + 0.5f, cb.z, power = cb.power, radius = cb.radius, fromExplosive = true)
                    if (isMainMega) {
                        // Spawn 5 radial secondary cluster bombs!
                        for (k in 0 until 5) {
                            val a = (k / 5f) * 2f * PI.toFloat() + rnd.nextFloat() * 0.35f
                            val spd = 13f + rnd.nextFloat() * 6f
                            newClusters.add(
                                ClusterBombEntity(
                                    x = cb.x, y = cb.y + 1.8f, z = cb.z,
                                    vx = cos(a) * spd, vy = 10f + rnd.nextFloat() * 4f, vz = sin(a) * spd,
                                    fuse = 0.42f + k * 0.08f, power = 1.4f * blastMult, radius = 21f
                                )
                            )
                        }
                    }
                }
            }
            clusterBombs.addAll(newClusters)

            // 4. RPG Rockets
            val rIter = rockets.iterator()
            while (rIter.hasNext()) {
                val r = rIter.next()
                r.x += r.dirX * r.speed * dt; r.y += r.dirY * r.speed * dt; r.z += r.dirZ * r.speed * dt
                r.life -= dt
                r.trailAccum += dt
                if (r.trailAccum >= 0.016f) {
                    r.trailAccum = 0f
                    spawnDust(r.x - r.dirX * 0.8f, r.y - r.dirY * 0.8f, r.z - r.dirZ * 0.8f, 1, 0.88f, 0.89f, 0.90f, 0.8f, dark = false)
                    spawnFireball(r.x - r.dirX * 0.5f, r.y - r.dirY * 0.5f, r.z - r.dirZ * 0.5f, 1, 0.35f, 0.65f, 0.16f)
                }
                var hit = r.life <= 0f || r.y <= 0.22f || abs(r.x) >= CITY_HALF - 2f || abs(r.z) >= CITY_HALF - 2f
                if (!hit) {
                    for (b in buildings) {
                        if (b.destroyed || b.isCollapsing) continue
                        if (r.y <= b.h + 2f &&
                            r.x >= b.x - b.halfW - 0.5f && r.x <= b.x + b.halfW + 0.5f &&
                            r.z >= b.z - b.halfD - 0.5f && r.z <= b.z + b.halfD + 0.5f
                        ) { hit = true; break }
                    }
                }
                if (!hit) {
                    for (br in barrels) {
                        if (br.destroyed) continue
                        val dx = r.x - br.x; val dz = r.z - br.z
                        if (r.y < 2.2f && dx * dx + dz * dz < 1.5f * 1.5f) { hit = true; break }
                    }
                }
                if (!hit) {
                    for (tc in trafficCars) {
                        if (tc.destroyed) continue
                        val dx = r.x - tc.x; val dz = r.z - tc.z
                        if (r.y < 2.2f && dx * dx + dz * dz < 2.6f * 2.6f) { hit = true; break }
                    }
                }
                if (hit) {
                    rIter.remove()
                    triggerExplosion(r.x, r.y.coerceAtLeast(0.5f), r.z, power = 1.6f * blastMult, radius = 24f * (0.88f + blastMult * 0.18f), fromExplosive = true)
                }
            }

            // 5. Falling Orbital Sky Bombs (NUKE!)
            val sIter = skyBombs.iterator()
            while (sIter.hasNext()) {
                val sb = sIter.next()
                sb.vy = (sb.vy - 46f * dt).coerceAtLeast(-92f)
                sb.y += sb.vy * dt
                sb.spinDeg += 260f * dt
                sb.trailAccum += dt
                if (sb.trailAccum >= 0.018f) {
                    sb.trailAccum = 0f
                    spawnFireball(sb.x, sb.y + 3.2f, sb.z, 1, 1.4f, 3.2f, 0.25f)
                    spawnDust(sb.x, sb.y + 4.8f, sb.z, 1, 0.22f, 0.22f, 0.25f, 2.2f, dark = true)
                }
                if (sb.y <= 1.2f) {
                    sIter.remove()
                    triggerNukeExplosion(sb.targetX, sb.targetZ, sb.power, sb.radius)
                }
            }
        }

        // Chain-reacting red barrels fuse countdown
        val toBlow = ArrayList<BarrelEntity>()
        for (br in barrels) {
            if (br.destroyed) {
                br.rebuildTimer -= dt
                val distSq = (br.x - activeViewX()) * (br.x - activeViewX()) + (br.z - activeViewZ()) * (br.z - activeViewZ())
                if (br.rebuildTimer <= 0f && distSq > 42f * 42f) {
                    br.destroyed = false; br.fuseTimer = -1f
                }
            } else if (br.fuseTimer >= 0f) {
                br.fuseTimer -= dt
                if (br.fuseTimer <= 0f) {
                    br.destroyed = true; br.fuseTimer = -1f; br.rebuildTimer = 35f
                    toBlow.add(br)
                }
            }
        }
        toBlow.forEach { br ->
            addMissionProgress("barrel", 1)
            triggerExplosion(br.x, 0.9f, br.z, power = 1.3f * blastMult, radius = 21.5f, fromExplosive = true)
        }
    }

    /** Colossal nuclear orbital strike detonation with towering mushroom cloud & hit-stop punch! */
    private fun triggerNukeExplosion(x: Float, z: Float, power: Float, radius: Float) {
        hitStopTimer = 0.055f
        nukeFlash = 1.0f
        blastScreenFlash = 1.0f
        fovPunch = 18f
        cameraShake = 3.2f
        soundEngine.playNukeExplosion()

        // Towering Mushroom Cloud
        val mc = mushroomPool[mushroomCursor]
        mushroomCursor = (mushroomCursor + 1) % MAX_MUSHROOMS
        mc.active = true
        mc.x = x; mc.z = z
        mc.maxLife = 5.4f; mc.life = 5.4f
        mc.scale = 1.35f

        // Dynamic blinding sun-like point light
        blastLightX = x; blastLightY = 18f; blastLightZ = z
        blastLightIntensity = 4.2f
        blastLightRadius = radius * 2.8f

        // Double expanding shockwave walls + giant blast dome
        spawnShockwave(x, 0.45f, z, radius * 1.65f, 1.15f, dome = false, r = 0.85f, g = 0.97f, b = 1.0f)
        spawnShockwave(x, 0.75f, z, radius * 1.25f, 0.85f, dome = false, r = 1.0f, g = 0.52f, b = 0.14f)
        spawnShockwave(x, 1.5f, z, radius * 0.92f, 0.72f, dome = true, r = 1.0f, g = 0.78f, b = 0.35f)
        spawnScorchMark(x, z, radius * 0.58f)

        // Massive fireballs, rising black ash smoke, embers, and concrete rubble
        spawnFireball(x, 4f, z, 28, 2.5f, 10.5f, 1.35f)
        spawnDust(x, 4f, z, 26, 0.12f, 0.10f, 0.12f, 5.2f, dark = true)
        spawnEmbers(x, 3f, z, 42, 48f)
        spawnDebris(x, 6f, z, 34, floatArrayOf(0.28f, 0.27f, 0.26f), 42f, 1.65f)

        // Flatten entire city blocks
        applyRadialBlastDamage(x, 2f, z, power, radius, fromExplosive = true)
    }

    /** Multi-layer realistic explosion with dynamic point light, fireball, shockwave, smoke, embers, scorch mark, and radial physics. */
    private fun triggerExplosion(
        x: Float, y: Float, z: Float,
        power: Float,
        radius: Float,
        fromExplosive: Boolean
    ) {
        blastLightX = x
        blastLightY = (y + 3.6f).coerceAtLeast(3.6f)
        blastLightZ = z
        blastLightIntensity = (2.1f * power).coerceAtMost(3.6f)
        blastLightRadius = radius * 2.4f

        spawnFireball(x, y, z, (14 * power).toInt().coerceIn(10, 24), 1.25f, 4.9f * power.coerceAtMost(2.1f), 0.72f)

        spawnShockwave(x, 0.28f, z, radius * 1.28f, maxLife = 0.62f, dome = false, r = 1.0f, g = 0.76f, b = 0.38f)
        spawnShockwave(x, y, z, radius * 0.80f, maxLife = 0.44f, dome = true, r = 1.0f, g = 0.88f, b = 0.62f)
        spawnScorchMark(x, z, (radius * 0.38f).coerceIn(4.2f, 12.5f))

        spawnDust(x, y + 1.0f, z, (16 * power).toInt().coerceIn(10, 24), 0.13f, 0.13f, 0.15f, 3.4f * power.coerceAtMost(1.8f), dark = true)
        spawnDust(x, 0.8f, z, 10, 0.76f, 0.72f, 0.65f, 2.8f, dark = false)

        spawnEmbers(x, y + 0.5f, z, (22 * power).toInt().coerceIn(14, 34), 32f * power.coerceAtMost(1.7f))
        spawnDebris(x, y + 1.0f, z, (14 * power).toInt().coerceIn(10, 24), floatArrayOf(0.32f, 0.31f, 0.30f), 26f, 1.05f)

        val distToPlayer = hypot(x - activeViewX(), z - activeViewZ())
        val distFactor = (1f - distToPlayer / 95f).coerceIn(0.18f, 1f)
        cameraShake = (cameraShake + 1.55f * power * distFactor).coerceAtMost(2.9f)
        if (power >= 1.8f && distToPlayer < 45f) fovPunch = (fovPunch + 7f).coerceAtMost(14f)
        if (distToPlayer < 42f) {
            blastScreenFlash = (blastScreenFlash + 0.72f * distFactor * power).coerceAtMost(0.92f)
        }
        soundEngine.playExplosion(power * distFactor + 0.4f)

        applyRadialBlastDamage(x, y, z, power, radius, fromExplosive)
    }

    private fun applyRadialBlastDamage(x: Float, y: Float, z: Float, power: Float, radius: Float, fromExplosive: Boolean) {
        for (b in buildings) {
            if (b.destroyed || b.isCollapsing) continue
            val cx = x.coerceIn(b.x - b.halfW, b.x + b.halfW)
            val cz = z.coerceIn(b.z - b.halfD, b.z + b.halfD)
            val d = hypot(x - cx, z - cz)
            if (d < radius) {
                val falloff = 1f - (d / radius)
                val dmg = (120f + 160f * falloff) * power
                b.hp -= dmg
                b.hitFlash = 0.28f
                if (b.hp <= 0f) {
                    val wallRgb = GameCatalog.parseColorRgb(GameCatalog.BUILDING_WALL_COLORS[b.styleIdx])
                    smashBuilding(b, wallRgb, fromExplosive = fromExplosive, blastFromX = x, blastFromZ = z)
                }
            }
        }

        for (p in props) {
            if (p.destroyed) continue
            if (hypot(p.x - x, p.z - z) < radius * 0.95f) {
                p.destroyed = true; p.rebuildTimer = 35f
                spawnDebris(p.x, 2f, p.z, 6, p.colorRgb, 18f, 0.78f)
                awardDestruction(8, 45, p.x, 2.5f, p.z)
                addMissionProgress("prop", 1)
            }
        }

        for (tc in trafficCars) {
            val dx = tc.x - x; val dz = tc.z - z
            val d = hypot(dx, dz)
            if (d < radius * 1.05f) {
                val falloff = 1f - (d / radius)
                val len = d.coerceAtLeast(1f)
                if (!tc.destroyed) {
                    tc.destroyed = true; tc.respawnTimer = 14f
                    awardDestruction(25, 140, tc.x, 2.5f, tc.z)
                    addMissionProgress("traffic", 1)
                }
                tc.vx += (dx / len) * (32f * falloff + 14f) * power
                tc.vy += (20f * falloff + 10f) * power
                tc.vz += (dz / len) * (32f * falloff + 14f) * power
                tc.rotVel = if (rnd.nextBoolean()) 11f else -11f
            }
        }

        for (br in barrels) {
            if (br.destroyed || br.fuseTimer >= 0f) continue
            val d = hypot(br.x - x, br.z - z)
            if (d < radius * 1.0f) {
                br.fuseTimer = 0.08f + (d / radius) * 0.2f
            }
        }
    }

    private fun smashBuilding(
        b: BuildingEntity,
        wallRgb: FloatArray,
        fromExplosive: Boolean,
        blastFromX: Float = activeViewX(),
        blastFromZ: Float = activeViewZ()
    ) {
        if (b.isCollapsing || b.destroyed) return
        b.isCollapsing = true
        b.collapseProgress = 0f
        // Tilt away from the explosion or car impact!
        val dx = b.x - blastFromX
        val dz = b.z - blastFromZ
        val len = hypot(dx, dz).coerceAtLeast(0.1f)
        b.collapseTiltX = -dz / len
        b.collapseTiltZ = dx / len
        b.collapseMaxDeg = 24f + rnd.nextFloat() * 14f

        spawnDebris(b.x, (b.h * 0.45f).coerceAtMost(14f), b.z, 28, wallRgb, 28f, 1.6f)
        spawnDust(b.x, 3.5f, b.z, 18, 0.68f, 0.69f, 0.72f, 3.8f, dark = true)
        spawnFireball(b.x, 5.5f, b.z, 8, 1.4f, 4.8f, 0.68f)

        cameraShake = (cameraShake + 1.1f).coerceAtMost(2.9f)
        soundEngine.playExplosion(1.15f)
        awardDestruction(b.coins, b.score, b.x, 6f, b.z)
        addMissionProgress("bld", 1)
        if (fromExplosive) addMissionProgress("exp_bld", 1)
        if (isNitroActive && playerMode == PlayerMode.DRIVING) addMissionProgress("nitro_bld", 1)
    }

    private data class RayHit(val x: Float, val y: Float, val z: Float, val nx: Float, val ny: Float, val nz: Float, val traffic: TrafficCarEntity? = null)

    private fun raycastWorld(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, maxDist: Float): RayHit? {
        val steps = 40
        val stepLen = maxDist / steps
        for (i in 1..steps) {
            val t = i * stepLen
            val px = ox + dx * t; val py = oy + dy * t; val pz = oz + dz * t
            if (py <= 0.14f) return RayHit(px, 0.14f, pz, 0f, 1f, 0f)
            for (b in buildings) {
                if (b.destroyed || b.isCollapsing) continue
                if (py <= b.h + 1f &&
                    px >= b.x - b.halfW && px <= b.x + b.halfW &&
                    pz >= b.z - b.halfD && pz <= b.z + b.halfD
                ) {
                    return RayHit(px - dx * stepLen * 0.5f, py, pz - dz * stepLen * 0.5f, -dx, 0f, -dz)
                }
            }
            for (tc in trafficCars) {
                if (tc.destroyed) continue
                if (py < 2.1f && hypot(px - tc.x, pz - tc.z) < 2.3f) {
                    return RayHit(tc.x, tc.y + 1.45f, tc.z, 0f, 1f, 0f, tc)
                }
            }
        }
        return null
    }

    private fun updateCrosshairLock() {
        if (playerMode != PlayerMode.ON_FOOT) { crosshairLocked = false; return }
        val (ox, oy, oz) = getAimOrigin()
        val (dx, dy, dz) = getAimDirection()
        var locked = false
        for (i in 1..24) {
            val t = i * 3.2f
            val px = ox + dx * t; val py = oy + dy * t; val pz = oz + dz * t
            if (py < 0f) break
            if (buildings.any { !it.destroyed && !it.isCollapsing && py <= it.h && px in (it.x - it.halfW)..(it.x + it.halfW) && pz in (it.z - it.halfD)..(it.z + it.halfD) }) {
                locked = true; break
            }
            if (barrels.any { !it.destroyed && py < 2.2f && hypot(px - it.x, pz - it.z) < 1.8f }) { locked = true; break }
            if (trafficCars.any { !it.destroyed && py < 2.2f && hypot(px - it.x, pz - it.z) < 2.6f }) { locked = true; break }
        }
        crosshairLocked = locked
    }

    private fun stepTrafficAndWorld(dt: Float) {
        val stats = activeCarStats()
        for (tc in trafficCars) {
            if (tc.destroyed) {
                tc.x += tc.vx * dt; tc.y += tc.vy * dt; tc.z += tc.vz * dt
                tc.vy -= 28f * dt
                tc.pitch += tc.rotVel * 55f * dt; tc.roll += tc.rotVel * 38f * dt
                if (tc.y < 0.4f) {
                    tc.y = 0.4f; tc.vy = abs(tc.vy) * 0.35f; tc.vx *= 0.75f; tc.vz *= 0.75f
                }
                tc.respawnTimer -= dt
                if (tc.respawnTimer <= 0f) {
                    tc.destroyed = false; tc.y = 0f; tc.pitch = 0f; tc.roll = 0f
                    tc.yaw = if (tc.axisX) (if (tc.dir > 0f) 90f else -90f) else (if (tc.dir > 0f) 0f else 180f)
                    val p = -125f * tc.dir
                    tc.x = if (!tc.axisX) tc.road + tc.laneOffset else p
                    tc.z = if (tc.axisX) tc.road + tc.laneOffset else p
                }
                continue
            }
            if (tc.axisX) {
                tc.x += tc.dir * tc.speed * dt
                if (tc.x > 136f) tc.x = -136f
                if (tc.x < -136f) tc.x = 136f
            } else {
                tc.z += tc.dir * tc.speed * dt
                if (tc.z > 136f) tc.z = -136f
                if (tc.z < -136f) tc.z = 136f
            }

            if (screenMode == GameScreenMode.PLAYING && playerMode == PlayerMode.DRIVING && !isSkyDropping) {
                val dx = tc.x - playerX; val dz = tc.z - playerZ
                val hitR = stats.radius + 1.85f
                if (dx * dx + dz * dz < hitR * hitR) {
                    tc.destroyed = true; tc.respawnTimer = 14f
                    val len = hypot(dx, dz).coerceAtLeast(1f)
                    val pSpeed = hypot(playerVx, playerVz)
                    tc.vx = (dx / len) * (18f + pSpeed * 0.95f)
                    tc.vy = 13f + rnd.nextFloat() * 7f
                    tc.vz = (dz / len) * (18f + pSpeed * 0.95f)
                    tc.rotVel = if (rnd.nextBoolean()) 9f else -9f
                    spawnDebris(tc.x, 1.5f, tc.z, 9, tc.colorRgb, 17f, 0.85f)
                    spawnFireball(tc.x, 1.2f, tc.z, 4, 0.7f, 2.5f, 0.42f)
                    spawnDust(tc.x, 1f, tc.z, 6, 1f, 0.72f, 0.3f, 2.0f, dark = false)
                    cameraShake = (cameraShake + 0.55f).coerceAtMost(1.4f)
                    soundEngine.playSmash(0.95f)
                    awardDestruction(20, 120, tc.x, 2f, tc.z)
                    addMissionProgress("traffic", 1)
                }
            }
        }

        // Building animated collapse & distant auto-rebuild
        val vx = activeViewX(); val vz = activeViewZ()
        for (b in buildings) {
            if (b.isCollapsing) {
                b.collapseProgress += dt * 0.72f
                b.wobbleOffset = sin(timeSec * 52f) * 0.36f * (1f - b.collapseProgress)
                if (rnd.nextFloat() < 0.32f) {
                    spawnDust(b.x + (rnd.nextFloat() - 0.5f) * b.w * 0.6f, 2.2f, b.z + (rnd.nextFloat() - 0.5f) * b.d * 0.6f, 1, 0.55f, 0.55f, 0.58f, 3.0f, dark = true)
                }
                if (b.collapseProgress >= 1f) {
                    b.isCollapsing = false
                    b.destroyed = true
                    b.rebuildTimer = 46f
                }
            } else if (b.destroyed) {
                b.rebuildTimer -= dt
                val distSq = (b.x - vx) * (b.x - vx) + (b.z - vz) * (b.z - vz)
                if (b.rebuildTimer <= 0f && distSq > 48f * 48f) {
                    b.destroyed = false; b.hp = b.maxHp; b.collapseProgress = 0f
                }
            } else if (b.hitFlash > 0f) {
                b.hitFlash -= dt
                b.wobbleOffset = if (b.hitFlash > 0f) sin(timeSec * 82f) * 0.3f else 0f
            }
        }

        for (p in props) {
            if (p.destroyed) {
                p.rebuildTimer -= dt
                val distSq = (p.x - vx) * (p.x - vx) + (p.z - vz) * (p.z - vz)
                if (p.rebuildTimer <= 0f && distSq > 35f * 35f) p.destroyed = false
            }
        }

        for (d in debrisPool) {
            if (!d.active) continue
            d.life -= dt; if (d.life <= 0f) { d.active = false; continue }
            d.vy -= 30f * dt; d.x += d.vx * dt; d.y += d.vy * dt; d.z += d.vz * dt
            d.rotX += d.rx * dt; d.rotY += d.ry * dt
            val floorY = d.size * 0.5f
            if (d.y < floorY) { d.y = floorY; d.vy = abs(d.vy) * 0.35f; d.vx *= 0.72f; d.vz *= 0.72f }
        }
        for (p in dustPool) {
            if (!p.active) continue
            p.life -= dt; if (p.life <= 0f) { p.active = false; continue }
            p.x += p.vx * dt; p.y += p.vy * dt; p.z += p.vz * dt
            if (p.isDarkSmoke) p.vy += 1.8f * dt
        }
        for (f in fireballPool) {
            if (!f.active) continue
            f.life -= dt; if (f.life <= 0f) { f.active = false; continue }
            f.x += f.vx * dt; f.y += f.vy * dt; f.z += f.vz * dt
            f.vx *= 0.96f; f.vz *= 0.96f; f.vy += 2.6f * dt
        }
        for (sw in shockwavePool) {
            if (!sw.active) continue
            sw.life -= dt; if (sw.life <= 0f) sw.active = false
        }
        for (e in emberPool) {
            if (!e.active) continue
            e.life -= dt; if (e.life <= 0f) { e.active = false; continue }
            e.vy -= 26f * dt; e.x += e.vx * dt; e.y += e.vy * dt; e.z += e.vz * dt
            if (e.y < 0.1f) { e.y = 0.1f; e.vy = abs(e.vy) * 0.45f; e.vx *= 0.72f; e.vz *= 0.72f }
        }
        for (mc in mushroomPool) {
            if (!mc.active) continue
            mc.life -= dt; if (mc.life <= 0f) mc.active = false
        }
    }

    private fun spawnFireball(x: Float, y: Float, z: Float, count: Int, startS: Float, endS: Float, maxLife: Float) {
        val cap = if (quality == GraphicsQuality.LOW) (count * 0.5f).toInt().coerceAtLeast(1) else count
        repeat(cap) {
            val f = fireballPool[fireballCursor]
            fireballCursor = (fireballCursor + 1) % MAX_FIREBALLS
            f.active = true
            f.maxLife = maxLife * (0.72f + rnd.nextFloat() * 0.55f)
            f.life = f.maxLife
            f.startScale = startS * (0.7f + rnd.nextFloat() * 0.6f)
            f.endScale = endS * (0.75f + rnd.nextFloat() * 0.65f)
            f.x = x + (rnd.nextFloat() - 0.5f) * 3.0f
            f.y = (y + rnd.nextFloat() * 2.4f).coerceAtLeast(0.6f)
            f.z = z + (rnd.nextFloat() - 0.5f) * 3.0f
            f.vx = (rnd.nextFloat() - 0.5f) * 14f
            f.vy = 3.2f + rnd.nextFloat() * 11f
            f.vz = (rnd.nextFloat() - 0.5f) * 14f
        }
    }

    private fun spawnShockwave(x: Float, y: Float, z: Float, maxRadius: Float, maxLife: Float, dome: Boolean, r: Float = 1f, g: Float = 0.82f, b: Float = 0.52f) {
        val sw = shockwavePool[shockwaveCursor]
        shockwaveCursor = (shockwaveCursor + 1) % MAX_SHOCKWAVES
        sw.active = true; sw.x = x; sw.y = y; sw.z = z
        sw.maxRadius = maxRadius; sw.maxLife = maxLife; sw.life = maxLife
        sw.isVerticalDome = dome; sw.r = r; sw.g = g; sw.b = b
    }

    private fun spawnEmbers(x: Float, y: Float, z: Float, count: Int, spread: Float) {
        val cap = if (quality == GraphicsQuality.LOW) (count * 0.45f).toInt().coerceAtLeast(1) else count
        repeat(cap) {
            val e = emberPool[emberCursor]
            emberCursor = (emberCursor + 1) % MAX_EMBERS
            e.active = true
            e.maxLife = 0.6f + rnd.nextFloat() * 0.7f
            e.life = e.maxLife
            e.x = x + (rnd.nextFloat() - 0.5f) * 1.6f; e.y = y; e.z = z + (rnd.nextFloat() - 0.5f) * 1.6f
            val angle = rnd.nextFloat() * 2f * PI.toFloat()
            val spd = spread * (0.35f + rnd.nextFloat() * 0.75f)
            e.vx = cos(angle) * spd; e.vz = sin(angle) * spd; e.vy = 9f + rnd.nextFloat() * 22f
        }
    }

    private fun spawnScorchMark(x: Float, z: Float, radius: Float) {
        val s = scorchPool[scorchCursor]
        scorchCursor = (scorchCursor + 1) % MAX_SCORCH
        s.active = true; s.x = x; s.z = z; s.radius = radius; s.alpha = 0.90f
    }

    private fun spawnDebris(x: Float, y: Float, z: Float, count: Int, rgb: FloatArray, spread: Float, scaleBase: Float) {
        val cap = if (quality == GraphicsQuality.LOW) (count * 0.45f).toInt().coerceAtLeast(1) else count
        repeat(cap) {
            val d = debrisPool[debrisCursor]
            debrisCursor = (debrisCursor + 1) % MAX_DEBRIS
            d.active = true
            d.life = 1.8f + rnd.nextFloat() * 1.3f
            d.size = scaleBase * (0.55f + rnd.nextFloat() * 0.95f)
            d.x = x + (rnd.nextFloat() - 0.5f) * 4.5f
            d.y = (y + rnd.nextFloat() * 4.8f).coerceAtLeast(1f)
            d.z = z + (rnd.nextFloat() - 0.5f) * 4.5f
            d.vx = (rnd.nextFloat() - 0.5f) * spread * 2.1f
            d.vy = 9f + rnd.nextFloat() * spread * 1.0f
            d.vz = (rnd.nextFloat() - 0.5f) * spread * 2.1f
            d.rx = (rnd.nextFloat() - 0.5f) * 340f
            d.ry = (rnd.nextFloat() - 0.5f) * 340f
            d.r = rgb[0]; d.g = rgb[1]; d.b = rgb[2]
        }
    }

    private fun spawnDust(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float, scaleBase: Float, dark: Boolean) {
        val cap = if (quality == GraphicsQuality.LOW) (count * 0.5f).toInt().coerceAtLeast(1) else count
        repeat(cap) {
            val p = dustPool[dustCursor]
            dustCursor = (dustCursor + 1) % MAX_DUST
            p.active = true
            p.maxLife = if (dark) 1.35f + rnd.nextFloat() * 1.05f else 0.65f + rnd.nextFloat() * 0.5f
            p.life = p.maxLife
            p.baseScale = scaleBase * (0.7f + rnd.nextFloat() * 0.9f)
            p.x = x + (rnd.nextFloat() - 0.5f) * 4f
            p.y = y + rnd.nextFloat() * 2.4f
            p.z = z + (rnd.nextFloat() - 0.5f) * 4f
            p.vx = (rnd.nextFloat() - 0.5f) * 8f
            p.vy = if (dark) 5.0f + rnd.nextFloat() * 6.5f else 2.6f + rnd.nextFloat() * 4.5f
            p.vz = (rnd.nextFloat() - 0.5f) * 8f
            p.r = r; p.g = g; p.b = b; p.isDarkSmoke = dark
        }
    }

    private fun awardDestruction(coins: Int, scorePts: Int, wx: Float, wy: Float, wz: Float) {
        comboTimer = 3.8f
        val mult = combo.coerceAtMost(5)
        val totalScore = scorePts * mult
        val totalCoins = coins + if (mult > 1) (coins * 0.25f * (mult - 1)).toInt() else 0
        playerScore += totalScore
        val best = maxOf(saveData.bestScore, playerScore)
        saveData = saveData.copy(coins = saveData.coins + totalCoins, bestScore = best)
        combo = (combo + 1).coerceAtMost(5)
        playerNitro = (playerNitro + 14f).coerceAtMost(100f)
        addMissionProgress("score", totalScore)
        onWorldPopup(wx, wy + 2f, wz, "+$totalCoins  +$totalScore", 0xFFFFD54FL)
        soundEngine.playCoin()
        onStateDirty(saveData)
    }

    private fun addMissionProgress(type: String, amount: Int) {
        var changed = false; var completedOne = false
        val updated = saveData.missions.map { m ->
            if (m.type == type && m.progress < m.target) {
                changed = true
                val next = (m.progress + amount).coerceAtMost(m.target)
                if (next >= m.target && m.progress < m.target) completedOne = true
                m.copy(progress = next)
            } else m
        }
        if (changed) {
            saveData = saveData.copy(missions = updated)
            onStateDirty(saveData)
            if (completedOne) {
                onToast(GameStrings.get(saveData.lang, "mission_done"))
                soundEngine.playCoin()
            }
        }
    }

    private fun activeViewX(): Float = if (playerMode == PlayerMode.ON_FOOT) footX else playerX
    private fun activeViewZ(): Float = if (playerMode == PlayerMode.ON_FOOT) footZ else playerZ

    fun snapshotHud(): HudSnapshot {
        val speedKmh = if (playerMode == PlayerMode.DRIVING) (hypot(playerVx, playerVz) * 3.4f).toInt() else 0
        val distCar = hypot(footX - playerX, footZ - playerZ)
        val alt = if (playerMode == PlayerMode.ON_FOOT) footY.toInt() else playerY.toInt()
        return HudSnapshot(
            coins = saveData.coins,
            score = playerScore,
            speedKmh = speedKmh,
            hpFraction = (playerHp / playerMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f),
            nitroFraction = (playerNitro / 100f).coerceIn(0f, 1f),
            combo = combo,
            comboVisible = combo > 1 && comboTimer > 0f,
            isNitroActive = isNitroActive && playerMode == PlayerMode.DRIVING,
            camMode = camMode,
            playerMode = playerMode,
            selectedExplosive = selectedExplosive,
            plantedC4Count = synchronized(this) { placedC4List.size },
            canEnterCar = playerMode == PlayerMode.ON_FOOT && !isSkyDropping && distCar <= 6.5f,
            distToCarMeters = distCar.toInt(),
            crosshairLocked = crosshairLocked,
            blastScreenFlash = blastScreenFlash,
            nukeFlash = nukeFlash,
            isSkyDropping = isSkyDropping,
            altitudeMeters = alt,
            activeSkyBombs = synchronized(this) { skyBombs.size },
            activeMission = saveData.missions.firstOrNull()
        )
    }
}
