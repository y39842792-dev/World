package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.GodPower
import com.example.ui.components.AssetPackLayersDialog
import com.example.ui.components.CountryControlPanel
import com.example.ui.components.GlobalNewsTickerBar
import com.example.ui.components.GodPowersToolbar
import com.example.ui.components.MapLensSelectorBar
import com.example.ui.components.NationsDirectoryDialog
import com.example.ui.components.NewsLogDialog
import com.example.ui.components.PathogenEditorDialog
import com.example.ui.components.ProceduralCountryEmblem
import com.example.ui.components.SandboxMenuDialog
import com.example.ui.components.TopCommandHud
import com.example.ui.components.WorldMapCanvas
import com.example.ui.components.formatGdp
import com.example.ui.components.formatPop
import com.example.ui.theme.CyanTactical
import com.example.ui.theme.EmeraldStrong
import com.example.ui.theme.OceanVoid
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WorldOrderScreen(viewModel: WorldOrderViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val streamerState by viewModel.assetStreamerState.collectAsStateWithLifecycle()
    val isPanelOpen by viewModel.isCountryPanelOpen.collectAsStateWithLifecycle()
    val openOnEditor by viewModel.openPanelOnEditorTab.collectAsStateWithLifecycle()
    val showDirectory by viewModel.showNationsDirectory.collectAsStateWithLifecycle()
    val showNewsLog by viewModel.showNewsLog.collectAsStateWithLifecycle()
    val showMenu by viewModel.showMenu.collectAsStateWithLifecycle()
    val showPathogenEditor by viewModel.showPathogenEditor.collectAsStateWithLifecycle()
    val showAssetPackDialog by viewModel.showAssetPackDialog.collectAsStateWithLifecycle()

    val selectedCountry = state.countryById(state.selectedCountryId) ?: state.countries.firstOrNull()

    BackHandler(enabled = isPanelOpen) {
        viewModel.closeCountryPanel()
    }

    Box(modifier = Modifier.fillMaxSize().background(OceanVoid)) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedTablet = maxWidth >= 780.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Main map + optional side panel row
                Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        TopCommandHud(
                            state = state,
                            onSpeedSelected = viewModel::setGameSpeed,
                            onOpenNationsSearch = { viewModel.openNationsDirectory(true) },
                            onOpenAssetLayers = { viewModel.openAssetPackDialog(true) },
                            onOpenMenu = { viewModel.openMenu(true) }
                        )

                        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            WorldMapCanvas(
                                worldState = state,
                                onCountryTapped = { id ->
                                    viewModel.onMapCountryTapped(id, openPanelFallback = !isExpandedTablet)
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            MapLensSelectorBar(
                                activeLens = state.activeLens,
                                onLensSelected = viewModel::setMapLens,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 4.dp)
                            )

                            // Selected nation quick-open card pill (with HD Procedural Emblem)
                            if (!isExpandedTablet && !isPanelOpen && selectedCountry != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selectedCountry.isExtinct) Color(0xFF23272E).copy(alpha = 0.95f) else SurfaceBase.copy(alpha = 0.94f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selectedCountry.isExtinct) Color(0xFF6B7280) else CyanTactical.copy(alpha = 0.7f)
                                    ),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 10.dp)
                                        .clickable { viewModel.openCountryPanel(selectedCountry.id, editorTab = false) }
                                        .testTag("selected_country_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ProceduralCountryEmblem(country = selectedCountry, size = 34.dp)
                                        Column {
                                            Text(
                                                text = selectedCountry.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (selectedCountry.isExtinct) Color(0xFFB0BEC5) else TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (selectedCountry.isExtinct) {
                                                    "Tierra Deshabitada · $0.0B"
                                                } else {
                                                    "${formatPop(selectedCountry.populationMillions)} · ${formatGdp(selectedCountry.gdpTrillions)}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selectedCountry.isExtinct) TextSecondary else EmeraldStrong,
                                                maxLines = 1
                                            )
                                        }
                                        Spacer(Modifier.width(2.dp))
                                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Abrir panel", tint = CyanTactical, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            // Mobile expandable country panel
                            if (!isExpandedTablet && selectedCountry != null) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = isPanelOpen,
                                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .fillMaxHeight(0.75f)
                                ) {
                                    CountryControlPanel(
                                        worldState = state,
                                        country = selectedCountry,
                                        startOnEditorTab = openOnEditor,
                                        onClose = viewModel::closeCountryPanel,
                                        onEditCountry = viewModel::editCountryDirectly,
                                        onApplySinglePower = viewModel::applyPowerToCountry,
                                        onToggleBorders = viewModel::toggleCountryBorders,
                                        onDeclareWar = viewModel::declareWar,
                                        onNegotiatePeace = viewModel::negotiatePeace,
                                        onAnnexCountry = viewModel::annexCountry,
                                        onSignTrade = viewModel::signTradeTreaty,
                                        onTriggerMigration = viewModel::triggerMassMigration
                                    )
                                }
                            }
                        }
                    }

                    // Tablet persistent right pane
                    if (isExpandedTablet && selectedCountry != null) {
                        CountryControlPanel(
                            worldState = state,
                            country = selectedCountry,
                            startOnEditorTab = openOnEditor,
                            onClose = null,
                            onEditCountry = viewModel::editCountryDirectly,
                            onApplySinglePower = viewModel::applyPowerToCountry,
                            onToggleBorders = viewModel::toggleCountryBorders,
                            onDeclareWar = viewModel::declareWar,
                            onNegotiatePeace = viewModel::negotiatePeace,
                            onAnnexCountry = viewModel::annexCountry,
                            onSignTrade = viewModel::signTradeTreaty,
                            onTriggerMigration = viewModel::triggerMassMigration,
                            modifier = Modifier
                                .width(380.dp)
                                .fillMaxHeight()
                                .padding(top = 4.dp, end = 4.dp)
                        )
                    }
                }

                // Bottom omnipotent God-Powers toolbar (Ver + Clima, Vida, Política, Eco/Tech, Divino)
                GodPowersToolbar(
                    activeCategory = state.activeCategory,
                    activePower = state.activePower,
                    globalScope = state.globalScope,
                    onCategorySelected = viewModel::selectCategory,
                    onPowerSelected = viewModel::selectPower,
                    onToggleGlobalScope = viewModel::toggleGlobalScope,
                    onTriggerGlobalNow = viewModel::triggerGlobalPowerImmediately
                )

                // Slim real-time global news ticker
                GlobalNewsTickerBar(
                    newsLog = state.newsLog,
                    onClick = { viewModel.openNewsLog(true) }
                )
            }
        }

        if (showDirectory) {
            NationsDirectoryDialog(
                countries = state.countries,
                onDismiss = { viewModel.openNationsDirectory(false) },
                onSelectCountry = { id -> viewModel.openCountryPanel(id, editorTab = false) }
            )
        }

        if (showNewsLog) {
            NewsLogDialog(
                newsLog = state.newsLog,
                onDismiss = { viewModel.openNewsLog(false) }
            )
        }

        if (showMenu) {
            SandboxMenuDialog(
                state = state,
                onDismiss = { viewModel.openMenu(false) },
                onSaveNow = viewModel::forceSaveNow,
                onGlobalUtopia = { viewModel.triggerGlobalPowerImmediately(GodPower.GOLDEN_UTOPIA) },
                onGlobalApocalypse = { viewModel.triggerGlobalPowerImmediately(GodPower.DOOMSDAY) },
                onResetWorld = viewModel::resetWorld2026
            )
        }

        if (showPathogenEditor) {
            PathogenEditorDialog(
                initial = state.activePathogen,
                targetName = selectedCountry?.displayName ?: "Todo el planeta",
                onDismiss = { viewModel.openPathogenEditor(false) },
                onLaunch = { pathogen, global -> viewModel.launchCustomPathogen(pathogen, global) }
            )
        }

        if (showAssetPackDialog) {
            AssetPackLayersDialog(
                streamerState = streamerState,
                layerSettings = state.layerSettings,
                globalStatusLabel = state.globalStatus.label,
                ashIndex = state.ashIndex,
                solarStormDays = state.solarStormDays,
                onUpdateLayers = viewModel::updateLayerSettings,
                onDismiss = { viewModel.openAssetPackDialog(false) }
            )
        }
    }
}
