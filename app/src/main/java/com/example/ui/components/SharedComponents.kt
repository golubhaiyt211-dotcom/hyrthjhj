package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.data.AnalyticsPoint
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.PulseMagenta
import kotlin.math.max

fun resolveCoverRes(coverKey: String): Int = when (coverKey) {
    "sunset_dance" -> R.drawable.img_reel_sunset_dance_1798288897058
    "studio_desk" -> R.drawable.img_reel_studio_desk_1798288897885
    "hero" -> R.drawable.img_creator_hero_1798288897525
    else -> R.drawable.img_reel_neon_city_1798288897463
}

@Composable
fun ReelMediaImage(
    coverKey: String,
    mediaUri: String = "",
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val fallbackRes = resolveCoverRes(coverKey)
    val isPreview = LocalInspectionMode.current
    val previewPainter = if (isPreview) painterResource(fallbackRes) else null

    val request = remember(context, fallbackRes, mediaUri) {
        val data: Any = if (mediaUri.isNotBlank()) mediaUri else fallbackRes
        ImageRequest.Builder(context)
            .data(data)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .precision(Precision.INEXACT)
            .allowHardware(true)
            .crossfade(140)
            .build()
    }

    AsyncImage(
        model = if (isPreview) fallbackRes else request,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = painterResource(fallbackRes),
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun CreatorAvatar(
    avatarKey: String,
    avatarUri: String = "",
    displayName: String,
    size: Dp = 44.dp,
    showVerifiedRing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ringModifier = if (showVerifiedRing) {
        modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(PulseCoral, PulseMagenta, PulseAmber)
                )
            )
            .padding(2.dp)
            .clip(CircleShape)
    } else {
        modifier
            .size(size)
            .clip(CircleShape)
    }

    Box(modifier = ringModifier, contentAlignment = Alignment.Center) {
        ReelMediaImage(
            coverKey = avatarKey,
            mediaUri = avatarUri,
            contentDescription = "$displayName avatar",
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        )
    }
}

@Composable
fun PulseGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val disabledBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val gradient = remember(enabled, disabledBg) {
        Brush.horizontalGradient(
            colors = if (enabled) listOf(PulseCoral, PulseMagenta) else listOf(disabledBg, disabledBg)
        )
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.height(52.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StatMetricCard(
    label: String,
    value: String,
    delta: String? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (!delta.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = delta,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun AnalyticsReachChart(
    points: List<AnalyticsPoint>,
    showRevenue: Boolean,
    modifier: Modifier = Modifier
) {
    val barColor = if (showRevenue) PulseAmber else PulseCoral
    val lineColor = if (showRevenue) PulseCoral else PulseMagenta
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier) {
        // Cached drawWithCache eliminates per-frame Path & Brush allocations while scrolling
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .drawWithCache {
                    if (points.isEmpty()) {
                        return@drawWithCache onDrawBehind { }
                    }
                    val maxVal = max(
                        1.0,
                        points.maxOf { if (showRevenue) it.revenueUsd else it.reach.toDouble() }
                    )
                    val stepX = size.width / points.size
                    val barWidth = stepX * 0.48f
                    val chartBottom = size.height - 12f
                    val chartHeight = chartBottom - 16f
                    val strokeStyle = Stroke(width = 5f, cap = StrokeCap.Round)
                    val corner = CornerRadius(14f, 14f)

                    val bars = points.mapIndexed { idx, pt ->
                        val raw = if (showRevenue) pt.revenueUsd else pt.reach.toDouble()
                        val frac = (raw / maxVal).toFloat().coerceIn(0.06f, 1f)
                        val barH = frac * chartHeight
                        val left = idx * stepX + (stepX - barWidth) / 2f
                        val top = chartBottom - barH
                        Triple(
                            Offset(left, top),
                            Size(barWidth, barH),
                            Brush.verticalGradient(
                                colors = listOf(barColor, barColor.copy(alpha = 0.25f)),
                                startY = top,
                                endY = chartBottom
                            )
                        )
                    }

                    val linePath = Path().apply {
                        points.forEachIndexed { idx, pt ->
                            val cx = idx * stepX + stepX / 2f
                            val engFrac = (pt.engagementRate / 16.0).toFloat().coerceIn(0.1f, 0.95f)
                            val ly = chartBottom - engFrac * chartHeight
                            if (idx == 0) moveTo(cx, ly) else lineTo(cx, ly)
                        }
                    }

                    onDrawBehind {
                        for (i in 0..3) {
                            val y = 16f + (chartHeight / 3f) * i
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.5f
                            )
                        }
                        bars.forEach { (topLeft, barSize, brush) ->
                            drawRoundRect(
                                brush = brush,
                                topLeft = topLeft,
                                size = barSize,
                                cornerRadius = corner
                            )
                        }
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = strokeStyle
                        )
                    }
                }
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun VerifiedCreatorTag(
    handle: String,
    verified: Boolean,
    color: Color = Color.White
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = handle,
            style = MaterialTheme.typography.labelLarge,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (verified) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = "Verified creator",
                tint = PulseAmber,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun EmptySectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(20.dp)
            ),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format("%.1fK", count / 1_000.0)
    else -> count.toString()
}

@Composable
fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Box(
            modifier = Modifier
                .height(48.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
