package com.coc.lootsiren.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.coc.lootsiren.ui.components.LiquidWater3DActionButton
import com.coc.lootsiren.ui.components.LiquidWater3DSwitch
import com.coc.lootsiren.ui.theme.*
import com.coc.lootsiren.utils.AppUtils
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun OnboardingContainer(onFinishOnboarding: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var step by remember { mutableIntStateOf(0) } // 0..2 = 3D Tour, 3 = 3D Water-Drop Permissions, 4 = 3D Terms & Privacy Policy
    var hasOverlay by remember { mutableStateOf(AppUtils.hasOverlayPermission(context)) }
    var hasNotif by remember { mutableStateOf(AppUtils.hasNotificationPermission(context)) }
    var hasUsage by remember { mutableStateOf(AppUtils.hasUsageStatsPermission(context)) }
    var hasBattery by remember { mutableStateOf(AppUtils.isBatteryOptimizedIgnored(context)) }
    var termsAccepted by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        hasNotif = AppUtils.hasNotificationPermission(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlay = AppUtils.hasOverlayPermission(context)
                hasNotif = AppUtils.hasNotificationPermission(context)
                hasUsage = AppUtils.hasUsageStatsPermission(context)
                hasBattery = AppUtils.isBatteryOptimizedIgnored(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "onboardWaterBg")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "bgWave"
    )
    val dropFloat by infiniteTransition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dropFloat"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Ambient 3D Liquid Wave Backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val baseLevel = h * 0.84f

            val wave1 = Path().apply {
                moveTo(0f, h)
                for (i in 0..40) {
                    val x = (i / 40f) * w
                    val y = baseLevel + sin((x / w) * 2f * PI + wavePhase).toFloat() * 18f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(wave1, color = ClashGold.copy(alpha = 0.08f))

            val wave2 = Path().apply {
                moveTo(0f, h)
                for (i in 0..40) {
                    val x = (i / 40f) * w
                    val y = baseLevel + 14f + sin((x / w) * 2.4f * PI + wavePhase + 1.4f).toFloat() * 14f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(wave2, color = EmeraldGreen.copy(alpha = 0.09f))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top 3D Liquid Progress Stepper
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "LOOTSIREN CoC • SETUP ${step + 1}/5",
                        color = ClashGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    if (step < 3) {
                        Text(
                            "Skip Tour →",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { step = 3 }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    for (i in 0..4) {
                        val active = i <= step
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) Brush.horizontalGradient(listOf(ClashGold, EmeraldGreen))
                                    else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.12f)))
                                )
                        )
                    }
                }
            }

            // Step Content
            when (step) {
                0 -> Tour3DWaterSlide(
                    icon = Icons.Default.Radar,
                    accent = ClashGold,
                    dropOffsetY = dropFloat,
                    wavePhase = wavePhase,
                    badge = "3D OPTICAL RADAR",
                    title = "Zero-Delay Loot Detection",
                    description = "LootSiren CoC reads Gold, Elixir & Dark Elixir numbers in real time at 120Hz using Google ML Kit OCR — completely offline on your phone."
                )
                1 -> Tour3DWaterSlide(
                    icon = Icons.Default.NotificationsActive,
                    accent = EmeraldGreen,
                    dropOffsetY = dropFloat,
                    wavePhase = wavePhase,
                    badge = "INSTANT JACKPOT ALERTS",
                    title = "Sirens, Voice & Flash Alerts",
                    description = "Tap 'Next' in Clash of Clans without staring at numbers. The moment a 10L+ jackpot base appears, Police/Nuclear sirens, TTS Voice & LED Flash alert you instantly."
                )
                2 -> Tour3DWaterSlide(
                    icon = Icons.Default.Shield,
                    accent = DarkElixirBlue,
                    dropOffsetY = dropFloat,
                    wavePhase = wavePhase,
                    badge = "100% FAIR-PLAY SAFE",
                    title = "Anti-Game-Booster Overlay Shield",
                    description = "Built with a floating 3D HUD & system overlay shield that stays visible over Clash of Clans without ever touching game files or automating clicks."
                )
                3 -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Required Permissions", color = TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Grant these 3D water-drop permissions so the floating radar stays active over Clash of Clans.",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )

                        WaterDropPermissionCard(
                            title = "Display Over Other Apps (Required)",
                            subtitle = "Shows floating radar pill & crop box inside CoC",
                            granted = hasOverlay,
                            accent = ClashGold,
                            wavePhase = wavePhase,
                            onGrant = { AppUtils.openOverlaySettings(context) }
                        )

                        WaterDropPermissionCard(
                            title = "Notifications & Siren Alerts",
                            subtitle = "Keeps live radar controls in top notification bar",
                            granted = hasNotif,
                            accent = EmeraldGreen,
                            wavePhase = wavePhase,
                            onGrant = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        )

                        WaterDropPermissionCard(
                            title = "Usage Access (Game Detector)",
                            subtitle = "Detects Clash of Clans foreground session",
                            granted = hasUsage,
                            accent = ElixirPurple,
                            wavePhase = wavePhase,
                            onGrant = { AppUtils.openUsageStatsSettings(context) }
                        )

                        WaterDropPermissionCard(
                            title = "Unrestricted Background Battery",
                            subtitle = "Prevents Android from killing siren during clouding",
                            granted = hasBattery,
                            accent = DarkElixirBlue,
                            wavePhase = wavePhase,
                            onGrant = { AppUtils.requestIgnoreBatteryOptimization(context) }
                        )
                    }
                }
                4 -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Terms & Privacy Policy", color = TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Please review our Fair-Play Terms & Zero-Data Privacy Policy before entering the dashboard.",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )

                        WaterDropPolicyCard(
                            icon = Icons.Default.PrivacyTip,
                            title = "100% Local On-Device Privacy Policy",
                            body = "• All screen frames are processed strictly in local RAM via Google ML Kit.\n• Zero screenshots, game credentials, or personal data are ever uploaded to any server.\n• Internet is used solely to sync live server status and app updates.",
                            accent = EmeraldGreen,
                            wavePhase = wavePhase
                        )

                        WaterDropPolicyCard(
                            icon = Icons.Default.Gavel,
                            title = "Fair-Play Terms & Conditions",
                            body = "• LootSiren CoC is a passive visual & audio assistant.\n• It never simulates touches, auto-attacks, or modifies Clash of Clans files.\n• Independent utility by Jay Tailor — not affiliated with Supercell.",
                            accent = ClashGold,
                            wavePhase = wavePhase
                        )

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.2.dp,
                                    if (termsAccepted) EmeraldGreen else Color.White.copy(alpha = 0.14f),
                                    RoundedCornerShape(18.dp)
                                )
                                .clickable { termsAccepted = !termsAccepted }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("I Accept Terms & Privacy Policy", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Tap toggle to unlock 3D Dashboard", color = TextSecondary, fontSize = 11.5.sp)
                                }
                                LiquidWater3DSwitch(
                                    checked = termsAccepted,
                                    accentColor = EmeraldGreen,
                                    onCheckedChange = { termsAccepted = it }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom 3D Real-Physics Water Navigation Button
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (step) {
                    0, 1, 2 -> {
                        LiquidWater3DActionButton(
                            text = if (step < 2) "NEXT: CONTINUE 3D TOUR →" else "NEXT: REQUIRED PERMISSIONS →",
                            enabled = true,
                            primaryColor = ClashGold,
                            secondaryColor = EmeraldGreen,
                            onClick = { step++ }
                        )
                    }
                    3 -> {
                        LiquidWater3DActionButton(
                            text = if (hasOverlay) "NEXT: TERMS & PRIVACY POLICY →" else "GRANT OVERLAY PERMISSION FIRST",
                            enabled = hasOverlay,
                            primaryColor = EmeraldGreen,
                            secondaryColor = ClashGold,
                            onClick = { step = 4 }
                        )
                    }
                    4 -> {
                        LiquidWater3DActionButton(
                            text = if (termsAccepted) "🚀 AGREE & ENTER DASHBOARD" else "ACCEPT TERMS ABOVE TO CONTINUE",
                            enabled = termsAccepted,
                            primaryColor = EmeraldGreen,
                            secondaryColor = ClashGold,
                            onClick = onFinishOnboarding
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Tour3DWaterSlide(
    icon: ImageVector,
    accent: Color,
    dropOffsetY: Float,
    wavePhase: Float,
    badge: String,
    title: String,
    description: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 3D Floating Water-Droplet Sphere
        Box(
            modifier = Modifier
                .offset(y = dropOffsetY.dp)
                .size(164.dp)
                .shadow(24.dp, CircleShape, spotColor = accent)
                .clip(CircleShape)
                .background(Color(0xFF0E1522))
                .border(2.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val waterY = h * 0.48f

                val backPath = Path().apply {
                    moveTo(0f, h)
                    for (i in 0..32) {
                        val x = (i / 32f) * w
                        val y = waterY + sin((x / w) * 2f * PI + wavePhase + 1.3f).toFloat() * 9f
                        lineTo(x, y)
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(backPath, color = accent.copy(alpha = 0.25f))

                val frontPath = Path().apply {
                    moveTo(0f, h)
                    for (i in 0..32) {
                        val x = (i / 32f) * w
                        val y = waterY + 5f + sin((x / w) * 2f * PI + wavePhase).toFloat() * 8f
                        lineTo(x, y)
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    frontPath,
                    brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0.20f)))
                )

                // 3D Glossy Water Specular Bubble Highlight
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)
                    ),
                    radius = w * 0.22f,
                    center = Offset(w * 0.34f, h * 0.28f)
                )
            }
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(64.dp))
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50.dp))
                .background(accent.copy(alpha = 0.18f))
                .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(50.dp))
                .padding(horizontal = 14.dp, vertical = 5.dp)
        ) {
            Text(badge, color = accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
        }

        Text(title, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        Text(
            description,
            color = TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 21.sp
        )
    }
}

