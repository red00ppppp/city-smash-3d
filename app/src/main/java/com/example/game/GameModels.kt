package com.example.game

import android.graphics.Color

enum class VehicleStyle { SPORTS, TRUCK, CYBER, MONSTER, HYPER }

enum class PlayerMode { DRIVING, ON_FOOT }

enum class CameraMode(val index: Int) {
    FIRST_PERSON(0), CHASE(1), FAR_CHASE(2), TOP_ACTION(3);
    companion object {
        fun fromIndex(idx: Int) = entries.firstOrNull { it.index == idx } ?: FIRST_PERSON
    }
}

enum class ExplosiveType(val key: String) {
    C4("c4"), GRENADE("grenade"), RPG("rpg"), MEGA("mega"), NUKE("nuke")
}

enum class LightingMode(val key: String) {
    DAY("day"), NIGHT("night"), AUTO("auto");
    companion object {
        fun fromKey(key: String) = entries.firstOrNull { it.key == key } ?: DAY
    }
}

enum class GraphicsQuality(val key: String) {
    LOW("low"), MED("med"), HIGH("high");
    companion object {
        fun fromKey(key: String) = entries.firstOrNull { it.key == key } ?: MED
    }
}

enum class AppLanguage(val key: String) {
    EN("en"), AR("ar");
    companion object {
        fun fromKey(key: String) = entries.firstOrNull { it.key == key } ?: EN
    }
}

enum class GameScreenMode { MENU, PLAYING, PAUSED, GARAGE, MISSIONS, SETTINGS }

data class VehicleSpec(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val descEn: String,
    val descAr: String,
    val price: Int,
    val style: VehicleStyle,
    val baseSpeed: Float,
    val baseAccel: Float,
    val baseHandling: Float,
    val baseHp: Float,
    val smashPower: Float,
    val radius: Float,
    val defaultColor: String
)

data class VehicleUpgrades(
    val speed: Int = 1,
    val accel: Int = 1,
    val handling: Int = 1,
    val durability: Int = 1,
    val blastPower: Int = 1
)

data class ActiveCarStats(
    val spec: VehicleSpec,
    val topSpeed: Float,
    val accel: Float,
    val handling: Float,
    val maxHp: Float,
    val smashPower: Float,
    val radius: Float,
    val blastMultiplier: Float
)

data class MissionItem(
    val id: Int,
    val type: String, // "bld", "prop", "traffic", "score", "nitro_bld", "exp_bld", "barrel"
    val target: Int,
    val progress: Int,
    val reward: Int
)

data class SaveData(
    val coins: Int = 150,
    val bestScore: Int = 0,
    val selectedCar: String = "volt",
    val unlockedCars: List<String> = listOf("volt"),
    val upgrades: Map<String, VehicleUpgrades> = GameCatalog.defaultUpgrades(),
    val colors: Map<String, String> = GameCatalog.defaultColors(),
    val lang: AppLanguage = AppLanguage.EN,
    val lighting: LightingMode = LightingMode.DAY,
    val quality: GraphicsQuality = GraphicsQuality.MED,
    val soundEnabled: Boolean = true,
    val bonusReadyAtMs: Long = 0L,
    val missions: List<MissionItem> = GameCatalog.defaultMissions(),
    val nextMissionId: Int = 4,
    val preferredCamera: Int = CameraMode.FIRST_PERSON.index
)

data class FloatingPopup(
    val id: Long,
    val screenXFraction: Float,
    val screenYFraction: Float,
    val text: String,
    val colorHex: Long,
    val createdAtMs: Long
)

data class HudSnapshot(
    val coins: Int = 150,
    val score: Int = 0,
    val speedKmh: Int = 0,
    val hpFraction: Float = 1f,
    val nitroFraction: Float = 1f,
    val combo: Int = 1,
    val comboVisible: Boolean = false,
    val isNitroActive: Boolean = false,
    val camMode: CameraMode = CameraMode.FIRST_PERSON,
    val playerMode: PlayerMode = PlayerMode.DRIVING,
    val selectedExplosive: ExplosiveType = ExplosiveType.RPG,
    val plantedC4Count: Int = 0,
    val canEnterCar: Boolean = false,
    val distToCarMeters: Int = 0,
    val crosshairLocked: Boolean = false,
    val blastScreenFlash: Float = 0f,
    val nukeFlash: Float = 0f,
    val isSkyDropping: Boolean = false,
    val altitudeMeters: Int = 0,
    val activeSkyBombs: Int = 0,
    val activeMission: MissionItem? = null
)

data class TouchInputState(
    @Volatile var steer: Float = 0f,
    @Volatile var moveY: Float = 0f,
    @Volatile var gas: Boolean = false,
    @Volatile var rev: Boolean = false,
    @Volatile var nitro: Boolean = false
)

