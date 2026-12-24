package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.ui.components.ModalHeader
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPanelSolid
import com.example.ui.theme.SmashOrange
import com.example.ui.theme.SmashRed
import com.example.ui.theme.SurfaceElevated

@Composable
fun PauseOverlay(
    lang: AppLanguage,
    onResume: () -> Unit,
    onGarage: () -> Unit,
    onRespawnCar: () -> Unit,
    onRebuildCity: () -> Unit,
    onSettings: () -> Unit,
    onExitToMenu: () -> Unit
) {
    BackHandler { onResume() }

    val t = { key: String -> GameStrings.get(lang, key) }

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
                .widthIn(max = 380.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModalHeader(
                    title = t("paused"),
                    closeContentDescription = stringResource(R.string.cd_close_panel),
                    onClose = onResume
                )

                PauseActionBtn(t("resume"), onResume, bg = SmashOrange, tag = "resume_button")
                PauseActionBtn(t("garage"), onGarage)
                PauseActionBtn(t("respawn_car"), onRespawnCar)
                PauseActionBtn(t("rebuild_city"), onRebuildCity)
                PauseActionBtn(t("settings"), onSettings)
                PauseActionBtn(
                    t("main_menu"),
                    onExitToMenu,
                    bg = SmashRed.copy(alpha = 0.24f),
                    border = SmashRed.copy(alpha = 0.6f),
                    textColor = Color(0xFFFF8A80)
                )
            }
        }
    }
}

@Composable
private fun PauseActionBtn(
    text: String,
    onClick: () -> Unit,
    bg: Color = SurfaceElevated,
    border: Color = GlassBorder,
    textColor: Color = Color.White,
    tag: String? = null
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = textColor),
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .let { if (tag != null) it.testTag(tag) else it }
    ) {
        Text(
            text = text,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
}
