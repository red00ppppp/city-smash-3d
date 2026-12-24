package com.example

import android.opengl.GLSurfaceView
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.AppLanguage
import com.example.game.GameScreenMode
import com.example.ui.GameViewModel
import com.example.ui.screens.GarageOverlay
import com.example.ui.screens.HudOverlay
import com.example.ui.screens.MainMenuOverlay
import com.example.ui.screens.MissionsOverlay
import com.example.ui.screens.PauseOverlay
import com.example.ui.screens.SettingsOverlay
import com.example.ui.theme.CitySmashTheme
import com.example.ui.theme.CoinGold
import com.example.ui.theme.GlassPanelSolid
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveMode()

        setContent {
            CitySmashTheme {
                CitySmashApp(viewModel = viewModel)
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        when (keyCode) {
            android.view.KeyEvent.KEYCODE_W, android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                viewModel.engine.input.gas = true; viewModel.engine.input.moveY = -1f; return true
            }
            android.view.KeyEvent.KEYCODE_S, android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                viewModel.engine.input.rev = true; viewModel.engine.input.moveY = 1f; return true
            }
            android.view.KeyEvent.KEYCODE_A, android.view.KeyEvent.KEYCODE_DPAD_LEFT -> {
                viewModel.engine.input.steer = -1f; return true
            }
            android.view.KeyEvent.KEYCODE_D, android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                viewModel.engine.input.steer = 1f; return true
            }
            android.view.KeyEvent.KEYCODE_SPACE -> {
                if (viewModel.engine.playerMode == com.example.game.PlayerMode.ON_FOOT) {
                    viewModel.jump()
                } else {
                    viewModel.engine.input.nitro = true
                }
                return true
            }
            android.view.KeyEvent.KEYCODE_E -> {
                if (viewModel.engine.screenMode == GameScreenMode.PLAYING) {
                    viewModel.toggleEnterExitVehicle(); return true
                }
            }
            android.view.KeyEvent.KEYCODE_F -> {
                if (viewModel.engine.screenMode == GameScreenMode.PLAYING) {
                    viewModel.triggerExplosive(); return true
                }
            }
            android.view.KeyEvent.KEYCODE_G -> {
                if (viewModel.engine.screenMode == GameScreenMode.PLAYING) {
                    viewModel.detonateC4(); return true
                }
            }
            android.view.KeyEvent.KEYCODE_1 -> {
                viewModel.selectExplosive(com.example.game.ExplosiveType.C4); return true
            }
            android.view.KeyEvent.KEYCODE_2 -> {
                viewModel.selectExplosive(com.example.game.ExplosiveType.GRENADE); return true
            }
            android.view.KeyEvent.KEYCODE_3 -> {
                viewModel.selectExplosive(com.example.game.ExplosiveType.RPG); return true
            }
            android.view.KeyEvent.KEYCODE_4 -> {
                viewModel.selectExplosive(com.example.game.ExplosiveType.MEGA); return true
            }
            android.view.KeyEvent.KEYCODE_5 -> {
                viewModel.selectExplosive(com.example.game.ExplosiveType.NUKE); return true
            }
            android.view.KeyEvent.KEYCODE_Q -> {
                if (viewModel.engine.screenMode == GameScreenMode.PLAYING) {
                    viewModel.triggerSkyDrop(); return true
                }
            }
            android.view.KeyEvent.KEYCODE_N -> {
                if (viewModel.engine.screenMode == GameScreenMode.PLAYING) {
                    viewModel.callNukeAirstrike(); return true
                }
            }
            android.view.KeyEvent.KEYCODE_R -> {
                if (viewModel.engine.screenMode == GameScreenMode.PLAYING) {
                    viewModel.repairAndRespawnCar(); return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        when (keyCode) {
            android.view.KeyEvent.KEYCODE_W, android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                viewModel.engine.input.gas = false; viewModel.engine.input.moveY = 0f; return true
            }
            android.view.KeyEvent.KEYCODE_S, android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                viewModel.engine.input.rev = false; viewModel.engine.input.moveY = 0f; return true
            }
            android.view.KeyEvent.KEYCODE_A, android.view.KeyEvent.KEYCODE_DPAD_LEFT,
            android.view.KeyEvent.KEYCODE_D, android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                viewModel.engine.input.steer = 0f; return true
            }
            android.view.KeyEvent.KEYCODE_SPACE -> {
                viewModel.engine.input.nitro = false; return true
            }
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun configureImmersiveMode() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }
}

