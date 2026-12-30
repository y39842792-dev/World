package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coronavirus
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.assets.AssetStreamerState
import com.example.model.Continent
import com.example.model.CountryState
import com.example.model.MapLayerSettings
import com.example.model.NewsCategory
import com.example.model.NewsItem
import com.example.model.PathogenState
import com.example.model.PathogenSymptom
import com.example.model.PathogenType
import com.example.model.WorldState
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanTactical
import com.example.ui.theme.EmeraldStrong
import com.example.ui.theme.OceanVoid
import com.example.ui.theme.RedCrisis
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun NationsDirectoryDialog(
    countries: List<CountryState>,
    onDismiss: () -> Unit,
    onSelectCountry: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedContinent by remember { mutableStateOf<Continent?>(null) }

    val filtered = remember(countries, query, selectedContinent) {
        countries
            .filter { selectedContinent == null || it.continent == selectedContinent }
            .filter {
                query.isBlank() ||
                    it.displayName.contains(query, ignoreCase = true) ||
                    it.id.contains(query, ignoreCase = true) ||
                    it.capital.contains(query, ignoreCase = true)
            }
            .sortedByDescending { it.populationMillions }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .widthIn(max = 560.dp)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(20.dp),
            color = SurfaceBase,
            border = BorderStroke(1.dp, SurfaceBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Directorio Mundial (${countries.size} países)", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text("Todos con emblema HD y acceso directo ISO-3", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = TextSecondary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar país, capital o código ISO...", color = TextSecondary) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = CyanTactical) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanTactical,
                        unfocusedBorderColor = SurfaceBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChipItem("Todos", selectedContinent == null) { selectedContinent = null }
                    Continent.entries.forEach { cont ->
                        FilterChipItem(cont.label, selectedContinent == cont) { selectedContinent = cont }
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { c ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (c.isExtinct) Color(0xFF23272E) else SurfaceElevated,
                            border = BorderStroke(1.dp, if (c.isExtinct) Color(0xFF555D69) else SurfaceBorder),
                            modifier = Modifier.fillMaxWidth().clickable {
                                onSelectCountry(c.id)
                                onDismiss()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                    ProceduralCountryEmblem(country = c, size = 36.dp)
                                    Column {
                                        Text(c.displayName, style = MaterialTheme.typography.titleSmall, color = if (c.isExtinct) Color(0xFFB0BEC5) else TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(if (c.isExtinct) "Deshabitado · ${c.id}" else "${c.capital} · ${c.techEraLabel}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(formatPop(c.populationMillions), style = MaterialTheme.typography.labelMedium, color = if (c.isExtinct) TextSecondary else CyanTactical)
                                    Text(formatGdp(c.gdpTrillions), style = MaterialTheme.typography.labelSmall, color = if (c.isExtinct) TextSecondary else EmeraldStrong)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PathogenEditorDialog(
    initial: PathogenState,
    targetName: String,
    onDismiss: () -> Unit,
    onLaunch: (PathogenState, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var type by remember { mutableStateOf(initial.type) }
    var infectivity by remember { mutableFloatStateOf(initial.infectivity) }
    var lethality by remember { mutableFloatStateOf(initial.lethality) }
    var coldRes by remember { mutableFloatStateOf(initial.coldResistance) }
    var drugRes by remember { mutableFloatStateOf(initial.drugResistance) }
    var symptoms by remember { mutableStateOf(initial.symptoms) }

    val draft = PathogenState(name.ifBlank { "Patógeno X" }, type, infectivity, lethality, coldRes, drugRes, symptoms, isActive = true)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 660.dp),
            shape = RoundedCornerShape(20.dp),
            color = SurfaceBase,
            border = BorderStroke(1.dp, Color(0xFFE040FB).copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Coronavirus, null, tint = Color(0xFFE040FB))
                        Column {
                            Text("Editor de Patógenos", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            Text("Estilo Plague Inc. · Contagio por rutas aéreas abiertas", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = TextSecondary)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del patógeno") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFE040FB),
                        unfocusedBorderColor = SurfaceBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("TIPO", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PathogenType.entries.forEach { t ->
                        FilterChipItem(t.label, type == t) { type = t }
                    }
                }

                PathogenSlider("Infectividad Base", infectivity, Color(0xFFFF4081)) { infectivity = it }
                PathogenSlider("Letalidad Base", lethality, RedCrisis) { lethality = it }
                PathogenSlider("Resistencia al Frío", coldRes, Color(0xFF40C4FF)) { coldRes = it }
                PathogenSlider("Resistencia a Fármacos", drugRes, AmberAlert) { drugRes = it }

                Text("SÍNTOMAS ACTIVOS (Modifican letalidad y pánico)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PathogenSymptom.entries.forEach { sym ->
                        val active = sym.name in symptoms
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) Color(0xFF4A145A) else SurfaceCard,
                            border = BorderStroke(1.dp, if (active) Color(0xFFE040FB) else SurfaceBorder),
                            modifier = Modifier.minimumInteractiveComponentSize().clickable {
                                symptoms = if (active) symptoms - sym.name else symptoms + sym.name
                            }
                        ) {
                            Text(
                                text = sym.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color(0xFFFF80AB) else TextSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Surface(shape = RoundedCornerShape(10.dp), color = SurfaceElevated, border = BorderStroke(1.dp, SurfaceBorder)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Text("Inf. ${draft.effectiveInfectivity().toInt()}%", style = MaterialTheme.typography.labelMedium, color = Color(0xFFFF4081))
                        Text("Let. ${draft.effectiveLethality().toInt()}%", style = MaterialTheme.typography.labelMedium, color = RedCrisis)
                        Text("Pánico +${draft.effectivePanic().toInt()}", style = MaterialTheme.typography.labelMedium, color = AmberAlert)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onLaunch(draft, false) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE040FB), contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Brote en $targetName", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onLaunch(draft, true) },
                        border = BorderStroke(1.dp, RedCrisis),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RedCrisis),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Global", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun PathogenSlider(label: String, value: Float, color: Color, onChange: (Float) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            Text("${value.toInt()}%", style = MaterialTheme.typography.labelSmall, color = color)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color, inactiveTrackColor = SurfaceCard)
        )
    }
}

@Composable
fun AssetPackLayersDialog(
    streamerState: AssetStreamerState,
    layerSettings: MapLayerSettings,
    globalStatusLabel: String,
    ashIndex: Float,
    solarStormDays: Int,
    onUpdateLayers: ((MapLayerSettings) -> MapLayerSettings) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(20.dp),
            color = SurfaceBase,
            border = BorderStroke(1.dp, EmeraldStrong.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Layers, null, tint = EmeraldStrong)
                        Column {
                            Text("Capas HD y Paquete 1 GB", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                            Text("Data Streamer · /assets_1gb_pack/", style = MaterialTheme.typography.labelSmall, color = EmeraldStrong)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = TextSecondary)
                    }
                }

                // Dynamic Layer Switches
                Surface(shape = RoundedCornerShape(12.dp), color = SurfaceElevated, border = BorderStroke(1.dp, SurfaceBorder)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("CAPAS ACTIVAS DEL MAPA", style = MaterialTheme.typography.labelSmall, color = CyanTactical)
                        LayerToggleRow("Luces Nocturnas Dinámicas", layerSettings.showNightLights) { v ->
                            onUpdateLayers { it.copy(showNightLights = v) }
                        }
                        LayerToggleRow("Capa Climática (Hielo / Ceniza / Solar)", layerSettings.showClimateLayer) { v ->
                            onUpdateLayers { it.copy(showClimateLayer = v) }
                        }
                        LayerToggleRow("Cráteres y Radiación Persistente", layerSettings.showCratersRadiation) { v ->
                            onUpdateLayers { it.copy(showCratersRadiation = v) }
                        }
                        LayerToggleRow("Rutas Comerciales / Contagio / Colonias", layerSettings.showRoutes) { v ->
                            onUpdateLayers { it.copy(showRoutes = v) }
                        }
                    }
                }

                // Adaptive Audio Engine state indicator
                Surface(shape = RoundedCornerShape(12.dp), color = SurfaceCard, border = BorderStroke(1.dp, SurfaceBorder)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.GraphicEq, null, tint = CyanTactical)
                            Column {
                                Text("Banda Sonora Adaptativa", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("Ceniza: ${ashIndex.toInt()}% · Tormenta solar: ${solarStormDays}d", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                        Surface(shape = RoundedCornerShape(6.dp), color = CyanContainer) {
                            Text(globalStatusLabel, style = MaterialTheme.typography.labelSmall, color = CyanTactical, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }

                // 1 GB Pack Streamer Manifest Breakdown
                Surface(shape = RoundedCornerShape(12.dp), color = SurfaceElevated, border = BorderStroke(1.dp, SurfaceBorder)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Estado del Data Streamer", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${(streamerState.loadingProgress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = EmeraldStrong)
                        }
                        LinearProgressIndicator(
                            progress = { streamerState.loadingProgress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            color = EmeraldStrong,
                            trackColor = SurfaceBase
                        )
                        Text(streamerState.activeBundleLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            "${streamerState.provinceCount} provincias · ${streamerState.combinableEventTemplates} plantillas de eventos vinculadas en metadatos (fallback procedural HD activo para mantener el APK ligero).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        HorizontalDivider(color = SurfaceBorder)
                        streamerState.manifest?.bundles?.forEach { b ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("• ${b.title}", style = MaterialTheme.typography.labelSmall, color = TextPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("~${b.estimatedSizeMb} MB", style = MaterialTheme.typography.labelSmall, color = CyanTactical)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LayerToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = EmeraldStrong, checkedTrackColor = EmeraldStrong.copy(alpha = 0.3f))
        )
    }
}

@Composable
fun NewsLogDialog(newsLog: List<NewsItem>, onDismiss: () -> Unit) {
    var filter by remember { mutableStateOf<NewsCategory?>(null) }
    val filtered = remember(newsLog, filter) {
        if (filter == null) newsLog else newsLog.filter { it.category == filter }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(14.dp).widthIn(max = 540.dp).heightIn(max = 600.dp),
            shape = RoundedCornerShape(20.dp),
            color = SurfaceBase,
            border = BorderStroke(1.dp, SurfaceBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Crónica Global en Vivo", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = TextSecondary)
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChipItem("Todas", filter == null) { filter = null }
                    NewsCategory.entries.forEach { cat ->
                        FilterChipItem(cat.label, filter == cat) { filter = cat }
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { item ->
                        val color = when (item.category) {
                            NewsCategory.CONFLICT -> RedCrisis
                            NewsCategory.ECONOMY -> EmeraldStrong
                            NewsCategory.NATURE -> AmberAlert
                            NewsCategory.DIVINE -> Color(0xFFFFD740)
                            else -> CyanTactical
                        }
                        Surface(shape = RoundedCornerShape(10.dp), color = SurfaceElevated, border = BorderStroke(1.dp, SurfaceBorder)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(item.category.label, style = MaterialTheme.typography.labelSmall, color = color)
                                    Text(item.date.formatShort(), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(item.message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SandboxMenuDialog(
    state: WorldState,
    onDismiss: () -> Unit,
    onSaveNow: () -> Unit,
    onGlobalUtopia: () -> Unit,
    onGlobalApocalypse: () -> Unit,
    onResetWorld: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = SurfaceBase, border = BorderStroke(1.dp, SurfaceBorder)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Sandbox Mundial", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = TextSecondary)
                    }
                }
                Text(
                    "${state.countries.size} países · ${state.extinctCount} extintos · Evacuados: ${formatPop(state.totalEvacuatedMillions)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyanTactical
                )
                HorizontalDivider(color = SurfaceBorder)

                Button(
                    onClick = { onGlobalUtopia(); onDismiss() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldStrong, contentColor = OceanVoid)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Utopía Dorada Global")
                }
                Button(
                    onClick = { onGlobalApocalypse(); onDismiss() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = RedCrisis, contentColor = TextPrimary)
                ) {
                    Icon(Icons.Rounded.Warning, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Juicio Final Global")
                }
                OutlinedButton(
                    onClick = { onSaveNow(); onDismiss() },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, CyanTactical),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanTactical)
                ) {
                    Icon(Icons.Rounded.Save, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Guardar mundo ahora")
                }
                OutlinedButton(
                    onClick = { onResetWorld(); onDismiss() },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, AmberAlert),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberAlert)
                ) {
                    Icon(Icons.Rounded.Refresh, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reiniciar 195 países a 2026")
                }
            }
        }
    }
}

@Composable
private fun FilterChipItem(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) CyanContainer else SurfaceElevated,
        border = BorderStroke(1.dp, if (selected) CyanTactical else SurfaceBorder),
        modifier = Modifier.minimumInteractiveComponentSize().clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) CyanTactical else TextSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            maxLines = 1
        )
    }
}