@Composable
private fun WaterDropPermissionCard(
    title: String,
    subtitle: String,
    granted: Boolean,
    accent: Color,
    wavePhase: Float,
    onGrant: () -> Unit
) {
    val fillLevel by animateFloatAsState(
        targetValue = if (granted) 0.92f else 0.18f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 220f),
        label = "permWaterFill"
    )
    val cardColor = if (granted) EmeraldGreen else accent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianCard)
            .border(1.2.dp, cardColor.copy(alpha = if (granted) 0.8f else 0.35f), RoundedCornerShape(18.dp))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val fillW = w * fillLevel
            val p = Path().apply {
                moveTo(0f, h)
                lineTo(0f, 0f)
                for (i in 0..20) {
                    val y = (i / 20f) * h
                    val wx = fillW + sin((y / h) * 2f * PI + wavePhase).toFloat() * 7f
                    lineTo(wx.coerceIn(0f, w), y)
                }
                lineTo(0f, h)
                close()
            }
            drawPath(p, color = cardColor.copy(alpha = if (granted) 0.20f else 0.08f))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                Text(subtitle, color = TextSecondary, fontSize = 11.5.sp)
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = onGrant,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (granted) EmeraldGreen else accent
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    if (granted) "Active ✓" else "Allow",
                    color = ObsidianBg,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun WaterDropPolicyCard(
    icon: ImageVector,
    title: String,
    body: String,
    accent: Color,
    wavePhase: Float
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianCard)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val waterY = h * 0.72f
            val p = Path().apply {
                moveTo(0f, h)
                for (i in 0..28) {
                    val x = (i / 28f) * w
                    val y = waterY + sin((x / w) * 2f * PI + wavePhase).toFloat() * 6f
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(p, color = accent.copy(alpha = 0.12f))
        }

        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
            Text(body, color = TextPrimary, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}
