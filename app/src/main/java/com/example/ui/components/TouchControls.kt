package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FlightLand
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ExplosiveType
import com.example.ui.theme.ArmorGreen
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.NitroBlue
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.SmashOrange
import com.example.ui.theme.SmashRed
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Always-LTR landscape driving controls: steering + Exit/SkyDrop/NukeDrop (left), Nitro/Gas/Rev (right).
 */
@Composable
fun TouchControlsOverlay(
    gasLabel: String,
    revLabel: String,
    nitroLabel: String,
    exitLabel: String,
    skyDropLabel: String,
    airstrikeLabel: String,
    detonateLabel: String,
    plantedC4Count: Int,
    compact: Boolean,
    onSteerChange: (Float) -> Unit,
    onGasChange: (Boolean) -> Unit,
    onRevChange: (Boolean) -> Unit,
    onNitroChange: (Boolean) -> Unit,
    onExitCar: () -> Unit,
    onSkyDrop: () -> Unit,
    onCallNuke: () -> Unit,
    onDetonateC4: () -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val joySize = if (compact) 114.dp else 134.dp
        val knobSize = if (compact) 48.dp else 56.dp
        val nitroSize = if (compact) 62.dp else 72.dp
        val gasW = if (compact) 66.dp else 74.dp
        val gasH = if (compact) 82.dp else 94.dp
        val revH = if (compact) 72.dp else 82.dp

        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActionChipButton(
                        icon = Icons.Rounded.Logout,
                        label = exitLabel,
                        accent = CoinGold,
                        onClick = onExitCar,
                        tag = "exit_car_button"
                    )
                    ActionChipButton(
                        icon = Icons.Rounded.FlightLand,
                        label = skyDropLabel,
                        accent = NitroCyan,
                        onClick = onSkyDrop,
                        tag = "skydrop_button"
                    )
                    ActionChipButton(
                        icon = Icons.Rounded.Warning,
                        label = airstrikeLabel,
                        accent = SmashRed,
                        onClick = onCallNuke,
                        tag = "nuke_drop_button"
                    )
                    if (plantedC4Count > 0) {
                        Surface(
                            onClick = onDetonateC4,
                            shape = RoundedCornerShape(12.dp),
                            color = SmashRed.copy(alpha = 0.9f),
                            border = BorderStroke(1.5.dp, CoinGold),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("drive_detonate_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Whatshot, contentDescription = detonateLabel, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("$detonateLabel ($plantedC4Count)", color = Color.White, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 11.sp)
                            }
                        }
                    }
                }

                VirtualJoystick(
                    size = joySize,
                    knobSize = knobSize,
                    onVectorChange = { x, _ -> onSteerChange(x) }
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HoldCircleButton(
                    size = nitroSize,
                    label = nitroLabel,
                    icon = Icons.Rounded.LocalFireDepartment,
                    tag = "nitro_button",
                    onPressedChange = onNitroChange
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    HoldPedalButton(
                        width = gasW,
                        height = revH,
                        label = revLabel,
                        icon = Icons.Rounded.ArrowDownward,
                        accent = SmashRed,
                        tag = "reverse_button",
                        onPressedChange = onRevChange
                    )
                    HoldPedalButton(
                        width = gasW,
                        height = gasH,
                        label = gasLabel,
                        icon = Icons.Rounded.ArrowUpward,
                        accent = ArmorGreen,
                        tag = "gas_button",
                        onPressedChange = onGasChange
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionChipButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = GlassPanel,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
        modifier = Modifier
            .height(48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            Text(label, color = Color.White, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
        }
    }
}

/** Transparent drag-to-look layer placed behind on-foot buttons. */
@Composable
fun LookSwipeLayer(
    onLookDelta: (dxNorm: Float, dyNorm: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val id = down.id
                    var lastPos = down.position
                    val scale = size.height.coerceAtLeast(320).toFloat()
                    do {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == id }
                        if (ch == null || !ch.pressed || ch.isConsumed) break
                        val delta = ch.position - lastPos
                        lastPos = ch.position
                        if (delta.x != 0f || delta.y != 0f) {
                            onLookDelta(delta.x / scale, delta.y / scale)
                        }
                        ch.consume()
                    } while (true)
                }
            }
    )
}

/**
 * Always-LTR landscape on-foot FPS controls with 5-weapon explosive bar (C4 | GREN | RPG | MEGA | NUKE).
 */
