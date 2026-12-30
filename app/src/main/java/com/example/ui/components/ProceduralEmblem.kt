package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CountryState
import com.example.model.GovernmentType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Procedural HD emblem/flag generator linked strictly by ISO-3 code + ideology.
 * Ensures 100% of countries (including microstates, islands, and extinct zones)
 * ALWAYS render a crisp visual crest with zero missing image placeholders.
 */
@Composable
fun ProceduralCountryEmblem(
    country: CountryState,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val baseColor = if (country.isExtinct) Color(0xFF3A3F47) else Color(country.colorHex)
    val accentColor = rememberAccentColor(country)
    val secondaryColor = rememberSecondaryColor(country)
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (country.isExtinct) Color(0xFF1F2329) else baseColor.copy(alpha = 0.25f))
            .border(
                width = 1.dp,
                color = if (country.isExtinct) Color(0xFF5A626E) else accentColor.copy(alpha = 0.65f),
                shape = shape
            )
            .semantics {
                contentDescription = if (country.isExtinct) {
                    "Emblema de tierra despoblada de ${country.originalName}"
                } else {
                    "Escudo de ${country.name} (${country.government.label})"
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            if (country.isExtinct) {
                // Ash-gray barren crest with subtle crack/X
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF2B3038), Color(0xFF1B1F24))),
                    size = this.size
                )
                drawCircle(
                    color = Color(0xFF555D69),
                    radius = w * 0.28f,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.05f)
                )
                drawLine(Color(0xFF7B8594), Offset(cx - w * 0.2f, cy - h * 0.2f), Offset(cx + w * 0.2f, cy + h * 0.2f), strokeWidth = w * 0.06f)
                drawLine(Color(0xFF7B8594), Offset(cx + w * 0.2f, cy - h * 0.2f), Offset(cx - w * 0.2f, cy + h * 0.2f), strokeWidth = w * 0.06f)
                return@Canvas
            }

            // Deterministic tri-band / diagonal heraldic backdrop from ISO-3 hash
            val pattern = abs(country.id.hashCode()) % 3
            when (pattern) {
                0 -> {
                    drawRect(baseColor.copy(alpha = 0.85f), size = this.size)
                    drawRect(secondaryColor.copy(alpha = 0.6f), topLeft = Offset(0f, h * 0.36f), size = Size(w, h * 0.28f))
                }
                1 -> {
                    drawRect(
                        brush = Brush.linearGradient(listOf(baseColor, secondaryColor.copy(alpha = 0.8f))),
                        size = this.size
                    )
                }
                else -> {
                    drawRect(baseColor.copy(alpha = 0.9f), size = this.size)
                    drawRect(secondaryColor.copy(alpha = 0.7f), topLeft = Offset(0f, 0f), size = Size(w * 0.34f, h))
                }
            }

            // Soft vignette overlay
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.24f),
                topLeft = Offset(w * 0.08f, h * 0.08f),
                size = Size(w * 0.84f, h * 0.84f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                style = Stroke(width = w * 0.03f)
            )

            // Ideology emblem in center
            when (country.government) {
                GovernmentType.MONARCHY -> drawCrown(cx, cy, w * 0.26f, accentColor)
                GovernmentType.DEMOCRACY, GovernmentType.FEDERATION -> drawScalesOrShield(cx, cy, w * 0.26f, accentColor)
                GovernmentType.SOCIALISM -> drawStar(cx, cy, w * 0.26f, w * 0.11f, accentColor)
                GovernmentType.TECHNOCRACY -> drawHexOrbit(cx, cy, w * 0.26f, accentColor)
                GovernmentType.AUTHORITARIAN -> drawEagleChevron(cx, cy, w * 0.28f, accentColor)
                GovernmentType.ANARCHY -> drawAnarchyEmblem(cx, cy, w * 0.26f, Color(0xFFFF5E5E))
            }
        }

        // ISO-3 mini stamp in bottom corner so microstates & islands are unambiguously linked
        Text(
            text = country.id,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = if (country.isExtinct) 0.55f else 0.9f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                .paddingHorizontalTiny()
        )
    }
}

private fun Modifier.paddingHorizontalTiny(): Modifier = this

