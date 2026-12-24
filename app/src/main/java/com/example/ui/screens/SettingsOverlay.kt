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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AppLanguage
import com.example.game.GameStrings
import com.example.game.GraphicsQuality
import com.example.game.LightingMode
import com.example.game.SaveData
import com.example.ui.components.ModalHeader
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPanelSolid
import com.example.ui.theme.SmashOrange
import com.example.ui.theme.SmashRed
import com.example.ui.theme.SurfaceElevated

@Composable
fun SettingsOverlay(
    save: SaveData,
    resetConfirmPending: Boolean,
    onLanguage: (AppLanguage) -> Unit,
    onLighting: (LightingMode) -> Unit,
    onQuality: (GraphicsQuality) -> Unit,
    onSound: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val t = { key: String -> GameStrings.get(save.lang, key) }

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
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModalHeader(
                    title = t("settings_title"),
                    closeContentDescription = stringResource(R.string.cd_close_panel),
                    onClose = onClose
                )

                SettingsRow(
                    title = t("language"),
                    options = listOf(
                        Triple("English", save.lang == AppLanguage.EN) { onLanguage(AppLanguage.EN) },
                        Triple("العربية", save.lang == AppLanguage.AR) { onLanguage(AppLanguage.AR) }
                    )
                )

                SettingsRow(
                    title = t("lighting"),
                    options = listOf(
                        Triple(t("day"), save.lighting == LightingMode.DAY) { onLighting(LightingMode.DAY) },
                        Triple(t("night"), save.lighting == LightingMode.NIGHT) { onLighting(LightingMode.NIGHT) },
                        Triple(t("auto"), save.lighting == LightingMode.AUTO) { onLighting(LightingMode.AUTO) }
                    )
                )

                SettingsRow(
                    title = t("graphics"),
                    options = listOf(
                        Triple(t("low"), save.quality == GraphicsQuality.LOW) { onQuality(GraphicsQuality.LOW) },
                        Triple(t("med"), save.quality == GraphicsQuality.MED) { onQuality(GraphicsQuality.MED) },
                        Triple(t("high"), save.quality == GraphicsQuality.HIGH) { onQuality(GraphicsQuality.HIGH) }
                    )
                )

                SettingsRow(
                    title = t("sound_fx"),
                    options = listOf(
                        Triple(t("on"), save.soundEnabled) { onSound(true) },
                        Triple(t("off"), !save.soundEnabled) { onSound(false) }
                    )
                )

                Button(
                    onClick = onResetProgress,
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SmashRed.copy(alpha = if (resetConfirmPending) 0.55f else 0.22f),
                        contentColor = Color(0xFFFF8A80)
                    ),
                    border = BorderStroke(1.dp, SmashRed.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("reset_progress_button")
                ) {
                    Text(
                        text = if (resetConfirmPending) t("confirm_reset") else t("reset_progress"),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    options: List<Triple<String, Boolean, () -> Unit>>
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { (label, active, onClick) ->
                    Surface(
                        onClick = onClick,
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) SmashOrange else Color(0x18FFFFFF),
                        border = BorderStroke(1.dp, if (active) SmashOrange else GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