@Composable
private fun CitySmashApp(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            preserveEGLContextOnPause = true
            setRenderer(viewModel.renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(state.toastId) {
        if (state.toastMessage != null) {
            delay(2400L)
            viewModel.clearToast()
        }
    }

    val layoutDir = if (state.save.lang == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { glView },
            modifier = Modifier.fillMaxSize()
        )

        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            when (state.mode) {
                GameScreenMode.MENU -> MainMenuOverlay(
                    save = state.save,
                    onPlay = viewModel::startGame,
                    onGarage = { viewModel.openGarage(GameScreenMode.MENU) },
                    onMissions = { viewModel.openMissions(GameScreenMode.MENU) },
                    onSettings = { viewModel.openSettings(GameScreenMode.MENU) },
                    onToggleDayNight = viewModel::cycleLighting,
                    onToggleLanguage = viewModel::toggleLanguage
                )

                GameScreenMode.PLAYING -> HudOverlay(
                    save = state.save,
                    hud = state.hud,
                    popups = state.popups,
                    onToggleDayNight = viewModel::cycleLighting,
                    onSwitchCamera = viewModel::switchCamera,
                    onPause = viewModel::openPause,
                    onOpenMissions = { viewModel.openMissions(GameScreenMode.PLAYING) },
                    onSteerChange = { viewModel.engine.input.steer = it },
                    onMoveVector = { x, y ->
                        viewModel.engine.input.steer = x
                        viewModel.engine.input.moveY = y
                    },
                    onGasChange = { viewModel.engine.input.gas = it },
                    onRevChange = { viewModel.engine.input.rev = it },
                    onNitroChange = { viewModel.engine.input.nitro = it },
                    onToggleEnterExit = viewModel::toggleEnterExitVehicle,
                    onSelectExplosive = viewModel::selectExplosive,
                    onFireExplosive = viewModel::triggerExplosive,
                    onDetonateC4 = viewModel::detonateC4,
                    onJump = viewModel::jump,
                    onLookSwipe = viewModel::onLookSwipe,
                    onSkyDrop = viewModel::triggerSkyDrop,
                    onCallNuke = viewModel::callNukeAirstrike
                )

                GameScreenMode.GARAGE -> GarageOverlay(
                    save = state.save,
                    previewCarId = state.garagePreviewCarId,
                    onPreviewCar = viewModel::previewGarageCar,
                    onSelectOrUnlock = viewModel::selectOrUnlockCar,
                    onSelectColor = viewModel::setCarColor,
                    onUpgrade = viewModel::upgradeCarStat,
                    onClose = viewModel::closeGarage
                )

                GameScreenMode.MISSIONS -> MissionsOverlay(
                    save = state.save,
                    onClaimMission = viewModel::claimMission,
                    onClaimBonus = viewModel::claimBonusChest,
                    onClose = viewModel::closeMissions
                )

                GameScreenMode.PAUSED -> PauseOverlay(
                    lang = state.save.lang,
                    onResume = viewModel::resumeGame,
                    onGarage = { viewModel.openGarage(GameScreenMode.PAUSED) },
                    onRespawnCar = viewModel::repairAndRespawnCar,
                    onRebuildCity = viewModel::rebuildCity,
                    onSettings = { viewModel.openSettings(GameScreenMode.PAUSED) },
                    onExitToMenu = viewModel::exitToMenu
                )

                GameScreenMode.SETTINGS -> SettingsOverlay(
                    save = state.save,
                    resetConfirmPending = state.resetConfirmPending,
                    onLanguage = viewModel::setLanguage,
                    onLighting = viewModel::setLighting,
                    onQuality = viewModel::setQuality,
                    onSound = viewModel::setSoundEnabled,
                    onResetProgress = viewModel::onResetProgressClicked,
                    onClose = viewModel::closeSettings
                )
            }

            // Floating Toast Banner
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 12.dp)
            ) {
                AnimatedVisibility(
                    visible = state.toastMessage != null,
                    enter = fadeIn() + slideInVertically { -it },
                    exit = fadeOut() + slideOutVertically { -it }
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = GlassPanelSolid,
                        border = BorderStroke(1.dp, CoinGold),
                        shadowElevation = 8.dp
                    ) {
                        Text(
                            text = state.toastMessage.orEmpty(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}
