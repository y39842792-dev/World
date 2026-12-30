package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.WorldMapPolygons
import com.example.model.ArcType
import com.example.model.CountryState
import com.example.model.EffectType
import com.example.model.GodPower
import com.example.model.MapEffect
import com.example.model.MapLens
import com.example.model.WorldState
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CyanTactical
import com.example.ui.theme.EmeraldStrong
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MapCoastStroke
import com.example.ui.theme.MapEcoGreen
import com.example.ui.theme.MapHostileRed
import com.example.ui.theme.MapNeutralSlate
import com.example.ui.theme.MapStableBlue
import com.example.ui.theme.MapTensionOrange
import com.example.ui.theme.MapWarningYellow
import com.example.ui.theme.OceanDeep
import com.example.ui.theme.OceanGrid
import com.example.ui.theme.OceanVoid
import com.example.ui.theme.RedCrisis
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun WorldMapCanvas(
    worldState: WorldState,
    onCountryTapped: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val mapCd = stringResource(R.string.cd_world_map)
    var scale by remember { mutableFloatStateOf(1.35f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val textMeasurer = rememberTextMeasurer()

    val infiniteTransition = rememberInfiniteTransition(label = "sandbox_fx")
    val arcPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "arc_phase"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )

    // Pre-project static world geometry once
    val projectedContext = remember {
        WorldMapPolygons.contextLandmasses.map { poly ->
            poly.map { WorldMapPolygons.projectLonLat(it.lon, it.lat) }
        }
    }
    val projectedPolys = remember {
        WorldMapPolygons.countriesGeo.mapValues { (_, geo) ->
            geo.polygons.map { poly ->
                poly.map { WorldMapPolygons.projectLonLat(it.lon, it.lat) }
            }
        }
    }
    val nodeCoords = remember(worldState.countries) {
        worldState.countries.associate { c ->
            c.id to WorldMapPolygons.projectLonLat(c.centerLon, c.centerLat)
        }
    }
    val detailedIds = remember(worldState.countries) {
        worldState.countries.filter { it.hasDetailedPolygon }.map { it.id }
    }
    val countriesMap = remember(worldState.countries) {
        worldState.countries.associateBy { it.id }
    }

    fun clampOffset(offset: Offset, currentScale: Float, width: Float, height: Float): Offset {
        if (width <= 0f || height <= 0f) return Offset.Zero
        val maxPanX = max(0f, (width * currentScale - width) / 2f + width * 0.25f)
        val maxPanY = max(0f, (height * currentScale - height) / 2f + height * 0.25f)
        return Offset(offset.x.coerceIn(-maxPanX, maxPanX), offset.y.coerceIn(-maxPanY, maxPanY))
    }

    fun mapRect(w: Float, h: Float): Triple<Float, Float, Float> {
        val mapAspect = 1.65f
        val baseW = max(w, h * 0.9f)
        val drawW = if (w / max(h, 1f) > mapAspect) h * mapAspect else baseW
        return Triple((w - drawW) / 2f, (h - drawW / mapAspect) / 2f, drawW)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(
                Brush.radialGradient(
                    colors = if (worldState.iceAgeActive) listOf(Color(0xFF102A44), Color(0xFF061322))
                    else listOf(OceanDeep, OceanVoid),
                    radius = 1200f
                )
            )
            .semantics { contentDescription = mapCd }
            .testTag("world_map_canvas")
            .pointerInput(worldState.countries, scale, panOffset) {
                detectTapGestures(
                    onDoubleTap = {
                        scale = if (scale < 2.2f) 2.8f else 1.35f
                        panOffset = Offset.Zero
                    },
                    onTap = { tapPos ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val (left, top, drawW) = mapRect(w, h)
                        val drawH = drawW / 1.65f
                        val cx = w / 2f
                        val cy = h / 2f

                        // 1. Smart hitbox: prioritize node microstates/islands with generous screen-space touch radius (40px)
                        var bestNodeId: String? = null
                        var bestNodeDist = 40f
                        for (c in worldState.countries) {
                            if (c.hasDetailedPolygon) continue
                            val n = nodeCoords[c.id] ?: continue
                            val sx = (left + n.first * drawW - cx) * scale + cx + panOffset.x
                            val sy = (top + n.second * drawH - cy) * scale + cy + panOffset.y
                            val dist = sqrt((tapPos.x - sx) * (tapPos.x - sx) + (tapPos.y - sy) * (tapPos.y - sy))
                            if (dist < bestNodeDist) {
                                bestNodeDist = dist
                                bestNodeId = c.id
                            }
                        }
                        if (bestNodeId != null) {
                            onCountryTapped(bestNodeId)
                            return@detectTapGestures
                        }

                        // 2. Exact point-in-polygon hit test on the 40 detailed coastlines
                        val worldX = (tapPos.x - cx - panOffset.x) / scale + cx
                        val worldY = (tapPos.y - cy - panOffset.y) / scale + cy
                        val normX = (worldX - left) / drawW
                        val normY = (worldY - top) / drawH
                        if (normX in 0f..1f && normY in 0f..1f) {
                            val hit = WorldMapPolygons.hitTestCountry(normX, normY, detailedIds)
                            if (hit != null) {
                                onCountryTapped(hit)
                                return@detectTapGestures
                            }
                        }

                        // 3. Centroid proximity fallback so narrow islands/peninsulas (SLV, JPN, etc.) never feel unselectable
                        var fallbackId: String? = null
                        var fallbackDist = 36f
                        for (c in worldState.countries) {
                            val n = nodeCoords[c.id] ?: continue
                            val sx = (left + n.first * drawW - cx) * scale + cx + panOffset.x
                            val sy = (top + n.second * drawH - cy) * scale + cy + panOffset.y
                            val dist = sqrt((tapPos.x - sx) * (tapPos.x - sx) + (tapPos.y - sy) * (tapPos.y - sy))
                            if (dist < fallbackDist) {
                                fallbackDist = dist
                                fallbackId = c.id
                            }
                        }
                        if (fallbackId != null) onCountryTapped(fallbackId)
                    }
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val newScale = (scale * zoom).coerceIn(1f, 6.5f)
                    val cx = w / 2f
                    val cy = h / 2f
                    val ratio = newScale / scale
                    val adjusted = Offset(
                        (panOffset.x + cx - centroid.x) * ratio - (cx - centroid.x) + pan.x,
                        (panOffset.y + cy - centroid.y) * ratio - (cy - centroid.y) + pan.y
                    )
                    scale = newScale
                    panOffset = clampOffset(adjusted, newScale, w, h)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            canvasSize = IntSize(size.width.toInt(), size.height.toInt())
            val w = size.width
            val h = size.height
            val (left, top, drawW) = mapRect(w, h)
            val drawH = drawW / 1.65f
            val cx = w / 2f
            val cy = h / 2f

            fun toScreen(nx: Float, ny: Float): Offset = Offset(
                (left + nx * drawW - cx) * scale + cx + panOffset.x,
                (top + ny * drawH - cy) * scale + cy + panOffset.y
            )

            // 1. Graticule
            drawGraticule(::toScreen, worldState.iceAgeActive)

            // 2. Context landmasses
            val contextPath = Path()
            for (poly in projectedContext) {
                if (poly.isEmpty()) continue
                val first = toScreen(poly[0].first, poly[0].second)
                contextPath.moveTo(first.x, first.y)
                for (i in 1 until poly.size) {
                    val p = toScreen(poly[i].first, poly[i].second)
                    contextPath.lineTo(p.x, p.y)
                }
                contextPath.close()
            }
            drawPath(
                contextPath,
                color = if (worldState.iceAgeActive) Color(0xFF4C728F).copy(alpha = 0.65f)
                else MapNeutralSlate.copy(alpha = 0.62f)
            )
            drawPath(contextPath, color = OceanGrid.copy(alpha = 0.8f), style = Stroke(width = 0.9.dp.toPx()))

            val selectedId = worldState.selectedCountryId
            val warIds = worldState.conflicts.flatMap { listOf(it.attackerId, it.defenderId) }.toSet()

            // 3. Draw 40 detailed polygon nations
            for (country in worldState.countries) {
                if (!country.hasDetailedPolygon) continue
                val polys = projectedPolys[country.id] ?: continue
                val owner = countriesMap[country.ownerId] ?: country
                val fill = resolveCountryColor(country, owner, worldState)
                val isSel = country.id == selectedId
                val isWar = country.id in warIds

                for (poly in polys) {
                    if (poly.isEmpty()) continue
                    val path = Path()
                    val first = toScreen(poly[0].first, poly[0].second)
                    path.moveTo(first.x, first.y)
                    for (i in 1 until poly.size) {
                        val pt = toScreen(poly[i].first, poly[i].second)
                        path.lineTo(pt.x, pt.y)
                    }
                    path.close()
                    drawPath(path, color = fill)
                    if (worldState.iceAgeActive) {
                        drawPath(path, color = Color(0xFFD5F3FF).copy(alpha = 0.28f))
                    }
                    drawPath(
                        path,
                        color = when {
                            isSel -> CyanTactical
                            isWar -> RedCrisis
                            country.isBlessed -> Color(0xFFFFE57F)
                            else -> MapCoastStroke.copy(alpha = 0.65f)
                        },
                        style = Stroke(width = when {
                            isSel -> 2.3.dp.toPx()
                            isWar -> 1.6.dp.toPx()
                            else -> 0.85.dp.toPx()
                        })
                    )
                }
            }

            // 4. Draw 155 additional sovereign nations as sleek scaled nodes / micro-territories
            val nodeBaseRadius = (2.1f + scale * 0.72f).coerceIn(2.4f, 6.2f).dp.toPx()
            for (country in worldState.countries) {
                if (country.hasDetailedPolygon) continue
                val n = nodeCoords[country.id] ?: continue
                val pos = toScreen(n.first, n.second)
                if (pos.x < -20f || pos.x > w + 20f || pos.y < -20f || pos.y > h + 20f) continue

                val owner = countriesMap[country.ownerId] ?: country
                val fill = resolveCountryColor(country, owner, worldState)
                val isSel = country.id == selectedId
                val isWar = country.id in warIds
                val radius = when {
                    isSel -> nodeBaseRadius * 1.45f
                    country.gdpTrillions >= 0.3f -> nodeBaseRadius * 1.15f
                    else -> nodeBaseRadius * 0.85f
                }

                if (country.isAtCrisis || isWar || isSel) {
                    val ringColor = when {
                        isSel -> CyanTactical
                        isWar || country.hasPandemic -> RedCrisis
                        else -> AmberAlert
                    }
                    drawCircle(
                        color = ringColor.copy(alpha = (1f - pulse) * 0.65f),
                        radius = radius + pulse * 8.dp.toPx(),
                        center = pos,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }

                drawCircle(color = fill, radius = radius, center = pos)
                drawCircle(
                    color = if (isSel) CyanTactical else if (country.isBlessed) Color(0xFFFFE57F) else Color(0xFF0A1424),
                    radius = radius,
                    center = pos,
                    style = Stroke(width = if (isSel) 1.8.dp.toPx() else 0.7.dp.toPx())
                )
            }

            // 4b. Dynamic Night Lights Layer (extinguished when extinct or during solar blackout)
            if (worldState.layerSettings.showNightLights && worldState.solarStormDays <= 0) {
                for (country in worldState.countries) {
                    if (country.isExtinct) continue
                    val intensity = country.nightLightsIntensity
                    if (intensity < 0.12f) continue
                    val n = nodeCoords[country.id] ?: continue
                    val pos = toScreen(n.first, n.second)
                    if (pos.x < -12f || pos.x > w + 12f || pos.y < -12f || pos.y > h + 12f) continue
                    val glowR = (if (country.hasDetailedPolygon) 7f + country.populationMillions.coerceAtMost(400f) / 45f else 3.2f) * (0.7f + scale * 0.25f)
                    drawCircle(
                        color = Color(0xFFFFD873).copy(alpha = (intensity * 0.36f).coerceIn(0.05f, 0.42f)),
                        radius = glowR,
                        center = pos
                    )
                    drawCircle(
                        color = Color(0xFFFFF3C4).copy(alpha = (intensity * 0.72f).coerceIn(0.1f, 0.75f)),
                        radius = (glowR * 0.28f).coerceAtLeast(1.2f),
                        center = pos
                    )
                }
            }

            // 4c. Persistent Craters & Radiation Halos Layer
            if (worldState.layerSettings.showCratersRadiation) {
                for (country in worldState.countries) {
                    if (country.craterCount <= 0 && country.radiationLevel < 10f) continue
                    val n = nodeCoords[country.id] ?: continue
                    val pos = toScreen(n.first, n.second)
                    if (pos.x < -25f || pos.x > w + 25f || pos.y < -25f || pos.y > h + 25f) continue
                    if (country.radiationLevel >= 10f) {
                        val radAlpha = (country.radiationLevel / 100f) * (0.35f + 0.18f * pulse)
                        drawCircle(
                            color = Color(0xFF76FF03).copy(alpha = radAlpha.coerceIn(0.1f, 0.55f)),
                            radius = (8f + scale * 3.5f).dp.toPx() * 0.45f,
                            center = pos
                        )
                    }
                    if (country.craterCount > 0) {
                        val cr = (2.8f + min(country.craterCount, 4) * 1.1f).dp.toPx()
                        drawCircle(color = Color(0xFF141114), radius = cr, center = pos)
                        drawCircle(
                            color = Color(0xFF6E5146).copy(alpha = 0.85f),
                            radius = cr,
                            center = pos,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }
            }

            // 5. Animated Arcs (Trade, Migration, Alliance, Missiles, Contagion, Colonization)
            if (worldState.layerSettings.showRoutes) {
                for (arc in worldState.activeArcs) {
                    val fromN = nodeCoords[arc.fromId] ?: continue
                    val toN = nodeCoords[arc.toId] ?: continue
                    val p0 = toScreen(fromN.first, fromN.second)
                    val p2 = toScreen(toN.first, toN.second)
                    val dist = sqrt((p2.x - p0.x) * (p2.x - p0.x) + (p2.y - p0.y) * (p2.y - p0.y))
                    val ctrl = Offset((p0.x + p2.x) / 2f, min(p0.y, p2.y) - (dist * 0.24f).coerceIn(14f, 110f))
                    val path = Path().apply {
                        moveTo(p0.x, p0.y)
                        quadraticTo(ctrl.x, ctrl.y, p2.x, p2.y)
                    }
                    when (arc.type) {
                        ArcType.TRADE -> {
                            drawPath(path, EmeraldStrong.copy(alpha = 0.28f), style = Stroke(1.1.dp.toPx(), cap = StrokeCap.Round))
                            drawCircle(EmeraldStrong, 2.3.dp.toPx(), quadBezier(p0, ctrl, p2, arcPhase))
                        }
                        ArcType.MIGRATION -> {
                            drawPath(
                                path, AmberAlert.copy(alpha = 0.58f),
                                style = Stroke(1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), -arcPhase * 28f))
                            )
                            drawCircle(AmberAlert, 2.6.dp.toPx(), quadBezier(p0, ctrl, p2, arcPhase))
                        }
                        ArcType.ALLIANCE -> {
                            drawPath(path, CyanTactical.copy(alpha = 0.45f), style = Stroke(1.2.dp.toPx()))
                        }
                        ArcType.CONTAGION -> {
                            drawPath(
                                path, Color(0xFFE040FB).copy(alpha = 0.72f),
                                style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 5f), -arcPhase * 34f))
                            )
                            drawCircle(Color(0xFFFF4081), 2.8.dp.toPx(), quadBezier(p0, ctrl, p2, arcPhase))
                        }
                        ArcType.COLONIZATION -> {
                            drawPath(
                                path, Color(0xFF40C4FF).copy(alpha = 0.76f),
                                style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 4f), -arcPhase * 30f))
                            )
                            drawCircle(Color(0xFFFFE57F), 2.8.dp.toPx(), quadBezier(p0, ctrl, p2, arcPhase))
                        }
                        ArcType.MISSILE -> {
                            drawPath(
                                path, RedCrisis.copy(alpha = 0.78f),
                                style = Stroke(1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), -arcPhase * 42f))
                            )
                            drawCircle(AmberAlert, 3.2.dp.toPx(), quadBezier(p0, ctrl, p2, arcPhase))
                            drawCircle(
                                RedCrisis.copy(alpha = (1f - pulse) * 0.75f),
                                (3.5f + pulse * 12f).dp.toPx(),
                                p2,
                                style = Stroke(1.4.dp.toPx())
                            )
                        }
                    }
                }
            }

            // 6. Labels for zoomed or major nations
            val labelStyle = TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (scale >= 2.6f) 9.sp else 7.5.sp,
                color = TextPrimary.copy(alpha = 0.92f)
            )
            for (country in worldState.countries) {
                val show = country.id == selectedId ||
                    (country.hasDetailedPolygon && (scale >= 1.7f || country.gdpTrillions >= 1.8f)) ||
                    (!country.hasDetailedPolygon && scale >= 3.0f)
                if (!show) continue
                val n = nodeCoords[country.id] ?: continue
                val pos = toScreen(n.first, n.second)
                if (pos.x < -30f || pos.x > w + 30f || pos.y < -30f || pos.y > h + 30f) continue
                val layout = textMeasurer.measure(country.id, style = labelStyle)
                drawText(
                    layout,
                    topLeft = Offset(pos.x - layout.size.width / 2f, pos.y - layout.size.height - 4.dp.toPx())
                )
            }

            // 6b. Dynamic Atmospheric Climate Layer (ash veil, ice tint, solar aurora)
            if (worldState.layerSettings.showClimateLayer) {
                if (worldState.ashIndex > 3f) {
                    drawRect(Color(0xFF212126).copy(alpha = (worldState.ashIndex / 100f * 0.42f).coerceIn(0.02f, 0.45f)))
                }
                if (worldState.globalTempC < 7f) {
                    drawRect(Color(0xFF9BE7FF).copy(alpha = ((7f - worldState.globalTempC) / 30f * 0.24f).coerceIn(0.03f, 0.28f)))
                } else if (worldState.globalTempC > 24f) {
                    drawRect(Color(0xFFFF6E40).copy(alpha = ((worldState.globalTempC - 24f) / 30f * 0.20f).coerceIn(0.02f, 0.22f)))
                }
                if (worldState.solarStormDays > 0) {
                    drawRect(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF00E5FF).copy(alpha = 0.14f + 0.08f * pulse),
                                Color.Transparent,
                                Color(0xFFFFD740).copy(alpha = 0.10f)
                            )
                        )
                    )
                }
            }

            // 7. Live WorldBox-style God-Power VFX overlays!
            val nowMs = System.currentTimeMillis()
            for (effect in worldState.activeEffects) {
                val progress = ((nowMs - effect.createdAtMs).toFloat() / effect.durationMs.toFloat()).coerceIn(0f, 1f)
                if (progress >= 1f) continue
                val norm = WorldMapPolygons.projectLonLat(effect.lon, effect.lat)
                val pos = if (effect.isGlobal) Offset(w / 2f, h / 2f) else toScreen(norm.first, norm.second)
                drawGodEffect(effect, pos, progress, w, h)
            }
        }

        // Active God Power armed indicator pill (top-right inside map)
        if (worldState.activePower != GodPower.INSPECT_COUNTRY) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (worldState.globalScope) Color(0xFF332604) else SurfaceBase.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, if (worldState.globalScope) AmberAlert else CyanTactical),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 50.dp)
            ) {
                Text(
                    text = if (worldState.globalScope) "PODER: ${worldState.activePower.shortLabel} (GLOBAL)"
                    else "TOCA UN PAÍS: ${worldState.activePower.shortLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (worldState.globalScope) AmberAlert else CyanTactical,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }

        // Compact Legend
        MapLensLegend(
            lens = worldState.activeLens,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 10.dp)
        )

        // Zoom controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            MapControlButton(Icons.Rounded.Add, stringResource(R.string.cd_zoom_in), "map_zoom_in") {
                val ns = (scale * 1.4f).coerceAtMost(6.5f)
                panOffset = clampOffset(panOffset, ns, canvasSize.width.toFloat(), canvasSize.height.toFloat())
                scale = ns
            }
            MapControlButton(Icons.Rounded.Remove, stringResource(R.string.cd_zoom_out), "map_zoom_out") {
                val ns = (scale / 1.4f).coerceAtLeast(1f)
                panOffset = clampOffset(panOffset, ns, canvasSize.width.toFloat(), canvasSize.height.toFloat())
                scale = ns
            }
            MapControlButton(Icons.Rounded.MyLocation, stringResource(R.string.cd_recenter_map), "map_recenter") {
                scale = 1.35f
                panOffset = Offset.Zero
            }
        }
    }
}

