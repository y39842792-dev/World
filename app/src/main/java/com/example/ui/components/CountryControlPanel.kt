package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CountryState
import com.example.model.GodPower
import com.example.model.GovernmentType
import com.example.model.TreatyType
import com.example.model.WorldState
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanTactical
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldStrong
import com.example.ui.theme.OceanVoid
import com.example.ui.theme.RedContainer
import com.example.ui.theme.RedCrisis
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CountryControlPanel(
    worldState: WorldState,
    country: CountryState,
    startOnEditorTab: Boolean,
    onClose: (() -> Unit)?,
    onEditCountry: (String, (CountryState) -> CountryState) -> Unit,
    onApplySinglePower: (String, GodPower) -> Unit,
    onToggleBorders: (String) -> Unit,
    onDeclareWar: (String, String) -> Unit,
    onNegotiatePeace: (String) -> Unit,
    onAnnexCountry: (String, String) -> Unit,
    onSignTrade: (String, String) -> Unit,
    onTriggerMigration: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(if (startOnEditorTab) 1 else 0) }
    LaunchedEffect(startOnEditorTab) {
        if (startOnEditorTab) selectedTab = 1
    }

    val tabs = listOf("En Vivo", "Editor", "Diplom.", "Historial")
    val ownerCountry = worldState.countryById(country.ownerId)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = SurfaceBase,
        border = BorderStroke(1.dp, SurfaceBorder),
        tonalElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProceduralCountryEmblem(country = country, size = 44.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = country.displayName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = if (country.isExtinct) Color(0xFFB0BEC5) else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (country.isExtinct) {
                                "Sin población · Sin gobierno · Radiación ${country.radiationLevel.toInt()}%"
                            } else {
                                "${country.capital} · ${country.techEraLabel} · ${String.format("%.1f", country.effectiveTempC(worldState.globalTempC))}°C" +
                                    if (country.ownerId != country.id && ownerCountry != null) " · Bajo ${ownerCountry.name}" else ""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onClose != null) {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("country_panel_close")) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = TextSecondary)
                    }
                }
            }

            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = SurfaceBase,
                contentColor = CyanTactical,
                divider = { HorizontalDivider(color = SurfaceBorder) }
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selectedTab == idx) CyanTactical else TextSecondary,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("country_tab_$idx")
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                when (selectedTab) {
                    0 -> LiveStatsTab(
                        country = country,
                        globalTempC = worldState.globalTempC,
                        onQuickPower = { p -> onApplySinglePower(country.id, p) },
                        onToggleBorders = { onToggleBorders(country.id) },
                        onTriggerMigration = { onTriggerMigration(country.id) }
                    )
                    1 -> DivineEditorTab(
                        country = country,
                        onEdit = { fn -> onEditCountry(country.id, fn) },
                        onMeteor = { onApplySinglePower(country.id, GodPower.METEOR_STRIKE) },
                        onReset = { onApplySinglePower(country.id, GodPower.RESTORE_TERRITORY) },
                        onUtopia = { onApplySinglePower(country.id, GodPower.GOLDEN_UTOPIA) }
                    )
                    2 -> SandboxDiplomacyTab(
                        worldState = worldState,
                        country = country,
                        onDeclareWar = { target -> onDeclareWar(country.id, target) },
                        onNegotiatePeace = onNegotiatePeace,
                        onAnnex = { target -> onAnnexCountry(country.id, target) },
                        onTrade = { target -> onSignTrade(country.id, target) }
                    )
                    3 -> HistoryTab(country = country)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveStatsTab(
    country: CountryState,
    globalTempC: Float,
    onQuickPower: (GodPower) -> Unit,
    onToggleBorders: () -> Unit,
    onTriggerMigration: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (country.isExtinct) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF23272E),
                border = BorderStroke(1.dp, Color(0xFF6B7280))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("TIERRA DESHABITADA", style = MaterialTheme.typography.labelLarge, color = Color(0xFFB0BEC5))
                    Text(
                        "Toda la población de ${country.originalName} ha desaparecido. El PIB es $0.0B, las luces nocturnas están apagadas y los scripts políticos/revoluciones están bloqueados.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        "Radiación: ${country.radiationLevel.toInt()}% · Cráteres: ${country.craterCount} · Temp local: ${String.format("%.1f", country.effectiveTempC(globalTempC))}°C",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberAlert
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { onQuickPower(GodPower.RESTORE_TERRITORY) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldStrong, contentColor = OceanVoid),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Restore, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Repoblar / Restaurar 2026")
                    }
                }
            }
            return@Column
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BadgePill(country.government.label, CyanTactical, CyanContainer)
            if (country.bordersClosed) BadgePill("Fronteras Cerradas", AmberAlert, AmberContainer)
            if (country.hasSpaceProgram) BadgePill("Arca Espacial (${formatPop(country.spaceEvacuatedMillions)} evac.)", Color(0xFF80D8FF), Color(0xFF0E2C47))
            if (country.isBlessed) BadgePill("Bendecido / Inmune", Color(0xFFFFE57F), AmberContainer)
            if (country.hasPandemic) BadgePill("Infectados ${country.infectedPct.toInt()}%", RedCrisis, RedContainer)
            if (country.hasFamine) BadgePill("HAMBRUNA", RedCrisis, RedContainer)
            if (country.radiationLevel > 10f) BadgePill("Rad ${country.radiationLevel.toInt()}%", Color(0xFF76FF03), Color(0xFF1A3300))
            if (country.craterCount > 0) BadgePill("${country.craterCount} cráter", AmberAlert, AmberContainer)
            country.activeDisaster?.let { BadgePill(it, AmberAlert, AmberContainer) }
        }

        // Autonomous President AI Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, SurfaceBorder)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(country.leaderName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Aprobación IA: ${country.presidentApproval.toInt()}% · Presupuesto S${country.presidentBudget.health}/M${country.presidentBudget.military}/I${country.presidentBudget.research}/B${country.presidentBudget.welfare}", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
                    }
                    QuickChip(
                        if (country.bordersClosed) "Abrir" else "Cerrar",
                        Icons.Rounded.Security,
                        if (country.bordersClosed) AmberAlert else CyanTactical,
                        onToggleBorders
                    )
                }
            }
        }

        // KPI Row
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(
                label = "POBLACIÓN",
                value = formatPop(country.populationMillions),
                sub = "Vida: ${String.format("%.0f", country.lifeExpectancy)}a · Res. ${country.geneticResistance.toInt()}%",
                subColor = CyanTactical,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                label = "PIB REAL",
                value = formatGdp(country.gdpTrillions),
                sub = "${String.format("%+.1f", country.gdpGrowthPct)}% anual",
                subColor = if (country.gdpGrowthPct >= 0f) EmeraldStrong else RedCrisis,
                modifier = Modifier.weight(1f)
            )
        }

        // 4-Segment Demographics (Niños, Trabajadores, Ancianos, Militares)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceElevated,
            border = BorderStroke(1.dp, SurfaceBorder)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("DEMOGRAFÍA", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Niños ${country.childrenPct.toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color(0xFF40C4FF))
                    Text("Trabaj. ${country.workersPct.toInt()}%", style = MaterialTheme.typography.labelSmall, color = EmeraldStrong)
                    Text("Ancian. ${country.elderlyPct.toInt()}%", style = MaterialTheme.typography.labelSmall, color = AmberAlert)
                    Text("Milit. ${country.militaryPct.toInt()}%", style = MaterialTheme.typography.labelSmall, color = RedCrisis)
                }
            }
        }

        // Live Bars (Survival, Economy, Panic)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceElevated,
            border = BorderStroke(1.dp, SurfaceBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                LiveBar("Comida / Agricultura", country.foodProduction, if (country.foodProduction > 30f) EmeraldStrong else RedCrisis)
                LiveBar("Energía / Red Eléctrica", country.energyAvailable, if (country.energyAvailable > 30f) AmberAlert else RedCrisis)
                LiveBar("Estabilidad", country.stability, if (country.stability >= 35f) CyanTactical else RedCrisis)
                LiveBar("Pánico Social", country.socialPanic, if (country.socialPanic < 45f) Color(0xFF80CBC4) else RedCrisis)
                LiveBar("Felicidad", country.happiness, EmeraldStrong)
                LiveBar("Ciencia y Tecnología", country.techLevel, Color(0xFFB388FF))
            }
        }

        // Quick 1-tap omnipotent actions
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuickChip("Utopía", Icons.Rounded.AutoAwesome, Color(0xFFFFD740)) { onQuickPower(GodPower.GOLDEN_UTOPIA) }
            QuickChip("Patógeno", Icons.Rounded.LocalFireDepartment, Color(0xFFE040FB)) { onQuickPower(GodPower.PATHOGEN_EDITOR) }
            QuickChip("Espacio", Icons.Rounded.RocketLaunch, CyanTactical) { onQuickPower(GodPower.SPACE_PROGRAM) }
            QuickChip("Migrar", Icons.Rounded.SwapHoriz, AmberAlert, onTriggerMigration)
            QuickChip("Curar", Icons.Rounded.Favorite, EmeraldStrong) { onQuickPower(GodPower.CURE_DISEASE) }
            QuickChip("Meteoro", Icons.Rounded.LocalFireDepartment, RedCrisis) { onQuickPower(GodPower.METEOR_STRIKE) }
        }
    }
}