private fun rememberAccentColor(country: CountryState): Color = when {
    country.isExtinct -> Color(0xFF6B7280)
    country.government == GovernmentType.MONARCHY -> Color(0xFFFFD54F)
    country.government == GovernmentType.TECHNOCRACY -> Color(0xFF42F5E6)
    country.government == GovernmentType.SOCIALISM -> Color(0xFFFF7A6B)
    country.government == GovernmentType.AUTHORITARIAN -> Color(0xFFF5B759)
    country.government == GovernmentType.ANARCHY -> Color(0xFFFF4F5E)
    else -> Color(0xFFE6F4FF)
}

private fun rememberSecondaryColor(country: CountryState): Color {
    val h = abs(country.id.hashCode() * 31) % 4
    return when (h) {
        0 -> Color(0xFF102A43)
        1 -> Color(0xFF1E3A5F)
        2 -> Color(0xFF284D4A)
        else -> Color(0xFF3E2D4C)
    }
}

private fun DrawScope.drawCrown(cx: Float, cy: Float, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(cx - r, cy + r * 0.45f)
        lineTo(cx - r * 0.85f, cy - r * 0.35f)
        lineTo(cx - r * 0.35f, cy + r * 0.05f)
        lineTo(cx, cy - r * 0.6f)
        lineTo(cx + r * 0.35f, cy + r * 0.05f)
        lineTo(cx + r * 0.85f, cy - r * 0.35f)
        lineTo(cx + r, cy + r * 0.45f)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawScalesOrShield(cx: Float, cy: Float, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(cx, cy - r * 0.8f)
        lineTo(cx + r * 0.78f, cy - r * 0.38f)
        lineTo(cx + r * 0.62f, cy + r * 0.35f)
        lineTo(cx, cy + r * 0.85f)
        lineTo(cx - r * 0.62f, cy + r * 0.35f)
        lineTo(cx - r * 0.78f, cy - r * 0.38f)
        close()
    }
    drawPath(path, color = color.copy(alpha = 0.28f))
    drawPath(path, color = color, style = Stroke(width = r * 0.16f))
    drawLine(color, Offset(cx, cy - r * 0.45f), Offset(cx, cy + r * 0.45f), strokeWidth = r * 0.12f)
    drawLine(color, Offset(cx - r * 0.36f, cy - r * 0.1f), Offset(cx + r * 0.36f, cy - r * 0.1f), strokeWidth = r * 0.12f)
}

private fun DrawScope.drawStar(cx: Float, cy: Float, outerR: Float, innerR: Float, color: Color) {
    val path = Path()
    for (i in 0 until 10) {
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val rad = if (i % 2 == 0) outerR else innerR
        val x = cx + (cos(angle) * rad).toFloat()
        val y = cy + (sin(angle) * rad).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

private fun DrawScope.drawHexOrbit(cx: Float, cy: Float, r: Float, color: Color) {
    val path = Path()
    for (i in 0 until 6) {
        val angle = (-30.0 + i * 60.0) * PI / 180.0
        val x = cx + (cos(angle) * r).toFloat()
        val y = cy + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color, style = Stroke(width = r * 0.16f))
    drawCircle(color = color, radius = r * 0.25f, center = Offset(cx, cy))
}

private fun DrawScope.drawEagleChevron(cx: Float, cy: Float, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(cx - r, cy - r * 0.3f)
        lineTo(cx, cy - r * 0.65f)
        lineTo(cx + r, cy - r * 0.3f)
        lineTo(cx + r * 0.6f, cy + r * 0.25f)
        lineTo(cx, cy + r * 0.7f)
        lineTo(cx - r * 0.6f, cy + r * 0.25f)
        close()
    }
    drawPath(path, color = color.copy(alpha = 0.85f))
}

private fun DrawScope.drawAnarchyEmblem(cx: Float, cy: Float, r: Float, color: Color) {
    drawCircle(color = color, radius = r * 0.85f, center = Offset(cx, cy), style = Stroke(width = r * 0.16f))
    drawLine(color, Offset(cx, cy - r * 0.9f), Offset(cx - r * 0.5f, cy + r * 0.75f), strokeWidth = r * 0.16f)
    drawLine(color, Offset(cx, cy - r * 0.9f), Offset(cx + r * 0.5f, cy + r * 0.75f), strokeWidth = r * 0.16f)
    drawLine(color, Offset(cx - r * 0.55f, cy + r * 0.18f), Offset(cx + r * 0.55f, cy + r * 0.18f), strokeWidth = r * 0.15f)
}