@Composable
fun OnFootControlsOverlay(
    selectedExplosive: ExplosiveType,
    plantedC4Count: Int,
    canEnterCar: Boolean,
    distToCarMeters: Int,
    c4Label: String,
    grenadeLabel: String,
    rpgLabel: String,
    megaLabel: String,
    nukeLabel: String,
    actionLabel: String,
    detonateLabel: String,
    jumpLabel: String,
    skyDropLabel: String,
    enterCarLabel: String,
    compact: Boolean,
    onMoveVector: (x: Float, y: Float) -> Unit,
    onSelectExplosive: (ExplosiveType) -> Unit,
    onFire: () -> Unit,
    onDetonateC4: () -> Unit,
    onJump: () -> Unit,
    onSkyDrop: () -> Unit,
    onEnterCar: () -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val joySize = if (compact) 110.dp else 132.dp
        val knobSize = if (compact) 48.dp else 56.dp
        val fireSize = if (compact) 72.dp else 84.dp

        BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
            val narrow = maxWidth < 600.dp

            // Left: Enter car + Sky-Drop + 2D Movement Joystick
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = { if (canEnterCar) onEnterCar() },
                        shape = RoundedCornerShape(12.dp),
                        color = if (canEnterCar) ArmorGreen.copy(alpha = 0.88f) else GlassPanel,
                        border = BorderStroke(1.5.dp, if (canEnterCar) Color.White else GlassBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("enter_car_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DirectionsCar,
                                contentDescription = enterCarLabel,
                                tint = if (canEnterCar) Color(0xFF0E1322) else NitroCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (canEnterCar) enterCarLabel else "${distToCarMeters}m",
                                color = if (canEnterCar) Color(0xFF0E1322) else Color.White,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp
                            )
                        }
                    }

                    ActionChipButton(
                        icon = Icons.Rounded.FlightLand,
                        label = skyDropLabel,
                        accent = NitroCyan,
                        onClick = onSkyDrop,
                        tag = "foot_skydrop_button"
                    )
                }

                VirtualJoystick(
                    size = joySize,
                    knobSize = knobSize,
                    onVectorChange = onMoveVector
                )
            }

            // Center: Full 5-weapon Explosive Picker
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (narrow) joySize + 68.dp else 2.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                WeaponTabChip(c4Label, Icons.Rounded.Sensors, selectedExplosive == ExplosiveType.C4, NitroCyan, { onSelectExplosive(ExplosiveType.C4) }, "weapon_c4")
                WeaponTabChip(grenadeLabel, Icons.Rounded.Bolt, selectedExplosive == ExplosiveType.GRENADE, ArmorGreen, { onSelectExplosive(ExplosiveType.GRENADE) }, "weapon_grenade")
                WeaponTabChip(rpgLabel, Icons.Rounded.RocketLaunch, selectedExplosive == ExplosiveType.RPG, SmashOrange, { onSelectExplosive(ExplosiveType.RPG) }, "weapon_rpg")
                WeaponTabChip(megaLabel, Icons.Rounded.Whatshot, selectedExplosive == ExplosiveType.MEGA, Color(0xFFFF9100), { onSelectExplosive(ExplosiveType.MEGA) }, "weapon_mega")
                WeaponTabChip(nukeLabel, Icons.Rounded.Public, selectedExplosive == ExplosiveType.NUKE, Color(0xFFFFD600), { onSelectExplosive(ExplosiveType.NUKE) }, "weapon_nuke")
            }

            // Right: Detonate C4 (if planted) + Jump + Fire
            Column(
                modifier = Modifier.align(Alignment.BottomEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (plantedC4Count > 0) {
                    Surface(
                        onClick = onDetonateC4,
                        shape = RoundedCornerShape(12.dp),
                        color = SmashRed.copy(alpha = 0.94f),
                        border = BorderStroke(2.dp, CoinGold),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("detonate_c4_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Whatshot, contentDescription = detonateLabel, tint = CoinGold, modifier = Modifier.size(18.dp))
                            Text("$detonateLabel ($plantedC4Count)", color = Color.White, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 12.sp)
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onJump,
                        shape = CircleShape,
                        color = GlassPanel,
                        border = BorderStroke(1.5.dp, Color(0x55FFFFFF)),
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("jump_button")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = jumpLabel, tint = Color.White, modifier = Modifier.size(20.dp))
                            Text(jumpLabel, color = Color.White, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                        }
                    }

                    val isNuke = selectedExplosive == ExplosiveType.NUKE
                    val isMega = selectedExplosive == ExplosiveType.MEGA
                    Surface(
                        onClick = onFire,
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(2.5.dp, if (isNuke) Color(0xFFFFD600) else CoinGold),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .size(fireSize)
                            .testTag("fire_explosive_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        when {
                                            isNuke -> listOf(Color(0xFFFFD600), Color(0xFFD50000))
                                            isMega -> listOf(Color(0xFFFFAB00), Color(0xFFDD2C00))
                                            else -> listOf(SmashOrange, SmashRed)
                                        }
                                    ),
                                    CircleShape
                                )
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = when (selectedExplosive) {
                                        ExplosiveType.C4 -> Icons.Rounded.Sensors
                                        ExplosiveType.GRENADE -> Icons.Rounded.Bolt
                                        ExplosiveType.RPG -> Icons.Rounded.RocketLaunch
                                        ExplosiveType.MEGA -> Icons.Rounded.Whatshot
                                        ExplosiveType.NUKE -> Icons.Rounded.Warning
                                    },
                                    contentDescription = actionLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(actionLabel, color = Color.White, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponTabChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    activeAccent: Color,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (active) activeAccent.copy(alpha = 0.88f) else GlassPanel,
        border = BorderStroke(1.5.dp, if (active) Color.White else GlassBorder),
        modifier = Modifier
            .height(48.dp)
            .width(56.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = if (active && activeAccent == Color(0xFFFFD600)) Color(0xFF0E1322) else Color.White, modifier = Modifier.size(16.dp))
            Text(
                label,
                color = if (active && activeAccent == Color(0xFFFFD600)) Color(0xFF0E1322) else Color.White,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VirtualJoystick(
    size: Dp,
    knobSize: Dp,
    onVectorChange: (Float, Float) -> Unit
) {
    val density = LocalDensity.current
    val maxRadiusPx = with(density) { (size * 0.36f).toPx() }
    val centerPx = with(density) { (size / 2f).toPx() }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val joyCd = stringResource(R.string.cd_joystick)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.radialGradient(colors = listOf(Color(0x24FFFFFF), Color(0x880C101C))))
            .border(2.dp, Color(0x45FFFFFF), CircleShape)
            .testTag("steering_joystick")
            .semantics { contentDescription = joyCd }
            .pointerInput(maxRadiusPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    down.consume()

                    fun update(pos: Offset) {
                        var dx = pos.x - centerPx
                        var dy = pos.y - centerPx
                        val dist = hypot(dx, dy)
                        if (dist > maxRadiusPx) {
                            dx = (dx / dist) * maxRadiusPx
                            dy = (dy / dist) * maxRadiusPx
                        }
                        knobOffset = Offset(dx, dy)
                        onVectorChange((dx / maxRadiusPx).coerceIn(-1f, 1f), (dy / maxRadiusPx).coerceIn(-1f, 1f))
                    }

                    update(down.position)
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId }
                        if (change != null && change.pressed) {
                            update(change.position)
                            change.consume()
                        } else break
                    } while (true)

                    knobOffset = Offset.Zero
                    onVectorChange(0f, 0f)
                }
            }
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(knobSize)
                .clip(CircleShape)
                .background(Brush.radialGradient(colors = listOf(Color.White, Color(0xFF90A4AE))))
                .border(2.dp, Color(0xCCFFFFFF), CircleShape)
        )
    }
}

