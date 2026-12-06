package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ProjectStatus
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderLight
import com.example.ui.theme.ConstructionOrange
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SkyBlueAccent
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SkyGradientMid
import com.example.ui.theme.SkyGradientTop

@Composable
fun BuildCostLogo(
    large: Boolean = false,
    darkBackground: Boolean = false,
    modifier: Modifier = Modifier
) {
    val iconSize = if (large) 64.dp else 32.dp
    val fontSize = if (large) 30.sp else 19.sp
    val primaryTextColor = if (darkBackground) Color.White else NavyPrimary

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.size(width = iconSize * 1.25f, height = iconSize)) {
            val w = size.width
            val h = size.height

            // Orange Pitched Roofline Chevron
            val roofPath = Path().apply {
                moveTo(w * 0.08f, h * 0.56f)
                lineTo(w * 0.50f, h * 0.12f)
                lineTo(w * 0.92f, h * 0.56f)
                lineTo(w * 0.92f, h * 0.41f)
                lineTo(w * 0.50f, h * 0.0f)
                lineTo(w * 0.08f, h * 0.41f)
                close()
            }
            drawPath(roofPath, color = ConstructionOrange)

            // Three sleek architectural towers beneath roofline
            val towerColor = if (darkBackground) Color.White else NavyPrimary
            // Left tower
            drawRect(
                color = towerColor.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.22f, h * 0.58f),
                size = Size(w * 0.16f, h * 0.38f)
            )
            // Center tall tower
            drawRect(
                color = towerColor,
                topLeft = Offset(w * 0.41f, h * 0.36f),
                size = Size(w * 0.19f, h * 0.60f)
            )
            // Right tower
            drawRect(
                color = towerColor.copy(alpha = 0.85f),
                topLeft = Offset(w * 0.63f, h * 0.52f),
                size = Size(w * 0.16f, h * 0.44f)
            )
            // Tiny windows on center tower
            val winColor = if (darkBackground) NavyPrimary else Color.White
            drawRect(winColor, Offset(w * 0.46f, h * 0.46f), Size(w * 0.035f, h * 0.06f))
            drawRect(winColor, Offset(w * 0.52f, h * 0.46f), Size(w * 0.035f, h * 0.06f))
            drawRect(winColor, Offset(w * 0.46f, h * 0.57f), Size(w * 0.035f, h * 0.06f))
            drawRect(winColor, Offset(w * 0.52f, h * 0.57f), Size(w * 0.035f, h * 0.06f))
        }

        if (large) Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = primaryTextColor, fontWeight = FontWeight.ExtraBold)) {
                    append("BuildCost ")
                }
                withStyle(SpanStyle(color = ConstructionOrange, fontWeight = FontWeight.ExtraBold)) {
                    append("AI")
                }
            },
            fontSize = fontSize,
            style = MaterialTheme.typography.headlineMedium
        )
    }
}

@Composable
fun BuildCostCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(cornerRadius),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            content()
        }
    } else {
        Card(
            modifier = modifier,
            shape = RoundedCornerShape(cornerRadius),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            content()
        }
    }
}

fun skyBackdropBrush(isDark: Boolean): Brush = if (isDark) {
    Brush.verticalGradient(listOf(Color(0xFF0E1B33), Color(0xFF0B1324)))
} else {
    Brush.verticalGradient(listOf(SkyGradientTop, SkyGradientMid, Color(0xFFF7F9FC)))
}

@Composable
fun ProjectThumbnailImage(
    thumbnailKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val resId = when (thumbnailKey) {
        "farm" -> R.drawable.img_farm_house_1796477211320
        "shop" -> R.drawable.img_shop_building_1796477214012
        else -> R.drawable.img_hero_villa_1796477210938
    }
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}

@Composable
fun ProjectStatusPill(status: ProjectStatus, modifier: Modifier = Modifier) {
    val (bg, fg, prefix) = when (status) {
        ProjectStatus.COMPLETED -> Triple(EmeraldSoft, EmeraldSuccess, "✓ ")
        ProjectStatus.IN_PROGRESS -> Triple(SkyBlueSoft, SkyBlueAccent, "→ ")
        ProjectStatus.PLANNING -> Triple(Color(0xFFEEF2FF), Color(0xFF4338CA), "• ")
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = "$prefix${status.label}",
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun DemoDataBadge(label: String = "Illustrative Demo Data", modifier: Modifier = Modifier) {
    Surface(
        color = AmberSoft,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = Color(0xFF92400E),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun EngineeringDisclaimerBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SkyBlueSoft,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SkyBlueAccent.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "Engineering notice",
                tint = SkyBlueAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = NavyPrimary
            )
        }
    }
}

@Composable
fun DonutCostChart(
    materialsPct: Float,
    labourPct: Float,
    othersPct: Float,
    modifier: Modifier = Modifier
) {
    val animMat by animateFloatAsState(targetValue = materialsPct, animationSpec = tween(700), label = "mat")
    val animLab by animateFloatAsState(targetValue = labourPct, animationSpec = tween(700), label = "lab")
    val animOth by animateFloatAsState(targetValue = othersPct, animationSpec = tween(700), label = "oth")

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(116.dp)
        ) {
            Canvas(modifier = Modifier.size(104.dp)) {
                val strokeWidth = 22.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                val total = (animMat + animLab + animOth).coerceAtLeast(0.01f)
                val sweep1 = (animMat / total) * 360f
                val sweep2 = (animLab / total) * 360f
                val sweep3 = (animOth / total) * 360f

                drawArc(
                    color = SkyBlueAccent,
                    startAngle = -90f,
                    sweepAngle = (sweep1 - 3f).coerceAtLeast(1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
                drawArc(
                    color = ConstructionOrange,
                    startAngle = -90f + sweep1,
                    sweepAngle = (sweep2 - 3f).coerceAtLeast(1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
                drawArc(
                    color = Color(0xFF94A3B8),
                    startAngle = -90f + sweep1 + sweep2,
                    sweepAngle = (sweep3 - 3f).coerceAtLeast(1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${(materialsPct * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Materials",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ChartLegendRow("Materials", "${(materialsPct * 100).toInt()}%", SkyBlueAccent)
            ChartLegendRow("Labour", "${(labourPct * 100).toInt()}%", ConstructionOrange)
            ChartLegendRow("Tax & Contingency", "${(othersPct * 100).toInt()}%", Color(0xFF94A3B8))
        }
    }
}

@Composable
private fun ChartLegendRow(label: String, pctText: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = pctText,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun CostSparkline(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val points = listOf(0.72f, 0.45f, 0.62f, 0.34f, 0.48f, 0.18f, 0.42f)
        val stepX = size.width / (points.size - 1)
        val path = Path()
        val fillPath = Path()

        points.forEachIndexed { i, yRatio ->
            val x = i * stepX
            val y = size.height * yRatio
            if (i == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                val prevX = (i - 1) * stepX
                val prevY = size.height * points[i - 1]
                val ctrlX = (prevX + x) / 2f
                path.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                fillPath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(SkyBlueAccent.copy(alpha = 0.25f), Color.Transparent)
            )
        )
        drawPath(
            path = path,
            color = SkyBlueAccent,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