@Composable
private fun DivineEditorTab(
    country: CountryState,
    onEdit: ((CountryState) -> CountryState) -> Unit,
    onMeteor: () -> Unit,
    onReset: () -> Unit,
    onUtopia: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "Edición omnipotente sin límites ni costes. Los cambios impactan la simulación en tiempo real.",
            style = MaterialTheme.typography.bodySmall,
            color = AmberAlert
        )

        // Government picker
        Text("FORMA DE GOBIERNO / IDEOLOGÍA", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GovernmentType.entries.forEach { gov ->
                val sel = country.government == gov
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (sel) CyanContainer else SurfaceCard,
                    border = BorderStroke(1.dp, if (sel) CyanTactical else SurfaceBorder),
                    modifier = Modifier.minimumInteractiveComponentSize().clickable {
                        onEdit { it.copy(government = gov) }
                    }
                ) {
                    Text(gov.label, style = MaterialTheme.typography.labelSmall, color = if (sel) CyanTactical else TextSecondary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp))
                }
            }
        }

        // Direct Unlimited Sliders
        EditorSlider("Población", formatPop(country.populationMillions), country.populationMillions.coerceIn(0.01f, 2000f), 0.01f..2000f, Icons.Rounded.Groups, CyanTactical) { v ->
            onEdit { it.copy(populationMillions = v) }
        }
        EditorSlider("Dinero / PIB", formatGdp(country.gdpTrillions), country.gdpTrillions.coerceIn(0.001f, 100f), 0.001f..100f, Icons.Rounded.Paid, EmeraldStrong) { v ->
            onEdit { it.copy(gdpTrillions = v) }
        }
        EditorSlider("Felicidad", "${String.format("%.0f", country.happiness)}%", country.happiness, 0f..100f, Icons.Rounded.Favorite, EmeraldStrong) { v ->
            onEdit { it.copy(happiness = v) }
        }
        EditorSlider("Estabilidad", "${String.format("%.0f", country.stability)}%", country.stability, 0f..100f, Icons.Rounded.Security, CyanTactical) { v ->
            onEdit { it.copy(stability = v, hasUnrest = v < 35f) }
        }
        EditorSlider("Ejército / Militar", "${String.format("%.0f", country.militaryPower)}%", country.militaryPower, 0f..100f, Icons.Rounded.MilitaryTech, RedCrisis) { v ->
            onEdit { it.copy(militaryPower = v) }
        }
        EditorSlider("Tecnología (${country.techEraLabel})", "${String.format("%.0f", country.techLevel)}%", country.techLevel, 0f..100f, Icons.Rounded.Memory, Color(0xFFB388FF)) { v ->
            onEdit { it.copy(techLevel = v) }
        }
        EditorSlider("Esperanza de Vida", "${String.format("%.0f", country.lifeExpectancy)} años", country.lifeExpectancy.coerceIn(30f, 120f), 30f..120f, Icons.Rounded.Favorite, Color(0xFF40C4FF)) { v ->
            onEdit { it.copy(lifeExpectancy = v) }
        }
        EditorSlider("Ecosistema / Clima", "${String.format("%.0f", country.ecosystemHealth)}%", country.ecosystemHealth, 0f..100f, Icons.Rounded.Forest, EmeraldStrong) { v ->
            onEdit { it.copy(ecosystemHealth = v) }
        }

        // Instant action buttons
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onUtopia,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldStrong, contentColor = OceanVoid),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Utopía", maxLines = 1)
            }
            Button(
                onClick = onMeteor,
                colors = ButtonDefaults.buttonColors(containerColor = RedCrisis, contentColor = TextPrimary),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Meteoro", maxLines = 1)
            }
            OutlinedButton(
                onClick = onReset,
                border = BorderStroke(1.dp, CyanTactical),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanTactical),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Restore, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("2026", maxLines = 1)
            }
        }
    }
}

