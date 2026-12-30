package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GameSpeed
import com.example.model.GlobalStatus
import com.example.model.MapLens
import com.example.model.NewsCategory
import com.example.model.NewsItem
import com.example.model.WorldState
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanTactical
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldStrong
import com.example.ui.theme.RedContainer
import com.example.ui.theme.RedCrisis
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TopCommandHud(
    state: WorldState,
    onSpeedSelected: (GameSpeed) -> Unit,
    onOpenNationsSearch: () -> Unit,
    onOpenAssetLayers: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tempColor = when {
        state.globalTempC < 5f -> Color(0xFF80D8FF)
        state.globalTempC > 30f -> RedCrisis
        state.globalTempC > 22f -> AmberAlert
        else -> EmeraldStrong
    }
    val statusColor = when (state.globalStatus) {
        GlobalStatus.PAZ -> EmeraldStrong
        GlobalStatus.TENSION -> AmberAlert
        GlobalStatus.GUERRA_MUNDIAL -> RedCrisis
        GlobalStatus.EXTINCION -> Color(0xFFE040FB)
    }
    val statusBg = when (state.globalStatus) {
        GlobalStatus.PAZ -> EmeraldContainer
        GlobalStatus.TENSION -> AmberContainer
        GlobalStatus.GUERRA_MUNDIAL -> RedContainer
        GlobalStatus.EXTINCION -> Color(0xFF3A1244)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = SurfaceBase.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, SurfaceBorder),
        tonalElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
            // Row 1: Date, World Pop, Real Temp °C, Layers/1GB Pack, Search 195 nations, Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = state.currentDate.formatShort(),
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanTactical,
                        maxLines = 1
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "${String.format("%.2f", state.worldPopulationBillions)}B",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Thermostat, contentDescription = null, tint = tempColor, modifier = Modifier.size(13.dp))
                        Text(
                            text = "${String.format("%.1f", state.globalTempC)}°C",
                            style = MaterialTheme.typography.labelSmall,
                            color = tempColor,
                            maxLines = 1
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenAssetLayers,
                        modifier = Modifier.testTag("btn_asset_layers")
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = "Capas HD y Paquete 1 GB", tint = EmeraldStrong, modifier = Modifier.size(19.dp))
                    }
                    IconButton(
                        onClick = onOpenNationsSearch,
                        modifier = Modifier.testTag("btn_nations_search")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Buscar entre 195 países", tint = CyanTactical, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = onOpenMenu,
                        modifier = Modifier.testTag("btn_game_menu")
                    ) {
                        Icon(Icons.Rounded.Menu, contentDescription = stringResource(R.string.cd_game_menu), tint = TextPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Row 2: World GDP + Global Status + Extinct/War counters + Full Speed Controls (||, 1x, 2x, 5x, 10x)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "$${String.format("%.1f", state.worldGdpTrillions)}T",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldStrong,
                        maxLines = 1
                    )
                    Surface(shape = RoundedCornerShape(5.dp), color = statusBg) {
                        Text(
                            text = state.globalStatus.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                    if (state.extinctCount > 0) {
                        Text(
                            text = "${state.extinctCount}✝",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB0BEC5),
                            maxLines = 1
                        )
                    } else if (state.conflicts.isNotEmpty()) {
                        Text(
                            text = "${state.conflicts.size}⚔",
                            style = MaterialTheme.typography.labelSmall,
                            color = RedCrisis,
                            maxLines = 1
                        )
                    }
                }

                // Speed controls: ||, 1x, 2x, 5x, 10x
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SpeedButton(GameSpeed.PAUSE, state.gameSpeed == GameSpeed.PAUSE, stringResource(R.string.cd_pause), icon = Icons.Rounded.Pause) {
                        onSpeedSelected(GameSpeed.PAUSE)
                    }
                    SpeedButton(GameSpeed.NORMAL, state.gameSpeed == GameSpeed.NORMAL, stringResource(R.string.cd_play_1x), icon = Icons.Rounded.PlayArrow) {
                        onSpeedSelected(GameSpeed.NORMAL)
                    }
                    SpeedButton(GameSpeed.FAST, state.gameSpeed == GameSpeed.FAST, "Velocidad 2x", label = "2x") {
                        onSpeedSelected(GameSpeed.FAST)
                    }
                    SpeedButton(GameSpeed.ULTRA_5X, state.gameSpeed == GameSpeed.ULTRA_5X, "Velocidad 5x", label = "5x") {
                        onSpeedSelected(GameSpeed.ULTRA_5X)
                    }
                    SpeedButton(GameSpeed.HYPER_10X, state.gameSpeed == GameSpeed.HYPER_10X, "Velocidad 10x", label = "10x") {
                        onSpeedSelected(GameSpeed.HYPER_10X)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedButton(
    speed: GameSpeed,
    active: Boolean,
    contentDesc: String,
    icon: ImageVector? = null,
    label: String? = null,
    onClick: () -> Unit
) {
    val bg = if (active) CyanContainer else Color.Transparent
    val border = if (active) CyanTactical else SurfaceBorder.copy(alpha = 0.6f)
    val tint = if (active) CyanTactical else TextSecondary

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(30.dp)
            .width(34.dp)
            .clickable(onClick = onClick)
            .testTag("speed_${speed.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.height(28.dp).width(32.dp),
            shape = RoundedCornerShape(7.dp),
            color = bg,
            border = BorderStroke(1.dp, border)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (icon != null) {
                    Icon(icon, contentDescription = contentDesc, tint = tint, modifier = Modifier.size(15.dp))
                } else if (label != null) {
                    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = tint, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun MapLensSelectorBar(
    activeLens: MapLens,
    onLensSelected: (MapLens) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MapLens.entries.forEach { lens ->
            val selected = lens == activeLens
            val icon = when (lens) {
                MapLens.POLITICAL -> Icons.Rounded.Public
                MapLens.DIPLOMATIC -> Icons.Rounded.Handshake
                MapLens.ECONOMIC -> Icons.Rounded.ShowChart
                MapLens.STABILITY -> Icons.Rounded.GppMaybe
                MapLens.ENVIRONMENTAL -> Icons.Rounded.Eco
                MapLens.TECH -> Icons.Rounded.Memory
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onLensSelected(lens) }
                    .testTag("lens_${lens.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) CyanContainer.copy(alpha = 0.96f) else SurfaceBase.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, if (selected) CyanTactical else SurfaceBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(icon, contentDescription = lens.label, tint = if (selected) CyanTactical else TextSecondary, modifier = Modifier.size(13.dp))
                        Text(lens.shortLabel, style = MaterialTheme.typography.labelSmall, color = if (selected) TextPrimary else TextSecondary, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun GlobalNewsTickerBar(
    newsLog: List<NewsItem>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latest = newsLog.firstOrNull()
    val tickerText = newsLog.take(8).joinToString(separator = "   ◆   ") {
        "${it.category.label}: ${it.message}"
    }.ifEmpty { "SANDBOX: 195 países en tiempo real." }

    val badgeColor = when (latest?.category) {
        NewsCategory.CONFLICT -> RedCrisis
        NewsCategory.ECONOMY -> EmeraldStrong
        NewsCategory.NATURE -> AmberAlert
        NewsCategory.DIVINE -> Color(0xFFFFD740)
        else -> CyanTactical
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("news_ticker_bar"),
        color = SurfaceBase.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, SurfaceBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = badgeColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Rounded.Newspaper, contentDescription = stringResource(R.string.cd_news_ticker), tint = badgeColor, modifier = Modifier.size(11.dp))
                    Text(latest?.category?.label ?: "LIVE", style = MaterialTheme.typography.labelSmall, color = badgeColor, maxLines = 1)
                }
            }
            Text(
                text = tickerText,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .basicMarquee(iterations = Int.MAX_VALUE)
            )
        }
    }
}
