package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.game.AppLanguage
import com.example.game.FloatingPopup
import com.example.game.GameCatalog
import com.example.game.GameEngine
import com.example.game.GameScreenMode
import com.example.game.GameStorage
import com.example.game.GameStrings
import com.example.game.GraphicsQuality
import com.example.game.HudSnapshot
import com.example.game.LightingMode
import com.example.game.SaveData
import com.example.game.SoundEngine
import com.example.game.VehicleUpgrades
import com.example.game.gl.CityRenderer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

data class GameUiState(
    val mode: GameScreenMode = GameScreenMode.MENU,
    val returnMode: GameScreenMode = GameScreenMode.MENU,
    val save: SaveData = SaveData(),
    val hud: HudSnapshot = HudSnapshot(),
    val garagePreviewCarId: String = "volt",
    val popups: List<FloatingPopup> = emptyList(),
    val toastMessage: String? = null,
    val toastId: Long = 0L,
    val resetConfirmPending: Boolean = false
)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val storage = GameStorage(app)
    val soundEngine = SoundEngine()
    private val popupIds = AtomicLong(1L)
    private val toastIds = AtomicLong(1L)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    lateinit var renderer: CityRenderer
        private set

    val engine: GameEngine = GameEngine(
        soundEngine = soundEngine,
        onStateDirty = { updated ->
            storage.save(updated)
            _uiState.update { it.copy(save = updated) }
        },
        onToast = { msg -> showToast(msg) },
        onWorldPopup = { wx, wy, wz, text, colorHex ->
            if (::renderer.isInitialized) {
                val projected = renderer.projectWorldToScreen(wx, wy, wz)
                if (projected != null) {
                    val popup = FloatingPopup(
                        id = popupIds.getAndIncrement(),
                        screenXFraction = projected.first,
                        screenYFraction = projected.second,
                        text = text,
                        colorHex = colorHex,
                        createdAtMs = System.currentTimeMillis()
                    )
                    _uiState.update { state ->
                        val now = System.currentTimeMillis()
                        state.copy(popups = (state.popups.filter { now - it.createdAtMs < 1050L } + popup).takeLast(12))
                    }
                }
            }
        }
    )

    init {
        val loaded = storage.load()
        engine.applySave(loaded)
        soundEngine.startEngineLoop()
        _uiState.value = GameUiState(
            save = loaded,
            garagePreviewCarId = loaded.selectedCar,
            hud = engine.snapshotHud()
        )
        renderer = CityRenderer(engine) {
            val now = System.currentTimeMillis()
            val hudSnap = engine.snapshotHud()
            _uiState.update { state ->
                val filteredPopups = if (state.popups.isEmpty()) state.popups
                else state.popups.filter { now - it.createdAtMs < 1050L }
                state.copy(hud = hudSnap, popups = filteredPopups)
            }
        }
    }

    fun t(key: String): String = GameStrings.get(_uiState.value.save.lang, key)

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg, toastId = toastIds.getAndIncrement()) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun startGame() {
        soundEngine.playClick()
        engine.resetPlayerCar(keepScore = false)
        engine.screenMode = GameScreenMode.PLAYING
        _uiState.update { it.copy(mode = GameScreenMode.PLAYING, hud = engine.snapshotHud()) }
    }

    fun openPause() {
        soundEngine.playClick()
        engine.screenMode = GameScreenMode.PAUSED
        engine.input.gas = false; engine.input.rev = false; engine.input.nitro = false; engine.input.steer = 0f
        _uiState.update { it.copy(mode = GameScreenMode.PAUSED) }
    }

    fun resumeGame() {
        soundEngine.playClick()
        engine.screenMode = GameScreenMode.PLAYING
        _uiState.update { it.copy(mode = GameScreenMode.PLAYING) }
    }

    fun openGarage(from: GameScreenMode) {
        soundEngine.playClick()
        val curCar = _uiState.value.save.selectedCar
        engine.garagePreviewCarId = curCar
        engine.screenMode = GameScreenMode.GARAGE
        _uiState.update { it.copy(mode = GameScreenMode.GARAGE, returnMode = from, garagePreviewCarId = curCar) }
    }

    fun closeGarage() {
        soundEngine.playClick()
        val back = _uiState.value.returnMode
        engine.screenMode = back
        _uiState.update { it.copy(mode = back) }
    }

    fun previewGarageCar(carId: String) {
        soundEngine.playClick()
        engine.garagePreviewCarId = carId
        _uiState.update { it.copy(garagePreviewCarId = carId) }
    }

    fun selectOrUnlockCar(carId: String) {
        val state = _uiState.value
        val s = state.save
        val spec = GameCatalog.specById(carId)
        if (s.unlockedCars.contains(carId)) {
            soundEngine.playClick()
            val updated = s.copy(selectedCar = carId)
            persistAndApply(updated)
        } else {
            if (s.coins >= spec.price) {
                soundEngine.playCoin()
                val updated = s.copy(
                    coins = s.coins - spec.price,
                    unlockedCars = s.unlockedCars + carId,
                    selectedCar = carId
                )
                persistAndApply(updated)
                val name = if (s.lang == AppLanguage.AR) spec.nameAr else spec.nameEn
                showToast("$name ${GameStrings.get(s.lang, "unlocked_msg")}")
            } else {
                showToast(GameStrings.get(s.lang, "not_enough_coins"))
            }
        }
    }

    fun setCarColor(carId: String, hex: String) {
        soundEngine.playClick()
        val s = _uiState.value.save
        val updatedColors = s.colors.toMutableMap().apply { put(carId, hex) }
        persistAndApply(s.copy(colors = updatedColors))
    }

    fun upgradeCarStat(carId: String, statKey: String) {
        val s = _uiState.value.save
        if (!s.unlockedCars.contains(carId)) return
        val cur = s.upgrades[carId] ?: VehicleUpgrades()
        val lvl = when (statKey) {
            "speed" -> cur.speed
            "accel" -> cur.accel
            "handling" -> cur.handling
            "durability" -> cur.durability
            else -> cur.blastPower
        }
        if (lvl >= 5) return
        val cost = lvl * 120
        if (s.coins < cost) {
            showToast(GameStrings.get(s.lang, "not_enough_coins"))
            return
        }
        soundEngine.playCoin()
        val nextUpg = when (statKey) {
            "speed" -> cur.copy(speed = lvl + 1)
            "accel" -> cur.copy(accel = lvl + 1)
            "handling" -> cur.copy(handling = lvl + 1)
            "durability" -> cur.copy(durability = lvl + 1)
            else -> cur.copy(blastPower = lvl + 1)
        }
        val upgMap = s.upgrades.toMutableMap().apply { put(carId, nextUpg) }
        persistAndApply(s.copy(coins = s.coins - cost, upgrades = upgMap))
    }

    fun toggleEnterExitVehicle() {
        engine.toggleEnterExitVehicle()
        _uiState.update { it.copy(hud = engine.snapshotHud()) }
    }

    fun selectExplosive(type: com.example.game.ExplosiveType) {
        engine.selectExplosive(type)
        _uiState.update { it.copy(hud = engine.snapshotHud()) }
    }

    fun triggerExplosive() {
        engine.triggerPrimaryExplosiveAction()
        _uiState.update { it.copy(hud = engine.snapshotHud()) }
    }

    fun detonateC4() {
        engine.detonateAllC4()
        _uiState.update { it.copy(hud = engine.snapshotHud()) }
    }

    fun jump() {
        engine.jump()
    }

    fun onLookSwipe(dxNorm: Float, dyNorm: Float) {
        engine.addLookDelta(dxNorm, dyNorm)
    }

    fun triggerSkyDrop() {
        engine.triggerSkyDrop()
        _uiState.update { it.copy(hud = engine.snapshotHud()) }
    }

    fun callNukeAirstrike() {
        engine.callNukeAirstrike()
        _uiState.update { it.copy(hud = engine.snapshotHud()) }
    }

    fun openMissions(from: GameScreenMode) {
        soundEngine.playClick()
        engine.screenMode = GameScreenMode.MISSIONS
        engine.input.gas = false; engine.input.rev = false; engine.input.nitro = false; engine.input.steer = 0f; engine.input.moveY = 0f
        _uiState.update { it.copy(mode = GameScreenMode.MISSIONS, returnMode = from) }
    }

    fun closeMissions() {
        soundEngine.playClick()
        val back = _uiState.value.returnMode
        engine.screenMode = back
        _uiState.update { it.copy(mode = back) }
    }

    fun claimMission(index: Int) {
        val s = _uiState.value.save
        val m = s.missions.getOrNull(index) ?: return
        if (m.progress < m.target) return
        soundEngine.playCoin()
        val newList = s.missions.toMutableList()
        newList[index] = GameCatalog.generateNextMission(s.nextMissionId)
        persistAndApply(s.copy(coins = s.coins + m.reward, missions = newList, nextMissionId = s.nextMissionId + 1))
        showToast("+${m.reward}")
    }

    fun claimBonusChest() {
        val s = _uiState.value.save
        val now = System.currentTimeMillis()
        if (now < s.bonusReadyAtMs) return
        soundEngine.playCoin()
        persistAndApply(s.copy(coins = s.coins + 100, bonusReadyAtMs = now + 60_000L))
        showToast("+100")
    }

    fun openSettings(from: GameScreenMode) {
        soundEngine.playClick()
        _uiState.update { it.copy(mode = GameScreenMode.SETTINGS, returnMode = from, resetConfirmPending = false) }
        engine.screenMode = GameScreenMode.SETTINGS
    }

    fun closeSettings() {
        soundEngine.playClick()
        val back = _uiState.value.returnMode
        engine.screenMode = back
        _uiState.update { it.copy(mode = back, resetConfirmPending = false) }
    }

    fun toggleLanguage() {
        soundEngine.playClick()
        val s = _uiState.value.save
        val next = if (s.lang == AppLanguage.EN) AppLanguage.AR else AppLanguage.EN
        persistAndApply(s.copy(lang = next))
    }

    fun setLanguage(lang: AppLanguage) {
        soundEngine.playClick()
        persistAndApply(_uiState.value.save.copy(lang = lang))
    }

    fun cycleLighting() {
        soundEngine.playClick()
        val s = _uiState.value.save
        val order = LightingMode.entries
        val next = order[(order.indexOf(s.lighting) + 1) % order.size]
        persistAndApply(s.copy(lighting = next))
        showToast("${GameStrings.get(s.lang, "lighting")}: ${GameStrings.get(s.lang, next.key)}")
    }

    fun setLighting(mode: LightingMode) {
        soundEngine.playClick()
        persistAndApply(_uiState.value.save.copy(lighting = mode))
    }

    fun setQuality(q: GraphicsQuality) {
        soundEngine.playClick()
        persistAndApply(_uiState.value.save.copy(quality = q))
    }

    fun setSoundEnabled(enabled: Boolean) {
        soundEngine.enabled = enabled
        if (enabled) soundEngine.playClick()
        persistAndApply(_uiState.value.save.copy(soundEnabled = enabled))
    }

    fun switchCamera() {
        soundEngine.playClick()
        val modes = com.example.game.CameraMode.entries
        val next = modes[(modes.indexOf(engine.camMode) + 1) % modes.size]
        engine.camMode = next
        persistAndApply(_uiState.value.save.copy(preferredCamera = next.index))
        showToast(GameStrings.cameraLabel(_uiState.value.save.lang, next))
    }

    fun repairAndRespawnCar() {
        soundEngine.playClick()
        engine.resetPlayerCar(keepScore = true)
        showToast(t("car_repaired"))
        resumeGame()
    }

    fun rebuildCity() {
        soundEngine.playClick()
        engine.rebuildCity()
        resumeGame()
    }

    fun exitToMenu() {
        soundEngine.playClick()
        engine.screenMode = GameScreenMode.MENU
        _uiState.update { it.copy(mode = GameScreenMode.MENU) }
    }

    fun onResetProgressClicked() {
        val state = _uiState.value
        if (!state.resetConfirmPending) {
            soundEngine.playClick()
            _uiState.update { it.copy(resetConfirmPending = true) }
            return
        }
        soundEngine.playClick()
        val fresh = SaveData()
        persistAndApply(fresh)
        engine.resetPlayerCar(keepScore = false)
        _uiState.update { it.copy(resetConfirmPending = false, garagePreviewCarId = fresh.selectedCar) }
        showToast(GameStrings.get(fresh.lang, "progress_reset"))
    }

    private fun persistAndApply(data: SaveData) {
        storage.save(data)
        engine.applySave(data)
        _uiState.update { it.copy(save = data, hud = engine.snapshotHud()) }
    }

    override fun onCleared() {
        soundEngine.release()
        super.onCleared()
    }
}