object GameCatalog {
    val VEHICLES = listOf(
        VehicleSpec(
            id = "volt",
            nameEn = "Volt GT", nameAr = "فولت GT",
            descEn = "Agile street coupe built for fast drifts",
            descAr = "سيارة رياضية رشيقة للانجراف السريع",
            price = 0,
            style = VehicleStyle.SPORTS,
            baseSpeed = 42f, baseAccel = 34f, baseHandling = 3.1f,
            baseHp = 115f, smashPower = 1.05f, radius = 1.65f,
            defaultColor = "#FF3D00"
        ),
        VehicleSpec(
            id = "titan",
            nameEn = "Titan 4x4", nameAr = "تايتان 4x4",
            descEn = "Heavy pickup with steel ramming bumper",
            descAr = "شاحنة قوية بمصد فولاذي لتحطيم المباني",
            price = 450,
            style = VehicleStyle.TRUCK,
            baseSpeed = 39f, baseAccel = 31f, baseHandling = 2.75f,
            baseHp = 180f, smashPower = 1.45f, radius = 1.9f,
            defaultColor = "#2979FF"
        ),
        VehicleSpec(
            id = "cyber",
            nameEn = "Cyber Blade", nameAr = "سايبر بليد",
            descEn = "Futuristic hyper-wedge with turbo nitro",
            descAr = "سيارة مستقبلية فائقة السرعة والنيترو",
            price = 1100,
            style = VehicleStyle.CYBER,
            baseSpeed = 50f, baseAccel = 42f, baseHandling = 3.4f,
            baseHp = 140f, smashPower = 1.38f, radius = 1.75f,
            defaultColor = "#00E5FF"
        ),
        VehicleSpec(
            id = "rhino",
            nameEn = "Rhino Monster", nameAr = "وحش الراينو",
            descEn = "Crushing monster truck with huge smash force",
            descAr = "شاحنة عملاقة بقوة سحق هائلة للمباني",
            price = 2000,
            style = VehicleStyle.MONSTER,
            baseSpeed = 41f, baseAccel = 35f, baseHandling = 2.8f,
            baseHp = 265f, smashPower = 2.25f, radius = 2.15f,
            defaultColor = "#76FF03"
        ),
        VehicleSpec(
            id = "apex",
            nameEn = "Apex Phantom", nameAr = "أبيكس فانتوم",
            descEn = "Ultimate armored demolition supercar",
            descAr = "سيارة خارقة مدرعة بأعلى قوة وسرعة",
            price = 3500,
            style = VehicleStyle.HYPER,
            baseSpeed = 55f, baseAccel = 48f, baseHandling = 3.6f,
            baseHp = 240f, smashPower = 2.05f, radius = 1.8f,
            defaultColor = "#FFD54F"
        )
    )

    val CAR_COLORS = listOf(
        "#FF3D00", "#2979FF", "#00E5FF", "#00E676",
        "#FFD54F", "#D500F9", "#FFFFFF", "#212121"
    )

    val BUILDING_WALL_COLORS = listOf(
        "#455A64", "#37474F", "#5D4037", "#263238", "#546E7A"
    )

    val BUILDING_WIN_DAY = listOf(
        "#81D4FA", "#B3E5FC", "#FFE0B2", "#80DEEA", "#E1F5FE"
    )

    val BUILDING_WIN_NIGHT = listOf(
        "#FFD54F", "#40C4FF", "#FFAB40", "#69F0AE", "#FFF176"
    )

    fun specById(id: String): VehicleSpec = VEHICLES.firstOrNull { it.id == id } ?: VEHICLES.first()

    fun defaultUpgrades(): Map<String, VehicleUpgrades> =
        VEHICLES.associate { it.id to VehicleUpgrades() }

    fun defaultColors(): Map<String, String> =
        VEHICLES.associate { it.id to it.defaultColor }

    fun defaultMissions(): List<MissionItem> = listOf(
        MissionItem(id = 1, type = "exp_bld", target = 3, progress = 0, reward = 150),
        MissionItem(id = 2, type = "barrel", target = 6, progress = 0, reward = 120),
        MissionItem(id = 3, type = "traffic", target = 4, progress = 0, reward = 140)
    )

    fun parseColorRgb(hex: String): FloatArray {
        val c = try { Color.parseColor(hex) } catch (_: Exception) { Color.WHITE }
        return floatArrayOf(Color.red(c) / 255f, Color.green(c) / 255f, Color.blue(c) / 255f)
    }

    fun generateNextMission(id: Int): MissionItem {
        data class Template(val type: String, val base: Int, val reward: Int)
        val templates = listOf(
            Template("exp_bld", 4, 165),
            Template("barrel", 6, 130),
            Template("bld", 4, 140),
            Template("traffic", 4, 155),
            Template("prop", 10, 100),
            Template("score", 3000, 190)
        )
        val t = templates[id % templates.size]
        val scale = 1f + (id / 6) * 0.35f
        return MissionItem(
            id = id,
            type = t.type,
            target = (t.base * scale).toInt().coerceAtLeast(1),
            progress = 0,
            reward = (t.reward * scale).toInt()
        )
    }
}

/* 3D World Entity State Classes */

