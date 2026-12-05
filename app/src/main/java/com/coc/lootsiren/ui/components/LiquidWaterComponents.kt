package com.coc.lootsiren.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coc.lootsiren.ui.theme.ObsidianBg
import com.coc.lootsiren.ui.theme.TextPrimary
import com.coc.lootsiren.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun LiquidWater3DSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 64.dp,
    height: Dp = 34.dp,
    accentColor: Color = Color(0xFF2ECC71)
) {
    val fillTarget = if (checked) 1f else 0f
    val animatedFill by animateFloatAsState(
        targetValue = fillTarget,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 240f),
        label = "switchFill"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) width - height + 4.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 280f),
        label = "switchThumb"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "switchWave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label = "switchPhase"
    )

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(CircleShape)
            .background(Color(0xFF0C121D))
            .border(
                1.2.dp,
                if (checked) accentColor.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.16f),
                CircleShape
            )
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val fillW = w * animatedFill
            if (fillW > 2f) {
                val p = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, 0f)
                    for (i in 0..16) {
                        val y = (i / 16f) * h
                        val wx = fillW + sin((y / h) * 2f * PI + wavePhase).toFloat() * 4f
                        lineTo(wx.coerceIn(0f, w), y)
                    }
                    lineTo(0f, h)
                    close()
                }
                drawPath(p, color = accentColor.copy(alpha = 0.35f))
            }
        }

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(height - 8.dp)
                .shadow(6.dp, CircleShape, spotColor = if (checked) accentColor else Color.Black)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color.White,
                            if (checked) accentColor else Color(0xFF7F8C8D)
                        )
                    )
                )
        )
    }
}

@Composable
fun LiquidWaterAdminBroadcastBanner(
    message: String,
    accentColor: Color = Color(0xFFF5B041),
    onDismiss: (() -> Unit)? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "broadcastWater")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "broadcastPhase"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF121826))
            .border(1.2.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val waterY = h * 0.62f
            val p = Path().apply {
                moveTo(0f, h)
                for (i in 0..28) {
                    val x = (i / 28f) * w
                    val y = waterY + sin((x / w) * 2.2f * PI + wavePhase).toFloat() * 5f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(p, color = accentColor.copy(alpha = 0.16f))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("ADMIN BROADCAST", color = accentColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                Text(message, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            if (onDismiss != null) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Dismiss",
                    tint = TextSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onDismiss() }
                )
            }
        }
    }
}