@Composable
private fun SandboxDiplomacyTab(
    worldState: WorldState,
    country: CountryState,
    onDeclareWar: (String) -> Unit,
    onNegotiatePeace: (String) -> Unit,
    onAnnex: (String) -> Unit,
    onTrade: (String) -> Unit
) {
    val activeWars = remember(worldState.conflicts, country.id) {
        worldState.conflicts.filter { it.attackerId == country.id || it.defenderId == country.id }
    }
    val relevantCountries = remember(worldState.countries, country.id) {
        worldState.countries
            .filter { it.id != country.id }
            .sortedByDescending { c ->
                val dx = c.centerLon - country.centerLon
                val dy = c.centerLat - country.centerLat
                val isNeighbor = dx * dx + dy * dy < 900f
                (if (isNeighbor) 100f else 0f) + c.gdpTrillions
            }
            .take(30)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (activeWars.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("GUERRAS ACTIVAS", style = MaterialTheme.typography.labelSmall, color = RedCrisis)
                    activeWars.forEach { war ->
                        val enemyId = if (war.attackerId == country.id) war.defenderId else war.attackerId
                        val enemy = worldState.countryById(enemyId) ?: return@forEach
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RedContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, RedCrisis.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${country.flagEmoji} vs ${enemy.flagEmoji} ${enemy.name}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    QuickChip("Paz", Icons.Rounded.Handshake, CyanTactical) { onNegotiatePeace(war.id) }
                                    QuickChip("Anexionar", Icons.Rounded.MergeType, AmberAlert) { onAnnex(enemy.id) }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("VECINOS Y POTENCIAS (TOP 30)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }

        items(relevantCountries, key = { it.id }) { other ->
            val rel = worldState.relationBetween(country.id, other.id)
            val atWar = worldState.isAtWar(country.id, other.id)
            val hasTrade = worldState.hasTreaty(country.id, other.id, TreatyType.FREE_TRADE)
            val relColor = when {
                atWar -> RedCrisis
                rel >= 40f -> EmeraldStrong
                rel >= 0f -> CyanTactical
                else -> AmberAlert
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            Text(other.flagEmoji, style = MaterialTheme.typography.titleMedium)
                            Text(other.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(if (atWar) "GUERRA" else String.format("%+.0f", rel), style = MaterialTheme.typography.labelMedium, color = relColor)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        if (!hasTrade && !atWar) QuickChip("Comercio", Icons.Rounded.Handshake, EmeraldStrong) { onTrade(other.id) }
                        if (!atWar) QuickChip("Guerra", Icons.Rounded.RocketLaunch, RedCrisis) { onDeclareWar(other.id) }
                        QuickChip("Anexionar", Icons.Rounded.MergeType, AmberAlert) { onAnnex(other.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryTab(country: CountryState) {
    if (country.history.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(32.dp))
                Text(
                    "Aún sin eventos registrados en ${country.name}. Aplica cualquier poder divino o avanza el tiempo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(country.history) { entry ->
            val color = if (entry.isDisaster) RedCrisis else EmeraldStrong
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(entry.title, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Text(entry.date.formatShort(), style = MaterialTheme.typography.labelSmall, color = color)
                }
            }
        }
    }
}

@Composable
private fun EditorSlider(
    title: String,
    readout: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    icon: ImageVector,
    accent: Color,
    onChange: (Float) -> Unit
) {
    Surface(shape = RoundedCornerShape(12.dp), color = SurfaceCard, border = BorderStroke(1.dp, SurfaceBorder)) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
                    Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                }
                Text(readout, style = MaterialTheme.typography.labelLarge, color = accent)
            }
            Slider(
                value = value,
                onValueChange = onChange,
                valueRange = range,
                colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = SurfaceBase)
            )
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, sub: String, subColor: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = SurfaceElevated, border = BorderStroke(1.dp, SurfaceBorder)) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = TextPrimary, maxLines = 1)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = subColor, maxLines = 1)
        }
    }
}

@Composable
private fun LiveBar(label: String, value: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text("${String.format("%.0f", value)}%", style = MaterialTheme.typography.labelSmall, color = color)
        }
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = SurfaceBase
        )
    }
}

@Composable
private fun BadgePill(text: String, fg: Color, bg: Color) {
    Surface(shape = RoundedCornerShape(6.dp), color = bg, border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = fg, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
    }
}

@Composable
private fun QuickChip(label: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
        }
    }
}

fun formatPop(millions: Float): String = when {
    millions <= 0f -> "0 hab."
    millions >= 1000f -> "${String.format("%.2f", millions / 1000f)}B"
    millions >= 1f -> "${String.format("%.1f", millions)}M"
    else -> "${String.format("%.0f", millions * 1000f)}K"
}

fun formatGdp(trillions: Float): String = when {
    trillions <= 0f -> "$0.0B"
    trillions >= 1f -> "$${String.format("%.2f", trillions)}T"
    trillions >= 0.01f -> "$${String.format("%.0f", trillions * 1000f)}B"
    else -> "$${String.format("%.1f", trillions * 1000f)}B"
}
