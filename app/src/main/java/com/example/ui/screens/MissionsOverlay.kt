package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameStrings
import com.example.game.SaveData
import com.example.ui.components.ModalHeader
import com.example.ui.theme.ArmorGreen
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPanelSolid
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import kotlinx.coroutines.delay

@Composable
fun MissionsOverlay(
    save: SaveData,
    onClaimMission: (Int) -> Unit,
    onClaimBonus: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val lang = save.lang
    val t = { key: String -> GameStrings.get(lang, key) }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val remSec = ((save.bonusReadyAtMs - nowMs) / 1000L).coerceAtLeast(0L)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBC060912))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = GlassPanelSolid,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModalHeader(
                    title = t("missions_title"),
                    closeContentDescription = stringResource(R.string.cd_close_panel),
                    onClose = onClose
                )

                // Timed Bonus Reward Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CoinGold.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = CoinGold)
                            Column {
                                Text(
                                    text = t("bonus_chest"),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (remSec == 0L) t("bonus_ready") else "${t("wait_sec")} ${remSec}s",
                                    color = if (remSec == 0L) CoinGold else TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Button(
                            onClick = onClaimBonus,
                            enabled = remSec == 0L,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoinGold,
                                contentColor = Color(0xFF0E1322)
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("claim_bonus_button")
                        ) {
                            Text(t("claim"), fontFamily = DisplayFontFamily, fontWeight = FontWeight.Black)
                        }
                    }
                }

                // Active Missions
                save.missions.forEachIndexed { idx, m ->
                    val done = m.progress >= m.target
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, if (done) ArmorGreen else GlassBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = GameStrings.missionLabel(lang, m),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                LinearProgressIndicator(
                                    progress = { (m.progress.toFloat() / m.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    color = if (done) ArmorGreen else NitroCyan,
                                    trackColor = Color(0x28FFFFFF),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Text(
                                    text = "+${m.reward}",
                                    color = CoinGold,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            Button(
                                onClick = { onClaimMission(idx) },
                                enabled = done,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CoinGold,
                                    contentColor = Color(0xFF0E1322)
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(t("claim"), fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