@Composable
fun LiquidWater3DActionButton(
    text: String,
    enabled: Boolean = true,
    primaryColor: Color = Color(0xFF2ECC71),
    secondaryColor: Color = Color(0xFFF5B041),
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "btnLiquidWave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing)),
        label = "btnPhase"
    )
    val fillTarget = if (enabled) 1f else 0.28f
    val animatedFill by animateFloatAsState(
        targetValue = fillTarget,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 240f),
        label = "btnFill"
    )
    val activeColor = if (enabled) primaryColor else Color(0xFF566573)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(if (enabled) 14.dp else 2.dp, RoundedCornerShape(18.dp), spotColor = activeColor)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0E141F))
            .border(
                1.5.dp,
                if (enabled) Brush.horizontalGradient(listOf(primaryColor, secondaryColor, primaryColor))
                else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.15f))),
                RoundedCornerShape(18.dp)
            )
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val waterTop = h * (1f - animatedFill * 0.88f)

            val backWave = Path().apply {
                moveTo(0f, h)
                val steps = 32
                for (i in 0..steps) {
                    val x = (i.toFloat() / steps) * w
                    val y = waterTop + sin((x / w) * 2.5f * PI + wavePhase + 1.5f).toFloat() * 5f
                    lineTo(x, y.coerceIn(0f, h))
                }
                lineTo(w, h)
                close()
            }
            drawPath(backWave, color = activeColor.copy(alpha = 0.45f))

            val frontWave = Path().apply {
                moveTo(0f, h)
                val steps = 32
                for (i in 0..steps) {
                    val x = (i.toFloat() / steps) * w
                    val y = waterTop + sin((x / w) * 2.5f * PI + wavePhase).toFloat() * 4.5f
                    lineTo(x, y.coerceIn(0f, h))
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                frontWave,
                brush = Brush.horizontalGradient(
                    listOf(activeColor, if (enabled) secondaryColor.copy(alpha = 0.85f) else activeColor)
                )
            )

            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.38f), Color.Transparent, Color.White.copy(alpha = 0.25f))
                ),
                topLeft = Offset(14f, 4f),
                size = Size((w - 28f).coerceAtLeast(0f), 6f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }

        Text(
            text = text,
            color = if (enabled) ObsidianBg else TextSecondary,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun LiquidWaterDownloadProgressCard(
    progress: Float,
    percent: Int,
    speedText: String,
    sizeText: String,
    accentColor: Color = Color(0xFF2ECC71)
) {
    val animatedFill by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 200f),
        label = "dlLiquidFill"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "dlWaveAnim")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "dlWavePhase"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0E141F))
            .border(1.3.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⚡ $speedText", color = Color(0xFFF5B041), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                Text(sizeText, color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("$percent%", color = accentColor, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(Color(0xFF080B12))
                    .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(17.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val fillW = w * animatedFill

                    if (fillW > 2f) {
                        val backWave = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, 0f)
                            for (i in 0..24) {
                                val y = (i / 24f) * h
                                val wx = fillW + sin((y / h) * 2f * PI + wavePhase + 1.4f).toFloat() * 7f
                                lineTo(wx.coerceIn(0f, w), y)
                            }
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(backWave, color = accentColor.copy(alpha = 0.35f))

                        val frontWave = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, 0f)
                            for (i in 0..24) {
                                val y = (i / 24f) * h
                                val wx = fillW + sin((y / h) * 2f * PI + wavePhase).toFloat() * 6f
                                lineTo(wx.coerceIn(0f, w), y)
                            }
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(
                            frontWave,
                            brush = Brush.horizontalGradient(listOf(Color(0xFF27AE60), accentColor, Color(0xFFF5B041)))
                        )

                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)),
                            topLeft = Offset(10f, 4f),
                            size = Size((fillW - 16f).coerceAtLeast(0f), h * 0.24f),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                    }
                }
                Text(
                    if (percent >= 100) "OPENING INSTALLER..." else "DOWNLOADING UPDATE • $percent%",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    letterSpacing = 0.6.sp
                )
            }
        }
    }
}