class BuildingEntity(
    val x: Float,
    val z: Float,
    val w: Float,
    val h: Float,
    val d: Float,
    val styleIdx: Int,
    val maxHp: Float,
    val coins: Int,
    val score: Int
) {
    val halfW = w * 0.5f
    val halfD = d * 0.5f
    var hp: Float = maxHp
    var destroyed: Boolean = false
    var rebuildTimer: Float = 0f
    var hitFlash: Float = 0f
    var wobbleOffset: Float = 0f
    var isCollapsing: Boolean = false
    var collapseProgress: Float = 0f // 0 -> 1 over ~1.45s
    var collapseTiltX: Float = 1f
    var collapseTiltZ: Float = 0f
    var collapseMaxDeg: Float = 26f
}

class PropEntity(
    val isLamp: Boolean,
    val x: Float,
    val z: Float,
    val colorRgb: FloatArray
) {
    var destroyed: Boolean = false
    var rebuildTimer: Float = 0f
}

class BarrelEntity(
    val x: Float,
    val z: Float
) {
    var destroyed: Boolean = false
    var fuseTimer: Float = -1f // >= 0 means about to chain-explode!
    var rebuildTimer: Float = 0f
}

class TrafficCarEntity(
    val axisX: Boolean,
    val road: Float,
    val dir: Float,
    val laneOffset: Float,
    val speed: Float,
    val colorRgb: FloatArray,
    var x: Float,
    var z: Float
) {
    var y: Float = 0f
    var yaw: Float = if (axisX) (if (dir > 0f) 90f else -90f) else (if (dir > 0f) 0f else 180f)
    var pitch: Float = 0f
    var roll: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var vz: Float = 0f
    var rotVel: Float = 0f
    var destroyed: Boolean = false
    var respawnTimer: Float = 0f
}

class PickupEntity(
    val x: Float,
    val z: Float,
    val isRepair: Boolean
) {
    var active: Boolean = true
    var timer: Float = 0f
}

/* Explosives & Realistic VFX Pools */

class PlacedC4(
    var x: Float,
    var y: Float,
    var z: Float,
    var normalX: Float,
    var normalY: Float,
    var normalZ: Float,
    val attachedTraffic: TrafficCarEntity? = null,
    val localOffsetX: Float = 0f,
    val localOffsetY: Float = 0f,
    val localOffsetZ: Float = 0f,
    var blinkPhase: Float = 0f,
    var detonateTimer: Float = -1f
)

class GrenadeEntity(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var fuse: Float = 2.0f,
    var nextBeep: Float = 1.6f,
    var rotX: Float = 0f,
    var rotZ: Float = 0f
)

class RocketEntity(
    var x: Float,
    var y: Float,
    var z: Float,
    var dirX: Float,
    var dirY: Float,
    var dirZ: Float,
    val speed: Float = 66f,
    var life: Float = 4.0f,
    var trailAccum: Float = 0f
)

class SkyBombEntity(
    val targetX: Float,
    val targetZ: Float,
    var x: Float,
    var y: Float,
    var z: Float,
    var vy: Float = -38f,
    val isNuke: Boolean = true,
    val power: Float = 2.9f,
    val radius: Float = 52f,
    var trailAccum: Float = 0f,
    var spinDeg: Float = 0f
)

class ClusterBombEntity(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var fuse: Float = 0.65f,
    var power: Float = 1.4f,
    var radius: Float = 22f
)

class MushroomCloud {
    var active = false
    var x = 0f; var z = 0f
    var life = 0f; var maxLife = 4.6f
    var scale = 1.0f
}

class ShockwaveRing {
    var active = false
    var x = 0f; var y = 0f; var z = 0f
    var life = 0f; var maxLife = 0.65f
    var maxRadius = 18f
    var isVerticalDome = false
    var r = 1.0f; var g = 0.82f; var b = 0.52f
}

class FireballParticle {
    var active = false
    var x = 0f; var y = 0f; var z = 0f
    var vx = 0f; var vy = 0f; var vz = 0f
    var life = 0f; var maxLife = 0.6f
    var startScale = 1.2f; var endScale = 4.2f
}

class EmberSpark {
    var active = false
    var x = 0f; var y = 0f; var z = 0f
    var vx = 0f; var vy = 0f; var vz = 0f
    var life = 0f; var maxLife = 0.8f
}

class ScorchDecal {
    var active = false
    var x = 0f; var z = 0f
    var radius = 4f
    var alpha = 0.78f
}

class DebrisParticle {
    var active = false
    var x = 0f; var y = 0f; var z = 0f
    var vx = 0f; var vy = 0f; var vz = 0f
    var rx = 0f; var ry = 0f; var rotX = 0f; var rotY = 0f
    var life = 0f
    var size = 1f
    var r = 0.5f; var g = 0.5f; var b = 0.5f
}

class DustParticle {
    var active = false
    var x = 0f; var y = 0f; var z = 0f
    var vx = 0f; var vy = 0f; var vz = 0f
    var life = 0f; var maxLife = 1f
    var baseScale = 1f
    var r = 0.9f; var g = 0.92f; var b = 0.94f
    var isDarkSmoke = false
}
