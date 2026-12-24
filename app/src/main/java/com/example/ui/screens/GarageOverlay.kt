package com.example.ui.screens

import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AppLanguage
import com.example.game.GameCatalog
import com.example.game.GameStrings
import com.example.game.SaveData
import com.example.game.VehicleUpgrades
import com.example.ui.components.ModalHeader
import com.example.ui.components.StatPill
import com.example.ui.theme.ArmorGreen
import com.example.ui.theme.CoinAmber
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassPanelSolid
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted

@Composable
fun GarageOverlay(
    save: SaveData,
    previewCarId: String,
    onPreviewCar: (String) -> Unit,
    onSelectOrUnlock: (String) -> Unit,
    onSelectColor: (String, String) -> Unit,
    onUpgrade: (String, String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val lang = save.lang
    val t = { key: String -> GameStrings.get(lang, key) }
    val spec = GameCatalog.specById(previewCarId)
    val isUnlocked = save.unlockedCars.contains(spec.id)
    val isEquipped = save.selectedCar == spec.id
    val activeColorHex = save.colors[spec.id] ?: spec.defaultColor
    val upg = save.upgrades[spec.id] ?: VehicleUpgrades()

    // Docked to the bottom so the rotating 3D preview vehicle stays clearly visible above!
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0x30060912),
                    0.48f to Color(0x55060912),
                    1f to Color(0xD8060912)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = GlassPanelSolid,
            border = BorderStroke(1.dp, GlassBorder),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .heightIn(max = 430.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModalHeader(
                    title = t("garage_title"),
                    closeContentDescription = stringResource(R.string.cd_close_panel),
                    onClose = onClose,
                    trailing = {
                        StatPill(Icons.Rounded.MonetizationOn, save.coins.toString(), CoinGold)
                    }
                )

                // Vehicle Selector Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GameCatalog.VEHICLES.forEach { v ->
                        val unlocked = save.unlockedCars.contains(v.id)
                        val selected = v.id == previewCarId
                        val equipped = save.selectedCar == v.id
                        val name = if (lang == AppLanguage.AR) v.nameAr else v.nameEn
                        Surface(
                            onClick = { onPreviewCar(v.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) NitroCyan.copy(alpha = 0.2f) else SurfaceElevated,
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) NitroCyan else GlassBorder
                            ),
                            modifier = Modifier
                                .widthIn(min = 114.dp)
                                .height(54.dp)
                                .testTag("garage_car_${v.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = name,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (unlocked) Icons.Rounded.Check else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (unlocked) ArmorGreen else CoinGold,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = when {
                                            equipped -> t("selected")
                                            unlocked -> t("select")
                                            else -> "${v.price}"
                                        },
                                        color = if (unlocked) ArmorGreen else CoinGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Selected Vehicle Info & Equip/Unlock CTA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (lang == AppLanguage.AR) spec.nameAr else spec.nameEn,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = if (lang == AppLanguage.AR) spec.descAr else spec.descEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }

                    Button(
                        onClick = { onSelectOrUnlock(spec.id) },
                        enabled = !(isUnlocked && isEquipped),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isUnlocked) ArmorGreen else CoinGold,
                            contentColor = Color(0xFF0E1322),
                            disabledContainerColor = SurfaceElevated,
                            disabledContentColor = ArmorGreen
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("garage_action_button")
                    ) {
                        Text(
                            text = when {
                                isUnlocked && isEquipped -> t("selected")
                                isUnlocked -> t("select")
                                else -> "${t("unlock")} (${spec.price})"
                            },
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                    }
                }

                // Paint Color Swatches
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = t("paint_color"),
                        color = TextMuted,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val colorCd = stringResource(R.string.cd_select_color)
                        GameCatalog.CAR_COLORS.forEach { hex ->
                            val active = hex.equals(activeColorHex, ignoreCase = true)
                            val swatchColor = Color(AndroidColor.parseColor(hex))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(if (active) 34.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (active) 2.5.dp else 1.5.dp,
                                        color = if (active) Color.White else Color(0x44FFFFFF),
                                        shape = CircleShape
                                    )
                                    .semantics { contentDescription = "$colorCd $hex" }
                                    .clickable { onSelectColor(spec.id, hex) }
                            ) {}
                        }
                    }
                }

                // Upgrades Grid
                val stats = listOf(
                    Triple("speed", t("upg_speed"), upg.speed),
                    Triple("accel", t("upg_accel"), upg.accel),
                    Triple("handling", t("upg_handling"), upg.handling),
                    Triple("durability", t("upg_durability"), upg.durability),
                    Triple("blastPower", t("upg_blast"), upg.blastPower)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    stats.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (key, label, lvl) ->
                                UpgradeStatCard(
                                    label = label,
                                    level = lvl,
                                    lvlWord = t("lvl"),
                                    maxWord = t("maxed"),
                                    enabled = isUnlocked && lvl < 5,
                                    cost = lvl * 120,
                                    onUpgrade = { onUpgrade(spec.id, key) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeStatCard(
    label: String,
    level: Int,
    lvlWord: String,
    maxWord: String,
    enabled: Boolean,
    cost: Int,
    onUpgrade: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$lvlWord $level/5",
                    color = NitroCyan,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 1..5) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (i <= level) Brush.horizontalGradient(listOf(NitroCyan, ArmorGreen))
                                else Brush.horizontalGradient(listOf(Color(0x28FFFFFF), Color(0x28FFFFFF)))
                            )
                    )
                }
            }
            Surface(
                onClick = onUpgrade,
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                color = if (enabled) NitroCyan.copy(alpha = 0.2f) else Color(0x14FFFFFF),
                border = BorderStroke(
                    1.dp,
                    if (enabled) NitroCyan.copy(alpha = 0.6f) else Color(0x22FFFFFF)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (level >= 5) maxWord else "+ $cost",
                        color = if (level >= 5) CoinAmber else if (enabled) Color.White else TextMuted,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
