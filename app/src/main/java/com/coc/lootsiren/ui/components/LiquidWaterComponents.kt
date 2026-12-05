package com.coc.lootsiren.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coc.lootsiren.ui.theme.ObsidianBg
import com.coc.lootsiren.ui.theme.TextPrimary
import com.coc.lootsiren.ui.theme.TextSecondary
import com.coc.lootsiren.utils.AppUtils
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun LiquidWaterLootSlider(
    title: String,
    value: Int,
    minVal: Int = 200_000,
    maxVal: Int = 1_200_000,
    step: Int = 50_000,
    waterColor: Color,
    tickLabels: List<String> = listOf("2L", "4L", "6L", "8L", "10L", "10L+"),
    onValueChange: (Int) -> Unit
) {
    val fraction = ((value - minVal).toFloat() / (maxVal - minVal).coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f),
        label = "liquidLevel"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "waveAnim")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    fun updateFromOffsetX(offsetX: Float) {
        val ratio = (offsetX / trackWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val raw = minVal + ratio * (maxVal - minVal)
        val snapped = ((raw / step).toInt() * step).coerceIn(minVal, maxVal)
        onValueChange(snapped)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .background(waterColor.copy(alpha = 0.18f))
                    .border(1.dp, waterColor.copy(alpha = 0.6f), RoundedCornerShape(50.dp))
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text(
                    if (value >= 1_050_000 && maxVal == 1_200_000) "10L+ (${AppUtils.formatCompact(value)})"
                    else AppUtils.formatCompact(value),
                    color = waterColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
            }
        }

        // Top Milestone Labels: 2 Lakh | 4 Lakh | 6 Lakh | 8 Lakh | 10 Lakh | 10 Lakh+
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            tickLabels.forEachIndexed { idx, label ->
                val tickThreshold = idx.toFloat() / (tickLabels.size - 1).coerceAtLeast(1)
                val active = animatedFraction >= tickThreshold - 0.05f
                Text(
                    text = label,
                    color = if (active) waterColor else TextSecondary.copy(alpha = 0.65f),
                    fontSize = 10.5.sp,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium
                )
            }
        }

        // 3D Real-Physics Liquid Wave Tube
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat() }
                .clip(RoundedCornerShape(17.dp))
                .background(Color(0xFF0A0E16))
                .border(1.dp, waterColor.copy(alpha = 0.45f), RoundedCornerShape(17.dp))
                .pointerInput(minVal, maxVal) {
                    detectTapGestures { offset -> updateFromOffsetX(offset.x) }
                }
                .pointerInput(minVal, maxVal) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        updateFromOffsetX(change.position.x)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val fillW = w * animatedFraction

                val clipR = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = 0f, top = 0f, right = w, bottom = h,
                            cornerRadius = CornerRadius(h / 2f, h / 2f)
                        )
                    )
                }

                clipPath(clipR) {
                    if (fillW > 2f) {
                        // Back deeper wave
                        val backWave = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, 0f)
                            val steps = 28
                            for (i in 0..steps) {
                                val y = (i.toFloat() / steps) * h
                                val waveX = fillW + sin((y / h) * 2f * PI + wavePhase + 1.4f).toFloat() * 7f
                                lineTo(waveX.coerceIn(0f, w), y)
                            }
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(
                            path = backWave,
                            color = waterColor.copy(alpha = 0.35f)
                        )

                        // Front glossy 3D liquid wave
                        val frontWave = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, 0f)
                            val steps = 28
                            for (i in 0..steps) {
                                val y = (i.toFloat() / steps) * h
                                val waveX = fillW + sin((y / h) * 2f * PI + wavePhase).toFloat() * 6f
                                lineTo(waveX.coerceIn(0f, w), y)
                            }
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(
                            path = frontWave,
                            brush = Brush.verticalGradient(
                                listOf(
                                    waterColor.copy(alpha = 0.95f),
                                    waterColor.copy(alpha = 0.65f),
                                    waterColor.copy(alpha = 0.90f)
                                )
                            )
                        )

                        // 3D Top Glass Specular Reflection Line
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                listOf(Color.White.copy(alpha = 0.42f), Color.Transparent)
                            ),
                            topLeft = Offset(8f, 4f),
                            size = Size((fillW - 14f).coerceAtLeast(0f), h * 0.24f),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidWater3DSwitch(
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 320f),
        label = "waterSwitchSpring"
    )
    val trackBg by animateColorAsState(
        targetValue = if (checked) accentColor.copy(alpha = 0.32f) else Color(0xFF141A24),
        label = "waterSwitchBg"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "switchWave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "switchWavePhase"
    )

    Box(
        modifier = Modifier
            .width(58.dp)
            .height(32.dp)
            .clip(CircleShape)
            .background(trackBg)
            .border(
                1.2.dp,
                if (checked) accentColor else Color.White.copy(alpha = 0.18f),
                CircleShape
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        // Liquid wave fill inside toggle capsule
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fillWidth = size.width * thumbProgress
            if (fillWidth > 2f) {
                val p = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(0f, 0f)
                    for (i in 0..16) {
                        val y = (i / 16f) * size.height
                        val wx = fillWidth + sin((y / size.height) * 2f * PI + phase).toFloat() * 3.5f
                        lineTo(wx.coerceIn(0f, size.width), y)
                    }
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(p, color = accentColor.copy(alpha = 0.45f))
            }
        }

        // 3D Glossy Water-Drop Thumb
        Box(
            modifier = Modifier
                .offset(x = (26f * thumbProgress).dp)
                .size(26.dp)
                .shadow(6.dp, CircleShape, spotColor = accentColor)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = if (checked) listOf(Color.White, accentColor)
                        else listOf(Color(0xFFBDC3C7), Color(0xFF566573)),
                        center = Offset(10f, 8f),
                        radius = 34f
                    )
                )
        )
    }
}

