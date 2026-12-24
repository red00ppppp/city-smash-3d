package com.example.ui.screens

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FlightLand
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ExplosiveType
import com.example.game.FloatingPopup
import com.example.game.GameStrings
import com.example.game.HudSnapshot
import com.example.game.LightingMode
import com.example.game.PlayerMode
import com.example.game.SaveData
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LookSwipeLayer
import com.example.ui.components.OnFootControlsOverlay
import com.example.ui.components.StatPill
import com.example.ui.components.TouchControlsOverlay
import com.example.ui.theme.ArmorGreen
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.NitroBlue
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.SmashOrange
import com.example.ui.theme.SmashRed
import com.example.ui.theme.TextMuted
import kotlin.math.roundToInt

@Composable
fun HudOverlay(
    save: SaveData,
    hud: HudSnapshot,
    popups: List<FloatingPopup>,
    onToggleDayNight: () -> Unit,
    onSwitchCamera: () -> Unit,
    onPause: () -> Unit,
    onOpenMissions: () -> Unit,
    onSteerChange: (Float) -> Unit,
    onMoveVector: (Float, Float) -> Unit,
    onGasChange: (Boolean) -> Unit,
    onRevChange: (Boolean) -> Unit,
    onNitroChange: (Boolean) -> Unit,
    onToggleEnterExit: () -> Unit,
    onSelectExplosive: (ExplosiveType) -> Unit,
    onFireExplosive: () -> Unit,
    onDetonateC4: () -> Unit,
    onJump: () -> Unit,
    onLookSwipe: (Float, Float) -> Unit,
    onSkyDrop: () -> Unit,
    onCallNuke: () -> Unit
) {
    val lang = save.lang
    val t = { key: String -> GameStrings.get(lang, key) }
    val isOnFoot = hud.playerMode == PlayerMode.ON_FOOT

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxHeight < 420.dp || maxWidth < 680.dp
        val fullW = constraints.maxWidth.toFloat()
        val fullH = constraints.maxHeight.toFloat()

        // Swipe-to-look area behind on-foot buttons
        if (isOnFoot) {
            LookSwipeLayer(
                onLookDelta = onLookSwipe,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Dramatic Skydive speed lines radiating from screen edges
        if (hud.isSkyDropping) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val lineColor = Color.White.copy(alpha = 0.28f)
                for (i in 0 until 14) {
                    val angle = (i / 14.0) * Math.PI * 2.0
                    val dx = kotlin.math.cos(angle).toFloat()
                    val dy = kotlin.math.sin(angle).toFloat()
                    drawLine(
                        color = lineColor,
                        start = Offset(cx + dx * size.minDimension * 0.28f, cy + dy * size.minDimension * 0.28f),
                        end = Offset(cx + dx * size.maxDimension * 0.65f, cy + dy * size.maxDimension * 0.65f),
                        strokeWidth = 3f
                    )
                }
            }
        }

        // Fiery blast screen flash
        if (hud.blastScreenFlash > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFE082).copy(alpha = hud.blastScreenFlash * 0.45f),
                                Color(0xFFFF5722).copy(alpha = hud.blastScreenFlash * 0.38f)
                            )
                        )
                    )
            )
        }

        // Blinding white-gold nuclear flash overlay
        if (hud.nukeFlash > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFFF8E1).copy(alpha = (hud.nukeFlash * 0.88f).coerceIn(0f, 0.9f)))
            )
        }

        // Dynamic FPS crosshair reticle
        if (isOnFoot) {
            val retColor = if (hud.crosshairLocked) SmashOrange else NitroCyan
            val gap = if (hud.crosshairLocked) 8f else 12f
            val arm = 12f
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.size(48.dp)) {
                    val cx = size.width / 2f; val cy = size.height / 2f
                    drawCircle(retColor, radius = 3.2f, center = Offset(cx, cy))
                    drawLine(retColor, Offset(cx - gap - arm, cy), Offset(cx - gap, cy), strokeWidth = 3f)
                    drawLine(retColor, Offset(cx + gap, cy), Offset(cx + gap + arm, cy), strokeWidth = 3f)
                    drawLine(retColor, Offset(cx, cy - gap - arm), Offset(cx, cy - gap), strokeWidth = 3f)
                    drawLine(retColor, Offset(cx, cy + gap), Offset(cx, cy + gap + arm), strokeWidth = 3f)
                }
            }
        }

        // World-space popups
        popups.forEach { p ->
            val age = ((System.currentTimeMillis() - p.createdAtMs).coerceAtLeast(0L) / 1050f).coerceIn(0f, 1f)
            val risePx = age * 68f
            val alpha = if (age < 0.2f) age / 0.2f else 1f - ((age - 0.2f) / 0.8f)
            Text(
                text = p.text,
                color = Color(p.colorHex).copy(alpha = alpha.coerceIn(0f, 1f)),
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                modifier = Modifier.offset {
                    IntOffset(
                        (p.screenXFraction * fullW).roundToInt() - 45,
                        (p.screenYFraction * fullH - risePx).roundToInt() - 16
                    )
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // TOP HUD ROW (sleek landscape layout)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatPill(Icons.Rounded.MonetizationOn, hud.coins.toString(), CoinGold)
                        StatPill(Icons.Rounded.Bolt, hud.score.toString(), NitroCyan)
                        if (hud.isSkyDropping) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NitroBlue.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, NitroCyan)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.FlightLand, contentDescription = t("alt"), tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text("${t("alt")}: ${hud.altitudeMeters}m", color = Color.White, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    if (!isOnFoot) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = GlassPanel,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.width(if (compact) 150.dp else 180.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                StatusBarRow(t("armor"), hud.hpFraction, Brush.horizontalGradient(listOf(SmashRed, ArmorGreen)))
                                StatusBarRow(t("nitro"), hud.nitroFraction, Brush.horizontalGradient(listOf(NitroBlue, NitroCyan)))
                            }
                        }
                    }
                }

                // Center: Combo Badge + Active Mission compact pill
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = hud.comboVisible,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut()
                    ) {
                        Surface(shape = RoundedCornerShape(999.dp), color = Color.Transparent, shadowElevation = 6.dp) {
                            Box(
                                modifier = Modifier
                                    .background(Brush.horizontalGradient(listOf(SmashOrange, SmashRed)))
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                            ) {
                                Text("${t("combo_word")} x${hud.combo}", color = Color.White, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            }
                        }
                    }

                    val mission = hud.activeMission
                    if (mission != null) {
                        Surface(
                            onClick = onOpenMissions,
                            shape = RoundedCornerShape(10.dp),
                            color = GlassPanel,
                            border = BorderStroke(1.dp, NitroCyan.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .widthIn(max = 260.dp)
                                .testTag("hud_mission_pill")
                        ) {
                            Text(
                                text = GameStrings.missionLabel(lang, mission),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Right: Day/Night, Camera mode badge, Pause, Speedometer
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        GlassIconButton(
                            icon = if (save.lighting == LightingMode.NIGHT) Icons.Rounded.NightlightRound else Icons.Rounded.LightMode,
                            contentDescription = stringResource(R.string.cd_toggle_day_night),
                            onClick = onToggleDayNight,
                            tint = if (save.lighting == LightingMode.NIGHT) NitroCyan else CoinGold,
                            modifier = Modifier.testTag("hud_daynight_button")
                        )
                        Surface(
                            onClick = onSwitchCamera,
                            shape = RoundedCornerShape(12.dp),
                            color = GlassPanel,
                            border = BorderStroke(1.dp, NitroCyan.copy(alpha = 0.55f)),
                            modifier = Modifier.height(48.dp).testTag("hud_camera_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Videocam, contentDescription = stringResource(R.string.cd_switch_camera), tint = NitroCyan, modifier = Modifier.size(18.dp))
                                Text(GameStrings.cameraLabel(lang, hud.camMode), color = Color.White, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                        GlassIconButton(
                            icon = Icons.Rounded.Pause,
                            contentDescription = stringResource(R.string.cd_pause_game),
                            onClick = onPause,
                            modifier = Modifier.testTag("hud_pause_button")
                        )
                    }

                    if (!isOnFoot) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GlassPanel,
                            border = BorderStroke(1.dp, if (hud.isNitroActive) NitroCyan else GlassBorder),
                            modifier = Modifier.width(84.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = hud.speedKmh.toString(),
                                    color = if (hud.isNitroActive) NitroCyan else Color.White,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 22.sp
                                )
                                Text("KM/H", color = NitroCyan, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }

            // BOTTOM CONTROLS
            if (isOnFoot) {
                val actionKey = when (hud.selectedExplosive) {
                    ExplosiveType.C4 -> "plant"
                    ExplosiveType.GRENADE, ExplosiveType.MEGA -> "throw"
                    ExplosiveType.RPG -> "fire"
                    ExplosiveType.NUKE -> "drop_nuke"
                }
                OnFootControlsOverlay(
                    selectedExplosive = hud.selectedExplosive,
                    plantedC4Count = hud.plantedC4Count,
                    canEnterCar = hud.canEnterCar,
                    distToCarMeters = hud.distToCarMeters,
                    c4Label = t("c4"),
                    grenadeLabel = t("grenade"),
                    rpgLabel = t("rpg"),
                    megaLabel = t("mega"),
                    nukeLabel = t("nuke"),
                    actionLabel = t(actionKey),
                    detonateLabel = t("detonate"),
                    jumpLabel = t("jump"),
                    skyDropLabel = t("skydrop"),
                    enterCarLabel = t("enter_car"),
                    compact = compact,
                    onMoveVector = onMoveVector,
                    onSelectExplosive = onSelectExplosive,
                    onFire = onFireExplosive,
                    onDetonateC4 = onDetonateC4,
                    onJump = onJump,
                    onSkyDrop = onSkyDrop,
                    onEnterCar = onToggleEnterExit
                )
            } else {
                TouchControlsOverlay(
                    gasLabel = t("gas"),
                    revLabel = t("rev"),
                    nitroLabel = t("nitro"),
                    exitLabel = t("exit_car"),
                    skyDropLabel = t("skydrop"),
                    airstrikeLabel = t("airstrike"),
                    detonateLabel = t("detonate"),
                    plantedC4Count = hud.plantedC4Count,
                    compact = compact,
                    onSteerChange = onSteerChange,
                    onGasChange = onGasChange,
                    onRevChange = onRevChange,
                    onNitroChange = onNitroChange,
                    onExitCar = onToggleEnterExit,
                    onSkyDrop = onSkyDrop,
                    onCallNuke = onCallNuke,
                    onDetonateC4 = onDetonateC4
                )
            }
        }
    }
}

@Composable
private fun StatusBarRow(label: String, fraction: Float, brush: Brush) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = TextMuted, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.width(38.dp), maxLines = 1)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0x26FFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(999.dp))
                    .background(brush)
            )
        }
    }
}
