package com.holoraperformance.shielddns.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.holoraperformance.shielddns.ui.theme.ShieldAmber
import com.holoraperformance.shielddns.ui.theme.ShieldBlue
import com.holoraperformance.shielddns.ui.theme.ShieldPrimary
import com.holoraperformance.shielddns.ui.theme.ShieldRed

/** A titled surface card used throughout the app. */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            if (title != null) {
                Text(title, style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface)
                androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
            }
            content()
        }
    }
}

/** A small coloured risk-score badge. */
@Composable
fun RiskBadge(score: Int) {
    val color = when {
        score >= 80 -> ShieldRed
        score >= 60 -> ShieldAmber
        score >= 30 -> ShieldBlue
        else -> ShieldPrimary
    }
    Box(
        Modifier
            .background(color.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text("$score", color = color, fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelSmall)
    }
}

/** A coloured status dot + label row. */
@Composable
fun StatusRow(label: String, color: Color, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(color, RoundedCornerShape(5.dp)))
            androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface)
        }
        Text(value, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * The animated shield, drawn with Compose Canvas (no Lottie asset dependency).
 * States: idle (gentle pulse), active (brighter pulse), dim (when off).
 */
@Composable
fun ShieldEmblem(size: Dp, active: Boolean) {
    val transition = rememberInfiniteTransition(label = "shield")
    val pulse by transition.animateFloat(
        initialValue = if (active) 0.96f else 0.99f,
        targetValue = if (active) 1.04f else 1.01f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "pulse",
    )
    val ringColor = if (active) ShieldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.size(size).scale(pulse)) {
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                moveTo(w * 0.5f, h * 0.06f)
                lineTo(w * 0.85f, h * 0.20f)
                lineTo(w * 0.85f, h * 0.55f)
                cubicTo(w * 0.85f, h * 0.78f, w * 0.70f, h * 0.92f, w * 0.5f, h * 0.97f)
                cubicTo(w * 0.30f, h * 0.92f, w * 0.15f, h * 0.78f, w * 0.15f, h * 0.55f)
                lineTo(w * 0.15f, h * 0.20f)
                close()
            }
            drawPath(path, color = ringColor.copy(alpha = if (active) 0.16f else 0.08f))
            drawPath(path, color = ringColor, style = Stroke(width = w * 0.035f))
            // Check mark.
            if (active) {
                val check = Path().apply {
                    moveTo(w * 0.36f, h * 0.52f)
                    lineTo(w * 0.46f, h * 0.62f)
                    lineTo(w * 0.66f, h * 0.40f)
                }
                drawPath(check, color = ShieldPrimary, style = Stroke(width = w * 0.05f))
            } else {
                drawCircle(ringColor, radius = w * 0.03f, center = Offset(w * 0.5f, h * 0.5f))
            }
        }
    }
}
