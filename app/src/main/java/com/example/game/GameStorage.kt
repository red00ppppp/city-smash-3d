package com.example.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class GameStorage(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): SaveData {
        val raw = prefs.getString(KEY_SAVE, null) ?: return SaveData()
        return try {
            val json = JSONObject(raw)
            val unlocked = mutableListOf<String>()
            val unlockedArr = json.optJSONArray("unlockedCars")
            if (unlockedArr != null) {
                for (i in 0 until unlockedArr.length()) {
                    unlocked.add(unlockedArr.getString(i))
                }
            }
            if (unlocked.isEmpty()) unlocked.add("volt")

            val upgrades = GameCatalog.defaultUpgrades().toMutableMap()
            val upgObj = json.optJSONObject("upgrades")
            if (upgObj != null) {
                GameCatalog.VEHICLES.forEach { spec ->
                    upgObj.optJSONObject(spec.id)?.let { u ->
                        upgrades[spec.id] = VehicleUpgrades(
                            speed = u.optInt("speed", 1).coerceIn(1, 5),
                            accel = u.optInt("accel", 1).coerceIn(1, 5),
                            handling = u.optInt("handling", 1).coerceIn(1, 5),
                            durability = u.optInt("durability", 1).coerceIn(1, 5),
                            blastPower = u.optInt("blastPower", 1).coerceIn(1, 5)
                        )
                    }
                }
            }

            val colors = GameCatalog.defaultColors().toMutableMap()
            val colObj = json.optJSONObject("colors")
            if (colObj != null) {
                GameCatalog.VEHICLES.forEach { spec ->
                    val hex = colObj.optString(spec.id, "")
                    if (hex.startsWith("#")) colors[spec.id] = hex
                }
            }

            val missions = mutableListOf<MissionItem>()
            val misArr = json.optJSONArray("missions")
            if (misArr != null) {
                for (i in 0 until misArr.length()) {
                    val m = misArr.getJSONObject(i)
                    missions.add(
                        MissionItem(
                            id = m.optInt("id", i + 1),
                            type = m.optString("type", "bld"),
                            target = m.optInt("target", 4),
                            progress = m.optInt("progress", 0),
                            reward = m.optInt("reward", 100)
                        )
                    )
                }
            }

            SaveData(
                coins = json.optInt("coins", 150),
                bestScore = json.optInt("bestScore", 0),
                selectedCar = json.optString("selectedCar", "volt"),
                unlockedCars = unlocked,
                upgrades = upgrades,
                colors = colors,
                lang = AppLanguage.fromKey(json.optString("lang", "en")),
                lighting = LightingMode.fromKey(json.optString("lighting", "day")),
                quality = GraphicsQuality.fromKey(json.optString("quality", "med")),
                soundEnabled = json.optBoolean("soundEnabled", true),
                bonusReadyAtMs = json.optLong("bonusReadyAtMs", 0L),
                missions = if (missions.isEmpty()) GameCatalog.defaultMissions() else missions,
                nextMissionId = json.optInt("nextMissionId", 4),
                preferredCamera = json.optInt("preferredCamera", CameraMode.FIRST_PERSON.index)
            )
        } catch (_: Exception) {
            SaveData()
        }
    }

    fun save(data: SaveData) {
        try {
            val json = JSONObject().apply {
                put("coins", data.coins)
                put("bestScore", data.bestScore)
                put("selectedCar", data.selectedCar)
                put("unlockedCars", JSONArray(data.unlockedCars))
                put("upgrades", JSONObject().apply {
                    data.upgrades.forEach { (id, u) ->
                        put(id, JSONObject().apply {
                            put("speed", u.speed)
                            put("accel", u.accel)
                            put("handling", u.handling)
                            put("durability", u.durability)
                            put("blastPower", u.blastPower)
                        })
                    }
                })
                put("colors", JSONObject().apply {
                    data.colors.forEach { (id, hex) -> put(id, hex) }
                })
                put("lang", data.lang.key)
                put("lighting", data.lighting.key)
                put("quality", data.quality.key)
                put("soundEnabled", data.soundEnabled)
                put("bonusReadyAtMs", data.bonusReadyAtMs)
                put("missions", JSONArray().apply {
                    data.missions.forEach { m ->
                        put(JSONObject().apply {
                            put("id", m.id)
                            put("type", m.type)
                            put("target", m.target)
                            put("progress", m.progress)
                            put("reward", m.reward)
                        })
                    }
                })
                put("nextMissionId", data.nextMissionId)
                put("preferredCamera", data.preferredCamera)
            }
            prefs.edit().putString(KEY_SAVE, json.toString()).apply()
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val PREFS_NAME = "city_smash_3d_prefs"
        private const val KEY_SAVE = "save_v1"
    }
}