@Composable
fun IndiaServerClockBanner(
    baseServerEpochMs: Long,
    baseElapsedRealtimeMs: Long,
    accentColor: Color = Color(0xFFF5B041)
) {
    var istTimeStr by remember { mutableStateOf("--:--:-- --") }
    var istDateStr by remember { mutableStateOf("Syncing IST...") }

    LaunchedEffect(baseServerEpochMs, baseElapsedRealtimeMs) {
        val zone = java.time.ZoneId.of("Asia/Kolkata")
        val timeFmt = java.time.format.DateTimeFormatter.ofPattern("hh:mm:ss a", java.util.Locale.ENGLISH)
        val dateFmt = java.time.format.DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", java.util.Locale.ENGLISH)
        while (true) {
            val trustedEpoch = if (baseServerEpochMs > 0L) {
                baseServerEpochMs + (android.os.SystemClock.elapsedRealtime() - baseElapsedRealtimeMs)
            } else {
                System.currentTimeMillis()
            }
            val zdt = java.time.Instant.ofEpochMilli(trustedEpoch).atZone(zone)
            istTimeStr = zdt.format(timeFmt)
            istDateStr = zdt.format(dateFmt)
            kotlinx.coroutines.delay(1000L)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "istClockLiquid")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "istWave"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0C121D))
            .border(
                1.1.dp,
                Brush.horizontalGradient(listOf(Color(0xFFFF9933), Color.White.copy(alpha = 0.7f), Color(0xFF138808))),
                RoundedCornerShape(16.dp)
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val waterY = h * 0.56f
            val p = Path().apply {
                moveTo(0f, h)
                for (i in 0..30) {
                    val x = (i / 30f) * w
                    val y = waterY + sin((x / w) * 2.2f * PI + wavePhase).toFloat() * 4.5f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                p,
                brush = Brush.horizontalGradient(
                    listOf(
                        Color(0xFFFF9933).copy(alpha = 0.14f),
                        accentColor.copy(alpha = 0.12f),
                        Color(0xFF138808).copy(alpha = 0.16f)
                    )
                )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🇮🇳 INDIA SERVER CLOCK (IST)", color = accentColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp)
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50.dp))
                            .background(Color(0xFF2ECC71).copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text("SYNCED", color = Color(0xFF2ECC71), fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Text(istDateStr, color = TextSecondary, fontSize = 11.sp)
            }

            Text(
                text = istTimeStr,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
fun Android3DDigitalClockCard(
    baseServerEpochMs: Long,
    baseElapsedRealtimeMs: Long,
    updateReleasedTime: String,
    accentColor: Color = Color(0xFF2ECC71)
) {
    var digitalTime by remember { mutableStateOf("--:--:--") }
    var amPmLabel by remember { mutableStateOf("IST") }
    var dateText by remember { mutableStateOf("Syncing IST...") }

    LaunchedEffect(baseServerEpochMs, baseElapsedRealtimeMs) {
        val zone = java.time.ZoneId.of("Asia/Kolkata")
        val digFmt = java.time.format.DateTimeFormatter.ofPattern("hh:mm:ss", java.util.Locale.ENGLISH)
        val periodFmt = java.time.format.DateTimeFormatter.ofPattern("a", java.util.Locale.ENGLISH)
        val dayFmt = java.time.format.DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", java.util.Locale.ENGLISH)
        while (true) {
            val trustedEpoch = if (baseServerEpochMs > 0L) {
                baseServerEpochMs + (android.os.SystemClock.elapsedRealtime() - baseElapsedRealtimeMs)
            } else {
                System.currentTimeMillis()
            }
            val zdt = java.time.Instant.ofEpochMilli(trustedEpoch).atZone(zone)
            digitalTime = zdt.format(digFmt)
            amPmLabel = "${zdt.format(periodFmt)} • IST"
            dateText = zdt.format(dayFmt)
            kotlinx.coroutines.delay(1000L)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "dig3DClockWave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2100, easing = LinearEasing)),
        label = "dig3DPhase"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(20.dp), spotColor = accentColor)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0B111C))
            .border(
                1.3.dp,
                Brush.horizontalGradient(listOf(Color(0xFFFF9933), accentColor, Color(0xFFF5B041))),
                RoundedCornerShape(20.dp)
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val waterY = h * 0.64f
            val wavePath = Path().apply {
                moveTo(0f, h)
                for (i in 0..32) {
                    val x = (i / 32f) * w
                    val y = waterY + sin((x / w) * 2.4f * PI + wavePhase).toFloat() * 5f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                wavePath,
                brush = Brush.horizontalGradient(
                    listOf(accentColor.copy(alpha = 0.16f), Color(0xFFF5B041).copy(alpha = 0.14f))
                )
            )
            // 3D Top Gloss Highlight
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.Transparent)),
                topLeft = Offset(16f, 4f),
                size = Size((w - 32f).coerceAtLeast(0f), 4f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "🇮🇳 3D ANDROID CLOCK",
                    color = Color(0xFFF5B041),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    dateText,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = digitalTime,
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentColor.copy(alpha = 0.20f))
                            .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(amPmLabel, color = accentColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("UPDATE RELEASED", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = updateReleasedTime.ifBlank { "Live Now • IST" },
                        color = Color(0xFF5DADE2),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun Mandatory3DWaterSphereHero(
    versionLabel: String,
    accentColor: Color = Color(0xFF2ECC71)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mand3DSphere")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "mandWavePhase"
    )
    val bobOffset by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mandBob"
    )

    Box(
        modifier = Modifier
            .offset(y = bobOffset.dp)
            .size(124.dp)
            .shadow(22.dp, CircleShape, spotColor = accentColor)
            .clip(CircleShape)
            .background(Color(0xFF0C1320))
            .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFF5B041), accentColor)), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val waterTop = h * 0.46f

            val backWave = Path().apply {
                moveTo(0f, h)
                for (i in 0..28) {
                    val x = (i / 28f) * w
                    val y = waterTop + sin((x / w) * 2.2f * PI + wavePhase + 1.4f).toFloat() * 7f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(backWave, color = Color(0xFFF5B041).copy(alpha = 0.28f))

            val frontWave = Path().apply {
                moveTo(0f, h)
                for (i in 0..28) {
                    val x = (i / 28f) * w
                    val y = waterTop + 5f + sin((x / w) * 2.2f * PI + wavePhase).toFloat() * 6.5f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                frontWave,
                brush = Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.65f), accentColor.copy(alpha = 0.25f)))
            )

            // 3D Glossy Droplet Highlight
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.48f), Color.Transparent)),
                radius = w * 0.21f,
                center = Offset(w * 0.33f, h * 0.26f)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("⬇", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
            Text(versionLabel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
fun Android3DDigitalClockCard(
    baseServerEpochMs: Long,
    baseElapsedRealtimeMs: Long,
    updateReleasedTime: String,
    accentColor: Color = Color(0xFF2ECC71)
) {
    var digitalTime by remember { mutableStateOf("--:--:--") }
    var amPmLabel by remember { mutableStateOf("IST") }
    var dateText by remember { mutableStateOf("Syncing IST...") }

    LaunchedEffect(baseServerEpochMs, baseElapsedRealtimeMs) {
        val zone = java.time.ZoneId.of("Asia/Kolkata")
        val digFmt = java.time.format.DateTimeFormatter.ofPattern("hh:mm:ss", java.util.Locale.ENGLISH)
        val periodFmt = java.time.format.DateTimeFormatter.ofPattern("a", java.util.Locale.ENGLISH)
        val dayFmt = java.time.format.DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", java.util.Locale.ENGLISH)
        while (true) {
            val trustedEpoch = if (baseServerEpochMs > 0L) {
                baseServerEpochMs + (android.os.SystemClock.elapsedRealtime() - baseElapsedRealtimeMs)
            } else {
                System.currentTimeMillis()
            }
            val zdt = java.time.Instant.ofEpochMilli(trustedEpoch).atZone(zone)
            digitalTime = zdt.format(digFmt)
            amPmLabel = "${zdt.format(periodFmt)} • IST"
            dateText = zdt.format(dayFmt)
            kotlinx.coroutines.delay(1000L)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "dig3DClockWave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2100, easing = LinearEasing)),
        label = "dig3DPhase"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(20.dp), spotColor = accentColor)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0B111C))
            .border(
                1.3.dp,
                Brush.horizontalGradient(listOf(Color(0xFFFF9933), accentColor, Color(0xFFF5B041))),
                RoundedCornerShape(20.dp)
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val waterY = h * 0.64f
            val wavePath = Path().apply {
                moveTo(0f, h)
                for (i in 0..32) {
                    val x = (i / 32f) * w
                    val y = waterY + sin((x / w) * 2.4f * PI + wavePhase).toFloat() * 5f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                wavePath,
                brush = Brush.horizontalGradient(
                    listOf(accentColor.copy(alpha = 0.16f), Color(0xFFF5B041).copy(alpha = 0.14f))
                )
            )
            // 3D Top Gloss Highlight
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.Transparent)),
                topLeft = Offset(16f, 4f),
                size = Size((w - 32f).coerceAtLeast(0f), 4f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "🇮🇳 3D ANDROID CLOCK",
                    color = Color(0xFFF5B041),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    dateText,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = digitalTime,
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentColor.copy(alpha = 0.20f))
                            .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(amPmLabel, color = accentColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("UPDATE RELEASED", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = updateReleasedTime.ifBlank { "Live Now • IST" },
                        color = Color(0xFF5DADE2),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun Mandatory3DWaterSphereHero(
    versionLabel: String,
    accentColor: Color = Color(0xFF2ECC71)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mand3DSphere")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "mandWavePhase"
    )
    val bobOffset by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mandBob"
    )

    Box(
        modifier = Modifier
            .offset(y = bobOffset.dp)
            .size(124.dp)
            .shadow(22.dp, CircleShape, spotColor = accentColor)
            .clip(CircleShape)
            .background(Color(0xFF0C1320))
            .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFF5B041), accentColor)), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val waterTop = h * 0.46f

            val backWave = Path().apply {
                moveTo(0f, h)
                for (i in 0..28) {
                    val x = (i / 28f) * w
                    val y = waterTop + sin((x / w) * 2.2f * PI + wavePhase + 1.4f).toFloat() * 7f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(backWave, color = Color(0xFFF5B041).copy(alpha = 0.28f))

            val frontWave = Path().apply {
                moveTo(0f, h)
                for (i in 0..28) {
                    val x = (i / 28f) * w
                    val y = waterTop + 5f + sin((x / w) * 2.2f * PI + wavePhase).toFloat() * 6.5f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                frontWave,
                brush = Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.65f), accentColor.copy(alpha = 0.25f)))
            )

            // 3D Glossy Droplet Highlight
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.48f), Color.Transparent)),
                radius = w * 0.21f,
                center = Offset(w * 0.33f, h * 0.26f)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("⬇", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
            Text(versionLabel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
fun Android3DDigitalClockCard(
    baseServerEpochMs: Long,
    baseElapsedRealtimeMs: Long,
    updateReleasedTime: String,
    accentColor: Color = Color(0xFF2ECC71)
) {
    var digitalTime by remember { mutableStateOf("--:--:--") }
    var amPmLabel by remember { mutableStateOf("IST") }
    var dateText by remember { mutableStateOf("Syncing IST...") }

    LaunchedEffect(baseServerEpochMs, baseElapsedRealtimeMs) {
        val zone = java.time.ZoneId.of("Asia/Kolkata")
        val digFmt = java.time.format.DateTimeFormatter.ofPattern("hh:mm:ss", java.util.Locale.ENGLISH)
        val periodFmt = java.time.format.DateTimeFormatter.ofPattern("a", java.util.Locale.ENGLISH)
        val dayFmt = java.time.format.DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", java.util.Locale.ENGLISH)
        while (true) {
            val trustedEpoch = if (baseServerEpochMs > 0L) {
                baseServerEpochMs + (android.os.SystemClock.elapsedRealtime() - baseElapsedRealtimeMs)
            } else {
                System.currentTimeMillis()
            }
            val zdt = java.time.Instant.ofEpochMilli(trustedEpoch).atZone(zone)
            digitalTime = zdt.format(digFmt)
            amPmLabel = "${zdt.format(periodFmt)} • IST"
            dateText = zdt.format(dayFmt)
            kotlinx.coroutines.delay(1000L)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "dig3DClockWave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2100, easing = LinearEasing)),
        label = "dig3DPhase"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(20.dp), spotColor = accentColor)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0B111C))
            .border(
                1.3.dp,
                Brush.horizontalGradient(listOf(Color(0xFFFF9933), accentColor, Color(0xFFF5B041))),
                RoundedCornerShape(20.dp)
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val waterY = h * 0.64f
            val wavePath = Path().apply {
                moveTo(0f, h)
                for (i in 0..32) {
                    val x = (i / 32f) * w
                    val y = waterY + sin((x / w) * 2.4f * PI + wavePhase).toFloat() * 5f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                wavePath,
                brush = Brush.horizontalGradient(
                    listOf(accentColor.copy(alpha = 0.16f), Color(0xFFF5B041).copy(alpha = 0.14f))
                )
            )
            // 3D Top Gloss Highlight
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.Transparent)),
                topLeft = Offset(16f, 4f),
                size = Size((w - 32f).coerceAtLeast(0f), 4f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "🇮🇳 3D ANDROID CLOCK",
                    color = Color(0xFFF5B041),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    dateText,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = digitalTime,
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentColor.copy(alpha = 0.20f))
                            .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(amPmLabel, color = accentColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("UPDATE RELEASED", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = updateReleasedTime.ifBlank { "Live Now • IST" },
                        color = Color(0xFF5DADE2),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun Mandatory3DWaterSphereHero(
    versionLabel: String,
    accentColor: Color = Color(0xFF2ECC71)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mand3DSphere")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "mandWavePhase"
    )
    val bobOffset by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mandBob"
    )

    Box(
        modifier = Modifier
            .offset(y = bobOffset.dp)
            .size(124.dp)
            .shadow(22.dp, CircleShape, spotColor = accentColor)
            .clip(CircleShape)
            .background(Color(0xFF0C1320))
            .border(2.dp, Brush.verticalGradient(listOf(Color(0xFFF5B041), accentColor)), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val waterTop = h * 0.46f

            val backWave = Path().apply {
                moveTo(0f, h)
                for (i in 0..28) {
                    val x = (i / 28f) * w
                    val y = waterTop + sin((x / w) * 2.2f * PI + wavePhase + 1.4f).toFloat() * 7f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(backWave, color = Color(0xFFF5B041).copy(alpha = 0.28f))

            val frontWave = Path().apply {
                moveTo(0f, h)
                for (i in 0..28) {
                    val x = (i / 28f) * w
                    val y = waterTop + 5f + sin((x / w) * 2.2f * PI + wavePhase).toFloat() * 6.5f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                frontWave,
                brush = Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.65f), accentColor.copy(alpha = 0.25f)))
            )

            // 3D Glossy Droplet Highlight
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.48f), Color.Transparent)),
                radius = w * 0.21f,
                center = Offset(w * 0.33f, h * 0.26f)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("⬇", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
            Text(versionLabel, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
fun Broadcast3DBubblePhysicsCard(
    message: String,
    accentColor: Color = Color(0xFFF5B041),
    onOpenPopup: (() -> Unit)? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "bcast3DBubblePhys")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "bcastBubblePhase"
    )
    val verticalPulse by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bcastUpDownPulse"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .offset(y = verticalPulse.dp)
            .shadow(16.dp, RoundedCornerShape(20.dp), spotColor = accentColor)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0E1523))
            .border(
                1.3.dp,
                Brush.horizontalGradient(listOf(accentColor, Color(0xFF2ECC71), accentColor)),
                RoundedCornerShape(20.dp)
            )
            .clickable(enabled = onOpenPopup != null) { onOpenPopup?.invoke() }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val baseWaterY = h * 0.62f

            val wave = Path().apply {
                moveTo(0f, h)
                for (i in 0..32) {
                    val x = (i / 32f) * w
                    val y = baseWaterY + sin((x / w) * 2.4f * PI + phase).toFloat() * 5f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(wave, color = accentColor.copy(alpha = 0.16f))

            // 3D Bubbles moving up and down with sinusoidal buoyancy
            val bubbles = listOf(
                Triple(0.14f, 6f, 1.0f),
                Triple(0.36f, 8.5f, 2.2f),
                Triple(0.62f, 5.5f, 3.6f),
                Triple(0.84f, 7.5f, 4.8f)
            )
            bubbles.forEach { (xf, r, offsetSeed) ->
                val bx = w * xf
                val normOsc = ((sin((phase + offsetSeed).toDouble()) + 1.0) * 0.5).toFloat()
                val by = (h * 0.84f) - normOsc * (h * 0.66f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = 0.55f),
                            accentColor.copy(alpha = 0.42f),
                            Color(0xFF2ECC71).copy(alpha = 0.12f)
                        ),
                        center = Offset(bx - r * 0.25f, by - r * 0.25f),
                        radius = r * 1.3f
                    ),
                    radius = r,
                    center = Offset(bx, by)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .shadow(8.dp, CircleShape, spotColor = accentColor)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.35f), accentColor.copy(alpha = 0.28f)))
                    )
                    .border(1.dp, accentColor.copy(alpha = 0.8f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "LIVE BROADCAST • 3D BUBBLE STREAM",
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.7.sp
                )
                Text(
                    message,
                    color = TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