@Composable
fun LiquidWaterAdminBroadcastBanner(
    title: String,
    message: String,
    accentColor: Color = Color(0xFFF5B041)
) {
    if (message.isBlank()) return

    val infiniteTransition = rememberInfiniteTransition(label = "broadcastLiquid")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "broadcastWavePhase"
    )
    val sloshShift by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "broadcastSlosh"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(18.dp), spotColor = accentColor)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0C111B))
            .border(
                1.3.dp,
                Brush.horizontalGradient(listOf(accentColor, Color(0xFF2ECC71), accentColor)),
                RoundedCornerShape(18.dp)
            )
    ) {
        // Real-time 3D liquid water slosh background inside the broadcast card
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val baseWaterLevel = h * 0.42f + sloshShift

            val backWave = Path().apply {
                moveTo(0f, h)
                val steps = 36
                for (i in 0..steps) {
                    val x = (i.toFloat() / steps) * w
                    val y = baseWaterLevel + sin((x / w) * 2.5f * PI + wavePhase + 1.3f).toFloat() * 7f
                    lineTo(x, y.coerceIn(0f, h))
                }
                lineTo(w, h)
                close()
            }
            drawPath(backWave, color = accentColor.copy(alpha = 0.14f))

            val frontWave = Path().apply {
                moveTo(0f, h)
                val steps = 36
                for (i in 0..steps) {
                    val x = (i.toFloat() / steps) * w
                    val y = baseWaterLevel + 4f + sin((x / w) * 2.5f * PI + wavePhase).toFloat() * 6f
                    lineTo(x, y.coerceIn(0f, h))
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                frontWave,
                brush = Brush.verticalGradient(
                    listOf(
                        accentColor.copy(alpha = 0.26f),
                        Color(0xFF2ECC71).copy(alpha = 0.16f),
                        Color.Transparent
                    )
                )
            )

            // 3D Top Glass Specular Rim Highlight
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.25f), Color.Transparent, Color.White.copy(alpha = 0.20f))
                ),
                topLeft = Offset(12f, 3f),
                size = Size((w - 24f).coerceAtLeast(0f), 4f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(accentColor.copy(alpha = 0.24f))
                        .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(50.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        "📢 ${title.ifBlank { "ADMIN BROADCAST" }}",
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp
                    )
                }
                Spacer(Modifier.weight(1f))
                Text("LIVE", color = Color(0xFF2ECC71), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }

            Text(
                text = message,
                color = TextPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 17.sp
            )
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
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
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

            // 3D Glossy Top Specular Highlight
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

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E141F)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.3.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

                        // 3D Glass Highlight Line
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
