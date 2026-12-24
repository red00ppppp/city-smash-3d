package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AppLanguage
import com.example.game.GameStrings
import com.example.game.LightingMode
import com.example.game.SaveData
import com.example.ui.components.GlassIconButton
import com.example.ui.components.StatPill
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.SmashOrange
import com.example.ui.theme.SmashOrangeBright
import com.example.ui.theme.TextMuted

@Composable
fun MainMenuOverlay(
    save: SaveData,
    onPlay: () -> Unit,
    onGarage: () -> Unit,
    onMissions: () -> Unit,
    onSettings: () -> Unit,
    onToggleDayNight: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val lang = save.lang
    val t = { key: String -> GameStrings.get(lang, key) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xB8060912),
                    0.46f to Color(0x20060912),
                    1f to Color(0xDF060912)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill(Icons.Rounded.MonetizationOn, save.coins.toString(), CoinGold)
                    StatPill(Icons.Rounded.EmojiEvents, save.bestScore.toString(), NitroCyan)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(
                        icon = if (save.lighting == LightingMode.NIGHT) Icons.Rounded.NightlightRound else Icons.Rounded.LightMode,
                        contentDescription = stringResource(R.string.cd_toggle_day_night),
                        onClick = onToggleDayNight,
                        tint = if (save.lighting == LightingMode.NIGHT) NitroCyan else CoinGold,
                        modifier = Modifier.testTag("menu_daynight_button")
                    )
                    Surface(
                        onClick = onToggleLanguage,
                        shape = RoundedCornerShape(12.dp),
                        color = GlassPanel,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("menu_lang_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = if (lang == AppLanguage.AR) "English" else "العربية",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // Title floating above live 3D rotating showcase car
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "CITY SMASH 3D",
                    style = TextStyle(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 42.sp,
                        letterSpacing = 2.sp,
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White, CoinGold, SmashOrange)
                        )
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = t("subtitle"),
                    color = NitroCyan,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Bottom action panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onPlay,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("play_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(listOf(SmashOrangeBright, SmashOrange)),
                                RoundedCornerShape(18.dp)
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                            Text(
                                text = t("play_now"),
                                color = Color.White,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MenuTileButton(
                        icon = Icons.Rounded.DirectionsCar,
                        label = t("garage"),
                        onClick = onGarage,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_garage_button")
                    )
                    MenuTileButton(
                        icon = Icons.Rounded.Flag,
                        label = t("missions"),
                        onClick = onMissions,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_missions_button")
                    )
                    MenuTileButton(
                        icon = Icons.Rounded.Settings,
                        label = t("settings"),
                        onClick = onSettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_settings_button")
                    )
                }

                Text(
                    text = t("controls_hint"),
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun MenuTileButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(14.dp),
        color = GlassPanel,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }
    }
}