private fun DrawScope.drawGodEffect(
    effect: MapEffect,
    pos: Offset,
    t: Float,
    w: Float,
    h: Float
) {
    val alpha = (1f - t).coerceIn(0f, 1f)
    val baseRadius = if (effect.isGlobal) max(w, h) * 0.65f else 90.dp.toPx()

    when (effect.type) {
        EffectType.METEOR -> {
            if (t < 0.35f) {
                val p = t / 0.35f
                val start = Offset(pos.x - 160.dp.toPx(), pos.y - 220.dp.toPx())
                val head = Offset(start.x + (pos.x - start.x) * p, start.y + (pos.y - start.y) * p)
                drawLine(Color(0xFFFF6D00).copy(alpha = 0.9f), start, head, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(Color(0xFFFFEB3B), 9.dp.toPx(), head)
            } else {
                val p = (t - 0.35f) / 0.65f
                val r = baseRadius * p
                drawCircle(Color(0xFFFF3D00).copy(alpha = (1f - p) * 0.5f), r * 0.6f, pos)
                drawCircle(Color(0xFFFFAB00).copy(alpha = (1f - p) * 0.9f), r, pos, style = Stroke(width = 4.dp.toPx()))
                drawCircle(Color(0xFFFFF59D).copy(alpha = (1f - p)), r * 0.35f, pos)
            }
        }
        EffectType.EARTHQUAKE -> {
            repeat(3) { i ->
                val ringT = ((t + i * 0.2f) % 1f)
                drawCircle(
                    AmberAlert.copy(alpha = (1f - ringT) * 0.85f),
                    baseRadius * ringT * 0.85f,
                    pos,
                    style = Stroke(width = 2.6.dp.toPx())
                )
            }
        }
        EffectType.TSUNAMI, EffectType.FLOOD -> {
            drawCircle(
                Color(0xFF00B0FF).copy(alpha = alpha * 0.35f),
                baseRadius * t * 0.7f,
                pos
            )
            drawCircle(
                Color(0xFF80D8FF).copy(alpha = alpha * 0.9f),
                baseRadius * t,
                pos,
                style = Stroke(width = 3.5.dp.toPx())
            )
        }
        EffectType.VOLCANO -> {
            drawCircle(Color(0xFFFF5722).copy(alpha = alpha * 0.45f), baseRadius * t * 0.65f, pos)
            drawCircle(Color(0xFFFFAB40).copy(alpha = alpha * 0.9f), baseRadius * t * 0.9f, pos, style = Stroke(width = 2.5.dp.toPx()))
        }
        EffectType.HURRICANE -> {
            val spin = t * 4f * PI.toFloat()
            val r = baseRadius * (0.25f + t * 0.55f)
            repeat(4) { i ->
                val angle = spin + i * (PI.toFloat() / 2f)
                val end = Offset(pos.x + cos(angle) * r, pos.y + sin(angle) * r)
                drawLine(Color(0xFFB3E5FC).copy(alpha = alpha * 0.9f), pos, end, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            }
            drawCircle(Color(0xFF4FC3F7).copy(alpha = alpha * 0.7f), r, pos, style = Stroke(width = 2.dp.toPx()))
        }
        EffectType.HEATWAVE, EffectType.DROUGHT -> {
            drawCircle(Color(0xFFFF9100).copy(alpha = alpha * 0.3f), baseRadius * t, pos)
            drawCircle(Color(0xFFFFD180).copy(alpha = alpha * 0.85f), baseRadius * t, pos, style = Stroke(width = 2.5.dp.toPx()))
        }
        EffectType.ICE_AGE -> {
            drawRect(Color(0xFFB3E5FC).copy(alpha = alpha * 0.25f))
            drawCircle(Color(0xFFE1F5FE).copy(alpha = alpha * 0.8f), baseRadius * t, pos, style = Stroke(width = 3.dp.toPx()))
        }
        EffectType.SOLAR_STORM -> {
            drawRect(Color(0xFFFFEA00).copy(alpha = alpha * 0.22f))
            drawCircle(Color(0xFF00E5FF).copy(alpha = alpha * 0.9f), baseRadius * t, pos, style = Stroke(width = 4.dp.toPx()))
            drawCircle(Color(0xFFFFD740).copy(alpha = alpha * 0.7f), baseRadius * t * 0.6f, pos, style = Stroke(width = 2.5.dp.toPx()))
        }
        EffectType.BLESSING, EffectType.BOOM -> {
            val color = if (effect.type == EffectType.BLESSING) EmeraldStrong else Color(0xFFFFD740)
            drawCircle(color.copy(alpha = alpha * 0.30f), baseRadius * t * 0.7f, pos)
            drawCircle(color.copy(alpha = alpha * 0.95f), baseRadius * t, pos, style = Stroke(width = 3.dp.toPx()))
        }
        EffectType.PANDEMIC -> {
            drawCircle(Color(0xFFD500F9).copy(alpha = alpha * 0.25f), baseRadius * t * 0.7f, pos)
            drawCircle(RedCrisis.copy(alpha = alpha * 0.9f), baseRadius * t, pos, style = Stroke(width = 2.8.dp.toPx()))
        }
        EffectType.WAR_FLASH, EffectType.CRASH -> {
            drawCircle(RedCrisis.copy(alpha = alpha * 0.35f), baseRadius * t * 0.7f, pos)
            drawCircle(RedCrisis.copy(alpha = alpha), baseRadius * t, pos, style = Stroke(width = 3.dp.toPx()))
        }
        EffectType.MEGASTRUCTURE -> {
            val r = baseRadius * (0.2f + t * 0.65f)
            val diamond = Path().apply {
                moveTo(pos.x, pos.y - r)
                lineTo(pos.x + r, pos.y)
                lineTo(pos.x, pos.y + r)
                lineTo(pos.x - r, pos.y)
                close()
            }
            drawPath(diamond, CyanTactical.copy(alpha = alpha * 0.95f), style = Stroke(width = 2.8.dp.toPx()))
        }
    }
}

private fun DrawScope.drawGraticule(toScreen: (Float, Float) -> Offset, iceAge: Boolean) {
    val gridColor = (if (iceAge) Color(0xFF426A8A) else OceanGrid).copy(alpha = 0.4f)
    val eqColor = CyanTactical.copy(alpha = 0.16f)
    var lon = -150f
    while (lon <= 150f) {
        val (nx, _) = WorldMapPolygons.projectLonLat(lon, 0f)
        drawLine(gridColor, toScreen(nx, 0f), toScreen(nx, 1f), 0.75.dp.toPx())
        lon += 30f
    }
    var lat = -40f
    while (lat <= 60f) {
        val (_, ny) = WorldMapPolygons.projectLonLat(0f, lat)
        drawLine(
            if (abs(lat) < 0.1f) eqColor else gridColor,
            toScreen(0f, ny),
            toScreen(1f, ny),
            if (abs(lat) < 0.1f) 1.2.dp.toPx() else 0.75.dp.toPx()
        )
        lat += 20f
    }
}

private fun quadBezier(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        u * u * p0.x + 2f * u * t * p1.x + t * t * p2.x,
        u * u * p0.y + 2f * u * t * p1.y + t * t * p2.y
    )
}

private fun resolveCountryColor(country: CountryState, owner: CountryState, state: WorldState): Color {
    // STRICT EXTINCTION OVERRIDE: ash gray across ALL map lenses (Zero Ghost Countries)
    if (country.isExtinct) return Color(0xFF3A3F47).copy(alpha = 0.85f)
    return when (state.activeLens) {
        MapLens.POLITICAL -> Color(owner.colorHex).copy(alpha = 0.90f)
        MapLens.DIPLOMATIC -> {
            val refId = state.selectedCountryId ?: "USA"
            when {
                country.id == refId -> CyanTactical.copy(alpha = 0.9f)
                state.isAtWar(refId, country.id) -> MapHostileRed.copy(alpha = 0.92f)
                state.relationBetween(refId, country.id) >= 40f -> MapEcoGreen.copy(alpha = 0.80f)
                state.relationBetween(refId, country.id) >= 5f -> Color(0xFF2B6F7A).copy(alpha = 0.80f)
                state.relationBetween(refId, country.id) >= -35f -> MapTensionOrange.copy(alpha = 0.76f)
                else -> MapHostileRed.copy(alpha = 0.76f)
            }
        }
        MapLens.ECONOMIC -> {
            val score = ((country.gdpTrillions.coerceIn(0f, 10f) / 10f) * 0.6f +
                ((country.gdpGrowthPct + 5f).coerceIn(0f, 12f) / 12f) * 0.4f).coerceIn(0f, 1f)
            when {
                country.hasRecession -> MapHostileRed.copy(alpha = 0.88f)
                score < 0.45f -> lerp(MapHostileRed, MapWarningYellow, score / 0.45f).copy(alpha = 0.86f)
                else -> lerp(MapWarningYellow, MapEcoGreen, (score - 0.45f) / 0.55f).copy(alpha = 0.88f)
            }
        }
        MapLens.STABILITY -> {
            val s = (country.stability / 100f).coerceIn(0f, 1f)
            when {
                s >= 0.65f -> lerp(Color(0xFF26A69A), MapStableBlue, (s - 0.65f) / 0.35f).copy(alpha = 0.88f)
                s >= 0.40f -> lerp(MapWarningYellow, Color(0xFF26A69A), (s - 0.40f) / 0.25f).copy(alpha = 0.86f)
                else -> lerp(MapHostileRed, MapWarningYellow, s / 0.40f).copy(alpha = 0.88f)
            }
        }
        MapLens.ENVIRONMENTAL -> {
            val e = (country.ecosystemHealth / 100f).coerceIn(0f, 1f)
            if (e < 0.5f) lerp(MapHostileRed, MapWarningYellow, e / 0.5f).copy(alpha = 0.88f)
            else lerp(MapWarningYellow, MapEcoGreen, (e - 0.5f) / 0.5f).copy(alpha = 0.90f)
        }
        MapLens.TECH -> {
            val t = (country.techLevel / 100f).coerceIn(0f, 1f)
            when {
                t < 0.25f -> Color(0xFF8D5524).copy(alpha = 0.88f) // Primitive
                t < 0.50f -> lerp(Color(0xFFFF8F00), Color(0xFFFFD54F), (t - 0.25f) / 0.25f).copy(alpha = 0.86f)
                t < 0.80f -> lerp(Color(0xFF00ACC1), Color(0xFF2979FF), (t - 0.50f) / 0.30f).copy(alpha = 0.88f)
                else -> lerp(Color(0xFF7C4DFF), Color(0xFF00E676), (t - 0.80f) / 0.20f).copy(alpha = 0.92f)
            }
        }
    }
}

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = SurfaceBase.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, SurfaceBorder)
    ) {
        IconButton(onClick = onClick, modifier = Modifier.testTag(testTag)) {
            Icon(icon, contentDescription = contentDesc, tint = TextPrimary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun MapLensLegend(lens: MapLens, modifier: Modifier = Modifier) {
    val items: List<Pair<Color, String>> = when (lens) {
        MapLens.POLITICAL -> listOf(CyanTactical to "Sel.", RedCrisis to "Guerra", Color(0xFFFFE57F) to "Bend.")
        MapLens.DIPLOMATIC -> listOf(MapEcoGreen to "Aliado", MapTensionOrange to "Tensión", MapHostileRed to "Guerra")
        MapLens.ECONOMIC -> listOf(MapHostileRed to "Crisis", MapWarningYellow to "Media", MapEcoGreen to "Auge")
        MapLens.STABILITY -> listOf(MapStableBlue to "Estable", MapWarningYellow to "Alerta", MapHostileRed to "Caos")
        MapLens.ENVIRONMENTAL -> listOf(MapEcoGreen to "Sano", MapWarningYellow to "Estrés", MapHostileRed to "Dañado")
        MapLens.TECH -> listOf(Color(0xFF8D5524) to "Primit.", Color(0xFF00ACC1) to "Digital", EmeraldStrong to "Futuro")
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = SurfaceBase.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, SurfaceBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (color, label) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).background(color, CircleShape))
                    Spacer(Modifier.width(3.dp))
                    Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }
    }
}
