package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Coronavirus
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.GroupRemove
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tsunami
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.GodPower
import com.example.model.PowerCategory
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
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * WorldBox-inspired bottom omnipotent God-Powers toolbar organized into 5 power categories
 * plus the Inspect cursor. Zero costs, zero cooldowns, instant country or global application.
 */
@Composable
fun GodPowersToolbar(
    activeCategory: PowerCategory,
    activePower: GodPower,
    globalScope: Boolean,
    onCategorySelected: (PowerCategory) -> Unit,
    onPowerSelected: (GodPower) -> Unit,
    onToggleGlobalScope: () -> Unit,
    onTriggerGlobalNow: (GodPower) -> Unit,
    modifier: Modifier = Modifier
) {
    val powersInCategory = remember(activeCategory) {
        GodPower.entries.filter { it.category == activeCategory }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceBase.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, SurfaceBorder),
        tonalElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Slide-up row of concrete God Powers inside selected category
            AnimatedVisibility(visible = activeCategory != PowerCategory.INSPECT && powersInCategory.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Scope toggle chip: Single Country vs Entire Planet!
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (globalScope) AmberContainer else CyanContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, if (globalScope) AmberAlert else CyanTactical.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onToggleGlobalScope)
                            .testTag("toggle_global_scope")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = if (globalScope) Icons.Rounded.Language else Icons.Rounded.Public,
                                contentDescription = "Cambiar alcance país o global",
                                tint = if (globalScope) AmberAlert else CyanTactical,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (globalScope) "GLOBAL" else "PAÍS",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (globalScope) AmberAlert else CyanTactical
                            )
                        }
                    }

                    powersInCategory.forEach { power ->
                        val selected = power == activePower
                        val accent = categoryAccent(power.category)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) accent.copy(alpha = 0.24f) else SurfaceCard,
                            border = BorderStroke(1.dp, if (selected) accent else SurfaceBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    onPowerSelected(power)
                                    // If Global Scope is active and power supports global, unleash immediately on tap!
                                    if (globalScope && power.supportsGlobal && power.isBrushInstant) {
                                        onTriggerGlobalNow(power)
                                    }
                                }
                                .testTag("power_${power.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = powerIcon(power),
                                    contentDescription = power.label,
                                    tint = if (selected) accent else TextPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = power.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) accent else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Category Tabs (Inspect + 5 God-Power Categories)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PowerCategory.entries.forEach { cat ->
                    val selected = cat == activeCategory
                    val accent = categoryAccent(cat)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) accent.copy(alpha = 0.18f) else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.7f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable { onCategorySelected(cat) }
                            .testTag("cat_${cat.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = categoryIcon(cat),
                                contentDescription = cat.label,
                                tint = if (selected) accent else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = cat.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) accent else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun categoryAccent(cat: PowerCategory): Color = when (cat) {
    PowerCategory.INSPECT -> CyanTactical
    PowerCategory.NATURE -> EmeraldStrong
    PowerCategory.LIFE -> Color(0xFF40C4FF)
    PowerCategory.SOCIETY -> RedCrisis
    PowerCategory.ECONOMY -> AmberAlert
    PowerCategory.DIVINE -> Color(0xFFFFD740)
}

private fun categoryIcon(cat: PowerCategory): ImageVector = when (cat) {
    PowerCategory.INSPECT -> Icons.Rounded.PersonSearch
    PowerCategory.NATURE -> Icons.Rounded.Forest
    PowerCategory.LIFE -> Icons.Rounded.Favorite
    PowerCategory.SOCIETY -> Icons.Rounded.Gavel
    PowerCategory.ECONOMY -> Icons.Rounded.TrendingUp
    PowerCategory.DIVINE -> Icons.Rounded.AutoAwesome
}

private fun powerIcon(power: GodPower): ImageVector = when (power) {
    GodPower.INSPECT_COUNTRY -> Icons.Rounded.PersonSearch
    // 1. Clima
    GodPower.ICE_AGE -> Icons.Rounded.AcUnit
    GodPower.GLOBAL_WARMING -> Icons.Rounded.Thermostat
    GodPower.SOLAR_STORM -> Icons.Rounded.FlashOn
    GodPower.MEGA_DROUGHT -> Icons.Rounded.WbSunny
    GodPower.SUPERVOLCANO -> Icons.Rounded.LocalFireDepartment
    GodPower.FLOOD -> Icons.Rounded.Water
    GodPower.RESTORE_ECOSYSTEM -> Icons.Rounded.Forest
    // 2. Vida
    GodPower.PATHOGEN_EDITOR -> Icons.Rounded.Coronavirus
    GodPower.BABY_BOOM -> Icons.Rounded.ChildCare
    GodPower.CROP_BLIGHT -> Icons.Rounded.Warning
    GodPower.GENETIC_MUTATION -> Icons.Rounded.Bolt
    GodPower.CURE_DISEASE -> Icons.Rounded.HealthAndSafety
    GodPower.PERFECT_HEALTH -> Icons.Rounded.Verified
    // 3. Política
    GodPower.COUP_DETAT -> Icons.Rounded.FlashOn
    GodPower.IDEOLOGICAL_REVOLUTION -> Icons.Rounded.AccountBalance
    GodPower.DIPLOMATIC_PARANOIA -> Icons.Rounded.RocketLaunch
    GodPower.DIVINE_FANATICISM -> Icons.Rounded.Shield
    GodPower.WORLD_PEACE -> Icons.Rounded.VolunteerActivism
    GodPower.UNITE_ANNEX -> Icons.Rounded.MergeType
    // 4. Eco/Tech
    GodPower.STOCK_CRASH -> Icons.Rounded.TrendingDown
    GodPower.HYPERINFLATION -> Icons.Rounded.Warning
    GodPower.COLD_FUSION -> Icons.Rounded.AllInclusive
    GodPower.AI_SINGULARITY -> Icons.Rounded.Memory
    GodPower.SPACE_PROGRAM -> Icons.Rounded.RocketLaunch
    GodPower.ECONOMIC_BOOM -> Icons.Rounded.TrendingUp
    // 5. Divino
    GodPower.METEOR_STRIKE -> Icons.Rounded.LocalFireDepartment
    GodPower.MEGA_EARTHQUAKE -> Icons.Rounded.Vibration
    GodPower.GOLDEN_UTOPIA -> Icons.Rounded.AutoAwesome
    GodPower.RESTORE_TERRITORY -> Icons.Rounded.Restore
    GodPower.DOOMSDAY -> Icons.Rounded.Warning
    GodPower.DIRECT_EDITOR -> Icons.Rounded.Edit
}