@Composable
private fun HoldCircleButton(
    size: Dp,
    label: String,
    icon: ImageVector,
    tag: String,
    onPressedChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(stiffness = 700f), label = "nitroScale")

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    if (pressed) listOf(NitroCyan, NitroBlue)
                    else listOf(NitroCyan.copy(alpha = 0.6f), NitroBlue.copy(alpha = 0.85f))
                )
            )
            .border(2.dp, NitroCyan, CircleShape)
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val id = down.id
                    down.consume()
                    pressed = true
                    onPressedChange(true)
                    do {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == id }
                        if (ch == null || !ch.pressed) break
                        ch.consume()
                    } while (true)
                    pressed = false
                    onPressedChange(false)
                }
            }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
            Text(label, color = Color.White, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
private fun HoldPedalButton(
    width: Dp,
    height: Dp,
    label: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onPressedChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.93f else 1f, spring(stiffness = 700f), label = "pedalScale")

    Surface(
        modifier = Modifier
            .size(width, height)
            .scale(scale)
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val id = down.id
                    down.consume()
                    pressed = true
                    onPressedChange(true)
                    do {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == id }
                        if (ch == null || !ch.pressed) break
                        ch.consume()
                    } while (true)
                    pressed = false
                    onPressedChange(false)
                }
            },
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(2.dp, accent.copy(alpha = if (pressed) 1f else 0.72f)),
        shadowElevation = 6.dp
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.background(
                Brush.verticalGradient(
                    if (pressed) listOf(accent.copy(alpha = 0.65f), GlassPanel)
                    else listOf(accent.copy(alpha = 0.28f), GlassPanel)
                )
            )
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(26.dp))
                Text(label, color = Color.White, fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}
